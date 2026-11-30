package com.example.sharkmentor.core.coaching

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import androidx.compose.runtime.Immutable
import com.example.sharkmentor.core.ai.UserAiPreferences
import com.example.sharkmentor.data.local.SharkMentorDatabase
import com.example.sharkmentor.data.local.entity.PlanEntity
import com.example.sharkmentor.data.local.entity.PlanFolderEntity
import com.example.sharkmentor.data.local.entity.ResourceEntity
import com.example.sharkmentor.data.local.entity.TopicGoalEntity
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

@Immutable
data class CampCatalogTemplate(
    val id: String,
    val title: String,
    val instructor: String,
    val subject: String,
    val totalDays: Int,
    /** Brand/Educator-specific keywords ONLY (never generic subject names like "kimya" or "fizik"). */
    val matchKeywords: List<String>,
    val defaultPlaylistId: String = "",
    val defaultVideoId: String = "",
    val dayTopics: List<String> = emptyList()
)

@Immutable
data class PrerequisiteGateResult(
    val effectiveTopic: String,
    val originalTopic: String,
    val isGatedByPrerequisite: Boolean,
    val missingPrerequisite: String? = null,
    val masteryLevel: Int? = null
)

@Immutable
data class ResolvedYouTubeVideo(
    val videoId: String,
    val title: String,
    val channelName: String = "",
    val durationLabel: String = ""
)

@Immutable
data class DiscoveredYouTubePlaylist(
    val playlistId: String,
    val title: String,
    val channelName: String = "",
    val videoCount: Int = 0,
    val editionYear: Int = 0,
    val updatedHint: String = ""
)

@Immutable
data class CampDayEpisode(
    val dayNumber: Int,
    val topicTitle: String,
    val videoId: String = "",
    val playlistId: String = "",
    val customUrl: String = "",
    val searchQuery: String = "",
    val isCompleted: Boolean = false,
    val mappedTopic: String = "",
    val isQuestionSolvingVideo: Boolean = false
) {
    fun buildExternalYouTubeUrl(startSeconds: Int = 0): String {
        val timeSuffix = if (startSeconds > 0) "&t=${startSeconds}s" else ""
        if (videoId.length == 11) {
            return if (startSeconds > 0) "https://www.youtube.com/watch?v=$videoId&t=${startSeconds}s"
            else "https://www.youtube.com/watch?v=$videoId"
        }
        if (customUrl.isNotBlank() && (customUrl.startsWith("http://") || customUrl.startsWith("https://"))) {
            if (playlistId.isNotBlank()) return customUrl
        }
        if (playlistId.isNotBlank()) {
            return "https://www.youtube.com/playlist?list=$playlistId&index=$dayNumber$timeSuffix"
        }
        val q = Uri.encode(searchQuery.ifBlank { topicTitle })
        return "https://www.youtube.com/results?search_query=$q"
    }

    /**
     * Builds the in-app YouTube embed URL.
     * IMPORTANT: When a specific 11-character [videoId] is present, NEVER append `list=$playlistId`
     * to `/embed/$videoId`, because YouTube's embed player ignores the videoId and resets playback
     * to index 0 (the first intro video of the playlist).
     */
    fun buildInAppEmbedUrl(adBlockerEnabled: Boolean = true, autoplay: Boolean = true): String {
        val host = if (adBlockerEnabled) "https://www.youtube-nocookie.com" else "https://www.youtube.com"
        val autoFlag = if (autoplay) "1" else "0"
        if (videoId.length == 11) {
            return "$host/embed/$videoId?autoplay=$autoFlag&rel=0&modestbranding=1&playsinline=1&iv_load_policy=3&enablejsapi=1"
        }
        if (playlistId.isNotBlank()) {
            val zeroIdx = (dayNumber - 1).coerceAtLeast(0)
            return "$host/embed/videoseries?list=$playlistId&index=$zeroIdx&autoplay=$autoFlag&rel=0&modestbranding=1&playsinline=1&iv_load_policy=3&enablejsapi=1"
        }
        val q = Uri.encode(searchQuery.ifBlank { topicTitle })
        return "https://m.youtube.com/results?search_query=$q"
    }

    fun buildMobileWatchUrl(startSeconds: Int = 0): String {
        if (videoId.length == 11) {
            val timeParam = if (startSeconds > 0) "&t=${startSeconds}s" else ""
            return "https://m.youtube.com/watch?v=$videoId$timeParam"
        }
        return buildExternalYouTubeUrl(startSeconds)
    }
}

@Immutable
data class BookVideoCandidate(
    val playlistId: String,
    val title: String,
    val channelName: String = "",
    val videoCount: Int = 0,
    val isDirectBookMatch: Boolean = true,
    val isRecommended: Boolean = false,
    val descriptionNote: String = ""
)

@Immutable
data class ResourceCampBinding(
    val resourceId: Long,
    val resourceTitle: String,
    val subject: String,
    val campTitle: String,
    val instructor: String,
    val totalDays: Int,
    val currentDay: Int = 1,
    val youtubeUrl: String = "",
    val videoId: String = "",
    val playlistId: String = "",
    val episodes: List<CampDayEpisode> = emptyList(),
    val isAutoMatched: Boolean = false,
    val hasVerifiedVideoSupport: Boolean = false,
    val isFromRealPlaylist: Boolean = false,
    val videoCheckCompleted: Boolean = false,
    val hasDirectBookPlaylist: Boolean = false,
    val discoveryStatusMessage: String = "",
    val candidatePlaylists: List<BookVideoCandidate> = emptyList(),
    val skippedIntroCount: Int = 0
) {
    fun currentEpisode(): CampDayEpisode {
        val safeDay = currentDay.coerceIn(1, totalDays.coerceAtLeast(1))
        return episodes.firstOrNull { it.dayNumber == safeDay }
            ?: episodes.getOrNull(safeDay - 1)
            ?: CampDayEpisode(
                dayNumber = safeDay,
                topicTitle = "$subject • $safeDay. Ders",
                videoId = videoId,
                playlistId = playlistId,
                customUrl = youtubeUrl,
                searchQuery = "$instructor $subject $safeDay. ders".trim()
            )
    }
}

/**
 * Triple-Hybrid Book Camp Discovery, Pedagogical Curriculum Ordering & Mastery Gatekeeping Engine:
 * 1. Strict Brand/Educator Camp Matching: matches book titles to their actual educator/publisher
 *    (e.g., "Ferrum Kimya" -> Ferrum, NEVER cross-assigning another teacher like Görkem Şahin).
 * 2. Canonical Pedagogical Curriculum Ordering: preserves lesson topic integrity
 *    (e.g., `Fonksiyonlar -> Polinomlar -> Limit -> Türev -> İntegral`), never scheduling `Türev` before `Fonksiyonlar`.
 * 3. Topic Mastery (`Konu Hakimiyeti`) Weighting & Prerequisite Foundation Gatekeeping:
 *    - Low-mastery topics (`currentLevel <= 2`) receive extra days/weight and persistent reinforcement.
 *    - Dependent advanced topics are gated if a connected prerequisite topic has low mastery (`currentLevel <= 2`).
 */
object BookCampManager {

    private const val PREFS_NAME = "shark_mark57_book_camps_prefs"
    private const val KEY_BINDINGS_JSON = "resource_camp_bindings_json"
    private const val KEY_LAST_WATCHED_RESOURCE_ID = "last_watched_video_resource_id"
    private const val KEY_LAST_WATCHED_AT_MILLIS = "last_watched_video_at_millis"
    private val TR_LOCALE = Locale("tr")

    @Volatile
    private var isLoaded = false

    private val _bindingsByResourceId = MutableStateFlow<Map<Long, ResourceCampBinding>>(emptyMap())
    val bindingsByResourceId: StateFlow<Map<Long, ResourceCampBinding>> = _bindingsByResourceId.asStateFlow()

    private val _lastWatchedResourceId = MutableStateFlow<Long?>(null)
    val lastWatchedResourceId: StateFlow<Long?> = _lastWatchedResourceId.asStateFlow()

    // ── Canonical Ordered Curricula (Strict Pedagogical Order) ───────────────

    val tytMathTopics = listOf(
        "Temel Kavramlar",
        "Sayı Basamakları",
        "Bölme ve Bölünebilme",
        "EBOB - EKOK",
        "Rasyonel Sayılar",
        "Birinci Dereceden Denklemler",
        "Basit Eşitsizlikler",
        "Mutlak Değer",
        "Üslü Sayılar",
        "Köklü Sayılar",
        "Çarpanlara Ayırma",
        "Oran - Orantı",
        "Sayı ve Kesir Problemleri",
        "Yaş Problemleri",
        "Yüzde ve Kar-Zarar Problemleri",
        "Karışım ve Hareket Problemleri",
        "İşçi ve Rutin Olmayan Problemler",
        "Kümeler ve Kartezyen Çarpım",
        "Fonksiyonlar",
        "Polinomlar",
        "İkinci Dereceden Denklemler",
        "Permütasyon - Kombinasyon",
        "Binom ve Olasılık",
        "Veri ve İstatistik"
    )

    val aytMathTopics = listOf(
        "Fonksiyonlar ve Fonksiyon Uygulamaları",
        "Polinomlar ve Çarpanlara Ayırma",
        "İkinci Dereceden Denklemler ve Karmaşık Sayılar",
        "Parabol",
        "İkinci Dereceden Eşitsizlikler",
        "Trigonometri - 1 (Birim Çember ve Özdeşlikler)",
        "Trigonometri - 2 (Toplam-Fark ve Yarım Açı)",
        "Trigonometrik Denklemler",
        "Logaritma Fonksiyonu",
        "Logaritmalı Denklemler ve Eşitsizlikler",
        "Diziler (Aritmetik ve Geometrik)",
        "Limit ve Süreklilik",
        "Türev Tanımı ve Alma Kuralları",
        "Türevin Geometrik Yorumu",
        "Maksimum - Minimum Problemleri",
        "Belirsiz İntegral",
        "Belirli İntegral ve Alan Hesabı",
        "Çemberin Analitik İncelenmesi"
    )

    val geometryTopics = listOf(
        "Doğruda ve Üçgende Açılar",
        "Dik ve Özel Üçgenler",
        "İkizkenar ve Eşkenar Üçgen",
        "Üçgende Açıortay ve Kenarortay",
        "Üçgende Eşlik ve Benzerlik",
        "Üçgende Alan",
        "Çokgenler ve Genel Dörtgenler",
        "Yamuk ve Paralelkenar",
        "Eşkenar Dörtgen, Dikdörtgen ve Kare",
        "Çemberde Açı ve Uzunluk",
        "Dairede Alan",
        "Noktanın ve Doğrunun Analitiği",
        "Dönüşüm Geometrisi",
        "Katı Cisimler (Prizma, Piramit, Küre)"
    )

    val physicsTopics = listOf(
        "Fizik Bilimine Giriş ve Madde Özellikleri",
        "Vektörler",
        "Kuvvet ve Hareket (Doğrusal ve Bağıl Hareket)",
        "Newton'un Hareket Yasaları",
        "Bir ve İki Boyutta Sabit İvmeli Hareket (Atışlar)",
        "İş, Güç ve Enerji",
        "İtme ve Çizgisel Momentum",
        "Tork, Denge ve Kütle Merkezi",
        "Basit Makineler",
        "Basınç ve Kaldırma Kuvveti",
        "Isı, Sıcaklık ve Genleşme",
        "Elektrostatik ve Elektrik Akımı",
        "Elektrik Alan, Potansiyel ve Sığa",
        "Manyetizma ve Elektromanyetik İndüksiyon",
        "Alternatif Akım ve Transformatörler",
        "Çembersel Hareket ve Kepler",
        "Basit Harmonik Hareket",
        "Dalgalar ve Dalga Mekaniği",
        "Optik (Aydınlanma, Ayna, Mercek)",
        "Modern Fizik ve Atom Fiziği"
    )

    val chemistryTopics = listOf(
        "Kimya Bilimi",
        "Atom ve Periyodik Sistem",
        "Kimyasal Türler Arası Etkileşimler",
        "Maddenin Halleri",
        "Kimyanın Temel Kanunları ve Mol Kavramı",
        "Kimyasal Tepkimeler ve Hesaplamalar",
        "Karışımlar ve Ayırma Teknikleri",
        "Asitler, Bazlar ve Tuzlar",
        "Modern Atom Teorisi",
        "Gazlar",
        "Sıvı Çözeltiler ve Çözünürlük",
        "Kimyasal Tepkimelerde Enerji",
        "Kimyasal Tepkimelerde Hız",
        "Kimyasal Tepkimelerde Denge",
        "Asit-Baz ve Çözünürlük Dengesi (Kçç)",
        "Kimya ve Elektrik (Elektrokimya)",
        "Karbon Kimyasına Giriş ve Organik Kimya"
    )

    val biologyTopics = listOf(
        "Canlıların Ortak Özellikleri ve Temel Bileşenler",
        "Hücre ve Organeller",
        "Hücre Zarından Madde Geçişleri",
        "Canlıların Sınıflandırılması",
        "Hücre Bölünmeleri (Mitoz ve Mayoz)",
        "Eşeyli ve Eşeysiz Üreme",
        "Kalıtım ve Genetik",
        "Ekosistem ve Komünite-Popülasyon Ekolojisi",
        "Sinir Sistemi ve Endokrin Sistem",
        "Duyu Organları ve Destek-Hareket Sistemi",
        "Sindirim ve Dolaşım Sistemi",
        "Solunum ve Üriner (Boşaltım) Sistemi",
        "Genden Proteine (Nükleik Asitler ve Protein Sentezi)",
        "Canlılarda Enerji Dönüşümleri (Fotosentez ve Solunum)",
        "Bitki Biyolojisi"
    )

    val turkishTopics = listOf(
        "Sözcükte Anlam",
        "Cümlede Anlam",
        "Paragrafta Yapı, Konu ve Ana Düşünce",
        "Paragrafta Yardımcı Düşünce",
        "Ses Bilgisi",
        "Sözcükte Yapı ve Ekler",
        "Yazım Kuralları",
        "Noktalama İşaretleri",
        "İsim, Sıfat, Zamir ve Zarf",
        "Fiiller, Fiilimsiler ve Ek Fiil",
        "Cümlenin Ögeleri",
        "Fiilde Çatı ve Cümle Türleri",
        "Anlatım Bozuklukları"
    )

    /**
     * Explicit prerequisite dependency graph: Key = dependent topic keyword, Value = ordered list of
     * foundational prerequisite topic names that MUST NOT have low mastery (`currentLevel <= 2`) before
     * advancing to the dependent topic.
     */
    private val topicPrerequisites: List<Pair<List<String>, List<String>>> = listOf(
        // Matematik
        listOf("türev", "turev") to listOf("Fonksiyonlar", "Limit ve Süreklilik"),
        listOf("integral") to listOf("Fonksiyonlar", "Limit ve Süreklilik", "Türev"),
        listOf("limit") to listOf("Fonksiyonlar", "Polinomlar"),
        listOf("parabol") to listOf("Fonksiyonlar", "İkinci Dereceden Denklemler"),
        listOf("ikinci dereceden eşitsizlik", "eşitsizlik sistem") to listOf("Fonksiyonlar", "İkinci Dereceden Denklemler"),
        listOf("trigonometri") to listOf("Fonksiyonlar"),
        listOf("logaritma") to listOf("Fonksiyonlar", "Üslü Sayılar"),
        listOf("diziler") to listOf("Fonksiyonlar"),
        listOf("polinom") to listOf("Fonksiyonlar", "Çarpanlara Ayırma"),
        listOf("köklü", "koklu") to listOf("Üslü Sayılar"),
        listOf("problem") to listOf("Temel Kavramlar", "Birinci Dereceden Denklemler", "Oran - Orantı"),
        // Geometri
        listOf("üçgende benzerlik", "üçgende alan") to listOf("Doğruda ve Üçgende Açılar", "Dik ve Özel Üçgenler"),
        listOf("dörtgen", "yamuk", "paralelkenar", "kare") to listOf("Dik ve Özel Üçgenler", "Üçgende Eşlik ve Benzerlik"),
        listOf("dairede alan", "katı cisim") to listOf("Çemberde Açı ve Uzunluk"),
        // Kimya
        listOf("kimyasal türler", "etkileşim") to listOf("Atom ve Periyodik Sistem"),
        listOf("kimyasal hesaplama") to listOf("Kimyanın Temel Kanunları ve Mol Kavramı"),
        listOf("gazlar", "sıvı çözelti") to listOf("Maddenin Halleri", "Kimyanın Temel Kanunları ve Mol Kavramı"),
        listOf("tepkimelerde hız", "tepkimelerde denge") to listOf("Kimyasal Tepkimeler ve Hesaplamalar", "Kimyasal Tepkimelerde Enerji"),
        listOf("asit-baz ve çözünürlük dengesi", "kçç", "asit baz dengesi") to listOf("Asitler, Bazlar ve Tuzlar", "Kimyasal Tepkimelerde Denge"),
        listOf("elektrokimya", "kimya ve elektrik") to listOf("Modern Atom Teorisi", "Kimyasal Tepkimelerde Denge"),
        listOf("organik kimya", "karbon kimyası") to listOf("Atom ve Periyodik Sistem", "Kimyasal Türler Arası Etkileşimler"),
        // Fizik
        listOf("newton") to listOf("Vektörler", "Kuvvet ve Hareket"),
        listOf("atışlar", "sabit ivmeli") to listOf("Kuvvet ve Hareket", "Newton'un Hareket Yasaları"),
        listOf("iş, güç ve enerji", "iş güç enerji") to listOf("Kuvvet ve Hareket", "Newton'un Hareket Yasaları"),
        listOf("itme ve çizgisel momentum", "momentum") to listOf("Newton'un Hareket Yasaları", "İş, Güç ve Enerji"),
        listOf("çembersel hareket", "harmonik hareket") to listOf("Newton'un Hareket Yasaları"),
        listOf("elektrik alan", "sığa", "kondansatör") to listOf("Elektrostatik ve Elektrik Akımı"),
        listOf("manyetik alan", "indüksiyon", "alternatif akım") to listOf("Elektrostatik ve Elektrik Akımı", "Elektrik Alan, Potansiyel ve Sığa"),
        // Biyoloji
        listOf("madde geçiş") to listOf("Hücre ve Organeller"),
        listOf("hücre bölünme", "mitoz", "mayoz") to listOf("Hücre ve Organeller"),
        listOf("kalıtım", "genetik") to listOf("Hücre Bölünmeleri (Mitoz ve Mayoz)"),
        listOf("genden proteine", "protein sentezi") to listOf("Hücre ve Organeller", "Kalıtım ve Genetik"),
        listOf("fotosentez", "hücresel solunum", "enerji dönüşüm") to listOf("Canlıların Ortak Özellikleri ve Temel Bileşenler", "Hücre ve Organeller"),
        // Türkçe
        listOf("cümlenin ögeleri", "fiilde çatı", "cümle türleri") to listOf("Sözcükte Yapı ve Ekler", "Fiiller, Fiilimsiler ve Ek Fiil")
    )

    // ── Verified Camp Catalog (Brand-Accurate Match Keywords Only!) ──────────

