package com.ioslauncher.launcher.util

import org.junit.Assert.assertEquals
import org.junit.Test

class MotionDurationTest {

    @Test
    fun reducedMotionZerosTheDuration() {
        assertEquals(0L, Motion.duration(220L, animationScale = 1f, reduced = true))
        assertEquals(0L, Motion.duration(220L, animationScale = 0f, reduced = false))
    }

    @Test
    fun animationScaleStretchesTheDuration() {
        assertEquals(220L, Motion.duration(220L, animationScale = 1f, reduced = false))
        assertEquals(297L, Motion.duration(220L, animationScale = 1.35f, reduced = false))
    }
}
