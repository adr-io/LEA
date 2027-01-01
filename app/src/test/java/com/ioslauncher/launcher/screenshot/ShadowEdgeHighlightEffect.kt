package com.ioslauncher.launcher.screenshot

import android.graphics.Canvas
import android.graphics.PointF
import android.graphics.RectF
import com.example.liquidglass.EdgeHighlightEffect
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements

/**
 * The rim shader references RuntimeColorFilter, which this Robolectric SDK
 * jar does not provide. Skipping the highlight keeps the real glass view
 * drawable; the missing rim is reported as a renderer limitation.
 */
@Implements(EdgeHighlightEffect::class)
class ShadowEdgeHighlightEffect {
    @Implementation
    fun draw(
        canvas: Canvas,
        rect: RectF,
        radii: FloatArray,
        point: PointF,
        flag: Boolean,
        a: Float,
        b: Float,
        color: Int
    ) {
        // Intentionally empty: the device rim shader cannot initialize here.
    }
}
