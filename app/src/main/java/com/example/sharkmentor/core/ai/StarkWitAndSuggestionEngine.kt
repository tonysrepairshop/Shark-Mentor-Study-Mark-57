package com.example.sharkmentor.core.ai

import android.content.Context
import org.json.JSONArray
import java.time.LocalDate
import kotlin.math.abs

enum class StarkSceneCategory(val key: String) {
    BRIEFING("briefing"),
    TOPBAR_WIT("topbar"),
    TIMER_START("timerStart"),
    SPECIAL_MOMENT("special")
}

data class WitCandidate(
    val id: String,
    val text: String,
    val persona: StarkAssistantPersona,
    val category: StarkSceneCategory,
    val isWeatherRelated: Boolean = false
)

data class WitContext(
    val hour: Int,
    val dayOfWeek: Int = 1,
    val dueErrorQuestions: Int = 0,
    val streakDays: Int = 0,
    val todayFocusMinutes: Int = 0,
    val weatherTempC: Double? = null,
    val weatherCode: Int? = null,
    val activeSubject: String = ""
)

/**
 * Mark 88 Anti-Repeat Smart Wit & Contextual Suggestion Engine.
 *
 * Eliminates repetitive clichés ("hava soğuk, sıcak bir içecek..." every single day) via:
 * 1. A persistent **24-item anti-repeat ring buffer** (`recentIds`) so shown lines never repeat back-to-back.
 * 2. A strict **daily weather-remark cap** (at most 1 weather comment per calendar day, with varied angles
 *    instead of the same hot-drink cliché).
 * 3. A rich 70+ contextual bank across `JARVIS` ("efendim" British dry wit), `FRIDAY` ("patron" sharp
 *    tactical banter), and `NONE` (fresh standard SharkMentor suggestions).
 * 4. Seamless integration with [StarkAiLineBank] to serve fresh AI-generated lines first when available.
 */
object StarkWitAndSuggestionEngine {

    private const val PREFS_NAME = "shark_stark_wit_memory_v1"
    private const val KEY_RECENT_IDS = "recent_wit_ids_json"
    private const val KEY_RECENT_TEXTS = "recent_wit_texts_json"
    private const val KEY_LAST_WEATHER_DATE = "last_weather_note_date"
    const val MAX_HISTORY_SIZE = 24

    private val lock = Any()

    // ── Built-In Contextual Bank (70+ Varied Lines) ──────────────────────────

    private val jarvisBriefingMorning = listOf(
        WitCandidate("j_bm_1", "Sabah kalibrasyonu tamamlandı efendim. Zihniniz en berrak halindeyken en yüksek katsayılı derse girip masaya ağırlığımızı koyalım mı?", StarkAssistantPersona.JARVIS, StarkSceneCategory.BRIEFING),
        WitCandidate("j_bm_2", "Tüm sistemler nominal efendim. Kahvaltıdan önce değil ama ilk derin bloktan önce bahaneleri kapatmakta fayda var.", StarkAssistantPersona.JARVIS, StarkSceneCategory.BRIEFING),
        WitCandidate("j_bm_3", "Güneş yükseldi, telemetri hazır efendim. 50 dakikalık kesintisiz bir odak bloğuyla günün ivmesini şimdiden kilitleyelim.", StarkAssistantPersona.JARVIS, StarkSceneCategory.BRIEFING),
        WitCandidate("j_bm_4", "Erken başlamanın küçük bir yan etkisi vardır efendim: öğlene kalmadan rakiplerin yarı yolunu geride bırakırsınız.", StarkAssistantPersona.JARVIS, StarkSceneCategory.BRIEFING),
        WitCandidate("j_bm_5", "Atölye ışıkları açık efendim. Bugün tek bir konuyu sadece okumak yerine ustalık seviyesine taşımaya ne dersiniz?", StarkAssistantPersona.JARVIS, StarkSceneCategory.BRIEFING)
    )

