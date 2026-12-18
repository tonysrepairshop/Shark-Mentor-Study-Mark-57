package com.example.sharkmentor

import com.example.sharkmentor.core.focus.Mark92FocusExperienceEngine
import com.example.sharkmentor.core.timer.TimerMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class Mark92FocusExperienceTest {

    @Test
    fun quarterState_supportsPomodoroAndDeepFocus_andFillsDotsProgressively() {
        val q1 = Mark92FocusExperienceEngine.computeQuarterState(TimerMode.POMODORO, 0.125f, sessionSeed = 0)
        assertNotNull(q1)
        assertEquals(0, q1!!.quarterIndex)
        assertEquals(0.5f, q1.dotFillFractions[0], 0.001f)
        assertEquals(0f, q1.dotFillFractions[1], 0.001f)
        assertTrue(q1.phrase.isNotBlank())

        val q3 = Mark92FocusExperienceEngine.computeQuarterState(TimerMode.BLOCK_90, 0.625f, sessionSeed = 1)
        assertNotNull(q3)
        assertEquals(2, q3!!.quarterIndex)
        assertEquals(1f, q3.dotFillFractions[0], 0.001f)
        assertEquals(1f, q3.dotFillFractions[1], 0.001f)
        assertEquals(0.5f, q3.dotFillFractions[2], 0.001f)
        assertEquals(0f, q3.dotFillFractions[3], 0.001f)

        assertNull(Mark92FocusExperienceEngine.computeQuarterState(TimerMode.STOPWATCH, 0.5f))
        assertNull(Mark92FocusExperienceEngine.computeQuarterState(TimerMode.BREAK, 0.5f))
    }

    @Test
    fun stopwatchSweepAndShortestArc_neverJumpBackwardAcrossMinuteWrap() {
        assertEquals(0f, Mark92FocusExperienceEngine.computeStopwatchSweepDegrees(0L), 0.001f)
        assertEquals(180f, Mark92FocusExperienceEngine.computeStopwatchSweepDegrees(30_000L), 0.001f)
        assertEquals(0f, Mark92FocusExperienceEngine.computeStopwatchSweepDegrees(60_000L), 0.001f)

        val deltaAcrossWrap = Mark92FocusExperienceEngine.shortestAngleDeltaDegrees(359f, 1f)
        assertEquals(2f, deltaAcrossWrap, 0.001f)

        val reverseAcrossWrap = Mark92FocusExperienceEngine.shortestAngleDeltaDegrees(1f, 359f)
        assertEquals(-2f, reverseAcrossWrap, 0.001f)
    }

    @Test
    fun dailyBulletinGate_firesOncePerDay_andRespectsToggle() {
        val today = LocalDate.of(2026, 12, 17)
        assertTrue(Mark92FocusExperienceEngine.shouldShowDailyBulletinToday(true, "", today))
        assertTrue(Mark92FocusExperienceEngine.shouldShowDailyBulletinToday(true, "2026-12-16", today))
        assertFalse(Mark92FocusExperienceEngine.shouldShowDailyBulletinToday(true, "2026-12-17", today))
        assertFalse(Mark92FocusExperienceEngine.shouldShowDailyBulletinToday(false, "", today))
    }

    @Test
    fun extractInterestsFromChatMessage_detectsTurkishHobbies() {
        val interests = Mark92FocusExperienceEngine.extractInterestsFromChatMessage(
            "İlgi alanlarım: gitar çalmak, satranç ve astronomi"
        )
        assertTrue(interests.any { it.contains("Gitar", ignoreCase = true) })
        assertTrue(interests.any { it.contains("Satranç", ignoreCase = true) })
        assertTrue(interests.any { it.contains("Astronomi", ignoreCase = true) })
    }

    @Test
    fun localBreakSuggestions_avoidRepeatingRecentTitles() {
        val first = Mark92FocusExperienceEngine.pickLocalBreakSuggestion(
            interests = listOf("Müzik", "Satranç"),
            breakMinutes = 10,
            recentTitles = emptySet(),
            seed = 0,
        )
        val second = Mark92FocusExperienceEngine.pickLocalBreakSuggestion(
            interests = listOf("Müzik", "Satranç"),
            breakMinutes = 10,
            recentTitles = setOf(first.title),
            seed = 0,
        )
        assertNotEquals(first.title, second.title)
        assertEquals("10 dk", first.durationBadge)
    }

    @Test
    fun timeAwareGreeting_andColdStartBulletinGate_workCorrectly() {
        assertEquals("Günaydın, Ali", Mark92FocusExperienceEngine.resolveTimeAwareGreeting(8, "Ali Eren"))
        assertEquals("İyi günler, Ali", Mark92FocusExperienceEngine.resolveTimeAwareGreeting(14, "Ali Eren"))
        assertEquals("İyi akşamlar, Ali", Mark92FocusExperienceEngine.resolveTimeAwareGreeting(19, "Ali Eren"))
        assertEquals("İyi geceler", Mark92FocusExperienceEngine.resolveTimeAwareGreeting(2, null))

        assertTrue(Mark92FocusExperienceEngine.shouldShowDailyBulletinOnLaunch(enabled = true, alreadyShownThisLaunch = false))
        assertFalse(Mark92FocusExperienceEngine.shouldShowDailyBulletinOnLaunch(enabled = true, alreadyShownThisLaunch = true))
        assertFalse(Mark92FocusExperienceEngine.shouldShowDailyBulletinOnLaunch(enabled = false, alreadyShownThisLaunch = false))
    }

    @Test
    fun breakSuggestionQueue_redAlarmThreshold_andBatchParser_workCorrectly() {
        assertTrue(com.example.sharkmentor.core.focus.BreakSuggestionQueueManager.needsRefill(9))
        assertTrue(com.example.sharkmentor.core.focus.BreakSuggestionQueueManager.needsRefill(0))
        assertFalse(com.example.sharkmentor.core.focus.BreakSuggestionQueueManager.needsRefill(10))
        assertEquals(21, com.example.sharkmentor.core.focus.BreakSuggestionQueueManager.missingCountToTarget(9))
        assertEquals(30, com.example.sharkmentor.core.focus.BreakSuggestionQueueManager.missingCountToTarget(0))

        val raw = """
            1. Kurzgesagt — Kara Delikler | Uzay üzerine 6 dakikalık keyifli bir video izle. | Bilim
            2. Stefan Zweig — Satranç | Kısa öyküden sadece 4 sayfa oku. | Edebiyat
            3. Kurzgesagt — Kara Delikler | Tekrar eden başlık atlanmalı. | Bilim
        """.trimIndent()
        val parsed = com.example.sharkmentor.core.focus.BreakSuggestionQueueManager.parseBatchLines(raw)
        assertEquals(2, parsed.size)
        assertEquals("Bilim", parsed[0].interestTag)
        assertEquals("Edebiyat", parsed[1].interestTag)
        assertTrue(parsed[0].isAiGenerated)
    }
}
