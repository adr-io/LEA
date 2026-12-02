package com.ioslauncher.launcher.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.AsyncTask
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.ioslauncher.launcher.LauncherApplication

class AppRepository(private val context: Context) {

    private val _apps = MutableLiveData<List<AppInfo>>()
    val apps: LiveData<List<AppInfo>> = _apps

    private val _allApps = MutableLiveData<List<AppInfo>>()
    val allApps: LiveData<List<AppInfo>> = _allApps

    fun loadApps() {
        AsyncTask.execute {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolveInfos = pm.queryIntentActivities(intent, 0)
            
            val appList = mutableListOf<AppInfo>()
            for (resolveInfo in resolveInfos) {
                val appInfo = AppInfo.fromResolveInfo(resolveInfo, pm)
                if (!appInfo.isHidden) {
                    appList.add(appInfo)
                }
            }
            
            appList.sortBy { it.label.lowercase() }
            
            android.util.Log.d("AppRepository", "Total resolveInfos: ${resolveInfos.size}, filtered appList: ${appList.size}")
            _allApps.postValue(appList)
            
            // Include all apps (including system apps) like iOS
            android.util.Log.d("AppRepository", "All apps: ${appList.size}")
            _apps.postValue(appList)
        }
    }

    fun searchApps(query: String): List<AppInfo> {
        val allAppsValue = _allApps.value ?: emptyList()
        if (query.isBlank()) return allAppsValue
        return allAppsValue.filter { it.label.lowercase().contains(query.lowercase()) }
    }

    fun getAppInfo(packageName: String): AppInfo? {
        return (_allApps.value ?: emptyList()).firstOrNull { it.packageName == packageName }
    }

    fun refreshApps() {
        loadApps()
    }
}

class LayoutRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("launcher_layout", Context.MODE_PRIVATE)

    fun saveLayout(layout: HomeScreenLayout) {
        // Save to SharedPreferences or Room database
        prefs.edit().putString("layout_json", layoutToJson(layout)).apply()
    }

    fun loadLayout(): HomeScreenLayout? {
        val json = prefs.getString("layout_json", null)
        return if (json != null) jsonToLayout(json) else null
    }

    private fun layoutToJson(layout: HomeScreenLayout): String {
        // Simplified - in production use Gson/Moshi
        return ""
    }

    private fun jsonToLayout(json: String): HomeScreenLayout? {
        return null
    }
}

class HiddenAppsRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("hidden_apps", Context.MODE_PRIVATE)

    fun getHiddenApps(): Set<String> {
        return prefs.getStringSet("hidden", emptySet()) ?: emptySet()
    }

    fun hideApp(packageName: String) {
        val hidden = getHiddenApps().toMutableSet()
        hidden.add(packageName)
        prefs.edit().putStringSet("hidden", hidden).apply()
    }

    fun unhideApp(packageName: String) {
        val hidden = getHiddenApps().toMutableSet()
        hidden.remove(packageName)
        prefs.edit().putStringSet("hidden", hidden).apply()
    }

    fun isHidden(packageName: String): Boolean {
        return packageName in getHiddenApps()
    }
}