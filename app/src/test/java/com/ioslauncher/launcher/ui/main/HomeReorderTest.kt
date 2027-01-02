package com.ioslauncher.launcher.ui.main

import com.ioslauncher.launcher.util.HomeReorder
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeReorderTest {

    @Test
    fun neighboursShiftTowardTheVacatedSlot() {
        assertEquals(-1, HomeReorder.shift(from = 1, hover = 4, index = 2))
        assertEquals(-1, HomeReorder.shift(from = 1, hover = 4, index = 4))
        assertEquals(0, HomeReorder.shift(from = 1, hover = 4, index = 0))
        assertEquals(1, HomeReorder.shift(from = 4, hover = 1, index = 1))
        assertEquals(0, HomeReorder.shift(from = 2, hover = 2, index = 3))
    }
}
