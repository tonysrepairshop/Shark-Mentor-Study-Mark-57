package com.example.sharkmentor

import com.example.sharkmentor.core.community.CommunityItem
import com.example.sharkmentor.core.community.CommunityItemType
import com.example.sharkmentor.core.community.CommunityRewardPolicy
import com.example.sharkmentor.ui.navigation.Screen
import com.example.sharkmentor.ui.navigation.SmartNavigationResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Mark83CommunityTest {

    @Test
    fun communityRewardPolicy_enforcesNoSelfStarAndSingleStarPerUser() {
        val item = CommunityItem(
            id = "n1",
            type = CommunityItemType.NOTE,
            title = "Türev Özeti",
            subject = "Matematik",
            previewText = "Özet",
            contentOrHtml = "İçerik",
            authorUid = "author_1",
            authorName = "Ali",
            starCount = 1,
            starredByUids = setOf("student_2")
        )
        assertFalse(CommunityRewardPolicy.canUserStar(item, "author_1"))
        assertFalse(CommunityRewardPolicy.canUserStar(item, "student_2"))
        assertFalse(CommunityRewardPolicy.canUserStar(item, ""))
        assertTrue(CommunityRewardPolicy.canUserStar(item, "student_3"))
    }

    @Test
    fun communityRewardPolicy_awardsPointsBonusTokensAndFreezeRightsEveryFiveStars() {
        // First 4 stars -> points + bonus tokens, 0 freezes yet
        val r1 = CommunityRewardPolicy.computeIncrementalReward(
            previousCreditedStars = 0,
            currentTotalStars = 4
        )
        assertEquals(4, r1.newlyCreditedStars)
        assertEquals(100, r1.deltaPoints)
        assertEquals(10_000L, r1.deltaBonusTokens)
        assertEquals(0, r1.deltaFreezes)

        // Crossing 5th star -> +1 real Streak Freeze right!
        val r2 = CommunityRewardPolicy.computeIncrementalReward(
            previousCreditedStars = 4,
            currentTotalStars = 6
        )
        assertEquals(2, r2.newlyCreditedStars)
        assertEquals(50, r2.deltaPoints)
        assertEquals(5_000L, r2.deltaBonusTokens)
        assertEquals(1, r2.deltaFreezes)

        // Idempotent: re-checking with same star count yields zero duplicate rewards
        val rDup = CommunityRewardPolicy.computeIncrementalReward(
            previousCreditedStars = 6,
            currentTotalStars = 6
        )
        assertEquals(0, rDup.newlyCreditedStars)
        assertEquals(0, rDup.deltaPoints)
        assertEquals(0L, rDup.deltaBonusTokens)
        assertEquals(0, rDup.deltaFreezes)

        // Daily anti-spam cap respected
        val rCapped = CommunityRewardPolicy.computeIncrementalReward(
            previousCreditedStars = 0,
            currentTotalStars = 50,
            alreadyCreditedToday = 18
        )
        assertEquals(2, rCapped.newlyCreditedStars)
    }

    @Test
    fun smartNavigationResolver_routesDiscoverCleanlyToStudioDiscoverTab() {
        val target = SmartNavigationResolver.resolve(SmartNavigationResolver.ROUTE_STUDIO_DISCOVER)
        assertTrue(target.isPrimaryTab)
        assertEquals(Screen.Notes.route, target.route)
        assertEquals("DISCOVER", target.studioTabName)
    }
}
