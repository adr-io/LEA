package com.ioslauncher.launcher.util

import android.graphics.Bitmap
import android.graphics.Canvas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class LeaMaterialTest {

    @Test
    fun noiseBitmapIsCachedAcrossCalls() {
        val first = LeaMaterial.noiseBitmap()
        val second = LeaMaterial.noiseBitmap()
        assertEquals(first, second)
        assertTrue(first.width > 0)
    }

    @Test
    fun raisedPanelDrawsOpaquePixels() {
        val drawable = LeaMaterial.panel(fillTop = 0xFF1A2433.toInt(), fillBottom = 0xFF10161F.toInt(), radiusPx = 24f)
        drawable.setBounds(0, 0, 120, 80)
        val bitmap = Bitmap.createBitmap(120, 80, Bitmap.Config.ARGB_8888)
        drawable.draw(Canvas(bitmap))
        val center = bitmap.getPixel(60, 40)
        assertTrue((center ushr 24) > 200)
    }

    @Test
    fun pressedPanelIsDarkerAndHasNoOuterShadow() {
        val raised = render(LeaMaterial.panel(0xFF1A2433.toInt(), 0xFF10161F.toInt(), 18f, pressed = false))
        val pressed = render(LeaMaterial.panel(0xFF1A2433.toInt(), 0xFF10161F.toInt(), 18f, pressed = true))
        val raisedCenter = raised.getPixel(60, 40)
        val pressedCenter = pressed.getPixel(60, 40)
        val raisedLuma = luma(raisedCenter)
        val pressedLuma = luma(pressedCenter)
        assertTrue(pressedLuma < raisedLuma)
        // Raised panels inset the face so the cached shadow can sit in the outer pixels.
        assertTrue((raised.getPixel(2, 2) ushr 24) < (pressed.getPixel(2, 2) ushr 24) || luma(raised.getPixel(2, 40)) != luma(pressed.getPixel(2, 40)))
    }

    private fun render(drawable: android.graphics.drawable.Drawable): Bitmap {
        drawable.setBounds(0, 0, 120, 80)
        val bitmap = Bitmap.createBitmap(120, 80, Bitmap.Config.ARGB_8888)
        drawable.draw(Canvas(bitmap))
        return bitmap
    }

    private fun luma(color: Int): Int {
        return ((color shr 16) and 0xFF) + ((color shr 8) and 0xFF) + (color and 0xFF)
    }
}
