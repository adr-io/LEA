package com.ioslauncher.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.util.Log
import android.util.Xml
import com.ioslauncher.launcher.R
import com.ioslauncher.launcher.util.LauncherTheme
import com.ioslauncher.launcher.util.LauncherThemeId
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

    /**
     * The three icon sources LEA offers — nothing more:
     * PlagueSur (integrated), Android Material U (the apps' adaptive
     * system icons) and Android Legacy (system icons drawn plain).
     * Material U and Legacy both resolve to no pack loader here; they
     * differ in how AppRepository renders the system artwork.
     */
    fun installedPacks(): List<Pack> = listOf(
        Pack(PACK_GLASS, context.getString(R.string.icon_pack_glass)),
        Pack(PACK_PLAGUE, context.getString(R.string.icon_pack_plaguesur)),
        Pack(PACK_MATERIALU, context.getString(R.string.icon_pack_materialu)),
        Pack(PACK_LEGACY, context.getString(R.string.icon_pack_legacy))
    )

    /** The drawn-in glass set. It does not load another project's artwork. */
    fun usesGlassPack(): Boolean {
        val prefs = context.getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)
        val value = prefs.getString(KEY_ICON_PACK, PACK_GLASS) ?: PACK_GLASS
        return value == PACK_GLASS
    }

    /** `null` means the system icons should be used. */
    fun selectedPackage(): String? {
        val prefs = context.getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)
        val value = prefs.getString(KEY_ICON_PACK, PACK_GLASS) ?: PACK_GLASS
        return when (value) {
            PACK_GLASS -> null
            // "auto"/"builtin" are pre-simplification values; the built-in
            // iOS pack is gone, so they migrate to PlagueSur.
            PACK_PLAGUE, PACK_BUILTIN, "auto", "" -> PACK_PLAGUE
            // Legacy resolves to the bundled Samsung Android 4.x (2013) set.
            PACK_LEGACY, PACK_LEGACY2013 -> PACK_LEGACY2013
            else -> null
        }
    }

    fun loader(): IconPackLoader? {
        val packageName = selectedPackage() ?: return null
        val preferLiquidGlass =
            LauncherTheme.current(context) != LauncherThemeId.MATERIAL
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
        const val PACK_BUILTIN = "builtin"
        const val PACK_GLASS = "glass"
        const val PACK_PLAGUE = "plaguesur"
        const val PACK_MATERIALU = "materialu"
        const val PACK_LEGACY = "legacy"
        const val PACK_LEGACY2013 = "legacy2013"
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
    private val isBuiltin = builtin || packPackage == PACK_PLAGUE ||
        packPackage == PACK_LEGACY2013
    private val appFilterAsset = when (packPackage) {
        PACK_PLAGUE -> "plaguesur_appfilter.xml"
        PACK_LEGACY2013 -> "legacy2013_appfilter.xml"
        else -> "builtin_appfilter.xml"
    }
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
        const val PACK_LEGACY2013 = "legacy2013"
    }
}
