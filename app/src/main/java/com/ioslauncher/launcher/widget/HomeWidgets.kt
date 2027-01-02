package com.ioslauncher.launcher.widget

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** iOS home-screen widget sizes, in grid cells. */
enum class WidgetSize(val pref: String) {
    SMALL("small"),
    MEDIUM("medium"),
    LARGE("large");

    fun spanX(columns: Int): Int = when (this) {
        SMALL -> 2.coerceAtMost(columns)
        MEDIUM, LARGE -> 4.coerceAtMost(columns)
    }

    fun spanY(): Int = when (this) {
        SMALL, MEDIUM -> 2
        LARGE -> 4
    }

    companion object {
        fun fromPref(value: String?): WidgetSize =
            entries.firstOrNull { it.pref == value } ?: MEDIUM
    }
}

enum class BuiltinWidget(val pref: String) {
    CLOCK("clock"),
    WEATHER("weather"),
    CALENDAR("calendar"),
    BATTERY("battery"),
    PHOTOS("photos");

    companion object {
        fun fromPref(value: String?): BuiltinWidget? =
            entries.firstOrNull { it.pref == value }
    }
}

/**
 * One placed widget or stack on a home page.
 *
 * [members] is empty for a single widget. A stack keeps the same footprint
 * and stores the other widget ids; [stackIndex] is the visible page.
 */
data class HomeWidget(
    val id: String,
    val kind: String,
    val builtin: String? = null,
    val appWidgetId: Int = -1,
    val size: WidgetSize = WidgetSize.MEDIUM,
    val page: Int = 0,
    val row: Int = 0,
    val col: Int = 0,
    val members: List<String> = emptyList(),
    val stackIndex: Int = 0
) {
    val isStack: Boolean get() = members.isNotEmpty()
    val isAppWidget: Boolean get() = kind == KIND_APP

    companion object {
        const val KIND_BUILTIN = "builtin"
        const val KIND_APP = "app"
        const val KIND_STACK = "stack"
    }
}

data class GridPlacement(
    val key: String,
    val row: Int,
    val col: Int,
    val spanX: Int,
    val spanY: Int,
    val widgetId: String? = null
)

data class PackedPage(
    val placements: List<GridPlacement>,
    val consumedApps: Int
)

/**
 * Places widgets first, then fills the remaining cells with apps.
 * Pure layout math so paging stays testable without Android views.
 */
object HomeGridPacker {

    fun spanOf(size: WidgetSize, columns: Int): Pair<Int, Int> =
        size.spanX(columns) to size.spanY()

    fun packPage(
        columns: Int,
        rows: Int,
        widgets: List<HomeWidget>,
        appKeys: List<String>
    ): PackedPage {
        val occupied = Array(rows) { BooleanArray(columns) }
        val placements = mutableListOf<GridPlacement>()

        widgets.forEach { widget ->
            val spanX = widget.size.spanX(columns)
            val spanY = widget.size.spanY().coerceAtMost(rows)
            val spot = fit(occupied, columns, rows, widget.col, widget.row, spanX, spanY)
                ?: firstFit(occupied, columns, rows, spanX, spanY)
            if (spot != null) {
                mark(occupied, spot.first, spot.second, spanX, spanY)
                placements += GridPlacement(
                    key = widget.id,
                    row = spot.second,
                    col = spot.first,
                    spanX = spanX,
                    spanY = spanY,
                    widgetId = widget.id
                )
            }
        }

        var used = 0
        outer@ for (row in 0 until rows) {
            for (col in 0 until columns) {
                if (occupied[row][col]) continue
                if (used >= appKeys.size) break@outer
                occupied[row][col] = true
                placements += GridPlacement(
                    key = appKeys[used],
                    row = row,
                    col = col,
                    spanX = 1,
                    spanY = 1
                )
                used++
            }
        }
        return PackedPage(placements, used)
    }

    /** Splits [appKeys] across as many pages as the widgets and apps need. */
    fun pageCount(columns: Int, rows: Int, widgets: List<HomeWidget>, appCount: Int): Int {
        val widgetPages = (widgets.maxOfOrNull { it.page } ?: -1) + 1
        var remaining = appCount
        var page = 0
        var pages = widgetPages.coerceAtLeast(1)
        while (remaining > 0 || page < widgetPages) {
            val onPage = widgets.filter { it.page == page }
            val packed = packPage(columns, rows, onPage, List(remaining) { "app$it" })
            remaining -= packed.consumedApps
            page++
            pages = maxOf(pages, page)
            if (packed.consumedApps == 0 && remaining > 0 && onPage.isEmpty()) {
                // A page with no free cell cannot make progress; stop rather than loop.
                break
            }
            if (page > 40) break
        }
        return pages.coerceAtLeast(1)
    }

    fun canPlace(
        columns: Int,
        rows: Int,
        widgets: List<HomeWidget>,
        movingId: String,
        col: Int,
        row: Int,
        size: WidgetSize
    ): Boolean {
        val spanX = size.spanX(columns)
        val spanY = size.spanY()
        if (col < 0 || row < 0 || col + spanX > columns || row + spanY > rows) return false
        val occupied = Array(rows) { BooleanArray(columns) }
        widgets.filter { it.id != movingId }.forEach { widget ->
            val sx = widget.size.spanX(columns)
            val sy = widget.size.spanY().coerceAtMost(rows)
            val spot = fit(occupied, columns, rows, widget.col, widget.row, sx, sy)
                ?: firstFit(occupied, columns, rows, sx, sy)
            if (spot != null) mark(occupied, spot.first, spot.second, sx, sy)
        }
        return fit(occupied, columns, rows, col, row, spanX, spanY) != null
    }

