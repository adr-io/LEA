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
 * Snow Leopard-style glass shelf: light top surface, reflective floor,
 * perspective side edges, and a bright front-edge highlight.
 */
class DockShelfDrawable : Drawable() {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val floor = Paint(Paint.ANTI_ALIAS_FLAG)
    private val top = Paint(Paint.ANTI_ALIAS_FLAG)
    private val veil = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x22000000 }
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
        color = 0x99FFFFFF.toInt()
    }
    private val side = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.8f
        color = 0x66FFFFFF
        strokeCap = Paint.Cap.ROUND
    }
    private val lip = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3.2f
        color = 0xF2FFFFFF.toInt()
        strokeCap = Paint.Cap.ROUND
    }
    private val path = Path()
    private val rect = RectF()
    private var alphaValue = 255

    override fun draw(canvas: Canvas) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return
        val inset = w * 0.045f
        val radius = 18f
        path.reset()
        path.moveTo(inset + radius, 0f)
        path.lineTo(w - inset - radius, 0f)
        path.quadTo(w - inset, 0f, w - inset * 0.72f, radius * 0.7f)
        path.lineTo(w - 1f, h - radius)
        path.quadTo(w, h, w - radius, h)
        path.lineTo(radius, h)
        path.quadTo(0f, h, 1f, h - radius)
        path.lineTo(inset * 0.72f, radius * 0.7f)
        path.quadTo(inset, 0f, inset + radius, 0f)
        path.close()
        rect.set(0f, 0f, w, h)

        val host = callback as? View
        if (host != null) {
            LeaGlassBackdrop.drawCrop(canvas, host, path, rect)
            veil.alpha = (0x22 * alphaValue) / 255
            canvas.drawPath(path, veil)
        }

        fill.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(0x55FFFFFF, 0x3DFFFFFF, 0x28FFFFFF),
            floatArrayOf(0f, 0.42f, 1f),
            Shader.TileMode.CLAMP
        )
        fill.alpha = alphaValue
        canvas.drawPath(path, fill)

        top.shader = LinearGradient(
            0f, 0f, 0f, h * 0.38f,
            intArrayOf(0x73FFFFFF, 0x00FFFFFF),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        top.alpha = alphaValue
        canvas.save()
        canvas.clipPath(path)
        canvas.drawRect(0f, 0f, w, h * 0.38f, top)
        canvas.restore()

        floor.shader = LinearGradient(
            0f, h * 0.48f, 0f, h,
            intArrayOf(0x14FFFFFF, 0x66FFFFFF),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        floor.alpha = alphaValue
        canvas.save()
        canvas.clipPath(path)
        canvas.drawRect(0f, h * 0.48f, w, h, floor)
        canvas.restore()

        rim.alpha = (0x99 * alphaValue) / 255
        canvas.drawPath(path, rim)
        side.alpha = (0x66 * alphaValue) / 255
        canvas.drawLine(inset + 2f, 3f, 4f, h - radius, side)
        canvas.drawLine(w - inset - 2f, 3f, w - 4f, h - radius, side)
        lip.alpha = (0xF2 * alphaValue) / 255
        canvas.drawLine(radius + 4f, h - 2.6f, w - radius - 4f, h - 2.6f, lip)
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
