package com.example.sharkmentor.core.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.example.sharkmentor.core.coaching.CoachingEngine
import com.example.sharkmentor.data.local.SharkMentorDatabase
import com.example.sharkmentor.data.local.preferences.UserPreferences
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

data class StarkAiLine(
    val persona: StarkAssistantPersona,
    val category: StarkSceneCategory,
    val text: String
)

/**
 * Mark 88 Self-Feeding Personal AI Line Bank for `J.A.R.V.I.S.` and `F.R.I.D.A.Y.`.
 *
 * Design Guarantees:
 * 1. **100% Personal & Opt-In:** Runs ONLY when `JARVIS` or `FRIDAY` is actively unlocked via code.
 *    Standard users (and after `ULTRON`) incur ZERO background AI calls.
 * 2. **Zero Firebase Cost:** Stored exclusively in local `SharedPreferences` (0 Firestore reads/writes).
 * 3. **Throttled & Lightweight:** At most 1 background Gemini call per 24 hours (or when unseen stock
 *    drops below 5 lines and at least 6 hours elapsed), with 2-hour failure backoff.
 * 4. **Anti-Cliché & Anti-Repeat:** Feeds the last 12 shown lines to Gemini in a strict DO-NOT-REPEAT
 *    exclusion list and automatically filters out repetitive cold-weather/hot-drink clichés.
 * 5. **Instant & Offline-Ready:** UI pops the next unseen line in 0ms from local queue without ever
 *    waiting for network calls.
 */
object StarkAiLineBank {

    private const val TAG = "StarkAiLineBank"
    private const val PREFS_NAME = "shark_stark_ai_line_bank_v1"
    private const val KEY_QUEUE_PREFIX = "queue_json_"
    private const val KEY_LAST_GEN_PREFIX = "last_gen_ms_"
    private const val KEY_LAST_ATTEMPT_PREFIX = "last_attempt_ms_"

    const val FULL_REFRESH_INTERVAL_MS = 24L * 60L * 60L * 1000L // 24 hours
    const val LOW_STOCK_COOLDOWN_MS = 6L * 60L * 60L * 1000L     // 6 hours
    const val FAILURE_BACKOFF_MS = 2L * 60L * 60L * 1000L        // 2 hours
    const val LOW_STOCK_THRESHOLD = 5
    private const val MAX_QUEUED_LINES = 32

    private val BANNED_CLICHE_PATTERNS = listOf(
        "sıcak bir içecek",
        "sicak bir icecek",
        "sıcak içecek",
        "sıcak kahve eşliğinde",
        "hava oldukça serin",
        "serin havada kamp ateşi"
    )

    private val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refreshInFlight = AtomicBoolean(false)
    private val queueLock = Any()

    // ── Pure-JVM Deterministic Helpers (Unit-Testable) ───────────────────────

    fun shouldTriggerBackgroundRefresh(
        persona: StarkAssistantPersona,
        unseenCount: Int,
        lastSuccessMs: Long,
        lastAttemptMs: Long,
        nowMs: Long
    ): Boolean {
        if (!persona.isActive) return false
        if (lastAttemptMs > 0L && (nowMs - lastAttemptMs) < FAILURE_BACKOFF_MS) return false
        if (lastSuccessMs <= 0L) return true
        val elapsedSinceSuccess = nowMs - lastSuccessMs
        if (elapsedSinceSuccess >= FULL_REFRESH_INTERVAL_MS) return true
        if (unseenCount < LOW_STOCK_THRESHOLD && elapsedSinceSuccess >= LOW_STOCK_COOLDOWN_MS) return true
        return false
    }

    fun isBannedCliche(line: String): Boolean {
        val lower = line.lowercase(Locale("tr"))
        return BANNED_CLICHE_PATTERNS.any { lower.contains(it) }
    }

