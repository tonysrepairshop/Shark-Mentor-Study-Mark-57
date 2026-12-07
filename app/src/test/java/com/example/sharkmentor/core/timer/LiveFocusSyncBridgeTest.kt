package com.example.sharkmentor.core.timer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveFocusSyncBridgeTest {

    @Test
    fun `maps Turkish and English subjects to SharkGame branches`() {
        assertEquals("biology", LiveFocusSyncBridge.mapSubjectToBranch("Biyoloji"))
        assertEquals("biology", LiveFocusSyncBridge.mapSubjectToBranch("AYT Biyoloji - Sistemler"))
        assertEquals("math", LiveFocusSyncBridge.mapSubjectToBranch("TYT Matematik"))
        assertEquals("math", LiveFocusSyncBridge.mapSubjectToBranch("Geometri"))
        assertEquals("physics", LiveFocusSyncBridge.mapSubjectToBranch("Fizik"))
        assertEquals("chemistry", LiveFocusSyncBridge.mapSubjectToBranch("Kimya"))
        assertEquals("history", LiveFocusSyncBridge.mapSubjectToBranch("Coğrafya"))
        assertEquals("history", LiveFocusSyncBridge.mapSubjectToBranch("İnkılap Tarihi"))
        assertEquals("civic", LiveFocusSyncBridge.mapSubjectToBranch("Türkçe Paragraf"))
        assertEquals("civic", LiveFocusSyncBridge.mapSubjectToBranch("Genel Odak"))
        assertEquals("civic", LiveFocusSyncBridge.mapSubjectToBranch(""))
    }

    @Test
    fun `round trips timer mode wire format`() {
        assertEquals("STOPWATCH", LiveFocusSyncBridge.mapTimerModeToWire(TimerMode.STOPWATCH))
        assertEquals("BLOCK_90", LiveFocusSyncBridge.mapTimerModeToWire(TimerMode.BLOCK_90))
        assertEquals("POMODORO", LiveFocusSyncBridge.mapTimerModeToWire(TimerMode.POMODORO))

        assertEquals(TimerMode.STOPWATCH, LiveFocusSyncBridge.parseWireTimerMode("STOPWATCH"))
        assertEquals(TimerMode.BLOCK_90, LiveFocusSyncBridge.parseWireTimerMode("BLOCK_90"))
        assertEquals(TimerMode.BLOCK_90, LiveFocusSyncBridge.parseWireTimerMode("DEEP_WORK"))
        assertEquals(TimerMode.POMODORO, LiveFocusSyncBridge.parseWireTimerMode("POMODORO"))
        assertEquals(TimerMode.POMODORO, LiveFocusSyncBridge.parseWireTimerMode(null))
    }

    @Test
    fun `computes live elapsed time for running and paused payloads`() {
        val updatedAt = 1_000_000L
        val now = 1_012_500L // +12.5s later

        val runningMs = LiveFocusSyncBridge.computeLiveElapsedMillis(
            elapsedSeconds = 60L,
            updatedAtMs = updatedAt,
            isPaused = false,
            nowMs = now,
        )
        assertEquals(72_500L, runningMs)

        val pausedMs = LiveFocusSyncBridge.computeLiveElapsedMillis(
            elapsedSeconds = 60L,
            updatedAtMs = updatedAt,
            isPaused = true,
            nowMs = now,
        )
        assertEquals(60_000L, pausedMs)
    }

    @Test
    fun `detects stale snapshots after 6 hours`() {
        val now = 10_000_000_000L
        assertTrue(LiveFocusSyncBridge.isSnapshotStale(0L, now))
        assertFalse(LiveFocusSyncBridge.isSnapshotStale(now - 5_000L, now))
        assertFalse(LiveFocusSyncBridge.isSnapshotStale(now - LiveFocusSyncBridge.STALE_THRESHOLD_MS, now))
        assertTrue(LiveFocusSyncBridge.isSnapshotStale(now - LiveFocusSyncBridge.STALE_THRESHOLD_MS - 1L, now))
    }

    @Test
    fun `builds and parses active_focus_v1 payload map cleanly`() {
        val original = LiveFocusSyncPayload(
            isRunning = true,
            isPaused = false,
            source = LiveFocusSyncBridge.SOURCE_SHARKGAME,
            subject = "Fizik",
            branch = "physics",
            timerMode = "POMODORO",
            targetMinutes = 25,
            elapsedSeconds = 120L,
            startedAtMs = 1_700_000_000_000L,
            updatedAtMs = 1_700_000_120_000L,
        )

        val map = LiveFocusSyncBridge.buildPayloadMap(original)
        val parsed = LiveFocusSyncBridge.parsePayloadMap(map)

        assertNotNull(parsed)
        assertEquals(original, parsed)
        assertNull(LiveFocusSyncBridge.parsePayloadMap(emptyMap()))
    }
}
