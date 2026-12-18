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
                "Hans Zimmer — Time (Canlı)" to "Kulaklığını takıp Hans Zimmer'ın 'Time' veya Ludovico Einaudi'nin 'Nuvole Bianche' performansını gözlerin kapalı dinle.",
                "Tiny Desk Mini Konser" to "YouTube'da NPR Tiny Desk serisinden sevdiğin bir sanatçının 5 dakikalık tek bir parçasını izle.",
                "Akustik Keşif Molası" to "Daha önce dinlemediğin sakin bir akustik veya film müziği albümünden tek bir parça açıp zihnini dinlendir.",
            ),
        ),
        LocalInterestBucket(
            keywords = listOf("kitap", "okuma", "roman", "şiir", "siir", "felsefe", "tarih", "dergi"),
            tag = "Kitap & Kültür",
            suggestions = listOf(
                "Stefan Zweig — Satranç'tan 4 Sayfa" to "Ders dışı akıcı bir öyküden veya Stefan Zweig'ın kısa bir novellasından sadece 4-5 sayfa okuyup dünyanı değiştir.",
                "Kısa Felsefe Videosu" to "YouTube'da 'Stoacılık' veya 'Marcus Aurelius — Kendime Düşünceler' üzerine 5 dakikalık bir özet video izle.",
                "Bilim & Tarih Kısa Yazı" to "İlginç bir tarihsel kırılma noktası ya da popüler bilim makalesinden tek bir başlık okuyup kahveni yudumla.",
            ),
        ),
        LocalInterestBucket(
            keywords = listOf("film", "dizi", "sinema", "anime", "belgesel", "youtube"),
            tag = "Film & Video",
            suggestions = listOf(
                "Interstellar / Inception Sahne Analizi" to "YouTube'da sevdiğin bir Christopher Nolan filminin 5 dakikalık sinematografi veya müzik analizini izle.",
                "Kurzgesagt Kısa Bilim Videosu" to "Kurzgesagt veya Barış Özcan'ın 6-8 dakikalık tek bir belgesel tadında videosuyla kafanı dağıt.",
                "Sevdiğin Diziden İkonik Sahne" to "Bölüm içine gömülmeden sadece en sevdiğin dizi veya animeden 4 dakikalık tek bir efsane sahneyi açıp keyif al.",
            ),
        ),
        LocalInterestBucket(
            keywords = listOf("spor", "yürüyüş", "yuruyus", "basket", "futbol", "fitness", "koşu", "kosu", "egzersiz", "yüzme"),
            tag = "Spor & Hareket",
            suggestions = listOf(
                "Efsane Maç Özeti (5 dk)" to "Sevdiğin takımın veya unutulmaz bir NBA / Şampiyonlar Ligi maçının 5 dakikalık özetini ayakta esneyerek izle.",
                "Hızlı Mobilite & Esneme" to "Masadan kalkıp omuz ve sırtını açan 3 dakikalık kısa bir esneme serisi yap, ardından bir bardak su iç.",
            ),
        ),
        LocalInterestBucket(
            keywords = listOf("satranç", "satranc", "bulmaca", "oyun", "zeka", "sudoku", "strateji"),
            tag = "Strateji & Oyun",
            suggestions = listOf(
                "Magnus Carlsen 1 Dakikalık Analiz" to "YouTube'da ünlü bir büyükustanın tek bir parlak fedasını anlatan 4 dakikalık satranç videosu izle.",
                "2 Taktik Bulmaca Turu" to "Süreye takılmadan sadece 2 tane hızlı satranç veya mantık bulmacası çözüp zihnini keskinleştir.",
            ),
        ),
        LocalInterestBucket(
            keywords = listOf("çizim", "cizim", "resim", "tasarım", "tasarim", "sanat", "fotoğraf", "fotograf"),
            tag = "Sanat & Tasarım",
            suggestions = listOf(
                "60 Saniyelik Serbest Eskiz" to "Bir kâğıt köşesine hiç silmeden tek bir obje ya da mimari detay çiz; elini ve gözünü dinlendir.",
                "Tasarım Hikâyesi Videosu" to "Sevdiğin bir ürünün veya ikonik bir afişin 5 dakikalık tasarım hikâyesini YouTube'da izle.",
            ),
        ),
        LocalInterestBucket(
            keywords = listOf("kod", "yazılım", "yazilim", "teknoloji", "bilim", "uzay", "astronomi", "yapay zeka"),
            tag = "Bilim & Teknoloji",
            suggestions = listOf(
                "Veritasium / Barış Özcan Kısa Video" to "Uzay, fizik veya yapay zekâ üzerine 5-7 dakikalık ilham verici tek bir bilim videosu izle.",
                "Mikro Proje Fikri Karala" to "Aklına gelen küçük bir yazılım veya ürün fikrini 2 satır not al, sonra 2 dakika pencereden uzağa bak.",
            ),
        ),
        LocalInterestBucket(
            keywords = listOf("kahve", "çay", "cay", "yemek", "mutfak", "doğa", "doga"),
            tag = "Keyif Molası",
            suggestions = listOf(
                "Sıcak İçecek & Mini Belgesel" to "Kendine taze çay veya kahve hazırlayıp doğa ya da gastronomi temalı 5 dakikalık sakin bir video izle.",
                "Pencere Önü Sessiz Mola" to "İçeceğini alıp birkaç dakika temiz havada gökyüzüne bakarak zihnini tazele.",
            ),
        ),
    )

    private val GENERAL_FALLBACK_SUGGESTIONS: List<Pair<String, String>> = listOf(
        "Kurzgesagt / Barış Özcan (6 dk)" to "Ders stresinden uzaklaşmak için uzay, tarih veya tasarım üzerine 5-6 dakikalık tek bir kısa video izle.",
        "Tek Şarkılık Kulaklık Molası" to "Sevdiğin bir enstrümantal ya da film müziğini aç, gözlerini kapatıp parça bitene kadar sadece dinlen.",
        "Stefan Zweig Kısa Öykü (3 Sayfa)" to "Ekrandan biraz uzaklaşıp sevdiğin bir romandan ya da kısa öyküden sadece 3-4 sayfa oku.",
        "Sevdiğin Filmden İkonik Sahne" to "Favori filminden 4 dakikalık tek bir unutulmaz sahneyi veya kamera arkası videosunu izle.",
        "Kahve & Kısa Podcast Kesiti" to "Bir bardak su veya sıcak içecek hazırlarken sevdiğin bir podcast'ten 5 dakikalık bir bölüm dinle.",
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
     * In-memory cold-start gate: shows Daily Bulletin once per fresh app launch
     * (never repeats while switching tabs; shows again when the app is closed & reopened).
     */
    @Volatile
    var hasShownBulletinThisLaunch: Boolean = false

    fun shouldShowDailyBulletinOnLaunch(
        enabled: Boolean,
        alreadyShownThisLaunch: Boolean = hasShownBulletinThisLaunch,
    ): Boolean = enabled && !alreadyShownThisLaunch

    /**
     * Time-of-day aware Turkish greeting for the Daily Bulletin Card.
     */
    fun resolveTimeAwareGreeting(
        hourOfDay: Int,
        studentName: String?,
    ): String {
        val base = when (hourOfDay) {
            in 5..11 -> "Günaydın"
            in 12..17 -> "İyi günler"
            in 18..21 -> "İyi akşamlar"
            else -> "İyi geceler"
        }
        val first = studentName?.trim()?.substringBefore(" ")?.takeIf { it.isNotBlank() }
        return if (first != null) "$base, $first" else base
    }

    /**
     * Once-per-day Daily Bulletin gate (retained for compatibility/tests).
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
            Öğrenci belgesindeki ilgi alanları: $interestLine.
            $avoidLine
            Öğrencinin ilgi alanına ve mola süresine cuk oturan, gerçekten keyifli ve SOMUT TEK bir mola önerisi ver.
            Önerin şu kategorilerden biri olabilir (her seferinde çeşitlendir): kısa YouTube videosu/kanalı konusu, kitap veya öykü adı, film/dizi ikonik sahnesi veya bölümü, podcast kesiti, belirli bir şarkı/besteci ya da keyifli mini hobi aktivitesi.
            Klişe "su iç / nefes al" önerisi yerine somut eser, kanal, konu veya aktivite ismi ver.
            Sadece şu 2 satır formatında yanıt ver, başka hiçbir şey yazma:
            BASLIK: <en fazla 6 kelimelik çarpıcı somut başlık>
            ACIKLAMA: <en fazla 24 kelimelik sıcak, doğrudan uygulanabilir tek cümle>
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
