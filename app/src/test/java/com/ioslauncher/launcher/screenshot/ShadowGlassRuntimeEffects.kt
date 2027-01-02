package com.ioslauncher.launcher.screenshot

import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements

/**
 * Robolectric's SDK 34 jar does not expose RuntimeColorFilter, which the
 * liquid-glass runtime references from its static initializer. Replacing the
 * whole object keeps Settings (and any other glass toolbar) drawable.
 */
@Implements(className = "com.example.liquidglass.GlassRuntimeEffects", isInAndroidSdk = false)
class ShadowGlassRuntimeEffects {
    @Implementation
    fun isSupported(): Boolean = false

    @Implementation
    fun createVibrancyFilter(): Any? = null

    @Implementation
    fun createRimBlender(): Any? = null

    @Implementation
    fun createAdaptiveTintBlender(): Any? = null
}
