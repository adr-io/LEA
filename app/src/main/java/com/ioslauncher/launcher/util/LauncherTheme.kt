package com.ioslauncher.launcher.util

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.LayerDrawable
import android.os.Build
import android.graphics.drawable.GradientDrawable

/**
 * Visual themes of the launcher.
 *
 * [IOS] is the Atelier look: warm ink, cream type and a copper accent on a
 * floating dock. The preference value stays "ios" so saved theme choices
 * keep working. [MATERIAL] follows Google's Material U (Material You) on a
 * warmer dark surface, with large rounded corners and full pill buttons.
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
    val sliderTrack: Int,
    val dockRadiusDp: Float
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
        accent = 0xFFE8C9A8.toInt(),
        destructive = 0xFFFF6B6B.toInt(),
        textPrimary = 0xFFF7F4EF.toInt(),
        textSecondary = 0xE6FFFFFF.toInt(),
        textHint = 0x99FFFFFF.toInt(),
        hairline = 0x1FFFFFFF.toInt(),
        cardStroke = 0x99E4A15A.toInt(),
        sheetFill = 0x99241F1B.toInt(),
        sheetRadiusDp = 28f,
        glassTint = 0xA6FFFFFF.toInt(),
        dockGlassTint = 0x66FFFFFF.toInt(),
        dockTintColors = intArrayOf(
            0x73FFFFFF.toInt(), 0x1AFFFFFF.toInt(), 0x40000000.toInt()
        ),
        toolbarRadiusDp = 26f,
        searchRadiusDp = 24f,
        searchFieldTint = 0x99FFFFFF.toInt(),
        searchFieldRadiusDp = 22f,
        suggestionsRadiusDp = 22f,
        settingsCardRadiusDp = 26f,
        settingsCardFill = 0xB3FFFFFF.toInt(),
        settingsSheenTop = 0x88FFFFFF.toInt(),
        settingsSheenMid = 0x22FFFFFF.toInt(),
        settingsRimTop = 0xCCE4A15A.toInt(),
        pillFill = 0xA6FFFFFF.toInt(),
        pillRadiusDp = 999f,
        folderFill = 0xA6FFFFFF.toInt(),
        folderRadiusDp = 38f,
        folderOverlay = 0x99110F0C.toInt(),
        widgetCardFill = 0xA6FFFFFF.toInt(),
        widgetCardStroke = 0x33FFFFFF.toInt(),
        widgetCardRadiusDp = 22f,
        pageActive = 0xFFFFFFFF.toInt(),
        pageInactive = 0x59FFFFFF.toInt(),
        sliderTrack = 0x33FFFFFF.toInt(),
        dockRadiusDp = 18f
    )

    private val MATERIAL_PALETTE = ThemePalette(
        theme = LauncherThemeId.MATERIAL,
        accent = 0xFFA8C7FA.toInt(), // M3 dark primary
        destructive = 0xFFFFB4AB.toInt(), // M3 dark error
        textPrimary = 0xFFE3E6F2.toInt(), // onSurface
        textSecondary = 0xFFC4C6D0.toInt(), // onSurfaceVariant
        textHint = 0x80C4C6D0.toInt(),
        hairline = 0x26FFFFFF.toInt(),
        cardStroke = 0x99C2E7FF.toInt(),
        sheetFill = 0x99202838.toInt(),
        sheetRadiusDp = 28f, // M3 large shape
        glassTint = 0xA6E8F1FF.toInt(),
        dockGlassTint = 0x66D6E8FF.toInt(),
        dockTintColors = intArrayOf(
            0x66E8F4FF.toInt(), 0x1AC2E7FF.toInt(), 0x33081422.toInt()
        ),
        toolbarRadiusDp = 26f,
        searchRadiusDp = 24f,
        searchFieldTint = 0x99FFFFFF.toInt(),
        searchFieldRadiusDp = 22f,
        suggestionsRadiusDp = 22f,
        settingsCardRadiusDp = 26f,
        settingsCardFill = 0xB3E8F1FF.toInt(),
        settingsSheenTop = 0x44FFFFFF.toInt(),
        settingsSheenMid = 0x10A8C7FA.toInt(),
        settingsRimTop = 0x66A8C7FA.toInt(),
        pillFill = 0xA6E4EEFF.toInt(),
        pillRadiusDp = 999f,
        folderFill = 0xA6E8F1FF.toInt(),
        folderRadiusDp = 38f,
        folderOverlay = 0xB3111318.toInt(),
        widgetCardFill = 0xA6E8F1FF.toInt(),
        widgetCardStroke = 0x33FFFFFF.toInt(),
        widgetCardRadiusDp = 22f,
        pageActive = 0xFFFFFFFF.toInt(),
        pageInactive = 0x59FFFFFF.toInt(),
        sliderTrack = 0x3344474F.toInt(),
        dockRadiusDp = 18f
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
    ): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dpToPx(context, radiusDp)
        setColor(fill)
        if (stroke != null) {
            setStroke(dpToPx(context, 1f).toInt().coerceAtLeast(1), stroke)
        }
    }

    fun sheetBackground(context: Context): Drawable {
        val p = palette(context)
        return rounded(context, p.sheetFill, p.sheetRadiusDp, p.cardStroke)
    }

    fun pillBackground(context: Context): Drawable {
        val p = palette(context)
        return rounded(context, p.pillFill, p.pillRadiusDp, p.cardStroke)
    }

    fun folderBackground(context: Context): Drawable {
        val p = palette(context)
        return rounded(context, p.folderFill, p.folderRadiusDp, p.cardStroke)
    }

    fun widgetCardBackground(context: Context): Drawable {
        val p = palette(context)
        return rounded(context, p.widgetCardFill, p.widgetCardRadiusDp, p.widgetCardStroke)
    }

    /**
     * Vista-style glass pane: a light gloss on the top half, a clear middle
     * so the blur behind it shows, a reflection along the bottom, and a rim.
     */
    fun dockBackground(context: Context): Drawable {
        val p = palette(context)
        val radius = dpToPx(context, p.dockRadiusDp)
        val pane = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, p.dockTintColors).apply {
            cornerRadius = radius
        }
        val gloss = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(0x80FFFFFF.toInt(), 0x00FFFFFF)
        ).apply { cornerRadius = radius }
        val reflection = GradientDrawable(
            GradientDrawable.Orientation.BOTTOM_TOP,
            intArrayOf(0x40FFFFFF.toInt(), 0x00FFFFFF)
        ).apply { cornerRadius = radius }
        val rim = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(0x00000000)
            setStroke(dpToPx(context, 1.25f).toInt().coerceAtLeast(1), 0x99FFFFFF.toInt())
        }
        val inner = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(0x00000000)
            setStroke(dpToPx(context, 3f).toInt().coerceAtLeast(1), 0x33000000)
        }
        val glossBottom = dpToPx(context, 46f).toInt()
        val reflectionTop = dpToPx(context, 70f).toInt()
        return LayerDrawable(arrayOf(pane, gloss, reflection, inner, rim)).apply {
            setLayerInset(1, 0, 0, 0, glossBottom)
            setLayerInset(2, 0, reflectionTop, 0, 0)
        }
    }

    fun dotBackground(context: Context, active: Boolean): Drawable {
        val p = palette(context)
        return GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(if (active) p.pageActive else p.pageInactive)
        }
    }
}
