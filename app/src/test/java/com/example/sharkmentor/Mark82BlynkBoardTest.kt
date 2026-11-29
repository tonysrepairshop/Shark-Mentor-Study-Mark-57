package com.example.sharkmentor

import com.example.sharkmentor.data.dashboard.DashboardLayoutState
import com.example.sharkmentor.data.dashboard.DashboardWidgetPlacement
import com.example.sharkmentor.data.dashboard.DashboardWidgetSize
import com.example.sharkmentor.data.dashboard.DashboardWidgetType
import com.example.sharkmentor.data.dashboard.GridBoardLayoutEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Mark82BlynkBoardTest {

    @Test
    fun freshBoardStartsEmptyWhenEmptyWhenBlankIsTrue() {
        val blank = DashboardLayoutState.deserialize(raw = null, emptyWhenBlank = true)
        assertTrue(blank.visiblePlacements.isEmpty())
        assertEquals(DashboardWidgetType.entries.size, blank.hiddenPlacements.size)
    }

    @Test
    fun coachingWidgetsAreStrictlyHiddenWhenCoachingModeIsOff() {
        val starter = DashboardLayoutState(placements = DashboardLayoutState.defaultPlacements())
        val visibleOff = starter.visiblePlacementsFor(coachingEnabled = false)
        assertFalse(visibleOff.any { it.type == DashboardWidgetType.COACHING_ROADMAP })
        assertFalse(visibleOff.any { it.type == DashboardWidgetType.NEXT_COACHING_TASK })

        val hiddenOff = DashboardLayoutState(placements = DashboardLayoutState.emptyPlacements())
            .hiddenPlacementsFor(coachingEnabled = false)
        assertFalse(hiddenOff.any { it.type == DashboardWidgetType.COACHING_ROADMAP })
        assertFalse(hiddenOff.any { it.type == DashboardWidgetType.NEXT_COACHING_TASK })

        val visibleOn = starter.visiblePlacementsFor(coachingEnabled = true)
        assertTrue(visibleOn.any { it.type == DashboardWidgetType.COACHING_ROADMAP })
        assertTrue(visibleOn.any { it.type == DashboardWidgetType.NEXT_COACHING_TASK })
    }

    @Test
    fun blynkGridMoveAndResizeNeverOverlapAnyWidgets() {
        var state = DashboardLayoutState(placements = DashboardLayoutState.emptyPlacements())
        state = state.toggleWidget(DashboardWidgetType.LIVE_TIMER, gridCols = 4)
        state = state.toggleWidget(DashboardWidgetType.ERROR_BANK, gridCols = 4)
        state = state.toggleWidget(DashboardWidgetType.LIBRARY_BOOKS, gridCols = 4)

        // Move LIBRARY_BOOKS on top of LIVE_TIMER at (0, 0) -> collision solver must push LIVE_TIMER cleanly down!
        state = state.moveOnGrid(DashboardWidgetType.LIBRARY_BOOKS, targetX = 0, targetY = 0, gridCols = 4)
        val lib = state.visiblePlacements.first { it.type == DashboardWidgetType.LIBRARY_BOOKS }
        assertEquals(0, lib.gridX)
        assertEquals(0, lib.gridY)

        // Resize LIBRARY_BOOKS to 4x3 -> must resolve all collisions cleanly
        state = state.resizeOnGrid(DashboardWidgetType.LIBRARY_BOOKS, colSpan = 4, rowSpan = 3, gridCols = 4)
        val resizedLib = state.visiblePlacements.first { it.type == DashboardWidgetType.LIBRARY_BOOKS }
        assertEquals(4, resizedLib.colSpan)
        assertEquals(3, resizedLib.rowSpan)
        assertEquals(DashboardWidgetSize.WIDE_2X3, resizedLib.size)

        // Pairwise zero-overlap invariant
        val visible = state.visiblePlacements
        for (i in visible.indices) {
            for (j in (i + 1) until visible.size) {
                assertFalse(
                    "Overlap detected between ${visible[i].type} and ${visible[j].type}",
                    GridBoardLayoutEngine.overlaps(visible[i], visible[j])
                )
            }
        }

        // V2 serialization round-trip preserves exact 2D coordinates & spans
        val raw = DashboardLayoutState.serialize(state)
        val restored = DashboardLayoutState.deserialize(raw)
        val restoredLib = restored.visiblePlacements.first { it.type == DashboardWidgetType.LIBRARY_BOOKS }
        assertEquals(0, restoredLib.gridX)
        assertEquals(0, restoredLib.gridY)
        assertEquals(4, restoredLib.colSpan)
        assertEquals(3, restoredLib.rowSpan)
    }
}