    /**
     * Parses Gemini's JSON payload containing `briefing`, `topbar`, `timerStart`, and `special`
     * string arrays into deduplicated, cliché-filtered [StarkAiLine] items.
     */
    fun parseGeneratedLinesJson(
        rawResponse: String,
        persona: StarkAssistantPersona,
        excludedRecentTexts: List<String> = emptyList()
    ): List<StarkAiLine> {
        if (rawResponse.isBlank() || !persona.isActive) return emptyList()
        val cleanJson = GeminiRestClient.extractCleanJsonString(rawResponse)
        if (cleanJson.isBlank()) return emptyList()

        val excludedNorm = excludedRecentTexts.map { it.trim().lowercase(Locale("tr")) }.toHashSet()
        val seenNorm = HashSet<String>()
        val result = mutableListOf<StarkAiLine>()

        runCatching {
            val parsedRoot = JsonParser.parseString(cleanJson)
            if (!parsedRoot.isJsonObject) return@runCatching
            val root = parsedRoot.asJsonObject
            val categoryMap = listOf(
                "briefing" to StarkSceneCategory.BRIEFING,
                "topbar" to StarkSceneCategory.TOPBAR_WIT,
                "timerStart" to StarkSceneCategory.TIMER_START,
                "special" to StarkSceneCategory.SPECIAL_MOMENT
            )
            for ((jsonKey, cat) in categoryMap) {
                val elem = root.get(jsonKey) ?: continue
                if (!elem.isJsonArray) continue
                val arr = elem.asJsonArray
                for (item in arr) {
                    if (item == null || item.isJsonNull) continue
                    val raw = item.asString.trim()
                        .removeSurrounding("\"")
                        .trim()
                    if (raw.length < 12 || raw.length > 220) continue
                    if (isBannedCliche(raw)) continue
                    val norm = raw.lowercase(Locale("tr"))
                    if (norm in excludedNorm || !seenNorm.add(norm)) continue
                    val finalLine = if (cat == StarkSceneCategory.TOPBAR_WIT && raw.length > 68) {
                        raw.take(65).trimEnd() + "…"
                    } else {
                        raw
                    }
                    result.add(StarkAiLine(persona = persona, category = cat, text = finalLine))
                }
            }
        }
        return result
    }

    fun buildGenerationPrompt(
        persona: StarkAssistantPersona,
        firstName: String,
        targetExam: String,
        streakDays: Int,
        todayFocusMinutes: Int,
        dueErrorCount: Int,
        weakestSubject: String,
        recentShownLines: List<String>
    ): Pair<String, String> {
        val system = if (persona == StarkAssistantPersona.FRIDAY) {
            """
            Sen Avengers filmlerindeki F.R.I.D.A.Y. taktik yapay zekasısın.
            Üslubun: Keskin, enerjik, taktiksel, hafif esprili, doğrudan aksiyon odaklı. Kullanıcıya daima "patron" diye hitap et.
            Yapay övgü, aşırı emoji ve klişe motivasyon lafları KESİNLİKLE YASAK.
            Yalnızca geçerli JSON döndür, başka hiçbir açıklama ekleme.
            """.trimIndent()
        } else {
            """
            Sen Iron Man filmlerindeki J.A.R.V.I.S. yapay zekasısın.
            Üslubun: Rafine, kibar, soğukkanlı İngiliz centilmeni zarafeti, ince kuru Stark mizahı, yüksek analitik zeka. Kullanıcıya daima "efendim" diye hitap et.
            Yapay övgü, aşırı emoji ve klişe motivasyon lafları KESİNLİKLE YASAK.
            Yalnızca geçerli JSON döndür, başka hiçbir açıklama ekleme.
            """.trimIndent()
        }

        val avoidBlock = if (recentShownLines.isNotEmpty()) {
            recentShownLines.takeLast(12).joinToString("\n") { "- $it" }
        } else {
            "- (Henüz yok)"
        }

        val user = """
            Öğrenci profili (kişisel asistan replik havuzu üretimi):
            - İsim: ${firstName.ifBlank { "Kullanıcı" }}
            - Sınav Hedefi: ${targetExam.ifBlank { "YKS" }}
            - Aktif Seri: $streakDays gün | Bugünkü Çalışma: $todayFocusMinutes dk
            - Bekleyen Hata Bankası Sorusu: $dueErrorCount | En Zayıf Ders: ${weakestSubject.ifBlank { "Belirlenmedi" }}

            KESİN YASAKLAR:
            - "Hava soğuk/serin, sıcak bir içecek alın" gibi hava durumu klişeleri YAZMA!
            - Aşağıdaki daha önce gösterilen cümleleri veya benzerlerini ASLA TEKRARLAMA:
            $avoidBlock

            Toplam 16 adet özgün, film replikleri tadında kısa Türkçe cümle üret ve SADECE şu JSON formatında ver:
            {
              "briefing": ["4 adet açılış brifing cümlesi (1-2 kısa cümle)"],
              "topbar": ["4 adet üst çubuk kısa öneri/espri cümlesi (maksimum 55 karakter)"],
              "timerStart": ["4 adet odak sayacı başlarken gösterilecek kısa protokol cümlesi (maksimum 85 karakter)"],
              "special": ["4 adet gece geç saat / seri koruma / yüksek tempo sahnesi cümlesi (1-2 kısa cümle)"]
            }
        """.trimIndent()

        return system to user
    }