    private val jarvisBriefingDay = listOf(
        WitCandidate("j_bd_1", "Öğle saatleri genellikle dikkatin dağıldığı noktadır efendim. İsterseniz o istatistiği bugün bozalım.", StarkAssistantPersona.JARVIS, StarkSceneCategory.BRIEFING),
        WitCandidate("j_bd_2", "Sistem yükü dengeli efendim. Kitap listenizdeki sıradaki hedefe geçelim ya da bir soru bloğunu temizleyelim.", StarkAssistantPersona.JARVIS, StarkSceneCategory.BRIEFING),
        WitCandidate("j_bd_3", "Günün orta dilimindeyiz efendim. Kısa bir 45 dakikalık hassas atış bloğu, akşama ciddi bir konfor alanı bırakacaktır.", StarkAssistantPersona.JARVIS, StarkSceneCategory.BRIEFING),
        WitCandidate("j_bd_4", "Verileriniz hazır efendim. Zorlandığınız bir soru varsa ekranı paylaşın; üç adımda düğümü çözelim.", StarkAssistantPersona.JARVIS, StarkSceneCategory.BRIEFING),
        WitCandidate("j_bd_5", "Programınız kontrol edildi efendim. Küçük ama eksiksiz bloklar, devasa ama yarım kalan planlardan daima üstündür.", StarkAssistantPersona.JARVIS, StarkSceneCategory.BRIEFING)
    )

    private val jarvisBriefingEvening = listOf(
        WitCandidate("j_be_1", "Akşam analiz penceresine girdik efendim. Bugün öğrendiklerinizi 20 dakikalık hızlı bir tekrar bloğuyla uzun süreli belleğe mühürleyelim mi?", StarkAssistantPersona.JARVIS, StarkSceneCategory.BRIEFING),
        WitCandidate("j_be_2", "Günün son turuna yaklaşıyoruz efendim. Bir branş denemesi ya da eksik konu kapatma bloğuyla skoru netleştirebiliriz.", StarkAssistantPersona.JARVIS, StarkSceneCategory.BRIEFING),
        WitCandidate("j_be_3", "Akşam sessizliği stratejik değerlendirme için kusursuzdur efendim. Yarının planını şimdiden pürüzsüz hale getirelim mi?", StarkAssistantPersona.JARVIS, StarkSceneCategory.BRIEFING),
        WitCandidate("j_be_4", "Sistem raporları gün içi emeğinizi kaydetti efendim. Son bir temiz odak bloğuyla defteri güçlü kapatalım.", StarkAssistantPersona.JARVIS, StarkSceneCategory.BRIEFING)
    )

    private val jarvisLateNight = listOf(
        WitCandidate("j_ln_1", "Saat gece yarısını aştı efendim. Bay Stark da bu saatlerde atölyede inat ederdi; ancak uyku kalitesi yarının netlerini doğrudan belirler.", StarkAssistantPersona.JARVIS, StarkSceneCategory.SPECIAL_MOMENT),
        WitCandidate("j_ln_2", "Gece protokolü aktif efendim. Ağır yeni konu yerine sessiz bir tekrar yapıp ekranı zamanında kapatmamızı öneririm.", StarkAssistantPersona.JARVIS, StarkSceneCategory.SPECIAL_MOMENT),
        WitCandidate("j_ln_3", "Şehir uyurken çalışmanın cazibesini anlıyorum efendim, yine de kısa ve verimli tek bir bloktan sonra dinlenmeye geçelim.", StarkAssistantPersona.JARVIS, StarkSceneCategory.SPECIAL_MOMENT),
        WitCandidate("j_ln_4", "Gece telemetrisi sessiz efendim. Gözlerinizi yormadan Hata Bankası'ndan 5 soruyu temizleyip günü noktalayalım mı?", StarkAssistantPersona.JARVIS, StarkSceneCategory.SPECIAL_MOMENT)
    )

    private val jarvisTimerStart = listOf(
        WitCandidate("j_ts_1", "Odak protokolü devrede efendim. Dış bildirim gürültüsünü arkada bırakıyoruz.", StarkAssistantPersona.JARVIS, StarkSceneCategory.TIMER_START),
        WitCandidate("j_ts_2", "Kronometre kilitlendi efendim. Tüm işlem gücü şu an masanızda.", StarkAssistantPersona.JARVIS, StarkSceneCategory.TIMER_START),
        WitCandidate("j_ts_3", "Seans başlatıldı efendim. Kusursuz bir ritim yakalamak için ilk 5 dakika yeterlidir.", StarkAssistantPersona.JARVIS, StarkSceneCategory.TIMER_START),
        WitCandidate("j_ts_4", "Uçuş testi başladı efendim. Dikkatiniz dağılmadan bu bloğu tertemiz kapatalım.", StarkAssistantPersona.JARVIS, StarkSceneCategory.TIMER_START),
        WitCandidate("j_ts_5", "Sistem sessiz modda, kronometre akıyor efendim. Buyurun, sahne sizin.", StarkAssistantPersona.JARVIS, StarkSceneCategory.TIMER_START)
    )

