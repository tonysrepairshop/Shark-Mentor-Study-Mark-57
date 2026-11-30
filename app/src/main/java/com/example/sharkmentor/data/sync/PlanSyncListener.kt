package com.example.sharkmentor.data.sync

import android.util.Log
import com.example.sharkmentor.core.util.GoogleServicesHelper
import com.example.sharkmentor.data.local.dao.PlanDao
import com.example.sharkmentor.data.local.entity.PlanEntity
import com.example.sharkmentor.data.local.entity.PlanFolderEntity
import com.google.firebase.firestore.FirebaseFirestoreException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Mark 86 Quota-Safe Plan Synchronizer:
 * Replaces two always-open real-time snapshot listeners (`plan_folders` + `plans`, up to 190 docs)
 * with a bounded one-shot `.get()` pull protected by a 15-minute per-UID cooldown
 * (automatically bypassed when local Room has 0 folders or when `force = true`).
 *
 * Public contract (`start()`, `stop()`, `onNewFolderArrived`) is 100% preserved for [PlanViewModel].
 */
class PlanSyncListener(
    private val planDao: PlanDao,
    private val pendingDeletionDao: com.example.sharkmentor.data.local.dao.PendingDeletionDao? = null,
    private val appContext: android.content.Context? = null
) {
    companion object {
        const val PULL_COOLDOWN_MS = 15L * 60L * 1000L
        const val FOLDERS_QUERY_LIMIT = 40L
        const val TASKS_QUERY_LIMIT = 150L

        private val lastPullAtByUid = ConcurrentHashMap<String, Long>()

        fun clearCooldownForLogout() {
            lastPullAtByUid.clear()
        }
    }

    private val TAG = "PlanSyncListener"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val pullInFlight = AtomicBoolean(false)
    private var pullJob: Job? = null

    /**
     * Emits the folder ID every time a folder document arrives from Firestore.
     * Collectors can auto-select the folder when the UI has nothing selected.
     */
    private val _onNewFolderArrived = MutableSharedFlow<String>(
        replay = 0,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val onNewFolderArrived: SharedFlow<String> = _onNewFolderArrived.asSharedFlow()

    // -------------------------------------------------------------------------

    fun start(force: Boolean = false) {
        if (com.google.firebase.auth.FirebaseAuth.getInstance().currentUser == null) {
            Log.w(TAG, "FirebaseAuth currentUser is null - skipping plan sync pull (offline mode).")
            return
        }
        val uid = GoogleServicesHelper.getCurrentUser()?.uid
        if (uid.isNullOrBlank()) {
            Log.w(TAG, "User not logged in - skipping plan sync pull.")
            return
        }

        val firestore = GoogleServicesHelper.getFirebaseFirestore()
        if (firestore == null) {
            Log.w(TAG, "Firestore unavailable - skipping plan sync pull.")
            return
        }

        if (!pullInFlight.compareAndSet(false, true)) {
            Log.d(TAG, "Plan sync pull already in flight for uid=$uid; skipping duplicate call.")
            return
        }

        pullJob?.cancel()
        pullJob = scope.launch {
            try {
                val hasLocalFolders = runCatching {
                    planDao.getAllFoldersSync().isNotEmpty()
                }.getOrDefault(false)
                val now = System.currentTimeMillis()
                val lastPull = lastPullAtByUid[uid] ?: 0L
                if (!force && hasLocalFolders && (now - lastPull) < PULL_COOLDOWN_MS) {
                    Log.d(
                        TAG,
                        "Plan sync cooldown active (${(now - lastPull) / 1000}s / ${PULL_COOLDOWN_MS / 1000}s); 0 Firestore reads."
                    )
                    return@launch
                }

                lastPullAtByUid[uid] = now

                val pendingTombstones = runCatching {
                    pendingDeletionDao?.getAllPendingDeletions()?.map { it.entityId }?.toSet().orEmpty()
                }.getOrDefault(emptySet())
                val persistentTombstones = runCatching {
                    appContext?.let { DeletedFolderTombstoneStore.getDeletedPlanFolderIds(it) }.orEmpty()
                }.getOrDefault(emptySet())
                val tombstones = pendingTombstones + persistentTombstones

                // 1. Bounded one-shot fetch for plan_folders
                val folderSnap = try {
                    firestore.collection("users")
                        .document(uid)
                        .collection("plan_folders")
                        .limit(FOLDERS_QUERY_LIMIT)
                        .get()
                        .await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        Log.w(TAG, "plan_folders permission denied; skipping pull.")
                        return@launch
                    }
                    Log.w(TAG, "plan_folders pull failed (fallback to Room): ${e.message}")
                    null
                } catch (e: Exception) {
                    Log.w(TAG, "plan_folders pull failed (fallback to Room): ${e.message}")
                    null
                }

                if (folderSnap != null && !folderSnap.isEmpty) {
                    val folders = folderSnap.documents.mapNotNull { doc ->
                        try {
                            PlanFolderEntity(
                                id = doc.id,
                                title = doc.getString("title") ?: "Koç Çalışma Programı",
                                createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
                                endTimestamp = doc.getLong("endTimestamp")
                                    ?: (System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000),
                                isArchived = doc.getBoolean("isArchived") ?: false,
                                source = doc.getString("source") ?: "COACH_ASSIGNED"
                            )
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to parse folder ${doc.id}: ${e.message}")
                            null
                        }
                    }

                    val safeFolders = folders.filterNot { it.id in tombstones }
                    safeFolders.forEach { folder ->
                        planDao.insertFolder(folder)
                        _onNewFolderArrived.tryEmit(folder.id)
                    }
                    Log.d(TAG, "Pulled ${safeFolders.size} plan folders into Room (skipped ${folders.size - safeFolders.size} tombstoned).")
                }

                // 2. Bounded one-shot fetch for plans
                val taskSnap = try {
                    firestore.collection("users")
                        .document(uid)
                        .collection("plans")
                        .limit(TASKS_QUERY_LIMIT)
                        .get()
                        .await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        Log.w(TAG, "plans permission denied; skipping pull.")
                        return@launch
                    }
                    Log.w(TAG, "plans pull failed (fallback to Room): ${e.message}")
                    null
                } catch (e: Exception) {
                    Log.w(TAG, "plans pull failed (fallback to Room): ${e.message}")
                    null
                }

                if (taskSnap != null && !taskSnap.isEmpty) {
                    val tasks = mutableListOf<PlanEntity>()
                    var droppedOrphanCount = 0

                    taskSnap.documents.forEach { doc ->
                        try {
                            val rawFolderId = doc.getString("folderId") ?: ""

                            // GUARD: Never insert a task with a blank folderId.
                            if (rawFolderId.isBlank() || rawFolderId == "default_folder") {
                                droppedOrphanCount++
                                Log.w(TAG, "Dropped orphan task ${doc.id}: folderId='$rawFolderId'")
                                return@forEach
                            }

                            tasks.add(
                                PlanEntity(
                                    id = doc.id,
                                    folderId = rawFolderId,
                                    title = doc.getString("title")
                                        ?: doc.getString("topic") ?: "Görev",
                                    subject = doc.getString("subject") ?: "Ders",
                                    topic = doc.getString("topic") ?: "",
                                    dayOfWeek = (doc.getLong("dayOfWeek") ?: 1L).toInt().coerceIn(1, 7),
                                    scheduledTime = (doc.getString("scheduledTime")
                                        ?: doc.getString("timeSlot")).orEmpty().ifBlank { "Esnek • 90 dk" },
                                    targetQuestions = (doc.getLong("targetQuestions") ?: 30L)
                                        .toInt().let { if (it > 0) it else 30 },
                                    isCompleted = doc.getBoolean("isCompleted")
                                        ?: doc.getBoolean("completed") ?: false,
                                    orderIndex = (doc.getLong("orderIndex") ?: 0L).toInt(),
                                    createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
                                )
                            )
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to parse task ${doc.id}: ${e.message}")
                        }
                    }

                    if (droppedOrphanCount > 0) {
                        Log.w(TAG, "Dropped $droppedOrphanCount orphan task(s) with blank/default folderId.")
                    }

                    val safeTasks = tasks.filterNot { it.id in tombstones || it.folderId in tombstones }
                    if (safeTasks.isNotEmpty()) {
                        planDao.insertTasks(safeTasks)
                        Log.d(TAG, "Pulled ${safeTasks.size} plan tasks into Room (skipped ${tasks.size - safeTasks.size} tombstoned).")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "PlanSyncListener one-shot pull failed: ${e.message}", e)
            } finally {
                pullInFlight.set(false)
            }
        }
    }

    fun stop() {
        pullJob?.cancel()
        pullJob = null
        pullInFlight.set(false)
        Log.d(TAG, "PlanSyncListener stopped.")
    }
}
