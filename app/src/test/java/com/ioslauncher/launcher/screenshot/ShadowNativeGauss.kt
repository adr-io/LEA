package com.ioslauncher.launcher.screenshot

import android.graphics.Bitmap
import com.example.blur.NativeGauss
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements

/**
 * The liquid-glass AAR only ships ARM .so files, so the JVM screenshot run
 * cannot load libnativegauss. This shadow keeps the real glass views drawing
 * and applies a cheap software blur instead of the device NEON path.
 */
@Implements(NativeGauss::class)
class ShadowNativeGauss {

    @Implementation
    fun hasNeonSupport(): Boolean = false

    @Implementation
    fun gaussianIIRInplace(bitmap: Bitmap, radius: Float, highQuality: Boolean) {
        boxBlur(bitmap, radius.toInt().coerceAtLeast(1))
    }

    @Implementation
    fun gaussianIIRNeonInplace(bitmap: Bitmap, radius: Float, highQuality: Boolean) {
        boxBlur(bitmap, radius.toInt().coerceAtLeast(1))
    }

    @Implementation
    fun box3Inplace(bitmap: Bitmap, iterations: Int) {
        repeat(iterations.coerceAtLeast(1)) { boxBlur(bitmap, 2) }
    }

    @Implementation
    fun advancedBoxBlurInplace(bitmap: Bitmap, radius: Float, sigma: Float) {
        boxBlur(bitmap, radius.toInt().coerceAtLeast(1))
    }

    @Implementation
    fun advancedBoxBlurInplaceHQ(bitmap: Bitmap, radius: Float, sigma: Float) {
        boxBlur(bitmap, radius.toInt().coerceAtLeast(1))
    }

    @Implementation
    fun smartBlur(bitmap: Bitmap, radius: Float, highQuality: Boolean) {
        boxBlur(bitmap, radius.toInt().coerceAtLeast(1))
    }

    @Implementation
    fun downsampleBlur(bitmap: Bitmap, radius: Float, scale: Int, highQuality: Boolean): Bitmap {
        val copy = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        boxBlur(copy, radius.toInt().coerceAtLeast(1))
        return copy
    }

    private fun boxBlur(bitmap: Bitmap, radius: Int) {
        if (bitmap.isRecycled || bitmap.width < 2 || bitmap.height < 2) return
        val w = bitmap.width
        val h = bitmap.height
        val src = IntArray(w * h)
        val dst = IntArray(w * h)
        bitmap.getPixels(src, 0, w, 0, 0, w, h)
        val r = radius.coerceIn(1, 12)
        for (y in 0 until h) {
            for (x in 0 until w) {
                var a = 0
                var red = 0
                var g = 0
                var b = 0
                var n = 0
                for (dy in -r..r) {
                    val yy = (y + dy).coerceIn(0, h - 1)
                    for (dx in -r..r) {
                        val xx = (x + dx).coerceIn(0, w - 1)
                        val c = src[yy * w + xx]
                        a += c ushr 24
                        red += (c shr 16) and 0xFF
                        g += (c shr 8) and 0xFF
                        b += c and 0xFF
                        n++
                    }
                }
                dst[y * w + x] =
                    ((a / n) shl 24) or ((red / n) shl 16) or ((g / n) shl 8) or (b / n)
            }
        }
        bitmap.setPixels(dst, 0, w, 0, 0, w, h)
    }
}
