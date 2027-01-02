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
 * Floating Liquid Glass dock. Same frost, wallpaper crop and white fill as the
 * home widgets, with a brighter top rim, a soft specular band, inner glow and
 * a diffuse drop shadow so the platter reads as glass instead of a grey slab.
 */
class DockGlassDrawable(
    private val radiusPx: Float
) : Drawable() {

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val highlight = Paint(Paint.ANTI_ALIAS_FLAG)
    private val innerGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 6f
        color = 0x33FFFFFF
    }
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
    }
    private val veil = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x0D000000
    }
    private val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x66000000
        maskFilter = BlurMaskFilter(22f, BlurMaskFilter.Blur.NORMAL)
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
            intArrayOf(0x3DFFFFFF, 0x1AFFFFFF),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        highlight.shader = LinearGradient(
            0f, rect.top, 0f, rect.top + rect.height() * 0.46f,
            intArrayOf(0xB3FFFFFF.toInt(), 0x00FFFFFF),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        rim.shader = LinearGradient(
            0f, rect.top, 0f, rect.bottom,
            intArrayOf(0xF2FFFFFF.toInt(), 0x66FFFFFF, 0x33FFFFFF),
            floatArrayOf(0f, 0.42f, 1f),
            Shader.TileMode.CLAMP
        )
        shadowRect.set(rect.left + 4f, rect.top + 8f, rect.right - 4f, rect.bottom + 5f)
    }

    override fun draw(canvas: Canvas) {
        if (bounds.isEmpty) return
        shadow.alpha = (0x4D * alphaValue) / 255
        canvas.drawRoundRect(shadowRect, radiusPx, radiusPx, shadow)

        val host = callback as? View
        if (host != null) {
            LeaGlassBackdrop.drawCrop(canvas, host, path, rect)
            val veilStrength = if (LeaGlassBackdrop.averageLuma > 140) 0x33 else 0x0D
            veil.alpha = (veilStrength * alphaValue) / 255
            canvas.drawPath(path, veil)
        }
        fill.alpha = alphaValue
        highlight.alpha = alphaValue
        canvas.drawPath(path, fill)
        val save = canvas.save()
        canvas.clipPath(path)
        canvas.drawRect(rect, highlight)
        innerGlow.alpha = (0x33 * alphaValue) / 255
        canvas.drawRoundRect(
            RectF(rect.left + 3f, rect.top + 3f, rect.right - 3f, rect.bottom - 3f),
            (radiusPx - 3f).coerceAtLeast(8f),
            (radiusPx - 3f).coerceAtLeast(8f),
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
