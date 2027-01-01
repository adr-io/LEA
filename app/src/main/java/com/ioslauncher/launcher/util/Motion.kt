package com.ioslauncher.launcher.util

import android.content.Context
import android.provider.Settings
import android.view.View
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce

/**
 * Shared motion helpers for the home screen.
 *
 * Springs follow the Apple recordings in Open UI: track the finger, then
 * settle with a short spring. Reduced motion (system animator scale 0 or
 * the launcher's own "Animations: off") skips travel and overshoot.
 */
object Motion {

    fun systemReduced(context: Context): Boolean {
        val scale = try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        } catch (_: Exception) {
            1f
        }
        return scale == 0f
    }

    fun duration(baseMs: Long, animationScale: Float, reduced: Boolean): Long {
        if (reduced || animationScale <= 0f) return 0L
        return (baseMs * animationScale).toLong().coerceAtLeast(1L)
    }

    fun spring(
        view: View,
        property: DynamicAnimation.ViewProperty,
        target: Float,
        stiffness: Float = SpringForce.STIFFNESS_MEDIUM,
        damping: Float = SpringForce.DAMPING_RATIO_MEDIUM_BOUNCY,
        reduced: Boolean = false
    ): SpringAnimation? {
        view.animate().cancel()
        (view.getTag(springTag(property)) as? SpringAnimation)?.cancel()
        if (reduced) {
            when (property) {
                DynamicAnimation.SCALE_X -> view.scaleX = target
                DynamicAnimation.SCALE_Y -> view.scaleY = target
                DynamicAnimation.TRANSLATION_X -> view.translationX = target
                DynamicAnimation.TRANSLATION_Y -> view.translationY = target
                DynamicAnimation.ALPHA -> view.alpha = target
                else -> property.setValue(view, target)
            }
            return null
        }
        return SpringAnimation(view, property, target).apply {
            spring = SpringForce(target).setStiffness(stiffness).setDampingRatio(damping)
            view.setTag(springTag(property), this)
            start()
        }
    }

    private fun springTag(property: DynamicAnimation.ViewProperty): Int =
        0x51F00000 + property.hashCode()

    fun springScale(
        view: View,
        target: Float,
        stiffness: Float = SpringForce.STIFFNESS_MEDIUM,
        damping: Float = SpringForce.DAMPING_RATIO_MEDIUM_BOUNCY,
        reduced: Boolean = false
    ) {
        spring(view, DynamicAnimation.SCALE_X, target, stiffness, damping, reduced)
        spring(view, DynamicAnimation.SCALE_Y, target, stiffness, damping, reduced)
    }
}
