package com.ioslauncher.launcher.util

import android.view.View
import android.widget.FrameLayout

/**
 * Widget cards use [LeaFrostGlass] over a blurred wallpaper snapshot.
 * A live LiquidGlassView plate on every card pinched neighbouring widgets
 * and is expensive on a Pixel 7a; dock, search and settings keep the
 * native glass library.
 */
object LeaGlass {

    const val PLATE_TAG = "lea_glass_plate"

    fun install(
        host: FrameLayout,
        radiusDp: Float,
        @Suppress("UNUSED_PARAMETER") capture: ((View) -> Unit)? = null
    ) {
        host.background = LeaFrostGlass.of(host.context, radiusDp)
        host.clipToOutline = true
        host.findViewWithTag<View>(PLATE_TAG)?.let { host.removeView(it) }
    }
}
