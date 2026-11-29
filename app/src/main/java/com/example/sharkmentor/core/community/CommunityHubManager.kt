package com.example.sharkmentor.core.community

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Immutable
import com.example.sharkmentor.core.ai.SharkTokenQuotaManager
import com.example.sharkmentor.core.badges.SharkBadgeCatalog
import com.example.sharkmentor.core.coaching.StudentDossierManager
import com.example.sharkmentor.core.simulation.InteractiveSimulation
import com.example.sharkmentor.core.simulation.SimulationLabEngine
import com.example.sharkmentor.core.util.GoogleServicesHelper
import com.example.sharkmentor.data.local.SharkMentorDatabase
import com.example.sharkmentor.data.local.entity.NoteEntity
import com.example.sharkmentor.data.local.preferences.UserPreferences
import com.example.sharkmentor.data.repository.StreakRepository
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class CommunityItemType(val id: String, val label: String) {
    NOTE("note", "Not"),
    SIMULATION("simulation", "Simülasyon");

    companion object {
        fun fromId(raw: String?): CommunityItemType =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: NOTE
    }
}

@Immutable
data class CommunityItem(
    val id: String,
    val type: CommunityItemType,
    val title: String,
    val subject: String,
    val topic: String = "",
    val previewText: String,
    val contentOrHtml: String,
    val authorUid: String,
    val authorName: String,
    val starCount: Int = 0,
    val forkCount: Int = 0,
    val starredByUids: Set<String> = emptySet(),
    val reportCount: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val isCuratedStarter: Boolean = false
)

@Immutable
data class CommunityCreatorWallet(
    val totalStarsReceived: Int = 0,
    val totalPointsEarned: Int = 0,
    val totalBonusTokensEarned: Long = 0L,
    val totalFreezesEarned: Int = 0,
    val starsTowardNextFreeze: Int = 0
)

data class IncrementalStarReward(
    val newlyCreditedStars: Int,
    val deltaPoints: Int,
    val deltaBonusTokens: Long,
    val deltaFreezes: Int
)

/**
 * Pure JVM-testable Community Hub economy & anti-spam policy:
 * - Each unique star received on a student's public Note or HTML5 Simulation earns:
 *   +25 Mentor Puanı, +2.500 Bonus Shark AI Token
 * - Every 5 unique stars received earns +1 real `❄️` Streak Freeze right (`StreakRepository.grantBonusFreezes`).
 * - Strict anti-spam guards: no self-starring, max 1 star per user per item, daily credited star cap.
 */
object CommunityRewardPolicy {
    const val POINTS_PER_STAR = 25
    const val BONUS_TOKENS_PER_STAR = 2_500L
    const val STARS_PER_FREEZE = 5
    const val MAX_DAILY_CREDITED_STARS = 20

    fun canUserStar(item: CommunityItem, actorUid: String): Boolean {
        val cleanUid = actorUid.trim()
        if (cleanUid.isBlank()) return false
        if (item.authorUid.equals(cleanUid, ignoreCase = true)) return false
        if (cleanUid in item.starredByUids) return false
        return true
    }

    fun computeIncrementalReward(
        previousCreditedStars: Int,
        currentTotalStars: Int,
        alreadyCreditedToday: Int = 0
    ): IncrementalStarReward {
        val safePrev = previousCreditedStars.coerceAtLeast(0)
        val safeCurr = currentTotalStars.coerceAtLeast(safePrev)
        val rawNewStars = (safeCurr - safePrev).coerceAtLeast(0)
        val remainingTodayCap = (MAX_DAILY_CREDITED_STARS - alreadyCreditedToday.coerceAtLeast(0)).coerceAtLeast(0)
        val allowedNewStars = minOf(rawNewStars, remainingTodayCap)
        if (allowedNewStars <= 0) {
            return IncrementalStarReward(0, 0, 0L, 0)
        }
        val newEffectiveTotal = safePrev + allowedNewStars
        val prevFreezes = safePrev / STARS_PER_FREEZE
        val nextFreezes = newEffectiveTotal / STARS_PER_FREEZE
        val deltaFreezes = (nextFreezes - prevFreezes).coerceAtLeast(0)
        return IncrementalStarReward(
            newlyCreditedStars = allowedNewStars,
            deltaPoints = allowedNewStars * POINTS_PER_STAR,
            deltaBonusTokens = allowedNewStars * BONUS_TOKENS_PER_STAR,
            deltaFreezes = deltaFreezes
        )
    }

