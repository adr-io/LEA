package com.ioslauncher.launcher.util

import android.graphics.Bitmap
import android.graphics.Canvas
import com.ioslauncher.launcher.ui.view.DockContactShadowDrawable
import com.ioslauncher.launcher.ui.view.DockGlassDrawable
import com.ioslauncher.launcher.ui.view.DockShelfDrawable
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class LeaFrostGlassTest {

    @Test
    fun frostGlassIsTranslucentWithBrightRim() {
        val drawable = LeaFrostGlass(18f)
        drawable.setBounds(0, 0, 120, 80)
        val bitmap = Bitmap.createBitmap(120, 80, Bitmap.Config.ARGB_8888)
        drawable.draw(Canvas(bitmap))
        val center = bitmap.getPixel(60, 40)
        val rim = bitmap.getPixel(60, 1)
        assertTrue((center ushr 24) in 40..200)
        assertTrue(luma(rim) >= luma(center) || (rim ushr 24) > 80)
    }

    @Test
    fun dockGlassIsTranslucentWithABrighterTopRim() {
        val drawable = DockGlassDrawable(22f)
        drawable.setBounds(0, 0, 200, 88)
        val bitmap = Bitmap.createBitmap(200, 88, Bitmap.Config.ARGB_8888)
        drawable.draw(Canvas(bitmap))
        val center = bitmap.getPixel(100, 40)
        val topRim = bitmap.getPixel(100, 8)
        val bottomRim = bitmap.getPixel(100, 78)
        assertTrue("glass fill should stay translucent", (center ushr 24) in 16..150)
        assertTrue("top rim should read brighter than the fill", luma(topRim) >= luma(center))
        assertTrue("top rim should be brighter than the bottom rim", luma(topRim) >= luma(bottomRim))
    }

    @Test
    fun dockShelfDrawsAVisibleFrontLip() {
        val drawable = DockShelfDrawable(80)
        drawable.setBounds(0, 0, 200, 80)
        val bitmap = Bitmap.createBitmap(200, 80, Bitmap.Config.ARGB_8888)
        drawable.draw(Canvas(bitmap))
        val lip = bitmap.getPixel(100, 71)
        val bevel = bitmap.getPixel(100, 78)
        val floor = bitmap.getPixel(100, 36)
        val back = bitmap.getPixel(100, 8)
        assertTrue((lip ushr 24) > 40)
        assertTrue((floor ushr 24) > 10)
        assertTrue(luma(lip) >= luma(floor))
        assertTrue("front bevel should be darker than the highlight lip", luma(bevel) < luma(lip))
        assertTrue("back of the floor should stay frosted", (back ushr 24) > 8)
    }

    @Test
    fun dockContactShadowIsDarkInTheCentreAndFadesOut() {
        val drawable = DockContactShadowDrawable()
        drawable.setBounds(0, 0, 80, 24)
        val bitmap = Bitmap.createBitmap(80, 24, Bitmap.Config.ARGB_8888)
        drawable.draw(Canvas(bitmap))
        val centre = bitmap.getPixel(40, 12)
        val edge = bitmap.getPixel(2, 12)
        assertTrue("contact shadow centre should be visibly dark", (centre ushr 24) > 90)
        assertTrue("contact shadow should fade toward the edge", (edge ushr 24) < (centre ushr 24) / 2)
    }

    private fun luma(color: Int): Int {
        val alpha = color ushr 24
        val rgb = ((color shr 16) and 0xFF) + ((color shr 8) and 0xFF) + (color and 0xFF)
        return rgb * alpha / 255
    }
}
