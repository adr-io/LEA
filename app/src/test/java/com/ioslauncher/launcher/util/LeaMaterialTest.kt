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
    fun pressedPanelIsNotTheSameInstanceAsRaised() {
        val raised = LeaMaterial.panel(0xFF1A2433.toInt(), 0xFF10161F.toInt(), 18f, pressed = false)
        val pressed = LeaMaterial.panel(0xFF1A2433.toInt(), 0xFF10161F.toInt(), 18f, pressed = true)
        assertNotSame(raised, pressed)
    }
}
