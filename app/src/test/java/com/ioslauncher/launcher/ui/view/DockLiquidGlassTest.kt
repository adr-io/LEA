package com.ioslauncher.launcher.ui.view

import android.graphics.Bitmap
import android.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class DockLiquidGlassTest {

    @Test
    fun refractionBendsTheWallpaperNearTheRimAndLeavesTheCentreAlone() {
        val pad = 16
        val src = stripedWallpaper(160 + pad * 2, 80 + pad * 2)
        val out = DockLiquidGlass.refract(
            source = src,
            pad = pad,
            glassLeft = 4f,
            glassTop = 4f,
            glassRight = 156f,
            glassBottom = 76f,
            radiusPx = 22f,
            edgePx = 18f,
            refractPx = 12f,
            dispersionPx = 2.4f
        )
        val centreIn = src.getPixel(80 + pad, 40 + pad)
        val centreOut = out.getPixel(80, 40)
        val edgeOut = out.getPixel(8, 40)
        val outside = src.getPixel(pad - 6, 40 + pad)
        assertTrue(
            "centre of the lens should stay close to the wallpaper",
            channelDelta(centreIn, centreOut) < 28
        )
        assertTrue(
            "rim should pull wallpaper from outside the dock, not the same edge pixel",
            channelDelta(outside, edgeOut) < channelDelta(src.getPixel(8 + pad, 40 + pad), edgeOut) ||
                channelDelta(src.getPixel(8 + pad, 40 + pad), edgeOut) > 24
        )
        val edgeR = Color.red(edgeOut)
        val edgeB = Color.blue(edgeOut)
        assertTrue(
            "rim should show a slight RGB split",
            abs(edgeR - edgeB) > 8
        )
    }

    @Test
    fun adaptiveTintKeepsGlassLegibleOnBrightAndDarkWallpapers() {
        val bright = DockLiquidGlass.adaptiveVeil(luma = 210, average = Color.rgb(230, 220, 200))
        val dark = DockLiquidGlass.adaptiveVeil(luma = 40, average = Color.rgb(20, 24, 48))
        assertTrue("bright wallpaper needs a darker veil", Color.alpha(bright) > Color.alpha(dark))
        assertTrue("dark wallpaper should lift the glass slightly", Color.red(dark) > Color.red(bright))
    }

    @Test
    fun dockSizedLensRebuildStaysCheapEnoughToCache() {
        val pad = 48
        val src = stripedWallpaper(1014 + pad * 2, 210 + pad * 2)
        val started = System.nanoTime()
        val blurred = DockLiquidGlass.blur(src, 8)
        DockLiquidGlass.refract(
            source = blurred,
            pad = pad,
            glassLeft = 10f,
            glassTop = 6f,
            glassRight = 1004f,
            glassBottom = 200f,
            radiusPx = 58f,
            edgePx = 32f,
            refractPx = 52f,
            dispersionPx = 9f
        )
        val elapsedMs = (System.nanoTime() - started) / 1_000_000.0
        println("Dock liquid-glass CPU lens rebuild: ${"%.1f".format(elapsedMs)} ms")
        assertTrue("lens rebuild should stay a one-shot cost, was ${elapsedMs}ms", elapsedMs < 1500.0)
    }

    @Test
    fun edgeNormalFollowsTheRoundedRectRatherThanTheCentre() {
        val side = DockLiquidGlass.boxNormal(70f, 0f, 78f, 36f, 22f)
        assertTrue("a point on the long edge should face sideways", abs(side.first) > 0.9f && abs(side.second) < 0.2f)
        val top = DockLiquidGlass.boxNormal(0f, -30f, 78f, 36f, 22f)
        assertTrue("a point on the top edge should face up", abs(top.second) > 0.9f && abs(top.first) < 0.2f)
    }

    private fun stripedWallpaper(width: Int, height: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        for (y in 0 until height) {
            for (x in 0 until width) {
                val stripe = if ((x / 6) % 2 == 0) Color.rgb(220, 40, 40) else Color.rgb(30, 40, 210)
                bitmap.setPixel(x, y, stripe)
            }
        }
        return bitmap
    }

    private fun channelDelta(a: Int, b: Int): Int =
        abs(Color.red(a) - Color.red(b)) +
            abs(Color.green(a) - Color.green(b)) +
            abs(Color.blue(a) - Color.blue(b))
}
