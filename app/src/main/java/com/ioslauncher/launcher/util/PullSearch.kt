package com.ioslauncher.launcher.util

import kotlin.math.abs

/**
 * Commit rules for the home-screen pull-down search gesture.
 *
 * Inspired by Apple's Spotlight pull-down (Open UI 1962132772): the drag
 * tracks the finger, a short pull cancels, and a committed pull opens search.
 */
object PullSearch {

    fun shouldStart(dx: Float, dy: Float, slop: Float): Boolean {
        if (dy <= slop) return false
        return dy > abs(dx) * 1.2f
    }

    fun progress(dy: Float, rangePx: Float): Float {
        if (rangePx <= 0f) return 0f
        return (dy / rangePx).coerceIn(0f, 1f)
    }

    fun shouldCommit(
        dy: Float,
        velocityY: Float,
        thresholdPx: Float,
        flingVelocity: Float
    ): Boolean {
        if (dy >= thresholdPx) return true
        return dy >= thresholdPx * 0.45f && velocityY >= flingVelocity
    }
}
