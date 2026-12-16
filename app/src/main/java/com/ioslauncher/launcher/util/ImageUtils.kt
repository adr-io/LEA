package com.ioslauncher.launcher.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.system.Os
import android.system.OsConstants
import java.io.FileDescriptor
import java.io.InputStream
import kotlin.math.max
import kotlin.math.min

/**
 * Bitmap helpers used by the wallpaper layer.
 *
 * The launcher deliberately blurs wallpapers itself instead of using
 * [android.graphics.RenderEffect]: RenderEffect requires a hardware layer and
 * on some devices the wallpaper ImageView turns black when the effect is
 * applied. A small two-pass box blur is fast enough for a one-off operation and
 * works on every API level.
 */
object ImageUtils {

    /**
     * Largest power-of-two sample size that still leaves the bitmap at least
     * twice the requested size, matching the launcher wallpaper path.
     */
    fun sampleSizeFor(width: Int, height: Int, reqWidth: Int, reqHeight: Int): Int {
        var sample = 1
        if (width <= 0 || height <= 0 || reqWidth <= 0 || reqHeight <= 0) return 1
        while (width / sample > reqWidth * 2 || height / sample > reqHeight * 2) {
            val next = sample * 2
            if (next > 64) break
            sample = next
        }
        return sample
    }

    /** True when [open] yields an image header. Does not decode pixels. */
    fun canDecode(open: () -> InputStream?): Boolean {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        return try {
            open()?.use { BitmapFactory.decodeStream(it, null, bounds) }
            bounds.outWidth > 0 && bounds.outHeight > 0
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Decodes [open] twice: once for bounds, then again with [inSampleSize].
     * Callers that only need to know an image is valid should use [canDecode].
     */
    fun decodeSampled(open: () -> InputStream?, reqWidth: Int, reqHeight: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open()?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, reqWidth, reqHeight)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return open()?.use { BitmapFactory.decodeStream(it, null, options) }
    }

    /** Downsamples a seekable wallpaper file descriptor to about the screen size. */
    fun decodeSampled(fd: FileDescriptor, reqWidth: Int, reqHeight: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFileDescriptor(fd, null, bounds)
        runCatching { Os.lseek(fd, 0, OsConstants.SEEK_SET) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, reqWidth, reqHeight)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeFileDescriptor(fd, null, options)
    }

    /** Scales and center-crops [source] so it exactly fills [width] x [height]. */
    fun centerCrop(source: Bitmap, width: Int, height: Int): Bitmap {
        if (width <= 0 || height <= 0) return source
        val target = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val scale = max(width.toFloat() / source.width, height.toFloat() / source.height)
        val dx = (width - source.width * scale) / 2f
        val dy = (height - source.height * scale) / 2f
        val matrix = Matrix().apply {
            postScale(scale, scale)
            postTranslate(dx, dy)
        }
        Canvas(target).drawBitmap(source, matrix, Paint(Paint.FILTER_BITMAP_FLAG))
        return target
    }

    /**
     * Blurs [source] with a box blur applied twice (which is visually close to a
     * Gaussian blur). Large radii are computed on a downscaled copy so the
     * result stays smooth and the operation remains fast.
     */
    fun blur(source: Bitmap, radiusPx: Int): Bitmap {
        if (radiusPx <= 0) return source
        val radius = radiusPx.coerceAtMost(min(source.width, source.height) / 2)
        if (radius <= 0) return source

        // Blurring a smaller copy and scaling back up is both faster and
        // smoother than a huge kernel on the full-resolution bitmap.
        val scale = when {
            radius >= 24 -> 0.30f
            radius >= 12 -> 0.45f
            radius >= 6 -> 0.65f
            else -> 1f
        }
        val smallWidth = max(1, (source.width * scale).toInt())
        val smallHeight = max(1, (source.height * scale).toInt())
        val small = if (smallWidth == source.width && smallHeight == source.height) {
            source
        } else {
            Bitmap.createScaledBitmap(source, smallWidth, smallHeight, true)
        }
        val smallRadius = max(1, (radius * scale).toInt())

        val firstPass = boxBlurPass(small, smallRadius)
        val secondPass = boxBlurPass(firstPass, smallRadius)
        firstPass.recycle()
        if (small !== source) small.recycle()

        if (secondPass.width == source.width && secondPass.height == source.height) {
            return secondPass
        }
        val result = Bitmap.createScaledBitmap(secondPass, source.width, source.height, true)
        secondPass.recycle()
        return result
    }

    private fun boxBlurPass(source: Bitmap, radius: Int): Bitmap {
        val width = source.width
        val height = source.height
        val input = IntArray(width * height)
        source.getPixels(input, 0, width, 0, 0, width, height)
        val horizontal = IntArray(width * height)
        val output = IntArray(width * height)

        // Horizontal pass.
        for (y in 0 until height) {
            val row = y * width
            var sumA = 0
            var sumR = 0
            var sumG = 0
            var sumB = 0
            var count = 0
            val end = min(radius, width - 1)
            for (x in 0..end) {
                val c = input[row + x]
                sumA += c ushr 24 and 0xFF
                sumR += c ushr 16 and 0xFF
                sumG += c ushr 8 and 0xFF
                sumB += c and 0xFF
                count++
            }
            for (x in 0 until width) {
                horizontal[row + x] =
                    (sumA / count shl 24) or
                        (sumR / count shl 16) or
                        (sumG / count shl 8) or
                        (sumB / count)
                val add = x + radius + 1
                if (add < width) {
                    val c = input[row + add]
                    sumA += c ushr 24 and 0xFF
                    sumR += c ushr 16 and 0xFF
                    sumG += c ushr 8 and 0xFF
                    sumB += c and 0xFF
                    count++
                }
                val remove = x - radius
                if (remove >= 0) {
                    val c = input[row + remove]
                    sumA -= c ushr 24 and 0xFF
                    sumR -= c ushr 16 and 0xFF
                    sumG -= c ushr 8 and 0xFF
                    sumB -= c and 0xFF
                    count--
                }
            }
        }

        // Vertical pass.
        for (x in 0 until width) {
            var sumA = 0
            var sumR = 0
            var sumG = 0
            var sumB = 0
            var count = 0
            val end = min(radius, height - 1)
            for (y in 0..end) {
                val c = horizontal[y * width + x]
                sumA += c ushr 24 and 0xFF
                sumR += c ushr 16 and 0xFF
                sumG += c ushr 8 and 0xFF
                sumB += c and 0xFF
                count++
            }
            for (y in 0 until height) {
                output[y * width + x] =
                    (sumA / count shl 24) or
                        (sumR / count shl 16) or
                        (sumG / count shl 8) or
                        (sumB / count)
                val add = y + radius + 1
                if (add < height) {
                    val c = horizontal[add * width + x]
                    sumA += c ushr 24 and 0xFF
                    sumR += c ushr 16 and 0xFF
                    sumG += c ushr 8 and 0xFF
                    sumB += c and 0xFF
                    count++
                }
                val remove = y - radius
                if (remove >= 0) {
                    val c = horizontal[remove * width + x]
                    sumA -= c ushr 24 and 0xFF
                    sumR -= c ushr 16 and 0xFF
                    sumG -= c ushr 8 and 0xFF
                    sumB -= c and 0xFF
                    count--
                }
            }
        }

        return Bitmap.createBitmap(
            output,
            width,
            height,
            Bitmap.Config.ARGB_8888
        )
    }
}
