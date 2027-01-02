package com.ioslauncher.launcher.util

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.os.Build
import android.graphics.drawable.GradientDrawable

/**
 * Visual themes of the launcher.
 *
 * [IOS] is the original liquid-glass look. [MATERIAL] follows Google's
 * Material U (Material You) design: the dark tonal baseline palette
 * (primary #A8C7FA on surface #111318, containers #1E2027/#232632),
 * large rounded corners and full pill buttons instead of glass sheen.
 */
enum class LauncherThemeId(val prefValue: String) {
    IOS("ios"),
    MATERIAL("material");

    companion object {
        fun fromPref(value: String?): LauncherThemeId =
            // "kde" was the pre-release name of the second theme; keep
            // mapping it so test installs migrate to Material U.
            if (value == "kde") MATERIAL
            else entries.firstOrNull { it.prefValue == value } ?: IOS
    }
}

data class ThemePalette(
    val theme: LauncherThemeId,
    val accent: Int,
    val destructive: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val textHint: Int,
    val hairline: Int,
    val cardStroke: Int,
    val sheetFill: Int,
    val sheetRadiusDp: Float,
    val glassTint: Int,
    val dockGlassTint: Int,
    val dockTintColors: IntArray,
    val toolbarRadiusDp: Float,
    val searchRadiusDp: Float,
    val searchFieldTint: Int,
    val searchFieldRadiusDp: Float,
    val suggestionsRadiusDp: Float,
    val settingsCardRadiusDp: Float,
    val settingsCardFill: Int,
    val settingsSheenTop: Int,
    val settingsSheenMid: Int,
    val settingsRimTop: Int,
    val pillFill: Int,
    val pillRadiusDp: Float,
    val folderFill: Int,
    val folderRadiusDp: Float,
    val folderOverlay: Int,
    val widgetCardFill: Int,
    val widgetCardStroke: Int,
    val widgetCardRadiusDp: Float,
    val pageActive: Int,
    val pageInactive: Int,
    val sliderTrack: Int
)

object LauncherTheme {

    const val PREF_THEME = "launcher_theme"
    const val PREF_TINT = "material_icon_color"

    /** M3 dark baseline primary, used until a tint is chosen/derived. */
    val DEFAULT_TINT: Int = 0xFFA8C7FA.toInt()

    @Volatile
    private var cachedTint: Int? = null

    @Volatile
    private var cachedTintKey: String? = null

    /** Drops the cached automatic tint (call when resuming, after a
     *  possible wallpaper change). */
    fun invalidateTintCache() {
        cachedTint = null
        cachedTintKey = null
    }

