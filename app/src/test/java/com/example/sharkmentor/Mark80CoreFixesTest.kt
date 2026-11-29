package com.example.sharkmentor

import com.example.sharkmentor.core.dashboard.HomeDashboardEngine
import com.example.sharkmentor.core.fsrs.FsrsEngine
import com.example.sharkmentor.core.fsrs.FsrsRating
import com.example.sharkmentor.core.service.FocusTimerService
import com.example.sharkmentor.core.timer.TimerMode
import com.example.sharkmentor.core.timer.TimerPhase
import com.example.sharkmentor.core.timer.TimerState
import com.example.sharkmentor.data.local.entity.ErrorQuestionEntity
import com.example.sharkmentor.data.local.entity.ResourceEntity
import com.example.sharkmentor.data.repository.StreakGoalTier
import com.example.sharkmentor.data.repository.StreakState
import com.example.sharkmentor.data.repository.canChangeStreakGoal
import com.example.sharkmentor.data.repository.resolveStreakMerge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class Mark80CoreFixesTest {

    @Test
    fun stopwatchPresenceCap_prevents336MinDozeInflation_whenCheckActive() {
        val threeHoursMs = 180L * 60_000L
        val rawDoze336MinMs = 336L * 60_000L
        val state = TimerState(
            currentMode = TimerMode.STOPWATCH,
            timerPhase = TimerPhase.FOCUSING,
            timeElapsedMillis = threeHoursMs,
            isPresenceCheckActive = true,
            presenceCheckRemainingMillis = 10L * 60_000L
        )
        val capped = FocusTimerService.computePresenceCappedElapsedMillis(state, rawDoze336MinMs)
        assertEquals(190L * 60_000L, capped)
    }

    @Test
    fun stopwatchPresenceCap_prevents336MinDozeInflation_whenDozingAcrossBoundary() {
        val twoHoursFiftyMs = 170L * 60_000L
        val rawDoze336MinMs = 336L * 60_000L
        val state = TimerState(
            currentMode = TimerMode.STOPWATCH,
            timerPhase = TimerPhase.FOCUSING,
            timeElapsedMillis = twoHoursFiftyMs,
            isPresenceCheckActive = false
        )
        val capped = FocusTimerService.computePresenceCappedElapsedMillis(state, rawDoze336MinMs)
        assertEquals(190L * 60_000L, capped)
    }

    @Test
    fun fsrsEngine_followsReal1_3_7_14_30Ladder() {
        val dayMs = 24L * 60L * 60L * 1000L
        var q = ErrorQuestionEntity(
            id = 1L,
            subject = "Matematik",
            topic = "Türev",
            questionImageUri = "file:///q.jpg",
            state = 0,
            dueDateMillis = 1_000L,
            stability = 0.0
        )
        val t0 = 100_000L
        assertTrue(FsrsEngine.isDueNow(q, t0))

        // Step 1: GOOD -> 1 day
        q = FsrsEngine.calculateNextReview(q, FsrsRating.GOOD, t0)
        assertEquals(1.0, q.stability, 0.01)
        assertEquals(t0 + 1L * dayMs, q.dueDateMillis)
        assertEquals("1. Gün Aşaması", FsrsEngine.stageLabelFor(q))
        assertFalse(FsrsEngine.isDueNow(q, t0 + 1_000L))
        assertTrue(FsrsEngine.isDueNow(q, t0 + 1L * dayMs))

        // Step 2: GOOD -> 3 days
        val t1 = q.dueDateMillis
        q = FsrsEngine.calculateNextReview(q, FsrsRating.GOOD, t1)
        assertEquals(3.0, q.stability, 0.01)
        assertEquals(t1 + 3L * dayMs, q.dueDateMillis)
        assertEquals("3. Gün Aşaması", FsrsEngine.stageLabelFor(q))

        // Step 3: GOOD -> 7 days
        val t2 = q.dueDateMillis
        q = FsrsEngine.calculateNextReview(q, FsrsRating.GOOD, t2)
        assertEquals(7.0, q.stability, 0.01)
        assertEquals(t2 + 7L * dayMs, q.dueDateMillis)
        assertEquals("7. Gün Aşaması", FsrsEngine.stageLabelFor(q))

        // Step 4: GOOD -> 14 days
        val t3 = q.dueDateMillis
        q = FsrsEngine.calculateNextReview(q, FsrsRating.GOOD, t3)
        assertEquals(14.0, q.stability, 0.01)

        // Step 5: GOOD -> 30 days (Mastered)
        val t4 = q.dueDateMillis
        q = FsrsEngine.calculateNextReview(q, FsrsRating.GOOD, t4)
        assertEquals(30.0, q.stability, 0.01)
        assertEquals("Usta (30g)", FsrsEngine.stageLabelFor(q))

        // AGAIN -> resets to 10-min relearn and increments lapses exactly once
        val lapsesBefore = q.lapses
        val t5 = q.dueDateMillis
        q = FsrsEngine.calculateNextReview(q, FsrsRating.AGAIN, t5)
        assertEquals(lapsesBefore + 1, q.lapses)
        assertEquals(t5 + 10L * 60_000L, q.dueDateMillis)
        assertEquals(3, q.state)
    }

    @Test
    fun streakGoalCommitmentLock_blocksGoalChangeUntilCompletedOrBroken() {
        val unlockedNew = StreakState(streakCount = 0, streakGoalDays = 7, streakGoalLocked = false)
        assertTrue(canChangeStreakGoal(unlockedNew))

        val locked50Day = StreakState(streakCount = 12, streakGoalDays = 50, streakGoalLocked = true)
        assertFalse(canChangeStreakGoal(locked50Day))

        val completed50Day = StreakState(streakCount = 50, streakGoalDays = 50, streakGoalLocked = true)
        assertTrue(canChangeStreakGoal(completed50Day))

        // Cloud merge preserves lock state cleanly
        val merged = resolveStreakMerge(
            local = StreakState(),
            remote = locked50Day.copy(
                lastStreakDate = "2026-11-28",
                streakFreezeAvailable = 3,
                updatedAtMillis = 5_000L
            ),
            today = LocalDate.of(2026, 11, 28)
        )
        assertTrue(merged.merged.streakGoalLocked)
        assertEquals(StreakGoalTier.DAYS_50.targetDays, merged.merged.streakGoalDays)
        assertEquals(3, merged.merged.streakFreezeAvailable)
    }

    @Test
    fun homeDashboardLibrary_prioritizesLastWatchedVideoBook() {
        val olderVideoBook = ResourceEntity(
            id = 10L,
            subject = "Kimya",
            title = "Ferrum TYT Kimya",
            completedUnits = 12,
            totalUnits = 40,
            updatedAtMillis = 1_000L
        )
        val newerPlainBook = ResourceEntity(
            id = 20L,
            subject = "Türkçe",
            title = "Paragraf Bankası",
            completedUnits = 5,
            totalUnits = 30,
            updatedAtMillis = 9_000L
        )
        val snap = HomeDashboardEngine.buildSnapshot(
            hour = 14,
            studentName = "Ali",
            isJarvisActive = false,
            todayFocusMinutes = 60,
            todayTargetMinutes = 180,
            streakDays = 5,
            streakGoalDays = 14,
            dueErrorCount = 2,
            totalErrorCount = 10,
            notes = emptyList(),
            resources = listOf(olderVideoBook, newerPlainBook),
            todayTasks = emptyList(),
            netProjection = null,
            lastWatchedResourceId = 10L,
            videoCampResourceIds = setOf(10L),
            episodeLabelsByResourceId = mapOf(10L to "12. Gün • Mol Kavramı")
        )
        assertEquals(10L, snap.featuredBookId)
        assertTrue(snap.featuredBookHasVideoCamp)
        assertEquals("Ferrum TYT Kimya", snap.libraryCardTitle)
        assertTrue(snap.libraryCardSubtitle.contains("12. Gün • Mol Kavramı"))
        assertTrue(snap.libraryCardBadge.startsWith("Video"))
    }
}