    val BuiltInCampCatalog: List<CampCatalogTemplate> = listOf(
        // KIMYA
        CampCatalogTemplate(
            id = "ferrum_tyt_ayt_kimya",
            title = "Ferrum Kimya Video Ders Kampı",
            instructor = "Ferrum (Yakup Demir)",
            subject = "Kimya",
            totalDays = 36,
            matchKeywords = listOf("ferrum", "yakup demir"),
            dayTopics = expandTopicsToDays(chemistryTopics, 36)
        ),
        CampCatalogTemplate(
            id = "gorkem_sahin_kimya",
            title = "Görkem Şahin Kimya Video Ders Kampı",
            instructor = "Görkem Şahin",
            subject = "Kimya",
            totalDays = 36,
            matchKeywords = listOf("görkem şahin", "gorkem sahin", "görkem hoca", "benim hocam kimya"),
            dayTopics = expandTopicsToDays(chemistryTopics, 36)
        ),
        CampCatalogTemplate(
            id = "kimya_adasi_kamp",
            title = "Kimya Adası Video Ders Kampı",
            instructor = "Kimya Adası",
            subject = "Kimya",
            totalDays = 36,
            matchKeywords = listOf("kimya adası", "kimya adasi", "murat hoca kimya"),
            dayTopics = expandTopicsToDays(chemistryTopics, 36)
        ),
        CampCatalogTemplate(
            id = "paraksilen_kimya_kamp",
            title = "Paraksilen Kimya Video Ders Kampı",
            instructor = "Paraksilen Kimya",
            subject = "Kimya",
            totalDays = 34,
            matchKeywords = listOf("paraksilen"),
            dayTopics = expandTopicsToDays(chemistryTopics, 34)
        ),
        CampCatalogTemplate(
            id = "orbital_kimya_kamp",
            title = "Orbital Yayınları Kimya Konu & Soru Kampı",
            instructor = "Orbital Yayınları",
            subject = "Kimya",
            totalDays = 36,
            matchKeywords = listOf("orbital"),
            dayTopics = expandTopicsToDays(chemistryTopics, 36)
        ),
        CampCatalogTemplate(
            id = "aydin_kimya_kamp",
            title = "Aydın Yayınları Kimya Kampı",
            instructor = "Aydın Yayınları",
            subject = "Kimya",
            totalDays = 36,
            matchKeywords = listOf("aydın kimya", "aydin kimya", "aydın yayınları kimya"),
            dayTopics = expandTopicsToDays(chemistryTopics, 36)
        ),
        CampCatalogTemplate(
            id = "palme_kimya_kamp",
            title = "Palme Kimya Konu & Soru Kampı",
            instructor = "Palme Yayınları",
            subject = "Kimya",
            totalDays = 34,
            matchKeywords = listOf("palme kimya"),
            dayTopics = expandTopicsToDays(chemistryTopics, 34)
        ),
        CampCatalogTemplate(
            id = "miray_kimya_kamp",
            title = "Miray Yayınları Kimya Kampı",
            instructor = "Miray Yayınları",
            subject = "Kimya",
            totalDays = 34,
            matchKeywords = listOf("miray kimya", "miray yayınları"),
            dayTopics = expandTopicsToDays(chemistryTopics, 34)
        ),

        // MATEMATIK & GEOMETRI
        CampCatalogTemplate(
            id = "3d_tyt_mat_vdd",
            title = "3D TYT Matematik VDD Kampı",
            instructor = "Eyüp B.",
            subject = "TYT Matematik",
            totalDays = 45,
            matchKeywords = listOf("3d tyt", "3d vdd", "eyüp b", "eyup b", "3d matematik"),
            dayTopics = expandTopicsToDays(tytMathTopics, 45)
        ),
        CampCatalogTemplate(
            id = "3d_ayt_mat_vdd",
            title = "3D AYT Matematik VDD Kampı",
            instructor = "Eyüp B.",
            subject = "AYT Matematik",
            totalDays = 50,
            matchKeywords = listOf("3d ayt", "ayt vdd", "eyüp b ayt"),
            dayTopics = expandTopicsToDays(aytMathTopics, 50)
        ),
        CampCatalogTemplate(
            id = "mert_hoca_70_tyt",
            title = "70 Günde TYT Matematik Kampı",
            instructor = "Mert Hoca",
            subject = "TYT Matematik",
            totalDays = 70,
            matchKeywords = listOf("mert hoca", "70 günde tyt", "70 gunde tyt"),
            dayTopics = expandTopicsToDays(tytMathTopics, 70)
        ),
        CampCatalogTemplate(
            id = "mert_hoca_60_ayt",
            title = "60 Günde AYT Matematik Kampı",
            instructor = "Mert Hoca",
            subject = "AYT Matematik",
            totalDays = 60,
            matchKeywords = listOf("mert hoca ayt", "60 günde ayt", "60 gunde ayt"),
            dayTopics = expandTopicsToDays(aytMathTopics, 60)
        ),
        CampCatalogTemplate(
            id = "rehber_mat_49_tyt",
            title = "49 Günde TYT Matematik Kampı",
            instructor = "Rehber Matematik",
            subject = "TYT Matematik",
            totalDays = 49,
            matchKeywords = listOf("rehber matematik", "49 günde tyt", "49 gunde tyt"),
            dayTopics = expandTopicsToDays(tytMathTopics, 49)
        ),
        CampCatalogTemplate(
            id = "biyikli_mat_kamp",
            title = "Bıyıklı Matematik Video Ders Kampı",
            instructor = "Bıyıklı Matematik",
            subject = "Matematik",
            totalDays = 50,
            matchKeywords = listOf("bıyıklı matematik", "biyikli matematik", "bıyıklı"),
            dayTopics = expandTopicsToDays(tytMathTopics, 50)
        ),
        CampCatalogTemplate(
            id = "orijinal_mat_kamp",
            title = "Orijinal Matematik Soru & Konu Kampı",
            instructor = "Orijinal Yayınları",
            subject = "Matematik",
            totalDays = 40,
            matchKeywords = listOf("orijinal", "orjinal", "mikro orijinal"),
            dayTopics = expandTopicsToDays(tytMathTopics + aytMathTopics.take(10), 40)
        ),
        CampCatalogTemplate(
            id = "apotemi_fasikul_kamp",
            title = "Apotemi Fasikül Maraton Kampı",
            instructor = "Apotemi Yayınları",
            subject = "AYT Matematik",
            totalDays = 30,
            matchKeywords = listOf("apotemi"),
            dayTopics = expandTopicsToDays(aytMathTopics, 30)
        ),
        CampCatalogTemplate(
            id = "baris_yayinlari_mat",
            title = "Barış Yayınları Matematik Kampı",
            instructor = "Barış Çelenk",
            subject = "Matematik",
            totalDays = 36,
            matchKeywords = listOf("barış yayınları", "baris yayinlari", "barış çelenk"),
            dayTopics = expandTopicsToDays(aytMathTopics, 36)
        ),
        CampCatalogTemplate(
            id = "acil_mat_kamp",
            title = "Acil Matematik Konu & Soru Kampı",
            instructor = "Acil Yayınları",
            subject = "Matematik",
            totalDays = 40,
            matchKeywords = listOf("acil matematik", "acil yayınları", "matematiğin ilacı"),
            dayTopics = expandTopicsToDays(tytMathTopics, 40)
        ),
        CampCatalogTemplate(
            id = "345_mat_kamp",
            title = "345 (ÜçDörtBeş) Matematik Kampı",
            instructor = "ÜçDörtBeş Yayınları",
            subject = "Matematik",
            totalDays = 42,
            matchKeywords = listOf("345 matematik", "üçdörtbeş matematik", "ucdortbes matematik"),
            dayTopics = expandTopicsToDays(tytMathTopics, 42)
        ),
        CampCatalogTemplate(
            id = "bilgi_sarmal_mat",
            title = "Bilgi Sarmal Matematik Kampı",
            instructor = "Bilgi Sarmal Yayınları",
            subject = "Matematik",
            totalDays = 40,
            matchKeywords = listOf("bilgi sarmal matematik", "bilgi sarmal"),
            dayTopics = expandTopicsToDays(tytMathTopics, 40)
        ),
        CampCatalogTemplate(
            id = "kenan_kara_50_geo",
            title = "50 Günde TYT-AYT Geometri Kampı",
            instructor = "Kenan Kara",
            subject = "Geometri",
            totalDays = 50,
            matchKeywords = listOf("kenan kara"),
            dayTopics = expandTopicsToDays(geometryTopics, 50)
        ),
        CampCatalogTemplate(
            id = "merkeze_teget_geo",
            title = "Merkeze Teğet Geometri Kampı",
            instructor = "Merkeze Teğet",
            subject = "Geometri",
            totalDays = 40,
            matchKeywords = listOf("merkeze teğet", "merkeze teget"),
            dayTopics = expandTopicsToDays(geometryTopics, 40)
        ),

        // FIZIK
        CampCatalogTemplate(
            id = "ozcan_aykin_fizik",
            title = "Özcan Aykın Fizik Video Ders Kampı",
            instructor = "Özcan Aykın",
            subject = "Fizik",
            totalDays = 40,
            matchKeywords = listOf("özcan aykın", "ozcan aykin"),
            dayTopics = expandTopicsToDays(physicsTopics, 40)
        ),
        CampCatalogTemplate(
            id = "vip_fizik_50",
            title = "50 Günde VIP Fizik Kampı",
            instructor = "VIP Fizik",
            subject = "Fizik",
            totalDays = 50,
            matchKeywords = listOf("vip fizik"),
            dayTopics = expandTopicsToDays(physicsTopics, 50)
        ),
        CampCatalogTemplate(
            id = "altug_gunes_fizik",
            title = "Altuğ Güneş Fizik Video Ders Kampı",
            instructor = "Altuğ Güneş",
            subject = "Fizik",
            totalDays = 38,
            matchKeywords = listOf("altuğ güneş", "altug gunes"),
            dayTopics = expandTopicsToDays(physicsTopics, 38)
        ),
        CampCatalogTemplate(
            id = "ertan_sinan_fizik",
            title = "Ertan Sinan Şahin Fizik Kampı",
            instructor = "Ertan Sinan Şahin",
            subject = "Fizik",
            totalDays = 40,
            matchKeywords = listOf("ertan sinan"),
            dayTopics = expandTopicsToDays(physicsTopics, 40)
        ),
        CampCatalogTemplate(
            id = "fizikfinito_kamp",
            title = "Fizikfinito Video Ders Kampı",
            instructor = "Fizikfinito",
            subject = "Fizik",
            totalDays = 36,
            matchKeywords = listOf("fizikfinito"),
            dayTopics = expandTopicsToDays(physicsTopics, 36)
        ),

        // BIYOLOJI
        CampCatalogTemplate(
            id = "dr_biyoloji_kamp",
            title = "Dr. Biyoloji Video Ders Kampı",
            instructor = "Dr. Biyoloji",
            subject = "Biyoloji",
            totalDays = 30,
            matchKeywords = listOf("dr biyoloji", "dr. biyoloji"),
            dayTopics = expandTopicsToDays(biologyTopics, 30)
        ),
        CampCatalogTemplate(
            id = "biosem_biyoloji",
            title = "Biosem Biyoloji Video Ders Kampı",
            instructor = "Biosem (Semih Hoca)",
            subject = "Biyoloji",
            totalDays = 32,
            matchKeywords = listOf("biosem"),
            dayTopics = expandTopicsToDays(biologyTopics, 32)
        ),
        CampCatalogTemplate(
            id = "selin_hoca_biyoloji",
            title = "Selin Hoca Biyoloji Kampı",
            instructor = "Selin Hoca",
            subject = "Biyoloji",
            totalDays = 30,
            matchKeywords = listOf("selin hoca"),
            dayTopics = expandTopicsToDays(biologyTopics, 30)
        ),
        CampCatalogTemplate(
            id = "betul_biyoloji",
            title = "Betül Biyoloji Kampı",
            instructor = "Betül Biyoloji",
            subject = "Biyoloji",
            totalDays = 30,
            matchKeywords = listOf("betül biyoloji", "betul biyoloji"),
            dayTopics = expandTopicsToDays(biologyTopics, 30)
        ),
        CampCatalogTemplate(
            id = "biyotik_biyoloji",
            title = "Biyotik Yayınları Biyoloji Kampı",
            instructor = "Biyotik Yayınları",
            subject = "Biyoloji",
            totalDays = 30,
            matchKeywords = listOf("biyotik"),
            dayTopics = expandTopicsToDays(biologyTopics, 30)
        ),

        // TURKCE & SOSYAL & TUS
        CampCatalogTemplate(
            id = "rustu_hoca_49_turkce",
            title = "Rüştü Hoca Türkçe & Paragraf Kampı",
            instructor = "Rüştü Hoca",
            subject = "Türkçe",
            totalDays = 49,
            matchKeywords = listOf("rüştü hoca", "rustu hoca", "sıfır risk"),
            dayTopics = expandTopicsToDays(turkishTopics, 49)
        ),
        CampCatalogTemplate(
            id = "kadir_gumus_turkce",
            title = "Kadir Gümüş Türkçe & Edebiyat Kampı",
            instructor = "Kadir Gümüş",
            subject = "Türkçe",
            totalDays = 40,
            matchKeywords = listOf("kadir gümüş", "kadir gumus"),
            dayTopics = expandTopicsToDays(turkishTopics, 40)
        ),
        CampCatalogTemplate(
            id = "aker_kartal_turkce",
            title = "Aker Kartal Türkçe Kampı",
            instructor = "Aker Kartal",
            subject = "Türkçe",
            totalDays = 35,
            matchKeywords = listOf("aker kartal"),
            dayTopics = expandTopicsToDays(turkishTopics, 35)
        ),
        CampCatalogTemplate(
            id = "turkcenin_matematigi",
            title = "Türkçenin Matematiği Video Ders Kampı",
            instructor = "Türkçenin Matematiği",
            subject = "Türkçe",
            totalDays = 35,
            matchKeywords = listOf("türkçenin matematiği", "turkcenin matematigi"),
            dayTopics = expandTopicsToDays(turkishTopics, 35)
        ),
        CampCatalogTemplate(
            id = "cografyanin_kodlari",
            title = "Coğrafyanın Kodları Video Kampı",
            instructor = "Coğrafyanın Kodları",
            subject = "Coğrafya",
            totalDays = 25,
            matchKeywords = listOf("coğrafyanın kodları", "cografyanin kodlari", "haritalarla coğrafya"),
            dayTopics = (1..25).map { "Coğrafya Kampı • $it. Gün Konu & Harita" }
        ),
        CampCatalogTemplate(
            id = "ramazan_yetgin_tarih",
            title = "Ramazan Yetgin Tarih Video Ders Kampı",
            instructor = "Ramazan Yetgin",
            subject = "Tarih",
            totalDays = 35,
            matchKeywords = listOf("ramazan yetgin"),
            dayTopics = (1..35).map { "Tarih Kampı • $it. Gün Konu & Soru" }
        ),
        CampCatalogTemplate(
            id = "soner_ardic_tarih",
            title = "Soner Ardıç Tarih Video Ders Kampı",
            instructor = "Soner Ardıç",
            subject = "Tarih",
            totalDays = 30,
            matchKeywords = listOf("soner ardıç", "soner ardic"),
            dayTopics = (1..30).map { "Tarih Kampı • $it. Gün Konu & Soru" }
        ),
        CampCatalogTemplate(
            id = "tus_hizli_kamp",
            title = "TUS Temel & Klinik Kampı",
            instructor = "TUS Akademi",
            subject = "TUS",
            totalDays = 30,
            matchKeywords = listOf("tusdata", "tusem", "tustime", "tus dünyası"),
            dayTopics = (1..30).map { "TUS Kampı • $it. Gün Vaka & Spot Tekrar" }
        )
    )

    // ── Canonical Curriculum Ordering & Prerequisite Gatekeeping ─────────────

    fun canonicalCurriculumForSubject(subject: String, contextHint: String = ""): List<String> {
        val lower = "$subject $contextHint".lowercase(TR_LOCALE)
        return when {
            lower.contains("geo") -> geometryTopics
            lower.contains("fiz") -> physicsTopics
            lower.contains("kim") -> chemistryTopics
            lower.contains("biyo") -> biologyTopics
            lower.contains("türk") || lower.contains("turk") || lower.contains("paragraf") -> turkishTopics
            lower.contains("ayt") && lower.contains("mat") -> aytMathTopics
            lower.contains("mat") && (lower.contains("türev") || lower.contains("integral") || lower.contains("limit") || lower.contains("trigonometri") || lower.contains("logaritma")) ->
                tytMathTopics + aytMathTopics
            lower.contains("mat") -> tytMathTopics + aytMathTopics
            else -> emptyList()
        }
    }

    /**
     * Returns the 0-based canonical pedagogical order index for [topicName] within [subject].
     * Guarantees e.g. `Fonksiyonlar` < `Polinomlar` < `Limit` < `Türev` < `İntegral`.
     */
    fun canonicalTopicIndex(subject: String, topicName: String): Int {
        val cleanTopic = topicName.lowercase(TR_LOCALE)
            .replace(Regex("""^\d+[\.\)\-\s]+([Gg]ün[\s:\-]*)?"""), "")
            .trim()
        val curriculum = canonicalCurriculumForSubject(subject, cleanTopic)
        if (curriculum.isNotEmpty()) {
            // 1. Direct or keyword match against canonical list
            val directIdx = curriculum.indexOfFirst { canon ->
                val canonLower = canon.lowercase(TR_LOCALE)
                val coreCanon = canonLower.substringBefore(" (").trim()
                cleanTopic.contains(coreCanon) || coreCanon.contains(cleanTopic)
            }
            if (directIdx >= 0) return directIdx
        }

        // 2. Universal cross-curriculum keyword anchor fallback (guarantees Fonksiyonlar < Limit < Türev < İntegral)
        return when {
            cleanTopic.contains("temel kavram") -> 1
            cleanTopic.contains("sayı basamak") -> 2
            cleanTopic.contains("bölme") || cleanTopic.contains("bölünebilme") -> 3
            cleanTopic.contains("ebob") || cleanTopic.contains("ekok") -> 4
            cleanTopic.contains("rasyonel") -> 5
            cleanTopic.contains("birinci dereceden") -> 6
            cleanTopic.contains("basit eşitsizlik") -> 7
            cleanTopic.contains("mutlak değer") -> 8
            cleanTopic.contains("üslü") -> 9
            cleanTopic.contains("köklü") -> 10
            cleanTopic.contains("çarpanlara ayırma") -> 11
            cleanTopic.contains("oran") -> 12
            cleanTopic.contains("problem") -> 13
            cleanTopic.contains("küme") -> 14
            cleanTopic.contains("fonksiyon") -> 15
            cleanTopic.contains("polinom") -> 16
            cleanTopic.contains("ikinci dereceden denklem") || cleanTopic.contains("karmaşık") -> 17
            cleanTopic.contains("parabol") -> 18
            cleanTopic.contains("eşitsizlik") -> 19
            cleanTopic.contains("trigonometri") -> 20
            cleanTopic.contains("logaritma") -> 21
            cleanTopic.contains("dizi") -> 22
            cleanTopic.contains("permütasyon") || cleanTopic.contains("kombinasyon") || cleanTopic.contains("olasılık") -> 23
            cleanTopic.contains("limit") || cleanTopic.contains("süreklilik") -> 24
            cleanTopic.contains("türev") || cleanTopic.contains("turev") -> 25
            cleanTopic.contains("integral") -> 26
            // Kimya anchors
            cleanTopic.contains("kimya bilimi") -> 1
            cleanTopic.contains("atom") && !cleanTopic.contains("modern") -> 2
            cleanTopic.contains("periyodik") -> 3
            cleanTopic.contains("türler arası") || cleanTopic.contains("etkileşim") -> 4
            cleanTopic.contains("maddenin halleri") -> 5
            cleanTopic.contains("temel kanun") || cleanTopic.contains("mol") -> 6
            cleanTopic.contains("kimyasal tepkime") || cleanTopic.contains("hesaplama") -> 7
            cleanTopic.contains("karışım") -> 8
            cleanTopic.contains("asit") && !cleanTopic.contains("denge") -> 9
            cleanTopic.contains("modern atom") -> 10
            cleanTopic.contains("gazlar") -> 11
            cleanTopic.contains("sıvı çözelti") || cleanTopic.contains("çözünürlük") -> 12
            cleanTopic.contains("enerji") -> 13
            cleanTopic.contains("hız") -> 14
            cleanTopic.contains("denge") && !cleanTopic.contains("asit") -> 15
            cleanTopic.contains("asit-baz") || cleanTopic.contains("kçç") -> 16
            cleanTopic.contains("elektrokimya") || cleanTopic.contains("kimya ve elektrik") -> 17
            cleanTopic.contains("organik") || cleanTopic.contains("karbon") -> 18
            else -> 500
        }
    }

    /**
     * Sorts any list of topics for [subject] in strict pedagogical curriculum order so advanced
     * dependent topics (e.g. `Türev`) NEVER precede their foundational prerequisites (e.g. `Fonksiyonlar`).
     */
    fun sortTopicsByCurriculumOrder(subject: String, rawTopics: List<String>): List<String> {
        if (rawTopics.size <= 1) return rawTopics
        return rawTopics
            .withIndex()
            .sortedWith(
                compareBy<IndexedValue<String>> { canonicalTopicIndex(subject, it.value) }
                    .thenBy { it.index }
            )
            .map { it.value }
    }

    /**
     * Checks if [requestedTopic] has any prerequisite topic whose mastery in [studentTopicGoals]
     * is weak (`currentLevel in 0..2`). If a prerequisite foundation is NOT established ("zemin oturmamış"),
     * blocks advancing to [requestedTopic] and returns the prerequisite topic for reinforcement first.
     */
    fun enforcePrerequisiteFoundationGate(
        subject: String,
        requestedTopic: String,
        studentTopicGoals: List<TopicGoalEntity>
    ): PrerequisiteGateResult {
        val cleanRequested = requestedTopic.trim()
        if (cleanRequested.isBlank() || studentTopicGoals.isEmpty()) {
            return PrerequisiteGateResult(
                effectiveTopic = cleanRequested,
                originalTopic = cleanRequested,
                isGatedByPrerequisite = false
            )
        }

        // 0. Mark 88 Multi-Hop & Cross-Subject DAG check (covers Matematik, Geometri, Fizik, Kimya, Biyoloji, Türkçe, Edebiyat, Tarih, Coğrafya)
        val dagChain = TopicPrerequisiteGraph.resolvePrerequisiteChain(
            subject = subject,
            requestedTopic = cleanRequested,
            studentTopicGoals = studentTopicGoals,
            detectUnrecordedDirectPrereqs = false
        )
        if (dagChain.blockingWeakPrereq != null) {
            val prereq = dagChain.blockingWeakPrereq
            val crossSuffix = if (dagChain.isCrossSubjectDependency) " (${prereq.subjectFamily} Ön Koşulu)" else " • $cleanRequested Ön Koşulu"
            return PrerequisiteGateResult(
                effectiveTopic = "${prereq.canonicalName} (Temel Zemin Takviyesi$crossSuffix)",
                originalTopic = cleanRequested,
                isGatedByPrerequisite = true,
                missingPrerequisite = prereq.canonicalName,
                masteryLevel = dagChain.blockingGoalLevel
            )
        }

        val reqLower = cleanRequested.lowercase(TR_LOCALE)
        val subjectGoals = studentTopicGoals.filter { goal ->
            !goal.isDeleted && (
                goal.subject.contains(subject, ignoreCase = true) ||
                    subject.contains(goal.subject, ignoreCase = true) ||
                    (subject.contains("Mat", ignoreCase = true) && goal.subject.contains("Mat", ignoreCase = true))
                )
        }.ifEmpty { studentTopicGoals.filter { !it.isDeleted } }

        // 1. Check explicit prerequisite graph rules first
        for ((dependentKeywords, requiredPrereqs) in topicPrerequisites) {
            if (dependentKeywords.any { kw -> reqLower.contains(kw) }) {
                for (prereqName in requiredPrereqs) {
                    val prereqCore = prereqName.lowercase(TR_LOCALE).substringBefore(" (").trim()
                    val matchedWeakGoal = subjectGoals.firstOrNull { goal ->
                        val gTopic = goal.topic.lowercase(TR_LOCALE)
                        (gTopic.contains(prereqCore) || prereqCore.contains(gTopic)) &&
                            goal.currentLevel in 0..2
                    }
                    if (matchedWeakGoal != null) {
                        return PrerequisiteGateResult(
                            effectiveTopic = "${matchedWeakGoal.topic} (Temel Zemin Takviyesi • $cleanRequested Ön Koşulu)",
                            originalTopic = cleanRequested,
                            isGatedByPrerequisite = true,
                            missingPrerequisite = matchedWeakGoal.topic,
                            masteryLevel = matchedWeakGoal.currentLevel
                        )
                    }
                }
            }
        }

        // 2. Check if the requested topic itself is recorded in Konu Hakimiyeti
        val ownGoal = subjectGoals.firstOrNull { goal ->
            val gLower = goal.topic.lowercase(TR_LOCALE)
            reqLower.contains(gLower) || gLower.contains(reqLower.substringBefore(" (").trim())
        }

        return PrerequisiteGateResult(
            effectiveTopic = if (ownGoal != null && ownGoal.currentLevel in 0..2) {
                "$cleanRequested (Yoğun Pekiştirme • Hakimiyet ${ownGoal.currentLevel}/5)"
            } else {
                cleanRequested
            },
            originalTopic = cleanRequested,
            isGatedByPrerequisite = false,
            missingPrerequisite = null,
            masteryLevel = ownGoal?.currentLevel
        )
    }

    /**
     * Expands topics into [totalDays] daily episodes while:
     * 1. Sorting topics in canonical pedagogical sequence (`Fonksiyonlar -> Limit -> Türev -> İntegral`).
     * 2. Giving 2x–3x extra weight/days to topics with low mastery (`currentLevel <= 2`) in `Konu Hakimiyeti`.
     * 3. Enforcing prerequisite foundation gatekeeping so dependent topics do not start before weak prerequisites.
     */
    fun expandTopicsToDaysWithMastery(
        subject: String,
        topics: List<String>,
        totalDays: Int,
        studentTopicGoals: List<TopicGoalEntity> = emptyList()
    ): List<String> {
        val safeDays = totalDays.coerceAtLeast(1)
        if (topics.isEmpty()) return (1..safeDays).map { "$it. Gün Konu Anlatımı" }

        // 1. Canonical pedagogical sort
        val orderedTopics = sortTopicsByCurriculumOrder(subject, topics)

        if (studentTopicGoals.isEmpty()) {
            return expandTopicsToDays(orderedTopics, safeDays)
        }

        val subjectGoals = studentTopicGoals.filter { goal ->
            !goal.isDeleted && (
                goal.subject.contains(subject, ignoreCase = true) ||
                    subject.contains(goal.subject, ignoreCase = true) ||
                    (subject.contains("Mat", ignoreCase = true) && goal.subject.contains("Mat", ignoreCase = true))
                )
        }.ifEmpty { studentTopicGoals.filter { !it.isDeleted } }

        // 2. Build weighted sequence where weak topics (level 0..2) get extra reinforcement slots
        //    and any unestablished prerequisite is inserted before its dependent topic
        val weightedList = mutableListOf<String>()
        val reinforcedPrereqs = mutableSetOf<String>()

        for (rawTopic in orderedTopics) {
            val gate = enforcePrerequisiteFoundationGate(subject, rawTopic, subjectGoals)
            if (gate.isGatedByPrerequisite && gate.missingPrerequisite != null) {
                val prereqKey = gate.missingPrerequisite.lowercase(TR_LOCALE)
                if (reinforcedPrereqs.add(prereqKey)) {
                    weightedList.add("${gate.missingPrerequisite} (Temel Zemin Pekiştirme)")
                    weightedList.add("${gate.missingPrerequisite} (Ön Koşul Soru Tarama)")
                }
            }

            val topicLower = rawTopic.lowercase(TR_LOCALE).substringBefore(" (").trim()
            val matchedGoal = subjectGoals.firstOrNull { g ->
                val gLower = g.topic.lowercase(TR_LOCALE)
                topicLower.contains(gLower) || gLower.contains(topicLower)
            }
            val level = matchedGoal?.currentLevel

            when {
                level != null && level in 0..2 -> {
                    // Low mastery: don't let go of the topic — give 3 consecutive reinforcement steps
                    weightedList.add("$rawTopic (Temel Konu & Zemin)")
                    weightedList.add("$rawTopic (Pekiştirme Soru Çözümü)")
                    weightedList.add("$rawTopic (Eksik Kapatma Tarama)")
                }
                level == 3 -> {
                    weightedList.add("$rawTopic (Konu & Soru)")
                    weightedList.add("$rawTopic (Pekiştirme Testi)")
                }
                else -> {
                    weightedList.add(rawTopic)
                }
            }
        }

        return expandTopicsToDays(weightedList.ifEmpty { orderedTopics }, safeDays)
    }

