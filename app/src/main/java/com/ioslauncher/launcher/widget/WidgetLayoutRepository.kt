package com.ioslauncher.launcher.widget

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Stores the widget page: order and per-widget height (in dp).
 *
 * The old launcher versions only persisted an unordered `StringSet` of widget
 * ids. [entries] migrates that data once, so existing widgets are kept.
 */
class WidgetLayoutRepository(context: Context) {

    data class Entry(
        val id: Int,
        val heightDp: Int,
        /** false = widget page (the classic stack), true = on an app page. */
        val onAppPage: Boolean = false
    )

    private val prefs = context.getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)

    fun entries(): List<Entry> {
        val raw = prefs.getString(KEY_LAYOUT, null)
        val list = if (raw.isNullOrBlank()) migrateLegacy() else parse(raw)
        return list
    }

    fun heightFor(id: Int): Int =
        entries().firstOrNull { it.id == id }?.heightDp ?: DEFAULT_HEIGHT_DP

    fun add(id: Int, heightDp: Int, onAppPage: Boolean = false) {
        val list = entries().toMutableList()
        list.removeAll { it.id == id }
        list.add(
            Entry(
                id,
                heightDp.coerceIn(MIN_HEIGHT_DP, MAX_HEIGHT_DP),
                onAppPage
            )
        )
        save(list)
    }

    /** Moves a widget between the widget page and the app pages. */
    fun setOnAppPage(id: Int, onAppPage: Boolean) {
        val list = entries().toMutableList()
        val index = list.indexOfFirst { it.id == id }
        if (index >= 0) {
            list[index] = list[index].copy(onAppPage = onAppPage)
            save(list)
        }
    }

    fun remove(id: Int) {
        val list = entries().toMutableList()
        list.removeAll { it.id == id }
        save(list)
    }

    fun setHeight(id: Int, heightDp: Int) {
        val list = entries().toMutableList()
        val index = list.indexOfFirst { it.id == id }
        if (index >= 0) {
            list[index] = list[index].copy(
                heightDp = heightDp.coerceIn(MIN_HEIGHT_DP, MAX_HEIGHT_DP)
            )
            save(list)
        }
    }

    /** Moves a widget up (-1) or down (+1) on the widget page. */
    fun move(id: Int, delta: Int) {
        val list = entries().toMutableList()
        val from = list.indexOfFirst { it.id == id }
        if (from < 0) return
        val to = (from + delta).coerceIn(0, list.lastIndex)
        if (to == from) return
        val entry = list.removeAt(from)
        list.add(to, entry)
        save(list)
    }

    private fun migrateLegacy(): List<Entry> {
        val legacy = prefs.getStringSet(LEGACY_KEY, emptySet())
            .orEmpty()
            .mapNotNull { it.toIntOrNull() }
            .distinct()
            .sorted()
            .map { Entry(it, DEFAULT_HEIGHT_DP) }
        if (legacy.isNotEmpty()) save(legacy)
        return legacy
    }

    private fun parse(raw: String): List<Entry> {
        return try {
            val root = JSONObject(raw)
            val order = root.optJSONArray("order") ?: JSONArray()
            (0 until order.length()).mapNotNull { index ->
                val item = order.optJSONObject(index) ?: return@mapNotNull null
                val id = item.optInt("id", -1)
                if (id < 0) return@mapNotNull null
                Entry(
                    id = id,
                    heightDp = item.optInt("height", DEFAULT_HEIGHT_DP)
                        .coerceIn(MIN_HEIGHT_DP, MAX_HEIGHT_DP),
                    onAppPage = item.optString("page", "widget") == "app"
                )
            }.distinctBy { it.id }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun save(entries: List<Entry>) {
        val order = JSONArray()
        entries.forEach { entry ->
            order.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("height", entry.heightDp)
                    put("page", if (entry.onAppPage) "app" else "widget")
                }
            )
        }
        prefs.edit()
            .putString(KEY_LAYOUT, JSONObject().put("version", 2).put("order", order).toString())
            .apply()
    }

    companion object {
        const val MIN_HEIGHT_DP = 100
        const val MAX_HEIGHT_DP = 640
        const val DEFAULT_HEIGHT_DP = 200

        private const val KEY_LAYOUT = "widget_layout_v2"
        private const val LEGACY_KEY = "widget_ids"
    }
}
