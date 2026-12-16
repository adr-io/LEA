package com.ioslauncher.launcher.util

import android.graphics.Outline
import android.view.View
import android.view.ViewOutlineProvider
import android.view.ViewGroup
import android.widget.FrameLayout
import com.example.liquidglass.LiquidGlassView
import com.ioslauncher.launcher.ui.view.GlassSheenView

/**
 * Shared configuration for every liquid-glass surface in the app.
 *
 * - The glass effect must not re-render every frame: the wallpaper backdrop is
 *   static, so the effect is rendered once and invalidated on demand.
 * - The blurred backdrop of the hardware-blur path bleeds rectangularly past
 *   the rounded shape; clipToOutline with the same corner radius keeps every
 *   glass view inside its pill.
 * - On Android < 13 the library paints no specular rim at all; [addSheen]
 *   layers our own gliding edge highlight on top.
 */
object GlassUi {

    const val SHEEN_TAG = "glass_sheen"

    fun prepare(
        view: View,
        cornerRadiusDp: Float,
        addSheen: Boolean = false,
        adaptive: Boolean = false,
        tintColor: Int? = null,
        sheenOnTablet: Boolean = false
    ) {
        val radius = view.resources.displayMetrics.density * cornerRadiusDp
        view.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setRoundRect(0, 0, view.width, view.height, radius)
            }
        }
        view.clipToOutline = true
        (view as? LiquidGlassView)?.apply {
            // Keep the shader's own corner in sync so re-preparing a surface
            // after a theme switch (iOS 26dp <-> Material U) reshapes it.
            cornerRadius = radius
            if (tintColor != null) this.glassTint = tintColor
            enableDynamicBackground = false
            // Slightly stronger specular rim (drives the lens highlight on
            // Android 13+ and the fallback edge highlight below).
            edgeHighlightOpacity = 140f
            // Adaptive tint darkens the glass automatically over light
            // backdrops (settings headers sit on bright wallpaper areas).
            if (adaptive) enableAdaptiveTint = true
        }
        // Sheen overlays are skipped on tablets (smallest width >= 600dp):
        // their per-frame gradient fills are exactly the kind of decorative
        // work that makes page slides jank on weaker GPUs; the library's
        // own edge highlight still gives the rim there.
        val tablet = ResponsiveLayout.isTablet(view.context)
        if (addSheen && view is ViewGroup && (!tablet || sheenOnTablet)) {
            val existing = view.findViewWithTag<View>(SHEEN_TAG)
            if (existing == null) {
                view.addView(
                    GlassSheenView(view.context).apply {
                        tag = SHEEN_TAG
                        setCornerRadius(radius)
                        layoutParams = FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT
                        )
                    }
                )
            } else {
                (existing as? GlassSheenView)?.setCornerRadius(radius)
            }
        }
    }
}
