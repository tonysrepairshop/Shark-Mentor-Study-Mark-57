package com.example.sharkmentor

import com.example.sharkmentor.ui.components.ModernSegmentOption
import com.example.sharkmentor.ui.navigation.Screen
import com.example.sharkmentor.ui.theme.SharkShapes
import com.example.sharkmentor.ui.theme.Typography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Mark78ModernUiTest {

    @Test
    fun bottomBarFollowsFiveTabModernLimitWithErrorBankRoutePreserved() {
        val items = Screen.bottomBarItems
        assertEquals(5, items.size)
        assertEquals(
            listOf("Panel", "Masa", "Planlar", "Stüdyo", "Shark"),
            items.map { it.label }
        )
        // ErrorBank stays available for deep links and unified Stüdyo Hata tab
        assertEquals("error_bank", Screen.ErrorBank.route)
        assertFalse(items.contains(Screen.ErrorBank))
    }

    @Test
    fun typographyAndShapesProvide2026EditorialHierarchy() {
        // Editorial negative letter-spacing on headings
        assertTrue(Typography.displayLarge.letterSpacing.value < 0f)
        assertTrue(Typography.headlineLarge.letterSpacing.value < 0f)
        assertTrue(Typography.titleLarge.letterSpacing.value < 0f)

        // Comfortable body reading line-height > fontSize
        assertTrue(Typography.bodyLarge.lineHeight.value > Typography.bodyLarge.fontSize.value)
        assertTrue(Typography.bodyMedium.lineHeight.value > Typography.bodyMedium.fontSize.value)

        // Shapes are initialized cleanly
        assertNotNull(SharkShapes.small)
        assertNotNull(SharkShapes.medium)
        assertNotNull(SharkShapes.large)
        assertNotNull(SharkShapes.extraLarge)
    }

    @Test
    fun modernSegmentOptionCarriesBadgeCountCleanly() {
        val option = ModernSegmentOption(value = "ERRORS", label = "Hata", badgeCount = 7)
        assertEquals("ERRORS", option.value)
        assertEquals("Hata", option.label)
        assertEquals(7, option.badgeCount)
    }

    @Test
    fun dashboardScreenContainsNoLazySubcomposeLayoutsInsideIntrinsicRows() {
        val candidates = listOf(
            File("src/main/java/com/example/sharkmentor/ui/screens/DashboardScreen.kt"),
            File("app/src/main/java/com/example/sharkmentor/ui/screens/DashboardScreen.kt")
        )
        val dashboardFile = candidates.firstOrNull { it.exists() }
        assertNotNull("DashboardScreen.kt must exist for crash-regression audit", dashboardFile)
        val source = dashboardFile!!.readText()

        // Regression guard for Mark 77 startup crash:
        // LazyRow / LazyColumn / HorizontalPager / TabRow inside Row(Modifier.height(IntrinsicSize.Max))
        // throws IllegalStateException ("Asking for intrinsic measurements of SubcomposeLayout layouts is not supported").
        assertFalse(
            "DashboardScreen must NOT use LazyRow (use horizontalScroll Row instead to prevent IntrinsicSize.Max crash)",
            source.contains("LazyRow(")
        )
        assertFalse(
            "DashboardScreen must NOT use LazyColumn inside verticalScroll/IntrinsicSize",
            source.contains("LazyColumn(")
        )
        assertFalse(
            "DashboardScreen must NOT use TabRow inside widget cards",
            source.contains("TabRow(")
        )
    }
}
