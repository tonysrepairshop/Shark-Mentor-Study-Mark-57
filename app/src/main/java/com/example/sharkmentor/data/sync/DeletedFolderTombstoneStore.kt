package com.example.sharkmentor.data.sync

import android.content.Context
import com.example.sharkmentor.core.util.GoogleServicesHelper
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.util.Locale

/**
 * Mark 88 Persistent Per-UID Tombstone Shield for Plan Folders & Topic Subject Folders.
 *
 * Prevents deleted plan folders, deleted topic subject folders, and individually deleted topics
 * from ever being resurrected by:
 * 1. Stale Firestore cache / legacy collection pulls (`PlanSyncListener`, `SyncWorker`, `TopicCloudSyncManager`),
 * 2. Race conditions between soft-delete and debounced cloud flush,
 * 3. Spurious AI `INSERT_TOPICS_BATCH` re-expansions unless the user explicitly re-adds that subject.
 *
 * Pure-JVM helpers (`normalizeSubjectKey`, `normalizeTopicKey`, `isTopicBlockedByTombstones`)
 * can be tested without Android dependencies.
 */
object DeletedFolderTombstoneStore {

    private const val PREFS_NAME = "shark_deleted_folder_tombstones_v1"
    private const val KEY_PLAN_FOLDERS_PREFIX = "deleted_plan_folders_"
    private const val KEY_TOPIC_SUBJECTS_PREFIX = "deleted_topic_subjects_json_"
    private const val KEY_TOPIC_ITEMS_PREFIX = "deleted_topic_items_json_"

    // Retain tombstones for 90 days so legacy caches or stale devices never resurrect deleted folders.
    const val TOMBSTONE_RETENTION_MS = 90L * 24L * 60L * 60L * 1000L
    private const val MAX_STORED_ITEMS = 600

    private val NON_ALNUM_TR = Regex("""[^a-z0-9çğıöşü]+""")
    private val MULTI_SPACE = Regex("""\s+""")
    private val TR_LOCALE = Locale("tr")

    private val lock = Any()

    // ── Pure-JVM Deterministic Helpers ───────────────────────────────────────

    fun normalizeSubjectKey(subject: String): String {
        return subject.trim()
            .lowercase(TR_LOCALE)
            .replace(NON_ALNUM_TR, " ")
            .replace(MULTI_SPACE, " ")
            .trim()
    }

    fun normalizeTopicKey(subject: String, topic: String): String {
        return "${normalizeSubjectKey(subject)}::${normalizeSubjectKey(topic)}"
    }

    /**
     * Returns `true` if a remote or AI-candidate topic should be blocked from resurrection
     * because either its entire subject folder or the specific `(subject, topic)` was deleted
     * at or after [candidateUpdatedAtMillis].
     */
    fun isTopicBlockedByTombstones(
        subject: String,
        topic: String,
        candidateUpdatedAtMillis: Long,
        tombstonedSubjects: Map<String, Long>,
        tombstonedTopicKeys: Map<String, Long>
    ): Boolean {
        val subjKey = normalizeSubjectKey(subject)
        val itemKey = normalizeTopicKey(subject, topic)

        val subjDeletedAt = tombstonedSubjects[subjKey]
        if (subjDeletedAt != null && (candidateUpdatedAtMillis <= 0L || subjDeletedAt >= candidateUpdatedAtMillis)) {
            return true
        }
        val itemDeletedAt = tombstonedTopicKeys[itemKey]
        if (itemDeletedAt != null && (candidateUpdatedAtMillis <= 0L || itemDeletedAt >= candidateUpdatedAtMillis)) {
            return true
        }
        return false
    }

    fun serializeTimestampMap(map: Map<String, Long>, nowMs: Long = System.currentTimeMillis()): String {
        val cutoff = nowMs - TOMBSTONE_RETENTION_MS
        val obj = JsonObject()
        map.entries
            .filter { it.key.isNotBlank() && it.value >= cutoff }
            .sortedByDescending { it.value }
            .take(MAX_STORED_ITEMS)
            .forEach { (k, v) -> obj.addProperty(k, v) }
        return obj.toString()
    }

    fun parseTimestampMap(rawJson: String?, nowMs: Long = System.currentTimeMillis()): MutableMap<String, Long> {
        val out = LinkedHashMap<String, Long>()
        if (rawJson.isNullOrBlank()) return out
        val cutoff = nowMs - TOMBSTONE_RETENTION_MS
        runCatching {
            val root = JsonParser.parseString(rawJson)
            if (!root.isJsonObject) return@runCatching
            val obj = root.asJsonObject
            for (k in obj.keySet()) {
                val ts = obj.get(k)?.takeIf { !it.isJsonNull }?.asLong ?: 0L
                if (k.isNotBlank() && ts >= cutoff) {
                    out[k] = ts
                }
            }
        }
        return out
    }

    // ── Android SharedPreferences Persistence (Per-UID Scoped) ───────────────

