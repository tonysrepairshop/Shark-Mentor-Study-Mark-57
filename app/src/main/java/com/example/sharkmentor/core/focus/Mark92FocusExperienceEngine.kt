package com.example.sharkmentor.core.focus

import android.content.Context
import androidx.compose.runtime.Immutable
import com.example.sharkmentor.core.ai.GeminiCoreService
import com.example.sharkmentor.core.coaching.StudentDossierManager
import com.example.sharkmentor.core.timer.TimerMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

/**
 * Mark 92 Pure-JVM Focus Experience Engine:
 * 1. 4-quarter session progress dots + subtle remaining-time motivational nudges (Pomodoro & Deep Focus).
 * 2. Frame-accurate stopwatch/ring angular synchronization math (zero 59->0 wrap jump).
 * 3. Interest extraction for StudentDossier + AI-backed non-repeating break suggestion generator.
 * 4. Once-per-day Daily Bulletin eligibility & motivational tip selector.
 */
@Immutable
data class FocusQuarterState(
    val quarterIndex: Int, // 0..3
    val dotFillFractions: List<Float>, // size 4, each in 0f..1f
    val phrase: String,
)

@Immutable
data class BreakSuggestion(
    val title: String,
    val description: String,
    val interestTag: String,
    val durationBadge: String,
    val isAiGenerated: Boolean = false,
)

object Mark92FocusExperienceEngine {

    private val QUARTER_PHRASES: List<List<String>> = listOf(
        // Quarter 1 (0%–25%): Settling in
        listOf(
            "Ritim kuruluyor",
            "İlk adım tamam",
            "Sakin başla, akışa gir",
            "Zihin ısınıyor",
        ),
        // Quarter 2 (25%–50%): Building momentum
        listOf(
            "İyi gidiyorsun, yarı yola az kaldı",
            "Tempo tam kıvamında",
            "Odak derinleşiyor",
            "Harika akış, devam",
        ),
        // Quarter 3 (50%–75%): Pushing through
        listOf(
            "Yarıyı geçtin, ha gayret",
            "Son viraj yaklaşıyor",
            "En verimli dakikalar bunlar",
            "Bırakma, çok az kaldı",
        ),
        // Quarter 4 (75%–100%): Final stretch
        listOf(
            "Bitiş çizgisi göründü",
            "Son birkaç dakika, harikasın",
            "Tamamlamak üzeresin",
            "Güçlü bitir",
        ),
    )

    private val BULLETIN_MOTIVATION_LINES: List<String> = listOf(
        "Bugün mükemmel değil, istikrarlı bir blok yeter.",
        "İlk 10 dakikayı başlatmak, günün en zor eşiğini aşmaktır.",
        "Küçük bir odak bloğu bile bugünü dünden ileri taşır.",
        "Önce en önemli tek görevi seç; gerisi kendiliğinden açılır.",
        "Derin odak sessizce büyür, bugünkü ritmini koru.",
        "Her tamamlanan görev, akşamki huzurun temelidir.",
        "Hız değil yön önemli; bugünkü planına güven.",
    )

    private data class LocalInterestBucket(
        val keywords: List<String>,
        val tag: String,
        val suggestions: List<Pair<String, String>>,
    )

