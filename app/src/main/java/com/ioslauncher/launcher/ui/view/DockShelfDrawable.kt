package com.ioslauncher.launcher.ui.view

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.view.View
import com.ioslauncher.launcher.util.LeaGlassBackdrop

/**
 * Refined Snow Leopard shelf. Only a shallow glass floor is drawn under the
 * icons: no back wall, a clear frost, a bright front lip, and a thin darker
 * edge that reads as the thickness of the glass.
 */
class DockShelfDrawable(
    var floorHeightPx: Int = 0
) : Drawable() {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val veil = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x14000000 }
    private val lip = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.4f
        color = 0xF5FFFFFF.toInt()
        strokeCap = Paint.Cap.ROUND
    }
    private val thickness = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.6f
        color = 0x66081420
        strokeCap = Paint.Cap.ROUND
    }
    private val side = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.2f
        color = 0x99FFFFFF.toInt()
        strokeCap = Paint.Cap.ROUND
    }
    private val path = Path()
    private val rect = RectF()
    private var alphaValue = 255

    override fun draw(canvas: Canvas) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return
        // The shelf view is only as tall as the floor, so the whole view is glass.
        val top = 0f
        val topInset = w * 0.038f
        val radius = 8f
        path.reset()
        path.moveTo(topInset + radius, top)
        path.lineTo(w - topInset - radius, top)
        path.quadTo(w - topInset, top, w - topInset * 0.42f, top + radius * 0.7f)
        path.lineTo(w - 1.5f, h - 5f)
        path.quadTo(w, h - 1f, w - 10f, h - 1f)
        path.lineTo(10f, h - 1f)
        path.quadTo(0f, h - 1f, 1.5f, h - 5f)
        path.lineTo(topInset * 0.42f, top + radius * 0.7f)
        path.quadTo(topInset, top, topInset + radius, top)
        path.close()
        rect.set(0f, top, w, h)

        val host = callback as? View
        if (host != null) {
            LeaGlassBackdrop.drawCrop(canvas, host, path, rect)
            veil.alpha = (0x14 * alphaValue) / 255
            canvas.drawPath(path, veil)
        }

        fill.shader = LinearGradient(
            0f, top, 0f, h,
            intArrayOf(0x24FFFFFF, 0x14FFFFFF, 0x22FFFFFF),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        fill.alpha = alphaValue
        canvas.drawPath(path, fill)

        side.alpha = (0x99 * alphaValue) / 255
        canvas.drawLine(topInset + 2f, top + 2f, 6f, h - 8f, side)
        canvas.drawLine(w - topInset - 2f, top + 2f, w - 6f, h - 8f, side)

        lip.alpha = (0xF5 * alphaValue) / 255
        canvas.drawLine(14f, h - 3.2f, w - 14f, h - 3.2f, lip)
        thickness.alpha = (0x66 * alphaValue) / 255
        canvas.drawLine(16f, h - 1.1f, w - 16f, h - 1.1f, thickness)
    }

    override fun setAlpha(alpha: Int) {
        alphaValue = alpha.coerceIn(0, 255)
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        fill.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
