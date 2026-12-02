package com.ioslauncher.launcher.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import com.ioslauncher.launcher.LauncherApplication
import com.ioslauncher.launcher.data.AppRepository
import com.ioslauncher.launcher.data.HiddenAppsRepository

class SystemEventReceiver : BroadcastReceiver() {
    
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        val packageName = intent.data?.schemeSpecificPart
        
        when (action) {
            Intent.ACTION_PACKAGE_ADDED,
            Intent.ACTION_PACKAGE_REMOVED,
            Intent.ACTION_PACKAGE_CHANGED,
            Intent.ACTION_PACKAGE_REPLACED,
            Intent.ACTION_PACKAGE_RESTARTED -> {
                if (packageName != null) {
                    refreshApps(context, packageName)
                }
            }
            Intent.ACTION_BOOT_COMPLETED -> {
                // Launcher started at boot
            }
            Intent.ACTION_EXTERNAL_APPLICATIONS_AVAILABLE,
            Intent.ACTION_EXTERNAL_APPLICATIONS_UNAVAILABLE -> {
                val packages = intent.getStringArrayExtra(Intent.EXTRA_CHANGED_PACKAGE_LIST)
                packages?.forEach { pkg ->
                    refreshApps(context, pkg)
                }
            }
        }
    }
    
    private fun refreshApps(context: Context, packageName: String) {
        try {
            val appRepository = AppRepository(context)
            appRepository.refreshApps()
            
            val hiddenApps = HiddenAppsRepository(context)
            if (hiddenApps.isHidden(packageName)) {
                // Keep hidden
            }
        } catch (e: Exception) {
            Log.e("SystemEventReceiver", "Error refreshing apps", e)
        }
    }
}