    private val LOCAL_INTEREST_BUCKETS: List<LocalInterestBucket> = listOf(
        LocalInterestBucket(
            keywords = listOf("müzik", "muzik", "şarkı", "sarki", "gitar", "piyano", "spotify", "dinle"),
            tag = "Müzik",
            suggestions = listOf(
                "Tek Parçalık Mini Konser" to "Gözlerini kapatıp sevdiğin tek bir enstrümantal veya akustik parçayı başından sonuna dinle.",
                "Ritimle Omuz Gevşetme" to "Sevdiğin bir şarkı açıp masadan kalk; parça bitene kadar odada hafifçe dolaş.",
                "Yeni Bir Melodi Keşfet" to "Daha önce dinlemediğin sakin bir lo-fi veya film müziği parçasını mola fonuna al.",
            ),
        ),
        LocalInterestBucket(
            keywords = listOf("kitap", "okuma", "roman", "şiir", "siir", "felsefe", "tarih", "dergi"),
            tag = "Okuma",
            suggestions = listOf(
                "3 Sayfa Kafa Dağıtma" to "Ders dışı sevdiğin kitaptan sadece 3 sayfa oku; zihnini bambaşka bir dünyaya taşı.",
                "Tek Sayfa Alıntı" to "Okuduğun kitaptan hoşuna giden bir cümleyi not alıp bir yudum su iç.",
            ),
        ),
        LocalInterestBucket(
            keywords = listOf("spor", "yürüyüş", "yuruyus", "basket", "futbol", "fitness", "koşu", "kosu", "egzersiz", "yüzme"),
            tag = "Hareket",
            suggestions = listOf(
                "2 Dakikalık Esneme Turu" to "Ayağa kalk, 10 omuz dairesi ve hafif sırt esnetmesiyle kan dolaşımını tazele.",
                "Pencere Önü Nefes & Adım" to "Oda içinde 150 adım atıp pencereden uzağa bakarak gözlerini dinlendir.",
            ),
        ),
        LocalInterestBucket(
            keywords = listOf("satranç", "satranc", "bulmaca", "oyun", "zeka", "sudoku", "strateji"),
            tag = "Strateji",
            suggestions = listOf(
                "Tek Hamlelik Satranç Bulmacası" to "Ekrana gömülmeden zihninde ya da tek bir hızlı bulmacada 2 dakikalık taktik çöz.",
                "Kısa Zihin Sıfırlama" to "Bir sonraki bloğu küçük bir strateji turu gibi planla, sonra 2 dakika sadece dinlen.",
            ),
        ),
        LocalInterestBucket(
            keywords = listOf("çizim", "cizim", "resim", "tasarım", "tasarim", "sanat", "fotoğraf", "fotograf"),
            tag = "Tasarım",
            suggestions = listOf(
                "60 Saniyelik Hızlı Eskiz" to "Bir kâğıt köşesine aklındaki tek bir objeyi hiç silmeden serbestçe çiz.",
                "Işık & Gölgelere Bak" to "Ekrandan başını kaldırıp penceredeki ışık ve gölgeleri 2 dakika izle; görsel yorgunluğu at.",
            ),
        ),
        LocalInterestBucket(
            keywords = listOf("kod", "yazılım", "yazilim", "teknoloji", "bilim", "uzay", "astronomi", "yapay zeka"),
            tag = "Teknoloji",
            suggestions = listOf(
                "Mikro Fikir Notu" to "Aklına gelen küçük bir proje veya uygulama fikrini tek satırda not et, sonra uzaklaş.",
                "Göz 20-20-20 Reset" to "Ekran yorgunluğunu sıfırlamak için 20 saniye uzağa odaklanıp bileklerini esnet.",
            ),
        ),
        LocalInterestBucket(
            keywords = listOf("kahve", "çay", "cay", "yemek", "mutfak", "doğa", "doga", "film", "dizi", "anime"),
            tag = "Keyif Molası",
            suggestions = listOf(
                "Sıcak İçecek Ritüeli" to "Telefonu masada bırakıp kendine taze bir su, çay veya kahve hazırla.",
                "Sessiz 3 Dakika" to "Hiçbir ekrana bakmadan pencereyi arala, temiz havada 5 derin nefes al.",
            ),
        ),
    )

    private val GENERAL_FALLBACK_SUGGESTIONS: List<Pair<String, String>> = listOf(
        "Pencereden Uzağa Bak" to "20-20-20 kuralıyla gözlerini dinlendirip bir bardak su iç.",
        "Masadan Kalk & Esne" to "Omuzlarını geriye aç, boynunu yavaşça esnet ve odada kısa bir tur at.",
        "Derin 4-4-4 Nefesi" to "4 saniye nefes al, 4 saniye tut, 4 saniye ver — 4 turda zihnini tazele.",
        "Ekransız 3 Dakika" to "Telefonu ters çevirip sadece birkaç dakika sessizlikte zihninin demlenmesine izin ver.",
        "Su & Hızlı Toparlanma" to "Bir bardak su iç, çalışma masanı 30 saniyede sadeleştir ve sonraki bloğa hazır ol.",
    )

    /**
     * Computes 4-quarter dot fill states and a subtle remaining-time motivational phrase
     * for Pomodoro and Deep Focus (BLOCK_90).
     */
    fun computeQuarterState(
        mode: TimerMode,
        progress: Float,
        sessionSeed: Int = 0,
    ): FocusQuarterState? {
        if (mode != TimerMode.POMODORO && mode != TimerMode.BLOCK_90) return null
        val p = progress.coerceIn(0f, 1f)
        val quarterIndex = ((p * 4f).toInt()).coerceIn(0, 3)
        val dotFills = List(4) { i ->
            val qStart = i * 0.25f
            ((p - qStart) / 0.25f).coerceIn(0f, 1f)
        }
        val pool = QUARTER_PHRASES[quarterIndex]
        val phrase = pool[abs(sessionSeed + quarterIndex) % pool.size]
        return FocusQuarterState(
            quarterIndex = quarterIndex,
            dotFillFractions = dotFills,
            phrase = phrase,
        )
    }

