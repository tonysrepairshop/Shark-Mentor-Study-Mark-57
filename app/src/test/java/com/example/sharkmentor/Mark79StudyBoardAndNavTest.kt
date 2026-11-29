package com.example.sharkmentor

import com.example.sharkmentor.data.dashboard.DashboardBoardSurface
import com.example.sharkmentor.data.dashboard.DashboardLayoutState
import com.example.sharkmentor.data.dashboard.DashboardWidgetSize
import com.example.sharkmentor.data.dashboard.DashboardWidgetType
import com.example.sharkmentor.ui.navigation.Screen
import com.example.sharkmentor.ui.navigation.SmartNavigationResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Mark79StudyBoardAndNavTest {

    @Test
    fun bottomBarCentersSharkAndPlacesPlanlarLast() {
        val items = Screen.bottomBarItems
        assertEquals(5, items.size)
        assertEquals(Screen.DashboardHome, items[0])
        assertEquals(Screen.Focus, items[1])
        assertEquals(Screen.Shark, items[2])
        assertEquals(Screen.Notes, items[3])
        assertEquals(Screen.Dashboard, items[4])
    }

    @Test
    fun smartNavigationResolverMapsCrossTabShortcutsCleanlyWithoutStacking() {
        val lib = SmartNavigationResolver.resolve(SmartNavigationResolver.ROUTE_PLANS_LIBRARY)
        assertTrue(lib.isPrimaryTab)
        assertEquals(Screen.Dashboard.route, lib.route)
        assertEquals("LIBRARY", lib.plansModuleName)

        val roadmap = SmartNavigationResolver.resolve(SmartNavigationResolver.ROUTE_COACHING_ROADMAP)
        assertTrue(roadmap.isPrimaryTab)
        assertEquals(Screen.Focus.route, roadmap.route)
        assertTrue(roadmap.openCoachingPath)

        val errBank = SmartNavigationResolver.resolve(Screen.ErrorBank.route)
        assertTrue(errBank.isPrimaryTab)
        assertEquals(Screen.Notes.route, errBank.route)
        assertEquals("ERRORS", errBank.studioTabName)

        val plans = SmartNavigationResolver.resolve(Screen.Dashboard.route)
        assertTrue(plans.isPrimaryTab)
        assertEquals(Screen.Dashboard.route, plans.route)
        assertEquals("PLANS", plans.plansModuleName)

        val detail = SmartNavigationResolver.resolve(Screen.DetailedAnalytics.route)
        assertFalse(detail.isPrimaryTab)
        assertEquals(Screen.DetailedAnalytics.route, detail.route)
    }

    @Test
    fun studyBoardSupportsFivePrecisionSizesLegacyMigrationFourteenWidgetsAndTextures() {
        assertEquals(5, DashboardWidgetSize.entries.size)
        assertTrue(DashboardWidgetType.entries.size >= 15)
        assertEquals(3, DashboardBoardSurface.entries.size)

        // Legacy Mark 77/78 serialization migrates cleanly into new 5-step grid footprints
        val migrated = DashboardLayoutState.deserialize(
            raw = "hero_focus:LARGE:1;error_bank:SMALL:1;live_timer:MEDIUM:1",
            boardSurfaceRaw = "line_grid",
            stickyNote = "Türev tekrarı unutma!"
        )
        assertEquals(DashboardBoardSurface.LINE_GRID, migrated.boardSurface)
        assertEquals("Türev tekrarı unutma!", migrated.stickyNoteText)
        assertEquals(
            DashboardWidgetSize.WIDE_2X3,
            migrated.placements.first { it.type == DashboardWidgetType.HERO_FOCUS }.size
        )
        assertEquals(
            DashboardWidgetSize.MINI_1X1,
            migrated.placements.first { it.type == DashboardWidgetType.ERROR_BANK }.size
        )
        assertEquals(
            DashboardWidgetSize.CARD_2X2,
            migrated.placements.first { it.type == DashboardWidgetType.LIVE_TIMER }.size
        )
        // New widgets (like COACHING_ROADMAP & STICKY_NOTE) are normalized into state automatically
        assertTrue(migrated.placements.any { it.type == DashboardWidgetType.COACHING_ROADMAP })
        assertTrue(migrated.placements.any { it.type == DashboardWidgetType.STICKY_NOTE })
    }

    @Test
    fun nestedScaffoldsAndMainScreenPreventDoubleTopAndBottomInsets() {
        fun findSource(relPath: String): File {
            val f = listOf(File(relPath), File("app/$relPath")).firstOrNull { it.exists() }
            assertNotNull("Missing source file: $relPath", f)
            return f!!
        }

        val mainSrc = findSource("src/main/java/com/example/sharkmentor/ui/MainScreen.kt").readText()
        assertTrue("MainScreen must consume applied Scaffold insets", mainSrc.contains(".consumeWindowInsets("))

        val plansSrc = findSource("src/main/java/com/example/sharkmentor/ui/screens/PlansScreen.kt").readText()
        assertTrue("PlansScreen nested Scaffold must zero contentWindowInsets", plansSrc.contains("contentWindowInsets = WindowInsets(0, 0, 0, 0)"))

        val planSrc = findSource("src/main/java/com/example/sharkmentor/ui/screens/plan/PlanScreen.kt").readText()
        assertTrue("PlanScreen nested Scaffold must zero contentWindowInsets", planSrc.contains("contentWindowInsets = WindowInsets(0, 0, 0, 0)"))

        val errSrc = findSource("src/main/java/com/example/sharkmentor/ui/screens/ErrorBankScreen.kt").readText()
        assertTrue("ErrorBankScreen nested Scaffold must zero contentWindowInsets", errSrc.contains("contentWindowInsets = WindowInsets(0, 0, 0, 0)"))
    }
}
