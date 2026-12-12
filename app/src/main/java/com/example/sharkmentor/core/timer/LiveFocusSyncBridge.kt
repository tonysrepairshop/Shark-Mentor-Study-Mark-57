package com.example.sharkmentor.core.timer

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.sharkmentor.core.service.FocusTimerService
import com.example.sharkmentor.core.util.GoogleServicesHelper
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import java.util.Locale

/**
 * Real-time two-way live focus timer bridge between SharkMentor Study and SharkGame.
 *
 * Syncs via Firestore document: `students/{uid}/meta/active_focus_v1`
 *
 * Schema (shared with SharkGame `src/sync/firebaseService.ts` -> `LiveFocusSyncDoc`):
 * - `isRunning`: Boolean
 * - `isPaused`: Boolean
 * - `source`: `"study"` | `"sharkgame"`
 * - `subject`: String (e.g. `"Matematik"`, `"Biyoloji"`, `"Genel Odak"`)
 * - `branch`: String (`"biology" | "math" | "physics" | "chemistry" | "history" | "civic"`)
 * - `timerMode`: String (`"POMODORO" | "BLOCK_90" | "STOPWATCH"`)
 * - `targetMinutes`: Int
 * - `elapsedSeconds`: Long
 * - `startedAtMs`: Long
 * - `updatedAtMs`: Long
 */
data class LiveFocusSyncPayload(
    val isRunning: Boolean,
    val isPaused: Boolean,
    val source: String,
    val subject: String,
    val branch: String,
    val timerMode: String,
    val targetMinutes: Int,
    val elapsedSeconds: Long,
    val startedAtMs: Long,
    val updatedAtMs: Long,
)

object LiveFocusSyncBridge {

    private const val TAG = "LiveFocusSyncBridge"
    const val META_DOC_ID = "active_focus_v1"
    const val SOURCE_STUDY = "study"
    const val SOURCE_SHARKGAME = "sharkgame"
    /** Temporary full block while SharkGame is in test phase. */
    const val SHARKGAME_SYNC_BLOCKED: Boolean = true
    const val STALE_THRESHOLD_MS = 6L * 60L * 60L * 1_000L
    const val CLOCK_SKEW_TOLERANCE_MS = 3_000L

    @Volatile
    private var activeUid: String? = null

    @Volatile
    private var listenerRegistration: ListenerRegistration? = null

    @Volatile
    private var isAppInForeground: Boolean = false

    @Volatile
    private var lastPublishedUpdatedAtMs: Long = 0L

    @Volatile
    private var lastHandledRemoteUpdatedAtMs: Long = 0L

    @Volatile
    private var latestRemotePayload: LiveFocusSyncPayload? = null

    @Volatile
    private var pendingForegroundPromotion: Boolean = false

    // ── Pure Protocol Helpers (unit-testable without Firebase/Android) ────────