    private val jarvisTopBarWit = listOf(
        WitCandidate("j_tb_1", "Efendim, zayıf konuyu bugün mü kapatalım?", StarkAssistantPersona.JARVIS, StarkSceneCategory.TOPBAR_WIT),
        WitCandidate("j_tb_2", "Sistemler hazır efendim, sıradaki hedef?", StarkAssistantPersona.JARVIS, StarkSceneCategory.TOPBAR_WIT),
        WitCandidate("j_tb_3", "Bir soru görseli paylaşın, 3 adımda çözelim efendim", StarkAssistantPersona.JARVIS, StarkSceneCategory.TOPBAR_WIT),
        WitCandidate("j_tb_4", "Haftalık rotayı yeniden kalibre edelim mi efendim?", StarkAssistantPersona.JARVIS, StarkSceneCategory.TOPBAR_WIT),
        WitCandidate("j_tb_5", "45 dakikalık temiz bir blok başlatalım mı efendim?", StarkAssistantPersona.JARVIS, StarkSceneCategory.TOPBAR_WIT),
        WitCandidate("j_tb_6", "Hata Bankası'ndaki açıkları sıfırlayalım mı efendim?", StarkAssistantPersona.JARVIS, StarkSceneCategory.TOPBAR_WIT),
        WitCandidate("j_tb_7", "Deneme telemetrisini analiz etmeye hazırım efendim", StarkAssistantPersona.JARVIS, StarkSceneCategory.TOPBAR_WIT)
    )

    // ── F.R.I.D.A.Y. Contextual Bank ("patron" sharp tactical banter) ────────

    private val fridayBriefingMorning = listOf(
        WitCandidate("f_bm_1", "Günaydın patron! Radarlar temiz, enerji tavan. En sert dersten hızlı bir taarruz bloğuyla açılışı yapalım mı?", StarkAssistantPersona.FRIDAY, StarkSceneCategory.BRIEFING),
        WitCandidate("f_bm_2", "Sistemler ayakta patron. Sabah ilk 50 dakikayı temiz geçersek günün geri kalanı çorap söküğü gibi gelir.", StarkAssistantPersona.FRIDAY, StarkSceneCategory.BRIEFING),
        WitCandidate("f_bm_3", "Taktik ekran çevrimiçi patron. Bugünkü hedef saatini eksiksiz vuracak rotayı çıkardım, ilk bloğa girelim.", StarkAssistantPersona.FRIDAY, StarkSceneCategory.BRIEFING),
        WitCandidate("f_bm_4", "Uyanık ve hazırız patron! Rakipler hala erteleme tuşuna basarken biz ilk soruları cebe indirelim.", StarkAssistantPersona.FRIDAY, StarkSceneCategory.BRIEFING),
        WitCandidate("f_bm_5", "Sabah brifingi kısa ve net patron: hedef belli, kaynaklar hazır, kronometre senden işaret bekliyor.", StarkAssistantPersona.FRIDAY, StarkSceneCategory.BRIEFING)
    )

    private val fridayBriefingDay = listOf(
        WitCandidate("f_bd_1", "Gün ortası kontrolü patron: tempo düşmeden sıradaki derse kilitleniyoruz. Kitap mı, soru avı mı?", StarkAssistantPersona.FRIDAY, StarkSceneCategory.BRIEFING),
        WitCandidate("f_bd_2", "Taktik tarama bitti patron. Öğleden sonra enerjisini sağlam bir soru çözüm bloğuna çevirmek tam isabet olur.", StarkAssistantPersona.FRIDAY, StarkSceneCategory.BRIEFING),
        WitCandidate("f_bd_3", "Buradayım patron! Takıldığın bir soru varsa at ekrana, fazla uzatmadan net formülüyle halledelim.", StarkAssistantPersona.FRIDAY, StarkSceneCategory.BRIEFING),
        WitCandidate("f_bd_4", "Hedef pusulası yeşil yanıyor patron. Şimdi bir 60 dakikalık blok daha eklersek bugünkü kotada öne geçiyoruz.", StarkAssistantPersona.FRIDAY, StarkSceneCategory.BRIEFING),
        WitCandidate("f_bd_5", "Sahadayız patron. Farklı derse geçiş yapmak zihni diri tutar; sıradaki bloğu ateşleyelim.", StarkAssistantPersona.FRIDAY, StarkSceneCategory.BRIEFING)
    )

