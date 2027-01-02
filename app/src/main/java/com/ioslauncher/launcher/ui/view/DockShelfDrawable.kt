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
 * Refined Snow Leopard shelf. Only a shallow perspective glass floor is drawn:
 * frosted at the back, clearer toward the front, with a thick bevelled lip and
 * softly angled end caps. There is no back wall behind the icons.
 */
class DockShelfDrawable(
    var floorHeightPx: Int = 0
) : Drawable() {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val frost = Paint(Paint.ANTI_ALIAS_FLAG)
    private val veil = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x10000000 }
    private val lip = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3.8f
        color = 0xFFFFFFFF.toInt()
        strokeCap = Paint.Cap.ROUND
    }
    private val bevel = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bevelEdge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.4f
        color = 0x99081420.toInt()
        strokeCap = Paint.Cap.ROUND
    }
    private val side = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.4f
        color = 0xB3FFFFFF.toInt()
        strokeCap = Paint.Cap.ROUND
    }
    private val backEdge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.1f
        color = 0x66FFFFFF
        strokeCap = Paint.Cap.ROUND
    }
    private val path = Path()
    private val bevelPath = Path()
    private val rect = RectF()
    private var alphaValue = 255

    override fun draw(canvas: Canvas) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return
        val top = 0f
        val topInset = w * 0.042f
        val bevelH = (h * 0.16f).coerceIn(14f, 20f)
        val floorBottom = h - bevelH
        val radius = 10f
        path.reset()
        path.moveTo(topInset + radius, top)
        path.lineTo(w - topInset - radius, top)
        path.quadTo(w - topInset, top, w - topInset * 0.38f, top + radius * 0.65f)
        path.lineTo(w - 2f, floorBottom - 1.5f)
        path.quadTo(w, floorBottom, w - 12f, floorBottom)
        path.lineTo(12f, floorBottom)
        path.quadTo(0f, floorBottom, 2f, floorBottom - 1.5f)
        path.lineTo(topInset * 0.38f, top + radius * 0.65f)
        path.quadTo(topInset, top, topInset + radius, top)
        path.close()
        rect.set(0f, top, w, h)

        val host = callback as? View
        if (host != null) {
            LeaGlassBackdrop.drawCrop(canvas, host, path, rect)
            veil.alpha = (0x10 * alphaValue) / 255
            canvas.drawPath(path, veil)
        }

        fill.shader = LinearGradient(
            0f, top, 0f, floorBottom,
            intArrayOf(0x55FFFFFF, 0x2EFFFFFF, 0x1AFFFFFF),
            floatArrayOf(0f, 0.48f, 1f),
            Shader.TileMode.CLAMP
        )
        fill.alpha = alphaValue
        canvas.drawPath(path, fill)

        frost.shader = LinearGradient(
            0f, top, 0f, h * 0.42f,
            intArrayOf(0x59FFFFFF, 0x00FFFFFF),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        frost.alpha = alphaValue
        val frostSave = canvas.save()
        canvas.clipPath(path)
        canvas.drawRect(0f, top, w, h * 0.42f, frost)
        canvas.restoreToCount(frostSave)

        backEdge.alpha = (0x66 * alphaValue) / 255
        canvas.drawLine(topInset + 8f, top + 1.2f, w - topInset - 8f, top + 1.2f, backEdge)

        side.alpha = (0xB3 * alphaValue) / 255
        canvas.drawLine(topInset + 1.5f, top + 3f, 8f, floorBottom - 3f, side)
        canvas.drawLine(w - topInset - 1.5f, top + 3f, w - 8f, floorBottom - 3f, side)

        bevelPath.reset()
        bevelPath.moveTo(10f, floorBottom)
        bevelPath.lineTo(w - 10f, floorBottom)
        bevelPath.quadTo(w - 1f, floorBottom, w - 3f, h - 1.5f)
        bevelPath.lineTo(3f, h - 1.5f)
        bevelPath.quadTo(1f, floorBottom, 10f, floorBottom)
        bevelPath.close()
        bevel.shader = LinearGradient(
            0f, floorBottom, 0f, h,
            intArrayOf(0x88E8F2FA.toInt(), 0xCC061018.toInt()),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        bevel.alpha = alphaValue
        canvas.drawPath(bevelPath, bevel)

        lip.alpha = (0xF7 * alphaValue) / 255
        canvas.drawLine(14f, floorBottom + 0.6f, w - 14f, floorBottom + 0.6f, lip)
        bevelEdge.alpha = (0x99 * alphaValue) / 255
        canvas.drawLine(16f, h - 1.2f, w - 16f, h - 1.2f, bevelEdge)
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
