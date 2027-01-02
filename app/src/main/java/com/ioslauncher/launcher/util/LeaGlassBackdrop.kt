package com.ioslauncher.launcher.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.view.View
import android.widget.ImageView
import com.ioslauncher.launcher.R

/**
 * Cheap frosted-wallpaper snapshot used when native Liquid Glass blur is
 * unavailable (JVM screenshots) and as a fallback under translucent glass.
 * The wallpaper is downscaled, softened, then cropped to each glass surface.
 */
object LeaGlassBackdrop {

    @Volatile
    private var blurred: Bitmap? = null

    @Volatile
    private var sourceWidth = 0

    @Volatile
    private var sourceHeight = 0

    @Volatile
    var averageLuma: Int = 80
        private set

    @Volatile
    var averageColor: Int = 0xFF2A3148.toInt()
        private set

    fun update(source: Bitmap?) {
        if (source == null || source.isRecycled || source.width <= 0 || source.height <= 0) {
            blurred = null
            sourceWidth = 0
            sourceHeight = 0
            averageLuma = 80
            averageColor = 0xFF2A3148.toInt()
            return
        }
        sourceWidth = source.width
        sourceHeight = source.height
        val smallW = (source.width / 10).coerceAtLeast(8)
        val smallH = (source.height / 10).coerceAtLeast(8)
        val small = Bitmap.createScaledBitmap(source, smallW, smallH, true)
        blurred = Bitmap.createScaledBitmap(small, source.width, source.height, true)
        averageLuma = sampleLuma(small)
        averageColor = sampleColor(small)
        if (small !== source && small !== blurred) small.recycle()
    }

    fun drawCrop(canvas: Canvas, host: View, clip: Path, dest: RectF) {
        val bitmap = blurred ?: return
        if (bitmap.isRecycled) return
        val wallpaper = host.rootView.findViewById<ImageView>(R.id.wallpaper) ?: return
        if (wallpaper.width <= 0 || wallpaper.height <= 0) return
        val hostLoc = IntArray(2)
        val wallLoc = IntArray(2)
        host.getLocationInWindow(hostLoc)
        wallpaper.getLocationInWindow(wallLoc)
        val scaleX = bitmap.width / wallpaper.width.toFloat()
        val scaleY = bitmap.height / wallpaper.height.toFloat()
        val left = ((hostLoc[0] - wallLoc[0]) * scaleX).toInt().coerceIn(0, bitmap.width - 1)
        val top = ((hostLoc[1] - wallLoc[1]) * scaleY).toInt().coerceIn(0, bitmap.height - 1)
        val right = (left + dest.width() * scaleX).toInt().coerceIn(left + 1, bitmap.width)
        val bottom = (top + dest.height() * scaleY).toInt().coerceIn(top + 1, bitmap.height)
        val save = canvas.save()
        canvas.clipPath(clip)
        canvas.drawBitmap(
            bitmap,
            Rect(left, top, right, bottom),
            dest,
            Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        )
        canvas.restoreToCount(save)
    }

    private fun sampleLuma(bitmap: Bitmap): Int {
        var total = 0L
        var count = 0
        val stepX = (bitmap.width / 12).coerceAtLeast(1)
        val stepY = (bitmap.height / 12).coerceAtLeast(1)
        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                val color = bitmap.getPixel(x, y)
                total += ((color shr 16) and 0xFF) + ((color shr 8) and 0xFF) + (color and 0xFF)
                count++
                x += stepX
            }
            y += stepY
        }
        return if (count == 0) 80 else (total / (count * 3)).toInt()
    }

    private fun sampleColor(bitmap: Bitmap): Int {
        var r = 0L
        var g = 0L
        var b = 0L
        var count = 0
        val stepX = (bitmap.width / 12).coerceAtLeast(1)
        val stepY = (bitmap.height / 12).coerceAtLeast(1)
        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                val color = bitmap.getPixel(x, y)
                r += (color shr 16) and 0xFF
                g += (color shr 8) and 0xFF
                b += color and 0xFF
                count++
                x += stepX
            }
            y += stepY
        }
        if (count == 0) return 0xFF2A3148.toInt()
        return (0xFF shl 24) or
            ((r / count).toInt() shl 16) or
            ((g / count).toInt() shl 8) or
            (b / count).toInt()
    }
}
