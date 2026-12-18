package com.example.sharkmentor.core.focus

import android.content.Context
import com.example.sharkmentor.core.ai.GeminiCoreService
import com.example.sharkmentor.core.coaching.StudentDossierManager
import com.example.sharkmentor.core.network.NetworkConnectivityMonitor
import com.example.sharkmentor.data.local.preferences.UserPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/**
 * Mark 92: Invisible 30-item Consume-Pop AI Break Suggestion Queue.
 *
 * - Maintains an independent local queue of up to 30 AI-generated break suggestions
 *   distributed randomly across all of the student's saved interests (StudentDossier.interests).
 * - Every break tap or "Başka Öneri" tap pops and removes 1 item in 0 ms (zero waiting).
 * - Whenever remaining items drop below 10 (<= 9, red-alarm threshold) and the device is online,
 *   silently fetches the missing count in the background (in safe chunks of <= 15) to restore 30.
 * - Completely separate from hardcoded offline fallback suggestions; falls back smoothly only
 *   if the queue reaches 0 while offline.
 */
object BreakSuggestionQueueManager {

    const val TARGET_POOL_SIZE = 30
    const val LOW_WATERMARK_THRESHOLD = 10 // Red alarm when remaining < 10 (i.e. <= 9)
    private const val MAX_BATCH_CHUNK = 15
    private const val RECENT_HISTORY_LIMIT = 45
    private const val PREFS_NAME = "shark_break_ai_queue_v1"
    private const val KEY_QUEUE_JSON = "queue_items_json"
    private const val KEY_RECENT_TITLES_JSON = "recent_titles_json"

    private val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refillMutex = Mutex()
    private val lock = Any()

    /**
     * Pure-JVM helper: parses "BASLIK | ACIKLAMA | ETIKET" lines from Gemini into BreakSuggestions.
     */
    fun parseBatchLines(
        rawText: String,
        defaultTag: String = "Shark AI",
        excludeTitles: Set<String> = emptySet(),
    ): List<BreakSuggestion> {
        val seen = excludeTitles.map { it.lowercase(Locale("tr", "TR")) }.toMutableSet()
        val results = mutableListOf<BreakSuggestion>()
        rawText.lineSequence()
            .map { it.trim().removePrefix("-").removePrefix("•").replace(Regex("""^\d+[.)]\s*"""), "").trim() }
            .filter { it.contains("|") }
            .forEach { line ->
                val parts = line.split("|").map { it.trim() }.filter { it.isNotEmpty() }
                if (parts.size >= 2) {
                    val title = parts[0].removePrefix("BASLIK:").trim().take(52)
                    val desc = parts[1].removePrefix("ACIKLAMA:").trim().take(190)
                    val tag = parts.getOrNull(2)?.removePrefix("ETIKET:")?.trim()?.take(24)?.ifBlank { defaultTag } ?: defaultTag
                    val key = title.lowercase(Locale("tr", "TR"))
                    if (title.length >= 3 && desc.length >= 8 && key !in seen) {
                        seen.add(key)
                        results.add(
                            BreakSuggestion(
                                title = title,
                                description = desc,
                                interestTag = tag,
                                durationBadge = "",
                                isAiGenerated = true,
                            )
                        )
                    }
                }
            }
        return results
    }

    /**
     * Pure-JVM helper: checks whether red-alarm background refill should trigger.
     */
    fun needsRefill(currentQueueSize: Int): Boolean = currentQueueSize < LOW_WATERMARK_THRESHOLD

    /**
     * Pure-JVM helper: computes how many new items are needed to top up to 30.
     */
    fun missingCountToTarget(currentQueueSize: Int): Int =
        (TARGET_POOL_SIZE - currentQueueSize.coerceAtLeast(0)).coerceAtLeast(0)

