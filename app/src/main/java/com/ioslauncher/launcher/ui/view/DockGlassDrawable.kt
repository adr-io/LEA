package com.ioslauncher.launcher.ui.view

import android.graphics.BlurMaskFilter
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
import com.ioslauncher.launcher.util.LeaGlassBackdrop

/**
 * Floating Liquid Glass dock. The platter stays transparent enough for the
 * wallpaper to show through, with a short specular band along the top and a
 * thin rim that is brightest at the top and fades down the sides.
 */
class DockGlassDrawable(
    private val radiusPx: Float
) : Drawable() {

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val highlight = Paint(Paint.ANTI_ALIAS_FLAG)
    private val innerGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4.5f
        color = 0x40FFFFFF
    }
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.2f
    }
    private val veil = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x08000000
    }
    private val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x73000000
        maskFilter = BlurMaskFilter(24f, BlurMaskFilter.Blur.NORMAL)
    }
    private val path = Path()
    private val rect = RectF()
    private val shadowRect = RectF()
    private var alphaValue = 255

    override fun onBoundsChange(bounds: Rect) {
        val inset = 7f
        rect.set(
            bounds.left + inset,
            bounds.top + inset * 0.45f,
            bounds.right - inset,
            bounds.bottom - inset * 1.15f
        )
        path.reset()
        path.addRoundRect(rect, radiusPx, radiusPx, Path.Direction.CW)
        fill.shader = LinearGradient(
            0f, rect.top, 0f, rect.bottom,
            intArrayOf(0x24FFFFFF, 0x10FFFFFF),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        highlight.shader = LinearGradient(
            0f, rect.top, 0f, rect.top + rect.height() * 0.22f,
            intArrayOf(0x73FFFFFF, 0x00FFFFFF),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        rim.shader = LinearGradient(
            0f, rect.top, 0f, rect.bottom,
            intArrayOf(0xF5FFFFFF.toInt(), 0x99FFFFFF.toInt(), 0x33FFFFFF),
            floatArrayOf(0f, 0.38f, 1f),
            Shader.TileMode.CLAMP
        )
        shadowRect.set(rect.left + 6f, rect.top + 10f, rect.right - 6f, rect.bottom + 6f)
    }

    override fun draw(canvas: Canvas) {
        if (bounds.isEmpty) return
        shadow.alpha = (0x59 * alphaValue) / 255
        canvas.drawRoundRect(shadowRect, radiusPx, radiusPx, shadow)

        val host = callback as? View
        if (host != null) {
            LeaGlassBackdrop.drawCrop(canvas, host, path, rect)
            val veilStrength = if (LeaGlassBackdrop.averageLuma > 140) 0x24 else 0x08
            veil.alpha = (veilStrength * alphaValue) / 255
            canvas.drawPath(path, veil)
        }
        fill.alpha = alphaValue
        highlight.alpha = alphaValue
        canvas.drawPath(path, fill)
        val save = canvas.save()
        canvas.clipPath(path)
        canvas.drawRect(rect.left, rect.top, rect.right, rect.top + rect.height() * 0.22f, highlight)
        innerGlow.alpha = (0x40 * alphaValue) / 255
        canvas.drawRoundRect(
            RectF(rect.left + 2.5f, rect.top + 2.5f, rect.right - 2.5f, rect.bottom - 2.5f),
            (radiusPx - 2.5f).coerceAtLeast(8f),
            (radiusPx - 2.5f).coerceAtLeast(8f),
            innerGlow
        )
        canvas.restoreToCount(save)
        rim.alpha = alphaValue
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
}