    fun buildWalletSummary(creditedStars: Int): CommunityCreatorWallet {
        val safe = creditedStars.coerceAtLeast(0)
        return CommunityCreatorWallet(
            totalStarsReceived = safe,
            totalPointsEarned = safe * POINTS_PER_STAR,
            totalBonusTokensEarned = safe * BONUS_TOKENS_PER_STAR,
            totalFreezesEarned = safe / STARS_PER_FREEZE,
            starsTowardNextFreeze = safe % STARS_PER_FREEZE
        )
    }
}

/**
 * Manages the Mark 83 `Keşfet` Community Hub for Public Notes & Interactive HTML5 Simulations:
 * - Syncs with Firestore `community_items/{itemId}` when signed in and online.
 * - Persists a local cache + rich curated starter notes & runnable HTML5 simulations so Keşfet works smoothly offline too.
 * - Automatically reconciles newly received stars into real Mentor Points, Bonus AI Tokens, and `❄️` Streak Freeze rights!
 */
object CommunityHubManager {

    private const val TAG = "CommunityHubManager"
    private const val COLLECTION = "community_items"
    private const val PREFS_NAME = "shark_community_hub_v1"
    private const val KEY_LOCAL_ITEMS_JSON = "cached_community_items"
    private const val KEY_HIDDEN_IDS = "hidden_reported_ids"
    private const val KEY_CREDITED_STARS = "creator_credited_stars_total"
    private const val KEY_CREDITED_DAY = "creator_credited_day_iso"
    private const val KEY_CREDITED_DAY_COUNT = "creator_credited_day_count"

    @Volatile
    private var initialized = false

    private val _items = MutableStateFlow<List<CommunityItem>>(emptyList())
    val items: StateFlow<List<CommunityItem>> = _items.asStateFlow()

    private val _wallet = MutableStateFlow(CommunityCreatorWallet())
    val wallet: StateFlow<CommunityCreatorWallet> = _wallet.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _lastRewardToast = MutableStateFlow<String?>(null)
    val lastRewardToast: StateFlow<String?> = _lastRewardToast.asStateFlow()

    fun clearRewardToast() {
        _lastRewardToast.value = null
    }

    fun currentActorUid(context: Context): String {
        val firebaseUid = GoogleServicesHelper.getCurrentUser(context = context.applicationContext)
            ?.takeUnless { it.isAnonymous }
            ?.uid
            ?.takeIf { it.isNotBlank() }
        if (!firebaseUid.isNullOrBlank()) return firebaseUid
        return "local_student"
    }

    fun currentActorName(context: Context): String {
        val name = UserPreferences.getInstance(context.applicationContext).studentName?.trim().orEmpty()
        if (name.isNotBlank()) return name.take(24)
        return GoogleServicesHelper.getCurrentUser(context = context.applicationContext)
            ?.displayName
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?.take(24)
            ?: "Shark Öğrencisi"
    }

