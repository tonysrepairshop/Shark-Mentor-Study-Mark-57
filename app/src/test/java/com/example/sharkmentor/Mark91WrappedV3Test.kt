package com.example.sharkmentor

import com.example.sharkmentor.core.wrapped.SharkWrappedEngine
import com.example.sharkmentor.core.wrapped.WrappedLeagueSnapshot
import com.example.sharkmentor.core.wrapped.WrappedPosterTheme
import com.example.sharkmentor.core.wrapped.WrappedSessionRecord
import com.example.sharkmentor.core.wrapped.WrappedStoryPlaybackMachine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class Mark91WrappedV3Test {

    private val tz: ZoneId = ZoneId.of("Europe/Istanbul")

    private fun epoch(date: LocalDate, hour: Int, minute: Int): Long =
        LocalDateTime.of(date.year, date.monthValue, date.dayOfMonth, hour, minute)
            .atZone(tz)
            .toInstant()
            .toEpochMilli()

    @Test
    fun playbackMachinePreventsCascadeSkipAndRespectsQuizAndBounds() {
        assertEquals(10, WrappedStoryPlaybackMachine.TOTAL_SLIDES)
        assertEquals(0, WrappedStoryPlaybackMachine.prevIndex(0))
        assertEquals(1, WrappedStoryPlaybackMachine.nextIndex(0))
        assertEquals(9, WrappedStoryPlaybackMachine.nextIndex(9))
        assertEquals(9, WrappedStoryPlaybackMachine.jumpTo(42))
        assertEquals(0, WrappedStoryPlaybackMachine.jumpTo(-5))

        // Must NEVER advance if animation was cancelled or only partially completed
        assertFalse(
            WrappedStoryPlaybackMachine.canAdvanceAfterAnimation(
                current = 0,
                animatedProgress = 1.0f,
                finishedNaturally = false,
                isPaused = false,
            )
        )
        assertFalse(
            WrappedStoryPlaybackMachine.canAdvanceAfterAnimation(
                current = 0,
                animatedProgress = 0.72f,
                finishedNaturally = true,
                isPaused = false,
            )
        )

        // Must NOT advance while paused or waiting for interactive Mini-Quiz on slide 3
        assertFalse(
            WrappedStoryPlaybackMachine.canAdvanceAfterAnimation(
                current = 2,
                animatedProgress = 1.0f,
                finishedNaturally = true,
                isPaused = true,
            )
        )
        assertFalse(
            WrappedStoryPlaybackMachine.canAdvanceAfterAnimation(
                current = WrappedStoryPlaybackMachine.QUIZ_SLIDE_INDEX,
                animatedProgress = 1.0f,
                finishedNaturally = true,
                isPaused = false,
                isQuizWaitingForAnswer = true,
            )
        )
        // Once quiz is answered, slide 3 may advance naturally
        assertTrue(
            WrappedStoryPlaybackMachine.canAdvanceAfterAnimation(
                current = WrappedStoryPlaybackMachine.QUIZ_SLIDE_INDEX,
                animatedProgress = 1.0f,
                finishedNaturally = true,
                isPaused = false,
                isQuizWaitingForAnswer = false,
            )
        )
        // Finale slide (index 9) never auto-advances past end
        assertFalse(
            WrappedStoryPlaybackMachine.canAdvanceAfterAnimation(
                current = WrappedStoryPlaybackMachine.FINALE_SLIDE_INDEX,
                animatedProgress = 1.0f,
                finishedNaturally = true,
                isPaused = false,
            )
        )
    }

    @Test
    fun aggregateYearSummaryBuildsAllWrappedV3StoryFields() {
        val sessions = listOf(
            WrappedSessionRecord("s1", epoch(LocalDate.of(2026, 2, 10), 21, 0), 5400L, "Matematik", "90 Dk"),
            WrappedSessionRecord("s2", epoch(LocalDate.of(2026, 5, 18), 10, 0), 7200L, "Matematik", "Kronometre"),
            WrappedSessionRecord("s3", epoch(LocalDate.of(2026, 5, 18), 16, 0), 3600L, "Fizik", "Pomodoro"),
            WrappedSessionRecord("s4", epoch(LocalDate.of(2026, 10, 4), 22, 30), 4800L, "Kimya", "Kronometre"),
            WrappedSessionRecord("s5", epoch(LocalDate.of(2026, 11, 20), 20, 0), 3000L, "Biyoloji", "Pomodoro"),
        )

        val summary = SharkWrappedEngine.aggregateYearSummary(
            year = 2026,
            rawSessions = sessions,
            leagueSnapshot = WrappedLeagueSnapshot(
                totalFocusSeconds = 24_000L,
                weeklyFocusSeconds = 7_200L,
                streakDays = 19,
                mentorPoints = 640,
                tierTitle = "Büyük Beyaz",
                unlockedBadgesCount = 9,
                syncedFromCloud = true,
            ),
            targetExam = "YKS Sayısal",
            primaryFallbackSubject = "Matematik",
            examCount = 6,
            examNetDelta = 14.5,
            bestExamNet = 98.75,
            conqueredErrorCount = 44,
            totalLoggedErrorCount = 50,
            zoneId = tz,
        )

        assertEquals(4, WrappedPosterTheme.entries.size)
        assertTrue(summary.firstSessionDateLabel.isNotBlank())
        assertTrue(summary.realWorldComparison.isNotBlank())
        assertNotNull(summary.goldenDay)
        assertEquals(180, summary.goldenDay?.minutes)
        assertEquals(3, summary.studyEras.size)

        val quiz = summary.subjectQuiz
        assertNotNull(quiz)
        assertEquals(3, quiz!!.options.size)
        assertTrue(quiz.correctIndex in quiz.options.indices)
        assertEquals(summary.topSubject, quiz.options[quiz.correctIndex])
        assertTrue(summary.leagueComparisonSummary.isNotBlank())
    }

    @Test
    fun wrappedScreenGuardsHoldAndContainsNoTtsAudioSummary() {
        val screenSrc = File("src/main/java/com/example/sharkmentor/ui/screens/wrapped/SharkWrappedScreen.kt").readText()
        assertTrue(
            "SharkWrappedScreen must snap progress to 0f before starting each slide animation",
            screenSrc.contains("slideProgress.snapTo(0f)")
        )
        assertTrue(
            "SharkWrappedScreen must delegate auto-advance gating to WrappedStoryPlaybackMachine",
            screenSrc.contains("WrappedStoryPlaybackMachine.canAdvanceAfterAnimation")
        )
        assertTrue(
            "SharkWrappedScreen must support selectable poster themes",
            screenSrc.contains("WrappedPosterTheme")
        )
        assertFalse(
            "User explicitly excluded Sesli Özet / TTS from Shark Wrapped",
            screenSrc.contains("TextToSpeech") || screenSrc.contains("Sesli Özet")
        )
    }

    @Test
    fun appleHigOverhaulGuardsHoldAcrossTargetScreens() {
        val pdfSrc = File("src/main/java/com/example/sharkmentor/ui/screens/pdf/PdfReaderActivity.kt").readText()
        assertFalse("PdfReaderActivity must not use legacy DropdownMenu", pdfSrc.contains("DropdownMenu("))
        assertTrue("PdfReaderActivity must use PdfOptionsBottomSheet", pdfSrc.contains("PdfOptionsBottomSheet("))

        val leagueSrc = File("src/main/java/com/example/sharkmentor/ui/screens/SharkLeagueScreen.kt").readText()
        assertFalse("SharkLeagueScreen must not use M3 TabRow", leagueSrc.contains("TabRow("))
        assertFalse("SharkLeagueScreen must not use legacy AlertDialog", leagueSrc.contains("AlertDialog("))

        val chatSrc = File("src/main/java/com/example/sharkmentor/ui/screens/leaguechat/LeagueChatScreen.kt").readText()
        assertFalse("LeagueChatScreen must not use legacy DropdownMenu", chatSrc.contains("DropdownMenu("))
        assertFalse("LeagueChatScreen must not use legacy AlertDialog", chatSrc.contains("AlertDialog("))

        val errorBankSrc = File("src/main/java/com/example/sharkmentor/ui/screens/ErrorBankScreen.kt").readText()
        assertFalse("ErrorBankScreen must not use legacy DropdownMenu", errorBankSrc.contains("DropdownMenu("))
        assertFalse("ErrorBankScreen must not use legacy AlertDialog", errorBankSrc.contains("AlertDialog("))

        val feynmanSrc = File("src/main/java/com/example/sharkmentor/ui/screens/notes/FeynmanStudioView.kt").readText()
        assertFalse("FeynmanStudioView must not contain raw Unicode checkmark", feynmanSrc.contains("✓"))

        val aiSrc = File("src/main/java/com/example/sharkmentor/ui/screens/SharkAiScreen.kt").readText()
        assertFalse("SharkAiScreen must not use legacy DropdownMenu", aiSrc.contains("DropdownMenu("))
        assertFalse("SharkAiScreen must not use legacy AlertDialog", aiSrc.contains("AlertDialog("))
        assertTrue("SharkAiScreen must use Apple AiMessageActionSheet", aiSrc.contains("AiMessageActionSheet("))
    }
}
