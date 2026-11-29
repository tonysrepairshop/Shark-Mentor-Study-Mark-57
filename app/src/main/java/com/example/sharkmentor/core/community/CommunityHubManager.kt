package com.example.sharkmentor.core.community

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.Immutable
import com.example.sharkmentor.core.ai.SharkTokenQuotaManager
import com.example.sharkmentor.core.badges.SharkBadgeCatalog
import com.example.sharkmentor.core.flashcard.FlashcardSourceType
import com.example.sharkmentor.core.flashcard.SmartFlashcard
import com.example.sharkmentor.core.flashcard.SmartFlashcardDeck
import com.example.sharkmentor.core.flashcard.SmartFlashcardManager
import com.example.sharkmentor.core.simulation.InteractiveSimulation
import com.example.sharkmentor.core.simulation.SimulationLabEngine
import com.example.sharkmentor.core.util.GoogleServicesHelper
import com.example.sharkmentor.core.util.ImportedPdfDocument
import com.example.sharkmentor.core.util.ImportedPdfFile
import com.example.sharkmentor.core.util.PdfBitmapConverter
import com.example.sharkmentor.core.util.PdfLibraryManager
import com.example.sharkmentor.data.local.SharkMentorDatabase
import com.example.sharkmentor.data.local.entity.NoteEntity
import com.example.sharkmentor.data.local.preferences.UserPreferences
import com.example.sharkmentor.data.repository.StreakRepository
import com.example.sharkmentor.ui.screens.notes.NoteRichTextHelper
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import com.google.firebase.storage.StorageMetadata
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

enum class CommunityItemType(val id: String, val label: String) {
    NOTE("note", "Not"),
    PDF("pdf", "PDF"),
    FLASHCARD_DECK("flashcard_deck", "Kart Destesi"),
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
    val updatedAtMillis: Long = createdAtMillis,
    val contentHash: String = "",
    val storageDownloadUrl: String = "",
    val storagePath: String = "",
    val pageCount: Int = 0,
    val fileSizeBytes: Long = 0L,
    val cardCount: Int = 0
)

@Immutable
data class CommunityRewardDelta(
    val newlyCreditedStars: Int,
    val deltaPoints: Int,
    val deltaBonusTokens: Long,
    val deltaFreezes: Int
)

@Immutable
data class CommunityWalletSummary(
    val totalCreditedStars: Int = 0,
    val earnedPoints: Int = 0,
    val earnedBonusTokens: Long = 0L,
    val earnedFreezes: Int = 0,
    val starsToNextFreeze: Int = CommunityRewardPolicy.STARS_PER_FREEZE
)

@Immutable
data class CommunityFlashcardPayload(
    val front: String,
    val back: String,
    val subject: String = "",
    val topic: String = ""
)

/**
 * Pure JVM-testable JSON codec for sharing & forking public Study Flashcard Decks (`FLASHCARD_DECK`).
 */
object CommunityDeckCodec {
    private const val MAX_CARDS_IN_PUBLIC_DECK = 120

    fun encode(cards: List<CommunityFlashcardPayload>): String {
        val arr = JsonArray()
        cards.take(MAX_CARDS_IN_PUBLIC_DECK).forEach { card ->
            val front = card.front.trim().take(500)
            val back = card.back.trim().take(900)
            if (front.isNotBlank() && back.isNotBlank()) {
                arr.add(JsonObject().apply {
                    addProperty("front", front)
                    addProperty("back", back)
                    if (card.subject.isNotBlank()) addProperty("subject", card.subject.trim().take(48))
                    if (card.topic.isNotBlank()) addProperty("topic", card.topic.trim().take(64))
                })
            }
        }
        return arr.toString()
    }

