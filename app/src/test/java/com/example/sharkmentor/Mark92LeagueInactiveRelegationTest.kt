package com.example.sharkmentor

import com.example.sharkmentor.core.league.SharkLeagueRules
import com.example.sharkmentor.ui.viewmodel.SharkTier
import org.junit.Assert.assertEquals
import org.junit.Test

class Mark92LeagueInactiveRelegationTest {
    @Test
    fun inactiveStudentInTinyTierIsRelegatedInsteadOfPromoted() {
        // Legacy behaviour: total<=3 -> no relegation zone, rank 1 => TOP_3 promotion.
        val legacy = SharkLeagueRules.evaluateWeeklySettlement(SharkTier.MAKO, rank = 1, totalInTier = 2)
        assertEquals("TOP_3", legacy.outcomeCode)
        val inactive = SharkLeagueRules.evaluateWeeklySettlement(SharkTier.MAKO, rank = 1, totalInTier = 2, focusSecondsThatWeek = 0L)
        assertEquals("RELEGATED", inactive.outcomeCode)
        assertEquals(SharkLeagueRules.relegatedTargetTier(SharkTier.MAKO), inactive.nextTier)
        assertEquals(0, inactive.bonusMentorPoints)
    }

    @Test
    fun inactiveCamgozRepeatsAndActiveStudentKeepsRankOutcome() {
        val camgoz = SharkLeagueRules.evaluateWeeklySettlement(SharkTier.CAMGOZ, rank = 2, totalInTier = 3, focusSecondsThatWeek = 0L)
        assertEquals("REPEATED_CAMGOZ", camgoz.outcomeCode)
        val active = SharkLeagueRules.evaluateWeeklySettlement(SharkTier.MAKO, rank = 5, totalInTier = 10, focusSecondsThatWeek = 3600L)
        assertEquals("PROMOTED", active.outcomeCode)
    }
}

class Mark92MissedWeeksTest {
    @Test
    fun missedEmptyWeeksDropOneTierEachAndCamgozStays() {
        val (t, d) = SharkLeagueRules.applyMissedWeeks(SharkTier.MAKO, listOf(0L, 0L, 3600L))
        assertEquals(2, d)
        var expected = SharkTier.MAKO
        repeat(2) { expected = SharkLeagueRules.lowerTier(expected) ?: expected }
        assertEquals(expected, t)
        val (c, _) = SharkLeagueRules.applyMissedWeeks(SharkTier.CAMGOZ, listOf(0L))
        assertEquals(SharkTier.CAMGOZ, c)
    }
}
