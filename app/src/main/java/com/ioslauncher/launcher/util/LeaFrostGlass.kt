package com.ioslauncher.launcher.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.view.View

/**
 * Light translucent glass used when native blur is unavailable, and as the
 * visible frost over wallpaper. White fill, thin bright rim, top specular.
 */
class LeaFrostGlass(
    private val radiusPx: Float,
    private val fillTop: Int = 0x73FFFFFF,
    private val fillBottom: Int = 0x3DFFFFFF
) : Drawable() {

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val highlight = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.6f
        color = 0xCCFFFFFF.toInt()
    }
    private val veil = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x33000000
    }
    private val path = Path()
    private val rect = RectF()
    private var alphaValue = 255

    override fun onBoundsChange(bounds: Rect) {
        rect.set(bounds)
        path.reset()
        path.addRoundRect(rect, radiusPx, radiusPx, Path.Direction.CW)
        fill.shader = LinearGradient(
            0f, rect.top, 0f, rect.bottom,
            intArrayOf(fillTop, fillBottom),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        highlight.shader = LinearGradient(
            0f, rect.top, 0f, rect.top + rect.height() * 0.42f,
            intArrayOf(0x80FFFFFF.toInt(), 0x00FFFFFF),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        rim.strokeWidth = (1.4f * (bounds.height().coerceAtLeast(1) / 80f).coerceIn(1f, 1.8f))
    }

    override fun draw(canvas: Canvas) {
        if (bounds.isEmpty) return
        val host = callback as? View
        if (host != null) {
            LeaGlassBackdrop.drawCrop(canvas, host, path, rect)
            val veilStrength = if (LeaGlassBackdrop.averageLuma > 140) 0x80 else 0x33
            veil.alpha = (veilStrength * alphaValue) / 255
            canvas.drawPath(path, veil)
        }
        fill.alpha = alphaValue
        highlight.alpha = alphaValue
        rim.alpha = (0xCC * alphaValue) / 255
        canvas.drawPath(path, fill)
        val save = canvas.save()
        canvas.clipPath(path)
        canvas.drawRect(rect, highlight)
        canvas.restoreToCount(save)
        canvas.drawPath(path, rim)
    }

    override fun setAlpha(alpha: Int) {
        alphaValue = alpha.coerceIn(0, 255)
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        fill.colorFilter = colorFilter
        highlight.colorFilter = colorFilter
        rim.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    companion object {
        fun of(context: Context, radiusDp: Float): LeaFrostGlass {
            return LeaFrostGlass(radiusDp * context.resources.displayMetrics.density)
        }
    }
}