    private fun expandTopicsToDays(topics: List<String>, totalDays: Int): List<String> {
        val safeDays = totalDays.coerceAtLeast(1)
        if (topics.isEmpty()) return (1..safeDays).map { "$it. Gün Konu Anlatımı" }
        return (0 until safeDays).map { idx ->
            val topicIdx = (idx * topics.size) / safeDays
            val topic = topics[topicIdx.coerceIn(0, topics.lastIndex)]
            val part = (idx % 2) + 1
            if (safeDays > topics.size * 1.3 && !topic.contains("Bölüm") && !topic.contains("Zemin") && !topic.contains("Pekiştirme")) {
                "$topic ($part. Bölüm)"
            } else {
                topic
            }
        }
    }

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun ensureLoaded(context: Context) {
        if (isLoaded) return
        synchronized(this) {
            if (isLoaded) return
            val appCtx = context.applicationContext
            _bindingsByResourceId.value = loadBindingsFromPrefs(appCtx)
            val savedWatchedId = prefs(appCtx).getLong(KEY_LAST_WATCHED_RESOURCE_ID, -1L)
            _lastWatchedResourceId.value = savedWatchedId.takeIf { it > 0L }
            isLoaded = true
        }
    }

    /**
     * Marks [resourceId] as the most recently video-watched book so the Dashboard Library card
     * highlights it first and offers a 1-tap direct video player launch button.
     */
    fun recordBookVideoWatched(context: Context, resourceId: Long) {
        if (resourceId <= 0L) return
        ensureLoaded(context)
        val appCtx = context.applicationContext
        _lastWatchedResourceId.value = resourceId
        prefs(appCtx).edit()
            .putLong(KEY_LAST_WATCHED_RESOURCE_ID, resourceId)
            .putLong(KEY_LAST_WATCHED_AT_MILLIS, System.currentTimeMillis())
            .apply()
    }

    /**
     * Extracts YouTube `(videoId, playlistId)` from any standard YouTube watch, short, embed, or playlist URL.
     */
    fun parseYouTubeUrlIds(rawUrl: String): Pair<String, String> {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return "" to ""
        var videoId = ""
        var playlistId = ""

        runCatching {
            val listMatch = Regex("""[?&]list=([a-zA-Z0-9_-]+)""").find(trimmed)
            if (listMatch != null) {
                playlistId = listMatch.groupValues[1]
            }
            val vMatch = Regex("""(?:v=|youtu\.be/|embed/|shorts/|live/)([a-zA-Z0-9_-]{11})""").find(trimmed)
            if (vMatch != null) {
                videoId = vMatch.groupValues[1]
            }
        }
        return videoId to playlistId
    }

    /**
     * Matches [bookTitle] and [subject] strictly against brand/educator keywords in [BuiltInCampCatalog].
     * Never falls back to a different educator's brand if the book belongs to another publisher/teacher.
     */
    fun findMatchingBrandTemplate(bookTitle: String, subject: String): CampCatalogTemplate? {
        val hay = "$bookTitle $subject".lowercase(TR_LOCALE)
        return BuiltInCampCatalog.firstOrNull { tpl ->
            tpl.matchKeywords.any { kw -> hay.contains(kw.lowercase(TR_LOCALE)) }
        }
    }

    private fun safeLoadGoalsOffMainThread(context: Context): List<TopicGoalEntity> {
        val isMainThread = runCatching {
            android.os.Looper.getMainLooper()?.thread == Thread.currentThread()
        }.getOrDefault(false)
        if (isMainThread) return emptyList()
        return runCatching {
            SharkMentorDatabase.getDatabase(context.applicationContext).goalsDao().getAllTopicsRaw()
        }.getOrDefault(emptyList())
    }

    /**
     * Resolves the saved/verified [ResourceCampBinding] for [resource].
     * Mark 62: NEVER fabricates fake video camps, random topic orders, or invented day counts
     * for books without verified video support. If no verified video playlist/link is bound yet,
     * returns an honest non-video binding (`hasVerifiedVideoSupport = false`).
     */
    fun resolveCampForResource(
        context: Context,
        resource: ResourceEntity,
        studentTopicGoals: List<TopicGoalEntity> = emptyList()
    ): ResourceCampBinding {
        ensureLoaded(context)

        _bindingsByResourceId.value[resource.id]?.let { saved ->
            val safeTotal = saved.totalDays.coerceAtLeast(saved.episodes.size.coerceAtLeast(1))
            val safeCurrent = saved.currentDay.coerceIn(1, safeTotal)
            return saved.copy(
                resourceTitle = resource.title.ifBlank { saved.resourceTitle },
                subject = resource.subject.ifBlank { saved.subject },
                totalDays = safeTotal,
                currentDay = safeCurrent
            )
        }

        val cleanBookTitle = resource.title.trim().ifBlank { resource.subject }
        val honestUnits = resource.totalUnits.coerceAtLeast(1)
        val honestCurrent = (resource.completedUnits + 1).coerceIn(1, honestUnits)
        return ResourceCampBinding(
            resourceId = resource.id,
            resourceTitle = resource.title,
            subject = resource.subject,
            campTitle = cleanBookTitle,
            instructor = "",
            totalDays = honestUnits,
            currentDay = honestCurrent,
            episodes = emptyList(),
            isAutoMatched = false,
            hasVerifiedVideoSupport = false,
            isFromRealPlaylist = false,
            videoCheckCompleted = false
        )
    }

    /**
     * Returns true ONLY if [resource] currently has a verified real YouTube playlist or video bound.
     */
    fun hasVerifiedVideoForResource(context: Context, resource: ResourceEntity): Boolean {
        ensureLoaded(context)
        val b = _bindingsByResourceId.value[resource.id] ?: return false
        return b.hasVerifiedVideoSupport && (
            b.episodes.any { it.videoId.length == 11 } ||
                b.videoId.length == 11 ||
                b.playlistId.isNotBlank()
            )
    }

    /**
     * Resolves a verified playable `(campTitle, CampDayEpisode)` ONLY when the matched library book
     * has real verified video support. Returns `null` if no verified video exists so the UI does NOT
     * display fake video buttons or fabricated episodes.
     */
    fun resolveVerifiedCampEpisodeForTask(
        context: Context,
        subject: String,
        topic: String,
        taskTitle: String = "",
        dayHint: Int = 1,
        libraryResources: List<ResourceEntity> = emptyList(),
        preferredResource: ResourceEntity? = null,
        studentTopicGoals: List<TopicGoalEntity> = emptyList()
    ): Pair<String, CampDayEpisode>? {
        ensureLoaded(context)
        val cleanSubj = subject.trim().ifBlank { "Genel" }
        val rawTopic = topic.trim().ifBlank { taskTitle.trim() }.ifBlank { cleanSubj }

        val targetResource = preferredResource ?: libraryResources.firstOrNull { res ->
            val hasVideo = hasVerifiedVideoForResource(context, res)
            hasVideo && (
                res.subject.contains(cleanSubj, ignoreCase = true) ||
                    cleanSubj.contains(res.subject, ignoreCase = true) ||
                    rawTopic.contains(res.title, ignoreCase = true)
                )
        }
        val matchingBinding = targetResource?.let { _bindingsByResourceId.value[it.id] }
            ?.takeIf { it.hasVerifiedVideoSupport }
            ?: _bindingsByResourceId.value.values.firstOrNull {
                it.hasVerifiedVideoSupport && (
                    it.subject.contains(cleanSubj, ignoreCase = true) ||
                        cleanSubj.contains(it.subject, ignoreCase = true)
                    )
            }
            ?: return null

        val explicitDay = Regex("""(\d{1,3})\.\s*(?:[Gg]ün|[Dd]ers|[Vv]ideo)""").find("$rawTopic $taskTitle")
            ?.groupValues?.getOrNull(1)?.toIntOrNull()

        val coreTopic = rawTopic.substringBefore(" (").substringAfter(":").trim()
        val matchedEpisode = when {
            explicitDay != null -> matchingBinding.episodes.firstOrNull { it.dayNumber == explicitDay }
            coreTopic.length >= 3 -> matchingBinding.episodes.firstOrNull { ep ->
                val epCore = ep.topicTitle.substringBefore(" (").trim()
                epCore.contains(coreTopic, ignoreCase = true) ||
                    coreTopic.contains(epCore, ignoreCase = true)
            }
            else -> null
        } ?: matchingBinding.currentEpisode()

        if (matchedEpisode.videoId.length != 11 && matchedEpisode.playlistId.isBlank()) {
            return null
        }
        return matchingBinding.campTitle to matchedEpisode
    }

    /**
     * Resolves a [CampDayEpisode] for a weekly plan task or studio launch.
     * Prefers verified real playlist episodes verbatim (never overwriting real video titles/IDs).
     */
    fun resolveCampEpisodeForTask(
        context: Context,
        subject: String,
        topic: String,
        taskTitle: String = "",
        dayHint: Int = 1,
        libraryResources: List<ResourceEntity> = emptyList(),
        preferredResource: ResourceEntity? = null,
        studentTopicGoals: List<TopicGoalEntity> = emptyList()
    ): Pair<String, CampDayEpisode> {
        resolveVerifiedCampEpisodeForTask(
            context = context,
            subject = subject,
            topic = topic,
            taskTitle = taskTitle,
            dayHint = dayHint,
            libraryResources = libraryResources,
            preferredResource = preferredResource,
            studentTopicGoals = studentTopicGoals
        )?.let { return it }

        ensureLoaded(context)
        val cleanSubj = subject.trim().ifBlank { "Matematik" }
        val rawTopic = topic.trim().ifBlank { taskTitle.trim() }.ifBlank { cleanSubj }
        val effectiveGoals = studentTopicGoals.ifEmpty { safeLoadGoalsOffMainThread(context) }
        val gateResult = enforcePrerequisiteFoundationGate(cleanSubj, rawTopic, effectiveGoals)
        val cleanTopic = gateResult.effectiveTopic
        val explicitDay = Regex("""(\d{1,3})\.\s*(?:[Gg]ün|[Dd]ers)""").find("$rawTopic $taskTitle")
            ?.groupValues?.getOrNull(1)?.toIntOrNull()

        val dayNum = explicitDay ?: dayHint.coerceAtLeast(1)
        val coreTopic = cleanTopic.substringBefore(" (").trim()
        val bookName = preferredResource?.title?.trim().orEmpty().ifBlank { cleanSubj }
        return bookName to CampDayEpisode(
            dayNumber = dayNum,
            topicTitle = cleanTopic,
            searchQuery = "$bookName $cleanSubj $coreTopic".trim()
        )
    }

    /**
     * Saves or updates a verified camp binding for [resource].
     * When [realEpisodes] are provided (fetched directly from YouTube playlist), preserves EVERY real
     * episode's exact order, real `videoId`, real cleaned title, and exact episode count without
     * fabricating or reordering topics.
     */
    fun saveResourceCampBinding(
        context: Context,
        resource: ResourceEntity,
        campTitle: String,
        instructor: String,
        totalDays: Int,
        currentDay: Int,
        youtubeUrl: String,
        customDayTopics: List<String> = emptyList(),
        realEpisodes: List<CampDayEpisode> = emptyList(),
        isFromRealPlaylist: Boolean = realEpisodes.isNotEmpty(),
        isAutoMatched: Boolean = false,
        hasDirectBookPlaylist: Boolean = isFromRealPlaylist,
        discoveryStatusMessage: String = "",
        candidatePlaylists: List<BookVideoCandidate>? = null
    ): ResourceCampBinding {
        ensureLoaded(context)
        val trimmedUrl = youtubeUrl.trim()
        val (parsedVideoId, parsedPlaylistId) = parseYouTubeUrlIds(trimmedUrl)
        val cleanInstructor = instructor.trim().ifBlank { resource.title.trim().ifBlank { resource.subject } }

        val finalEpisodes: List<CampDayEpisode>
        val safeDays: Int
        val safeCurrent: Int

        if (realEpisodes.isNotEmpty()) {
            safeDays = realEpisodes.size
            safeCurrent = currentDay.coerceIn(1, safeDays)
            finalEpisodes = realEpisodes.mapIndexed { idx, ep ->
                val day = idx + 1
                ep.copy(
                    dayNumber = day,
                    playlistId = ep.playlistId.ifBlank { parsedPlaylistId },
                    customUrl = ep.customUrl.ifBlank {
                        if (ep.videoId.length == 11) "https://www.youtube.com/watch?v=${ep.videoId}" else trimmedUrl
                    },
                    isCompleted = day < safeCurrent
                )
            }
        } else if (parsedVideoId.length == 11 && parsedPlaylistId.isBlank()) {
            // Single direct YouTube video attached by user
            val topic = customDayTopics.firstOrNull()?.takeIf { it.isNotBlank() }
                ?: campTitle.trim().ifBlank { resource.title }
            safeDays = 1
            safeCurrent = 1
            finalEpisodes = listOf(
                CampDayEpisode(
                    dayNumber = 1,
                    topicTitle = topic,
                    videoId = parsedVideoId,
                    playlistId = "",
                    customUrl = trimmedUrl,
                    searchQuery = "$cleanInstructor ${resource.subject} $topic".trim(),
                    isCompleted = false
                )
            )
        } else {
            val cleanedCustom = customDayTopics.map { it.trim() }.filter { it.isNotBlank() }
            safeDays = if (cleanedCustom.isNotEmpty()) {
                cleanedCustom.size.coerceIn(1, 120)
            } else {
                totalDays.coerceIn(1, 120)
            }
            safeCurrent = currentDay.coerceIn(1, safeDays)
            val existingBinding = _bindingsByResourceId.value[resource.id]
            val existingByDay = existingBinding?.episodes?.associateBy { it.dayNumber }.orEmpty()

            finalEpisodes = (1..safeDays).map { d ->
                val prev = existingByDay[d]
                val topic = cleanedCustom.getOrElse(d - 1) {
                    prev?.topicTitle?.takeIf { it.isNotBlank() } ?: "${resource.subject} • $d. Ders"
                }
                val coreTopic = topic.substringBefore(" (").trim()
                val preservedVideoId = when {
                    prev != null && prev.videoId.length == 11 && (parsedPlaylistId.isBlank() || prev.playlistId == parsedPlaylistId) -> prev.videoId
                    safeDays == 1 && parsedVideoId.length == 11 -> parsedVideoId
                    else -> ""
                }
                CampDayEpisode(
                    dayNumber = d,
                    topicTitle = topic,
                    videoId = preservedVideoId,
                    playlistId = parsedPlaylistId,
                    customUrl = if (preservedVideoId.length == 11) "https://www.youtube.com/watch?v=$preservedVideoId" else trimmedUrl,
                    searchQuery = "$cleanInstructor ${resource.subject} $coreTopic".trim(),
                    isCompleted = d < safeCurrent
                )
            }
        }

        val hasVerifiedVideo = parsedVideoId.length == 11 ||
            parsedPlaylistId.isNotBlank() ||
            finalEpisodes.any { it.videoId.length == 11 || it.playlistId.isNotBlank() }

        val effectiveFirstVideoId = finalEpisodes.firstOrNull { it.videoId.length == 11 }?.videoId
            ?: parsedVideoId
        val existingCandidates = _bindingsByResourceId.value[resource.id]?.candidatePlaylists.orEmpty()

        val binding = ResourceCampBinding(
            resourceId = resource.id,
            resourceTitle = resource.title,
            subject = resource.subject,
            campTitle = campTitle.trim().ifBlank { resource.title.trim().ifBlank { resource.subject } },
            instructor = cleanInstructor,
            totalDays = safeDays,
            currentDay = safeCurrent,
            youtubeUrl = trimmedUrl,
            videoId = effectiveFirstVideoId,
            playlistId = parsedPlaylistId.ifBlank { finalEpisodes.firstOrNull()?.playlistId.orEmpty() },
            episodes = finalEpisodes,
            isAutoMatched = isAutoMatched,
            hasVerifiedVideoSupport = hasVerifiedVideo,
            isFromRealPlaylist = isFromRealPlaylist,
            videoCheckCompleted = true,
            hasDirectBookPlaylist = hasDirectBookPlaylist,
            discoveryStatusMessage = discoveryStatusMessage,
            candidatePlaylists = candidatePlaylists ?: existingCandidates
        )

        val updated = _bindingsByResourceId.value.toMutableMap()
        updated[resource.id] = binding
        _bindingsByResourceId.value = updated
        persistBindingsToPrefs(context.applicationContext, updated)
        return binding
    }

    /**
     * Explicitly removes video camp support for [resource] and caches `hasVerifiedVideoSupport = false`
     * while optionally preserving selectable subject-camp [candidatePlaylists] and an honest [statusMessage].
     */
    fun clearResourceVideoBinding(
        context: Context,
        resource: ResourceEntity,
        statusMessage: String = "",
        candidatePlaylists: List<BookVideoCandidate> = emptyList()
    ): ResourceCampBinding {
        ensureLoaded(context)
        val cleanUnits = resource.totalUnits.coerceAtLeast(1)
        val cleared = ResourceCampBinding(
            resourceId = resource.id,
            resourceTitle = resource.title,
            subject = resource.subject,
            campTitle = resource.title.trim().ifBlank { resource.subject },
            instructor = "",
            totalDays = cleanUnits,
            currentDay = (resource.completedUnits + 1).coerceIn(1, cleanUnits),
            youtubeUrl = "",
            videoId = "",
            playlistId = "",
            episodes = emptyList(),
            isAutoMatched = false,
            hasVerifiedVideoSupport = false,
            isFromRealPlaylist = false,
            videoCheckCompleted = true,
            hasDirectBookPlaylist = false,
            discoveryStatusMessage = statusMessage,
            candidatePlaylists = candidatePlaylists
        )
        val updated = _bindingsByResourceId.value.toMutableMap()
        updated[resource.id] = cleared
        _bindingsByResourceId.value = updated
        persistBindingsToPrefs(context.applicationContext, updated)
        return cleared
    }

    /**
     * Advances [resource]'s current camp episode by 1 (or jumps to [targetDay] if specified)
     * while strictly preserving every real episode's `videoId` and `topicTitle`.
     */
    fun advanceCampDay(
        context: Context,
        resource: ResourceEntity,
        targetDay: Int? = null
    ): ResourceCampBinding {
        ensureLoaded(context)
        val current = resolveCampForResource(context, resource)
        val safeTotal = current.totalDays.coerceAtLeast(current.episodes.size.coerceAtLeast(1))
        val nextDay = (targetDay ?: (current.currentDay + 1)).coerceIn(1, safeTotal)
        val updatedEpisodes = current.episodes.map { ep ->
            ep.copy(isCompleted = ep.dayNumber < nextDay)
        }
        val nextBinding = current.copy(
            currentDay = nextDay,
            episodes = updatedEpisodes
        )
        val updated = _bindingsByResourceId.value.toMutableMap()
        updated[resource.id] = nextBinding
        _bindingsByResourceId.value = updated
        persistBindingsToPrefs(context.applicationContext, updated)
        recordBookVideoWatched(context, resource.id)
        return nextBinding
    }

    /**
     * Pure helper that removes a single imported playlist episode and re-indexes remaining episodes `1..N`.
     */
    fun removeEpisodeAndReindex(
        episodes: List<CampDayEpisode>,
        targetDayNumber: Int,
        targetVideoId: String = ""
    ): List<CampDayEpisode> {
        if (episodes.isEmpty()) return emptyList()
        var removed = false
        val filtered = episodes.filter { ep ->
            if (removed) {
                true
            } else {
                val match = when {
                    targetVideoId.isNotBlank() && ep.videoId == targetVideoId && ep.dayNumber == targetDayNumber -> true
                    ep.dayNumber == targetDayNumber && (targetVideoId.isBlank() || ep.videoId.isBlank()) -> true
                    else -> false
                }
                if (match) {
                    removed = true
                    false
                } else {
                    true
                }
            }
        }.let { firstPass ->
            if (removed || targetVideoId.isBlank()) {
                firstPass
            } else {
                var fallbackRemoved = false
                episodes.filter { ep ->
                    if (!fallbackRemoved && ep.videoId == targetVideoId) {
                        fallbackRemoved = true
                        false
                    } else {
                        true
                    }
                }
            }
        }
        return filtered.mapIndexed { index, ep ->
            ep.copy(dayNumber = index + 1)
        }
    }

    /**
     * Removes a single episode from a saved [ResourceCampBinding] and persists the updated sequence.
     */
    fun removeEpisodeFromBinding(
        context: Context,
        resourceId: Long,
        episode: CampDayEpisode
    ): ResourceCampBinding? {
        ensureLoaded(context)
        val existing = _bindingsByResourceId.value[resourceId] ?: return null
        val reindexed = removeEpisodeAndReindex(
            episodes = existing.episodes,
            targetDayNumber = episode.dayNumber,
            targetVideoId = episode.videoId
        )
        val newTotal = reindexed.size.coerceAtLeast(1)
        val newCurrent = existing.currentDay.coerceIn(1, newTotal)
        val normalizedEpisodes = reindexed.map { ep ->
            ep.copy(isCompleted = ep.dayNumber < newCurrent)
        }
        val nextBinding = existing.copy(
            totalDays = newTotal,
            currentDay = newCurrent,
            videoId = normalizedEpisodes.firstOrNull()?.videoId.orEmpty(),
            episodes = normalizedEpisodes,
            hasVerifiedVideoSupport = normalizedEpisodes.isNotEmpty()
        )
        val updated = _bindingsByResourceId.value.toMutableMap()
        updated[resourceId] = nextBinding
        _bindingsByResourceId.value = updated
        persistBindingsToPrefs(context.applicationContext, updated)
        return nextBinding
    }

    /**
     * Uses Gemini AI (with canonical curriculum ordering and topic mastery post-processing)
     * to slice a book/camp into [totalDays] structured daily topics.
     */
    suspend fun generateDailyCampTopicsWithAi(
        context: Context,
        bookTitle: String,
        subject: String,
        instructor: String,
        totalDays: Int
    ): List<String> = withContext(Dispatchers.IO) {
        val safeDays = totalDays.coerceIn(3, 90)
        val effectiveGoals = runCatching {
            SharkMentorDatabase.getDatabase(context.applicationContext).goalsDao().getAllTopicsRaw()
        }.getOrDefault(emptyList())
        val compass = CoachingEngine.buildAiSystemCompassPrompt(context)
        val canonicalList = canonicalCurriculumForSubject(subject, bookTitle)
        val canonicalHint = if (canonicalList.isNotEmpty()) {
            "Dersin pedagojik konu sırası: ${canonicalList.joinToString(" -> ")}"
        } else ""

        val prompt = """
            Kaynak Kitap / Kamp: "$bookTitle" ($subject - Eğitmen/Yayın: $instructor)
            $canonicalHint
            Bu kampı tam $safeDays güne pedagojik müfredat sırasını kesinlikle bozmadan böl (Örn: Fonksiyonlar bitmeden asla Limit/Türev/İntegral yazma).
            Öğrencinin hakimiyet seviyesi düşük konularına daha fazla gün ayır.
            Her satırda sadece o günün konu başlığını yaz (1. Gün numaralandırması koymadan, sadece konu adı).
            Toplam $safeDays satır döndür. Açıklama veya emoji yazma.
        """.trimIndent()

        val aiLines = runCatching {
            val resText = com.example.sharkmentor.core.ai.MultiProviderAiClient.executeUnifiedTextPrompt(
                context = context,
                systemPrompt = compass,
                userPrompt = prompt,
                temperature = 0.25f,
                maxTokens = 2048,
                timeoutMs = 15_000L,
                forceBuiltInOnly = true
            )
            resText
                .lines()
                .map { line ->
                    line.trim()
                        .replace(Regex("""^\d+[\.\)\-\s]+([Gg]ün[\s:\-]*)?"""), "")
                        .trim()
                }
                .filter { it.length >= 3 }
        }.getOrDefault(emptyList())

        if (aiLines.size >= 3) {
            return@withContext expandTopicsToDaysWithMastery(
                subject = subject,
                topics = aiLines,
                totalDays = safeDays,
                studentTopicGoals = effectiveGoals
            )
        }

        defaultTopicsForSubject(subject, safeDays, effectiveGoals)
    }