    /**
     * Instant (0 ms) consume-and-pop from the 30-item local AI queue.
     * Removes the returned item from storage and silently triggers background refill
     * when remaining drops below 10 (<= 9). Falls back to local curated pool only if empty.
     */
    fun consumeNextSuggestion(
        context: Context,
        breakMinutes: Int,
        fallbackRecentTitles: Set<String> = emptySet(),
        seed: Int = 0,
    ): BreakSuggestion {
        val appCtx = context.applicationContext
        val safeMinutes = breakMinutes.coerceIn(3, 60)
        val badge = if (safeMinutes == 60) "1 sa" else "$safeMinutes dk"

        var popped: BreakSuggestion? = null
        var remainingAfterPop = 0

        synchronized(lock) {
            val queue = loadQueueLocked(appCtx).toMutableList()
            if (queue.isNotEmpty()) {
                val first = queue.removeAt(0)
                popped = first.copy(durationBadge = badge, isAiGenerated = true)
                remainingAfterPop = queue.size
                saveQueueLocked(appCtx, queue)

                val recent = loadRecentTitlesLocked(appCtx).toMutableList()
                recent.add(first.title)
                saveRecentTitlesLocked(appCtx, recent.takeLast(RECENT_HISTORY_LIMIT))
            }
        }

        if (needsRefill(remainingAfterPop)) {
            ensureBackgroundRefill(appCtx)
        }

        popped?.let { return it }

        // Queue is empty (offline or first launch before background fill completes) -> instant curated fallback
        StudentDossierManager.ensureLoaded(appCtx)
        val interests = StudentDossierManager.dossier.value.interests
        return Mark92FocusExperienceEngine.pickLocalBreakSuggestion(
            interests = interests,
            breakMinutes = safeMinutes,
            recentTitles = fallbackRecentTitles,
            seed = seed,
        ).copy(durationBadge = badge)
    }

    /**
     * Triggers a silent background refill up to 30 items if online and below threshold (< 10).
     */
    fun ensureBackgroundRefill(context: Context, forceReplaceRatio: Boolean = false) {
        val appCtx = context.applicationContext
        if (!UserPreferences.getInstance(appCtx).showBreakInterestSuggestions) return
        if (!NetworkConnectivityMonitor.isOnline.value) return

        bgScope.launch {
            if (!refillMutex.tryLock()) return@launch
            try {
                StudentDossierManager.ensureLoaded(appCtx)
                val interests = StudentDossierManager.dossier.value.interests

                val currentSize = synchronized(lock) { loadQueueLocked(appCtx).size }
                val needed = if (forceReplaceRatio) {
                    15
                } else {
                    if (!needsRefill(currentSize)) return@launch
                    missingCountToTarget(currentSize)
                }
                if (needed <= 0) return@launch

                val existingTitles = synchronized(lock) {
                    (loadQueueLocked(appCtx).map { it.title } + loadRecentTitlesLocked(appCtx)).toSet()
                }.toMutableSet()

                val fetchedAll = mutableListOf<BreakSuggestion>()
                var remainingToFetch = needed
                var attempt = 0
                while (remainingToFetch > 0 && attempt < 3) {
                    attempt += 1
                    val chunkCount = remainingToFetch.coerceAtMost(MAX_BATCH_CHUNK)
                    val batch = fetchAiBatch(
                        context = appCtx,
                        count = chunkCount,
                        interests = interests,
                        excludeTitles = existingTitles,
                    )
                    if (batch.isEmpty()) break
                    batch.forEach { existingTitles.add(it.title) }
                    fetchedAll.addAll(batch)
                    remainingToFetch -= batch.size
                }

                if (fetchedAll.isNotEmpty()) {
                    val shuffled = fetchedAll.shuffled()
                    synchronized(lock) {
                        val current = loadQueueLocked(appCtx).toMutableList()
                        if (forceReplaceRatio) {
                            // Prepend fresh interest-tailored suggestions and keep total capped at 30
                            val merged = (shuffled + current).take(TARGET_POOL_SIZE)
                            saveQueueLocked(appCtx, merged)
                        } else {
                            val merged = (current + shuffled).take(TARGET_POOL_SIZE)
                            saveQueueLocked(appCtx, merged)
                        }
                    }
                }
            } finally {
                refillMutex.unlock()
            }
        }
    }

    /**
     * Called silently when the student adds new interests via Shark AI chat so the 30-item pool
     * immediately incorporates the new interests in the background.
     */
    fun refreshForNewInterests(context: Context) {
        ensureBackgroundRefill(context, forceReplaceRatio = true)
    }

