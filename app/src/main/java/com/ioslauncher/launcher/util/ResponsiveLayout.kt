package com.ioslauncher.launcher.util

import android.content.Context
import android.view.View
import android.view.ViewGroup
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Tablet-aware layout sizing.
 *
 * Phones keep the historic fixed grid (preference columns x 6 rows) and
 * full-width sheets. On tablets (smallest width >= 600dp) the grid grows
 * with the current orientation so cells stay roughly 140dp, and sheets,
 * settings, the widget page, folders and the dock are centred within a
 * sensible maximum width instead of stretching edge to edge.
 */
object ResponsiveLayout {

    private const val TABLET_MIN_SMALLEST_WIDTH_DP = 600

    /**
     * The Yoga Book (and iPads) report ~806dp smallest width. Targeting
     * ~140dp cells gives 6 columns in portrait, 8 (capped) in landscape.
     */
    private const val TARGET_CELL_DP = 140f

    fun isTablet(context: Context): Boolean =
        context.resources.configuration.smallestScreenWidthDp >= TABLET_MIN_SMALLEST_WIDTH_DP

    fun effectiveColumns(context: Context, preferred: Int): Int {
        val pref = preferred.coerceIn(3, 8)
        if (!isTablet(context)) return pref
        val byWidth = (context.resources.configuration.screenWidthDp / TARGET_CELL_DP)
            .roundToInt()
        return byWidth.coerceIn(max(pref, 6), 8)
    }

    fun effectiveRows(context: Context): Int {
        if (!isTablet(context)) return 6
        // 96dp dock shelf plus a little breathing room.
        val usable = context.resources.configuration.screenHeightDp - 120
        return (usable / TARGET_CELL_DP).roundToInt().coerceIn(6, 9)
    }

    /** Side padding (px) that centres content of [maxWidthDp] on tablets. */
    fun centeredSidePaddingPx(context: Context, maxWidthDp: Int, minPaddingDp: Float): Int {
        val minPx = (minPaddingDp * context.resources.displayMetrics.density).toInt()
        if (!isTablet(context)) return minPx
        val extraDp = ((context.resources.configuration.screenWidthDp - maxWidthDp) / 2f)
            .coerceAtLeast(minPaddingDp)
        return (extraDp * context.resources.displayMetrics.density).toInt()
    }

    /** Centres [view]'s content by padding its start/end (keeps top/bottom). */
    fun applyCenteredPadding(view: View, maxWidthDp: Int, minPaddingDp: Float) {
        val side = centeredSidePaddingPx(view.context, maxWidthDp, minPaddingDp)
        view.setPaddingRelative(side, view.paddingTop, side, view.paddingBottom)
    }

    /** Centres [view] itself by growing its start/end margins (never shrinks). */
    fun applyCenteredMargins(view: View, maxWidthDp: Int, minMarginDp: Float) {
        val params = view.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        val side = centeredSidePaddingPx(view.context, maxWidthDp, minMarginDp)
        params.marginStart = max(params.marginStart, side)
        params.marginEnd = max(params.marginEnd, side)
        view.layoutParams = params
    }
}
