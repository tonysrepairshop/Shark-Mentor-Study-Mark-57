package com.example.sharkmentor

import com.example.sharkmentor.core.calendar.DeviceCalendarEvent
import com.example.sharkmentor.core.calendar.SharkCalendarManager
import com.example.sharkmentor.core.league.LeagueRankZone
import com.example.sharkmentor.core.league.SharkLeagueRules
import com.example.sharkmentor.core.league.SharkLeagueSyncEngine
import com.example.sharkmentor.ui.viewmodel.LeagueEntry
import com.example.sharkmentor.ui.viewmodel.SharkTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Mark85LeagueSyncBellCurveAndCalendarTest {

    @Test
    fun bellCurveWeeklySettlementAwardsTop3BonusPromotesMiddleAndDropsOnlyBottom3() {
        val r1 = SharkLeagueRules.evaluateWeeklySettlement(SharkTier.MAKO, rank = 1, totalInTier = 10)
        assertEquals(SharkTier.CEKICBAS, r1.nextTier)
        assertEquals(SharkLeagueRules.TOP_1_BONUS_POINTS, r1.bonusMentorPoints)
        assertEquals("TOP_3", r1.outcomeCode)

        val r2 = SharkLeagueRules.evaluateWeeklySettlement(SharkTier.MAKO, rank = 2, totalInTier = 10)
        assertEquals(SharkTier.CEKICBAS, r2.nextTier)
        assertEquals(SharkLeagueRules.TOP_2_BONUS_POINTS, r2.bonusMentorPoints)

        val r3 = SharkLeagueRules.evaluateWeeklySettlement(SharkTier.MAKO, rank = 3, totalInTier = 10)
        assertEquals(SharkTier.CEKICBAS, r3.nextTier)
        assertEquals(SharkLeagueRules.TOP_3_BONUS_POINTS, r3.bonusMentorPoints)

        // Middle group (ranks 4..7): advance league with ZERO bonus points
        val r5 = SharkLeagueRules.evaluateWeeklySettlement(SharkTier.MAKO, rank = 5, totalInTier = 10)
        assertEquals(SharkTier.CEKICBAS, r5.nextTier)
        assertEquals(0, r5.bonusMentorPoints)
        assertEquals("PROMOTED", r5.outcomeCode)

        // Weakest Bottom 3 (ranks 8..10): drop 1 tier
        val r8 = SharkLeagueRules.evaluateWeeklySettlement(SharkTier.MAKO, rank = 8, totalInTier = 10)
        assertEquals(SharkTier.CAMGOZ, r8.nextTier)
        assertEquals(0, r8.bonusMentorPoints)
        assertEquals("RELEGATED", r8.outcomeCode)

        // Bottom tier Camgöz repeats instead of dropping below Camgöz
        val rCamgozBottom = SharkLeagueRules.evaluateWeeklySettlement(SharkTier.CAMGOZ, rank = 10, totalInTier = 10)
        assertEquals(SharkTier.CAMGOZ, rCamgozBottom.nextTier)
        assertEquals("REPEATED_CAMGOZ", rCamgozBottom.outcomeCode)
    }

    @Test
    fun bellCurveCutoffRisesDynamicallyWhenCohortStudiesHarder() {
        val lowEffortCohort = (1..10).map { i ->
            LeagueEntry(
                studentId = "u$i",
                weeklyFocusSeconds = (11 - i) * 3600L, // 10h down to 1h
                tier = SharkTier.MAKO
            )
        }
        val highEffortCohort = (1..10).map { i ->
            LeagueEntry(
                studentId = "u$i",
                weeklyFocusSeconds = (11 - i) * 3 * 3600L, // 30h down to 3h
                tier = SharkTier.MAKO
            )
        }

        val lowStats = SharkLeagueRules.computeBellCurveStats(lowEffortCohort, SharkTier.MAKO, myStudentId = "u9")
        val highStats = SharkLeagueRules.computeBellCurveStats(highEffortCohort, SharkTier.MAKO, myStudentId = "u9")

        assertEquals(8, lowStats.relegationStartRank)
        assertEquals(LeagueRankZone.RELEGATION_DROP, lowStats.myZone)
        assertTrue(highStats.safeCutoffSeconds > lowStats.safeCutoffSeconds)
        assertTrue(highStats.tierAverageSeconds > lowStats.tierAverageSeconds)
        assertTrue(highStats.gapToSafetySeconds > lowStats.gapToSafetySeconds)
    }

    @Test
    fun dailySummedStreakCountsMultipleShortSessionsOnSameDay() {
        val now = 1_732_880_000_000L // fixed reference timestamp
        val dayMs = 24L * 3600L * 1000L
        val sessions = listOf(
            // Today: two 6-minute sessions = 12 min (>= 10 min threshold!)
            now to 360L,
            (now - 600_000L) to 360L,
            // Yesterday: two 5-minute sessions = 10 min
            (now - dayMs) to 300L,
            (now - dayMs - 300_000L) to 300L,
            // 2 days ago: single 20-minute session
            (now - 2 * dayMs) to 1200L
        )
        val streak = SharkLeagueSyncEngine.computeDailySummedStreakDays(sessions, nowMillis = now)
        assertEquals(3, streak)
    }

    @Test
    fun calendarTimingStatusDetectsLiveNowSoonLaterAndAllDay() {
        val now = 1_732_880_000_000L
        val ongoing = DeviceCalendarEvent(1L, "Fizik Etüt", now - 10 * 60_000L, now + 40 * 60_000L)
        val soon = DeviceCalendarEvent(2L, "TYT Deneme", now + 20 * 60_000L, now + 120 * 60_000L)
        val later = DeviceCalendarEvent(3L, "Matematik", now + 180 * 60_000L, now + 240 * 60_000L)
        val allDay = DeviceCalendarEvent(4L, "Kamp Günü", now, now + 86_400_000L, isAllDay = true)

        val (liveLabel, liveUrgent) = SharkCalendarManager.describeEventTimingStatus(ongoing, now)
        assertEquals("ŞİMDİ", liveLabel)
        assertTrue(liveUrgent)

        val (soonLabel, soonUrgent) = SharkCalendarManager.describeEventTimingStatus(soon, now)
        assertEquals("20 dk sonra", soonLabel)
        assertTrue(soonUrgent)

        val (laterLabel, laterUrgent) = SharkCalendarManager.describeEventTimingStatus(later, now)
        assertEquals("3 sa sonra", laterLabel)
        assertFalse(laterUrgent)

        val (allDayLabel, allDayUrgent) = SharkCalendarManager.describeEventTimingStatus(allDay, now)
        assertEquals("TÜM GÜN", allDayLabel)
        assertFalse(allDayUrgent)
    }

    @Test
    fun mark85SyncWiringAndPanelCalendarSpotlightAreInPlace() {
        val recorder = File("src/main/java/com/example/sharkmentor/core/timer/FocusSessionRecorder.kt").readText()
        assertTrue(recorder.contains("SharkLeagueSyncEngine.pushWeeklyLeagueSnapshot"))
        assertTrue(recorder.contains("SharkLeagueSyncEngine.markLocalFocusMutation()"))
        assertFalse(recorder.contains("NET_CAPABILITY_VALIDATED"))

        val syncWorker = File("src/main/java/com/example/sharkmentor/service/sync/SyncWorker.kt").readText()
        assertTrue(syncWorker.contains("SharkLeagueSyncEngine.pushWeeklyLeagueSnapshot"))

        val cloudSync = File("src/main/java/com/example/sharkmentor/data/sync/CloudSyncRepository.kt").readText()
        assertTrue(cloudSync.contains("\"timestamp\" to session.completedAt"))
        assertTrue(cloudSync.contains("SharkLeagueSyncEngine.pushWeeklyLeagueSnapshot"))

        val dashboard = File("src/main/java/com/example/sharkmentor/ui/screens/DashboardScreen.kt").readText()
        assertTrue(dashboard.contains("PanelCalendarSpotlightBanner("))
    }
}