    fun ensureLoaded(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val appCtx = context.applicationContext
            val sp = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val hiddenIds = sp.getStringSet(KEY_HIDDEN_IDS, emptySet()).orEmpty()
            val cached = parseItemsJson(sp.getString(KEY_LOCAL_ITEMS_JSON, null))
            val merged = mergeWithCuratedStarters(cached).filterNot { it.id in hiddenIds }
            _items.value = merged
            val credited = sp.getInt(KEY_CREDITED_STARS, 0)
            _wallet.value = CommunityRewardPolicy.buildWalletSummary(credited)
            initialized = true
        }
    }

    suspend fun refreshFromCloud(context: Context) = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        ensureLoaded(appCtx)
        _isLoading.value = true
        try {
            val db = GoogleServicesHelper.getFirebaseFirestore(appCtx)
            val sp = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val hiddenIds = sp.getStringSet(KEY_HIDDEN_IDS, emptySet()).orEmpty()

            if (db != null && GoogleServicesHelper.getCurrentUser(context = appCtx) != null) {
                val snap = runCatching {
                    db.collection(COLLECTION)
                        .orderBy("createdAtMillis", Query.Direction.DESCENDING)
                        .limit(45)
                        .get()
                        .await()
                }.getOrNull()

                if (snap != null) {
                    val remoteItems = snap.documents.mapNotNull { doc ->
                        runCatching {
                            val title = doc.getString("title")?.trim().orEmpty()
                            val content = doc.getString("contentOrHtml")?.trim().orEmpty()
                            if (title.isBlank() || content.isBlank()) return@mapNotNull null
                            val rawStars = (doc.get("starredByUids") as? List<*>)
                                ?.mapNotNull { it?.toString()?.trim()?.takeIf { s -> s.isNotBlank() } }
                                ?.toSet()
                                .orEmpty()
                            CommunityItem(
                                id = doc.id,
                                type = CommunityItemType.fromId(doc.getString("type")),
                                title = title,
                                subject = doc.getString("subject")?.trim().orEmpty().ifBlank { "Genel" },
                                topic = doc.getString("topic")?.trim().orEmpty(),
                                previewText = doc.getString("previewText")?.trim().orEmpty().ifBlank { content.take(160) },
                                contentOrHtml = content,
                                authorUid = doc.getString("authorUid")?.trim().orEmpty(),
                                authorName = doc.getString("authorName")?.trim().orEmpty().ifBlank { "Shark Öğrencisi" },
                                starCount = maxOf((doc.getLong("starCount") ?: 0L).toInt(), rawStars.size),
                                forkCount = (doc.getLong("forkCount") ?: 0L).toInt().coerceAtLeast(0),
                                starredByUids = rawStars,
                                reportCount = (doc.getLong("reportCount") ?: 0L).toInt().coerceAtLeast(0),
                                createdAtMillis = doc.getLong("createdAtMillis") ?: System.currentTimeMillis(),
                                isCuratedStarter = false
                            )
                        }.getOrNull()
                    }
                    val localNonStarters = _items.value.filter { !it.isCuratedStarter }
                    val byId = LinkedHashMap<String, CommunityItem>()
                    remoteItems.forEach { byId[it.id] = it }
                    localNonStarters.forEach { if (!byId.containsKey(it.id)) byId[it.id] = it }
                    val finalMerged = mergeWithCuratedStarters(byId.values.toList())
                        .filterNot { it.id in hiddenIds || it.reportCount >= 5 }
                        .sortedWith(compareByDescending<CommunityItem> { !it.isCuratedStarter }.thenByDescending { it.starCount }.thenByDescending { it.createdAtMillis })
                    _items.value = finalMerged
                    persistCache(appCtx, finalMerged.filter { !it.isCuratedStarter })
                }
            }

            reconcileCreatorRewardsInternal(appCtx)
        } catch (e: Exception) {
            Log.w(TAG, "Community feed refresh fallback: ${e.message}")
        } finally {
            _isLoading.value = false
        }
    }

    suspend fun publishNote(
        context: Context,
        note: NoteEntity,
        subject: String = "Genel"
    ): Result<CommunityItem> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        ensureLoaded(appCtx)
        val cleanTitle = StudentDossierManager.sanitizeNoPii(note.title.trim()).take(90)
        val cleanBody = StudentDossierManager.sanitizeNoPii(
            note.content.replace(Regex("""\[PDF_[A-Z_]+:[^\]]*]"""), "").trim()
        ).take(8_000)
        if (cleanTitle.length < 3 || cleanBody.length < 12) {
            return@withContext Result.failure(IllegalArgumentException("Paylaşmak için başlık ve en az birkaç satır içerik gerekli."))
        }
        val uid = currentActorUid(appCtx)
        val item = CommunityItem(
            id = "note_${UUID.randomUUID().toString().take(12)}",
            type = CommunityItemType.NOTE,
            title = cleanTitle,
            subject = subject.trim().ifBlank { "Genel" },
            topic = "",
            previewText = cleanBody.replace(Regex("""\s+"""), " ").take(170),
            contentOrHtml = cleanBody,
            authorUid = uid,
            authorName = currentActorName(appCtx),
            starCount = 0,
            forkCount = 0,
            starredByUids = emptySet(),
            createdAtMillis = System.currentTimeMillis(),
            isCuratedStarter = false
        )
        publishItemInternal(appCtx, item)
    }

    suspend fun publishSimulation(
        context: Context,
        sim: InteractiveSimulation
    ): Result<CommunityItem> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        ensureLoaded(appCtx)
        val cleanTitle = StudentDossierManager.sanitizeNoPii(sim.title.trim()).take(90)
        val html = sim.htmlContent.trim()
        if (cleanTitle.length < 3 || html.length < 40) {
            return@withContext Result.failure(IllegalArgumentException("Simülasyon içeriği paylaşım için geçersiz."))
        }
        val uid = currentActorUid(appCtx)
        val item = CommunityItem(
            id = "sim_${UUID.randomUUID().toString().take(12)}",
            type = CommunityItemType.SIMULATION,
            title = cleanTitle,
            subject = sim.subject.trim().ifBlank { "Fen / Matematik" },
            topic = sim.description.trim().take(70),
            previewText = sim.description.trim().ifBlank { "Etkileşimli HTML5 simülasyon — dokunup canlı çalıştır!" }.take(170),
            contentOrHtml = html.take(65_000),
            authorUid = uid,
            authorName = currentActorName(appCtx),
            starCount = 0,
            forkCount = 0,
            starredByUids = emptySet(),
            createdAtMillis = System.currentTimeMillis(),
            isCuratedStarter = false
        )
        publishItemInternal(appCtx, item)
    }

    private suspend fun publishItemInternal(appCtx: Context, item: CommunityItem): Result<CommunityItem> {
        val nextList = (listOf(item) + _items.value.filterNot { it.id == item.id })
        _items.value = nextList
        persistCache(appCtx, nextList.filter { !it.isCuratedStarter })

        val db = GoogleServicesHelper.getFirebaseFirestore(appCtx)
        val user = GoogleServicesHelper.getCurrentUser(context = appCtx)?.takeUnless { it.isAnonymous }
        if (db != null && user != null) {
            runCatching {
                val payload = hashMapOf(
                    "type" to item.type.id,
                    "title" to item.title,
                    "subject" to item.subject,
                    "topic" to item.topic,
                    "previewText" to item.previewText,
                    "contentOrHtml" to item.contentOrHtml,
                    "authorUid" to user.uid,
                    "authorName" to item.authorName,
                    "starCount" to 0,
                    "forkCount" to 0,
                    "starredByUids" to emptyList<String>(),
                    "reportCount" to 0,
                    "createdAtMillis" to item.createdAtMillis,
                    "updatedAtMillis" to item.createdAtMillis
                )
                db.collection(COLLECTION).document(item.id).set(payload).await()
            }.onFailure { e ->
                Log.w(TAG, "Cloud publish deferred (saved locally): ${e.message}")
            }
        }
        return Result.success(item)
    }

    /**
     * Awards 1 unique star to [itemId] (blocks self-star and duplicate stars).
     * Returns true if starred cleanly.
     */
    suspend fun starItem(context: Context, itemId: String): Result<String> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        ensureLoaded(appCtx)
        val actorUid = currentActorUid(appCtx)
        val target = _items.value.firstOrNull { it.id == itemId }
            ?: return@withContext Result.failure(IllegalStateException("İçerik bulunamadı."))
        if (target.authorUid == actorUid) {
            return@withContext Result.failure(IllegalArgumentException("Kendi paylaştığın içeriği yıldızlayamazsın."))
        }
        if (actorUid in target.starredByUids) {
            return@withContext Result.failure(IllegalArgumentException("Bu içeriği zaten yıldızladın ⭐"))
        }

        val updatedItem = target.copy(
            starCount = target.starCount + 1,
            starredByUids = target.starredByUids + actorUid
        )
        val nextList = _items.value.map { if (it.id == itemId) updatedItem else it }
        _items.value = nextList
        persistCache(appCtx, nextList.filter { !it.isCuratedStarter })

        if (!target.isCuratedStarter) {
            val db = GoogleServicesHelper.getFirebaseFirestore(appCtx)
            if (db != null && GoogleServicesHelper.getCurrentUser(context = appCtx) != null) {
                runCatching {
                    db.collection(COLLECTION).document(itemId).update(
                        mapOf(
                            "starCount" to FieldValue.increment(1L),
                            "starredByUids" to FieldValue.arrayUnion(actorUid),
                            "updatedAtMillis" to System.currentTimeMillis()
                        )
                    ).await()
                }.onFailure { e ->
                    Log.w(TAG, "Cloud star update skipped: ${e.message}")
                }
            }
        }
        Result.success("Yıldızlandı! Üreticiye puan, AI token ve dondurma hakkı ilerlemesi eklendi ⭐")
    }

    /**
     * Copies (forks) a public Note into Room `notes` OR a public Simulation into `SimulationLabEngine`.
     */
    suspend fun forkItemToMyStudio(context: Context, item: CommunityItem): Result<String> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        ensureLoaded(appCtx)
        val msg = when (item.type) {
            CommunityItemType.NOTE -> {
                val db = SharkMentorDatabase.getDatabase(appCtx)
                val now = System.currentTimeMillis()
                db.noteDao().upsertNote(
                    NoteEntity(
                        id = UUID.randomUUID().toString(),
                        title = "${item.title} (Keşfet)",
                        content = "${item.contentOrHtml}\n\n— Kaynak: ${item.authorName} (Shark Keşfet)",
                        colorHex = "#F8FAFC",
                        isPinned = false,
                        createdAt = now,
                        updatedAt = now,
                        isSynced = false
                    )
                )
                "Not Stüdyona kopyalandı! (Notlar sekmesinde bulabilirsin)"
            }
            CommunityItemType.SIMULATION -> {
                val sim = InteractiveSimulation(
                    id = "fork_${UUID.randomUUID().toString().take(10)}",
                    title = "${item.title} (Keşfet)",
                    subject = item.subject,
                    description = item.previewText,
                    htmlContent = item.contentOrHtml,
                    createdAtMillis = System.currentTimeMillis(),
                    isBuiltIn = false,
                    isCloudSynced = false
                )
                SimulationLabEngine.saveSimulationToNotes(appCtx, sim)
                "Simülasyon Stüdyona kaydedildi! Offline olarak da çalıştırabilirsin."
            }
        }

        _items.value = _items.value.map {
            if (it.id == item.id) it.copy(forkCount = it.forkCount + 1) else it
        }
        if (!item.isCuratedStarter) {
            val db = GoogleServicesHelper.getFirebaseFirestore(appCtx)
            if (db != null && GoogleServicesHelper.getCurrentUser(context = appCtx) != null) {
                runCatching {
                    db.collection(COLLECTION).document(item.id).update(
                        mapOf(
                            "forkCount" to FieldValue.increment(1L),
                            "updatedAtMillis" to System.currentTimeMillis()
                        )
                    ).await()
                }
            }
        }
        Result.success(msg)
    }

    suspend fun reportAndHideItem(context: Context, itemId: String) = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        ensureLoaded(appCtx)
        val sp = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val hidden = sp.getStringSet(KEY_HIDDEN_IDS, emptySet()).orEmpty() + itemId
        sp.edit().putStringSet(KEY_HIDDEN_IDS, hidden).apply()
        val target = _items.value.firstOrNull { it.id == itemId }
        _items.value = _items.value.filterNot { it.id == itemId }

        if (target != null && !target.isCuratedStarter) {
            val db = GoogleServicesHelper.getFirebaseFirestore(appCtx)
            if (db != null && GoogleServicesHelper.getCurrentUser(context = appCtx) != null) {
                runCatching {
                    db.collection(COLLECTION).document(itemId).update(
                        mapOf(
                            "reportCount" to FieldValue.increment(1L),
                            "updatedAtMillis" to System.currentTimeMillis()
                        )
                    ).await()
                }
            }
        }
    }

    private fun reconcileCreatorRewardsInternal(appCtx: Context) {
        val myUid = currentActorUid(appCtx)
        val totalStarsOnMyWork = _items.value
            .filter { !it.isCuratedStarter && it.authorUid == myUid }
            .sumOf { it.starCount.coerceAtLeast(0) }

        val sp = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prevCredited = sp.getInt(KEY_CREDITED_STARS, 0)
        val todayIso = java.time.LocalDate.now().toString()
        val savedDay = sp.getString(KEY_CREDITED_DAY, "") ?: ""
        val creditedToday = if (savedDay == todayIso) sp.getInt(KEY_CREDITED_DAY_COUNT, 0) else 0

        val reward = CommunityRewardPolicy.computeIncrementalReward(
            previousCreditedStars = prevCredited,
            currentTotalStars = totalStarsOnMyWork,
            alreadyCreditedToday = creditedToday
        )
        val newCreditedTotal = prevCredited + reward.newlyCreditedStars
        if (reward.newlyCreditedStars > 0) {
            runCatching { SharkBadgeCatalog.addMentorPoints(appCtx, reward.deltaPoints) }
            runCatching { SharkTokenQuotaManager.addBonusTokens(appCtx, reward.deltaBonusTokens) }
            if (reward.deltaFreezes > 0) {
                runCatching { StreakRepository(appCtx).grantBonusFreezes(reward.deltaFreezes) }
            }
            sp.edit()
                .putInt(KEY_CREDITED_STARS, newCreditedTotal)
                .putString(KEY_CREDITED_DAY, todayIso)
                .putInt(KEY_CREDITED_DAY_COUNT, creditedToday + reward.newlyCreditedStars)
                .apply()

            val freezeNote = if (reward.deltaFreezes > 0) " + ${reward.deltaFreezes}❄️ Seri Dondurma" else ""
            _lastRewardToast.value =
                "Paylaşımların ${reward.newlyCreditedStars} yeni ⭐ aldı! +${reward.deltaPoints} Puan • +${SharkTokenQuotaManager.formatCompactTokens(reward.deltaBonusTokens)} AI Token$freezeNote"
        }
        _wallet.value = CommunityRewardPolicy.buildWalletSummary(newCreditedTotal)
    }

    private fun persistCache(appCtx: Context, items: List<CommunityItem>) {
        runCatching {
            val arr = JSONArray()
            items.take(40).forEach { it ->
                arr.put(JSONObject().apply {
                    put("id", it.id)
                    put("type", it.type.id)
                    put("title", it.title)
                    put("subject", it.subject)
                    put("topic", it.topic)
                    put("previewText", it.previewText)
                    put("contentOrHtml", it.contentOrHtml)
                    put("authorUid", it.authorUid)
                    put("authorName", it.authorName)
                    put("starCount", it.starCount)
                    put("forkCount", it.forkCount)
                    put("starredByUids", JSONArray(it.starredByUids.toList()))
                    put("reportCount", it.reportCount)
                    put("createdAtMillis", it.createdAtMillis)
                })
            }
            appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LOCAL_ITEMS_JSON, arr.toString())
                .apply()
        }
    }

    private fun parseItemsJson(raw: String?): List<CommunityItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val starsArr = o.optJSONArray("starredByUids")
                    val starSet = mutableSetOf<String>()
                    if (starsArr != null) {
                        for (j in 0 until starsArr.length()) {
                            val u = starsArr.optString(j).trim()
                            if (u.isNotBlank()) starSet.add(u)
                        }
                    }
                    add(
                        CommunityItem(
                            id = o.optString("id"),
                            type = CommunityItemType.fromId(o.optString("type")),
                            title = o.optString("title"),
                            subject = o.optString("subject", "Genel"),
                            topic = o.optString("topic", ""),
                            previewText = o.optString("previewText", ""),
                            contentOrHtml = o.optString("contentOrHtml", ""),
                            authorUid = o.optString("authorUid", ""),
                            authorName = o.optString("authorName", "Shark Öğrencisi"),
                            starCount = o.optInt("starCount", 0),
                            forkCount = o.optInt("forkCount", 0),
                            starredByUids = starSet,
                            reportCount = o.optInt("reportCount", 0),
                            createdAtMillis = o.optLong("createdAtMillis", 0L),
                            isCuratedStarter = false
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun mergeWithCuratedStarters(userItems: List<CommunityItem>): List<CommunityItem> {
        val byId = LinkedHashMap<String, CommunityItem>()
        userItems.forEach { byId[it.id] = it }
        CURATED_STARTER_ITEMS.forEach { starter ->
            if (!byId.containsKey(starter.id)) byId[starter.id] = starter
        }
        return byId.values.toList()
    }

    private val CURATED_STARTER_ITEMS: List<CommunityItem> = listOf(
        CommunityItem(
            id = "starter_sim_projectile",
            type = CommunityItemType.SIMULATION,
            title = "Eğik Atış & Menzil Laboratuvarı",
            subject = "AYT Fizik",
            topic = "İki Boyutta Hareket",
            previewText = "İlk hızı (v₀) ve atış açısını (θ) sürgüyle değiştir; maksimum yükseklik (Hmax) ve yatay menzili (X) canlı izle!",
            contentOrHtml = """<!DOCTYPE html><html lang="tr"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><style>body{margin:0;font-family:system-ui,sans-serif;background:#0f172a;color:#f8fafc;padding:14px}canvas{width:100%;height:240px;background:#1e293b;border-radius:14px;display:block}.ctrl{margin-top:12px;display:grid;gap:10px}.row{display:flex;justify-content:space-between;font-size:13px}input[type=range]{width:100%;accent-color:#38bdf8}.stat{display:flex;gap:8px;margin-top:10px}.pill{flex:1;background:#1e293b;padding:8px;border-radius:10px;text-align:center;font-size:12px}b{color:#38bdf8}</style></head><body><h3 style="margin:0 0 8px">Eğik Atış Simülasyonu (g = 10 m/s²)</h3><canvas id="c" width="360" height="220"></canvas><div class="stat"><div class="pill">Hmax: <b id="h">0</b> m</div><div class="pill">Menzil: <b id="x">0</b> m</div><div class="pill">Uçuş: <b id="t">0</b> s</div></div><div class="ctrl"><label><div class="row"><span>İlk Hız (v₀)</span><b id="vl">30 m/s</b></div><input id="v" type="range" min="10" max="50" value="30"></label><label><div class="row"><span>Atış Açısı (θ)</span><b id="al">45°</b></div><input id="a" type="range" min="10" max="80" value="45"></label></div><script>const c=document.getElementById('c'),ctx=c.getContext('2d'),v=document.getElementById('v'),a=document.getElementById('a');function draw(){const v0=+v.value,deg=+a.value,rad=deg*Math.PI/180,g=10;document.getElementById('vl').textContent=v0+' m/s';document.getElementById('al').textContent=deg+'°';const vx=v0*Math.cos(rad),vy=v0*Math.sin(rad),tf=2*vy/g,hm=vy*vy/(2*g),xm=vx*tf;document.getElementById('h').textContent=hm.toFixed(1);document.getElementById('x').textContent=xm.toFixed(1);document.getElementById('t').textContent=tf.toFixed(2);ctx.clearRect(0,0,c.width,c.height);ctx.strokeStyle='#334155';ctx.beginPath();ctx.moveTo(20,195);ctx.lineTo(345,195);ctx.stroke();const sx=310/260,sy=165/130;ctx.strokeStyle='#38bdf8';ctx.lineWidth=3;ctx.beginPath();for(let i=0;i<=60;i++){const tt=tf*i/60,px=20+vx*tt*sx,py=195-(vy*tt-0.5*g*tt*tt)*sy;if(i===0)ctx.moveTo(px,py);else ctx.lineTo(px,py);}ctx.stroke();}v.oninput=draw;a.oninput=draw;draw();</script></body></html>""",
            authorUid = "shark_curated",
            authorName = "Shark CoreLab",
            starCount = 18,
            forkCount = 7,
            createdAtMillis = 1_730_000_000_000L,
            isCuratedStarter = true
        ),
        CommunityItem(
            id = "starter_note_turev",
            type = CommunityItemType.NOTE,
            title = "AYT Matematik • Türev & Ekstremum Altın Özeti",
            subject = "AYT Matematik",
            topic = "Türev",
            previewText = "Teğet eğimi f'(x₀), artan/azalan işaret tablosu, yerel ekstremum ve maksimum-minimum adımları tek sayfada.",
            contentOrHtml = """AYT MATEMATİK — TÜREV HIZLI TEKRAR KARTI

1. Geometrik Yorum:
• y = f(x) eğrisine x = a noktasından çizilen teğetin eğimi m = f'(a)'dır.
• Normal doğrusu teğete diktir: m_teğet · m_normal = -1.

2. Artan & Azalan Aralıklar:
• f'(x) > 0 olduğu aralıklarda f(x) ARTAN.
• f'(x) < 0 olduğu aralıklarda f(x) AZALAN.

3. Yerel Ekstremum Kuralı:
• f'(x) işaret değiştiriyorsa (+ → - yerel maksimum, - → + yerel minimum) ekstremum vardır.
• Çift katlı köklerde işaret değişmediği için yerel ekstremum OLUŞMAZ!

4. Maksimum - Minimum Problemleri:
• İstenen çokluğu tek değişkene indirge → Türevini 0'a eşitle → Sınır değerlerini kontrol et.""",
            authorUid = "shark_curated",
            authorName = "Shark Mentor Editör",
            starCount = 24,
            forkCount = 14,
            createdAtMillis = 1_730_000_000_100L,
            isCuratedStarter = true
        ),
        CommunityItem(
            id = "starter_note_kimya_gaz",
            type = CommunityItemType.NOTE,
            title = "AYT Kimya • Gaz Yasaları & Kinetik Teori",
            subject = "AYT Kimya",
            topic = "Gazlar",
            previewText = "P·V = n·R·T, kısmi basınç, difüzyon hızı (Graham Yasası) ve gerçek gaz sapmaları sınav tuzağı notları.",
            contentOrHtml = """AYT KİMYA — GAZLAR SINAV ÖZETİ

• İdeal Gaz Denklemi: P · V = n · R · T  (T mutlaka Kelvin: °C + 273)
• Yoğunluk Formülü: P · M_A = d · R · T
• Graham Difüzyon Yasası: v₁ / v₂ = √(M₂ / M₁) · √(T₁ / T₂)
• Kısmi Basınç: P_A = P_toplam · (n_A / n_toplam)

⚠️ ÖSYM Tuzağı:
• Gazlar YÜKSEK SICAKLIK ve DÜŞÜK BASINÇTA idealliğe yaklaşır.
• Molekül kütlesi (M_A) küçük ve apolar gazlar (He, H₂) ideale en yakındır.""",
            authorUid = "shark_curated",
            authorName = "Shark Mentor Editör",
            starCount = 15,
            forkCount = 9,
            createdAtMillis = 1_730_000_000_200L,
            isCuratedStarter = true
        )
    )
}