    /**
     * Distributes 7 consecutive camp days starting from [binding.currentDay] for a SINGLE selected
     * book into the student's active weekly plan folder in Room (`planDao()`), replacing any older
     * tasks of that same camp so multiple books are not chaotically tangled together.
     */
    suspend fun distributeCampToWeeklyPlan(
        context: Context,
        binding: ResourceCampBinding,
        targetQuestionsPerDay: Int = 35
    ): Int = withContext(Dispatchers.IO) {
        val db = SharkMentorDatabase.getDatabase(context.applicationContext)
        val planDao = db.planDao()
        val effectiveGoals = runCatching { db.goalsDao().getAllTopicsRaw() }.getOrDefault(emptyList())

        val existingFolders = planDao.getAllFoldersSync()
        val activeFolder = existingFolders.firstOrNull() ?: PlanFolderEntity(
            id = UUID.randomUUID().toString(),
            title = "Bu Haftanın Kamp Planı"
        ).also { planDao.insertFolder(it) }

        val startDay = binding.currentDay.coerceIn(1, binding.totalDays.coerceAtLeast(1))
        val newTasks = mutableListOf<PlanEntity>()

        for (dayOfWeek in 1..7) {
            val campDayNum = startDay + (dayOfWeek - 1)
            if (campDayNum > binding.totalDays) break
            val ep = binding.episodes.firstOrNull { it.dayNumber == campDayNum }
                ?: CampDayEpisode(
                    dayNumber = campDayNum,
                    topicTitle = "${binding.resourceTitle.ifBlank { binding.subject }} • $campDayNum. Bölüm"
                )
            val resolvedTopic = if (binding.isFromRealPlaylist) {
                ep.topicTitle
            } else {
                enforcePrerequisiteFoundationGate(
                    subject = binding.subject,
                    requestedTopic = ep.topicTitle,
                    studentTopicGoals = effectiveGoals
                ).effectiveTopic
            }

            val labelWord = if (binding.hasVerifiedVideoSupport) "Ders" else "Bölüm"
            val taskTopic = "${binding.campTitle} • ${ep.dayNumber}. $labelWord: $resolvedTopic"
            val entity = PlanEntity(
                id = UUID.randomUUID().toString(),
                folderId = activeFolder.id,
                title = taskTopic,
                subject = binding.subject,
                topic = taskTopic,
                dayOfWeek = dayOfWeek,
                scheduledTime = "Esnek • 90 dk",
                targetQuestions = targetQuestionsPerDay.coerceAtLeast(30),
                isCompleted = false,
                orderIndex = dayOfWeek
            )
            newTasks.add(entity)
        }
        if (newTasks.isNotEmpty()) {
            planDao.insertTasks(newTasks)
        }
        newTasks.size
    }

    private fun defaultTopicsForSubject(
        subject: String,
        totalDays: Int,
        studentTopicGoals: List<TopicGoalEntity> = emptyList()
    ): List<String> {
        val canonical = canonicalCurriculumForSubject(subject)
        return if (canonical.isNotEmpty()) {
            expandTopicsToDaysWithMastery(subject, canonical, totalDays, studentTopicGoals)
        } else {
            (1..totalDays.coerceAtLeast(1)).map { "$subject • $it. Gün Konu & Soru" }
        }
    }

    private fun loadBindingsFromPrefs(context: Context): Map<Long, ResourceCampBinding> {
        val raw = prefs(context).getString(KEY_BINDINGS_JSON, null) ?: return emptyMap()
        return runCatching {
            val arr = JSONArray(raw)
            val map = LinkedHashMap<Long, ResourceCampBinding>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val resId = obj.optLong("resourceId", -1L)
                if (resId <= 0L) continue
                val epsArr = obj.optJSONArray("episodes")
                val episodes = mutableListOf<CampDayEpisode>()
                if (epsArr != null) {
                    for (j in 0 until epsArr.length()) {
                        val eObj = epsArr.optJSONObject(j) ?: continue
                        episodes.add(
                            CampDayEpisode(
                                dayNumber = eObj.optInt("dayNumber", j + 1),
                                topicTitle = eObj.optString("topicTitle", ""),
                                videoId = eObj.optString("videoId", ""),
                                playlistId = eObj.optString("playlistId", ""),
                                customUrl = eObj.optString("customUrl", ""),
                                searchQuery = eObj.optString("searchQuery", ""),
                                isCompleted = eObj.optBoolean("isCompleted", false),
                                mappedTopic = eObj.optString("mappedTopic", ""),
                                isQuestionSolvingVideo = eObj.optBoolean("isQuestionSolvingVideo", false)
                            )
                        )
                    }
                }
                val candArr = obj.optJSONArray("candidatePlaylists")
                val candidates = mutableListOf<BookVideoCandidate>()
                if (candArr != null) {
                    for (j in 0 until candArr.length()) {
                        val cObj = candArr.optJSONObject(j) ?: continue
                        val pid = cObj.optString("playlistId", "")
                        if (pid.isBlank()) continue
                        candidates.add(
                            BookVideoCandidate(
                                playlistId = pid,
                                title = cObj.optString("title", ""),
                                channelName = cObj.optString("channelName", ""),
                                videoCount = cObj.optInt("videoCount", 0),
                                isDirectBookMatch = cObj.optBoolean("isDirectBookMatch", true),
                                isRecommended = cObj.optBoolean("isRecommended", j == 0),
                                descriptionNote = cObj.optString("descriptionNote", "")
                            )
                        )
                    }
                }
                val videoId = obj.optString("videoId", "")
                val playlistId = obj.optString("playlistId", "")
                val isAutoMatched = obj.optBoolean("isAutoMatched", false)
                val hasRealMedia = videoId.length == 11 ||
                    playlistId.isNotBlank() ||
                    episodes.any { it.videoId.length == 11 || it.playlistId.isNotBlank() }
                val hasVerified = if (obj.has("hasVerifiedVideoSupport")) {
                    obj.optBoolean("hasVerifiedVideoSupport", false) && hasRealMedia
                } else {
                    !isAutoMatched && hasRealMedia
                }
                val isFromRealPl = if (obj.has("isFromRealPlaylist")) {
                    obj.optBoolean("isFromRealPlaylist", false)
                } else {
                    playlistId.isNotBlank() && episodes.any { it.videoId.length == 11 }
                }
                val checkDone = if (obj.has("videoCheckCompleted")) {
                    obj.optBoolean("videoCheckCompleted", false)
                } else {
                    hasVerified
                }
                val hasDirect = obj.optBoolean("hasDirectBookPlaylist", hasVerified)
                map[resId] = ResourceCampBinding(
                    resourceId = resId,
                    resourceTitle = obj.optString("resourceTitle", ""),
                    subject = obj.optString("subject", ""),
                    campTitle = obj.optString("campTitle", ""),
                    instructor = obj.optString("instructor", ""),
                    totalDays = obj.optInt("totalDays", episodes.size.coerceAtLeast(1)),
                    currentDay = obj.optInt("currentDay", 1),
                    youtubeUrl = obj.optString("youtubeUrl", ""),
                    videoId = videoId,
                    playlistId = playlistId,
                    episodes = episodes,
                    isAutoMatched = isAutoMatched,
                    hasVerifiedVideoSupport = hasVerified,
                    isFromRealPlaylist = isFromRealPl,
                    videoCheckCompleted = checkDone,
                    hasDirectBookPlaylist = hasDirect,
                    discoveryStatusMessage = obj.optString("discoveryStatusMessage", ""),
                    candidatePlaylists = candidates,
                    skippedIntroCount = obj.optInt("skippedIntroCount", 0)
                )
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun persistBindingsToPrefs(context: Context, bindings: Map<Long, ResourceCampBinding>) {
        val arr = JSONArray()
        bindings.values.forEach { b ->
            val obj = JSONObject()
            obj.put("resourceId", b.resourceId)
            obj.put("resourceTitle", b.resourceTitle)
            obj.put("subject", b.subject)
            obj.put("campTitle", b.campTitle)
            obj.put("instructor", b.instructor)
            obj.put("totalDays", b.totalDays)
            obj.put("currentDay", b.currentDay)
            obj.put("youtubeUrl", b.youtubeUrl)
            obj.put("videoId", b.videoId)
            obj.put("playlistId", b.playlistId)
            obj.put("isAutoMatched", b.isAutoMatched)
            obj.put("hasVerifiedVideoSupport", b.hasVerifiedVideoSupport)
            obj.put("isFromRealPlaylist", b.isFromRealPlaylist)
            obj.put("videoCheckCompleted", b.videoCheckCompleted)
            obj.put("hasDirectBookPlaylist", b.hasDirectBookPlaylist)
            obj.put("discoveryStatusMessage", b.discoveryStatusMessage)
            obj.put("skippedIntroCount", b.skippedIntroCount)
            val epsArr = JSONArray()
            b.episodes.forEach { ep ->
                val eObj = JSONObject()
                eObj.put("dayNumber", ep.dayNumber)
                eObj.put("topicTitle", ep.topicTitle)
                eObj.put("videoId", ep.videoId)
                eObj.put("playlistId", ep.playlistId)
                eObj.put("customUrl", ep.customUrl)
                eObj.put("searchQuery", ep.searchQuery)
                eObj.put("isCompleted", ep.isCompleted)
                eObj.put("mappedTopic", ep.mappedTopic)
                eObj.put("isQuestionSolvingVideo", ep.isQuestionSolvingVideo)
                epsArr.put(eObj)
            }
            obj.put("episodes", epsArr)
            val candArr = JSONArray()
            b.candidatePlaylists.forEach { c ->
                candArr.put(JSONObject().apply {
                    put("playlistId", c.playlistId)
                    put("title", c.title)
                    put("channelName", c.channelName)
                    put("videoCount", c.videoCount)
                    put("isDirectBookMatch", c.isDirectBookMatch)
                    put("isRecommended", c.isRecommended)
                    put("descriptionNote", c.descriptionNote)
                })
            }
            obj.put("candidatePlaylists", candArr)
            arr.put(obj)
        }
        prefs(context).edit().putString(KEY_BINDINGS_JSON, arr.toString()).apply()
    }

    // ── Mark 60: Direct YouTube Video Auto-Resolution, Transcript Window & Ad-Blocker Filter ──

    private const val VIDEO_CACHE_PREFS = "shark_mark60_video_cache_prefs"
    private const val YT_DESKTOP_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

    private data class TranscriptLine(val startSec: Int, val text: String)

    // Small bounded LRU cache (max 10 videos) to keep RAM usage minimal on low-end devices
    private val transcriptCache = object : LinkedHashMap<String, List<TranscriptLine>>(12, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<TranscriptLine>>?): Boolean = size > 10
    }

    private val AD_BLOCK_HOST_PATTERNS = listOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google",
        "googleads.g.doubleclick.net",
        "pagead2.googlesyndication.com",
        "tpc.googlesyndication.com",
        "fundingchoicesmessages.google.com",
        "s0.2mdn.net",
        "ad.doubleclick.net",
        "static.doubleclick.net",
        "ads.youtube.com",
        "google-analytics.com",
        "googletagmanager.com"
    )

    private val AD_BLOCK_PATH_PATTERNS = listOf(
        "/pagead/",
        "/api/stats/ads",
        "/get_midroll_info",
        "/ptracking",
        "/youtubei/v1/log_event",
        "adformat=",
        "&ad_type=",
        "?ad_type=",
        "&oad=",
        "/pcs/activeview",
        "/generate_204"
    )

    /**
     * Opera-style YouTube ad & tracker network classifier.
     * Blocks ad-serving hosts and YouTube ad/telemetry endpoints while NEVER blocking legitimate
     * video stream playback (`googlevideo.com/videoplayback`), thumbnails (`ytimg.com`), or embeds.
     */
    fun isAdOrTrackerUrl(rawUrl: String): Boolean {
        val lower = rawUrl.trim().lowercase(Locale.ROOT)
        if (lower.isBlank()) return false
        val host = runCatching { java.net.URI(lower).host.orEmpty() }.getOrDefault("")
        if (AD_BLOCK_HOST_PATTERNS.any { host.contains(it) }) return true
        // Never block main video playback media streams on googlevideo.com unless marked as an ad request
        if (host.contains("googlevideo.com")) {
            return lower.contains("&ctier=l") || lower.contains("oad=") || lower.contains("adformat=")
        }
        return AD_BLOCK_PATH_PATTERNS.any { lower.contains(it) }
    }

    /**
     * Extracts a mentioned playback timestamp (in seconds) from a student's question.
     * Supports formats like `"4.5 dakika"`, `"4,5 dk"`, `"4:30"`, `"1:04:15"`, `"4 dk 20 sn"`, `"12. dakikadaki"`.
     */
    fun extractMentionedTimestampSeconds(question: String): Int? {
        val text = question.trim().lowercase(TR_LOCALE)
        if (text.isBlank()) return null

        // 1. hh:mm:ss or mm:ss (e.g. "1:04:20" or "4:30")
        val hmsMatch = Regex("""\b(\d{1,2}):(\d{2})(?::(\d{2}))?\b""").find(text)
        if (hmsMatch != null) {
            val a = hmsMatch.groupValues[1].toIntOrNull() ?: 0
            val b = hmsMatch.groupValues[2].toIntOrNull() ?: 0
            val c = hmsMatch.groupValues[3].toIntOrNull()
            return if (c != null) (a * 3600) + (b * 60) + c else (a * 60) + b
        }

        // 2. "X dk Y sn" / "X dakika Y saniye"
        val minSecMatch = Regex("""\b(\d{1,3})\s*(?:dk|dakika)\.?\s*(\d{1,2})\s*(?:sn|saniye)\b""").find(text)
        if (minSecMatch != null) {
            val mins = minSecMatch.groupValues[1].toIntOrNull() ?: 0
            val secs = minSecMatch.groupValues[2].toIntOrNull() ?: 0
            return (mins * 60) + secs
        }

        // 3. Decimal or integer minutes: "4.5 dakikadaki", "4,5 dk", "12. dakikada"
        val decMinMatch = Regex("""\b(\d{1,3}(?:[.,]\d{1,2})?)\s*\.?\s*(?:dakika\w*|dk\w*)\b""").find(text)
        if (decMinMatch != null) {
            val rawNum = decMinMatch.groupValues[1].replace(',', '.')
            val minsFloat = rawNum.toDoubleOrNull()
            if (minsFloat != null && minsFloat >= 0.0) {
                return kotlin.math.round(minsFloat * 60.0).toInt()
            }
        }

        // 4. Standalone seconds: "95 saniye" / "45. sn"
        val secOnlyMatch = Regex("""\b(\d{1,4})\s*\.?\s*(?:saniye\w*|sn)\b""").find(text)
        if (secOnlyMatch != null) {
            return secOnlyMatch.groupValues[1].toIntOrNull()
        }

        return null
    }

    fun formatSecondsAsTimestamp(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val h = safe / 3600
        val m = (safe % 3600) / 60
        val s = safe % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
    }

    // ── Mark 62: Real Playlist Ingestion, Intro Video Filter & Strict Relevance Verification ──

    private val INTRO_VIDEO_KEYWORDS = listOf(
        "tanitim",
        "kamp tanit",
        "kitap tanit",
        "kitap inceleme",
        "vdd inceleme",
        "kaynak inceleme",
        "fragman",
        "teaser",
        "duyuru",
        "on soz",
        "onsoz",
        "basliyoruz",
        "basliyor",
        "baslamadan once",
        "izlemeden baslama",
        "mutlaka izle",
        "kamp programi",
        "kamp takvimi",
        "kamp plani",
        "kamp rehberi",
        "kamp hakkinda",
        "kampta neler",
        "kamp baslangic",
        "ders programi",
        "calisma programi",
        "yol haritasi",
        "nasil calis",
        "nasil ilerle",
        "kaynak oneri",
        "kitap oneri",
        "hangi kitap",
        "rehberlik",
        "hos geldin",
        "hosgeldin",
        "tanisma",
        "bilgilendirme",
        "onemli aciklama",
        "konu dagilimi",
        "cikmis soru analizi",
        "motivasyon",
        "canli yayin",
        "soru cevap",
        "cekilis",
        "abone ol",
        "pdf nasil",
        "pdf indir",
        "ders notu indir",
        "giris videosu",
        "#shorts"
    )

    private val ZERO_DAY_OR_INTRO_BOUNDARY_REGEX = Regex(
        """\b(?:0\.\s*(?:gun|ders|video)|(?:gun|ders|video)\s*0|shorts|intro|trailer)\b"""
    )

    private val NON_DISTINCTIVE_TOPIC_TOKENS = setOf(
        "modern", "giris", "temel", "kavram", "kavramlar", "sistem", "sistemler",
        "genel", "bolum", "ders", "konu", "soru", "cozum", "cozumu", "kamp",
        "kampi", "tekrar", "ozet", "bilim", "teori", "teorisi", "yasalari",
        "ilkeleri", "turleri", "yapisi", "uygulama", "uygulamalari", "ozellikleri",
        "problemleri", "hesaplamalar", "etkilesimler", "tepkimelerde"
    )

    private val GENERIC_BOOK_STOPWORDS = setOf(
        "tyt", "ayt", "yks", "lgs", "kpss", "tus", "dgs", "ales", "ydt",
        "kimya", "fizik", "biyoloji", "matematik", "mat", "geometri", "geo",
        "turkce", "edebiyat", "paragraf", "tarih", "cografya", "felsefe", "din", "fen", "ingilizce",
        "soru", "bankasi", "konu", "anlatimi", "anlatimli", "video", "ders", "kitabi", "kitap",
        "defteri", "defter", "kampi", "kamp", "fasikul", "fasikulu", "deneme", "denemeleri",
        "brans", "yeni", "nesil", "tamami", "cozumlu", "cozumleri", "yayinlari", "yayin",
        "yayincilik", "egitim", "akademi", "hocam", "hoca", "ogretmen", "ozel", "genel",
        "temel", "orta", "ileri", "zor", "kolay", "hizli", "tam", "full", "son", "tekrar",
        "pdf", "not", "notlari", "el", "seti", "set", "serisi", "seri", "test", "testi",
        "2023", "2024", "2025", "2026", "2027", "ve", "ile", "icin", "gunde", "gun", "vdd", "vdk", "vdf", "sb"
    )

    private val SUBJECT_GROUPS: List<Pair<String, List<String>>> = listOf(
        "kimya" to listOf("kimya"),
        "fizik" to listOf("fizik"),
        "biyoloji" to listOf("biyoloji"),
        "matematik" to listOf("matematik", "mat"),
        "geometri" to listOf("geometri", "geo"),
        "turkce" to listOf("turkce", "paragraf", "dil bilgisi"),
        "edebiyat" to listOf("edebiyat"),
        "tarih" to listOf("tarih"),
        "cografya" to listOf("cografya"),
        "felsefe" to listOf("felsefe"),
        "ingilizce" to listOf("ingilizce", "ydt")
    )

