package com.example.sharkmentor

import com.example.sharkmentor.core.league.SharkLeagueSyncEngine
import com.example.sharkmentor.core.league.SharkLeagueTimeSyncHelper
import com.example.sharkmentor.core.timer.FocusSessionRecorder
import com.example.sharkmentor.core.timer.TimerMode
import com.example.sharkmentor.core.timer.TimerPhase
import com.example.sharkmentor.core.timer.TimerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Mark91SyncAndAppleAuditTest {

    // ── 1. Shark League Time Sync Reconciliation ──────────────────────────────

    @Test
    fun resolveWeekScopedFocusSeconds_zerosOutPreviousWeekDocs() {
        val currentWeek = "2026-W50"
        val prevWeek = "2026-W49"
        val weekStart = 1_765_756_800_000L

        assertEquals(
            0L,
            SharkLeagueTimeSyncHelper.resolveWeekScopedFocusSeconds(
                docWeekKey = prevWeek,
                currentWeekKey = currentWeek,
                rawSeconds = 36_000L,
                updatedAtMillis = weekStart + 10_000L,
                currentWeekStartMillis = weekStart
            )
        )
        assertEquals(
            14_400L,
            SharkLeagueTimeSyncHelper.resolveWeekScopedFocusSeconds(
                docWeekKey = currentWeek,
                currentWeekKey = currentWeek,
                rawSeconds = 14_400L,
                updatedAtMillis = weekStart + 10_000L,
                currentWeekStartMillis = weekStart
            )
        )
        // Legacy doc without weekKey updated before Monday 00:00 must reset to 0
        assertEquals(
            0L,
            SharkLeagueTimeSyncHelper.resolveWeekScopedFocusSeconds(
                docWeekKey = null,
                currentWeekKey = currentWeek,
                rawSeconds = 18_000L,
                updatedAtMillis = weekStart - 60_000L,
                currentWeekStartMillis = weekStart
            )
        )
    }

    @Test
    fun reconcileWeeklyFocusSeconds_neverDoubleCountsOnRepeatedRefreshWhileFocusing() {
        // 1h completed locally; user studies 45m live -> Firestore weeklyFocusSeconds = 6300s, completed = 3600s
        // 2 minutes later (47m = 2820s live), user refreshes League:
        val reconciled = SharkLeagueTimeSyncHelper.reconcileWeeklyFocusSeconds(
            localCompletedSeconds = 3_600L,
            cloudSessionsSeconds = 3_600L,
            remoteCompletedSeconds = 3_600L,
            remoteTotalWeeklySeconds = 6_300L,
            liveSegmentElapsedSeconds = 2_820L
        )
        assertEquals(3_600L, reconciled.completedBaseSeconds)
        assertEquals(6_420L, reconciled.totalWeeklySeconds) // 1h 47m exact, NOT 9120s!

        // Even with a legacy Firestore doc that lacks completedWeeklyFocusSeconds:
        val legacyReconciled = SharkLeagueTimeSyncHelper.reconcileWeeklyFocusSeconds(
            localCompletedSeconds = 3_600L,
            cloudSessionsSeconds = 3_600L,
            remoteCompletedSeconds = 0L,
            remoteTotalWeeklySeconds = 6_300L,
            liveSegmentElapsedSeconds = 2_820L
        )
        assertEquals(3_600L, legacyReconciled.completedBaseSeconds)
        assertEquals(6_420L, legacyReconciled.totalWeeklySeconds)

        // Multi-device: second phone already completed 5000s, current phone has 0s local + 300s live
        val multiDevice = SharkLeagueTimeSyncHelper.reconcileWeeklyFocusSeconds(
            localCompletedSeconds = 0L,
            cloudSessionsSeconds = 0L,
            remoteCompletedSeconds = 5_000L,
            remoteTotalWeeklySeconds = 5_000L,
            liveSegmentElapsedSeconds = 300L
        )
        assertEquals(5_000L, multiDevice.completedBaseSeconds)
        assertEquals(5_300L, multiDevice.totalWeeklySeconds)
    }

    @Test
    fun computeUnsealedSegmentMillis_preventsPauseSplitDoubleCounting() {
        // After 20-min pause split: first 40m sealed into Room (offset = 2400s), cumulative timer = 55m (3300s)
        val unsealedMs = FocusSessionRecorder.computeUnsealedSegmentMillis(
            totalTimerElapsedMillis = 55L * 60_000L,
            sessionElapsedOffsetMillis = 40L * 60_000L,
            isSessionActive = true
        )
        assertEquals(15L * 60_000L, unsealedMs)
        assertEquals(0L, FocusSessionRecorder.computeUnsealedSegmentMillis(55L * 60_000L, 40L * 60_000L, false))
    }

    @Test
    fun isFreshLivePresence_clearsZombieStudyingStatusAfter4Hours() {
        val now = 1_765_800_000_000L
        assertTrue(SharkLeagueTimeSyncHelper.isFreshLivePresence(true, now - 30L * 60_000L, now))
        assertFalse(SharkLeagueTimeSyncHelper.isFreshLivePresence(true, now - 5L * 3600_000L, now))
        assertFalse(SharkLeagueTimeSyncHelper.isFreshLivePresence(false, now - 1_000L, now))
    }

    // ── 2. Chat Focus Lock Time Sync & Auto-Healing ──────────────────────────

    @Test
    fun focusChatLock_clearsStalePrefsWhenServiceStoppedAndNeverShows24hFallbackOnStopwatchZero() {
        // Case A: Service stopped / IDLE, but stale FocusSessionManager says running (24h leftover!)
        val idleWithStalePrefs = SharkLeagueTimeSyncHelper.resolveFocusChatLockState(
            timerState = TimerState(timerPhase = TimerPhase.IDLE, currentMode = TimerMode.STOPWATCH),
            isServiceRunning = false,
            fallbackManagerRunning = true,
            fallbackSessionTimerRunning = true,
            fallbackSubject = "Matematik"
        )
        assertFalse("Chat must NOT stay locked when FocusTimerService is IDLE", idleWithStalePrefs.isLocked)
        assertTrue("Stale FocusSessionManager flag must be flagged for auto-healing", idleWithStalePrefs.shouldClearStaleFallback)

        // Case B: Stopwatch actively focusing at 00:00 -> must show 00:00, NEVER 23:59:59!
        val stopwatchAtZero = SharkLeagueTimeSyncHelper.resolveFocusChatLockState(
            timerState = TimerState(
                timerPhase = TimerPhase.FOCUSING,
                currentMode = TimerMode.STOPWATCH,
                timeElapsedMillis = 0L,
                totalDurationMillis = 0L,
                activeSubject = "AYT Fizik"
            ),
            isServiceRunning = true,
            fallbackManagerRunning = true,
            fallbackSessionTimerRunning = true,
            fallbackSubject = "AYT Fizik"
        )
        assertTrue(stopwatchAtZero.isLocked)
        assertEquals("00:00", stopwatchAtZero.formattedTime)
        assertEquals("AYT Fizik", stopwatchAtZero.subjectLabel)
        assertTrue(stopwatchAtZero.isCountUp)

        // Case C: Paused focus session -> chat unlocked
        val paused = SharkLeagueTimeSyncHelper.resolveFocusChatLockState(
            timerState = TimerState(
                timerPhase = TimerPhase.PAUSED,
                currentMode = TimerMode.POMODORO,
                timeElapsedMillis = 600_000L,
                totalDurationMillis = 1_500_000L
            ),
            isServiceRunning = true,
            fallbackManagerRunning = false,
            fallbackSessionTimerRunning = false
        )
        assertFalse(paused.isLocked)

        // Case D: Countdown Pomodoro extended by +5 dk -> reflects exact displayMillis
        val extendedPomodoro = SharkLeagueTimeSyncHelper.resolveFocusChatLockState(
            timerState = TimerState(
                timerPhase = TimerPhase.FOCUSING,
                currentMode = TimerMode.POMODORO,
                timeElapsedMillis = 5L * 60_000L,
                totalDurationMillis = 30L * 60_000L,
                activeSubject = "TYT Matematik"
            ),
            isServiceRunning = true,
            fallbackManagerRunning = true,
            fallbackSessionTimerRunning = true
        )
        assertTrue(extendedPomodoro.isLocked)
        assertEquals("25:00", extendedPomodoro.formattedTime)
        assertFalse(extendedPomodoro.isCountUp)
    }

    // ── 3. Source-Level Guardrails ───────────────────────────────────────────

    @Test
    fun focusTimerServiceAndTimerViewModelGuardsHold() {
        val serviceSrc = File("src/main/java/com/example/sharkmentor/core/service/FocusTimerService.kt").readText()
        assertTrue("25-min Pomodoro must not be clamped up to 30m in handleStart", serviceSrc.contains("intentPomodoro?.coerceIn(10, 300)"))
        assertTrue("FocusTimerService must sync FocusSessionManager across transitions", serviceSrc.contains("syncFocusSessionManagerWithState"))

        val vmSrc = File("src/main/java/com/example/sharkmentor/ui/viewmodel/TimerViewModel.kt").readText()
        assertTrue("TimerViewModel.extendActiveTimer must avoid double-extending running service", vmSrc.contains("if (FocusTimerService.isServiceRunning)"))
        val lapsDeclIndex = vmSrc.indexOf("private val _stopwatchLaps = MutableStateFlow")
        val initBlockIndex = vmSrc.indexOf("\n    init {")
        assertTrue(
            "_stopwatchLaps must be initialized BEFORE init block so Dispatchers.Main.immediate collection never NPEs on startup",
            lapsDeclIndex in 1 until initBlockIndex
        )

        val syncSrc = File("src/main/java/com/example/sharkmentor/core/league/SharkLeagueSyncEngine.kt").readText()
        assertTrue(syncSrc.contains("SharkLeagueTimeSyncHelper.reconcileWeeklyFocusSeconds"))
        assertTrue(syncSrc.contains("getActiveSegmentElapsedMillis"))

        val strictBlockerSrc = File("src/main/java/com/example/sharkmentor/service/blocker/StrictAppBlockerService.kt").readText()
        assertTrue(
            "StrictAppBlockerService must specify FOREGROUND_SERVICE_TYPE_SPECIAL_USE on API 34+",
            strictBlockerSrc.contains("FOREGROUND_SERVICE_TYPE_SPECIAL_USE")
        )

        val bootSrc = File("src/main/java/com/example/sharkmentor/core/service/BootReceiver.kt").readText()
        assertFalse(
            "BootReceiver must not start unregistered AppBlockerService foreground service on BOOT_COMPLETED",
            bootSrc.contains("startForegroundService")
        )

        val texSrc = File("src/main/java/com/example/sharkmentor/ui/theme/ThemeSurfaceTexture.kt").readText()
        assertTrue("ThemeSurfaceTexture must cache decoded ImageBitmaps across compositions", texSrc.contains("themeBitmapCache"))

        val watermarkSrc = File("src/main/java/com/example/sharkmentor/ui/components/SharkCoreLabWatermark.kt").readText()
        assertFalse("SharkCoreLabWatermark must not render CoreLab clutter text", watermarkSrc.contains("\"SharkStudio CoreLab\""))
    }
}