    /**
     * Pure-JVM continuous stopwatch angle in degrees [0f, 360f) for a given elapsed millisecond value.
     */
    fun computeStopwatchSweepDegrees(elapsedMillis: Long): Float {
        val safe = elapsedMillis.coerceAtLeast(0L)
        val withinMinute = safe % 60_000L
        return (withinMinute.toFloat() / 60_000f) * 360f
    }

    /**
     * Shortest signed angular delta in [-180f, 180f] so 359° -> 1° never jumps backward.
     */
    fun shortestAngleDeltaDegrees(fromDeg: Float, toDeg: Float): Float {
        var diff = (toDeg - fromDeg) % 360f
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        return diff
    }

    /**
     * Once-per-day Daily Bulletin gate.
     */
    fun shouldShowDailyBulletinToday(
        enabled: Boolean,
        lastShownDate: String,
        todayDate: LocalDate = LocalDate.now(),
    ): Boolean {
        if (!enabled) return false
        val todayKey = todayDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
        return lastShownDate.trim() != todayKey
    }

    fun todayDateKey(todayDate: LocalDate = LocalDate.now()): String =
        todayDate.format(DateTimeFormatter.ISO_LOCAL_DATE)

    fun pickDailyBulletinMotivation(todayDate: LocalDate = LocalDate.now()): String {
        val idx = abs(todayDate.dayOfYear) % BULLETIN_MOTIVATION_LINES.size
        return BULLETIN_MOTIVATION_LINES[idx]
    }

    /**
     * Detects natural Turkish interest/hobby mentions in Shark AI chat so they can be
     * persisted directly into StudentDossier.interests.
     */
    fun extractInterestsFromChatMessage(rawText: String): List<String> {
        val trimmed = rawText.trim()
        if (trimmed.length < 6) return emptyList()
        val lower = trimmed.lowercase(Locale("tr", "TR"))

        val triggerRegex = Regex(
            """(?iu)(?:ilgi alan(?:ım|im|larım|larim)|hobi(?:m|lerim)|boş zaman(?:ım|im|larımda|larimda)|molalarda|sevdiğim şeyler)\s*(?:[:=\-]|olarak|şunlar|sunlar|ise)?\s*([^\n.!?]{2,120})"""
        )
        val extracted = mutableListOf<String>()
        val match = triggerRegex.find(trimmed)
        if (match != null) {
            val payload = match.groupValues[1]
            payload.split(",", ";", " ve ", " ile ", "/")
                .map { it.trim().trimEnd('.', '!', '?') }
                .map { it.replace(Regex("""(?iu)\b(seviyorum|severim|hoşlanıyorum|hoslaniyorum|yapıyorum|yapiyorum|ilgileniyorum|var|ekle|kaydet)\b"""), "").trim() }
                .filter { it.length in 2..36 }
                .forEach { token ->
                    val cap = token.replaceFirstChar { ch ->
                        if (ch.isLowerCase()) ch.titlecase(Locale("tr", "TR")) else ch.toString()
                    }
                    extracted.add(cap)
                }
        }

        // Also match explicit "X seviyorum / hobim X" patterns for known interest keywords
        if (extracted.isEmpty() && (lower.contains("seviyorum") || lower.contains("severim") || lower.contains("hobim") || lower.contains("ilgi alan"))) {
            LOCAL_INTEREST_BUCKETS.forEach { bucket ->
                if (bucket.keywords.any { kw -> lower.contains(kw) }) {
                    extracted.add(bucket.tag)
                }
            }
        }

        return extracted.distinct().take(6)
    }