    /**
     * Normalizes Turkish & Unicode characters to lowercase ASCII for reliable book/playlist matching.
     */
    fun normalizeForMatch(raw: String): String {
        return raw.lowercase(TR_LOCALE)
            .replace('ç', 'c')
            .replace('ğ', 'g')
            .replace('ı', 'i')
            .replace('İ', 'i')
            .replace('ö', 'o')
            .replace('ş', 's')
            .replace('ü', 'u')
            .replace(Regex("""[^a-z0-9#.\s]+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun parseDurationLabelToSeconds(durationLabel: String): Int? {
        val clean = durationLabel.trim()
        if (clean.isBlank()) return null
        val parts = clean.split(":").mapNotNull { it.toIntOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60 + parts[1]
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            else -> null
        }
    }

    /**
     * Identifies non-lesson playlist videos such as channel trailers, camp intros ("Tanıtım"),
     * announcements ("Duyuru"), book reviews, guidance/schedule clips, or ultra-short teasers
     * so they are NEVER turned into lesson days (e.g. Ferrum Kimya's first 2 intro videos).
     * Uses strict word-boundary checks for `0. gün` / `0. ders` so `10. Gün` / `20. Ders` are NEVER stripped.
     * Never filters real lesson titles like "Kimya Bilimine Giriş" or "Karbon Kimyasına Giriş".
     */
    fun isIntroOrNonLessonVideo(title: String, durationLabel: String = ""): Boolean {
        val norm = normalizeForMatch(title)
        if (norm.isBlank()) return true
        if (INTRO_VIDEO_KEYWORDS.any { kw -> norm.contains(kw) }) return true
        if (ZERO_DAY_OR_INTRO_BOUNDARY_REGEX.containsMatchIn(norm)) return true

        val secs = parseDurationLabelToSeconds(durationLabel)
        if (secs != null && secs in 1..44) return true
        if (secs != null && secs in 45..89) {
            val isExplicitLessonOrQuestion = norm.contains("soru") ||
                norm.contains("cozum") ||
                norm.contains("ornek") ||
                Regex("""\b\d+\.\s*(?:gun|ders|bolum|test)\b""").containsMatchIn(norm)
            if (!isExplicitLessonOrQuestion) return true
        }
        return false
    }

    /**
     * Cleans redundant channel/year suffixes and leading day numbers from a real YouTube playlist
     * video title while strictly preserving the real lesson topic name.
     */
    fun cleanRealPlaylistVideoTitle(rawTitle: String): String {
        val original = rawTitle.trim()
        if (original.isBlank()) return "Ders Videosu"
        var cleaned = original
            .replace(Regex("""^\s*\[[^\]]{2,25}\]\s*"""), "")
            .replace(Regex("""^\s*\d{1,3}\.\s*(?:[Gg]ün|[Dd]ers|[Vv]ideo)\s*[:\-|•–—]*\s*"""), "")
            .replace(Regex("""^\s*(?:[Gg]ün|[Dd]ers)\s*\d{1,3}\s*[:\-|•–—]*\s*"""), "")
            .trim()
        // If pipe-separated ("AYT Kimya | Modern Atom Teorisi - 1 | 2026 Kampı | Ferrum"),
        // skip pure subject/year/camp boilerplate segments and keep the real lesson topic segment.
        if (cleaned.contains("|")) {
            val segments = cleaned.split("|").map { it.trim() }.filter { it.length >= 3 }
            val best = segments.firstOrNull { seg ->
                val normSeg = normalizeForMatch(seg)
                val isCounterOnly = Regex("""^(?:\d{1,3}\.\s*)?(?:gun|ders|video|bolum)(?:\s*\d{1,3})?$""").matches(normSeg)
                val looksLikeCampBoilerplate = (normSeg.contains("kampi") || normSeg.contains("kamp")) &&
                    (normSeg.contains("2024") || normSeg.contains("2025") || normSeg.contains("2026") || normSeg.contains("2027") ||
                        normSeg.contains("tyt") || normSeg.contains("ayt") || normSeg.contains("yks"))
                val distinctiveTokens = normSeg.split(" ")
                    .filter { it.length >= 2 && it !in GENERIC_BOOK_STOPWORDS }
                !isCounterOnly && !looksLikeCampBoilerplate && distinctiveTokens.isNotEmpty()
            } ?: segments.firstOrNull { seg ->
                val normSeg = normalizeForMatch(seg)
                !(normSeg.contains("kampi") && (normSeg.contains("2024") || normSeg.contains("2025") || normSeg.contains("2026") || normSeg.contains("2027")))
            } ?: segments.firstOrNull()
            if (!best.isNullOrBlank()) cleaned = best
        }
        cleaned = cleaned
            .replace(Regex("""\s*\(?\s*202[3-7]\s*\)?\s*$"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .trimEnd('-', '|', '•', ':')
            .trim()
        return if (cleaned.length >= 3) cleaned else original
    }

    /**
     * Deterministically maps a real playlist video title to its canonical curriculum topic for [subject]
     * so multi-part lessons (e.g. "Türev - 1", "Türev - 2", "Türev Soru Çözümü") are absorbed and linked
     * cleanly to Topic Mastery, Primary Practice books, and the 1-3-7 Spaced Repetition engine.
     */
    fun mapVideoTitleToCurriculumTopic(
        subject: String,
        cleanedTitle: String
    ): String {
        val normTitle = normalizeForMatch(cleanedTitle)
        if (normTitle.isBlank()) return cleanedTitle
        val canonicalTopics = canonicalCurriculumForSubject(subject, cleanedTitle)
        if (canonicalTopics.isEmpty()) return cleanedTitle

        // 1. Direct normalized containment match (longest canonical topic wins)
        val exactMatch = canonicalTopics
            .sortedByDescending { it.length }
            .firstOrNull { canon ->
                val normCanon = normalizeForMatch(canon)
                val coreCanon = normalizeForMatch(canon.substringBefore("(").substringBefore("-").trim())
                (normCanon.length >= 4 && normTitle.contains(normCanon)) ||
                    (coreCanon.length >= 4 && normTitle.contains(coreCanon))
            }
        if (exactMatch != null) return exactMatch

        // 2. Distinctive domain-token overlap match (excludes generic words like "modern", "giris", "temel", "sistem")
        val titleTokens = normTitle.split(" ")
            .filter { it.length >= 4 && it !in GENERIC_BOOK_STOPWORDS && it !in NON_DISTINCTIVE_TOPIC_TOKENS }
            .toSet()
        if (titleTokens.isEmpty()) return cleanedTitle

        var bestTopic: String? = null
        var bestScore = 0
        var bestDistinctiveCanonCount = 0
        for (canon in canonicalTopics) {
            val canonTokens = normalizeForMatch(canon)
                .split(" ")
                .filter { it.length >= 4 && it !in GENERIC_BOOK_STOPWORDS && it !in NON_DISTINCTIVE_TOPIC_TOKENS }
                .distinct()
            if (canonTokens.isEmpty()) continue
            val hits = canonTokens.count { ct ->
                titleTokens.any { tt ->
                    tt == ct || (ct.length >= 5 && tt.contains(ct)) || (tt.length >= 5 && ct.contains(tt))
                }
            }
            if (hits > bestScore) {
                bestScore = hits
                bestTopic = canon
                bestDistinctiveCanonCount = canonTokens.size
            }
        }
        val isConfidentMatch = when {
            bestTopic == null || bestScore <= 0 -> false
            bestScore >= 2 -> true
            bestDistinctiveCanonCount == 1 -> true // Single distinctive word topic (e.g. "Gazlar", "Türev", "Optik")
            else -> false
        }
        return if (isConfidentMatch && bestTopic != null) bestTopic else cleanedTitle
    }

    private fun isExplicitFirstLessonTitle(rawTitle: String): Boolean {
        val norm = normalizeForMatch(rawTitle)
        if (norm.isBlank()) return false
        return Regex("""\b1\.\s*(?:gun|ders|bolum|video|part)\b""").containsMatchIn(norm) ||
            Regex("""\b(?:gun|ders|bolum|video|part)\s*1\b""").containsMatchIn(norm)
    }

    private fun isLikelyLeadingIntroClip(
        video: ResolvedYouTubeVideo,
        subject: String,
        subsequentTitles: List<String> = emptyList()
    ): Boolean {
        val norm = normalizeForMatch(video.title)
        if (norm.isBlank()) return true
        // Never strip if it carries an explicit lesson/day number >= 1
        if (Regex("""\b([1-9]\d*)\.\s*(?:gun|ders|bolum|video|part|test)\b""").containsMatchIn(norm)) return false
        if (Regex("""\b(?:gun|ders|bolum|part)\s*([1-9]\d*)\b""").containsMatchIn(norm)) return false
        // Never strip if it genuinely matches a canonical curriculum topic of this subject
        if (subject.isNotBlank()) {
            val cleaned = cleanRealPlaylistVideoTitle(video.title)
            val mapped = mapVideoTitleToCurriculumTopic(subject, cleaned)
            val canonicalSet = canonicalCurriculumForSubject(subject, cleaned)
            if (canonicalSet.any { it.equals(mapped, ignoreCase = true) }) return false
        }
        // If a subsequent video right after this one explicitly starts at "1. Gün" / "1. Ders" / "Ders 1",
        // then any unnumbered non-topic video sitting before Lesson 1 is mathematically a leading intro clip!
        if (subsequentTitles.any { isExplicitFirstLessonTitle(it) }) return true

        val softPromoSignals = listOf(
            "kampi", "kitabi", "nasil", "kac gunde", "hazir misin", "hedef",
            "program", "takvim", "plan", "duyuru", "tanit", "basl", "hakkinda",
            "pdf", "notlari", "inceleme", "rehber", "izle", "yolculug", "sezon"
        )
        return softPromoSignals.any { norm.contains(it) }
    }

    /**
     * Converts REAL ordered YouTube playlist videos directly into 1..N [CampDayEpisode] entries:
     * - Strips intro/promo/announcement videos via [isIntroOrNonLessonVideo] AND leading unnumbered
     *   promo clips at positions 0..1 of multi-video playlists via [isLikelyLeadingIntroClip].
     * - Preserves exact YouTube playlist order, exact real 11-char `videoId`s, real titles,
     *   honest curriculum topic mapping ([CampDayEpisode.mappedTopic]), and question-solving tag.
     */
    fun buildEpisodesFromRealPlaylistVideos(
        playlistId: String,
        rawVideos: List<ResolvedYouTubeVideo>,
        subject: String = ""
    ): List<CampDayEpisode> {
        val seenIds = HashSet<String>()
        val uniqueRaw = rawVideos.filter { it.videoId.length == 11 && seenIds.add(it.videoId) }
        val realLessonVideos = uniqueRaw.filterIndexed { rawIdx, v ->
            if (isIntroOrNonLessonVideo(v.title, v.durationLabel)) return@filterIndexed false
            if (uniqueRaw.size >= 4 && rawIdx <= 1) {
                val nextTitles = uniqueRaw.drop(rawIdx + 1).take(2).map { it.title }
                if (isLikelyLeadingIntroClip(v, subject, nextTitles)) return@filterIndexed false
            }
            true
        }
        return realLessonVideos.mapIndexed { idx, video ->
            val day = idx + 1
            val cleanTitle = cleanRealPlaylistVideoTitle(video.title)
            val mapped = if (subject.isNotBlank()) mapVideoTitleToCurriculumTopic(subject, cleanTitle) else cleanTitle
            val normLower = normalizeForMatch(video.title)
            val isQuestionVideo = normLower.contains("soru cozum") ||
                normLower.contains("test cozum") ||
                normLower.contains("soru bank") ||
                normLower.contains("ornek soru")
            CampDayEpisode(
                dayNumber = day,
                topicTitle = cleanTitle,
                videoId = video.videoId,
                playlistId = playlistId,
                customUrl = "https://www.youtube.com/watch?v=${video.videoId}",
                searchQuery = video.title,
                isCompleted = false,
                mappedTopic = mapped,
                isQuestionSolvingVideo = isQuestionVideo
            )
        }
    }

    private fun containsTokenWithBoundary(haystack: String, token: String): Boolean {
        if (token.isBlank()) return false
        return if (token.length <= 3) {
            Regex("""\b${Regex.escape(token)}\b""").containsMatchIn(haystack)
        } else {
            haystack.contains(token)
        }
    }

    private fun extractSubjectGroupKeys(normalizedText: String): Set<String> {
        val out = HashSet<String>()
        for ((groupKey, aliases) in SUBJECT_GROUPS) {
            if (aliases.any { alias -> containsTokenWithBoundary(normalizedText, alias) }) {
                out.add(groupKey)
            }
        }
        return out
    }

    /**
     * Strictly verifies whether a top-ranked YouTube playlist or video genuinely belongs to
     * [bookTitle] & [subject].
     * - Prevents cross-teacher mismatches (e.g. "Ferrum Kimya" NEVER matches "Görkem Şahin").
     * - Prevents attaching unrelated playlists to books that have no real video support on YouTube.
     * - Rejects subject conflicts (e.g. Kimya book vs Fizik playlist) and TYT-only vs AYT-only conflicts.
     */
    fun isRelevantYouTubeMatch(
        bookTitle: String,
        subject: String,
        resultTitle: String,
        channelName: String
    ): Boolean {
        val bookNorm = normalizeForMatch(bookTitle)
        val subjectNorm = normalizeForMatch(subject)
        val resultNorm = normalizeForMatch("$resultTitle $channelName")
        if (bookNorm.isBlank() || resultNorm.isBlank()) return false

        // 1. Subject conflict check
        val expectedSubjects = extractSubjectGroupKeys("$bookNorm $subjectNorm")
        val candidateSubjects = extractSubjectGroupKeys(resultNorm)
        if (expectedSubjects.isNotEmpty() && candidateSubjects.isNotEmpty()) {
            if (expectedSubjects.intersect(candidateSubjects).isEmpty()) return false
        }

        // 2. Exclusive TYT vs AYT conflict check
        val bookHasTyt = containsTokenWithBoundary(bookNorm, "tyt") || containsTokenWithBoundary(subjectNorm, "tyt")
        val bookHasAyt = containsTokenWithBoundary(bookNorm, "ayt") || containsTokenWithBoundary(subjectNorm, "ayt")
        val candHasTyt = containsTokenWithBoundary(resultNorm, "tyt")
        val candHasAyt = containsTokenWithBoundary(resultNorm, "ayt")
        if (bookHasAyt && !bookHasTyt && candHasTyt && !candHasAyt) return false
        if (bookHasTyt && !bookHasAyt && candHasAyt && !candHasTyt) return false

        // 3. Brand/Book distinctive token extraction (supports aliases like 345 <-> ucdortbes)
        val rawTokens = bookNorm.split(" ")
            .map { it.trim('.', '#') }
            .filter { it.length >= 2 && it !in GENERIC_BOOK_STOPWORDS }
            .distinct()

        // If the book has ZERO distinctive brand/author/title tokens (e.g. just "TYT Kimya Soru Bankası"),
        // do NOT guess a random teacher's video — let the user pick from top 3 subject camps or paste link.
        if (rawTokens.isEmpty()) return false

        fun tokenMatchesCandidate(tok: String): Boolean {
            if (containsTokenWithBoundary(resultNorm, tok)) return true
            return when (tok) {
                "345" -> resultNorm.contains("ucdortbes")
                "ucdortbes" -> containsTokenWithBoundary(resultNorm, "345")
                "orjinal" -> resultNorm.contains("orijinal")
                "orijinal" -> resultNorm.contains("orjinal")
                "eyup" -> resultNorm.contains("eyup b") || resultNorm.contains("3d")
                else -> false
            }
        }

        val matchedCount = rawTokens.count { tokenMatchesCandidate(it) }
        val requiredMatches = when (rawTokens.size) {
            1 -> 1
            2 -> 1
            else -> ((rawTokens.size + 1) / 2).coerceAtLeast(2)
        }
        if (matchedCount < requiredMatches) return false

        // Extra guard when book has 2 distinctive tokens (e.g. "Mahalle Dershanesi") and only 1 matched:
        // ensure the matched token is NOT a super generic 2-3 char token unless it is a known brand
        val knownShortBrands = setOf("3d", "345", "vip", "eis", "kaf", "cap", "dr", "meb", "tus")
        if (matchedCount == 1) {
            val matchedToken = rawTokens.first { tokenMatchesCandidate(it) }
            if (matchedToken.length <= 2 && matchedToken !in knownShortBrands) return false
        }
        return true
    }

    @Immutable
    data class PlaylistAbsorptionResult(
        val playlistTitle: String,
        val episodes: List<CampDayEpisode>,
        val rawVideoCount: Int,
        val skippedIntroCount: Int
    )

    /**
     * Fetches a real YouTube playlist by URL or `PL...` ID across 4 resilient layers
     * (InnerTube `browse` WEB + continuation -> InnerTube `browse` ANDROID -> 8MB gzip HTML ->
     * InnerTube `next` -> official Atom RSS XML), strips intro/promo videos, maps every lesson to
     * its canonical curriculum topic, and returns full absorption metadata.
     */
    suspend fun absorbRealPlaylist(
        playlistUrlOrId: String,
        subject: String = ""
    ): PlaylistAbsorptionResult = withContext(Dispatchers.IO) {
        val raw = playlistUrlOrId.trim()
        val (_, parsedPlId) = parseYouTubeUrlIds(raw)
        val playlistId = parsedPlId.ifBlank {
            if (Regex("""^[a-zA-Z0-9_-]{12,}$""").matches(raw)) raw else ""
        }
        if (playlistId.isBlank()) return@withContext PlaylistAbsorptionResult("", emptyList(), 0, 0)

        val (title, rawVideos) = fetchRealPlaylistVideosWithTitle(playlistId)
        if (rawVideos.isEmpty()) {
            return@withContext PlaylistAbsorptionResult(title, emptyList(), 0, 0)
        }

        val episodes = buildEpisodesFromRealPlaylistVideos(playlistId, rawVideos, subject)
        val skipped = (rawVideos.size - episodes.size).coerceAtLeast(0)
        PlaylistAbsorptionResult(
            playlistTitle = title,
            episodes = episodes,
            rawVideoCount = rawVideos.size,
            skippedIntroCount = skipped
        )
    }

    /**
     * Fetches a real YouTube playlist by URL or `PL...` ID, strips intro/promo videos,
     * and returns `(playlistTitle, orderedRealEpisodes)` with real 11-char `videoId`s.
     */
    suspend fun fetchRealPlaylistEpisodes(
        playlistUrlOrId: String,
        subject: String = ""
    ): Pair<String, List<CampDayEpisode>> {
        val res = absorbRealPlaylist(playlistUrlOrId, subject)
        return res.playlistTitle to res.episodes
    }

    private fun isDisqualifiedPlaylistCandidate(
        resourceTitle: String,
        subject: String,
        pl: DiscoveredYouTubePlaylist
    ): Boolean {
        val hay = normalizeForMatch("${pl.title} ${pl.channelName}")
        if (hay.isBlank() || pl.playlistId.isBlank()) return true
        // Reject tiny non-course playlists (when videoCount is known and < 3)
        if (pl.videoCount in 1..2) return true
        // Reject clearly non-lesson playlists (shorts, music, vlogs, giveaways, trailers)
        val junkKeywords = listOf("shorts", "fragman", "muzik", "vlog", "cekilis", "oyun ", "komik", "podcast")
        if (junkKeywords.any { hay.contains(it) }) return true

        // Hard subject conflict rejection (e.g. Kimya book NEVER gets Fizik/Tarih/Türkçe playlist!)
        val expectedSubjects = extractSubjectGroupKeys(normalizeForMatch("$resourceTitle $subject"))
        val candSubjects = extractSubjectGroupKeys(hay)
        if (expectedSubjects.isNotEmpty() && candSubjects.isNotEmpty()) {
            if (expectedSubjects.intersect(candSubjects).isEmpty()) return true
        }

        // Hard exclusive exam-level conflict rejection (TYT vs AYT, LGS vs YKS)
        val reqNorm = normalizeForMatch("$resourceTitle $subject")
        val reqTyt = containsTokenWithBoundary(reqNorm, "tyt")
        val reqAyt = containsTokenWithBoundary(reqNorm, "ayt")
        val reqLgs = containsTokenWithBoundary(reqNorm, "lgs")
        val candTyt = containsTokenWithBoundary(hay, "tyt")
        val candAyt = containsTokenWithBoundary(hay, "ayt")
        val candLgs = containsTokenWithBoundary(hay, "lgs")
        if (reqAyt && !reqTyt && candTyt && !candAyt) return true
        if (reqTyt && !reqAyt && candAyt && !candTyt) return true
        if ((reqTyt || reqAyt) && !reqLgs && candLgs) return true
        if (reqLgs && !reqTyt && !reqAyt && (candTyt || candAyt)) return true

        return false
    }

    internal fun currentCalendarYear(): Int =
        runCatching { java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) }
            .getOrDefault(2026)
            .coerceIn(2024, 2035)

    internal fun extractEditionYear(text: String): Int {
        if (text.isBlank()) return 0
        return Regex("""\b(20[1-3]\d)\b""")
            .findAll(text)
            .mapNotNull { it.groupValues[1].toIntOrNull() }
            .filter { it in 2018..2035 }
            .maxOrNull() ?: 0
    }

    internal fun extractUpdatedFreshnessBonus(updatedHint: String, referenceYear: Int): Int {
        val norm = normalizeForMatch(updatedHint)
        if (norm.isBlank()) return 0
        val recentWords = listOf(
            "bugun", "dun", "saat once", "gun once", "hafta once", "ay once",
            "today", "yesterday", "hour ago", "hours ago", "day ago", "days ago",
            "week ago", "weeks ago", "month ago", "months ago"
        )
        if (recentWords.any { norm.contains(it) }) return 12
        val yearsAgoMatch = Regex("""\b(\d{1,2})\s*(?:yil|year)""").find(norm)
        if (yearsAgoMatch != null) {
            val yrs = yearsAgoMatch.groupValues[1].toIntOrNull() ?: 0
            return when {
                yrs <= 1 -> 2
                yrs == 2 -> -8
                else -> -14
            }
        }
        val hintYear = extractEditionYear(norm)
        if (hintYear >= referenceYear) return 10
        return 0
    }

    internal fun scoreEditionFreshness(
        pl: DiscoveredYouTubePlaylist,
        resourceTitle: String,
        referenceYear: Int = currentCalendarYear()
    ): Int {
        val requestedYear = extractEditionYear(resourceTitle)
        val plYear = if (pl.editionYear > 0) pl.editionYear else extractEditionYear("${pl.title} ${pl.updatedHint}")
        val updatedBonus = extractUpdatedFreshnessBonus(pl.updatedHint, referenceYear)

        // If student explicitly wrote a specific edition year in their book title (e.g. "2024 Baskı"), honor it!
        if (requestedYear > 0 && plYear > 0) {
            return when {
                plYear == requestedYear -> 26 + updatedBonus
                kotlin.math.abs(plYear - requestedYear) == 1 -> 10 + updatedBonus
                else -> -12
            }
        }

        val yearScore = when {
            plYear >= referenceYear + 1 -> 30 // Upcoming / newest edition (e.g. 2027 in 2026)
            plYear == referenceYear -> 22     // Current year edition (e.g. 2026)
            plYear == referenceYear - 1 -> 6  // Previous year (e.g. 2025)
            plYear == referenceYear - 2 -> -10 // 2 years old (e.g. 2024)
            plYear in 2015..(referenceYear - 3) -> -18 // 3+ years old
            else -> 0
        }
        return yearScore + updatedBonus
    }

    /**
     * Pure deterministic hybrid ranker (Mark 69):
     * - Strictly filters out unrelated subjects, wrong exam levels, shorts/junk, and tiny <3 video lists.
     * - Separates direct book playlist matches from subject-appropriate fallback camps.
     * - Prioritizes newest edition years (e.g. 2027 > 2026 > 2025 > older) and recently updated lists.
     * - Strictly caps output to the **Top 3 most relevant playlists** (marking #1 as `isRecommended = true`).
     */
    fun rankHybridBookCandidates(
        resourceTitle: String,
        subject: String,
        directRaw: List<DiscoveredYouTubePlaylist>,
        subjectRaw: List<DiscoveredYouTubePlaylist>,
        maxResults: Int = 3,
        referenceYear: Int = currentCalendarYear()
    ): Pair<Boolean, List<BookVideoCandidate>> {
        val normTitle = normalizeForMatch(resourceTitle)
        val normSubj = normalizeForMatch(subject)
        val bookTokens = normTitle.split(" ")
            .filter { it.length >= 2 && it !in GENERIC_BOOK_STOPWORDS }
            .distinct()
        val subjTokens = normSubj.split(" ")
            .filter { it.length >= 3 && it !in GENERIC_BOOK_STOPWORDS }
            .distinct()

        fun scoreCandidate(pl: DiscoveredYouTubePlaylist): Pair<Int, Boolean> {
            if (isDisqualifiedPlaylistCandidate(resourceTitle, subject, pl)) return -100 to false
            val hay = normalizeForMatch("${pl.title} ${pl.channelName}")
            val exactStrict = isRelevantYouTubeMatch(resourceTitle, subject, pl.title, pl.channelName)
            val bookHits = bookTokens.count { containsTokenWithBoundary(hay, it) }
            val subjHits = subjTokens.count { containsTokenWithBoundary(hay, it) }
            val isCampLike = hay.contains("kamp") || hay.contains("konu") || hay.contains("ders") ||
                hay.contains("cozum") || hay.contains("soru") || pl.videoCount >= 5
            val isDirect = exactStrict || (bookTokens.isNotEmpty() && bookHits >= 1 && (subjHits >= 1 || bookHits >= 2 || bookTokens.size == 1))
            var score = 0
            if (exactStrict) score += 65
            score += bookHits * 26
            score += subjHits * 14
            if (isCampLike) score += 12
            if (pl.videoCount in 8..160) score += 14 else if (pl.videoCount >= 3) score += 6
            score += scoreEditionFreshness(pl, resourceTitle, referenceYear)
            if (hay.contains("tanitim") || hay.contains("shorts")) score -= 30
            return score to isDirect
        }

        val uniqueDirect = LinkedHashMap<String, DiscoveredYouTubePlaylist>()
        directRaw.forEach { if (it.playlistId.isNotBlank()) uniqueDirect.putIfAbsent(it.playlistId, it) }

        val scoredDirect = uniqueDirect.values.map { pl ->
            val (score, isDirect) = scoreCandidate(pl)
            Triple(pl, score, isDirect)
        }

        val directMatches = scoredDirect
            .filter { it.third && it.second >= 24 }
            .sortedByDescending { it.second }

        val subjectMatches = LinkedHashMap<String, Pair<DiscoveredYouTubePlaylist, Int>>()
        (scoredDirect.filter { !it.third }.map { it.first } + subjectRaw).forEach { pl ->
            if (pl.playlistId.isBlank() || directMatches.any { it.first.playlistId == pl.playlistId }) return@forEach
            val (score, _) = scoreCandidate(pl)
            if (score >= 16) {
                val prev = subjectMatches[pl.playlistId]
                if (prev == null || score > prev.second) {
                    subjectMatches[pl.playlistId] = pl to score
                }
            }
        }
        val sortedSubject = subjectMatches.values.sortedByDescending { it.second }

        val cap = maxResults.coerceIn(1, 5)
        val hasDirect = directMatches.isNotEmpty()
        val combined = mutableListOf<BookVideoCandidate>()

        fun buildFreshNote(pl: DiscoveredYouTubePlaylist, baseNote: String): String {
            val yr = if (pl.editionYear > 0) pl.editionYear else extractEditionYear(pl.title)
            val prefix = when {
                yr >= referenceYear -> "$yr güncel • "
                yr > 0 -> "$yr • "
                else -> ""
            }
            return "$prefix$baseNote"
        }

        // If direct book playlists exist, prioritize them exclusively up to Top 3!
        directMatches.take(cap).forEach { (pl, _) ->
            combined.add(
                BookVideoCandidate(
                    playlistId = pl.playlistId,
                    title = pl.title.ifBlank { resourceTitle },
                    channelName = pl.channelName,
                    videoCount = pl.videoCount,
                    isDirectBookMatch = true,
                    isRecommended = false,
                    descriptionNote = buildFreshNote(pl, "Kitaba doğrudan uyumlu oynatma listesi")
                )
            )
        }
        val remainingSlots = (cap - combined.size).coerceAtLeast(0)
        if (remainingSlots > 0 && (!hasDirect || combined.size < 2)) {
            sortedSubject.take(remainingSlots).forEach { (pl, _) ->
                combined.add(
                    BookVideoCandidate(
                        playlistId = pl.playlistId,
                        title = pl.title.ifBlank { "$subject Video Kampı" },
                        channelName = pl.channelName,
                        videoCount = pl.videoCount,
                        isDirectBookMatch = false,
                        isRecommended = false,
                        descriptionNote = buildFreshNote(pl, "$subject dersine uygun video kampı")
                    )
                )
            }
        }

        val finalRanked = combined.take(cap).mapIndexed { idx, item ->
            item.copy(isRecommended = idx == 0)
        }
        return hasDirect to finalRanked
    }

