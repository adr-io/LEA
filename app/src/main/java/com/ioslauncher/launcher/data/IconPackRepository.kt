package com.ioslauncher.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.util.Log
import android.util.Xml
import com.ioslauncher.launcher.R
import org.xmlpull.v1.XmlPullParser

/**
 * Reads ADW/Nova-style icon packs (`org.adw.launcher.THEMES`) and resolves
 * per-component drawables from their `assets/appfilter.xml`.
 *
 * Only the public, widely supported icon-pack format is used; no root or
 * system theme access is required.
 */
class IconPackRepository(private val context: Context) {

    data class Pack(val packageName: String, val label: String)

    fun installedPacks(): List<Pack> {
        val packs = mutableListOf(
            Pack(PACK_BUILTIN, context.getString(R.string.icon_pack_builtin)),
            Pack(PACK_PLAGUE, context.getString(R.string.icon_pack_plaguesur))
        )
        val intent = Intent(ACTION_THEMES)
        packs += context.packageManager.queryIntentActivities(intent, 0)
            .mapNotNull { info ->
                val activity = info.activityInfo ?: return@mapNotNull null
                Pack(
                    packageName = activity.packageName,
                    label = info.loadLabel(context.packageManager)?.toString()
                        ?: activity.packageName
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
        return packs
    }

    /** `null` means the system icons should be used. */
    fun selectedPackage(): String? {
        val prefs = context.getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)
        val value = prefs.getString(KEY_ICON_PACK, "auto") ?: "auto"
        val packs = installedPacks()
        return when {
            value == "system" -> null
            value == "auto" || value.isBlank() -> packs.firstOrNull()?.packageName
            else -> packs.firstOrNull { it.packageName == value }?.packageName
        }
    }

    fun loader(): IconPackLoader? {
        val packageName = selectedPackage() ?: return null
        val prefs = context.getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)
        val preferLiquidGlass = prefs.getString(KEY_ICON_STYLE, "classic") == "glass"
        return try {
            IconPackLoader(context, packageName, preferLiquidGlass)
        } catch (e: Exception) {
            Log.w(TAG, "Could not load icon pack $packageName", e)
            null
        }
    }

    private companion object {
        const val TAG = "IconPackRepository"
        const val ACTION_THEMES = "org.adw.launcher.THEMES"
        const val KEY_ICON_PACK = "icon_pack"
        const val KEY_ICON_STYLE = "icon_style"
        const val PACK_BUILTIN = "builtin"
        const val PACK_PLAGUE = "plaguesur"
    }
}

class IconPackLoader(
    context: Context,
    private val packPackage: String,
    private val preferLiquidGlass: Boolean = false
) {

    private val appContext = context.applicationContext

    // The built-in pack ships with the launcher; both the empty package and the
    // synthetic "builtin" id (used by the settings list) select it.
    private val builtin = packPackage.isBlank() || packPackage == PACK_BUILTIN
    // PlagueSur (GPL-3.0, converted) ships as a second built-in pack.
    private val isBuiltin = builtin || packPackage == PACK_PLAGUE
    private val appFilterAsset = if (packPackage == PACK_PLAGUE) "plaguesur_appfilter.xml" else "builtin_appfilter.xml"
    private val resources: Resources =
        if (isBuiltin) appContext.resources
        else appContext.packageManager.getResourcesForApplication(packPackage)
    private val byComponent = HashMap<String, String>()
    private val byPackage = HashMap<String, String>()
    private val cache = HashMap<String, Drawable?>()
    private val liquidGlassPattern = Regex("^ios\\d+_(.+)$")

    init {
        loadAppFilter()
    }

    fun iconFor(component: ComponentName?): Drawable? {
        if (component == null) return null
        val key = component.flattenToString()
        val name = byComponent[key]
            ?: byComponent["${component.packageName}/${component.className}"]
            ?: byPackage[component.packageName]
            ?: return null
        return cache.getOrPut(name) { loadDrawable(name) }
    }

    private fun loadDrawable(name: String): Drawable? {
        return try {
            // The built-in appfilter already stores fully qualified names
            // ("ip_ios18_files"); external packs use their own drawable names.
            // iOS 26 packs additionally ship Liquid Glass variants next to the
            // iOS 18 icons; they are optional, so the vivid classic icon stays
            // the fallback.
            val prefix = if (builtin) "ip_" else ""
            val candidates = mutableListOf<String>()
            if (preferLiquidGlass) {
                liquidGlassVariant(name)?.let { candidates += prefix + it }
            }
            candidates += name
            val pkg = if (isBuiltin) appContext.packageName else packPackage
            for (candidate in candidates) {
                val id = resources.getIdentifier(candidate, "drawable", pkg)
                if (id != 0) return resources.getDrawable(id, appContext.theme)
            }
            null
        } catch (e: Exception) {
            Log.w(TAG, "Could not load drawable $name", e)
            null
        }
    }

    private fun liquidGlassVariant(name: String): String? {
        val baseName = name.removePrefix("ip_")
        if (baseName.startsWith("ios26_lg_")) return null
        val match = liquidGlassPattern.find(baseName) ?: return null
        val base = match.groupValues[1]
            .removeSuffix("_mono")
            .removeSuffix("_themed")
        return "ios26_lg_$base"
    }

    private fun loadAppFilter() {
        try {
            val stream = if (isBuiltin) {
                appContext.assets.open(appFilterAsset)
            } else {
                resources.assets.open("appfilter.xml")
            }
            stream.use { input ->
                val parser = Xml.newPullParser()
                parser.setInput(input, null)
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG && parser.name == "item") {
                        val component = parser.getAttributeValue(null, "component")
                        val drawable = parser.getAttributeValue(null, "drawable")
                        if (!component.isNullOrBlank() && !drawable.isNullOrBlank()) {
                            val cleaned = component
                                .removePrefix("ComponentInfo{")
                                .removeSuffix("}")
                                .trim()
                            if (cleaned.isNotEmpty()) {
                                byComponent[cleaned] = drawable
                                val packageName = cleaned.substringBefore('/')
                                if (packageName.isNotEmpty()) {
                                    byPackage.putIfAbsent(packageName, drawable)
                                }
                            }
                        }
                    }
                    event = parser.next()
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not parse appfilter.xml of $packPackage", e)
        }
    }

    private companion object {
        const val TAG = "IconPackLoader"
        const val PACK_BUILTIN = "builtin"
        const val PACK_PLAGUE = "plaguesur"
    }
}
