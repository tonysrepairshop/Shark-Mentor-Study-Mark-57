package com.example.sharkmentor

import androidx.compose.ui.graphics.Color
import com.example.sharkmentor.core.time.ServerTimeAuthority
import com.example.sharkmentor.core.util.NoteImageOcrIndexer
import com.example.sharkmentor.ui.theme.SharkAccessibility
import com.example.sharkmentor.ui.theme.computeStudioWallpaperSlices
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Mark91Wave5ComprehensiveTest {

    private fun src(path: String) = File("src/main/java/com/example/sharkmentor/$path").readText()

    @Test
    fun contrastRatio_blackOnWhiteIs21_andPassesAA() {
        val r = SharkAccessibility.contrastRatio(Color.Black, Color.White)
        assertTrue(r > 20.9)
        assertTrue(SharkAccessibility.contrastRatio(Color(0xFF1C1C1E), Color(0xFFF2F2F7)) >= 4.5)
    }

    @Test
    fun serverTimeAuthority_ignoresDeviceClockTampering() {
        ServerTimeAuthority.resetForTest()
        val deviceWall = 1_000_000L
        assertEquals(deviceWall, ServerTimeAuthority.computeNow(null, 5_000L, deviceWall))
        // Sunucu epoch'u 10_000_000, monoton saat 2_000 iken kaydedildi → ofset 9_998_000
        val offset = 10_000_000L - 2_000L
        // Monoton saat 3_000 ms ilerlediğinde, cihaz saati ne olursa olsun sonuç sabit.
        assertEquals(10_003_000L, ServerTimeAuthority.computeNow(offset, 5_000L, 123L))
        assertEquals(10_003_000L, ServerTimeAuthority.computeNow(offset, 5_000L, 99_999_999_999L))
    }

    @Test
    fun serverTimeAuthority_recordsOffset() {
        ServerTimeAuthority.resetForTest()
        assertFalse(ServerTimeAuthority.hasSynced())
        ServerTimeAuthority.recordServerEpoch(5_000_000L, monotonicNowMs = 1_000L)
        assertTrue(ServerTimeAuthority.hasSynced())
        ServerTimeAuthority.resetForTest()
    }

    @Test
    fun ocrIndexer_matchesImageTextInNoteContent() {
        val content = "Ders notu\n/data/files/note_images/note_img_1234-abcd.jpg\nson"
        val idx = mapOf("note_img_1234-abcd.jpg" to "Mitokondri hücrenin enerji santralidir")
        assertTrue(NoteImageOcrIndexer.contentImagesMatch(content, "mitokondri", idx))
        assertFalse(NoteImageOcrIndexer.contentImagesMatch(content, "kloroplast", idx))
        assertFalse(NoteImageOcrIndexer.contentImagesMatch(content, "", idx))
    }

    @Test
    fun wallpaperSlices_stayInsideViewport_forAllFormFactors() {
        listOf(
            intArrayOf(1080, 1440), // 3:4 tablet dikey
            intArrayOf(1440, 1080), // 4:3 tablet yatay
            intArrayOf(1920, 1080), // 16:9
            intArrayOf(2400, 1080), // 20:9 telefon yatay
        ).forEach { (w, h) ->
            val slices = computeStudioWallpaperSlices(720, 1280, w, h)
            assertTrue(slices.isNotEmpty())
            slices.forEach {
                assertTrue(it.dstOffset.x >= 0 && it.dstOffset.y >= 0)
                assertTrue(it.dstOffset.x + it.dstSize.width <= w)
                assertTrue(it.dstOffset.y + it.dstSize.height <= h)
            }
        }
    }

    @Test
    fun wave5_architecturalGuardrails() {
        assertTrue(File("src/main/res/xml/shortcuts.xml").exists())
        assertTrue(src("service/tile/SharkFocusTileService.kt").contains("TileService"))
        assertTrue(src("core/crash/SharkCrashReporter.kt").contains("FirebaseCrashlytics"))
        assertTrue(src("ui/screens/pdf/PdfStudyTools.kt").contains("saveRegionToErrorBank"))
        assertTrue(src("core/util/NoteImageOcrIndexer.kt").contains("TextRecognition"))
        assertTrue(src("core/league/SharkLeagueSyncEngine.kt").contains("ServerTimeAuthority.nowMillis()"))
        val wrapped = src("core/wrapped/WeeklyWrappedSummaryEngine.kt")
        assertFalse(wrapped.contains("TextToSpeech"))
        assertFalse(wrapped.contains("Sesli Özet"))
        val pdf = src("ui/screens/pdf/PdfReaderActivity.kt") + src("ui/screens/pdf/PdfStudyTools.kt")
        assertFalse(pdf.contains("DropdownMenu("))
        assertFalse(pdf.contains("AlertDialog("))
    }

    @Test
    fun spotifyOfflineStrip_centeredFocusDial_andTopicPromptGuardrails() {
        val offlineSrc = src("ui/components/OfflineSyncPill.kt")
        assertTrue(offlineSrc.contains("inverseSurface"))
        assertTrue(offlineSrc.contains("inverseOnSurface"))

        val mainSrc = src("ui/MainScreen.kt")
        assertTrue(mainSrc.contains("OfflineSyncPill("))

        val homeSrc = src("ui/screens/HomeScreen.kt")
        assertTrue(homeSrc.contains("showBottomSubjectSheet"))
        assertTrue(homeSrc.contains("openFocusLaunchPrompt("))
        assertTrue(homeSrc.contains("handleCenterDialTap"))
        assertTrue(homeSrc.contains("handleCenterDialLongPress"))
        assertTrue(homeSrc.contains("combinedClickable("))
        assertTrue(homeSrc.contains("contentAlignment = Alignment.Center"))
    }

    @Test
    fun sharkAiCoachEmblem_wiredAcrossNotificationsAndUi() {
        assertTrue(File("src/main/res/drawable-nodpi/ic_shark_ai_coach.webp").exists())
        assertTrue(src("core/notification/SharkAiCoachIconProvider.kt").contains("ic_shark_ai_coach"))
        assertTrue(src("ui/components/SharkAiCoachAvatar.kt").contains("ic_shark_ai_coach"))
        assertTrue(src("worker/CoachAndErrorNudgeWorker.kt").contains("SharkAiCoachIconProvider"))
        assertTrue(src("worker/WeeklyMasteryCheckInWorker.kt").contains("SharkAiCoachIconProvider"))
        assertTrue(src("core/util/SharkStudioBackgroundHelper.kt").contains("SharkAiCoachIconProvider"))
        assertTrue(src("services/SharkMessagingService.kt").contains("SharkAiCoachIconProvider"))
        assertTrue(src("service/sync/DailyReviewWorker.kt").contains("SharkAiCoachIconProvider"))
        assertTrue(src("core/notification/ReflectionAlarmReceiver.kt").contains("SharkAiCoachIconProvider"))
        assertTrue(src("ui/screens/SharkAiScreen.kt").contains("SharkAiCoachAvatar"))
        assertTrue(src("ui/aichat/AiChatHubScreen.kt").contains("SharkAiCoachAvatar"))
        assertTrue(src("ui/coaching/DuolingoCoachingPathScreen.kt").contains("SharkAiCoachAvatar"))
        assertTrue(src("ui/zen/AiZenCoachScreen.kt").contains("SharkAiCoachAvatar"))
    }

    @Test
    fun crashlyticsPlugin_appliedWhenSdkPresent() {
        val rootGradle = File("../build.gradle.kts").readText()
        val appGradle = File("build.gradle.kts").readText()
        if (appGradle.contains("firebase-crashlytics")) {
            assertTrue(
                "Root build.gradle.kts must declare com.google.firebase.crashlytics plugin",
                rootGradle.contains("com.google.firebase.crashlytics")
            )
            assertTrue(
                "app/build.gradle.kts must apply com.google.firebase.crashlytics plugin to generate Build ID",
                appGradle.contains("id(\"com.google.firebase.crashlytics\")")
            )
        }
    }
}