    private suspend fun fetchAiBatch(
        context: Context,
        count: Int,
        interests: List<String>,
        excludeTitles: Set<String>,
    ): List<BreakSuggestion> {
        val shuffledInterests = if (interests.isNotEmpty()) interests.shuffled() else emptyList()
        val interestDirective = if (shuffledInterests.isNotEmpty()) {
            "Öğrencinin kayıtlı tüm ilgi alanları: ${shuffledInterests.joinToString(", ")}. " +
                "Önerileri TEK bir ilgi alanına yığma; bu $count öneriyi yukarıdaki TÜM ilgi alanları arasında dengeli ve rastgele dağıt!"
        } else {
            "Öğrencinin özel ilgi alanı henüz kayıtlı değil; bilim, tarih, sanat, sinema, müzik, edebiyat, teknoloji ve felsefe alanlarına rastgele ve dengeli dağıt."
        }
        val avoidBlock = if (excludeTitles.isNotEmpty()) {
            "Şu başlıkları KESİNLİKLE tekrar etme: ${excludeTitles.toList().takeLast(25).joinToString(" ; ")}."
        } else ""

        val prompt = """
            Ders molası için tam $count adet birbirinden tamamen farklı, yaratıcı, SOMUT ve keyifli mola önerisi üret.
            $interestDirective
            $avoidBlock
            Kategorileri çeşitlendir: kısa YouTube video/kanal önerisi, kitap/öykü bölümü, ikonik film/dizi sahnesi, podcast kesiti, belirli bir şarkı/besteci, tarih/bilim/sanat keşfi veya kısa zihinsel hobi.
            Klişe "su iç, esne, nefes al" önerileri YAZMA; somut eser, kanal, konu veya aktivite adı ver.
            Yanıtı SADECE her satırda 1 öneri olacak şekilde tam şu formatta ver (numara, giriş veya açıklama yazma):
            BASLIK | ACIKLAMA | ETIKET
            (BASLIK en fazla 6 kelime, ACIKLAMA en fazla 22 kelimelik sıcak tek cümle, ETIKET 1-2 kelimelik ilgi alanı adı)
        """.trimIndent()

        val raw = withTimeoutOrNull(22_000L) {
            runCatching {
                GeminiCoreService(context)
                    .streamTextChatWithGemini(
                        systemInstruction = "Sen Shark Mentor'un yaratıcı mola küratörüsün. Yalnızca istenen satır formatında yanıt verirsin.",
                        userPrompt = prompt,
                        temperature = 0.85f,
                        maxTokens = 2048,
                    )
                    .getOrNull()
                    ?.trim()
            }.getOrNull()
        } ?: return emptyList()

        val defaultTag = shuffledInterests.firstOrNull() ?: "Shark AI"
        return parseBatchLines(raw, defaultTag = defaultTag, excludeTitles = excludeTitles)
    }

    private fun loadQueueLocked(context: Context): List<BreakSuggestion> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_QUEUE_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val title = obj.optString("title", "").trim()
                    val desc = obj.optString("desc", "").trim()
                    val tag = obj.optString("tag", "Shark AI").trim().ifBlank { "Shark AI" }
                    if (title.isNotEmpty() && desc.isNotEmpty()) {
                        add(
                            BreakSuggestion(
                                title = title,
                                description = desc,
                                interestTag = tag,
                                durationBadge = "",
                                isAiGenerated = true,
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveQueueLocked(context: Context, items: List<BreakSuggestion>) {
        val arr = JSONArray()
        items.take(TARGET_POOL_SIZE).forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("title", item.title)
                    put("desc", item.description)
                    put("tag", item.interestTag)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_QUEUE_JSON, arr.toString())
            .apply()
    }

    private fun loadRecentTitlesLocked(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_RECENT_TITLES_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i, "").trim()
                    if (s.isNotEmpty()) add(s)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveRecentTitlesLocked(context: Context, titles: List<String>) {
        val arr = JSONArray()
        titles.takeLast(RECENT_HISTORY_LIMIT).forEach { arr.put(it) }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RECENT_TITLES_JSON, arr.toString())
            .apply()
    }
}
