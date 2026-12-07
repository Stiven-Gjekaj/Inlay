package io.github.stivengjekaj.inlay.sources

import android.app.WallpaperManager
import android.content.Context
import io.github.stivengjekaj.inlay.expr.Value

/**
 * The global theme of all widgets: six named colors as ARGB integers, two fonts, and the choice to take the
 * accents from the wallpaper.
 */
data class Theme(
    val colors: Map<String, Int>,
    val headingFont: String = "inter",
    val bodyFont: String = "inter",
    val useWallpaper: Boolean = false
) {
    companion object {
        val NAMES = listOf("background", "surface", "text", "muted", "accent", "accent2")

        /** The colors of the logo of Inlay. */
        val DEFAULT = Theme(
            mapOf(
                "background" to 0xFF15171C.toInt(),
                "surface" to 0xFF2A2E37.toInt(),
                "text" to 0xFFEEEAE0.toInt(),
                "muted" to 0xFF9A9CA3.toInt(),
                "accent" to 0xFFF4B23E.toInt(),
                "accent2" to 0xFF6FC3B2.toInt()
            )
        )
    }
}

/** The theme as values for bindings: theme.accent is a color text such as "#FFF4B23E". */
class ThemeSource(private val theme: () -> Theme, private val wallpaper: () -> List<Int>?) : DataSource {
    override val namespace = "theme"

    override fun values(): Map<String, Value> {
        val t = theme()
        val wall = if (t.useWallpaper) wallpaper().orEmpty() else wallpaper().orEmpty()
        val colors = t.colors.toMutableMap()
        if (t.useWallpaper) {
            wall.getOrNull(0)?.let { colors["accent"] = it }
            wall.getOrNull(1)?.let { colors["accent2"] = it }
        }
        return buildMap {
            Theme.NAMES.forEach { name -> (colors[name] ?: Theme.DEFAULT.colors.getValue(name)).let { put("theme.$name", Value.Str(text(it))) } }
            put("theme.headingFont", Value.Str(t.headingFont))
            put("theme.bodyFont", Value.Str(t.bodyFont))
            listOf("primary", "secondary", "tertiary").forEachIndexed { i, n -> wall.getOrNull(i)?.let { put("theme.wallpaper.$n", Value.Str(text(it))) } }
        }
    }

    private fun text(argb: Int) = "#%08X".format(argb)

    companion object {
        /** The main colors of the home screen wallpaper, or null when Android gives none. */
        fun wallpaperColors(context: Context): List<Int>? = runCatching {
            val c = WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM) ?: return null
            listOfNotNull(c.primaryColor, c.secondaryColor, c.tertiaryColor).map { it.toArgb() }
        }.getOrNull()
    }
}
