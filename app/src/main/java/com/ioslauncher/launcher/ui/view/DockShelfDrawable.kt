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
 * Snow Leopard-style glass shelf: slightly narrower at the back, reflective
 * floor, thin rim, and a bright front-edge highlight.
 */
class DockShelfDrawable : Drawable() {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val floor = Paint(Paint.ANTI_ALIAS_FLAG)
    private val veil = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x28000000 }
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.6f
        color = 0xB3FFFFFF.toInt()
    }
    private val lip = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.4f
        color = 0xE6FFFFFF.toInt()
        strokeCap = Paint.Cap.ROUND
    }
    private val path = Path()
    private val rect = RectF()
    private var alphaValue = 255

    override fun draw(canvas: Canvas) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return
        val inset = w * 0.035f
        val radius = h * 0.18f
        path.reset()
        path.moveTo(inset + radius, 0f)
        path.lineTo(w - inset - radius, 0f)
        path.quadTo(w - inset, 0f, w - inset + inset * 0.35f, radius)
        path.lineTo(w, h - radius)
        path.quadTo(w, h, w - radius, h)
        path.lineTo(radius, h)
        path.quadTo(0f, h, 0f, h - radius)
        path.lineTo(inset - inset * 0.35f, radius)
        path.quadTo(inset, 0f, inset + radius, 0f)
        path.close()
        rect.set(0f, 0f, w, h)

        val host = callback as? View
        if (host != null) {
            LeaGlassBackdrop.drawCrop(canvas, host, path, rect)
            veil.alpha = (0x28 * alphaValue) / 255
            canvas.drawPath(path, veil)
        }

        fill.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(0x40FFFFFF, 0x66FFFFFF, 0x2EFFFFFF),
            floatArrayOf(0f, 0.48f, 1f),
            Shader.TileMode.CLAMP
        )
        fill.alpha = alphaValue
        canvas.drawPath(path, fill)

        floor.shader = LinearGradient(
            0f, h * 0.52f, 0f, h,
            intArrayOf(0x00FFFFFF, 0x55FFFFFF),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        floor.alpha = alphaValue
        canvas.save()
        canvas.clipPath(path)
        canvas.drawRect(0f, h * 0.52f, w, h, floor)
        canvas.restore()

        rim.alpha = (0xB3 * alphaValue) / 255
        canvas.drawPath(path, rim)
        lip.alpha = (0xE6 * alphaValue) / 255
        canvas.drawLine(radius, h - 2.2f, w - radius, h - 2.2f, lip)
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
