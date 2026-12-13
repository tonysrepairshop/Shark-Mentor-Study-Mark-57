package com.example.sharkmentor

import com.example.sharkmentor.core.data.ThemePalette
import com.example.sharkmentor.core.wrapped.SharkWrappedEngine
import com.example.sharkmentor.core.wrapped.StudyPersona
import com.example.sharkmentor.core.wrapped.WrappedVisibilityWindow
import com.example.sharkmentor.ui.theme.ThemeSurfaceTexture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class Mark90WrappedAndThemeTest {

    @Test
    fun wrappedVisibilityFollowsDecemberHomeJanuaryProfileThenHidden() {
        val dec = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 15) }
        val jan = Calendar.getInstance().apply { set(2027, Calendar.JANUARY, 12) }
        val mar = Calendar.getInstance().apply { set(2027, Calendar.MARCH, 5) }

        assertEquals(WrappedVisibilityWindow.HOME_BANNER_DECEMBER, SharkWrappedEngine.getVisibilityWindow(dec))
        assertEquals(WrappedVisibilityWindow.PROFILE_ONLY_JANUARY, SharkWrappedEngine.getVisibilityWindow(jan))
        assertEquals(WrappedVisibilityWindow.HIDDEN, SharkWrappedEngine.getVisibilityWindow(mar))
        assertEquals(WrappedVisibilityWindow.HOME_BANNER_DECEMBER, SharkWrappedEngine.getVisibilityWindow(mar, previewOverride = true))

        assertEquals(2026, SharkWrappedEngine.resolveWrappedYear(dec))
        assertEquals(2026, SharkWrappedEngine.resolveWrappedYear(jan))
    }

    @Test
    fun anonymousSharkTwinIsPrivacySafeAndDeterministic() {
        val twinA = SharkWrappedEngine.computeAnonymousSharkTwin(
            targetExam = "YKS",
            topSubject = "Matematik",
            secondSubject = "Fizik",
            persona = StudyPersona.NIGHT_SHARK,
            totalFocusMinutes = 6000,
        )
        val twinB = SharkWrappedEngine.computeAnonymousSharkTwin(
            targetExam = "YKS",
            topSubject = "Matematik",
            secondSubject = "Fizik",
            persona = StudyPersona.NIGHT_SHARK,
            totalFocusMinutes = 6000,
        )
        assertEquals(twinA, twinB)
        assertTrue(twinA.codename.contains("#"))
        assertTrue(twinA.compatibilityPercent in 88..98)
        assertEquals(listOf("Matematik", "Fizik"), twinA.sharedSubjects)
        assertFalse(twinA.codename.contains("@"))
    }

    @Test
    fun tactileTexturesApplyOnlyToSignatureThemesAndStayFlatForPlainVariants() {
        assertNotNull(ThemeSurfaceTexture.backgroundTextureRes(ThemePalette.PAPER))
        assertNotNull(ThemeSurfaceTexture.elevatedSurfaceTextureRes(ThemePalette.PAPER))
        assertNotNull(ThemeSurfaceTexture.backgroundTextureRes(ThemePalette.OCEAN))
        assertNotNull(ThemeSurfaceTexture.backgroundTextureRes(ThemePalette.CHRISTMAS))
        assertNotNull(ThemeSurfaceTexture.backgroundTextureRes(ThemePalette.OBSIDIAN))

        assertNull(ThemeSurfaceTexture.backgroundTextureRes(ThemePalette.SOOTY))
        assertNull(ThemeSurfaceTexture.backgroundTextureRes(ThemePalette.FOREST))
        assertNull(ThemeSurfaceTexture.backgroundTextureRes(ThemePalette.COFFEE))
        assertNull(ThemeSurfaceTexture.backgroundTextureRes(ThemePalette.RAINY))
    }
}