    /**
     * Lightweight background AI curator: inspects up to 6 pre-filtered YouTube playlist candidates
     * and returns up to 3 ordered 0-based indices of the genuinely relevant matches for [resourceTitle]/[subject].
     * Strictly uses the app's built-in Shark AI keys (`gemini-3.6-flash` / `gemini-3.5-flash-lite`) with a 4.5s timeout
     * so discovery is always fast and unaffected by custom user keys.
     */
    private suspend fun pickTop3RelevantIndicesWithAiQuietly(
        context: Context,
        resourceTitle: String,
        subject: String,
        candidates: List<BookVideoCandidate>
    ): List<Int>? {
        if (candidates.size <= 1) return null
        val refYear = currentCalendarYear()
        return kotlinx.coroutines.withTimeoutOrNull(4_500L) {
            runCatching {
                val listing = candidates.take(6).mapIndexed { idx, c ->
                    val countLabel = if (c.videoCount > 0) "${c.videoCount} video" else "oynatma listesi"
                    "$idx) ${c.title} | Kanal: ${c.channelName.ifBlank { "-" }} | $countLabel"
                }.joinToString("\n")
                val reply = com.example.sharkmentor.core.ai.MultiProviderAiClient.executeUnifiedTextPrompt(
                    context = context,
                    systemPrompt = "Sen bir eğitim kaynağı oynatma listesi seçicisisin. Alakasız listeleri ele, aynı hoca/kaynağa ait listeler arasında mutlaka en güncel baskı yılını (${refYear + 1} > $refYear > ${refYear - 1}) öne al ve en alakalı en fazla 3 listenin 0-tabanlı sıra numaralarını virgülle ayırarak yaz (örn: 0,2,1). Başka açıklama yazma.",
                    userPrompt = "Kitap: \"$resourceTitle\" | Ders: \"$subject\"\nAday YouTube oynatma listeleri:\n$listing\nEn alakalı ve en güncel en fazla 3 sıra numarasını en iyiden başlayarak döndür:",
                    temperature = 0.05f,
                    maxTokens = 24,
                    timeoutMs = 4_000L,
                    forceBuiltInOnly = true
                )
                val picks = Regex("""\b([0-5])\b""").findAll(reply.orEmpty())
                    .mapNotNull { it.groupValues[1].toIntOrNull() }
                    .filter { it in candidates.indices }
                    .distinct()
                    .take(3)
                    .toList()
                picks.takeIf { it.isNotEmpty() }
            }.getOrNull()
        }
    }

    /**
     * Applies a student-selected (or AI-recommended) [candidate] playlist to [resource],
     * absorbing its REAL YouTube videos (skipping intros, preserving exact lesson order, real videoIds,
     * and mapping every video to its canonical curriculum topic).
     *
     * NEVER fabricates a fake 1-episode dummy when playlist absorption returns empty.
     */
    suspend fun selectCandidatePlaylistForResource(
        context: Context,
        resource: ResourceEntity,
        candidate: BookVideoCandidate
    ): ResourceCampBinding = withContext(Dispatchers.IO) {
        ensureLoaded(context)
        val existing = _bindingsByResourceId.value[resource.id]
        val absorbed = absorbRealPlaylist(candidate.playlistId, subject = resource.subject)
        val realEpisodes = absorbed.episodes
        val effectiveTitle = absorbed.playlistTitle.ifBlank { candidate.title.ifBlank { resource.title } }
        val updatedCandidates = existing?.candidatePlaylists.orEmpty().let { list ->
            val base = if (list.any { it.playlistId == candidate.playlistId }) {
                list.map { it.copy(isRecommended = it.playlistId == candidate.playlistId) }
            } else {
                listOf(candidate.copy(isRecommended = true)) + list.map { it.copy(isRecommended = false) }
            }
            base.take(3)
        }

        // CRITICAL: Never save a fabricated 1-episode dummy binding if real playlist videos could not be fetched!
        if (realEpisodes.isEmpty()) {
            val failedMsg = "Oynatma listesi videoları şu an çekilemedi. İnternet bağlantını kontrol edip tekrar dene veya başka bir liste seç."
            return@withContext (existing ?: ResourceCampBinding(
                resourceId = resource.id,
                resourceTitle = resource.title,
                subject = resource.subject,
                campTitle = effectiveTitle,
                instructor = candidate.channelName.ifBlank { resource.title },
                totalDays = 0,
                currentDay = 1,
                youtubeUrl = "",
                videoId = "",
                playlistId = "",
                episodes = emptyList(),
                isAutoMatched = false,
                hasVerifiedVideoSupport = false,
                isFromRealPlaylist = false,
                videoCheckCompleted = true,
                hasDirectBookPlaylist = candidate.isDirectBookMatch
            )).copy(
                hasVerifiedVideoSupport = false,
                isFromRealPlaylist = false,
                episodes = emptyList(),
                discoveryStatusMessage = failedMsg,
                candidatePlaylists = updatedCandidates
            )
        }

        val skippedNote = if (absorbed.skippedIntroCount > 0) " (${absorbed.skippedIntroCount} tanıtım/ders dışı elendi)" else ""
        val statusMsg = if (candidate.isDirectBookMatch) {
            "${realEpisodes.size} gerçek ders videosu içe aktarıldı$skippedNote."
        } else {
            "Seçtiğin ${resource.subject} kampı içe aktarıldı: ${realEpisodes.size} gerçek ders$skippedNote."
        }
        val syncedStartDay = if (resource.totalUnits > 0 && resource.completedUnits > 0) {
            ((resource.completedUnits.toFloat() / resource.totalUnits.toFloat()) * realEpisodes.size)
                .toInt().plus(1).coerceIn(1, realEpisodes.size)
        } else 1

        // Re-enable video flag if user explicitly chose a playlist
        BookCoachingRoleManager.setVideoDisabled(context, resource, videoDisabled = false)

        saveResourceCampBinding(
            context = context,
            resource = resource,
            campTitle = effectiveTitle,
            instructor = candidate.channelName.ifBlank { resource.title },
            totalDays = realEpisodes.size,
            currentDay = syncedStartDay,
            youtubeUrl = "https://www.youtube.com/playlist?list=${candidate.playlistId}",
            realEpisodes = realEpisodes,
            isFromRealPlaylist = true,
            isAutoMatched = false,
            hasDirectBookPlaylist = candidate.isDirectBookMatch,
            discoveryStatusMessage = statusMsg,
            candidatePlaylists = updatedCandidates
        ).let { saved ->
            val withSkip = saved.copy(skippedIntroCount = absorbed.skippedIntroCount)
            val updatedMap = _bindingsByResourceId.value.toMutableMap().apply { put(resource.id, withSkip) }
            _bindingsByResourceId.value = updatedMap
            persistBindingsToPrefs(context, updatedMap)
            withSkip
        }
    }

    /**
     * Mark 69 High-Accuracy Top-3 Book Playlist Discovery & Real Absorption Engine:
     * 1. Respects `videoDisabled` opt-out from [BookCoachingRoleManager].
     * 2. Searches YouTube with EXACT book title + fresh edition years (`year+1`, `year`) so 2027/2026
     *    updated camps surface ahead of older 2025/2024 editions.
     * 3. Uses structural Gson `ytInitialData` JSON tree parsing supporting BOTH classic `playlistRenderer`
     *    AND modern 2024-2026 `lockupViewModel` playlist cards regardless of thumbnail size.
     * 4. Strictly filters out irrelevant subjects/exam-levels/shorts/tiny lists and caps candidates to **Top 3**.
     * 5. Absorbs ALL REAL playlist videos via the 4-layer InnerTube/HTML/Atom engine (skipping intros/promos,
     *    mapping every episode to curriculum topics, NEVER collapsing multi-video lists to 1 video).
     */
    suspend fun discoverAndSyncRealCampForResource(
        context: Context,
        resource: ResourceEntity,
        forceRefresh: Boolean = false
    ): ResourceCampBinding = withContext(Dispatchers.IO) {
        ensureLoaded(context)
        BookCoachingRoleManager.ensureLoaded(context)
        val existing = _bindingsByResourceId.value[resource.id]

        // Respect student's explicit "Video Olmasın (Sadece Kitap)" opt-out!
        if (!forceRefresh && BookCoachingRoleManager.isVideoDisabledFor(resource.id)) {
            return@withContext existing?.copy(
                hasVerifiedVideoSupport = false,
                videoCheckCompleted = true,
                discoveryStatusMessage = "Bu kitap için video desteği kapalı (Sadece Kitap)."
            ) ?: clearResourceVideoBinding(
                context = context,
                resource = resource,
                statusMessage = "Bu kitap için video desteği kapalı (Sadece Kitap)."
            )
        }

        if (!forceRefresh && existing != null) {
            // Upgrade legacy/manual/broken 1-episode stub playlist bindings automatically!
            val looksLikeUnabsorbedPlaylistStub = existing.playlistId.isNotBlank() && (
                existing.episodes.none { it.videoId.length == 11 } ||
                    (existing.episodes.size <= 1 && existing.candidatePlaylists.any { it.playlistId == existing.playlistId && it.videoCount >= 3 })
            )
            if (looksLikeUnabsorbedPlaylistStub) {
                val absorbed = absorbRealPlaylist(existing.playlistId, subject = resource.subject)
                if (absorbed.episodes.isNotEmpty()) {
                    val skipSuffix = if (absorbed.skippedIntroCount > 0) " (${absorbed.skippedIntroCount} tanıtım elendi)" else ""
                    val saved = saveResourceCampBinding(
                        context = context,
                        resource = resource,
                        campTitle = absorbed.playlistTitle.ifBlank { existing.campTitle.ifBlank { resource.title } },
                        instructor = existing.instructor,
                        totalDays = absorbed.episodes.size,
                        currentDay = existing.currentDay.coerceIn(1, absorbed.episodes.size),
                        youtubeUrl = existing.youtubeUrl.ifBlank { "https://www.youtube.com/playlist?list=${existing.playlistId}" },
                        realEpisodes = absorbed.episodes,
                        isFromRealPlaylist = true,
                        isAutoMatched = existing.isAutoMatched,
                        hasDirectBookPlaylist = existing.hasDirectBookPlaylist,
                        discoveryStatusMessage = "${absorbed.episodes.size} gerçek ders içe aktarıldı$skipSuffix.",
                        candidatePlaylists = existing.candidatePlaylists.take(3)
                    ).copy(skippedIntroCount = absorbed.skippedIntroCount)
                    val map = _bindingsByResourceId.value.toMutableMap().apply { put(resource.id, saved) }
                    _bindingsByResourceId.value = map
                    persistBindingsToPrefs(context, map)
                    return@withContext saved
                }
            }
            if (existing.videoCheckCompleted && (existing.candidatePlaylists.isNotEmpty() || !existing.isAutoMatched)) {
                return@withContext existing
            }
        }

        val cleanTitle = resource.title.trim()
        val cleanSubject = resource.subject.trim()
        val queryWithSubject = if (cleanSubject.isNotBlank() && !cleanTitle.contains(cleanSubject, ignoreCase = true)) {
            "$cleanTitle $cleanSubject"
        } else {
            cleanTitle.ifBlank { cleanSubject }
        }
        if (queryWithSubject.isBlank()) {
            return@withContext resolveCampForResource(context, resource)
        }

        val directRaw = mutableListOf<DiscoveredYouTubePlaylist>()
        fun addUniqueDirect(list: List<DiscoveredYouTubePlaylist>) {
            list.forEach { pl ->
                if (pl.playlistId.isNotBlank() && directRaw.none { it.playlistId == pl.playlistId }) {
                    directRaw.add(pl)
                }
            }
        }

        val refYear = currentCalendarYear()
        val nextYear = refYear + 1
        val userExplicitYear = extractEditionYear(cleanTitle)

        // 1A. Fresh-edition search FIRST (unless user typed an explicit older year in book title)
        // Ensures 2027 / 2026 updated playlists from the same teacher/publisher ALWAYS enter the candidate pool!
        if (userExplicitYear == 0) {
            val freshQueryNext = "$queryWithSubject $nextYear"
            val encFreshNext = java.net.URLEncoder.encode(freshQueryNext, "UTF-8")
            val freshNextHtml = fetchHtmlQuietly(
                "https://www.youtube.com/results?search_query=$encFreshNext&sp=EgIQAw%3D%3D&hl=tr&gl=TR"
            )
            if (!freshNextHtml.isNullOrBlank()) {
                addUniqueDirect(extractPlaylistsFromSearchHtml(freshNextHtml).take(6))
            }

            val freshQueryCur = "$queryWithSubject $refYear"
            val encFreshCur = java.net.URLEncoder.encode(freshQueryCur, "UTF-8")
            val freshCurHtml = fetchHtmlQuietly(
                "https://www.youtube.com/results?search_query=$encFreshCur&sp=EgIQAw%3D%3D&hl=tr&gl=TR"
            )
            if (!freshCurHtml.isNullOrBlank()) {
                addUniqueDirect(extractPlaylistsFromSearchHtml(freshCurHtml).take(6))
            }
        }

        // 1B. Primary search: exact book title + subject with CORRECT playlist filter (sp=EgIQAw%3D%3D)
        val encPrimary = java.net.URLEncoder.encode(queryWithSubject, "UTF-8")
        val primaryPlHtml = fetchHtmlQuietly(
            "https://www.youtube.com/results?search_query=$encPrimary&sp=EgIQAw%3D%3D&hl=tr&gl=TR"
        )
        if (!primaryPlHtml.isNullOrBlank()) {
            addUniqueDirect(extractPlaylistsFromSearchHtml(primaryPlHtml).take(8))
        }
        if (directRaw.isEmpty()) {
            addUniqueDirect(searchYouTubePlaylistsViaInnerTube(queryWithSubject, playlistsOnly = true).take(8))
        }

        // 1C. Direct exact book title ONLY (catches playlists when user typed e.g. "Ferrum Kimya" or "Aydın AYT Kimya")
        if (directRaw.size < 4 && cleanTitle.isNotBlank() && !cleanTitle.equals(queryWithSubject, ignoreCase = true)) {
            val encExactTitle = java.net.URLEncoder.encode(cleanTitle, "UTF-8")
            val exactPlHtml = fetchHtmlQuietly(
                "https://www.youtube.com/results?search_query=$encExactTitle&sp=EgIQAw%3D%3D&hl=tr&gl=TR"
            )
            val fromExactHtml = if (!exactPlHtml.isNullOrBlank()) extractPlaylistsFromSearchHtml(exactPlHtml).take(6) else emptyList()
            if (fromExactHtml.isNotEmpty()) {
                addUniqueDirect(fromExactHtml)
            } else {
                addUniqueDirect(searchYouTubePlaylistsViaInnerTube(cleanTitle, playlistsOnly = true).take(6))
            }
        }

        // 1C. Mixed top search results without playlist filter (catches top-ranking book playlists shown in All tab)
        val generalHtml = fetchHtmlQuietly(
            "https://www.youtube.com/results?search_query=$encPrimary&hl=tr&gl=TR"
        )
        if (!generalHtml.isNullOrBlank()) {
            addUniqueDirect(extractPlaylistsFromSearchHtml(generalHtml).take(6))
        }

        if (primaryPlHtml.isNullOrBlank() && generalHtml.isNullOrBlank() && directRaw.isEmpty()) {
            return@withContext existing ?: resolveCampForResource(context, resource)
        }

        // 2. Subject-level fallback ONLY when fewer than 3 direct matches exist
        val subjectRaw = mutableListOf<DiscoveredYouTubePlaylist>()
        val (hasDirectInitial, _) = rankHybridBookCandidates(cleanTitle, cleanSubject, directRaw, emptyList(), maxResults = 3)
        if (!hasDirectInitial && cleanSubject.isNotBlank()) {
            val subjQuery = "$cleanSubject konu anlatım kampı"
            val encSubj = java.net.URLEncoder.encode(subjQuery, "UTF-8")
            val subjHtml = fetchHtmlQuietly(
                "https://www.youtube.com/results?search_query=$encSubj&sp=EgIQAw%3D%3D&hl=tr&gl=TR"
            )
            val fromSubjHtml = if (!subjHtml.isNullOrBlank()) extractPlaylistsFromSearchHtml(subjHtml).take(8) else emptyList()
            if (fromSubjHtml.isNotEmpty()) {
                subjectRaw.addAll(fromSubjHtml)
            } else {
                subjectRaw.addAll(searchYouTubePlaylistsViaInnerTube(subjQuery, playlistsOnly = true).take(8))
            }
        }

        // 3. Strict relevance filtering + pre-rank (up to 6 for AI tie-breaker, then capped to TOP 3!)
        val (hasDirectBookMatch, preCandidates) = rankHybridBookCandidates(
            resourceTitle = cleanTitle,
            subject = cleanSubject,
            directRaw = directRaw,
            subjectRaw = subjectRaw,
            maxResults = 6
        )

        var rankedCandidates = preCandidates.take(3)
        if (preCandidates.size > 1) {
            val aiPool = if (hasDirectBookMatch) preCandidates.filter { it.isDirectBookMatch } else preCandidates
            val aiTopIndices = pickTop3RelevantIndicesWithAiQuietly(context, cleanTitle, cleanSubject, aiPool)
            if (!aiTopIndices.isNullOrEmpty()) {
                val aiCurated = aiTopIndices.map { aiPool[it] }
                val remainder = preCandidates.filter { cand -> aiCurated.none { it.playlistId == cand.playlistId } }
                rankedCandidates = (aiCurated + remainder).take(3).mapIndexed { idx, c ->
                    c.copy(isRecommended = idx == 0)
                }
            }
        }

        // 4. If direct book playlist(s) were found, absorb ALL real videos from the best readable direct candidate!
        if (hasDirectBookMatch) {
            val directCandidates = rankedCandidates.filter { it.isDirectBookMatch }
            var bestFallbackSingle: Pair<BookVideoCandidate, PlaylistAbsorptionResult>? = null
            for (cand in directCandidates) {
                val absorbed = absorbRealPlaylist(cand.playlistId, subject = cleanSubject)
                if (absorbed.episodes.size >= 2 || (absorbed.episodes.size == 1 && cand.videoCount <= 2)) {
                    val realEpisodes = absorbed.episodes
                    val syncedStartDay = if (resource.totalUnits > 0 && resource.completedUnits > 0) {
                        ((resource.completedUnits.toFloat() / resource.totalUnits.toFloat()) * realEpisodes.size)
                            .toInt().plus(1).coerceIn(1, realEpisodes.size)
                    } else 1
                    val skipSuffix = if (absorbed.skippedIntroCount > 0) " (${absorbed.skippedIntroCount} tanıtım elendi)" else ""
                    val saved = saveResourceCampBinding(
                        context = context,
                        resource = resource,
                        campTitle = absorbed.playlistTitle.ifBlank { cand.title.ifBlank { cleanTitle } },
                        instructor = cand.channelName.ifBlank { cleanTitle },
                        totalDays = realEpisodes.size,
                        currentDay = syncedStartDay,
                        youtubeUrl = "https://www.youtube.com/playlist?list=${cand.playlistId}",
                        realEpisodes = realEpisodes,
                        isFromRealPlaylist = true,
                        isAutoMatched = true,
                        hasDirectBookPlaylist = true,
                        discoveryStatusMessage = "${realEpisodes.size} gerçek ders içe aktarıldı$skipSuffix. En alakalı ${rankedCandidates.size} seçenekten istediğini seçebilirsin.",
                        candidatePlaylists = rankedCandidates
                    ).copy(skippedIntroCount = absorbed.skippedIntroCount)
                    val updatedMap = _bindingsByResourceId.value.toMutableMap().apply { put(resource.id, saved) }
                    _bindingsByResourceId.value = updatedMap
                    persistBindingsToPrefs(context, updatedMap)
                    return@withContext saved
                } else if (absorbed.episodes.size == 1 && bestFallbackSingle == null) {
                    bestFallbackSingle = cand to absorbed
                }
            }
            // Only accept a 1-episode direct playlist if no other direct candidate yielded >= 2 real lessons
            if (bestFallbackSingle != null && directCandidates.none { it.videoCount >= 3 }) {
                val (cand, absorbed) = bestFallbackSingle
                val realEpisodes = absorbed.episodes
                val saved = saveResourceCampBinding(
                    context = context,
                    resource = resource,
                    campTitle = absorbed.playlistTitle.ifBlank { cand.title.ifBlank { cleanTitle } },
                    instructor = cand.channelName.ifBlank { cleanTitle },
                    totalDays = realEpisodes.size,
                    currentDay = 1,
                    youtubeUrl = "https://www.youtube.com/playlist?list=${cand.playlistId}",
                    realEpisodes = realEpisodes,
                    isFromRealPlaylist = true,
                    isAutoMatched = true,
                    hasDirectBookPlaylist = true,
                    discoveryStatusMessage = "${realEpisodes.size} gerçek ders içe aktarıldı. En alakalı ${rankedCandidates.size} seçenekten istediğini seçebilirsin.",
                    candidatePlaylists = rankedCandidates
                ).copy(skippedIntroCount = absorbed.skippedIntroCount)
                val updatedMap = _bindingsByResourceId.value.toMutableMap().apply { put(resource.id, saved) }
                _bindingsByResourceId.value = updatedMap
                persistBindingsToPrefs(context, updatedMap)
                return@withContext saved
            }
        }

        // 5. Fallback: ONLY check single videos when NO multi-video playlist candidates exist!
        // Prevents silently collapsing a 30-60 video camp into a 1-video binding!
        val hasMultiVideoPlaylistCandidates = rankedCandidates.any { it.videoCount >= 3 }
        val topDirectVideo = if (!hasMultiVideoPlaylistCandidates) {
            generalHtml?.let { html ->
                extractSearchVideosFromHtml(html)
                    .take(3)
                    .firstOrNull { v ->
                        !isIntroOrNonLessonVideo(v.title, v.durationLabel) &&
                            isRelevantYouTubeMatch(cleanTitle, cleanSubject, v.title, v.channelName)
                    }
            }
        } else null

        if (topDirectVideo != null) {
            val cleanEpTitle = cleanRealPlaylistVideoTitle(topDirectVideo.title)
            val singleEp = CampDayEpisode(
                dayNumber = 1,
                topicTitle = cleanEpTitle,
                videoId = topDirectVideo.videoId,
                playlistId = "",
                customUrl = "https://www.youtube.com/watch?v=${topDirectVideo.videoId}",
                searchQuery = topDirectVideo.title,
                isCompleted = false,
                mappedTopic = mapVideoTitleToCurriculumTopic(cleanSubject, cleanEpTitle)
            )
            return@withContext saveResourceCampBinding(
                context = context,
                resource = resource,
                campTitle = cleanEpTitle,
                instructor = topDirectVideo.channelName.ifBlank { cleanTitle },
                totalDays = 1,
                currentDay = 1,
                youtubeUrl = "https://www.youtube.com/watch?v=${topDirectVideo.videoId}",
                realEpisodes = listOf(singleEp),
                isFromRealPlaylist = false,
                isAutoMatched = true,
                hasDirectBookPlaylist = true,
                discoveryStatusMessage = "Kitapla uyumlu video bulundu; aşağıdan en alakalı ${rankedCandidates.size} kampı da inceleyebilirsin.",
                candidatePlaylists = rankedCandidates
            )
        }

        // 6. No direct book playlist imported -> state clearly AND offer strictly Top 3 relevant camps!
        val honestMsg = if (rankedCandidates.isNotEmpty()) {
            if (hasDirectBookMatch) {
                "En alakalı ${rankedCandidates.size} oynatma listesi bulundu. Aşağıdan birini seçerek tüm derslerini içe aktarabilirsin."
            } else {
                "Bu kitap için doğrudan oynatma listesi bulunamadı. ${cleanSubject.ifBlank { "Bu ders" }} için en alakalı ${rankedCandidates.size} kampı seçebilir veya videosuz devam edebilirsin."
            }
        } else {
            "Bu kitap için YouTube'da uyumlu oynatma listesi bulunamadı; istersen kendi liste bağlantını yapıştırabilir veya videosuz devam edebilirsin."
        }
        clearResourceVideoBinding(
            context = context,
            resource = resource,
            statusMessage = honestMsg,
            candidatePlaylists = rankedCandidates
        )
    }

