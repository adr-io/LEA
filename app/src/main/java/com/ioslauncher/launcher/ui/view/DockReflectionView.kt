package com.ioslauncher.launcher.ui.view

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.view.View

/**
 * Full-width mirrored dock reflection. The icon is flipped around the contact
 * line, compressed into about 40% of its height, and faded from ~35% alpha
 * down to transparent so it sits on the glass floor instead of overlapping
 * the icon as a tiny copy.
 */
class DockReflectionView(context: Context) : View(context) {

    var icon: Drawable? = null
        set(value) {
            field = value
            invalidate()
        }

    var iconHeightPx: Int = 0
        set(value) {
            field = value
            invalidate()
        }

    private val fade = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
    }
    private val blit = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    override fun onDraw(canvas: Canvas) {
        val drawable = icon ?: return
        val iconH = iconHeightPx.takeIf { it > 0 } ?: (height / 0.40f).toInt()
        if (width <= 0 || height <= 0 || iconH <= 0) return
        val buffer = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val bufferCanvas = Canvas(buffer)
        val flip = bufferCanvas.save()
        bufferCanvas.scale(1f, -1f, 0f, 0f)
        drawable.setBounds(0, -iconH, width, 0)
        drawable.draw(bufferCanvas)
        bufferCanvas.restoreToCount(flip)
        fade.shader = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            intArrayOf(0xB3000000.toInt(), 0x73000000, 0x2E000000, 0x00000000),
            floatArrayOf(0f, 0.22f, 0.58f, 0.92f),
            Shader.TileMode.CLAMP
        )
        bufferCanvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), fade)
        canvas.drawBitmap(buffer, 0f, 0f, blit)
        buffer.recycle()
    }
}
