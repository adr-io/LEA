package com.ioslauncher.launcher.util

import android.graphics.Bitmap
import android.graphics.Canvas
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
    fun dockShelfDrawsAVisibleFrontLip() {
        val drawable = DockShelfDrawable(80)
        drawable.setBounds(0, 0, 200, 80)
        val bitmap = Bitmap.createBitmap(200, 80, Bitmap.Config.ARGB_8888)
        drawable.draw(Canvas(bitmap))
        val lip = bitmap.getPixel(100, 76)
        val floor = bitmap.getPixel(100, 40)
        assertTrue((lip ushr 24) > 40)
        assertTrue((floor ushr 24) > 10)
        assertTrue(luma(lip) >= luma(floor))
    }

    private fun luma(color: Int): Int {
        return ((color shr 16) and 0xFF) + ((color shr 8) and 0xFF) + (color and 0xFF)
    }
}