    // ── Android Local Queue & Silent Background Refresher ────────────────────

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun loadQueueLocked(context: Context, persona: StarkAssistantPersona): MutableList<StarkAiLine> {
        val raw = prefs(context).getString("$KEY_QUEUE_PREFIX${persona.id}", null) ?: return mutableListOf()
        val out = mutableListOf<StarkAiLine>()
        runCatching {
            val root = JsonParser.parseString(raw)
            if (!root.isJsonArray) return@runCatching
            for (elem in root.asJsonArray) {
                if (!elem.isJsonObject) continue
                val obj = elem.asJsonObject
                val catKey = obj.get("c")?.takeIf { !it.isJsonNull }?.asString ?: continue
                val text = obj.get("t")?.takeIf { !it.isJsonNull }?.asString?.trim() ?: continue
                val cat = StarkSceneCategory.entries.firstOrNull { it.key == catKey } ?: continue
                if (text.isNotBlank() && !isBannedCliche(text)) {
                    out.add(StarkAiLine(persona = persona, category = cat, text = text))
                }
            }
        }
        return out
    }

    private fun saveQueueLocked(context: Context, persona: StarkAssistantPersona, items: List<StarkAiLine>) {
        val arr = JsonArray()
        items.take(MAX_QUEUED_LINES).forEach { line ->
            arr.add(
                JsonObject().apply {
                    addProperty("c", line.category.key)
                    addProperty("t", line.text)
                }
            )
        }
        prefs(context).edit()
            .putString("$KEY_QUEUE_PREFIX${persona.id}", arr.toString())
            .apply()
    }

    /**
     * Pops and consumes the next unseen AI-generated line for `(persona, category)` in 0ms (offline-safe).
     */
    fun consumeNextLine(
        context: Context,
        persona: StarkAssistantPersona,
        category: StarkSceneCategory
    ): String? {
        if (!persona.isActive) return null
        synchronized(queueLock) {
            val queue = loadQueueLocked(context, persona)
            val idx = queue.indexOfFirst { it.category == category }
            if (idx < 0) return null
            val chosen = queue.removeAt(idx)
            saveQueueLocked(context, persona, queue)
            return chosen.text
        }
    }

    /**
     * Peeks non-destructively at queued top-bar AI lines (for the rotating TopBar carousel).
     */
    fun peekTopBarLines(context: Context, persona: StarkAssistantPersona): List<String> {
        if (!persona.isActive) return emptyList()
        synchronized(queueLock) {
            return loadQueueLocked(context, persona)
                .filter { it.category == StarkSceneCategory.TOPBAR_WIT }
                .map { it.text }
        }
    }

    fun getUnseenCount(context: Context, persona: StarkAssistantPersona): Int {
        if (!persona.isActive) return 0
        synchronized(queueLock) {
            return loadQueueLocked(context, persona).size
        }
    }