    /**
     * Resolves direct playable YouTube videos (real 11-char `videoId`s) for a camp episode on `Dispatchers.IO`,
     * avoiding YouTube search pages inside the studio player. Always skips intro/promo videos.
     */
    suspend fun resolveDirectVideosForEpisode(
        context: Context,
        campTitle: String,
        subject: String,
        episode: CampDayEpisode
    ): List<ResolvedYouTubeVideo> = withContext(Dispatchers.IO) {
        if (episode.videoId.length == 11) {
            return@withContext listOf(
                ResolvedYouTubeVideo(
                    videoId = episode.videoId,
                    title = episode.topicTitle.ifBlank { campTitle },
                    channelName = campTitle
                )
            )
        }

        val cleanQuery = episode.searchQuery.trim()
            .ifBlank { "$campTitle $subject ${episode.topicTitle.substringBefore(" (").trim()} konu anlatımı" }
        val cacheKey = if (episode.playlistId.isNotBlank()) {
            "pl_v3_${episode.playlistId}_d${episode.dayNumber}"
        } else {
            "q_v2_${cleanQuery.lowercase(TR_LOCALE).take(120)}"
        }

        // 1. Instant local cache check
        val cachePrefs = context.applicationContext.getSharedPreferences(VIDEO_CACHE_PREFS, Context.MODE_PRIVATE)
        val cachedJson = cachePrefs.getString(cacheKey, null)
        if (!cachedJson.isNullOrBlank()) {
            val cached = parseCachedResolvedVideos(cachedJson)
            if (cached.isNotEmpty()) return@withContext cached
        }

        // 2. Live resolution from YouTube Playlist via 4-layer engine (stripping intro/promo videos!)
        val resolved = mutableListOf<ResolvedYouTubeVideo>()
        if (episode.playlistId.isNotBlank()) {
            val (_, rawVideos) = fetchRealPlaylistVideosWithTitle(episode.playlistId)
            val realEpisodes = buildEpisodesFromRealPlaylistVideos(episode.playlistId, rawVideos, subject)
            if (realEpisodes.isNotEmpty()) {
                val idx = (episode.dayNumber - 1).coerceIn(0, realEpisodes.lastIndex)
                val target = realEpisodes[idx]
                resolved.add(
                    ResolvedYouTubeVideo(
                        videoId = target.videoId,
                        title = target.topicTitle,
                        channelName = campTitle
                    )
                )
                realEpisodes.forEach { ep ->
                    if (resolved.size < 5 && resolved.none { it.videoId == ep.videoId }) {
                        resolved.add(
                            ResolvedYouTubeVideo(
                                videoId = ep.videoId,
                                title = ep.topicTitle,
                                channelName = campTitle
                            )
                        )
                    }
                }
            }
        }

        if (resolved.isEmpty()) {
            val encoded = java.net.URLEncoder.encode(cleanQuery, "UTF-8")
            val searchUrl = "https://www.youtube.com/results?search_query=$encoded&hl=tr&gl=TR"
            val html = fetchHtmlQuietly(searchUrl)
            if (!html.isNullOrBlank()) {
                val rawCandidates = extractSearchVideosFromHtml(html)
                    .filter { !isIntroOrNonLessonVideo(it.title, it.durationLabel) }
                val queryTokens = normalizeForMatch(cleanQuery)
                    .split(" ")
                    .filter { it.length >= 3 && it !in GENERIC_BOOK_STOPWORDS }

                val scored = rawCandidates.sortedByDescending { cand ->
                    val hay = normalizeForMatch("${cand.title} ${cand.channelName}")
                    var score = queryTokens.count { hay.contains(it) } * 12
                    if (hay.contains(normalizeForMatch(episode.topicTitle.substringBefore(" (")))) score += 20
                    score
                }
                resolved.addAll(scored.take(5))
            }
        }

        if (resolved.isNotEmpty()) {
            runCatching {
                val arr = JSONArray()
                resolved.forEach { v ->
                    arr.put(
                        JSONObject().apply {
                            put("id", v.videoId)
                            put("t", v.title)
                            put("c", v.channelName)
                            put("d", v.durationLabel)
                        }
                    )
                }
                cachePrefs.edit().putString(cacheKey, arr.toString()).apply()
            }
        }

        resolved
    }

    /**
     * Fetches the spoken caption/transcript lines around [centerSeconds] (±[windowRadiusSeconds])
     * for [videoId] so Studio AI can directly answer questions like "4.5 dakikadaki formül neden öyle?".
     */
    suspend fun fetchYouTubeTranscriptWindow(
        videoId: String,
        centerSeconds: Int,
        windowRadiusSeconds: Int = 75
    ): String = withContext(Dispatchers.IO) {
        if (videoId.length != 11) return@withContext ""
        val lines = synchronized(transcriptCache) { transcriptCache[videoId] } ?: run {
            val fetched = fetchCaptionLinesForVideo(videoId)
            if (fetched.isNotEmpty()) {
                synchronized(transcriptCache) { transcriptCache[videoId] = fetched }
            }
            fetched
        }
        if (lines.isEmpty()) return@withContext ""

        val minSec = (centerSeconds - windowRadiusSeconds).coerceAtLeast(0)
        val maxSec = centerSeconds + windowRadiusSeconds
        val window = lines.filter { it.startSec in minSec..maxSec }
            .ifEmpty { lines.take(18) }

        window.joinToString("\n") { line ->
            "[${formatSecondsAsTimestamp(line.startSec)}] ${line.text}"
        }.take(2400)
    }

    private fun fetchCaptionLinesForVideo(videoId: String): List<TranscriptLine> {
        val watchHtml = fetchHtmlQuietly("https://www.youtube.com/watch?v=$videoId&hl=tr") ?: return emptyList()
        val tracksMatch = Regex(""""captionTracks":(\[[\s\S]*?\])""").find(watchHtml) ?: return emptyList()
        val tracksArr = runCatching { JSONArray(tracksMatch.groupValues[1]) }.getOrNull() ?: return emptyList()
        if (tracksArr.length() == 0) return emptyList()

        var chosenBaseUrl = ""
        for (i in 0 until tracksArr.length()) {
            val obj = tracksArr.optJSONObject(i) ?: continue
            val lang = obj.optString("languageCode", "")
            val url = obj.optString("baseUrl", "").replace("\\u0026", "&")
            if (url.isBlank()) continue
            if (lang.startsWith("tr", ignoreCase = true)) {
                chosenBaseUrl = url
                break
            }
            if (chosenBaseUrl.isBlank()) chosenBaseUrl = url
        }
        if (chosenBaseUrl.isBlank()) return emptyList()

        val xml = fetchHtmlQuietly(chosenBaseUrl) ?: return emptyList()
        val textTagRegex = Regex("""<text\s+start="([\d.]+)"[^>]*>([\s\S]*?)</text>""")
        val out = mutableListOf<TranscriptLine>()
        for (m in textTagRegex.findAll(xml)) {
            val sec = m.groupValues[1].toDoubleOrNull()?.toInt() ?: continue
            val cleanText = decodeHtmlEntities(m.groupValues[2])
                .replace(Regex("""<[^>]+>"""), " ")
                .replace(Regex("""\s+"""), " ")
                .trim()
            if (cleanText.isNotBlank()) {
                out.add(TranscriptLine(sec, cleanText))
            }
        }
        return out
    }

    private fun decodeHtmlEntities(raw: String): String =
        raw.replace("&amp;", "&")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&quot;", "\"")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")

    private const val YT_CONSENT_COOKIE =
        "SOCS=CAESEwgDEgk0ODE3Nzk3MjQaAmVuIAEaBgiA_LyaBg; CONSENT=YES+cb.20210328-17-p0.en+FX+917"
    private const val YT_WEB_CLIENT_VERSION = "2.20250501.00.00"
    private const val YT_ANDROID_CLIENT_VERSION = "19.29.37"
    private const val YT_ANDROID_UA = "com.google.android.youtube/19.29.37 (Linux; U; Android 14) gzip"

    private fun readHttpBodyWithGzip(conn: java.net.HttpURLConnection, maxChars: Int = 8_000_000): String {
        val rawStream = conn.inputStream
        val decodedStream = if (conn.contentEncoding?.equals("gzip", ignoreCase = true) == true) {
            java.util.zip.GZIPInputStream(rawStream)
        } else {
            rawStream
        }
        return decodedStream.bufferedReader(Charsets.UTF_8).use { reader ->
            val buf = CharArray(8192)
            val sb = StringBuilder()
            var total = 0
            while (total < maxChars) {
                val read = reader.read(buf)
                if (read <= 0) break
                sb.append(buf, 0, read)
                total += read
            }
            sb.toString()
        }
    }