    private fun resolveUidScope(context: Context): String {
        val uid = runCatching {
            GoogleServicesHelper.getCurrentUser(context = context)?.uid
        }.getOrNull()
        return uid?.takeIf { it.isNotBlank() } ?: "local_default"
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun markPlanFolderDeleted(context: Context, folderId: String) {
        val cleanId = folderId.trim()
        if (cleanId.isBlank()) return
        synchronized(lock) {
            val scope = resolveUidScope(context)
            val sp = prefs(context)
            val key = "$KEY_PLAN_FOLDERS_PREFIX$scope"
            val existing = sp.getStringSet(key, emptySet())?.toMutableSet() ?: mutableSetOf()
            existing.add(cleanId)
            sp.edit().putStringSet(key, existing).apply()
        }
    }

    fun clearPlanFolderTombstone(context: Context, folderId: String) {
        val cleanId = folderId.trim()
        if (cleanId.isBlank()) return
        synchronized(lock) {
            val scope = resolveUidScope(context)
            val sp = prefs(context)
            val key = "$KEY_PLAN_FOLDERS_PREFIX$scope"
            val existing = sp.getStringSet(key, emptySet())?.toMutableSet() ?: return
            if (existing.remove(cleanId)) {
                sp.edit().putStringSet(key, existing).apply()
            }
        }
    }

    fun getDeletedPlanFolderIds(context: Context): Set<String> {
        synchronized(lock) {
            val scope = resolveUidScope(context)
            val sp = prefs(context)
            return sp.getStringSet("$KEY_PLAN_FOLDERS_PREFIX$scope", emptySet())?.toSet().orEmpty()
        }
    }

    fun isPlanFolderDeleted(context: Context, folderId: String): Boolean {
        val cleanId = folderId.trim()
        if (cleanId.isBlank()) return false
        return cleanId in getDeletedPlanFolderIds(context)
    }

    fun markTopicSubjectDeleted(context: Context, subjectName: String, deletedAtMs: Long = System.currentTimeMillis()) {
        val norm = normalizeSubjectKey(subjectName)
        if (norm.isBlank()) return
        synchronized(lock) {
            val scope = resolveUidScope(context)
            val sp = prefs(context)
            val key = "$KEY_TOPIC_SUBJECTS_PREFIX$scope"
            val map = parseTimestampMap(sp.getString(key, null), deletedAtMs)
            map[norm] = deletedAtMs
            sp.edit().putString(key, serializeTimestampMap(map, deletedAtMs)).apply()
        }
    }

    fun markTopicDeleted(
        context: Context,
        subjectName: String,
        topicName: String,
        deletedAtMs: Long = System.currentTimeMillis()
    ) {
        val itemKey = normalizeTopicKey(subjectName, topicName)
        if (itemKey == "::") return
        synchronized(lock) {
            val scope = resolveUidScope(context)
            val sp = prefs(context)
            val key = "$KEY_TOPIC_ITEMS_PREFIX$scope"
            val map = parseTimestampMap(sp.getString(key, null), deletedAtMs)
            map[itemKey] = deletedAtMs
            sp.edit().putString(key, serializeTimestampMap(map, deletedAtMs)).apply()
        }
    }

    /**
     * Clears tombstone for [subjectName] (and optional [topicName]) ONLY when the student
     * explicitly re-adds that subject/topic manually or explicitly requests it.
     */
    fun clearTopicAndSubjectTombstone(context: Context, subjectName: String, topicName: String? = null) {
        val normSubj = normalizeSubjectKey(subjectName)
        val itemKey = if (!topicName.isNullOrBlank()) normalizeTopicKey(subjectName, topicName) else null
        synchronized(lock) {
            val scope = resolveUidScope(context)
            val sp = prefs(context)
            val now = System.currentTimeMillis()
            if (normSubj.isNotBlank()) {
                val subjKey = "$KEY_TOPIC_SUBJECTS_PREFIX$scope"
                val subjMap = parseTimestampMap(sp.getString(subjKey, null), now)
                if (subjMap.remove(normSubj) != null) {
                    sp.edit().putString(subjKey, serializeTimestampMap(subjMap, now)).apply()
                }
            }
            if (itemKey != null && itemKey != "::") {
                val tKey = "$KEY_TOPIC_ITEMS_PREFIX$scope"
                val tMap = parseTimestampMap(sp.getString(tKey, null), now)
                if (tMap.remove(itemKey) != null) {
                    sp.edit().putString(tKey, serializeTimestampMap(tMap, now)).apply()
                }
            }
        }
    }

    fun getDeletedTopicSubjects(context: Context): Map<String, Long> {
        synchronized(lock) {
            val scope = resolveUidScope(context)
            val sp = prefs(context)
            return parseTimestampMap(sp.getString("$KEY_TOPIC_SUBJECTS_PREFIX$scope", null))
        }
    }

    fun getDeletedTopicKeys(context: Context): Map<String, Long> {
        synchronized(lock) {
            val scope = resolveUidScope(context)
            val sp = prefs(context)
            return parseTimestampMap(sp.getString("$KEY_TOPIC_ITEMS_PREFIX$scope", null))
        }
    }
}
