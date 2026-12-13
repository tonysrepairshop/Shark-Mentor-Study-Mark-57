package com.example.sharkmentor

import com.example.sharkmentor.core.data.ThemePalette
import com.example.sharkmentor.core.timer.TimerMode
import com.example.sharkmentor.core.timer.TimerPhase
import com.example.sharkmentor.core.timer.TimerState
import com.example.sharkmentor.ui.screens.formatCompactFocusDuration
import com.example.sharkmentor.ui.screens.pdf.PdfViewportZoomMath
import com.example.sharkmentor.ui.theme.SharkProThemeAccess
import com.example.sharkmentor.ui.theme.ThemeSurfaceTexture
import com.example.sharkmentor.ui.theme.computeCenterCropSrc
import com.example.sharkmentor.ui.viewmodel.TimerViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Mark91PdfZoomAndThemeTest {

    @Test
    fun allFourProSignatureThemesHaveCompleteStudioAssetSetsAndPlainVariantsStayFlat() {
        val signatureThemes = listOf(
            ThemePalette.OCEAN,
            ThemePalette.PAPER,
            ThemePalette.CHRISTMAS,
            ThemePalette.OBSIDIAN,
        )
        assertEquals(signatureThemes, SharkProThemeAccess.signaturePalettes)

        signatureThemes.forEach { palette ->
            assertTrue("$palette must be Pro", SharkProThemeAccess.isProTheme(palette))
            assertNotNull("$palette bg", ThemeSurfaceTexture.backgroundTextureRes(palette))
            assertNotNull("$palette card", ThemeSurfaceTexture.elevatedSurfaceTextureRes(palette))
            assertNotNull("$palette button", ThemeSurfaceTexture.buttonTextureRes(palette))
            assertNotNull("$palette logo", ThemeSurfaceTexture.logoEmblemRes(palette))
            assertTrue(ThemeSurfaceTexture.buttonAlpha(palette) > 0.8f)
        }

        val plainVariants = listOf(
            ThemePalette.SOOTY,
            ThemePalette.COFFEE,
            ThemePalette.RAINY,
            ThemePalette.FOREST,
            ThemePalette.DREAMS,
            ThemePalette.SAKURA,
            ThemePalette.AUTUMN,
            ThemePalette.BLUEBERRY,
        )
        plainVariants.forEach { palette ->
            assertFalse("$palette must not be Pro", SharkProThemeAccess.isProTheme(palette))
            assertNull(ThemeSurfaceTexture.backgroundTextureRes(palette))
            assertNull(ThemeSurfaceTexture.buttonTextureRes(palette))
            assertNull(ThemeSurfaceTexture.logoEmblemRes(palette))
        }
    }

    @Test
    fun themeBackgroundAlphaRespectsLightAndDarkContrastSafety() {
        // Paper artwork is light -> full alpha in Light mode, gentle watermark in Dark mode
        assertTrue(ThemeSurfaceTexture.backgroundAlpha(ThemePalette.PAPER, isDarkSurface = false) > 0.85f)
        assertTrue(ThemeSurfaceTexture.backgroundAlpha(ThemePalette.PAPER, isDarkSurface = true) <= 0.15f)

        // Obsidian & Ocean artwork are dark -> full alpha in Dark mode, gentle watermark in Light mode
        assertTrue(ThemeSurfaceTexture.backgroundAlpha(ThemePalette.OBSIDIAN, isDarkSurface = true) > 0.85f)
        assertTrue(ThemeSurfaceTexture.backgroundAlpha(ThemePalette.OBSIDIAN, isDarkSurface = false) <= 0.15f)
        assertTrue(ThemeSurfaceTexture.backgroundAlpha(ThemePalette.OCEAN, isDarkSurface = true) > 0.85f)
        assertTrue(ThemeSurfaceTexture.backgroundAlpha(ThemePalette.CHRISTMAS, isDarkSurface = true) > 0.85f)
    }

    @Test
    fun centerCropMathPreservesAspectWithoutOverflow() {
        val (offsetWide, sizeWide) = computeCenterCropSrc(720, 1280, 1000f, 300f)
        assertEquals(0, offsetWide.x)
        assertTrue(offsetWide.y > 0)
        assertEquals(720, sizeWide.width)
        assertTrue(sizeWide.height in 1..1280)

        val (offsetTall, sizeTall) = computeCenterCropSrc(800, 260, 400f, 400f)
        assertTrue(offsetTall.x > 0)
        assertEquals(0, offsetTall.y)
        assertEquals(260, sizeTall.height)
        assertTrue(sizeTall.width in 1..800)
    }

    @Test
    fun pdfZoomSupportsZoomOutBelow100PercentAndUpTo400Percent() {
        assertEquals(0.45f, PdfViewportZoomMath.clampZoom(0.20f), 0.001f)
        assertEquals(4.0f, PdfViewportZoomMath.clampZoom(8.0f), 0.001f)

        // Zooming out below 100% shrinks real layout width fraction while keeping graphicsLayer scale at 1.0f
        assertEquals(0.60f, PdfViewportZoomMath.pageWidthFraction(0.60f), 0.001f)
        assertEquals(1.0f, PdfViewportZoomMath.graphicsLayerScale(0.60f), 0.001f)
        assertTrue(PdfViewportZoomMath.isZoomedOut(0.60f))
        assertFalse(PdfViewportZoomMath.isZoomedIn(0.60f))

        // Stepping out from 100% goes below 100% instead of locking at 100%
        val steppedOut = PdfViewportZoomMath.stepZoomOut(1.0f)
        assertTrue("Expected < 1.0f, got $steppedOut", steppedOut < 0.90f)
        assertTrue(steppedOut >= PdfViewportZoomMath.MIN_ZOOM)
    }

    @Test
    fun pdfFocalPanClampsAndSplitsVerticalOverflowForContinuousPageScrolling() {
        // Below or at 100% pan always resets cleanly to origin
        val (zeroX, zeroY) = PdfViewportZoomMath.computeFocalPan(
            currentScale = 1.0f,
            newScale = 0.70f,
            currentPanX = 50f,
            currentPanY = 50f,
            panDeltaX = 10f,
            panDeltaY = 10f,
            centroidX = 500f,
            centroidY = 500f,
            viewportWidth = 1000f,
            viewportHeight = 2000f,
        )
        assertEquals(0f, zeroX, 0.001f)
        assertEquals(0f, zeroY, 0.001f)

        // Zoomed to 2.0x on 1000x2000 viewport -> maxX = 500, maxY = 1000
        val (clampedY, overflowY) = PdfViewportZoomMath.applyVerticalPanWithOverflow(
            currentPanY = 950f,
            deltaY = 120f,
            scale = 2.0f,
            viewportHeight = 2000f,
        )
        assertEquals(1000f, clampedY, 0.001f)
        assertEquals(70f, overflowY, 0.001f)

        // Double-tap resets from zoomed-out and zoomed-in, zooms to 2.0x from 100%
        assertEquals(1.0f, PdfViewportZoomMath.nextDoubleTapZoom(0.65f), 0.001f)
        assertEquals(2.0f, PdfViewportZoomMath.nextDoubleTapZoom(1.0f), 0.001f)
        assertEquals(1.0f, PdfViewportZoomMath.nextDoubleTapZoom(2.2f), 0.001f)

        // Dynamic crisp DPI tiers scale up for zoomed pages
        assertEquals(1120, PdfViewportZoomMath.targetRenderWidthPx(1.0f))
        assertEquals(1720, PdfViewportZoomMath.targetRenderWidthPx(1.8f))
        assertEquals(2240, PdfViewportZoomMath.targetRenderWidthPx(3.0f))
    }

    @Test
    fun initialFocusPageRestoresSavedModeAndPrioritizesActiveRunningSession() {
        val stopwatchIdx = TimerMode.entries.indexOf(TimerMode.STOPWATCH)
        val block90Idx = TimerMode.entries.indexOf(TimerMode.BLOCK_90)
        val pomodoroIdx = TimerMode.entries.indexOf(TimerMode.POMODORO)

        assertEquals(pomodoroIdx, TimerViewModel.resolveInitialFocusPageIndex("POMODORO"))
        assertEquals(block90Idx, TimerViewModel.resolveInitialFocusPageIndex("BLOCK_90"))
        assertEquals(stopwatchIdx, TimerViewModel.resolveInitialFocusPageIndex("STOPWATCH"))
        // Never restore BREAK as default landing page when idle
        assertEquals(stopwatchIdx, TimerViewModel.resolveInitialFocusPageIndex("BREAK"))
        assertEquals(stopwatchIdx, TimerViewModel.resolveInitialFocusPageIndex(null))

        // Active running timer always wins over saved preference
        val activeBlockState = TimerState(currentMode = TimerMode.BLOCK_90, timerPhase = TimerPhase.FOCUSING)
        assertEquals(block90Idx, TimerViewModel.resolveInitialFocusPageIndex("POMODORO", activeBlockState))
    }

    @Test
    fun compactFocusDurationFormatsCleanlyInTurkish() {
        assertEquals("0dk", formatCompactFocusDuration(0))
        assertEquals("45dk", formatCompactFocusDuration(45))
        assertEquals("2s", formatCompactFocusDuration(120))
        assertEquals("2s 15dk", formatCompactFocusDuration(135))
    }
}