    /**
     * Effective Material U icon tint: the manually chosen colour when
     * one is set, otherwise derived automatically from the system
     * wallpaper (Material You dynamic color, adjusted to the dark
     * scheme's primary tone).
     */
    fun materialIconTint(context: Context): Int {
        val prefs = context.getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)
        val value = prefs.getString(PREF_TINT, "auto") ?: "auto"
        if (value != "auto") {
            val parsed = try {
                Color.parseColor(value)
            } catch (_: Exception) {
                null
            }
            if (parsed != null) return parsed
        }
        val key = "auto"
        cachedTint?.let { if (cachedTintKey == key) return it }
        val resolved = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                val colors = WallpaperManager.getInstance(context)
                    .getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                colors?.let { tonalPrimary(it.primaryColor.toArgb()) }
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        } ?: DEFAULT_TINT
        cachedTint = resolved
        cachedTintKey = key
        return resolved
    }

    /** Maps a wallpaper seed colour to a dark-scheme primary tone. */
    private fun tonalPrimary(rgb: Int): Int {
        val r = Color.red(rgb) / 255f
        val g = Color.green(rgb) / 255f
        val b = Color.blue(rgb) / 255f
        val maxC = maxOf(r, g, b)
        val minC = minOf(r, g, b)
        val lightness = (maxC + minC) / 2f
        val delta = maxC - minC
        val saturation = if (delta == 0f) {
            0f
        } else {
            delta / (1f - kotlin.math.abs(2f * lightness - 1f))
        }
        val hue = when {
            delta == 0f -> 0f
            maxC == r -> 60f * (((g - b) / delta) % 6f)
            maxC == g -> 60f * ((b - r) / delta + 2f)
            else -> 60f * ((r - g) / delta + 4f)
        }
        val targetS = saturation.coerceIn(0.30f, 0.85f)
        val targetL = 0.78f
        val c = (1f - kotlin.math.abs(2f * targetL - 1f)) * targetS
        val x = c * (1f - kotlin.math.abs(((hue / 60f) % 2f) - 1f))
        val m = targetL - c / 2f
        var rr = 0f; var gg = 0f; var bb = 0f
        when {
            hue < 60f -> { rr = c; gg = x }
            hue < 120f -> { rr = x; gg = c }
            hue < 180f -> { gg = c; bb = x }
            hue < 240f -> { gg = x; bb = c }
            hue < 300f -> { rr = x; bb = c }
            else -> { rr = c; bb = x }
        }
        return Color.rgb(
            ((rr + m) * 255f).toInt().coerceIn(0, 255),
            ((gg + m) * 255f).toInt().coerceIn(0, 255),
            ((bb + m) * 255f).toInt().coerceIn(0, 255)
        )
    }

    private val IOS_PALETTE = ThemePalette(
        theme = LauncherThemeId.IOS,
        accent = 0xFFD7E6FF.toInt(),
        destructive = 0xFFFF453A.toInt(),
        textPrimary = 0xFFFFFFFF.toInt(),
        textSecondary = 0xFF98989E.toInt(),
        textHint = 0x80FFFFFF.toInt(),
        hairline = 0x1AFFFFFF.toInt(),
        cardStroke = 0x24FFFFFF.toInt(),
        sheetFill = 0xFF14141C.toInt(),
        sheetRadiusDp = 16f,
        glassTint = 0x2EFFFFFF.toInt(),
        dockGlassTint = 0x52000000.toInt(),
        dockTintColors = intArrayOf(
            0x40000000.toInt(), 0x4D000000.toInt(), 0x66000000.toInt()
        ),
        toolbarRadiusDp = 26f,
        searchRadiusDp = 26f,
        searchFieldTint = 0x26FFFFFF.toInt(),
        searchFieldRadiusDp = 18f,
        suggestionsRadiusDp = 24f,
        settingsCardRadiusDp = 22f,
        settingsCardFill = 0xCC121A26.toInt(),
        settingsSheenTop = 0x30FFFFFF.toInt(),
        settingsSheenMid = 0x0FFFFFFF.toInt(),
        settingsRimTop = 0x59FFFFFF.toInt(),
        pillFill = 0x4D3C3C43.toInt(),
        pillRadiusDp = 999f,
        folderFill = 0xB312202E.toInt(),
        folderRadiusDp = 28f,
        folderOverlay = 0xD90A1622.toInt(),
        widgetCardFill = 0x14FFFFFF.toInt(),
        widgetCardStroke = 0x26FFFFFF.toInt(),
        widgetCardRadiusDp = 24f,
        pageActive = 0xFFFFFFFF.toInt(),
        pageInactive = 0x80FFFFFF.toInt(),
        sliderTrack = 0x33FFFFFF.toInt()
    )

    private val MATERIAL_PALETTE = ThemePalette(
        theme = LauncherThemeId.MATERIAL,
        accent = 0xFFA8C7FA.toInt(), // M3 dark primary
        destructive = 0xFFFFB4AB.toInt(), // M3 dark error
        textPrimary = 0xFFE3E6F2.toInt(), // onSurface
        textSecondary = 0xFFC4C6D0.toInt(), // onSurfaceVariant
        textHint = 0x80C4C6D0.toInt(),
        hairline = 0x26FFFFFF.toInt(),
        cardStroke = 0x1FFFFFFF.toInt(),
        sheetFill = 0xFF1E2027.toInt(), // surfaceContainer
        sheetRadiusDp = 28f, // M3 large shape
        glassTint = 0xCC1A1C22.toInt(),
        dockGlassTint = 0x66111318.toInt(), // surfaceDim
        dockTintColors = intArrayOf(
            0x66111318.toInt(), 0x80111318.toInt(), 0x99111318.toInt()
        ),
        toolbarRadiusDp = 16f,
        searchRadiusDp = 26f, // M3 search bar is a full pill
        searchFieldTint = 0x80232632.toInt(), // surfaceContainerHigh
        searchFieldRadiusDp = 22f,
        suggestionsRadiusDp = 16f,
        settingsCardRadiusDp = 16f,
        settingsCardFill = 0xD91E2027.toInt(),
        settingsSheenTop = 0x08FFFFFF.toInt(),
        settingsSheenMid = 0x00FFFFFF.toInt(),
        settingsRimTop = 0x33A8C7FA.toInt(), // faint primary catch-light
        pillFill = 0xFF004A77.toInt(), // primaryContainer
        pillRadiusDp = 999f, // M3 buttons are full pills
        folderFill = 0xF21E2027.toInt(),
        folderRadiusDp = 28f,
        folderOverlay = 0xB3111318.toInt(),
        widgetCardFill = 0xB31E2027.toInt(),
        widgetCardStroke = 0x2644474F.toInt(), // outlineVariant
        widgetCardRadiusDp = 16f,
        pageActive = 0xFFA8C7FA.toInt(),
        pageInactive = 0x80C4C6D0.toInt(),
        sliderTrack = 0x3344474F.toInt()
    )

    fun current(context: Context): LauncherThemeId {
        val prefs = context.getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)
        return LauncherThemeId.fromPref(prefs.getString(PREF_THEME, LauncherThemeId.IOS.prefValue))
    }

    fun palette(context: Context): ThemePalette {
        val base = paletteFor(current(context))
        if (base.theme != LauncherThemeId.MATERIAL) return base
        val tint = materialIconTint(context)
        return base.copy(
            accent = tint,
            pageActive = tint,
            settingsRimTop = (tint and 0x00FFFFFF) or 0x33000000
        )
    }

    fun paletteFor(theme: LauncherThemeId): ThemePalette = when (theme) {
        LauncherThemeId.IOS -> IOS_PALETTE
        LauncherThemeId.MATERIAL -> MATERIAL_PALETTE
    }

    private fun dpToPx(context: Context, dp: Float): Float =
        dp * context.resources.displayMetrics.density

    fun rounded(
        context: Context,
        fill: Int,
        radiusDp: Float,
        stroke: Int? = null
    ): Drawable {
        val top = lighten(fill, 1.12f)
        val bottom = darken(fill, 0.86f)
        val density = context.resources.displayMetrics.density
        return LeaMaterial.panel(
            top,
            bottom,
            radiusDp * density,
            elevationPx = 10f * density,
            stroke = stroke
        )
    }

    fun sheetBackground(context: Context): Drawable {
        val p = palette(context)
        return LeaMaterial.panel(context, 0xFF2C4E86.toInt(), 0xFF142844.toInt(), p.sheetRadiusDp.coerceAtLeast(22f))
    }

    fun pillBackground(context: Context): Drawable {
        return LeaMaterial.panel(context, 0xFF3D6CB0.toInt(), 0xFF1C3A68.toInt(), 20f)
    }

    fun folderBackground(context: Context): Drawable {
        val p = palette(context)
        return LeaMaterial.panel(context, 0xFF355E9A.toInt(), 0xFF173056.toInt(), p.folderRadiusDp)
    }

    fun widgetCardBackground(context: Context): Drawable {
        val p = palette(context)
        return widgetCardBackground(context, null)
    }

    fun widgetCardBackground(context: Context, builtin: String?): Drawable {
        val p = palette(context)
        val (top, bottom, glow) = when (builtin) {
            "clock" -> Triple(0xFF3A2F78.toInt(), 0xFF1A1440.toInt(), 0x66C9A227)
            "weather" -> Triple(0xFF4E9AD6.toInt(), 0xFF1B4E86.toInt(), 0x667EC8FF)
            "calendar" -> Triple(0xFFF7F1E6.toInt(), 0xFFE7D3C0.toInt(), 0x66E25B4A)
            "battery" -> Triple(0xFF1F7A52.toInt(), 0xFF0E3A2A.toInt(), 0x667CFFB2)
            "photos" -> Triple(0xFF3A2A28.toInt(), 0xFF1A1214.toInt(), 0x66F0C27A)
            else -> Triple(0xE63A5C96.toInt(), 0xE6182C4C.toInt(), 0x663D7CFF)
        }
        val density = context.resources.displayMetrics.density
        return LeaMaterial.panel(
            top, bottom, p.widgetCardRadiusDp * density,
            elevationPx = 10f * density,
            glow = glow
        )
    }

    private fun lighten(color: Int, factor: Float): Int {
        val a = Color.alpha(color)
        return Color.argb(
            a,
            (Color.red(color) * factor).toInt().coerceAtMost(255),
            (Color.green(color) * factor).toInt().coerceAtMost(255),
            (Color.blue(color) * factor).toInt().coerceAtMost(255)
        )
    }

    private fun darken(color: Int, factor: Float): Int {
        val a = Color.alpha(color)
        return Color.argb(
            a,
            (Color.red(color) * factor).toInt(),
            (Color.green(color) * factor).toInt(),
            (Color.blue(color) * factor).toInt()
        )
    }

    fun dockBackground(context: Context): Drawable {
        val p = palette(context)
        return GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            p.dockTintColors
        ).apply { shape = GradientDrawable.RECTANGLE }
    }

    fun dotBackground(context: Context, active: Boolean): Drawable {
        val p = palette(context)
        return GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(if (active) p.pageActive else p.pageInactive)
        }
    }
}