    private fun isNetworkAvailable(context: Context): Boolean {
        return runCatching {
            val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    /**
     * Silently refreshes the personal `J.A.R.V.I.S.` / `F.R.I.D.A.Y.` line bank in the background
     * when online, unlocked, and throttle windows permit. Zero UI blocking, zero Firebase writes.
     */
    fun refreshInBackgroundIfNeeded(context: Context) {
        val appCtx = context.applicationContext
        val persona = SharkTokenQuotaManager.getActiveStarkPersona(appCtx)
        if (!persona.isActive) return
        if (!isNetworkAvailable(appCtx)) return

        val sp = prefs(appCtx)
        val now = System.currentTimeMillis()
        val lastGen = sp.getLong("$KEY_LAST_GEN_PREFIX${persona.id}", 0L)
        val lastAttempt = sp.getLong("$KEY_LAST_ATTEMPT_PREFIX${persona.id}", 0L)
        val unseen = getUnseenCount(appCtx, persona)

        if (!shouldTriggerBackgroundRefresh(persona, unseen, lastGen, lastAttempt, now)) {
            return
        }
        if (!refreshInFlight.compareAndSet(false, true)) return

        sp.edit().putLong("$KEY_LAST_ATTEMPT_PREFIX${persona.id}", now).apply()

        bgScope.launch {
            try {
                UserAiPreferences.initialize(appCtx)
                val userPrefs = UserPreferences.getInstance(appCtx)
                val firstName = userPrefs.studentName.orEmpty().trim().split(" ").firstOrNull().orEmpty()
                val targetExam = CoachingEngine.targetContext.value.examType.ifBlank {
                    userPrefs.studentTargetExam.orEmpty().ifBlank { "YKS" }
                }
                val db = SharkMentorDatabase.getDatabase(appCtx)
                val dueErrCount = runCatching {
                    val nowMs = System.currentTimeMillis()
                    db.errorQuestionDao().getAllQuestionsRaw().count { it.dueDateMillis <= nowMs }
                }.getOrDefault(0)
                val weakestSubject = runCatching {
                    db.goalsDao().getAllTopicsRaw()
                        .filter { !it.isDeleted && it.currentLevel <= 2 }
                        .groupBy { it.subject }
                        .maxByOrNull { it.value.size }
                        ?.key.orEmpty()
                }.getOrDefault("")
                val todayFocusMins = runCatching {
                    val startOfDay = java.time.LocalDate.now()
                        .atStartOfDay(java.time.ZoneId.systemDefault())
                        .toInstant().toEpochMilli()
                    (db.sessionDao().getSessionsSince(startOfDay).sumOf { it.durationSeconds } / 60L).toInt()
                }.getOrDefault(0)
                val streakDays = runCatching {
                    appCtx.getSharedPreferences("shark_streak_prefs", Context.MODE_PRIVATE)
                        .getInt("current_streak", 0)
                }.getOrDefault(0)

                val recentTexts = StarkWitAndSuggestionEngine.loadRecentShownTexts(appCtx)
                val (sysPrompt, userPrompt) = buildGenerationPrompt(
                    persona = persona,
                    firstName = firstName,
                    targetExam = targetExam,
                    streakDays = streakDays,
                    todayFocusMinutes = todayFocusMins,
                    dueErrorCount = dueErrCount,
                    weakestSubject = weakestSubject,
                    recentShownLines = recentTexts
                )

                val aiResult = GeminiAiFactory.generateContentWithFailover(
                    context = appCtx,
                    systemInstruction = sysPrompt,
                    userPrompt = userPrompt,
                    responseJson = true,
                    temperature = 0.85f,
                    maxOutputTokens = 1200,
                    timeoutMs = 25_000L
                )
                val rawText = aiResult.getOrNull()?.text.orEmpty()
                val freshLines = parseGeneratedLinesJson(rawText, persona, recentTexts)
                if (freshLines.isNotEmpty()) {
                    synchronized(queueLock) {
                        val existing = loadQueueLocked(appCtx, persona)
                        val existingNorm = existing.map { it.text.lowercase(Locale("tr")) }.toHashSet()
                        val merged = (existing + freshLines.filter { it.text.lowercase(Locale("tr")) !in existingNorm })
                            .takeLast(MAX_QUEUED_LINES)
                        saveQueueLocked(appCtx, persona, merged)
                    }
                    sp.edit().putLong("$KEY_LAST_GEN_PREFIX${persona.id}", System.currentTimeMillis()).apply()
                    Log.i(TAG, "Refreshed ${freshLines.size} fresh ${persona.displayName} lines in background.")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Background Stark line refresh skipped/failed gracefully: ${e.message}")
            } finally {
                refreshInFlight.set(false)
            }
        }
    }
}