    fun decode(rawJson: String): List<CommunityFlashcardPayload> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            val root = JsonParser.parseString(rawJson)
            if (!root.isJsonArray) return emptyList()
            val arr = root.asJsonArray
            buildList {
                for (elem in arr) {
                    if (!elem.isJsonObject) continue
                    val o = elem.asJsonObject
                    val front = o.get("front")?.takeIf { it.isJsonPrimitive }?.asString?.trim().orEmpty()
                    val back = o.get("back")?.takeIf { it.isJsonPrimitive }?.asString?.trim().orEmpty()
                    if (front.isNotBlank() && back.isNotBlank()) {
                        add(
                            CommunityFlashcardPayload(
                                front = front,
                                back = back,
                                subject = o.get("subject")?.takeIf { it.isJsonPrimitive }?.asString?.trim().orEmpty(),
                                topic = o.get("topic")?.takeIf { it.isJsonPrimitive }?.asString?.trim().orEmpty()
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }
}

/**
 * Pure JVM-testable anti-plagiarism & fork-provenance guard.
 * Blocks any user from taking someone else's Keşfet item (forked or copied) and re-publishing it as their own!
 */
object CommunityOriginalityGuard {

    const val FORK_TITLE_TAG = "(Keşfet)"
    const val FORK_FOOTER_MARKER = "(Shark Keşfet)"
    const val FORK_SIM_PREFIX = "fork_"
    const val FORK_DECK_PREFIX = "community_fork_"
    const val FORK_PDF_PREFIX = "community_pdf_"

    fun computeFingerprint(raw: String): String {
        val normalized = raw
            .lowercase(Locale("tr", "TR"))
            .replace(Regex("""—\s*kaynak:.*\(shark keşfet\)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
        if (normalized.isBlank()) return ""
        val bytes = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }.take(24)
    }

    fun computeFileFingerprint(file: File): String {
        if (!file.exists() || !file.isFile || file.length() <= 0L) return ""
        return runCatching {
            val md = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    md.update(buf, 0, n)
                }
            }
            md.digest().joinToString("") { "%02x".format(it) }.take(24)
        }.getOrDefault("")
    }

    fun hasForkProvenanceMarker(localId: String, title: String, content: String): Boolean {
        val cleanId = localId.trim()
        if (cleanId.startsWith(FORK_SIM_PREFIX, ignoreCase = true) ||
            cleanId.startsWith(FORK_DECK_PREFIX, ignoreCase = true) ||
            cleanId.startsWith(FORK_PDF_PREFIX, ignoreCase = true)
        ) {
            return true
        }
        if (title.contains(FORK_TITLE_TAG, ignoreCase = true)) return true
        if (content.contains(FORK_FOOTER_MARKER, ignoreCase = true)) return true
        return false
    }

    fun isBlockedFromRepublishing(
        localId: String,
        title: String,
        contentFingerprint: String,
        rawContent: String,
        actorUid: String,
        forkedLocalIds: Set<String>,
        forkedContentHashes: Set<String>,
        existingCommunityItems: List<CommunityItem>
    ): String? {
        if (localId.isNotBlank() && localId in forkedLocalIds) {
            return "Keşfet'ten kopyaladığın içerikleri kendi paylaşımın gibi tekrar yayınlayamazsın."
        }
        if (hasForkProvenanceMarker(localId, title, rawContent)) {
            return "Başka bir kullanıcıdan kopyalanan içerikler tekrar yayınlanamaz."
        }
        if (contentFingerprint.isNotBlank() && contentFingerprint in forkedContentHashes) {
            return "Bu içerik daha önce Keşfet'ten kopyalandığı için kendi adına yayınlanamaz."
        }
        if (contentFingerprint.isNotBlank()) {
            val otherOwnerMatch = existingCommunityItems.firstOrNull { item ->
                item.authorUid.isNotBlank() &&
                    item.authorUid != actorUid &&
                    (item.contentHash == contentFingerprint ||
                        (item.contentOrHtml.isNotBlank() && computeFingerprint(item.contentOrHtml) == contentFingerprint))
            }
            if (otherOwnerMatch != null) {
                return "Bu içerik zaten ${otherOwnerMatch.authorName} tarafından Keşfet'te paylaşılmış; başkasına ait içeriği yayınlayamazsın."
            }
        }
        return null
    }
}

/**
 * Pure JVM-testable Star Reward & Anti-Spam Policy for Mark 83–84 Keşfet Hub:
 * - No self-starring (`authorUid != actorUid`).
 * - Max 1 star per user per item (`actorUid !in item.starredByUids`).
 * - Every newly credited star awards:
 *   - +25 Mentor Puanı
 *   - +2.500 Bonus Shark AI Token
 *   - +1 real Streak Freeze right (`❄️`) for every 5 cumulative stars!
 * - Daily anti-spam cap: max 20 credited stars/day.
 */
object CommunityRewardPolicy {
    const val POINTS_PER_STAR = 25
    const val BONUS_TOKENS_PER_STAR = 2_500L
    const val STARS_PER_FREEZE = 5
    const val DAILY_STAR_REWARD_CAP = 20

    fun canUserStar(item: CommunityItem, actorUid: String): Boolean {
        val cleanUid = actorUid.trim()
        if (cleanUid.isBlank()) return false
        if (item.authorUid == cleanUid) return false
        if (cleanUid in item.starredByUids) return false
        return true
    }

    fun computeIncrementalReward(
        previousCreditedStars: Int,
        currentTotalStars: Int,
        alreadyCreditedToday: Int = 0
    ): CommunityRewardDelta {
        val safePrev = previousCreditedStars.coerceAtLeast(0)
        val safeTotal = currentTotalStars.coerceAtLeast(safePrev)
        val rawDelta = safeTotal - safePrev
        val remainingDailyCap = (DAILY_STAR_REWARD_CAP - alreadyCreditedToday.coerceAtLeast(0)).coerceAtLeast(0)
        val newlyCredited = rawDelta.coerceAtMost(remainingDailyCap)
        if (newlyCredited <= 0) {
            return CommunityRewardDelta(0, 0, 0L, 0)
        }
        val newTotalCredited = safePrev + newlyCredited
        val prevFreezes = safePrev / STARS_PER_FREEZE
        val newFreezes = newTotalCredited / STARS_PER_FREEZE
        val deltaFreezes = (newFreezes - prevFreezes).coerceAtLeast(0)
        return CommunityRewardDelta(
            newlyCreditedStars = newlyCredited,
            deltaPoints = newlyCredited * POINTS_PER_STAR,
            deltaBonusTokens = newlyCredited * BONUS_TOKENS_PER_STAR,
            deltaFreezes = deltaFreezes
        )
    }

    fun buildWalletSummary(totalCreditedStars: Int): CommunityWalletSummary {
        val safe = totalCreditedStars.coerceAtLeast(0)
        val rem = safe % STARS_PER_FREEZE
        val toNext = if (rem == 0) STARS_PER_FREEZE else (STARS_PER_FREEZE - rem)
        return CommunityWalletSummary(
            totalCreditedStars = safe,
            earnedPoints = safe * POINTS_PER_STAR,
            earnedBonusTokens = safe * BONUS_TOKENS_PER_STAR,
            earnedFreezes = safe / STARS_PER_FREEZE,
            starsToNextFreeze = toNext
        )
    }
}

/**
 * Mark 84 `Keşfet` Community Hub Manager:
 * - ZERO fake/starter/demo items — 100% real user-created & Firestore-synced community items.
 * - Supports Notes, PDFs (Firebase Storage), Study Flashcard Decks, and HTML5 Simulations.
 * - Full CRUD for own posts (Publish with confirmation, Edit, Delete) + strict anti-plagiarism lock on forked items.
 * - Real star rewards -> Mentor Points + Bonus Shark AI Tokens + real `❄️` Streak Freeze rights!
 */
object CommunityHubManager {

    private const val TAG = "CommunityHubManager"
    private const val COLLECTION = "community_items"
    private const val STORAGE_BUCKET = "gs://sharkmentor-v5.firebasestorage.app"
    internal const val MAX_PDF_UPLOAD_BYTES = 8L * 1024L * 1024L // 8 MB Storage egress guard
    internal const val CLOUD_REFRESH_COOLDOWN_MS = 10L * 60L * 1000L // 10-minute tab-switch quota guard
    internal const val FEED_QUERY_LIMIT = 40L

    private const val PREFS_NAME = "shark_community_hub_v2"
    private const val KEY_LOCAL_ITEMS_JSON = "cached_community_items_v2"
    private const val KEY_LAST_CLOUD_REFRESH_MS = "last_cloud_refresh_ms"
    private const val KEY_CREDITED_STARS = "credited_stars_total"
    private const val KEY_CREDITED_DAY = "credited_day_iso"
    private const val KEY_CREDITED_DAY_COUNT = "credited_day_count"
    private const val KEY_HIDDEN_IDS = "hidden_reported_item_ids"
    private const val KEY_LOCAL_DEVICE_UID = "local_actor_uid"
    private const val KEY_FORKED_LOCAL_IDS = "forked_local_ids_v1"
    private const val KEY_FORKED_CONTENT_HASHES = "forked_content_hashes_v1"

    private val httpClient by lazy { OkHttpClient() }

    private val _items = MutableStateFlow<List<CommunityItem>>(emptyList())
    val items: StateFlow<List<CommunityItem>> = _items.asStateFlow()

    private val _wallet = MutableStateFlow(CommunityWalletSummary())
    val wallet: StateFlow<CommunityWalletSummary> = _wallet.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _lastRewardToast = MutableStateFlow<String?>(null)
    val lastRewardToast: StateFlow<String?> = _lastRewardToast.asStateFlow()

    @Volatile
    private var loaded = false

    @Volatile
    private var lastCloudRefreshAtMs: Long = 0L

    fun consumeRewardToast(): String? {
        val msg = _lastRewardToast.value
        _lastRewardToast.value = null
        return msg
    }

    fun currentActorUid(context: Context): String {
        val authUid = GoogleServicesHelper.getCurrentUser(context = context)?.uid
        if (!authUid.isNullOrBlank()) return authUid
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = sp.getString(KEY_LOCAL_DEVICE_UID, null)
        if (!existing.isNullOrBlank()) return existing
        val generated = "local_${UUID.randomUUID().toString().take(12)}"
        sp.edit().putString(KEY_LOCAL_DEVICE_UID, generated).apply()
        return generated
    }

    fun currentAuthorName(context: Context): String {
        val prefsName = runCatching { UserPreferences.getInstance(context).studentName }.getOrNull()
        val authName = GoogleServicesHelper.getCurrentUser(context = context)?.displayName
        return prefsName?.trim()?.takeIf { it.isNotBlank() }
            ?: authName?.trim()?.takeIf { it.isNotBlank() }
            ?: "Shark Öğrencisi"
    }

    fun isLocalItemForkedFromCommunity(
        context: Context,
        localId: String,
        title: String,
        rawContent: String = ""
    ): Boolean {
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val forkedIds = sp.getStringSet(KEY_FORKED_LOCAL_IDS, emptySet()).orEmpty()
        val forkedHashes = sp.getStringSet(KEY_FORKED_CONTENT_HASHES, emptySet()).orEmpty()
        val fp = if (rawContent.isNotBlank()) CommunityOriginalityGuard.computeFingerprint(rawContent) else ""
        return CommunityOriginalityGuard.isBlockedFromRepublishing(
            localId = localId,
            title = title,
            contentFingerprint = fp,
            rawContent = rawContent,
            actorUid = currentActorUid(context),
            forkedLocalIds = forkedIds,
            forkedContentHashes = forkedHashes,
            existingCommunityItems = _items.value
        ) != null
    }

    private fun recordForkedProvenance(context: Context, localId: String, contentHash: String) {
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val nextIds = sp.getStringSet(KEY_FORKED_LOCAL_IDS, emptySet()).orEmpty() + localId
        val nextHashes = if (contentHash.isNotBlank()) {
            sp.getStringSet(KEY_FORKED_CONTENT_HASHES, emptySet()).orEmpty() + contentHash
        } else {
            sp.getStringSet(KEY_FORKED_CONTENT_HASHES, emptySet()).orEmpty()
        }
        sp.edit()
            .putStringSet(KEY_FORKED_LOCAL_IDS, nextIds)
            .putStringSet(KEY_FORKED_CONTENT_HASHES, nextHashes)
            .apply()
    }

    private fun checkOriginalityOrFail(
        appCtx: Context,
        localId: String,
        title: String,
        rawContent: String,
        explicitFingerprint: String? = null
    ): String? {
        val sp = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val forkedIds = sp.getStringSet(KEY_FORKED_LOCAL_IDS, emptySet()).orEmpty()
        val forkedHashes = sp.getStringSet(KEY_FORKED_CONTENT_HASHES, emptySet()).orEmpty()
        val fp = explicitFingerprint?.takeIf { it.isNotBlank() }
            ?: CommunityOriginalityGuard.computeFingerprint(rawContent)
        return CommunityOriginalityGuard.isBlockedFromRepublishing(
            localId = localId,
            title = title,
            contentFingerprint = fp,
            rawContent = rawContent,
            actorUid = currentActorUid(appCtx),
            forkedLocalIds = forkedIds,
            forkedContentHashes = forkedHashes,
            existingCommunityItems = _items.value
        )
    }

    fun ensureLoaded(context: Context) {
        val appCtx = context.applicationContext
        if (!loaded) {
            val sp = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val hiddenIds = sp.getStringSet(KEY_HIDDEN_IDS, emptySet()).orEmpty()
            val cached = deserializeCache(sp.getString(KEY_LOCAL_ITEMS_JSON, null))
                .filterNot { it.id in hiddenIds || it.authorUid == "shark_curated" || it.id.startsWith("starter_") }
            _items.value = cached.sortedWith(
                compareByDescending<CommunityItem> { it.starCount }.thenByDescending { it.createdAtMillis }
            )
            val credited = sp.getInt(KEY_CREDITED_STARS, 0)
            _wallet.value = CommunityRewardPolicy.buildWalletSummary(credited)
            loaded = true
        }
    }

    suspend fun refreshFromCloud(
        context: Context,
        force: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        ensureLoaded(appCtx)
        val sp = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val nowMs = System.currentTimeMillis()
        val lastPull = maxOf(lastCloudRefreshAtMs, sp.getLong(KEY_LAST_CLOUD_REFRESH_MS, 0L))
        if (!force && _items.value.isNotEmpty() && (nowMs - lastPull) < CLOUD_REFRESH_COOLDOWN_MS) {
            reconcileCreatorRewardsInternal(appCtx)
            return@withContext
        }
        val db = GoogleServicesHelper.getFirebaseFirestore(appCtx)
        val user = GoogleServicesHelper.getCurrentUser(context = appCtx)
        if (db == null || user == null) {
            reconcileCreatorRewardsInternal(appCtx)
            return@withContext
        }
        _isLoading.value = true
        try {
            val snap = db.collection(COLLECTION)
                .orderBy("createdAtMillis", Query.Direction.DESCENDING)
                .limit(FEED_QUERY_LIMIT)
                .get()
                .await()

            val hiddenIds = sp.getStringSet(KEY_HIDDEN_IDS, emptySet()).orEmpty()

            val remoteItems = snap.documents.mapNotNull { doc ->
                runCatching {
                    val rawStars = (doc.get("starredByUids") as? List<*>)
                        ?.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotBlank) }
                        ?.toSet()
                        .orEmpty()
                    val title = doc.getString("title")?.trim().orEmpty()
                    if (title.isBlank()) return@mapNotNull null
                    val authorUid = doc.getString("authorUid")?.trim().orEmpty()
                    if (authorUid == "shark_curated" || doc.id.startsWith("starter_")) return@mapNotNull null
                    val created = doc.getLong("createdAtMillis") ?: System.currentTimeMillis()
                    val content = doc.getString("contentOrHtml").orEmpty()
                    CommunityItem(
                        id = doc.id,
                        type = CommunityItemType.fromId(doc.getString("type")),
                        title = title,
                        subject = doc.getString("subject")?.trim().orEmpty().ifBlank { "Genel" },
                        topic = doc.getString("topic")?.trim().orEmpty(),
                        previewText = doc.getString("previewText")?.trim().orEmpty(),
                        contentOrHtml = content,
                        authorUid = authorUid,
                        authorName = doc.getString("authorName")?.trim().orEmpty().ifBlank { "Öğrenci" },
                        starCount = maxOf((doc.getLong("starCount") ?: 0L).toInt(), rawStars.size),
                        forkCount = (doc.getLong("forkCount") ?: 0L).toInt().coerceAtLeast(0),
                        starredByUids = rawStars,
                        reportCount = (doc.getLong("reportCount") ?: 0L).toInt().coerceAtLeast(0),
                        createdAtMillis = created,
                        updatedAtMillis = doc.getLong("updatedAtMillis") ?: created,
                        contentHash = doc.getString("contentHash")?.trim().orEmpty()
                            .ifBlank { CommunityOriginalityGuard.computeFingerprint(content) },
                        storageDownloadUrl = doc.getString("storageDownloadUrl")?.trim().orEmpty(),
                        storagePath = doc.getString("storagePath")?.trim().orEmpty(),
                        pageCount = (doc.getLong("pageCount") ?: 0L).toInt().coerceAtLeast(0),
                        fileSizeBytes = (doc.getLong("fileSizeBytes") ?: 0L).coerceAtLeast(0L),
                        cardCount = (doc.getLong("cardCount") ?: 0L).toInt().coerceAtLeast(0)
                    )
                }.getOrNull()
            }

            val cleaned = remoteItems
                .filterNot { it.id in hiddenIds || it.reportCount >= 5 }
                .sortedWith(
                    compareByDescending<CommunityItem> { it.starCount }
                        .thenByDescending { it.createdAtMillis }
                )

            _items.value = cleaned
            persistCache(appCtx, cleaned)
            val refreshedAt = System.currentTimeMillis()
            lastCloudRefreshAtMs = refreshedAt
            sp.edit().putLong(KEY_LAST_CLOUD_REFRESH_MS, refreshedAt).apply()
            reconcileCreatorRewardsInternal(appCtx)
        } catch (e: Throwable) {
            Log.w(TAG, "Community cloud refresh failed (using cached items): ${e.message}")
            reconcileCreatorRewardsInternal(appCtx)
        } finally {
            _isLoading.value = false
        }
    }

    suspend fun publishNote(
        context: Context,
        note: NoteEntity,
        subject: String = "Genel",
        topic: String = ""
    ): Result<CommunityItem> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        ensureLoaded(appCtx)
        val cleanText = NoteRichTextHelper.toPlainText(note.content).trim()
        if (cleanText.length < 15) {
            return@withContext Result.failure(IllegalArgumentException("Paylaşılacak not en az 15 karakter olmalı."))
        }
        val title = note.title.trim().ifBlank { "Ders Notu" }.take(80)
        val fp = CommunityOriginalityGuard.computeFingerprint(cleanText)
        checkOriginalityOrFail(appCtx, note.id, title, cleanText, fp)?.let { reason ->
            return@withContext Result.failure(IllegalArgumentException(reason))
        }

        val now = System.currentTimeMillis()
        val item = CommunityItem(
            id = "note_${UUID.randomUUID().toString().take(12)}",
            type = CommunityItemType.NOTE,
            title = title,
            subject = subject.trim().ifBlank { "Genel" }.take(40),
            topic = topic.trim().take(60),
            previewText = cleanText.replace(Regex("""\s+"""), " ").take(180),
            contentOrHtml = cleanText.take(18_000),
            authorUid = currentActorUid(appCtx),
            authorName = currentAuthorName(appCtx),
            createdAtMillis = now,
            updatedAtMillis = now,
            contentHash = fp
        )
        publishItemInternal(appCtx, item)
    }

    suspend fun publishSimulation(
        context: Context,
        simulation: InteractiveSimulation,
        subject: String = simulation.subject.ifBlank { "Fen / Matematik" },
        topic: String = ""
    ): Result<CommunityItem> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        ensureLoaded(appCtx)
        if (simulation.htmlContent.trim().length < 40) {
            return@withContext Result.failure(IllegalArgumentException("Simülasyon içeriği eksik."))
        }
        val title = simulation.title.trim().ifBlank { "İnteraktif Simülasyon" }.take(80)
        val fp = CommunityOriginalityGuard.computeFingerprint(simulation.htmlContent)
        checkOriginalityOrFail(appCtx, simulation.id, title, simulation.htmlContent, fp)?.let { reason ->
            return@withContext Result.failure(IllegalArgumentException(reason))
        }

        val now = System.currentTimeMillis()
        val item = CommunityItem(
            id = "sim_${UUID.randomUUID().toString().take(12)}",
            type = CommunityItemType.SIMULATION,
            title = title,
            subject = subject.trim().ifBlank { "Simülasyon" }.take(40),
            topic = topic.trim().take(60),
            previewText = simulation.description.trim().ifBlank { "Etkileşimli HTML5 simülasyonu — dokun ve çalıştır." }.take(180),
            contentOrHtml = simulation.htmlContent.take(80_000),
            authorUid = currentActorUid(appCtx),
            authorName = currentAuthorName(appCtx),
            createdAtMillis = now,
            updatedAtMillis = now,
            contentHash = fp
        )
        publishItemInternal(appCtx, item)
    }

    suspend fun publishFlashcardDeck(
        context: Context,
        deck: SmartFlashcardDeck,
        subject: String = "Genel",
        topic: String = ""
    ): Result<CommunityItem> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        ensureLoaded(appCtx)
        val payloads = deck.cards
            .map {
                CommunityFlashcardPayload(
                    front = it.front.trim(),
                    back = it.back.trim(),
                    subject = it.subject.trim(),
                    topic = it.topic.trim()
                )
            }
            .filter { it.front.isNotBlank() && it.back.isNotBlank() }

        if (payloads.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Boş çalışma kartı destesi paylaşılamaz."))
        }

        val encodedJson = CommunityDeckCodec.encode(payloads)
        val title = deck.name.trim().ifBlank { "Çalışma Kartları" }.take(80)
        val fp = CommunityOriginalityGuard.computeFingerprint(encodedJson)
        checkOriginalityOrFail(appCtx, deck.id, title, encodedJson, fp)?.let { reason ->
            return@withContext Result.failure(IllegalArgumentException(reason))
        }

        val previewSamples = payloads.take(2).joinToString(" • ") { it.front.take(65) }
        val now = System.currentTimeMillis()
        val item = CommunityItem(
            id = "deck_${UUID.randomUUID().toString().take(12)}",
            type = CommunityItemType.FLASHCARD_DECK,
            title = title,
            subject = subject.trim().ifBlank { payloads.firstOrNull()?.subject?.ifBlank { "Genel" } ?: "Genel" }.take(40),
            topic = topic.trim().ifBlank { payloads.firstOrNull()?.topic.orEmpty() }.take(60),
            previewText = "${payloads.size} kart • $previewSamples".take(180),
            contentOrHtml = encodedJson,
            authorUid = currentActorUid(appCtx),
            authorName = currentAuthorName(appCtx),
            createdAtMillis = now,
            updatedAtMillis = now,
            contentHash = fp,
            cardCount = payloads.size
        )
        publishItemInternal(appCtx, item)
    }

    suspend fun publishPdf(
        context: Context,
        pdfDoc: ImportedPdfDocument,
        subject: String = "Genel",
        topic: String = ""
    ): Result<CommunityItem> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        ensureLoaded(appCtx)
        val file = File(pdfDoc.localFilePath)
        if (!file.exists() || file.length() <= 0L) {
            return@withContext Result.failure(IllegalArgumentException("PDF dosyası cihazda bulunamadı."))
        }
        if (file.length() > MAX_PDF_UPLOAD_BYTES) {
            return@withContext Result.failure(IllegalArgumentException("PDF boyutu en fazla 8 MB olabilir."))
        }

        val title = pdfDoc.title.trim().ifBlank { pdfDoc.displayName }.ifBlank { "PDF Kaynak" }.take(80)
        val fp = CommunityOriginalityGuard.computeFileFingerprint(file)
        checkOriginalityOrFail(appCtx, pdfDoc.id, title, pdfDoc.displayName, fp)?.let { reason ->
            return@withContext Result.failure(IllegalArgumentException(reason))
        }

        val user = GoogleServicesHelper.getCurrentUser(context = appCtx)?.takeUnless { it.isAnonymous }
            ?: return@withContext Result.failure(IllegalStateException("PDF paylaşmak için hesabınla giriş yapmalısın."))

        val storage = GoogleServicesHelper.getFirebaseStorage(context = appCtx, bucket = STORAGE_BUCKET)
            ?: GoogleServicesHelper.getFirebaseStorage(context = appCtx)
            ?: return@withContext Result.failure(IllegalStateException("Bulut depolama bağlantısı kurulamadı."))

        val itemId = "pdf_${UUID.randomUUID().toString().take(12)}"
        val storagePath = "resources/${user.uid}/community_pdfs/$itemId.pdf"
        val downloadUrl = try {
            val ref = storage.reference.child(storagePath)
            val meta = StorageMetadata.Builder()
                .setContentType("application/pdf")
                .build()
            ref.putFile(Uri.fromFile(file), meta).await()
            ref.downloadUrl.await().toString()
        } catch (e: Throwable) {
            Log.e(TAG, "Community PDF upload failed: ${e.message}", e)
            return@withContext Result.failure(
                IllegalStateException("PDF buluta yüklenemedi (${e.localizedMessage ?: "yetki/bağlantı hatası"}). Storage kurallarını kontrol et.")
            )
        }

        val sizeLabel = PdfLibraryManager.formatFileSize(file.length())
        val pagesLabel = if (pdfDoc.pageCount > 0) "${pdfDoc.pageCount} sayfa" else "PDF"
        val now = System.currentTimeMillis()
        val item = CommunityItem(
            id = itemId,
            type = CommunityItemType.PDF,
            title = title,
            subject = subject.trim().ifBlank { "Genel" }.take(40),
            topic = topic.trim().take(60),
            previewText = "$pagesLabel • $sizeLabel • İndir ve PDF Stüdyo'da çalış".take(180),
            contentOrHtml = "",
            authorUid = user.uid,
            authorName = currentAuthorName(appCtx),
            createdAtMillis = now,
            updatedAtMillis = now,
            contentHash = fp,
            storageDownloadUrl = downloadUrl,
            storagePath = storagePath,
            pageCount = pdfDoc.pageCount,
            fileSizeBytes = file.length()
        )
        publishItemInternal(appCtx, item)
    }

    private suspend fun publishItemInternal(appCtx: Context, item: CommunityItem): Result<CommunityItem> {
        val db = GoogleServicesHelper.getFirebaseFirestore(appCtx)
        val user = GoogleServicesHelper.getCurrentUser(context = appCtx)?.takeUnless { it.isAnonymous }
        if (db != null && user != null) {
            try {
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
                    "updatedAtMillis" to item.updatedAtMillis,
                    "contentHash" to item.contentHash,
                    "storageDownloadUrl" to item.storageDownloadUrl,
                    "storagePath" to item.storagePath,
                    "pageCount" to item.pageCount,
                    "fileSizeBytes" to item.fileSizeBytes,
                    "cardCount" to item.cardCount
                )
                db.collection(COLLECTION).document(item.id).set(payload).await()
            } catch (e: Throwable) {
                Log.w(TAG, "Cloud publish failed: ${e.message}")
                return Result.failure(IllegalStateException("Keşfet'e yayınlanamadı: ${e.localizedMessage ?: "bağlantı/yetki hatası"}"))
            }
        }
        val nextList = listOf(item) + _items.value.filterNot { it.id == item.id }
        _items.value = nextList
        persistCache(appCtx, nextList)
        return Result.success(item)
    }

    /**
     * Allows the original author to edit their own published Keşfet post (title, subject, topic, preview/content).
     */
    suspend fun updateOwnItem(
        context: Context,
        itemId: String,
        newTitle: String,
        newSubject: String,
        newTopic: String,
        newPreviewText: String,
        newContentOrHtml: String? = null
    ): Result<CommunityItem> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        ensureLoaded(appCtx)
        val actorUid = currentActorUid(appCtx)
        val existing = _items.value.firstOrNull { it.id == itemId }
            ?: return@withContext Result.failure(IllegalStateException("Paylaşım bulunamadı."))
        if (existing.authorUid != actorUid) {
            return@withContext Result.failure(SecurityException("Sadece kendi paylaşımlarını düzenleyebilirsin."))
        }
        val cleanTitle = newTitle.trim().take(80)
        if (cleanTitle.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Başlık boş olamaz."))
        }
        val cleanSubject = newSubject.trim().ifBlank { "Genel" }.take(40)
        val cleanTopic = newTopic.trim().take(60)
        val finalContent = if (existing.type == CommunityItemType.NOTE && newContentOrHtml != null) {
            newContentOrHtml.trim().take(18_000)
        } else {
            existing.contentOrHtml
        }
        if (existing.type == CommunityItemType.NOTE && finalContent.length < 15) {
            return@withContext Result.failure(IllegalArgumentException("Not içeriği en az 15 karakter olmalı."))
        }
        val cleanPreview = newPreviewText.trim()
            .ifBlank {
                if (existing.type == CommunityItemType.NOTE) finalContent.replace(Regex("""\s+"""), " ").take(180)
                else existing.previewText
            }
            .take(180)
        val now = System.currentTimeMillis()
        val nextHash = if (existing.type == CommunityItemType.NOTE) {
            CommunityOriginalityGuard.computeFingerprint(finalContent)
        } else existing.contentHash

        val updated = existing.copy(
            title = cleanTitle,
            subject = cleanSubject,
            topic = cleanTopic,
            previewText = cleanPreview,
            contentOrHtml = finalContent,
            updatedAtMillis = now,
            contentHash = nextHash
        )

        val db = GoogleServicesHelper.getFirebaseFirestore(appCtx)
        val user = GoogleServicesHelper.getCurrentUser(context = appCtx)?.takeUnless { it.isAnonymous }
        if (db != null && user != null) {
            try {
                db.collection(COLLECTION).document(itemId).update(
                    mapOf(
                        "title" to updated.title,
                        "subject" to updated.subject,
                        "topic" to updated.topic,
                        "previewText" to updated.previewText,
                        "contentOrHtml" to updated.contentOrHtml,
                        "contentHash" to updated.contentHash,
                        "updatedAtMillis" to updated.updatedAtMillis
                    )
                ).await()
            } catch (e: Throwable) {
                Log.w(TAG, "Cloud update failed: ${e.message}")
                return@withContext Result.failure(IllegalStateException("Düzenleme buluta kaydedilemedi: ${e.localizedMessage ?: "hata"}"))
            }
        }

        val nextList = _items.value.map { if (it.id == itemId) updated else it }
        _items.value = nextList
        persistCache(appCtx, nextList)
        Result.success(updated)
    }

    /**
     * Permanently deletes the author's own published item from Firestore, Firebase Storage (if PDF), and local cache.
     */
    suspend fun deleteOwnItem(context: Context, itemId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        ensureLoaded(appCtx)
        val actorUid = currentActorUid(appCtx)
        val existing = _items.value.firstOrNull { it.id == itemId }
            ?: return@withContext Result.failure(IllegalStateException("Paylaşım bulunamadı."))
        if (existing.authorUid != actorUid) {
            return@withContext Result.failure(SecurityException("Sadece kendi paylaşımlarını silebilirsin."))
        }

        val db = GoogleServicesHelper.getFirebaseFirestore(appCtx)
        val user = GoogleServicesHelper.getCurrentUser(context = appCtx)?.takeUnless { it.isAnonymous }
        if (db != null && user != null) {
            try {
                db.collection(COLLECTION).document(itemId).delete().await()
            } catch (e: Throwable) {
                Log.w(TAG, "Cloud delete failed: ${e.message}")
                return@withContext Result.failure(IllegalStateException("Paylaşım silinemedi: ${e.localizedMessage ?: "bağlantı/yetki hatası"}"))
            }
            if (existing.storagePath.isNotBlank()) {
                runCatching {
                    val storage = GoogleServicesHelper.getFirebaseStorage(context = appCtx, bucket = STORAGE_BUCKET)
                        ?: GoogleServicesHelper.getFirebaseStorage(context = appCtx)
                    storage?.reference?.child(existing.storagePath)?.delete()?.await()
                }
            }
        }

        val nextList = _items.value.filterNot { it.id == itemId }
        _items.value = nextList
        persistCache(appCtx, nextList)
        Result.success(Unit)
    }

    /**
     * Awards 1 unique star to [itemId] (blocks self-star and duplicate stars).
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
        persistCache(appCtx, nextList)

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
        Result.success("Yıldızlandı! Üreticiye puan, AI token ve dondurma hakkı ilerlemesi eklendi ⭐")
    }

    /**
     * Copies (forks) a public Note, PDF, Flashcard Deck, or Simulation into the student's Studio,
     * AND records its fork provenance so it can NEVER be re-published as the forker's own work!
     */
    suspend fun forkItemToMyStudio(context: Context, item: CommunityItem): Result<String> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        ensureLoaded(appCtx)
        val msg = when (item.type) {
            CommunityItemType.NOTE -> {
                val db = SharkMentorDatabase.getDatabase(appCtx)
                val now = System.currentTimeMillis()
                val newId = "community_fork_note_${UUID.randomUUID().toString().take(10)}"
                val content = "${item.contentOrHtml}\n\n— Kaynak: ${item.authorName} ${CommunityOriginalityGuard.FORK_FOOTER_MARKER}"
                db.noteDao().upsertNote(
                    NoteEntity(
                        id = newId,
                        title = "${item.title} ${CommunityOriginalityGuard.FORK_TITLE_TAG}",
                        content = content,
                        colorHex = "#F8FAFC",
                        isPinned = false,
                        createdAt = now,
                        updatedAt = now,
                        isSynced = false
                    )
                )
                recordForkedProvenance(appCtx, newId, item.contentHash.ifBlank { CommunityOriginalityGuard.computeFingerprint(item.contentOrHtml) })
                "Not Stüdyona kopyalandı! (Notlar sekmesinde bulabilirsin)"
            }

            CommunityItemType.SIMULATION -> {
                val newSimId = "${CommunityOriginalityGuard.FORK_SIM_PREFIX}${UUID.randomUUID().toString().take(10)}"
                val sim = InteractiveSimulation(
                    id = newSimId,
                    title = "${item.title} ${CommunityOriginalityGuard.FORK_TITLE_TAG}",
                    subject = item.subject,
                    description = item.previewText,
                    htmlContent = item.contentOrHtml,
                    createdAtMillis = System.currentTimeMillis(),
                    isBuiltIn = false,
                    isCloudSynced = false
                )
                SimulationLabEngine.saveSimulationToNotes(appCtx, sim)
                recordForkedProvenance(appCtx, newSimId, item.contentHash.ifBlank { CommunityOriginalityGuard.computeFingerprint(item.contentOrHtml) })
                "Simülasyon Stüdyona kaydedildi! Offline olarak da çalıştırabilirsin."
            }

            CommunityItemType.FLASHCARD_DECK -> {
                val decoded = CommunityDeckCodec.decode(item.contentOrHtml)
                if (decoded.isEmpty()) {
                    return@withContext Result.failure(IllegalStateException("Destede geçerli kart bulunamadı."))
                }
                val newDeckId = "${CommunityOriginalityGuard.FORK_DECK_PREFIX}${UUID.randomUUID().toString().take(10)}"
                val cards = decoded.mapIndexed { idx, p ->
                    SmartFlashcard(
                        id = "${newDeckId}_c$idx",
                        sourceType = FlashcardSourceType.NOTE,
                        sourceId = item.id,
                        sourceTitle = item.title,
                        subject = p.subject.ifBlank { item.subject },
                        topic = p.topic.ifBlank { item.topic },
                        front = p.front,
                        back = p.back
                    )
                }
                val imported = SmartFlashcardManager.importExternalDeck(
                    context = appCtx,
                    deckName = "${item.title} ${CommunityOriginalityGuard.FORK_TITLE_TAG}",
                    cards = cards,
                    customDeckId = newDeckId
                )
                if (imported.isFailure) {
                    return@withContext Result.failure(imported.exceptionOrNull() ?: IllegalStateException("Deste kaydedilemedi"))
                }
                recordForkedProvenance(appCtx, newDeckId, item.contentHash.ifBlank { CommunityOriginalityGuard.computeFingerprint(item.contentOrHtml) })
                "${cards.size} kartlık deste Kartlar sekmesine eklendi!"
            }

            CommunityItemType.PDF -> {
                val url = item.storageDownloadUrl.trim()
                if (url.isBlank()) {
                    return@withContext Result.failure(IllegalStateException("PDF indirme bağlantısı bulunamadı."))
                }
                val pdfsDir = File(appCtx.filesDir, PdfBitmapConverter.PRIVATE_PDFS_DIR).apply { if (!exists()) mkdirs() }
                val destFile = File(pdfsDir, "${CommunityOriginalityGuard.FORK_PDF_PREFIX}${item.id}.pdf")
                val alreadyDownloadedLocally = destFile.exists() && destFile.length() > 1024L
                if (!alreadyDownloadedLocally) {
                    try {
                        val req = Request.Builder().url(url).build()
                        httpClient.newCall(req).execute().use { resp ->
                            if (!resp.isSuccessful) {
                                return@withContext Result.failure(IllegalStateException("PDF indirilemedi (HTTP ${resp.code})"))
                            }
                            val body = resp.body ?: return@withContext Result.failure(IllegalStateException("PDF verisi boş"))
                            destFile.outputStream().use { out -> body.byteStream().copyTo(out) }
                        }
                    } catch (e: Throwable) {
                        Log.e(TAG, "Failed downloading community PDF: ${e.message}", e)
                        return@withContext Result.failure(IllegalStateException("PDF indirilemedi: ${e.localizedMessage ?: "bağlantı hatası"}"))
                    }
                }
                val pageCount = PdfBitmapConverter.readPageCountSafely(destFile)
                val cleanTitle = "${item.title} ${CommunityOriginalityGuard.FORK_TITLE_TAG}"
                val importedDoc = PdfLibraryManager.registerOrUpdatePdf(
                    context = appCtx,
                    imported = ImportedPdfFile(
                        localFile = destFile,
                        localUri = Uri.fromFile(destFile),
                        displayName = destFile.name,
                        title = cleanTitle,
                        pageCount = if (pageCount > 0) pageCount else item.pageCount
                    ),
                    titleOverride = cleanTitle,
                    generateThumbnail = true
                )
                val fileHash = item.contentHash.ifBlank { CommunityOriginalityGuard.computeFileFingerprint(destFile) }
                recordForkedProvenance(appCtx, importedDoc.id, fileHash)
                "PDF indirildi ve PDF sekmesine eklendi!"
            }
        }

        _items.value = _items.value.map {
            if (it.id == item.id) it.copy(forkCount = it.forkCount + 1) else it
        }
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

        if (target != null) {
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
            .filter { it.authorUid == myUid }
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
            items.take(60).forEach { it ->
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
                    put("updatedAtMillis", it.updatedAtMillis)
                    put("contentHash", it.contentHash)
                    put("storageDownloadUrl", it.storageDownloadUrl)
                    put("storagePath", it.storagePath)
                    put("pageCount", it.pageCount)
                    put("fileSizeBytes", it.fileSizeBytes)
                    put("cardCount", it.cardCount)
                })
            }
            appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LOCAL_ITEMS_JSON, arr.toString())
                .apply()
        }
    }

    private fun deserializeCache(raw: String?): List<CommunityItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val starsArr = o.optJSONArray("starredByUids")
                    val starSet = buildSet {
                        if (starsArr != null) {
                            for (j in 0 until starsArr.length()) {
                                val u = starsArr.optString(j).trim()
                                if (u.isNotBlank()) add(u)
                            }
                        }
                    }
                    val created = o.optLong("createdAtMillis", System.currentTimeMillis())
                    add(
                        CommunityItem(
                            id = o.optString("id"),
                            type = CommunityItemType.fromId(o.optString("type")),
                            title = o.optString("title"),
                            subject = o.optString("subject", "Genel"),
                            topic = o.optString("topic"),
                            previewText = o.optString("previewText"),
                            contentOrHtml = o.optString("contentOrHtml"),
                            authorUid = o.optString("authorUid"),
                            authorName = o.optString("authorName", "Öğrenci"),
                            starCount = o.optInt("starCount", 0),
                            forkCount = o.optInt("forkCount", 0),
                            starredByUids = starSet,
                            reportCount = o.optInt("reportCount", 0),
                            createdAtMillis = created,
                            updatedAtMillis = o.optLong("updatedAtMillis", created),
                            contentHash = o.optString("contentHash"),
                            storageDownloadUrl = o.optString("storageDownloadUrl"),
                            storagePath = o.optString("storagePath"),
                            pageCount = o.optInt("pageCount", 0),
                            fileSizeBytes = o.optLong("fileSizeBytes", 0L),
                            cardCount = o.optInt("cardCount", 0)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