    /**
     * Picks a deterministic non-repeating local interest suggestion immediately (pure-JVM safe).
     */
    fun pickLocalBreakSuggestion(
        interests: List<String>,
        breakMinutes: Int,
        recentTitles: Set<String> = emptySet(),
        seed: Int = 0,
    ): BreakSuggestion {
        val durationBadge = "${breakMinutes.coerceIn(3, 30)} dk"
        val lowerInterests = interests.map { it.lowercase(Locale("tr", "TR")) }

        val matchedCandidates = mutableListOf<Triple<String, String, String>>()
        LOCAL_INTEREST_BUCKETS.forEach { bucket ->
            val matchedInterest = interests.firstOrNull { raw ->
                val l = raw.lowercase(Locale("tr", "TR"))
                bucket.keywords.any { kw -> l.contains(kw) }
            }
            if (matchedInterest != null || lowerInterests.any { li -> bucket.keywords.any { li.contains(it) } }) {
                val tagLabel = matchedInterest ?: bucket.tag
                bucket.suggestions.forEach { (title, desc) ->
                    matchedCandidates.add(Triple(title, desc, tagLabel))
                }
            }
        }

        if (matchedCandidates.isEmpty()) {
            val tag = interests.firstOrNull()?.takeIf { it.isNotBlank() } ?: "Yenilenme"
            GENERAL_FALLBACK_SUGGESTIONS.forEach { (title, desc) ->
                matchedCandidates.add(Triple(title, desc, tag))
            }
        }

        val fresh = matchedCandidates.filterNot { it.first in recentTitles }
        val pool = if (fresh.isNotEmpty()) fresh else matchedCandidates
        val chosen = pool[abs(seed) % pool.size]
        return BreakSuggestion(
            title = chosen.first,
            description = chosen.second,
            interestTag = chosen.third,
            durationBadge = durationBadge,
            isAiGenerated = false,
        )
    }

    /**
     * Generates a fresh, non-repeating AI break suggestion grounded in StudentDossier.interests,
     * falling back seamlessly to [pickLocalBreakSuggestion] if offline or timed out.
     */
    suspend fun generateAiBreakSuggestion(
        context: Context,
        breakMinutes: Int,
        lastSubject: String,
        recentTitles: Set<String> = emptySet(),
        seed: Int = 0,
    ): BreakSuggestion = withContext(Dispatchers.IO) {
        StudentDossierManager.ensureLoaded(context.applicationContext)
        val interests = StudentDossierManager.dossier.value.interests
        val fallback = pickLocalBreakSuggestion(
            interests = interests,
            breakMinutes = breakMinutes,
            recentTitles = recentTitles,
            seed = seed,
        )

        val interestLine = if (interests.isNotEmpty()) {
            interests.joinToString(", ")
        } else {
            "genel zihinsel dinlenme, kısa hareket, göz dinlendirme"
        }
        val avoidLine = if (recentTitles.isNotEmpty()) {
            "Şu başlıkları TEKRAR ETME: ${recentTitles.toList().takeLast(5).joinToString(" | ")}."
        } else ""

        val prompt = """
            Öğrenci az önce "$lastSubject" dersinden çıktı ve şimdi ${breakMinutes.coerceIn(3, 30)} dakikalık molada.
            Öğrencinin ilgi alanları: $interestLine.
            $avoidLine
            Bu mola süresine tam uyan, ekran bağımlılığı yaratmayan, zihni tazeleyen TEK bir yaratıcı mola önerisi ver.
            Sadece şu 2 satır formatında yanıt ver, başka hiçbir şey yazma:
            BASLIK: <en fazla 5 kelimelik kısa başlık>
            ACIKLAMA: <en fazla 20 kelimelik sıcak, uygulanabilir tek cümle>
        """.trimIndent()

        val aiText = withTimeoutOrNull(6_500L) {
            runCatching {
                GeminiCoreService(context.applicationContext)
                    .streamTextChatWithGemini(
                        systemInstruction = "Sen Shark Mentor'un kısa, sıcak ve yaratıcı mola koçusun.",
                        userPrompt = prompt,
                        temperature = 0.7f,
                        maxTokens = 256,
                    )
                    .getOrNull()
                    ?.trim()
            }.getOrNull()
        } ?: return@withContext fallback

        val title = Regex("""(?im)^BASLIK\s*:\s*(.+)$""").find(aiText)?.groupValues?.get(1)?.trim()
        val desc = Regex("""(?im)^ACIKLAMA\s*:\s*(.+)$""").find(aiText)?.groupValues?.get(1)?.trim()

        if (!title.isNullOrBlank() && !desc.isNullOrBlank() && title !in recentTitles) {
            BreakSuggestion(
                title = title.take(48),
                description = desc.take(180),
                interestTag = interests.firstOrNull()?.takeIf { it.isNotBlank() } ?: "Shark AI",
                durationBadge = "${breakMinutes.coerceIn(3, 30)} dk",
                isAiGenerated = true,
            )
        } else {
            fallback
        }
    }
}