    private val fridayBriefingEvening = listOf(
        WitCandidate("f_be_1", "Akşam etabı başladı patron! Bugünkü kazanımları kısa bir tekrar ve Hata Bankası turuyla kilitleyelim.", StarkAssistantPersona.FRIDAY, StarkSceneCategory.BRIEFING),
        WitCandidate("f_be_2", "Günün son çeyreğindeyiz patron. Temiz bir bitiriş bloğu yapıp yarının planını hazır edelim mi?", StarkAssistantPersona.FRIDAY, StarkSceneCategory.BRIEFING),
        WitCandidate("f_be_3", "Akşam telemetrisi sağlam görünüyor patron. Eksik kalan bir görev varsa şimdi temizleyip rahatlayalım.", StarkAssistantPersona.FRIDAY, StarkSceneCategory.BRIEFING),
        WitCandidate("f_be_4", "Son vuruş saati patron! Bir branş testi ya da hızlı özetle bugünü galibiyetle kapatalım.", StarkAssistantPersona.FRIDAY, StarkSceneCategory.BRIEFING)
    )

    private val fridayLateNight = listOf(
        WitCandidate("f_ln_1", "Patron, saat gece yarısını devirdi — zırhın bile arada şarj olması gerekir! Kısa bir son tekrar yapıp fişi çekelim.", StarkAssistantPersona.FRIDAY, StarkSceneCategory.SPECIAL_MOMENT),
        WitCandidate("f_ln_2", "Gece mesaisi devrede patron. Ağır konu açmak yerine 15 dakikalık hafif bir Hata Bankası turu çok daha akıllıca olur.", StarkAssistantPersona.FRIDAY, StarkSceneCategory.SPECIAL_MOMENT),
        WitCandidate("f_ln_3", "Sessiz modda çalışıyoruz patron. Gözleri yormadan tek bir net blok çıkarıp yarına zinde kalalım.", StarkAssistantPersona.FRIDAY, StarkSceneCategory.SPECIAL_MOMENT),
        WitCandidate("f_ln_4", "Gece radarı açık patron. Yarının ilk hedefini şimdiden kilitleyelim, sabah vakit kaybetmezsin.", StarkAssistantPersona.FRIDAY, StarkSceneCategory.SPECIAL_MOMENT)
    )

    private val fridayTimerStart = listOf(
        WitCandidate("f_ts_1", "Protokol devrede patron! Kronometre kilitlendi, tüm güç odakta.", StarkAssistantPersona.FRIDAY, StarkSceneCategory.TIMER_START),
        WitCandidate("f_ts_2", "Hedefe kilitlendik patron. Bu bloğu sıfır fireyle bitiriyoruz!", StarkAssistantPersona.FRIDAY, StarkSceneCategory.TIMER_START),
        WitCandidate("f_ts_3", "Taktik sayaç çalışıyor patron. Dikkat dağıtıcılar devre dışı.", StarkAssistantPersona.FRIDAY, StarkSceneCategory.TIMER_START),
        WitCandidate("f_ts_4", "İşte bu patron! Tempo oturdu, şimdi netleri toplama vakti.", StarkAssistantPersona.FRIDAY, StarkSceneCategory.TIMER_START),
        WitCandidate("f_ts_5", "Saha bizim patron, kronometre akıyor. Haydi parçalayalım!", StarkAssistantPersona.FRIDAY, StarkSceneCategory.TIMER_START)
    )

