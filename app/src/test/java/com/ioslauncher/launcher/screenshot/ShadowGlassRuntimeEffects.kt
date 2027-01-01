package com.ioslauncher.launcher.screenshot

import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements

/**
 * Robolectric's SDK 34 jar does not expose RuntimeColorFilter, which the
 * liquid-glass rim shader references. Reporting the effect as unsupported
 * lets the real glass view fall back to its non-shader drawing path.
 */
@Implements(className = "com.example.liquidglass.GlassRuntimeEffects")
class ShadowGlassRuntimeEffects {
    @Implementation
    fun isSupported(): Boolean = false
}