    private fun fetchHtmlQuietly(urlString: String): String? {
        return runCatching {
            val conn = (java.net.URL(urlString).openConnection() as java.net.HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 14_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", YT_DESKTOP_UA)
                setRequestProperty("Accept-Language", "tr-TR,tr;q=0.9,en-US;q=0.8")
                setRequestProperty("Accept-Encoding", "gzip")
                setRequestProperty("Cookie", YT_CONSENT_COOKIE)
            }
            try {
                if (conn.responseCode in 200..299) {
                    readHttpBodyWithGzip(conn, maxChars = 8_000_000)
                } else null
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    private fun postJsonQuietly(
        urlString: String,
        jsonBody: String,
        userAgent: String = YT_DESKTOP_UA,
        extraHeaders: Map<String, String> = emptyMap()
    ): String? {
        return runCatching {
            val conn = (java.net.URL(urlString).openConnection() as java.net.HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 10_000
                readTimeout = 14_000
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Accept-Encoding", "gzip")
                setRequestProperty("Accept-Language", "tr-TR,tr;q=0.9,en-US;q=0.8")
                setRequestProperty("User-Agent", userAgent)
                setRequestProperty("Origin", "https://www.youtube.com")
                setRequestProperty("Cookie", YT_CONSENT_COOKIE)
                extraHeaders.forEach { (k, v) -> setRequestProperty(k, v) }
            }
            try {
                conn.outputStream.use { os ->
                    os.write(jsonBody.toByteArray(Charsets.UTF_8))
                }
                if (conn.responseCode in 200..299) {
                    readHttpBodyWithGzip(conn, maxChars = 8_000_000)
                } else null
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    private fun buildInnerTubeContextJson(
        clientName: String,
        clientVersion: String,
        androidSdkVersion: Int? = null
    ): com.google.gson.JsonObject {
        val client = com.google.gson.JsonObject().apply {
            addProperty("clientName", clientName)
            addProperty("clientVersion", clientVersion)
            addProperty("hl", "tr")
            addProperty("gl", "TR")
            addProperty("utcOffsetMinutes", 180)
            if (androidSdkVersion != null) {
                addProperty("androidSdkVersion", androidSdkVersion)
            }
        }
        return com.google.gson.JsonObject().apply {
            add("client", client)
        }
    }

    internal data class InnerTubePlaylistParseResult(
        val playlistTitle: String,
        val videos: List<ResolvedYouTubeVideo>,
        val continuationToken: String
    )

    internal fun extractPlaylistTitleFromJson(root: com.google.gson.JsonElement?): String {
        if (root == null || !root.isJsonObject) return ""
        val obj = root.asJsonObject
        // 1. metadata.playlistMetadataRenderer.title
        obj.getAsJsonObject("metadata")
            ?.getAsJsonObject("playlistMetadataRenderer")
            ?.get("title")
            ?.let { extractTextFromJsonElement(it).trim() }
            ?.takeIf { it.isNotBlank() }
            ?.let { return it }
        // 2. header.playlistHeaderRenderer.title
        obj.getAsJsonObject("header")
            ?.getAsJsonObject("playlistHeaderRenderer")
            ?.get("title")
            ?.let { extractTextFromJsonElement(it).trim() }
            ?.takeIf { it.isNotBlank() }
            ?.let { return it }
        // 3. header.pageHeaderRenderer.pageTitle / pageHeaderViewModel.title
        val pageHeader = obj.getAsJsonObject("header")?.getAsJsonObject("pageHeaderRenderer")
        if (pageHeader != null) {
            extractTextFromJsonElement(pageHeader.get("pageTitle")).trim()
                .takeIf { it.isNotBlank() }
                ?.let { return it }
            pageHeader.getAsJsonObject("content")
                ?.getAsJsonObject("pageHeaderViewModel")
                ?.getAsJsonObject("title")
                ?.getAsJsonObject("dynamicTextViewModel")
                ?.get("text")
                ?.let { extractTextFromJsonElement(it).trim() }
                ?.takeIf { it.isNotBlank() }
                ?.let { return it }
        }
        // 4. contents.twoColumnWatchNextResults.playlist.playlist.title (InnerTube /next)
        obj.getAsJsonObject("contents")
            ?.getAsJsonObject("twoColumnWatchNextResults")
            ?.getAsJsonObject("playlist")
            ?.getAsJsonObject("playlist")
            ?.get("title")
            ?.let { extractTextFromJsonElement(it).trim() }
            ?.takeIf { it.isNotBlank() }
            ?.let { return it }
        return ""
    }

    internal fun extractContinuationTokenFromJson(element: com.google.gson.JsonElement?): String {
        if (element == null || element.isJsonNull) return ""
        if (element.isJsonArray) {
            for (child in element.asJsonArray) {
                val found = extractContinuationTokenFromJson(child)
                if (found.isNotBlank()) return found
            }
            return ""
        }
        if (!element.isJsonObject) return ""
        val obj = element.asJsonObject
        val contItem = obj.get("continuationItemRenderer")?.takeIf { it.isJsonObject }?.asJsonObject
        if (contItem != null) {
            val token = contItem.getAsJsonObject("continuationEndpoint")
                ?.getAsJsonObject("continuationCommand")
                ?.get("token")
                ?.takeIf { it.isJsonPrimitive }
                ?.asString
                ?.trim()
                .orEmpty()
            if (token.isNotBlank()) return token
        }
        for ((_, value) in obj.entrySet()) {
            if (value.isJsonObject || value.isJsonArray) {
                val found = extractContinuationTokenFromJson(value)
                if (found.isNotBlank()) return found
            }
        }
        return ""
    }

    internal fun extractPlaylistDataFromInnerTubeJson(rawJson: String): InnerTubePlaylistParseResult {
        if (rawJson.isBlank()) return InnerTubePlaylistParseResult("", emptyList(), "")
        return runCatching {
            val root = com.google.gson.JsonParser.parseString(rawJson)
            val title = extractPlaylistTitleFromJson(root)
            val videos = mutableListOf<ResolvedYouTubeVideo>()
            val seen = HashSet<String>()
            walkJsonTreeForPlaylistVideos(root, videos, seen, insidePlaylistContainer = false)
            val token = extractContinuationTokenFromJson(root)
            InnerTubePlaylistParseResult(title, videos, token)
        }.getOrDefault(InnerTubePlaylistParseResult("", emptyList(), ""))
    }

    internal fun extractPlaylistVideosFromAtomXml(xml: String): Pair<String, List<ResolvedYouTubeVideo>> {
        if (xml.isBlank()) return "" to emptyList()
        val entryIdx = xml.indexOf("<entry>")
        val headerPart = if (entryIdx > 0) xml.substring(0, entryIdx) else xml
        val playlistTitle = Regex("""<title>([\s\S]*?)</title>""")
            .find(headerPart)
            ?.groupValues?.getOrNull(1)
            ?.let { decodeHtmlEntities(it).trim() }
            .orEmpty()

        val entryRegex = Regex("""<entry>([\s\S]*?)</entry>""")
        val vidRegex = Regex("""<yt:videoId>([a-zA-Z0-9_-]{11})</yt:videoId>""")
        val titleRegex = Regex("""<title>([\s\S]*?)</title>""")
        val authorRegex = Regex("""<author>[\s\S]*?<name>([\s\S]*?)</name>[\s\S]*?</author>""")

        val out = mutableListOf<ResolvedYouTubeVideo>()
        val seen = HashSet<String>()
        for (m in entryRegex.findAll(xml)) {
            val block = m.groupValues[1]
            val vid = vidRegex.find(block)?.groupValues?.getOrNull(1).orEmpty()
            if (vid.length != 11 || !seen.add(vid)) continue
            val title = titleRegex.find(block)?.groupValues?.getOrNull(1)
                ?.let { decodeHtmlEntities(it).trim() }
                ?.ifBlank { "Kamp Videosu" }
                ?: "Kamp Videosu"
            val channel = authorRegex.find(block)?.groupValues?.getOrNull(1)
                ?.let { decodeHtmlEntities(it).trim() }
                .orEmpty()
            out.add(ResolvedYouTubeVideo(videoId = vid, title = title, channelName = channel))
        }
        return playlistTitle to out
    }

    /**
     * 4-Layer Resilient YouTube Playlist Fetcher:
     * - Layer 1A: InnerTube `POST /youtubei/v1/browse` (`WEB` client) + up to 1 continuation page (absorbs up to 200 videos cleanly!).
     * - Layer 1B: InnerTube `POST /youtubei/v1/browse` (`ANDROID` client) fallback.
     * - Layer 2: Desktop HTML `GET /playlist?list=...` with `SOCS` + `CONSENT` cookies, gzip decompression, and 8MB read cap.
     * - Layer 3: InnerTube `POST /youtubei/v1/next` (`playlistPanelVideoRenderer` list).
     * - Layer 4: Official public YouTube Atom RSS Feed (`/feeds/videos.xml?playlist_id=...`).
     * Stops immediately as soon as any layer extracts >= 2 real videos; otherwise keeps the richest result across all layers.
     */
    private fun fetchRealPlaylistVideosWithTitle(playlistId: String): Pair<String, List<ResolvedYouTubeVideo>> {
        if (playlistId.isBlank()) return "" to emptyList()
        val browseId = if (playlistId.startsWith("VL")) playlistId else "VL$playlistId"
        var bestTitle = ""
        var bestVideos: List<ResolvedYouTubeVideo> = emptyList()

        fun merge(title: String, videos: List<ResolvedYouTubeVideo>) {
            if (title.isNotBlank() && bestTitle.isBlank()) bestTitle = title
            if (videos.size > bestVideos.size) {
                bestVideos = videos
                if (title.isNotBlank()) bestTitle = title
            }
        }

        // Layer 1A: InnerTube /browse (WEB) + continuation
        run {
            val reqObj = com.google.gson.JsonObject().apply {
                add("context", buildInnerTubeContextJson("WEB", YT_WEB_CLIENT_VERSION))
                addProperty("browseId", browseId)
            }
            val webHeaders = mapOf(
                "Referer" to "https://www.youtube.com/playlist?list=$playlistId",
                "X-YouTube-Client-Name" to "1",
                "X-YouTube-Client-Version" to YT_WEB_CLIENT_VERSION
            )
            val raw = postJsonQuietly(
                urlString = "https://www.youtube.com/youtubei/v1/browse?prettyPrint=false",
                jsonBody = reqObj.toString(),
                userAgent = YT_DESKTOP_UA,
                extraHeaders = webHeaders
            )
            if (!raw.isNullOrBlank()) {
                val parsed = extractPlaylistDataFromInnerTubeJson(raw)
                val combined = parsed.videos.toMutableList()
                val seenIds = combined.mapTo(HashSet()) { it.videoId }
                if (parsed.continuationToken.isNotBlank() && combined.size in 1..199) {
                    val contReq = com.google.gson.JsonObject().apply {
                        add("context", buildInnerTubeContextJson("WEB", YT_WEB_CLIENT_VERSION))
                        addProperty("continuation", parsed.continuationToken)
                    }
                    val contRaw = postJsonQuietly(
                        urlString = "https://www.youtube.com/youtubei/v1/browse?prettyPrint=false",
                        jsonBody = contReq.toString(),
                        userAgent = YT_DESKTOP_UA,
                        extraHeaders = webHeaders
                    )
                    if (!contRaw.isNullOrBlank()) {
                        val nextPage = extractPlaylistDataFromInnerTubeJson(contRaw)
                        for (v in nextPage.videos) {
                            if (combined.size >= 200) break
                            if (seenIds.add(v.videoId)) combined.add(v)
                        }
                    }
                }
                merge(parsed.playlistTitle, combined)
                if (bestVideos.size >= 2) return bestTitle to bestVideos
            }
        }

        // Layer 1B: InnerTube /browse (ANDROID)
        run {
            val reqObj = com.google.gson.JsonObject().apply {
                add("context", buildInnerTubeContextJson("ANDROID", YT_ANDROID_CLIENT_VERSION, androidSdkVersion = 34))
                addProperty("browseId", browseId)
            }
            val raw = postJsonQuietly(
                urlString = "https://www.youtube.com/youtubei/v1/browse?prettyPrint=false",
                jsonBody = reqObj.toString(),
                userAgent = YT_ANDROID_UA,
                extraHeaders = mapOf(
                    "X-YouTube-Client-Name" to "3",
                    "X-YouTube-Client-Version" to YT_ANDROID_CLIENT_VERSION
                )
            )
            if (!raw.isNullOrBlank()) {
                val parsed = extractPlaylistDataFromInnerTubeJson(raw)
                merge(parsed.playlistTitle, parsed.videos)
                if (bestVideos.size >= 2) return bestTitle to bestVideos
            }
        }

        // Layer 2: Desktop HTML (8MB gzip + SOCS cookie + structural ytInitialData + fixed regex)
        run {
            val html = fetchHtmlQuietly("https://www.youtube.com/playlist?list=$playlistId&hl=tr&gl=TR")
            if (!html.isNullOrBlank()) {
                val title = extractPlaylistTitleFromHtml(html)
                val videos = extractPlaylistVideosFromHtml(html)
                merge(title, videos)
                if (bestVideos.size >= 2) return bestTitle to bestVideos
            }
        }

        // Layer 3: InnerTube /next (returns playlistPanelVideoRenderer items directly)
        run {
            val reqObj = com.google.gson.JsonObject().apply {
                add("context", buildInnerTubeContextJson("WEB", YT_WEB_CLIENT_VERSION))
                addProperty("playlistId", playlistId)
            }
            val raw = postJsonQuietly(
                urlString = "https://www.youtube.com/youtubei/v1/next?prettyPrint=false",
                jsonBody = reqObj.toString(),
                userAgent = YT_DESKTOP_UA,
                extraHeaders = mapOf(
                    "Referer" to "https://www.youtube.com/playlist?list=$playlistId",
                    "X-YouTube-Client-Name" to "1",
                    "X-YouTube-Client-Version" to YT_WEB_CLIENT_VERSION
                )
            )
            if (!raw.isNullOrBlank()) {
                val parsed = extractPlaylistDataFromInnerTubeJson(raw)
                merge(parsed.playlistTitle, parsed.videos)
                if (bestVideos.size >= 2) return bestTitle to bestVideos
            }
        }

        // Layer 4: Official YouTube Public Atom RSS Feed
        run {
            val xml = fetchHtmlQuietly("https://www.youtube.com/feeds/videos.xml?playlist_id=$playlistId")
            if (!xml.isNullOrBlank()) {
                val (title, videos) = extractPlaylistVideosFromAtomXml(xml)
                merge(title, videos)
            }
        }

        return bestTitle to bestVideos
    }

    private fun searchYouTubePlaylistsViaInnerTube(
        query: String,
        playlistsOnly: Boolean = true
    ): List<DiscoveredYouTubePlaylist> {
        val cleanQ = query.trim()
        if (cleanQ.isBlank()) return emptyList()
        val reqObj = com.google.gson.JsonObject().apply {
            add("context", buildInnerTubeContextJson("WEB", YT_WEB_CLIENT_VERSION))
            addProperty("query", cleanQ)
            if (playlistsOnly) addProperty("params", "EgIQAw==")
        }
        val raw = postJsonQuietly(
            urlString = "https://www.youtube.com/youtubei/v1/search?prettyPrint=false",
            jsonBody = reqObj.toString(),
            userAgent = YT_DESKTOP_UA,
            extraHeaders = mapOf(
                "X-YouTube-Client-Name" to "1",
                "X-YouTube-Client-Version" to YT_WEB_CLIENT_VERSION
            )
        ) ?: return emptyList()

        val out = mutableListOf<DiscoveredYouTubePlaylist>()
        val seen = HashSet<String>()
        runCatching {
            val root = com.google.gson.JsonParser.parseString(raw)
            walkJsonTreeForPlaylists(root, out, seen)
        }
        return out
    }

    private fun decodeJsHexEscapedJson(escaped: String): String {
        val sb = StringBuilder(escaped.length)
        var i = 0
        while (i < escaped.length) {
            val ch = escaped[i]
            if (ch == '\\' && i + 1 < escaped.length) {
                val next = escaped[i + 1]
                if (next == 'x' && i + 3 < escaped.length) {
                    val code = escaped.substring(i + 2, i + 4).toIntOrNull(16)
                    if (code != null) {
                        sb.append(code.toChar())
                        i += 4
                        continue
                    }
                } else if (next == '\'' || next == '"' || next == '\\') {
                    sb.append(next)
                    i += 2
                    continue
                }
            }
            sb.append(ch)
            i++
        }
        return sb.toString()
    }

    /**
     * Brace-balanced extractor for `var ytInitialData = {...};` AND single-quoted hex-escaped
     * `var ytInitialData = '\x7b...\x7d';` inside YouTube HTML pages.
     * Completely immune to nested thumbnail arrays, large objects, and field reordering.
     */
    internal fun extractYtInitialDataJson(html: String): String? {
        val markers = listOf("var ytInitialData = ", "window[\"ytInitialData\"] = ", "ytInitialData = ")
        var markerEnd = -1
        for (marker in markers) {
            val idx = html.indexOf(marker)
            if (idx >= 0) {
                markerEnd = idx + marker.length
                break
            }
        }
        if (markerEnd < 0) return null

        var cursor = markerEnd
        while (cursor < html.length && html[cursor].isWhitespace()) cursor++
        if (cursor >= html.length) return null

        // Handle hex-escaped single-quoted form: var ytInitialData = '\x7b...\x7d';
        if (html[cursor] == '\'') {
            val strStart = cursor + 1
            var i = strStart
            var esc = false
            while (i < html.length) {
                val ch = html[i]
                if (esc) {
                    esc = false
                } else if (ch == '\\') {
                    esc = true
                } else if (ch == '\'') {
                    val decoded = decodeJsHexEscapedJson(html.substring(strStart, i))
                    return decoded.takeIf { it.startsWith("{") }
                }
                i++
            }
            return null
        }

        val braceStart = html.indexOf('{', cursor)
        if (braceStart < 0) return null

        var depth = 0
        var inString = false
        var escape = false
        for (i in braceStart until html.length) {
            val ch = html[i]
            if (escape) {
                escape = false
                continue
            }
            if (ch == '\\' && inString) {
                escape = true
                continue
            }
            if (ch == '"') {
                inString = !inString
                continue
            }
            if (!inString) {
                if (ch == '{') {
                    depth++
                } else if (ch == '}') {
                    depth--
                    if (depth == 0) {
                        return html.substring(braceStart, i + 1)
                    }
                }
            }
        }
        return null
    }

    private fun extractTextFromJsonElement(el: com.google.gson.JsonElement?): String {
        if (el == null || el.isJsonNull) return ""
        if (el.isJsonPrimitive) return el.asString.orEmpty()
        if (el.isJsonObject) {
            val obj = el.asJsonObject
            obj.get("simpleText")?.takeIf { it.isJsonPrimitive }?.let { return it.asString }
            obj.get("content")?.takeIf { it.isJsonPrimitive }?.let { return it.asString }
            val runs = obj.getAsJsonArray("runs")
            if (runs != null && runs.size() > 0) {
                val sb = StringBuilder()
                for (r in runs) {
                    if (r.isJsonObject) {
                        sb.append(r.asJsonObject.get("text")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty())
                    }
                }
                if (sb.isNotEmpty()) return sb.toString()
            }
        }
        return ""
    }

    private fun walkJsonTreeForPlaylists(
        element: com.google.gson.JsonElement?,
        out: MutableList<DiscoveredYouTubePlaylist>,
        seen: MutableSet<String>
    ) {
        if (element == null || element.isJsonNull || out.size >= 16) return
        if (element.isJsonArray) {
            for (child in element.asJsonArray) {
                walkJsonTreeForPlaylists(child, out, seen)
                if (out.size >= 16) return
            }
            return
        }
        if (!element.isJsonObject) return
        val obj = element.asJsonObject

        // 1. Classic playlistRenderer
        val plRenderer = obj.get("playlistRenderer")?.takeIf { it.isJsonObject }?.asJsonObject
        if (plRenderer != null) {
            val pid = plRenderer.get("playlistId")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
            if (pid.length >= 12 && seen.add(pid)) {
                val title = extractTextFromJsonElement(plRenderer.get("title")).trim()
                val channel = (extractTextFromJsonElement(plRenderer.get("shortBylineText"))
                    .ifBlank { extractTextFromJsonElement(plRenderer.get("longBylineText")) }
                    .ifBlank { extractTextFromJsonElement(plRenderer.get("ownerText")) }).trim()
                val countRaw = extractTextFromJsonElement(plRenderer.get("videoCount"))
                    .ifBlank { extractTextFromJsonElement(plRenderer.get("videoCountText")) }
                val count = Regex("""(\d{1,4})""").find(countRaw)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
                val publishedHint = extractTextFromJsonElement(plRenderer.get("publishedTimeText")).trim()
                val edYear = extractEditionYear("$title $publishedHint")
                if (title.isNotBlank()) {
                    out.add(
                        DiscoveredYouTubePlaylist(
                            playlistId = pid,
                            title = title,
                            channelName = channel,
                            videoCount = count,
                            editionYear = edYear,
                            updatedHint = publishedHint
                        )
                    )
                }
            }
        }

        // 2. Modern YouTube 2024-2026 lockupViewModel playlist card (immune to giant thumbnail arrays!)
        val lockup = obj.get("lockupViewModel")?.takeIf { it.isJsonObject }?.asJsonObject
        if (lockup != null) {
            val contentType = lockup.get("contentType")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
            val contentId = lockup.get("contentId")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
            val isPlaylistCard = contentType.contains("PLAYLIST", ignoreCase = true) ||
                contentId.startsWith("PL") || contentId.startsWith("OLAK")
            if (isPlaylistCard && contentId.length >= 12 && seen.add(contentId)) {
                val metaObj = lockup.getAsJsonObject("metadata")?.getAsJsonObject("lockupMetadataViewModel")
                val title = extractTextFromJsonElement(metaObj?.get("title")).trim()
                var channel = ""
                var updatedHint = ""
                val rows = metaObj?.getAsJsonObject("metadata")
                    ?.getAsJsonObject("contentMetadataViewModel")
                    ?.getAsJsonArray("metadataRows")
                if (rows != null) {
                    for (r in rows) {
                        val parts = r.takeIf { it.isJsonObject }?.asJsonObject?.getAsJsonArray("metadataParts") ?: continue
                        for (p in parts) {
                            val txt = extractTextFromJsonElement(p.takeIf { it.isJsonObject }?.asJsonObject?.get("text")).trim()
                            if (txt.isBlank()) continue
                            val lowerTxt = txt.lowercase(TR_LOCALE)
                            if (updatedHint.isBlank() && (
                                    lowerTxt.contains("güncellen") ||
                                    lowerTxt.contains("updated") ||
                                    lowerTxt.contains("önce") ||
                                    lowerTxt.contains("ago") ||
                                    lowerTxt.contains("bugün") ||
                                    lowerTxt.contains("today")
                                )
                            ) {
                                updatedHint = txt
                            } else if (channel.isBlank() &&
                                !lowerTxt.contains("oynatma") &&
                                !lowerTxt.contains("playlist") &&
                                !lowerTxt.contains("video") &&
                                !lowerTxt.contains("güncellen") &&
                                !lowerTxt.contains("updated")
                            ) {
                                channel = txt
                            }
                        }
                    }
                }
                val lockupStr = lockup.toString()
                val count = Regex("""(\d{1,4})\s*(?:video|videos|ders)""", RegexOption.IGNORE_CASE)
                    .find(lockupStr)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
                val edYear = extractEditionYear("$title $updatedHint")
                if (title.isNotBlank()) {
                    out.add(
                        DiscoveredYouTubePlaylist(
                            playlistId = contentId,
                            title = title,
                            channelName = channel,
                            videoCount = count,
                            editionYear = edYear,
                            updatedHint = updatedHint
                        )
                    )
                }
            }
        }

        // Recurse into child entries
        for ((key, value) in obj.entrySet()) {
            if (key == "playlistRenderer" || key == "lockupViewModel") continue
            if (value.isJsonObject || value.isJsonArray) {
                walkJsonTreeForPlaylists(value, out, seen)
                if (out.size >= 16) return
            }
        }
    }

    private fun walkJsonTreeForPlaylistVideos(
        element: com.google.gson.JsonElement?,
        out: MutableList<ResolvedYouTubeVideo>,
        seen: MutableSet<String>,
        insidePlaylistContainer: Boolean = false
    ) {
        if (element == null || element.isJsonNull || out.size >= 200) return
        if (element.isJsonArray) {
            for (child in element.asJsonArray) {
                walkJsonTreeForPlaylistVideos(child, out, seen, insidePlaylistContainer)
                if (out.size >= 200) return
            }
            return
        }
        if (!element.isJsonObject) return
        val obj = element.asJsonObject

        // 1. Classic playlistVideoRenderer (Web / Android /browse & HTML)
        val pvr = obj.get("playlistVideoRenderer")?.takeIf { it.isJsonObject }?.asJsonObject
        if (pvr != null) {
            val vid = pvr.get("videoId")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
            if (vid.length == 11 && seen.add(vid)) {
                val title = extractTextFromJsonElement(pvr.get("title")).trim().ifBlank { "Kamp Videosu" }
                val channel = extractTextFromJsonElement(pvr.get("shortBylineText")).trim()
                val duration = extractTextFromJsonElement(pvr.get("lengthText")).trim()
                out.add(ResolvedYouTubeVideo(videoId = vid, title = title, channelName = channel, durationLabel = duration))
            }
            return
        }

        // 2. playlistPanelVideoRenderer (InnerTube /next playlist queue — NEVER sidebar recs!)
        val ppvr = obj.get("playlistPanelVideoRenderer")?.takeIf { it.isJsonObject }?.asJsonObject
        if (ppvr != null) {
            val vid = ppvr.get("videoId")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
            if (vid.length == 11 && seen.add(vid)) {
                val title = extractTextFromJsonElement(ppvr.get("title")).trim().ifBlank { "Kamp Videosu" }
                val channel = extractTextFromJsonElement(ppvr.get("shortBylineText"))
                    .ifBlank { extractTextFromJsonElement(ppvr.get("longBylineText")) }
                    .trim()
                val duration = extractTextFromJsonElement(ppvr.get("lengthText")).trim()
                out.add(ResolvedYouTubeVideo(videoId = vid, title = title, channelName = channel, durationLabel = duration))
            }
            return
        }

        // 3. Container-scoped modern renderers inside playlistVideoListRenderer ONLY (guards against unrelated sidebar recs!)
        if (insidePlaylistContainer) {
            val vwcr = obj.get("videoWithContextRenderer")?.takeIf { it.isJsonObject }?.asJsonObject
            if (vwcr != null) {
                val vid = vwcr.get("videoId")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
                if (vid.length == 11 && seen.add(vid)) {
                    val title = extractTextFromJsonElement(vwcr.get("headline"))
                        .ifBlank { extractTextFromJsonElement(vwcr.get("title")) }
                        .trim().ifBlank { "Kamp Videosu" }
                    val channel = extractTextFromJsonElement(vwcr.get("shortBylineText")).trim()
                    val duration = extractTextFromJsonElement(vwcr.get("lengthText")).trim()
                    out.add(ResolvedYouTubeVideo(videoId = vid, title = title, channelName = channel, durationLabel = duration))
                }
                return
            }

            val lockup = obj.get("lockupViewModel")?.takeIf { it.isJsonObject }?.asJsonObject
            if (lockup != null) {
                val contentType = lockup.get("contentType")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
                val vid = lockup.get("contentId")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
                val isVideoCard = !contentType.contains("PLAYLIST", ignoreCase = true) && vid.length == 11
                if (isVideoCard && seen.add(vid)) {
                    val metaObj = lockup.getAsJsonObject("metadata")?.getAsJsonObject("lockupMetadataViewModel")
                    val title = extractTextFromJsonElement(metaObj?.get("title")).trim().ifBlank { "Kamp Videosu" }
                    val duration = Regex(""""text":"(\d{1,2}:\d{2}(?::\d{2})?)"""")
                        .find(lockup.toString())?.groupValues?.getOrNull(1).orEmpty()
                    out.add(ResolvedYouTubeVideo(videoId = vid, title = title, durationLabel = duration))
                }
                return
            }
        }

        for ((key, value) in obj.entrySet()) {
            if (value.isJsonObject || value.isJsonArray) {
                val childInContainer = insidePlaylistContainer ||
                    key == "playlistVideoListRenderer" ||
                    key == "playlistVideoListContinuation"
                walkJsonTreeForPlaylistVideos(value, out, seen, childInContainer)
                if (out.size >= 200) return
            }
        }
    }

    /**
     * Extracts YouTube playlists from YouTube search HTML using structural `ytInitialData` JSON tree parsing
     * (supporting BOTH classic `playlistRenderer` and modern `lockupViewModel` regardless of thumbnail size),
     * with a safe regex fallback for partial HTML fragments.
     */
    fun extractPlaylistsFromSearchHtml(html: String): List<DiscoveredYouTubePlaylist> {
        val out = mutableListOf<DiscoveredYouTubePlaylist>()
        val seen = HashSet<String>()

        // 1. Primary: Structural ytInitialData JSON tree traversal (100% immune to nested thumbnail brackets!)
        val initialDataJson = extractYtInitialDataJson(html)
        if (!initialDataJson.isNullOrBlank()) {
            runCatching {
                val root = com.google.gson.JsonParser.parseString(initialDataJson)
                walkJsonTreeForPlaylists(root, out, seen)
            }
        }
        if (out.isNotEmpty()) return out

        // 2. Fallback: Regex extraction for partial HTML snippets (preserves backwards compatibility)
        val plRendererRegex = Regex(""""playlistRenderer":\{"playlistId":"([a-zA-Z0-9_-]{12,})"[\s\S]{0,2400}?(?="playlistRenderer":|\}\]\}\}|\}\}\s*(?:\n|$))""")
        val simpleTitleRegex = Regex(""""title":\{"simpleText":"([^"\\]{2,160})"""")
        val runsTitleRegex = Regex(""""title":\{"runs":\[\{"text":"([^"\\]{2,160})"""")
        val ownerRegex = Regex(""""(?:shortBylineText|longBylineText|ownerText)":\{"runs":\[\{"text":"([^"\\]{2,90})"""")
        val countRegex = Regex(""""videoCount":"(\d{1,4})"""")

        for (match in plRendererRegex.findAll(html)) {
            val pid = match.groupValues[1]
            if (!seen.add(pid)) continue
            val chunk = match.value
            val title = (simpleTitleRegex.find(chunk)?.groupValues?.getOrNull(1)
                ?: runsTitleRegex.find(chunk)?.groupValues?.getOrNull(1))
                ?.let { unescapeJsonString(it) }
                .orEmpty()
            val channel = ownerRegex.find(chunk)?.groupValues?.getOrNull(1)?.let { unescapeJsonString(it) }.orEmpty()
            val count = countRegex.find(chunk)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
            if (title.isNotBlank()) {
                out.add(DiscoveredYouTubePlaylist(playlistId = pid, title = title, channelName = channel, videoCount = count))
            }
            if (out.size >= 10) break
        }

        // Wide fallback for lockupViewModel without premature `}}}` cutoff
        val contentIdRegex = Regex(""""contentId":"((?:PL|OLAK)[a-zA-Z0-9_-]{10,})"""")
        val lockupTitleRegex = Regex(""""lockupMetadataViewModel":\{"title":\{"content":"([^"\\]{2,160})"""")
        val lockupChannelRegex = Regex(""""metadataParts":\[\{"text":\{"content":"([^"\\]{2,90})"""")
        val lockupCountRegex = Regex("""(\d{1,4})\s*(?:video|videos)""", RegexOption.IGNORE_CASE)

        for (m in contentIdRegex.findAll(html)) {
            val pid = m.groupValues[1]
            if (!seen.add(pid)) continue
            val start = (m.range.first - 600).coerceAtLeast(0)
            val end = (m.range.last + 6000).coerceAtMost(html.length)
            val window = html.substring(start, end)
            val title = lockupTitleRegex.find(window)?.groupValues?.getOrNull(1)?.let { unescapeJsonString(it) }.orEmpty()
            val channel = lockupChannelRegex.find(window)?.groupValues?.getOrNull(1)?.let { unescapeJsonString(it) }.orEmpty()
            val count = lockupCountRegex.find(window)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
            if (title.isNotBlank()) {
                out.add(DiscoveredYouTubePlaylist(playlistId = pid, title = title, channelName = channel, videoCount = count))
            }
            if (out.size >= 12) break
        }

        return out
    }

    private fun extractPlaylistTitleFromHtml(html: String): String {
        val metaMatch = Regex(""""playlistMetadataRenderer":\{"title":"([^"\\]{2,180})"""").find(html)
        if (metaMatch != null) {
            return unescapeJsonString(metaMatch.groupValues[1]).trim()
        }
        val ogMatch = Regex("""<meta\s+property="og:title"\s+content="([^"]{2,180})"""").find(html)
        if (ogMatch != null) {
            return decodeHtmlEntities(ogMatch.groupValues[1]).trim()
        }
        return ""
    }

    private fun extractSearchVideosFromHtml(html: String): List<ResolvedYouTubeVideo> {
        val out = mutableListOf<ResolvedYouTubeVideo>()
        val seen = HashSet<String>()
        val rendererRegex = Regex(""""videoRenderer":\{"videoId":"([a-zA-Z0-9_-]{11})"[\s\S]{0,2200}?(?="videoRenderer":|\}\]\}\}|\}\}\s*(?:\n|$))""")
        val titleRegex = Regex(""""title":\{"runs":\[\{"text":"([^"\\]{2,160})"""")
        val ownerRegex = Regex(""""(?:ownerText|longBylineText)":\{"runs":\[\{"text":"([^"\\]{2,90})"""")
        val lenRegex = Regex(""""lengthText":\{[^\}]{0,180}"simpleText":"([0-9:]{3,10})"""")

        for (match in rendererRegex.findAll(html)) {
            val vid = match.groupValues[1]
            if (!seen.add(vid)) continue
            val chunk = match.value
            val title = titleRegex.find(chunk)?.groupValues?.getOrNull(1)?.let { unescapeJsonString(it) } ?: "Ders Videosu"
            val channel = ownerRegex.find(chunk)?.groupValues?.getOrNull(1)?.let { unescapeJsonString(it) }.orEmpty()
            val duration = lenRegex.find(chunk)?.groupValues?.getOrNull(1).orEmpty()
            out.add(ResolvedYouTubeVideo(videoId = vid, title = title, channelName = channel, durationLabel = duration))
            if (out.size >= 12) break
        }

        if (out.isEmpty()) {
            val fallbackRegex = Regex(""""videoId":"([a-zA-Z0-9_-]{11})"""")
            for (m in fallbackRegex.findAll(html)) {
                val vid = m.groupValues[1]
                if (seen.add(vid)) {
                    out.add(ResolvedYouTubeVideo(videoId = vid, title = "Ders Videosu"))
                    if (out.size >= 5) break
                }
            }
        }
        return out
    }

    fun extractPlaylistVideosFromHtml(html: String): List<ResolvedYouTubeVideo> {
        val out = mutableListOf<ResolvedYouTubeVideo>()
        val seen = HashSet<String>()

        // 1. Primary: Structural ytInitialData JSON tree traversal (handles up to 200 real playlist items)
        val initialDataJson = extractYtInitialDataJson(html)
        if (!initialDataJson.isNullOrBlank()) {
            runCatching {
                val root = com.google.gson.JsonParser.parseString(initialDataJson)
                walkJsonTreeForPlaylistVideos(root, out, seen, insidePlaylistContainer = false)
            }
        }
        if (out.isNotEmpty()) return out

        // 2. Fallback: Safe window-based regex extraction for partial/truncated HTML snippets
        // (NEVER truncates on nested thumbnail `}]}}` brackets before reaching `"title"`!)
        val startRegex = Regex(""""playlist(?:Panel)?VideoRenderer":\{"videoId":"([a-zA-Z0-9_-]{11})"""")
        val runsTitleRegex = Regex(""""title":\{"runs":\[\{"text":"([^"\\]{2,180})"""")
        val simpleTitleRegex = Regex(""""title":\{"simpleText":"([^"\\]{2,180})"""")
        val ownerRegex = Regex(""""shortBylineText":\{"runs":\[\{"text":"([^"\\]{2,90})"""")
        val lenRegex = Regex(""""lengthText":\{[^\}]{0,220}"simpleText":"([0-9:]{3,10})"""")

        val matches = startRegex.findAll(html).toList()
        for (idx in matches.indices) {
            val m = matches[idx]
            val vid = m.groupValues[1]
            if (!seen.add(vid)) continue
            val nextStart = if (idx + 1 < matches.size) matches[idx + 1].range.first else html.length
            val end = nextStart.coerceAtMost(m.range.first + 6_000)
            val chunk = html.substring(m.range.first, end)
            val title = (runsTitleRegex.find(chunk)?.groupValues?.getOrNull(1)
                ?: simpleTitleRegex.find(chunk)?.groupValues?.getOrNull(1))
                ?.let { unescapeJsonString(it) } ?: "Kamp Videosu"
            val channel = ownerRegex.find(chunk)?.groupValues?.getOrNull(1)?.let { unescapeJsonString(it) }.orEmpty()
            val duration = lenRegex.find(chunk)?.groupValues?.getOrNull(1).orEmpty()
            out.add(ResolvedYouTubeVideo(videoId = vid, title = title, channelName = channel, durationLabel = duration))
            if (out.size >= 200) break
        }
        return out
    }

    private fun unescapeJsonString(raw: String): String =
        runCatching { com.google.gson.JsonParser.parseString("\"$raw\"").asString }.getOrDefault(raw)

    private fun parseCachedResolvedVideos(rawJson: String): List<ResolvedYouTubeVideo> {
        return runCatching {
            val arr = JSONArray(rawJson)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                ResolvedYouTubeVideo(
                    videoId = obj.optString("id", ""),
                    title = obj.optString("t", ""),
                    channelName = obj.optString("c", ""),
                    durationLabel = obj.optString("d", "")
                )
            }.filter { it.videoId.length == 11 }
        }.getOrDefault(emptyList())
    }
}