    private val fridayTopBarWit = listOf(
        WitCandidate("f_tb_1", "Patron, sıradaki hedefe kilitlenelim mi?", StarkAssistantPersona.FRIDAY, StarkSceneCategory.TOPBAR_WIT),
        WitCandidate("f_tb_2", "Taktik plan güncel patron, hangisinden başlayalım?", StarkAssistantPersona.FRIDAY, StarkSceneCategory.TOPBAR_WIT),
        WitCandidate("f_tb_3", "Takıldığın soruyu yolla patron, anında çözelim", StarkAssistantPersona.FRIDAY, StarkSceneCategory.TOPBAR_WIT),
        WitCandidate("f_tb_4", "Hata Bankası açıklarını temizleyelim mi patron?", StarkAssistantPersona.FRIDAY, StarkSceneCategory.TOPBAR_WIT),
        WitCandidate("f_tb_5", "50 dakikalık sprint açalım mı patron?", StarkAssistantPersona.FRIDAY, StarkSceneCategory.TOPBAR_WIT),
        WitCandidate("f_tb_6", "Deneme netlerini tarayıp açıkları çıkarayım patron", StarkAssistantPersona.FRIDAY, StarkSceneCategory.TOPBAR_WIT),
        WitCandidate("f_tb_7", "Haftalık rotayı yeniden ateşleyelim mi patron?", StarkAssistantPersona.FRIDAY, StarkSceneCategory.TOPBAR_WIT)
    )

    // ── Varied Weather Notes (NEVER repeats the hot-drink cliché; max 1x/day!) ──

    private val coldWeatherNotesJarvis = listOf(
        "Dışarısı hayli serin efendim; dışarıda yapılacak pek az şey varken birkaç net kazanmak oldukça rasyonel.",
        "Hava soğuk ama işlemci sıcaklığı ideal efendim; masada ivmeyi korumak için güzel bir gün.",
        "Dışarıda ayaz var efendim, odak modunu kesintisiz sürdürmek için bahane aramaya gerek kalmıyor."
    )

    private val coldWeatherNotesFriday = listOf(
        "Dışarısı buz kesiyor patron — tam eve kapanıp net rekoru kırmalık hava!",
        "Soğuk havanın tek artısı dikkat dağıtacak dış plan bırakmaması patron, değerlendirelim.",
        "Dışarıda soğuk hakim patron, biz içeride tempoyu ısıtalım!"
    )

    private val rainWeatherNotesJarvis = listOf(
        "Dışarıda yağış sürüyor efendim; camdaki ritim derin odak için elverişli bir fon oluşturuyor.",
        "Yağışlı hava akustiği sakinleştirir efendim; zorlu bir konuya girmek için isabetli bir an."
    )

    private val rainWeatherNotesFriday = listOf(
        "Dışarıda yağış var patron, tam kulaklığı takıp derin odağa geçmelik atmosfer!",
        "Yağışlı havada masa başı verimi tavan yapar patron, bu fırsatı çevirelim."
    )

    private val hotWeatherNotes = listOf(
        "Sıcaklık yüksek; odak blokları arasında su molasını ve kısa havalandırmayı atlamamak performansı korur.",
        "Hava sıcaklığı artmış durumda; ağır tek blok yerine 45-50 dakikalık tempolu bloklar daha verimli olacaktır."
    )

    // ── Pure-JVM Selection Core ──────────────────────────────────────────────

    /**
     * Pure deterministic anti-repeat selector: filters out every candidate whose ID is in [recentIds],
     * falling back gracefully to the oldest-seen candidate only if the entire pool was exhausted.
     */
    fun pickNonRepeatingCandidate(
        candidates: List<WitCandidate>,
        recentIds: List<String>,
        seed: Int
    ): WitCandidate {
        require(candidates.isNotEmpty()) { "Candidate list must not be empty" }
        val recentSet = recentIds.toSet()
        val unseen = candidates.filter { it.id !in recentSet }
        val pool = if (unseen.isNotEmpty()) unseen else candidates
        val idx = abs(seed) % pool.size
        return pool[idx]
    }

    /**
     * Appends [selectedId] into a bounded ring buffer of size [maxSize] (most recent last).
     */
    fun recordIdInHistory(recentIds: List<String>, selectedId: String, maxSize: Int = MAX_HISTORY_SIZE): List<String> {
        val next = recentIds.filter { it != selectedId }.toMutableList()
        next.add(selectedId)
        return if (next.size > maxSize) next.takeLast(maxSize) else next
    }

    /**
     * Returns `true` if a weather note is permitted today (strictly at most ONCE per calendar date!).
     */
    fun canShowWeatherNoteToday(lastWeatherDateIso: String?, todayIso: String): Boolean {
        return lastWeatherDateIso.isNullOrBlank() || lastWeatherDateIso != todayIso
    }

