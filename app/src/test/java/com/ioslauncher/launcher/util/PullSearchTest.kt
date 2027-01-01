package com.ioslauncher.launcher.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PullSearchTest {

    @Test
    fun startsOnlyOnADownwardPullPastSlop() {
        assertFalse(PullSearch.shouldStart(dx = 0f, dy = 8f, slop = 16f))
        assertFalse(PullSearch.shouldStart(dx = 40f, dy = 20f, slop = 16f))
        assertTrue(PullSearch.shouldStart(dx = 6f, dy = 28f, slop = 16f))
    }

    @Test
    fun shortPullCancelsAndLongPullCommits() {
        assertFalse(
            PullSearch.shouldCommit(
                dy = 40f,
                velocityY = 200f,
                thresholdPx = 96f,
                flingVelocity = 1200f
            )
        )
        assertTrue(
            PullSearch.shouldCommit(
                dy = 120f,
                velocityY = 0f,
                thresholdPx = 96f,
                flingVelocity = 1200f
            )
        )
        assertTrue(
            PullSearch.shouldCommit(
                dy = 50f,
                velocityY = 1600f,
                thresholdPx = 96f,
                flingVelocity = 1200f
            )
        )
    }

    @Test
    fun progressIsClamped() {
        assertTrue(PullSearch.progress(-10f, 100f) == 0f)
        assertTrue(PullSearch.progress(50f, 100f) == 0.5f)
        assertTrue(PullSearch.progress(180f, 100f) == 1f)
    }
}
