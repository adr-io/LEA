package com.ioslauncher.launcher.ui.view

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class DockReflectionViewTest {

    @Test
    fun reflectionIsFullWidthAndFadesDownTheShelf() {
        val view = DockReflectionView(org.robolectric.RuntimeEnvironment.getApplication())
        view.icon = ColorDrawable(Color.RED)
        view.iconHeightPx = 64
        val width = 64
        val height = (64 * 0.40f).toInt()
        view.measure(
            android.view.View.MeasureSpec.makeMeasureSpec(width, android.view.View.MeasureSpec.EXACTLY),
            android.view.View.MeasureSpec.makeMeasureSpec(height, android.view.View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, width, height)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))

        val top = bitmap.getPixel(width / 2, 1)
        val bottom = bitmap.getPixel(width / 2, height - 2)
        val left = bitmap.getPixel(2, 1)
        val right = bitmap.getPixel(width - 3, 1)
        val topAlpha = top ushr 24
        val bottomAlpha = bottom ushr 24
        assertTrue("reflection should span the icon width", (left ushr 24) > 20 && (right ushr 24) > 20)
        assertTrue("top of the reflection should stay crisp near the icon", topAlpha in 120..210)
        assertTrue("reflection should fade toward the front lip", bottomAlpha < 20)
        assertTrue("mirrored copy should keep the icon colour", (top and 0x00FF0000) != 0)
    }
}
