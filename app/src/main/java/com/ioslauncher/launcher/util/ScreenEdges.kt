package com.ioslauncher.launcher.util

import android.graphics.Color
import android.os.Build
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/** Edge-to-edge helpers for the settings screens (wallpaper behind, no bars). */
object ScreenEdges {

    /**
     * Makes [activity] draw edge to edge and pads [topView] by the status bar
     * and [bottomView] by the navigation bar height.
     */
    fun apply(activity: AppCompatActivity, topView: View?, bottomView: View?) {
        WindowCompat.setDecorFitsSystemWindows(activity.window, false)
        activity.window.statusBarColor = Color.TRANSPARENT
        activity.window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            activity.window.isStatusBarContrastEnforced = false
            activity.window.isNavigationBarContrastEnforced = false
        }
        WindowInsetsControllerCompat(activity.window, activity.window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        ViewCompat.setOnApplyWindowInsetsListener(activity.window.decorView) { _, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            topView?.setPadding(
                topView.paddingLeft, bars.top, topView.paddingRight, topView.paddingBottom
            )
            bottomView?.setPadding(
                bottomView.paddingLeft, bottomView.paddingTop,
                bottomView.paddingRight, bars.bottom
            )
            insets
        }
    }
}
