package com.ioslauncher.launcher

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ProcessLifecycleOwner

class LauncherApplication : Application() {

    companion object {
        private var instance: LauncherApplication? = null
        fun getInstance(): LauncherApplication = instance!!
    }

    override fun onCreate() {
        super.onCreate()
        instance = this

        // Follow the system language unless the user picked one explicitly.
        val tag = getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)
            .getString("app_language", "system") ?: "system"
        val locales = if (tag == "system") {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(tag)
        }
        AppCompatDelegate.setApplicationLocales(locales)

        ProcessLifecycleOwner.get().lifecycle.addObserver(object : androidx.lifecycle.DefaultLifecycleObserver {
            override fun onStart(owner: androidx.lifecycle.LifecycleOwner) {
                // App moved to foreground
            }
            override fun onStop(owner: androidx.lifecycle.LifecycleOwner) {
                // App moved to background
            }
        })
    }
    
    fun getAppIcon(packageName: String): android.graphics.drawable.Drawable? {
        return try {
            packageManager.getApplicationIcon(packageName)
        } catch (e: PackageManager.NameNotFoundException) {
            null
        }
    }
    
    fun getAppLabel(packageName: String): CharSequence? {
        return try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(packageName, 0))
        } catch (e: PackageManager.NameNotFoundException) {
            null
        }
    }
}