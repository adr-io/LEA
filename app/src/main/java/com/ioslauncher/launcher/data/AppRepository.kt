package com.ioslauncher.launcher.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.ioslauncher.launcher.R
import com.ioslauncher.launcher.ui.view.GlassIconDrawable
import com.ioslauncher.launcher.ui.view.SquircleIconDrawable
import com.ioslauncher.launcher.util.LauncherTheme
import com.ioslauncher.launcher.util.LauncherThemeId
import java.util.Locale
import java.util.concurrent.Executors

class AppRepository(private val context: Context) {

    private val _apps = MutableLiveData<List<AppInfo>>()
    val apps: LiveData<List<AppInfo>> = _apps

    private val _allApps = MutableLiveData<List<AppInfo>>()
    val allApps: LiveData<List<AppInfo>> = _allApps

    private val executor = Executors.newSingleThreadExecutor()

    fun loadApps() {
        executor.execute {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            @Suppress("DEPRECATION")
            val resolveInfos = pm.queryIntentActivities(intent, 0)
            val hidden = HiddenAppsRepository(context).getHiddenApps()
            val iconPack = IconPackRepository(context).loader()
            val customIcons = CustomIconRepository(context)
            val prefs = context.getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)
                        // Only the essentials: treatment follows theme + pack.
            // Legacy pack always draws plain; otherwise the Material U
            // theme uses flat Material U icons, Liquid Glass the glass rim.
            val pack = prefs.getString("icon_pack", "glass") ?: "glass"
            val glassPack = pack == "glass"
            val style = when {
                pack == "legacy" -> SquircleIconDrawable.STYLE_PLAIN
                LauncherTheme.current(context) == LauncherThemeId.MATERIAL ->
                    SquircleIconDrawable.STYLE_MATERIAL
                else -> SquircleIconDrawable.STYLE_GLASS
            }

            val appList = resolveInfos
                .asSequence()
                .map { resolveInfo ->
                    val app = AppInfo.fromResolveInfo(resolveInfo, pm)
                    // A per-app image always wins over icon packs and system icons.
                    val customIcon = customIcons.loadIcon(app.packageName)
                    val icon = if (customIcon == null && glassPack) {
                        GlassIconDrawable(app.packageName, app.label)
                    } else {
                        val packedIcon = iconPack?.iconFor(app.intent?.component)
                        (customIcon ?: packedIcon ?: app.icon)?.let {
                            SquircleIconDrawable(
                                it,
                                style,
                                if (style == SquircleIconDrawable.STYLE_MATERIAL) {
                                    LauncherTheme.materialIconTint(context)
                                } else {
                                    SquircleIconDrawable.DEFAULT_TINT
                                }
                            )
                        }
                    }
                    app.copy(icon = icon)
                }
                .filter { it.packageName !in hidden }
                // The launcher itself is not an app for the user.
                .filter { it.packageName != context.packageName }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase(Locale.getDefault()) }
                .toList()

            _allApps.postValue(appList)
            _apps.postValue(appList)
        }
    }

    fun searchApps(query: String): List<AppInfo> {
        val allAppsValue = _allApps.value ?: emptyList()
        if (query.isBlank()) return allAppsValue
        val needle = query.lowercase(Locale.getDefault())
        return allAppsValue.filter { it.label.lowercase(Locale.getDefault()).contains(needle) }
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

    fun saveLayout(layout: SavedLayout) {
        prefs.edit().putString(KEY_LAYOUT, LayoutCodec.toJson(layout)).apply()
    }

    fun loadLayout(): SavedLayout? {
        val json = prefs.getString(KEY_LAYOUT, null) ?: return null
        if (json.isBlank()) return null
        return try {
            localize(LayoutCodec.parse(json))
        } catch (e: Exception) {
            null
        }
    }

    fun clearLayout() {
        prefs.edit().remove(KEY_LAYOUT).apply()
    }

    fun exportJson(): String? {
        val layout = loadLayout() ?: return null
        return LayoutCodec.toJson(layout)
    }

    /**
     * Replaces the saved layout only when [json] is a version-1 layout.
     * Unrelated clipboard text returns false and leaves the saved layout alone.
     */
    fun importJson(json: String): Boolean {
        val layout = try {
            LayoutCodec.parse(json)
        } catch (e: Exception) {
            return false
        }
        saveLayout(localize(layout))
        return true
    }

    private fun localize(layout: SavedLayout): SavedLayout {
        return layout.copy(
            folders = layout.folders.map { folder ->
                folder.copy(name = localizeFolderName(folder.name))
            }
        )
    }

    private fun localizeFolderName(raw: String): String {
        return if (FolderNames.isPlaceholder(raw)) {
            context.getString(R.string.untitled_group)
        } else {
            raw.trim()
        }
    }

    private companion object {
        const val KEY_LAYOUT = "layout_json"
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