    private fun fit(
        occupied: Array<BooleanArray>,
        columns: Int,
        rows: Int,
        col: Int,
        row: Int,
        spanX: Int,
        spanY: Int
    ): Pair<Int, Int>? {
        if (col < 0 || row < 0 || col + spanX > columns || row + spanY > rows) return null
        for (r in row until row + spanY) {
            for (c in col until col + spanX) {
                if (occupied[r][c]) return null
            }
        }
        return col to row
    }

    private fun firstFit(
        occupied: Array<BooleanArray>,
        columns: Int,
        rows: Int,
        spanX: Int,
        spanY: Int
    ): Pair<Int, Int>? {
        for (row in 0..rows - spanY) {
            for (col in 0..columns - spanX) {
                if (fit(occupied, columns, rows, col, row, spanX, spanY) != null) {
                    return col to row
                }
            }
        }
        return null
    }

    private fun mark(
        occupied: Array<BooleanArray>,
        col: Int,
        row: Int,
        spanX: Int,
        spanY: Int
    ) {
        for (r in row until (row + spanY).coerceAtMost(occupied.size)) {
            for (c in col until (col + spanX).coerceAtMost(occupied[0].size)) {
                occupied[r][c] = true
            }
        }
    }
}

class HomeWidgetRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun widgets(): List<HomeWidget> {
        ensureDefaults()
        return parse(prefs.getString(KEY, "[]") ?: "[]")
    }

    fun save(widgets: List<HomeWidget>) {
        prefs.edit()
            .putBoolean(KEY_READY, true)
            .putString(KEY, serialize(widgets))
            .apply()
    }

    fun add(widget: HomeWidget) {
        save(widgets() + widget)
    }

    fun update(widget: HomeWidget) {
        save(widgets().map { if (it.id == widget.id) widget else it })
    }

    fun remove(id: String) {
        val current = widgets()
        val next = current.filter { it.id != id }.map { widget ->
            if (id in widget.members) {
                val members = widget.members.filter { it != id }
                widget.copy(members = members, stackIndex = 0)
            } else widget
        }.filter { !it.isStack || it.members.isNotEmpty() }
        save(next)
    }

    fun byId(id: String): HomeWidget? = widgets().firstOrNull { it.id == id }

    fun newId(): String = UUID.randomUUID().toString()

    private fun ensureDefaults() {
        if (prefs.getBoolean(KEY_READY, false)) return
        save(defaultWidgets())
    }

    private fun defaultWidgets(): List<HomeWidget> = listOf(
        HomeWidget(
            id = newId(),
            kind = HomeWidget.KIND_BUILTIN,
            builtin = BuiltinWidget.CLOCK.pref,
            size = WidgetSize.MEDIUM,
            page = 0,
            row = 0,
            col = 0
        ),
        HomeWidget(
            id = newId(),
            kind = HomeWidget.KIND_BUILTIN,
            builtin = BuiltinWidget.WEATHER.pref,
            size = WidgetSize.SMALL,
            page = 0,
            row = 2,
            col = 0
        ),
        HomeWidget(
            id = newId(),
            kind = HomeWidget.KIND_BUILTIN,
            builtin = BuiltinWidget.BATTERY.pref,
            size = WidgetSize.SMALL,
            page = 0,
            row = 2,
            col = 2
        ),
        HomeWidget(
            id = newId(),
            kind = HomeWidget.KIND_BUILTIN,
            builtin = BuiltinWidget.CALENDAR.pref,
            size = WidgetSize.MEDIUM,
            page = 1,
            row = 0,
            col = 0
        ),
        HomeWidget(
            id = newId(),
            kind = HomeWidget.KIND_BUILTIN,
            builtin = BuiltinWidget.PHOTOS.pref,
            size = WidgetSize.SMALL,
            page = 1,
            row = 2,
            col = 0
        )
    )

    private fun serialize(widgets: List<HomeWidget>): String {
        val array = JSONArray()
        widgets.forEach { widget ->
            array.put(
                JSONObject().apply {
                    put("id", widget.id)
                    put("kind", widget.kind)
                    put("builtin", widget.builtin ?: JSONObject.NULL)
                    put("appWidgetId", widget.appWidgetId)
                    put("size", widget.size.pref)
                    put("page", widget.page)
                    put("row", widget.row)
                    put("col", widget.col)
                    put("stackIndex", widget.stackIndex)
                    put("members", JSONArray(widget.members))
                }
            )
        }
        return array.toString()
    }

    private fun parse(raw: String): List<HomeWidget> {
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val obj = array.optJSONObject(index) ?: return@mapNotNull null
                val membersJson = obj.optJSONArray("members") ?: JSONArray()
                HomeWidget(
                    id = obj.optString("id"),
                    kind = obj.optString("kind", HomeWidget.KIND_BUILTIN),
                    builtin = obj.optString("builtin").takeIf { it.isNotBlank() && it != "null" },
                    appWidgetId = obj.optInt("appWidgetId", -1),
                    size = WidgetSize.fromPref(obj.optString("size")),
                    page = obj.optInt("page", 0),
                    row = obj.optInt("row", 0),
                    col = obj.optInt("col", 0),
                    members = (0 until membersJson.length()).mapNotNull {
                        membersJson.optString(it).takeIf { id -> id.isNotBlank() }
                    },
                    stackIndex = obj.optInt("stackIndex", 0)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private companion object {
        const val PREFS = "launcher_home_widgets"
        const val KEY = "widgets_json"
        const val KEY_READY = "widgets_ready"
    }
}
