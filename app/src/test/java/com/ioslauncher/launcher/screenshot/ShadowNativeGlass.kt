package com.ioslauncher.launcher.screenshot

import android.graphics.Bitmap
import com.example.liquidglass.NativeChromaticAberration
import com.example.liquidglass.NativeChromaticDispersion
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements

/** ARM-only glass natives cannot load on the Linux JVM screenshot runner. */
@Implements(NativeChromaticAberration::class)
class ShadowNativeChromaticAberration {
    @Implementation
    fun chromaticAberrationInplace(
        src: Bitmap,
        dest: Bitmap,
        unused: Bitmap,
        a: Float,
        b: Float,
        c: Float,
        d: Float,
        e: Float,
        highQuality: Boolean
    ) {
        // Leave the destination as the already-blurred source.
    }

    @Implementation
    fun apply(
        src: Bitmap,
        unused: Bitmap,
        a: Float,
        b: Float,
        c: Float,
        d: Float,
        e: Float,
        highQuality: Boolean
    ): Bitmap = src

    @Implementation
    fun applyWithDownsample(
        src: Bitmap,
        unused: Bitmap,
        a: Float,
        b: Float,
        c: Float,
        d: Float,
        e: Float,
        scale: Float
    ): Bitmap = src

    @Implementation
    fun validateBitmap(bitmap: Bitmap): Boolean = !bitmap.isRecycled

    @Implementation
    fun validateDimensions(vararg bitmaps: Bitmap): Boolean = bitmaps.all { !it.isRecycled }
}

@Implements(NativeChromaticDispersion::class)
class ShadowNativeChromaticDispersion {
    @Implementation
    fun chromaticDispersionInplace(
        a: Bitmap,
        b: Bitmap,
        c: Bitmap,
        d: Bitmap,
        e: Float,
        f: Float,
        g: Float,
        h: Float,
        highQuality: Boolean
    ) {
    }

    @Implementation
    fun apply(
        a: Bitmap,
        b: Bitmap,
        c: Bitmap,
        d: Float,
        e: Float,
        f: Float,
        g: Float,
        highQuality: Boolean
    ): Bitmap = a
}
