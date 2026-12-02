package com.ioslauncher.launcher

import android.app.Application
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.lifecycle.ProcessLifecycleOwner

class LauncherApplication : Application() {

    companion object {
        private var instance: LauncherApplication? = null
        fun getInstance(): LauncherApplication = instance!!
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : androidx.lifecycle.DefaultLifecycleObserver {
            override fun onStart(owner: androidx.lifecycle.LifecycleOwner) {
                // App moved to foreground
            }
            override fun onStop(owner: androidx.lifecycle.LifecycleOwner) {
                // App moved to background
            }
        })
    }

    fun getPackageManager(): PackageManager = packageManager
    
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