    /**
     * Picks a varied, cliché-free weather note for [persona], or `""` if not allowed today or weather is mild.
     */
    fun pickWeatherNoteIfAllowed(
        persona: StarkAssistantPersona,
        tempC: Double?,
        weatherCode: Int?,
        allowWeatherToday: Boolean,
        seed: Int
    ): String {
        if (!allowWeatherToday || tempC == null || weatherCode == null) return ""
        val isRain = weatherCode in setOf(51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82, 95, 96, 99)
        val isSnowOrCold = weatherCode in setOf(71, 73, 75, 77, 85, 86) || tempC <= 6.0
        val isHot = tempC >= 30.0
        val pool = when {
            isRain -> if (persona == StarkAssistantPersona.FRIDAY) rainWeatherNotesFriday else rainWeatherNotesJarvis
            isSnowOrCold -> if (persona == StarkAssistantPersona.FRIDAY) coldWeatherNotesFriday else coldWeatherNotesJarvis
            isHot -> hotWeatherNotes
            else -> emptyList()
        }
        if (pool.isEmpty()) return ""
        return pool[abs(seed) % pool.size]
    }

    /**
     * Pure-JVM contextual briefing line picker (works cleanly in unit tests and Android runtime).
     */
    fun selectBriefingLinePure(
        persona: StarkAssistantPersona,
        ctx: WitContext,
        recentIds: List<String>,
        aiLineOverride: String? = null,
        allowWeatherToday: Boolean = false,
        seed: Int = (ctx.hour * 31 + ctx.dayOfWeek * 17 + ctx.streakDays * 7 + ctx.todayFocusMinutes)
    ): Pair<String, String> {
        val effectivePersona = if (persona == StarkAssistantPersona.NONE) StarkAssistantPersona.JARVIS else persona
        val safeHour = ((ctx.hour % 24) + 24) % 24

        // 1. Prefer fresh AI-generated line from local StarkAiLineBank when available!
        if (!aiLineOverride.isNullOrBlank()) {
            val aiId = "ai_${abs(aiLineOverride.hashCode())}"
            return aiId to aiLineOverride.trim()
        }

        // 2. High-signal situational scene triggers (Error Bank surge, Late Night, Streak Record, High Focus)
        val pool = mutableListOf<WitCandidate>()
        if (ctx.dueErrorQuestions >= 5) {
            pool.add(
                WitCandidate(
                    id = "${effectivePersona.id}_err_hi_1",
                    text = if (effectivePersona == StarkAssistantPersona.FRIDAY) {
                        "Hata Bankası kırmızı yakıyor patron: ${ctx.dueErrorQuestions} tekrar sorusu sırada. Önce şu açıkları kapatıp temiz sahaya çıkalım!"
                    } else {
                        "Hata Bankanızda zamanı gelen ${ctx.dueErrorQuestions} tekrar sorusu birikmiş efendim. Önce bu açıkları kapatıp ardından derin odak bloğuna geçmemizi öneririm."
                    },
                    persona = effectivePersona,
                    category = StarkSceneCategory.BRIEFING
                )
            )
            pool.add(
                WitCandidate(
                    id = "${effectivePersona.id}_err_hi_2",
                    text = if (effectivePersona == StarkAssistantPersona.FRIDAY) {
                        "${ctx.dueErrorQuestions} yanlış soru tekrar için seni bekliyor patron. Bunları şimdi temizlersek bir sonraki denemede direkt net olarak döner!"
                    } else {
                        "Zamanı gelmiş ${ctx.dueErrorQuestions} Hata Bankası sorusu tespit ettim efendim. Eski hataları sıfırlamak, yeni konu açmaktan çok daha hızlı net getirir."
                    },
                    persona = effectivePersona,
                    category = StarkSceneCategory.BRIEFING
                )
            )
        } else if (ctx.dueErrorQuestions in 1..4) {
            pool.add(
                WitCandidate(
                    id = "${effectivePersona.id}_err_lo_1",
                    text = if (effectivePersona == StarkAssistantPersona.FRIDAY) {
                        "Hata Bankası'nda ${ctx.dueErrorQuestions} soru ısınma için hazır patron. 10 dakikada eritip ana bloğa geçelim."
                    } else {
                        "Hata Bankanızda ${ctx.dueErrorQuestions} tekrar sorusu hazır bekliyor efendim. Kısa bir ısınma turuyla günün ivmesini yükseltebiliriz."
                    },
                    persona = effectivePersona,
                    category = StarkSceneCategory.BRIEFING
                )
            )
        }

        if (ctx.streakDays >= 7) {
            pool.add(
                WitCandidate(
                    id = "${effectivePersona.id}_streak_${ctx.streakDays / 7}",
                    text = if (effectivePersona == StarkAssistantPersona.FRIDAY) {
                        "${ctx.streakDays} günlük seri alev alıyor patron! Bugünkü ilk blokla bu kalkanı daha da kalınlaştıralım."
                    } else {
                        "${ctx.streakDays} günlük kesintisiz bir istikrar grafiği yakaladınız efendim. Bu ivmeyi korumak en büyük stratejik avantajınız."
                    },
                    persona = effectivePersona,
                    category = StarkSceneCategory.SPECIAL_MOMENT
                )
            )
        }

        if (ctx.todayFocusMinutes >= 240) {
            val hrs = ctx.todayFocusMinutes / 60
            pool.add(
                WitCandidate(
                    id = "${effectivePersona.id}_record_$hrs",
                    text = if (effectivePersona == StarkAssistantPersona.FRIDAY) {
                        "Bugün şimdiden $hrs saati devirdin patron! Zırh ısındı ama performans zirvede — stratejik bir mola sonrası son dokunuşu yapalım."
                    } else {
                        "Bugün şimdiden $hrs saati aşan etkileyici bir odak performansı kaydettiniz efendim. Verimi korumak adına kısa bir nefes arası sonrası devam edebiliriz."
                    },
                    persona = effectivePersona,
                    category = StarkSceneCategory.SPECIAL_MOMENT
                )
            )
        }

        // Always mix in rich time-of-day scene lines so repeated launches NEVER show the same single sentence!
        val timePool = when (safeHour) {
            in 5..11 -> if (effectivePersona == StarkAssistantPersona.FRIDAY) fridayBriefingMorning else jarvisBriefingMorning
            in 12..17 -> if (effectivePersona == StarkAssistantPersona.FRIDAY) fridayBriefingDay else jarvisBriefingDay
            in 18..22 -> if (effectivePersona == StarkAssistantPersona.FRIDAY) fridayBriefingEvening else jarvisBriefingEvening
            else -> if (effectivePersona == StarkAssistantPersona.FRIDAY) fridayLateNight else jarvisLateNight
        }
        pool.addAll(timePool)

        val picked = pickNonRepeatingCandidate(pool, recentIds, seed)
        val weatherNote = pickWeatherNoteIfAllowed(
            persona = effectivePersona,
            tempC = ctx.weatherTempC,
            weatherCode = ctx.weatherCode,
            allowWeatherToday = allowWeatherToday,
            seed = seed + 3
        )
        val combined = if (weatherNote.isNotBlank()) "${picked.text} $weatherNote" else picked.text
        return picked.id to combined
    }