    internal fun foldTurkishAscii(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input.trim()) {
            when (ch) {
                'İ', 'I', 'ı' -> sb.append('i')
                'Ğ', 'ğ' -> sb.append('g')
                'Ü', 'ü' -> sb.append('u')
                'Ş', 'ş' -> sb.append('s')
                'Ö', 'ö' -> sb.append('o')
                'Ç', 'ç' -> sb.append('c')
                else -> sb.append(ch.lowercaseChar())
            }
        }
        return sb.toString()
    }

    /**
     * Maps a Turkish/English subject name to SharkGame's `BranchId`
     * (matches `SharkGame/src/sync/subjectMapper.ts`).
     */
    fun mapSubjectToBranch(rawSubject: String): String {
        val folded = foldTurkishAscii(rawSubject)
        if (folded.isBlank()) return "civic"

        val rules: List<Pair<List<String>, String>> = listOf(
            listOf("biyoloji", "biology", "biyo") to "biology",
            listOf("geometri", "geometry", "geo") to "math",
            listOf("matematik", "mathematics", "math", "mat") to "math",
            listOf("fizik", "physics", "fiz") to "physics",
            listOf("kimya", "chemistry", "kim") to "chemistry",
            listOf("fen bilimleri", "fen") to "chemistry",
            listOf("cografya", "geography", "cog") to "history",
            listOf("felsefe", "philosophy", "fel") to "history",
            listOf("din kulturu", "din") to "history",
            listOf("tarih", "inkilap", "history") to "history",
            listOf("sosyal bilimler", "sosyal") to "history",
            listOf("paragraf", "edebiyat", "literature", "turkce", "turkish") to "civic",
            listOf("genel odak", "odak", "genel", "focus") to "civic",
        )

        for ((keywords, branch) in rules) {
            if (keywords.any { it == folded }) return branch
        }
        for ((keywords, branch) in rules) {
            if (keywords.any { it.length >= 3 && folded.contains(it) }) return branch
        }
        return "civic"
    }

    fun mapTimerModeToWire(mode: TimerMode): String = when (mode) {
        TimerMode.STOPWATCH -> "STOPWATCH"
        TimerMode.BLOCK_90 -> "BLOCK_90"
        TimerMode.POMODORO, TimerMode.BREAK -> "POMODORO"
    }

    fun parseWireTimerMode(rawMode: String?): TimerMode {
        return when (rawMode?.trim()?.uppercase(Locale.ROOT)) {
            "STOPWATCH" -> TimerMode.STOPWATCH
            "BLOCK_90", "DEEP_WORK" -> TimerMode.BLOCK_90
            else -> TimerMode.POMODORO
        }
    }

    fun isSnapshotStale(updatedAtMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (updatedAtMs <= 0L) return true
        return (nowMs - updatedAtMs) > STALE_THRESHOLD_MS
    }

    fun computeLiveElapsedMillis(
        elapsedSeconds: Long,
        updatedAtMs: Long,
        isPaused: Boolean,
        nowMs: Long = System.currentTimeMillis(),
    ): Long {
        val baseMs = elapsedSeconds.coerceAtLeast(0L) * 1_000L
        if (isPaused) return baseMs
        val deltaMs = (nowMs - updatedAtMs).coerceIn(0L, STALE_THRESHOLD_MS)
        return baseMs + deltaMs
    }

    fun buildPayloadMap(payload: LiveFocusSyncPayload): Map<String, Any> = hashMapOf(
        "isRunning" to payload.isRunning,
        "isPaused" to payload.isPaused,
        "source" to payload.source,
        "subject" to payload.subject,
        "branch" to payload.branch,
        "timerMode" to payload.timerMode,
        "targetMinutes" to payload.targetMinutes,
        "elapsedSeconds" to payload.elapsedSeconds,
        "startedAtMs" to payload.startedAtMs,
        "updatedAtMs" to payload.updatedAtMs,
    )

    fun parsePayloadMap(data: Map<String, Any?>): LiveFocusSyncPayload? {
        if (data.isEmpty()) return null
        val isRunning = data["isRunning"] as? Boolean ?: false
        val isPaused = data["isPaused"] as? Boolean ?: false
        val source = (data["source"] as? String)?.trim()?.lowercase(Locale.ROOT)
            ?.takeIf { it.isNotEmpty() } ?: SOURCE_SHARKGAME
        val subject = (data["subject"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: "Genel Odak"
        val branch = (data["branch"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
            ?: mapSubjectToBranch(subject)
        val timerMode = (data["timerMode"] as? String)?.trim()?.uppercase(Locale.ROOT)
            ?.takeIf { it.isNotEmpty() } ?: "POMODORO"
        val targetMinutes = ((data["targetMinutes"] as? Number)?.toInt() ?: 25).coerceAtLeast(0)
        val elapsedSeconds = ((data["elapsedSeconds"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
        val updatedAtMs = (data["updatedAtMs"] as? Number)?.toLong() ?: 0L
        val startedAtMs = (data["startedAtMs"] as? Number)?.toLong()
            ?: (updatedAtMs - elapsedSeconds * 1_000L).coerceAtLeast(0L)

        return LiveFocusSyncPayload(
            isRunning = isRunning,
            isPaused = isPaused,
            source = source,
            subject = subject,
            branch = branch,
            timerMode = timerMode,
            targetMinutes = targetMinutes,
            elapsedSeconds = elapsedSeconds,
            startedAtMs = startedAtMs,
            updatedAtMs = updatedAtMs,
        )
    }

    // ── Lifecycle & Listener Management ──────────────────────────────────────

    @Synchronized
    fun start(context: Context) {
        if (SHARKGAME_SYNC_BLOCKED) return
        val appCtx = context.applicationContext
        val auth = GoogleServicesHelper.getFirebaseAuth(appCtx)
        val uid = GoogleServicesHelper.getCurrentUser(auth, appCtx)?.uid
        if (uid.isNullOrBlank() || uid == "local_student" || uid == "student_default") {
            return
        }
        val db = GoogleServicesHelper.getFirebaseFirestore(appCtx) ?: return
        if (activeUid == uid && listenerRegistration != null) {
            return
        }

        stop()
        activeUid = uid
        lastHandledRemoteUpdatedAtMs = 0L

        runCatching {
            val docRef = db.collection("students")
                .document(uid)
                .collection("meta")
                .document(META_DOC_ID)

            listenerRegistration = docRef.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "active_focus_v1 listen error: ${error.message}")
                    return@addSnapshotListener
                }
                if (snapshot == null || !snapshot.exists()) return@addSnapshotListener
                val rawData = snapshot.data ?: return@addSnapshotListener
                val payload = parsePayloadMap(rawData) ?: return@addSnapshotListener
                handleIncomingRemotePayload(appCtx, payload)
            }
            Log.d(TAG, "Subscribed to students/$uid/meta/$META_DOC_ID")
        }.onFailure { err ->
            Log.w(TAG, "Failed to attach active_focus_v1 listener: ${err.message}")
        }
    }

    @Synchronized
    fun stop() {
        runCatching { listenerRegistration?.remove() }
        listenerRegistration = null
        activeUid = null
        latestRemotePayload = null
        pendingForegroundPromotion = false
        lastHandledRemoteUpdatedAtMs = 0L
    }

    fun onAppForegrounded(context: Context) {
        if (SHARKGAME_SYNC_BLOCKED) return
        isAppInForeground = true
        val appCtx = context.applicationContext
        // Ensure listener is attached whenever user returns to Study while signed in
        start(appCtx)

        val pending = latestRemotePayload
        if (pendingForegroundPromotion && pending != null && pending.isRunning) {
            if (!isSnapshotStale(pending.updatedAtMs)) {
                pendingForegroundPromotion = false
                applyRemotePayloadToService(appCtx, pending)
            } else {
                pendingForegroundPromotion = false
                latestRemotePayload = null
            }
        }
    }

    fun onAppBackgrounded() {
        isAppInForeground = false
    }

    // ── Outbound Publish (Study -> Firestore -> SharkGame) ───────────────────

    fun publishFromStudy(
        context: Context,
        isRunning: Boolean,
        isPaused: Boolean,
        mode: TimerMode,
        targetMinutes: Int,
        elapsedMillis: Long,
        subject: String,
    ) {
        if (SHARKGAME_SYNC_BLOCKED) return
        if (mode == TimerMode.BREAK && isRunning) return
        val appCtx = context.applicationContext
        val auth = GoogleServicesHelper.getFirebaseAuth(appCtx)
        val uid = GoogleServicesHelper.getCurrentUser(auth, appCtx)?.uid
        if (uid.isNullOrBlank() || uid == "local_student" || uid == "student_default") return
        val db = GoogleServicesHelper.getFirebaseFirestore(appCtx) ?: return

        val nowMs = System.currentTimeMillis()
        val elapsedSec = (elapsedMillis / 1_000L).coerceAtLeast(0L)
        val cleanSubject = subject.trim().ifBlank { "Genel Odak" }
        val resolvedTargetMin = when (mode) {
            TimerMode.STOPWATCH -> 0
            TimerMode.BLOCK_90 -> 90
            TimerMode.POMODORO -> targetMinutes.coerceIn(1, 300)
            TimerMode.BREAK -> 0
        }

        val payload = LiveFocusSyncPayload(
            isRunning = isRunning,
            isPaused = isPaused,
            source = SOURCE_STUDY,
            subject = cleanSubject,
            branch = mapSubjectToBranch(cleanSubject),
            timerMode = mapTimerModeToWire(mode),
            targetMinutes = resolvedTargetMin,
            elapsedSeconds = elapsedSec,
            startedAtMs = (nowMs - elapsedSec * 1_000L).coerceAtLeast(0L),
            updatedAtMs = nowMs,
        )
        lastPublishedUpdatedAtMs = nowMs

        runCatching {
            db.collection("students")
                .document(uid)
                .collection("meta")
                .document(META_DOC_ID)
                .set(buildPayloadMap(payload), SetOptions.merge())
                .addOnFailureListener { e ->
                    Log.w(TAG, "Failed to publish active_focus_v1: ${e.message}")
                }
        }.onFailure { err ->
            Log.w(TAG, "publishFromStudy error: ${err.message}")
        }
    }

    // ── Inbound Sync (SharkGame -> Firestore -> Study) ───────────────────────

    private fun handleIncomingRemotePayload(appCtx: Context, payload: LiveFocusSyncPayload) {
        if (payload.source != SOURCE_SHARKGAME) return
        val nowMs = System.currentTimeMillis()
        if (isSnapshotStale(payload.updatedAtMs, nowMs)) return
        if (payload.updatedAtMs <= lastHandledRemoteUpdatedAtMs) return
        lastHandledRemoteUpdatedAtMs = payload.updatedAtMs

        if (payload.isRunning) {
            latestRemotePayload = payload
            applyRemotePayloadToService(appCtx, payload)
        } else {
            pendingForegroundPromotion = false
            latestRemotePayload = null
            applyRemoteStopToService(appCtx, payload)
        }
    }

    private fun applyRemotePayloadToService(appCtx: Context, payload: LiveFocusSyncPayload) {
        val nowMs = System.currentTimeMillis()
        val currentState = FocusTimerService.timerStateFlow.value
        val mode = parseWireTimerMode(payload.timerMode)
        val targetMin = when (mode) {
            TimerMode.STOPWATCH -> 0
            TimerMode.BLOCK_90 -> 90
            TimerMode.POMODORO -> payload.targetMinutes.coerceIn(1, 300)
            TimerMode.BREAK -> 0
        }
        val elapsedMs = computeLiveElapsedMillis(
            elapsedSeconds = payload.elapsedSeconds,
            updatedAtMs = payload.updatedAtMs,
            isPaused = payload.isPaused,
            nowMs = nowMs,
        )

        // If a local Study-originated session is already active, only mirror pause/resume
        // if the remote SharkGame update is strictly newer than our last Study publish.
        if (currentState.timerPhase != TimerPhase.IDLE && !FocusTimerService.isRemoteMirroredSession) {
            if (payload.updatedAtMs + CLOCK_SKEW_TOLERANCE_MS <= lastPublishedUpdatedAtMs) return
        }

        val syncIntent = Intent(appCtx, FocusTimerService::class.java).apply {
            action = FocusTimerService.ACTION_REMOTE_SYNC
            putExtra(FocusTimerService.EXTRA_MODE, mode.name)
            putExtra(FocusTimerService.EXTRA_POMODORO_MINUTES, targetMin)
            putExtra(FocusTimerService.EXTRA_SUBJECT, payload.subject)
            putExtra(FocusTimerService.EXTRA_REMOTE_ELAPSED_MS, elapsedMs)
            putExtra(FocusTimerService.EXTRA_REMOTE_PAUSED, payload.isPaused)
        }

        if (FocusTimerService.isServiceRunning) {
            runCatching {
                appCtx.startService(syncIntent)
            }.onFailure { err ->
                Log.w(TAG, "startService(ACTION_REMOTE_SYNC) failed: ${err.message}")
                FocusTimerService.applyRemoteStateInMemory(
                    mode = mode,
                    targetMinutes = targetMin,
                    subject = payload.subject,
                    elapsedMillis = elapsedMs,
                    isPaused = payload.isPaused,
                )
            }
            return
        }

        if (isAppInForeground) {
            val startedOk = runCatching {
                appCtx.startForegroundService(syncIntent)
                true
            }.onFailure { err ->
                Log.w(TAG, "startForegroundService(ACTION_REMOTE_SYNC) deferred: ${err.message}")
            }.getOrDefault(false)

            if (!startedOk) {
                FocusTimerService.applyRemoteStateInMemory(
                    mode = mode,
                    targetMinutes = targetMin,
                    subject = payload.subject,
                    elapsedMillis = elapsedMs,
                    isPaused = payload.isPaused,
                )
                pendingForegroundPromotion = true
            }
        } else {
            // Android 12+ blocks startForegroundService from background; keep in-memory state synced
            // and promote automatically the moment Study returns to foreground.
            FocusTimerService.applyRemoteStateInMemory(
                mode = mode,
                targetMinutes = targetMin,
                subject = payload.subject,
                elapsedMillis = elapsedMs,
                isPaused = payload.isPaused,
            )
            pendingForegroundPromotion = true
        }
    }

    private fun applyRemoteStopToService(appCtx: Context, payload: LiveFocusSyncPayload) {
        val currentState = FocusTimerService.timerStateFlow.value
        if (currentState.timerPhase == TimerPhase.IDLE) {
            FocusTimerService.clearRemoteStateInMemory()
            return
        }

        // Only stop a Study-originated session if SharkGame's stop is newer than Study's start/publish
        if (!FocusTimerService.isRemoteMirroredSession && payload.updatedAtMs + CLOCK_SKEW_TOLERANCE_MS <= lastPublishedUpdatedAtMs) {
            return
        }

        if (FocusTimerService.isServiceRunning) {
            val stopIntent = Intent(appCtx, FocusTimerService::class.java).apply {
                action = FocusTimerService.ACTION_REMOTE_SYNC_STOP
            }
            runCatching {
                appCtx.startService(stopIntent)
            }.onFailure { err ->
                Log.w(TAG, "startService(ACTION_REMOTE_SYNC_STOP) failed: ${err.message}")
                FocusTimerService.clearRemoteStateInMemory()
            }
        } else {
            FocusTimerService.clearRemoteStateInMemory()
        }
    }
}
