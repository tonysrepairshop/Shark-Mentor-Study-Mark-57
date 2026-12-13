package com.example.sharkmentor.core.league

import com.example.sharkmentor.core.service.FocusTimerService
import com.example.sharkmentor.core.timer.TimerMode
import com.example.sharkmentor.core.timer.TimerPhase
import com.example.sharkmentor.core.timer.TimerState

/**
 * Pure-JVM deterministic time reconciliation helpers for Shark League & Chat Focus Lock.
 *
 * Prevents:
 * 1. Previous ISO week's `weeklyFocusSeconds` leaking into a new week on Monday rollover.
 * 2. Exponential double-counting when refreshing Shark League during an active live timer session.
 * 3. Stale `isStudying = true` presence flags lingering after another device crashes or loses network.
 * 4. Stale `FocusSessionManager` / `SessionManager` flags keeping Chat Focus Lock stuck after
 *    notification stop, process death, pause, or break, or showing bogus 24h fallback countdowns.
 */
object SharkLeagueTimeSyncHelper {

    const val DEFAULT_MAX_LIVE_PRESENCE_STALE_MS: Long = 4L * 60L * 60L * 1_000L // 4 hours

    data class ReconciledWeeklyFocus(
        val completedBaseSeconds: Long,
        val totalWeeklySeconds: Long,
        val remoteTotalFloorSeconds: Long
    )

    data class FocusChatLockState(
        val isLocked: Boolean,
        val formattedTime: String,
        val subjectLabel: String,
        val isCountUp: Boolean,
        val shouldClearStaleFallback: Boolean
    )

    /**
     * Returns [rawSeconds] only when the remote document belongs to [currentWeekKey].
     * If `docWeekKey` is from a prior ISO week (or a legacy doc missing `docWeekKey` whose
     * `updatedAtMillis` predates [currentWeekStartMillis]), returns `0L`.
     */
    fun resolveWeekScopedFocusSeconds(
        docWeekKey: String?,
        currentWeekKey: String,
        rawSeconds: Long,
        updatedAtMillis: Long = 0L,
        currentWeekStartMillis: Long = 0L
    ): Long {
        val safeRaw = rawSeconds.coerceAtLeast(0L)
        if (safeRaw == 0L) return 0L
        val cleanDocWeek = docWeekKey?.trim().orEmpty()
        if (cleanDocWeek.isNotBlank()) {
            return if (cleanDocWeek == currentWeekKey) safeRaw else 0L
        }
        if (updatedAtMillis > 0L && currentWeekStartMillis > 0L && updatedAtMillis < currentWeekStartMillis) {
            return 0L
        }
        return safeRaw
    }

    /**
     * Reconciles completed weekly seconds (excluding the active live timer segment) with
     * remote same-week totals WITHOUT ever double-adding [liveSegmentElapsedSeconds] onto a
     * remote `weeklyFocusSeconds` field that already included part of the active session.
     */
    fun reconcileWeeklyFocusSeconds(
        localCompletedSeconds: Long,
        cloudSessionsSeconds: Long,
        remoteCompletedSeconds: Long,
        remoteTotalWeeklySeconds: Long,
        liveSegmentElapsedSeconds: Long
    ): ReconciledWeeklyFocus {
        val safeLocal = localCompletedSeconds.coerceAtLeast(0L)
        val safeCloud = cloudSessionsSeconds.coerceAtLeast(0L)
        val safeRemoteCompleted = remoteCompletedSeconds.coerceAtLeast(0L)
        val safeRemoteTotal = remoteTotalWeeklySeconds.coerceAtLeast(0L)
        val safeLive = liveSegmentElapsedSeconds.coerceAtLeast(0L)

        val completedBase = maxOf(safeLocal, safeCloud, safeRemoteCompleted)
        val liveFromBase = completedBase + safeLive
        val total = maxOf(liveFromBase, safeRemoteTotal)
        return ReconciledWeeklyFocus(
            completedBaseSeconds = completedBase,
            totalWeeklySeconds = total,
            remoteTotalFloorSeconds = safeRemoteTotal
        )
    }

    /**
     * Guards peer `isStudying` badges against crashed/abandoned remote sessions.
     */
    fun isFreshLivePresence(
        isStudying: Boolean,
        updatedAtMillis: Long,
        nowMillis: Long,
        maxStaleMs: Long = DEFAULT_MAX_LIVE_PRESENCE_STALE_MS
    ): Boolean {
        if (!isStudying) return false
        if (updatedAtMillis <= 0L) return true
        return (nowMillis - updatedAtMillis) <= maxStaleMs
    }

    /**
     * Authoritative pure-JVM resolver for `FocusChatLockOverlay`.
     *
     * Rules:
     * - `TimerPhase.FOCUSING` (non-BREAK): ALWAYS locked, showing exact `timerState.displayMillis`
     *   (never falling back to `FocusSessionManager`'s wall-clock `endTimestamp`, even at `00:00`).
     * - `TimerPhase.PAUSED`, `TimerPhase.MANDATORY_BREAK`, or `TimerMode.BREAK`: ALWAYS unlocked.
     * - `TimerPhase.IDLE`: ALWAYS unlocked; if `fallbackManagerRunning` or `fallbackSessionTimerRunning`
     *   is still true while `!isServiceRunning`, flags `shouldClearStaleFallback = true` so the UI
     *   auto-heals stale SharedPreferences / SessionManager flags.
     */
    fun resolveFocusChatLockState(
        timerState: TimerState,
        isServiceRunning: Boolean,
        fallbackManagerRunning: Boolean,
        fallbackSessionTimerRunning: Boolean,
        fallbackSubject: String = ""
    ): FocusChatLockState {
        val isTimerFocusing = timerState.timerPhase == TimerPhase.FOCUSING &&
            timerState.currentMode != TimerMode.BREAK

        if (isTimerFocusing) {
            val formatted = FocusTimerService.formatMillis(timerState.displayMillis.coerceAtLeast(0L))
            val subject = timerState.activeSubject.trim()
                .takeIf { it.isNotBlank() && !it.equals("Genel", ignoreCase = true) }
                ?: fallbackSubject.trim()
                    .takeIf { it.isNotBlank() && !it.equals("Genel", ignoreCase = true) }
                ?: timerState.currentMode.displayName
            return FocusChatLockState(
                isLocked = true,
                formattedTime = formatted,
                subjectLabel = subject,
                isCountUp = !timerState.currentMode.isCountdown,
                shouldClearStaleFallback = false
            )
        }

        val hasStaleFallback = (fallbackManagerRunning || fallbackSessionTimerRunning) &&
            (timerState.timerPhase == TimerPhase.IDLE && !isServiceRunning ||
                timerState.timerPhase == TimerPhase.MANDATORY_BREAK ||
                timerState.currentMode == TimerMode.BREAK)

        return FocusChatLockState(
            isLocked = false,
            formattedTime = "",
            subjectLabel = "",
            isCountUp = false,
            shouldClearStaleFallback = hasStaleFallback
        )
    }
}
