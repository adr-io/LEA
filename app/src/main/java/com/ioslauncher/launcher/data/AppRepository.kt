package com.ioslauncher.launcher.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.ioslauncher.launcher.R
import com.ioslauncher.launcher.ui.view.SquircleIconDrawable
import com.ioslauncher.launcher.util.LauncherTheme
import com.ioslauncher.launcher.util.LauncherThemeId
import org.json.JSONArray
import org.json.JSONObject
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
            val pack = prefs.getString("icon_pack", "lea") ?: "lea"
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
                    val packedIcon = iconPack?.iconFor(app.intent?.component)
                    val unthemed = customIcon == null && packedIcon == null
                    val icon = (customIcon ?: packedIcon ?: app.icon)
                        ?.let {
                            SquircleIconDrawable(
                                it,
                                style,
                                if (style == SquircleIconDrawable.STYLE_MATERIAL) {
                                    LauncherTheme.materialIconTint(context)
                                } else {
                                    SquircleIconDrawable.DEFAULT_TINT
                                },
                                backplate = unthemed && style == SquircleIconDrawable.STYLE_GLASS
                            )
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

/** Layout as it is stored on disk: only package names, never serialized drawables. */
data class SavedFolder(val id: String, val name: String, val apps: List<String>)

data class SavedLayout(
    val appOrder: List<String> = emptyList(),
    val dock: List<String> = emptyList(),
    val folders: List<SavedFolder> = emptyList()
)

class LayoutRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("launcher_layout", Context.MODE_PRIVATE)

    fun saveLayout(layout: SavedLayout) {
        prefs.edit().putString(KEY_LAYOUT, layoutToJson(layout)).apply()
    }

    fun loadLayout(): SavedLayout? {
        val json = prefs.getString(KEY_LAYOUT, null) ?: return null
        if (json.isBlank()) return null
        return try {
            jsonToLayout(json)
        } catch (e: Exception) {
            null
        }
    }

    fun clearLayout() {
        prefs.edit().remove(KEY_LAYOUT).apply()
    }

    fun exportJson(): String? {
        val layout = loadLayout() ?: return null
        return layoutToJson(layout)
    }

    fun importJson(json: String): Boolean {
        return try {
            val layout = jsonToLayout(json)
            saveLayout(layout)
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun layoutToJson(layout: SavedLayout): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("apps", JSONArray(layout.appOrder))
        root.put("dock", JSONArray(layout.dock))
        val foldersJson = JSONArray()
        layout.folders.forEach { folder ->
            foldersJson.put(
                JSONObject().apply {
                    put("id", folder.id)
                    put("name", folder.name)
                    put("apps", JSONArray(folder.apps))
                }
            )
        }
        root.put("folders", foldersJson)
        return root.toString()
    }

    private fun jsonToLayout(json: String): SavedLayout {
        val root = JSONObject(json)
        fun readList(name: String): List<String> {
            val array = root.optJSONArray(name) ?: return emptyList()
            return (0 until array.length()).mapNotNull { i -> array.optString(i, null) }
        }

        val folders = mutableListOf<SavedFolder>()
        val foldersArray = root.optJSONArray("folders") ?: JSONArray()
        for (i in 0 until foldersArray.length()) {
            val folder = foldersArray.optJSONObject(i) ?: continue
            val appsArray = folder.optJSONArray("apps") ?: JSONArray()
            val apps = (0 until appsArray.length()).mapNotNull { index -> appsArray.optString(index, null) }
            folders.add(
                SavedFolder(
                    id = folder.optString("id"),
                    name = localizeFolderName(folder.optString("name", "")),
                    apps = apps
                )
            )
        }

        return SavedLayout(
            appOrder = readList("apps"),
            dock = readList("dock"),
            folders = folders
        )
    }

    /**
     * Older versions persisted the German/English placeholder as the real
     * folder name. Treat these as "untitled" so the label follows the UI
     * language, while user-chosen names stay untouched.
     */
    private fun localizeFolderName(raw: String): String {
        val trimmed = raw.trim()
        val placeholders = setOf("", "Untitled", "Unbenannt", "Ordner", "Folder")
        return if (trimmed in placeholders) {
            context.getString(R.string.untitled_group)
        } else {
            trimmed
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
