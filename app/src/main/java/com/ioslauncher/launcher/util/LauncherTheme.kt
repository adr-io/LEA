package com.ioslauncher.launcher.util

import android.content.Context
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable

/**
 * Visual themes of the launcher.
 *
 * [IOS] is the original liquid-glass look. [KDE] follows the "traum"
 * Plasma look-and-feel of the developer machine: BreezeDark surfaces
 * (#292C30 buttons, #202326 complementary, #141618 view background) with
 * the custom purple accent #9983A6 and selection #71407B from kdeglobals,
 * near-square 6dp corners and flat panel strokes instead of glass sheen.
 */
enum class LauncherThemeId(val prefValue: String) {
    IOS("ios"),
    KDE("kde");

    companion object {
        fun fromPref(value: String?): LauncherThemeId =
            entries.firstOrNull { it.prefValue == value } ?: IOS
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

    private val IOS_PALETTE = ThemePalette(
        theme = LauncherThemeId.IOS,
        accent = 0xFF0A84FF.toInt(),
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
        searchFieldRadiusDp = 12f,
        suggestionsRadiusDp = 24f,
        settingsCardRadiusDp = 15f,
        settingsCardFill = 0x66121A26.toInt(),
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

    private val KDE_PALETTE = ThemePalette(
        theme = LauncherThemeId.KDE,
        accent = 0xFF9983A6.toInt(), // 153,83,166 decoration/accent
        destructive = 0xFFDA4453.toInt(), // 218,68,83 negative
        textPrimary = 0xFFFCFCFC.toInt(), // 252,252,252
        textSecondary = 0xFFA1A9B1.toInt(), // 161,169,177 inactive
        textHint = 0x80A1A9B1.toInt(),
        hairline = 0x26FFFFFF.toInt(),
        cardStroke = 0x33FFFFFF.toInt(),
        sheetFill = 0xFF292C30.toInt(), // Colors:Button/Window BackgroundNormal
        sheetRadiusDp = 6f,
        glassTint = 0x8C292C30.toInt(),
        dockGlassTint = 0x80202326.toInt(), // Colors:Complementary BackgroundNormal
        dockTintColors = intArrayOf(
            0x66202326.toInt(), 0x80292C30.toInt(), 0x99292C30.toInt()
        ),
        toolbarRadiusDp = 6f,
        searchRadiusDp = 6f,
        searchFieldTint = 0x4D292C30.toInt(),
        searchFieldRadiusDp = 6f,
        suggestionsRadiusDp = 6f,
        settingsCardRadiusDp = 6f,
        settingsCardFill = 0xD9292C30.toInt(),
        settingsSheenTop = 0x14FFFFFF.toInt(),
        settingsSheenMid = 0x08FFFFFF.toInt(),
        settingsRimTop = 0x669983A6.toInt(), // purple catch-light
        pillFill = 0xCC292C30.toInt(),
        pillRadiusDp = 6f,
        folderFill = 0xF2202326.toInt(),
        folderRadiusDp = 6f,
        folderOverlay = 0xB3141618.toInt(), // Colors:View BackgroundNormal
        widgetCardFill = 0xB3292C30.toInt(),
        widgetCardStroke = 0x33FFFFFF.toInt(),
        widgetCardRadiusDp = 6f,
        pageActive = 0xFF9983A6.toInt(),
        pageInactive = 0x80A1A9B1.toInt(),
        sliderTrack = 0x80141618.toInt()
    )

    fun current(context: Context): LauncherThemeId {
        val prefs = context.getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE)
        return LauncherThemeId.fromPref(prefs.getString(PREF_THEME, LauncherThemeId.IOS.prefValue))
    }

    fun palette(context: Context): ThemePalette = paletteFor(current(context))

    fun paletteFor(theme: LauncherThemeId): ThemePalette = when (theme) {
        LauncherThemeId.IOS -> IOS_PALETTE
        LauncherThemeId.KDE -> KDE_PALETTE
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
