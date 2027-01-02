package com.ioslauncher.launcher.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeGridPackerTest {

    @Test
    fun mediumWidgetLeavesRoomForAppsBelow() {
        val clock = HomeWidget(
            id = "clock",
            kind = HomeWidget.KIND_BUILTIN,
            builtin = "clock",
            size = WidgetSize.MEDIUM,
            row = 0,
            col = 0
        )
        val apps = (1..10).map { "app$it" }
        val packed = HomeGridPacker.packPage(4, 6, listOf(clock), apps)
        val widget = packed.placements.first { it.widgetId == "clock" }
        assertEquals(0, widget.row)
        assertEquals(4, widget.spanX)
        assertEquals(2, widget.spanY)
        assertEquals(10, packed.consumedApps)
        assertTrue(packed.placements.filter { it.widgetId == null }.all { it.row >= 2 })
    }

    @Test
    fun smallWidgetsSitSideBySide() {
        val weather = HomeWidget("w", HomeWidget.KIND_BUILTIN, "weather", size = WidgetSize.SMALL, row = 2, col = 0)
        val battery = HomeWidget("b", HomeWidget.KIND_BUILTIN, "battery", size = WidgetSize.SMALL, row = 2, col = 2)
        val packed = HomeGridPacker.packPage(4, 6, listOf(weather, battery), listOf("a"))
        val w = packed.placements.first { it.widgetId == "w" }
        val b = packed.placements.first { it.widgetId == "b" }
        assertEquals(0, w.col)
        assertEquals(2, b.col)
        assertEquals(2, w.spanX)
        assertEquals(1, packed.consumedApps)
    }

    @Test
    fun overlappingDropIsRejected() {
        val clock = HomeWidget("clock", HomeWidget.KIND_BUILTIN, "clock", size = WidgetSize.MEDIUM, row = 0, col = 0)
        assertFalse(
            HomeGridPacker.canPlace(4, 6, listOf(clock), "other", 0, 1, WidgetSize.SMALL)
        )
        assertTrue(
            HomeGridPacker.canPlace(4, 6, listOf(clock), "other", 0, 2, WidgetSize.SMALL)
        )
    }
}
