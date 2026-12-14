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
 * full-width sheets. Tablets (smallest width >= 600dp) use the classic
 * iPad home-screen grid instead: a fixed 6x5 layout (30 icons per page)
 * in both orientations, so icons keep their positions when the device is
 * rotated, with larger iPad-sized icons whose rows spread over the full
 * height above the dock. Sheets, settings, the widget page, folders and
 * the dock are centred within a sensible maximum width instead of
 * stretching edge to edge.
 */
object ResponsiveLayout {

    private const val TABLET_MIN_SMALLEST_WIDTH_DP = 600

    /** Classic iPad home-screen grid: 6 columns x 5 rows, both orientations. */
    const val IPAD_COLUMNS = 6
    const val IPAD_ROWS = 5

    /** iPad app icons are drawn at 76pt (152px @2x asset), phones at ~60pt. */
    private const val TABLET_ICON_BASE_DP = 76f
    private const val PHONE_ICON_BASE_DP = 64f

    fun isTablet(context: Context): Boolean =
        context.resources.configuration.smallestScreenWidthDp >= TABLET_MIN_SMALLEST_WIDTH_DP

    fun effectiveColumns(context: Context, preferred: Int): Int {
        val pref = preferred.coerceIn(3, 8)
        if (!isTablet(context)) return pref
        // iPad layout overrides the phone grid preference on tablets.
        return IPAD_COLUMNS
    }

    fun effectiveRows(context: Context): Int {
        if (!isTablet(context)) return 6
        return IPAD_ROWS
    }

    /** Home-screen icon size: iPad icons (76dp base) on tablets, 64dp on phones. */
    fun iconSizeDp(context: Context, iconScale: Float): Float {
        val base = if (isTablet(context)) TABLET_ICON_BASE_DP else PHONE_ICON_BASE_DP
        return base * iconScale
    }

    /**
     * Height of one app-grid row on tablets. The five iPad rows spread over
     * the usable height above the dock (grid padding 4dp top + 112dp bottom,
     * roughly one status bar) instead of packing at the top of the screen.
     */
    fun gridRowHeightDp(context: Context): Float {
        val usable = context.resources.configuration.screenHeightDp - 140
        return (usable.toFloat() / IPAD_ROWS).coerceAtLeast(112f)
    }

    /** Folder-grid item height: room for the (larger) tablet icon plus label. */
    fun folderItemHeightDp(context: Context, iconScale: Float): Float {
        return if (isTablet(context)) iconSizeDp(context, iconScale) + 40f else 96f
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
