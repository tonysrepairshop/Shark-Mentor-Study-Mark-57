package com.example.sharkmentor

import com.example.sharkmentor.core.coaching.AiCoachLedgerManager
import com.example.sharkmentor.core.coaching.BookCoachingRoleManager
import com.example.sharkmentor.core.community.CommunityHubManager
import com.example.sharkmentor.core.league.SharkLeagueSyncEngine
import com.example.sharkmentor.core.notification.SocialNotificationMonitor
import com.example.sharkmentor.data.sync.PlanSyncListener
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Mark86FirebaseCostOptimizationTest {

    @Test
    fun quotaAndCostProtectionConstantsMatchMark86Targets() {
        // 1. Keşfet feed + Storage egress caps
        assertEquals(10L * 60L * 1000L, CommunityHubManager.CLOUD_REFRESH_COOLDOWN_MS)
        assertEquals(40L, CommunityHubManager.FEED_QUERY_LIMIT)
        assertEquals(8L * 1024L * 1024L, CommunityHubManager.MAX_PDF_UPLOAD_BYTES)

        // 2. Social listener fan-out cap
        assertEquals(5, SocialNotificationMonitor.MAX_LIVE_GROUP_LISTENERS)

        // 3. Shark League pause push threshold
        assertEquals(300L, SharkLeagueSyncEngine.PAUSE_PUSH_MIN_DELTA_SECONDS)

        // 4. One-shot PlanSyncListener + coaching manager pull cooldowns
        assertEquals(15L * 60L * 1000L, PlanSyncListener.PULL_COOLDOWN_MS)
        assertEquals(40L, PlanSyncListener.FOLDERS_QUERY_LIMIT)
        assertEquals(150L, PlanSyncListener.TASKS_QUERY_LIMIT)
        assertEquals(15L * 60L * 1000L, BookCoachingRoleManager.CLOUD_PULL_COOLDOWN_MS)
        assertEquals(15L * 60L * 1000L, AiCoachLedgerManager.CLOUD_PULL_COOLDOWN_MS)
    }

    @Test
    fun duplicateLiveListenersAreEliminatedAcrossSocialMainLeagueAndPlanSync() {
        val social = File("src/main/java/com/example/sharkmentor/core/notification/SocialNotificationMonitor.kt").readText()
        assertFalse("SocialNotificationMonitor must not attach a duplicate students/{uid} listener", social.contains("studentListener"))
        assertTrue(social.contains("fun onJoinedGroupsUpdated"))
        assertTrue(social.contains(".take(MAX_LIVE_GROUP_LISTENERS)"))

        val mainVm = File("src/main/java/com/example/sharkmentor/ui/viewmodel/MainViewModel.kt").readText()
        assertTrue(mainVm.contains("SocialNotificationMonitor"))
        assertTrue(mainVm.contains(".onJoinedGroupsUpdated("))

        val leagueVm = File("src/main/java/com/example/sharkmentor/ui/viewmodel/SharkLeagueViewModel.kt").readText()
        assertFalse("SharkLeagueViewModel must not attach duplicate Firestore snapshot listeners", leagueVm.contains("addSnapshotListener"))
        assertTrue(leagueVm.contains("SocialNotificationMonitor"))
        assertTrue(leagueVm.contains(".limit(40)"))

        val planSync = File("src/main/java/com/example/sharkmentor/data/sync/PlanSyncListener.kt").readText()
        assertFalse("PlanSyncListener must use bounded one-shot .get() instead of live snapshot listeners", planSync.contains("addSnapshotListener"))
        assertTrue(planSync.contains("PULL_COOLDOWN_MS"))
    }

    @Test
    fun timerPresenceWritesAndCoachingCloudSyncsAreDeduplicated() {
        val coaching = File("src/main/java/com/example/sharkmentor/core/coaching/CoachingEngine.kt").readText()
        assertTrue(coaching.contains("lastPushedPresenceKey == presenceKey"))

        val focusMgr = File("src/main/java/com/example/sharkmentor/data/focus/FocusSessionManager.kt").readText()
        assertTrue(focusMgr.contains("CoachingEngine.updateLivePresenceOfflineFirst"))

        val recorder = File("src/main/java/com/example/sharkmentor/core/timer/FocusSessionRecorder.kt").readText()
        assertTrue(recorder.contains("PAUSE_PUSH_MIN_DELTA_SECONDS"))

        val bookMgr = File("src/main/java/com/example/sharkmentor/core/coaching/BookCoachingRoleManager.kt").readText()
        assertTrue(bookMgr.contains("lastPushedHashByUid[uid] == payloadHash"))
        assertTrue(bookMgr.contains("CLOUD_PULL_COOLDOWN_MS"))

        val ledgerMgr = File("src/main/java/com/example/sharkmentor/core/coaching/AiCoachLedgerManager.kt").readText()
        assertTrue(ledgerMgr.contains("lastPushedHashByUid[uid] == contentHash"))
        assertTrue(ledgerMgr.contains("CLOUD_PULL_COOLDOWN_MS"))
    }

    @Test
    fun allPreviouslyUnboundedQueriesAndStorageDownloadsAreBounded() {
        val chatVm = File("src/main/java/com/example/sharkmentor/ui/viewmodel/ChatViewModel.kt").readText()
        assertTrue(chatVm.contains(".limitToLast(60)"))

        val instInfo = File("src/main/java/com/example/sharkmentor/ui/screens/InstitutionInfoScreen.kt").readText()
        assertTrue(instInfo.contains(".limit(40)"))

        val settings = File("src/main/java/com/example/sharkmentor/ui/screens/SettingsScreen.kt").readText()
        assertTrue(settings.contains(".limit(50)"))
        assertTrue(settings.contains(".take(10)"))

        val coachRepo = File("src/main/java/com/example/sharkmentor/data/repository/CoachCodeRepository.kt").readText()
        assertTrue(coachRepo.contains(".limit(1)"))

        val onboarding = File("src/main/java/com/example/sharkmentor/ui/onboarding/OnboardingScreen.kt").readText()
        assertTrue(onboarding.contains(".limit(1)"))

        val plannerVm = File("src/main/java/com/example/sharkmentor/ui/plans/viewmodel/AiStudyPlannerViewModel.kt").readText()
        assertTrue(plannerVm.contains(".limit(80)"))

        val syncWorker = File("src/main/java/com/example/sharkmentor/service/sync/SyncWorker.kt").readText()
        assertTrue(syncWorker.contains(".whereEqualTo(\"folderId\", deletion.entityId)\n                                .limit(100)"))

        val hub = File("src/main/java/com/example/sharkmentor/core/community/CommunityHubManager.kt").readText()
        assertTrue(hub.contains("destFile.exists() && destFile.length() > 1024L"))

        val discover = File("src/main/java/com/example/sharkmentor/ui/screens/notes/CommunityDiscoverView.kt").readText()
        assertTrue(discover.contains("force = true"))
    }
}
