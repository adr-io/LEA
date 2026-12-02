package com.ioslauncher.launcher.util

import android.app.Activity
import android.content.Context
import android.graphics.Rect
import android.util.DisplayMetrics
import android.view.View
import android.view.Window
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.view.animation.Interpolator
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import com.ioslauncher.launcher.LauncherApplication
import kotlin.math.roundToInt

object ExtensionsKt {
    fun dpToPx(dp: Float): Int {
        return (dp * getDensity()).roundToInt()
    }
    
    fun dpToPxF(dp: Float): Float {
        return dp * getDensity()
    }
    
    fun pxToDp(px: Float): Float {
        return px / getDensity()
    }
    
    private fun getDensity(): Float {
        return LauncherApplication.getInstance().resources.displayMetrics.density
    }
    
    fun getScreenWidth(): Int {
        return LauncherApplication.getInstance().resources.displayMetrics.widthPixels
    }
    
    fun getScreenHeight(): Int {
        return LauncherApplication.getInstance().resources.displayMetrics.heightPixels
    }
    
    fun hideSystemBars(window: Window) {
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_FULLSCREEN
            or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            window.insetsController?.apply {
                hide(WindowInsets.Type.systemBars())
                systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        }
    }
    
    fun showSystemBars(window: Window) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            window.insetsController?.show(WindowInsets.Type.systemBars())
        } else {
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE
        }
    }
    
    fun getSafeAreaBottom(context: Context): Int {
        val displayMetrics = context.resources.displayMetrics
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val display = windowManager.defaultDisplay
        val realMetrics = DisplayMetrics()
        display.getRealMetrics(realMetrics)
        
        val realHeight = realMetrics.heightPixels
        val displayHeight = displayMetrics.heightPixels
        
        return realHeight - displayHeight
    }
    
    fun getViewRect(view: View): Rect {
        val rect = Rect()
        view.getGlobalVisibleRect(rect)
        return rect
    }
}

object Interpolators {
    val fastOutSlowIn: Interpolator = FastOutSlowInInterpolator()
    val decelerate: Interpolator = android.view.animation.DecelerateInterpolator()
    val accelerate: Interpolator = android.view.animation.AccelerateInterpolator()
    val accelerateDecelerate: Interpolator = android.view.animation.AccelerateDecelerateInterpolator()
    val overshoot: Interpolator = android.view.animation.OvershootInterpolator(1.2f)
    val anticipatoryOvershoot: Interpolator = android.view.animation.AnticipateOvershootInterpolator(1.0f)
}

object HapticFeedback {
    fun light(context: Context) {
        try {
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
            if (vibrator.hasVibrator()) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    vibrator.vibrate(android.os.VibrationEffect.createOneShot(10, android.os.VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    vibrator.vibrate(10)
                }
            }
        } catch (e: Exception) {
            // Ignore
        }
    }
    
    fun medium(context: Context) {
        try {
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
            if (vibrator.hasVibrator()) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    vibrator.vibrate(android.os.VibrationEffect.createOneShot(20, android.os.VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    vibrator.vibrate(20)
                }
            }
        } catch (e: Exception) {
            // Ignore
        }
    }
    
    fun heavy(context: Context) {
        try {
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
            if (vibrator.hasVibrator()) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    vibrator.vibrate(android.os.VibrationEffect.createOneShot(40, android.os.VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    vibrator.vibrate(40)
                }
            }
        } catch (e: Exception) {
            // Ignore
        }
    }
    
    fun selection(context: Context) {
        try {
            val view = (context as? Activity)?.findViewById<View>(android.R.id.content)
            view?.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
        } catch (e: Exception) {
            // Ignore
        }
    }
}