    fun selectTimerStartLinePure(
        persona: StarkAssistantPersona,
        recentIds: List<String>,
        aiLineOverride: String? = null,
        seed: Int = System.currentTimeMillis().toInt()
    ): Pair<String, String> {
        if (!aiLineOverride.isNullOrBlank()) {
            return "ai_ts_${abs(aiLineOverride.hashCode())}" to aiLineOverride.trim()
        }
        val pool = if (persona == StarkAssistantPersona.FRIDAY) fridayTimerStart else jarvisTimerStart
        val picked = pickNonRepeatingCandidate(pool, recentIds, seed)
        return picked.id to picked.text
    }

    fun getTopBarWitLines(persona: StarkAssistantPersona): List<WitCandidate> {
        return when (persona) {
            StarkAssistantPersona.JARVIS -> jarvisTopBarWit
            StarkAssistantPersona.FRIDAY -> fridayTopBarWit
            StarkAssistantPersona.NONE -> emptyList()
        }
    }

    // ── Android SharedPreferences Stateful Wrappers ──────────────────────────

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadRecentIds(context: Context): List<String> {
        synchronized(lock) {
            val raw = prefs(context).getString(KEY_RECENT_IDS, null) ?: return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull { i -> arr.optString(i).takeIf { it.isNotBlank() } }
            }.getOrDefault(emptyList())
        }
    }

    fun loadRecentShownTexts(context: Context): List<String> {
        synchronized(lock) {
            val raw = prefs(context).getString(KEY_RECENT_TEXTS, null) ?: return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull { i -> arr.optString(i).takeIf { it.isNotBlank() } }
            }.getOrDefault(emptyList())
        }
    }

    fun markShown(context: Context, id: String, text: String) {
        synchronized(lock) {
            val sp = prefs(context)
            val nextIds = recordIdInHistory(loadRecentIds(context), id, MAX_HISTORY_SIZE)
            val nextTexts = recordIdInHistory(loadRecentShownTexts(context), text.trim(), 14)
            sp.edit()
                .putString(KEY_RECENT_IDS, JSONArray(nextIds).toString())
                .putString(KEY_RECENT_TEXTS, JSONArray(nextTexts).toString())
                .apply()
        }
    }

    fun consumeWeatherNoteEligibilityToday(context: Context): Boolean {
        synchronized(lock) {
            val sp = prefs(context)
            val today = LocalDate.now().toString()
            val last = sp.getString(KEY_LAST_WEATHER_DATE, null)
            if (!canShowWeatherNoteToday(last, today)) return false
            sp.edit().putString(KEY_LAST_WEATHER_DATE, today).apply()
            return true
        }
    }

    fun isWeatherNoteAllowedTodayPeek(context: Context): Boolean {
        synchronized(lock) {
            val last = prefs(context).getString(KEY_LAST_WEATHER_DATE, null)
            return canShowWeatherNoteToday(last, LocalDate.now().toString())
        }
    }

    /**
     * Stateful entry point for the Launch HUD: checks [StarkAiLineBank] first, falls back to the
     * anti-repeat built-in bank, throttles weather remarks to at most 1x/day, and persists history.
     */
    fun nextBriefingRecommendation(
        context: Context,
        persona: StarkAssistantPersona,
        ctx: WitContext
    ): String {
        val recentIds = loadRecentIds(context)
        val aiCategory = if (ctx.hour in 0..4 || ctx.streakDays >= 7 || ctx.todayFocusMinutes >= 240) {
            StarkSceneCategory.SPECIAL_MOMENT
        } else {
            StarkSceneCategory.BRIEFING
        }
        val aiLine = StarkAiLineBank.consumeNextLine(context, persona, aiCategory)
            ?: if (aiCategory != StarkSceneCategory.BRIEFING) {
                StarkAiLineBank.consumeNextLine(context, persona, StarkSceneCategory.BRIEFING)
            } else null

        val allowWeather = if (aiLine != null) false else {
            val hasNotableWeather = ctx.weatherTempC != null && ctx.weatherCode != null &&
                (ctx.weatherTempC <= 6.0 || ctx.weatherTempC >= 30.0 ||
                    ctx.weatherCode in setOf(51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 71, 73, 75, 77, 80, 81, 82, 85, 86, 95, 96, 99))
            hasNotableWeather && consumeWeatherNoteEligibilityToday(context)
        }

        val seed = (System.currentTimeMillis() / 1000L).toInt() + recentIds.size * 13 + ctx.hour * 7
        val (id, text) = selectBriefingLinePure(
            persona = persona,
            ctx = ctx,
            recentIds = recentIds,
            aiLineOverride = aiLine,
            allowWeatherToday = allowWeather,
            seed = seed
        )
        markShown(context, id, text)
        return text
    }

    /**
     * Stateful entry point for Focus Timer Start mini Stark HUD banner.
     */
    fun nextTimerStartLine(
        context: Context,
        persona: StarkAssistantPersona
    ): String {
        val recentIds = loadRecentIds(context)
        val aiLine = StarkAiLineBank.consumeNextLine(context, persona, StarkSceneCategory.TIMER_START)
        val seed = (System.currentTimeMillis() / 1000L).toInt() + recentIds.size * 19
        val (id, text) = selectTimerStartLinePure(
            persona = persona,
            recentIds = recentIds,
            aiLineOverride = aiLine,
            seed = seed
        )
        markShown(context, id, text)
        return text
    }
}
