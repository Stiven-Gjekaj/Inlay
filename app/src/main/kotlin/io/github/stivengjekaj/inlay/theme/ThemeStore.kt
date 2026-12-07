package io.github.stivengjekaj.inlay.theme

import android.content.Context
import android.content.SharedPreferences
import io.github.stivengjekaj.inlay.sources.Theme
import io.github.stivengjekaj.inlay.spec.ArgbColor
import io.github.stivengjekaj.inlay.spec.SpecException

/** Keeps the global theme in the app settings. */
class ThemeStore(private val prefs: SharedPreferences) {
    fun load(): Theme = Theme(
        colors = Theme.NAMES.associateWith { prefs.getInt("color.$it", Theme.DEFAULT.colors.getValue(it)) },
        headingFont = prefs.getString("headingFont", null) ?: Theme.DEFAULT.headingFont,
        bodyFont = prefs.getString("bodyFont", null) ?: Theme.DEFAULT.bodyFont,
        useWallpaper = prefs.getBoolean("useWallpaper", false)
    )

    fun save(theme: Theme) {
        prefs.edit().apply {
            theme.colors.filterKeys { it in Theme.NAMES }.forEach { (k, v) -> putInt("color.$k", v) }
            putString("headingFont", theme.headingFont)
            putString("bodyFont", theme.bodyFont)
            putBoolean("useWallpaper", theme.useWallpaper)
        }.apply()
    }

    /** Sets one color from a text such as "#FF3A5BA0". A text that is not a color, or an unknown name, changes nothing. */
    fun setColor(name: String, text: String): Boolean {
        if (name !in Theme.NAMES) return false
        val color = try {
            ArgbColor.parse(text.trim())
        } catch (e: SpecException) {
            return false
        }
        prefs.edit().putInt("color.$name", color.argb).apply()
        return true
    }

    companion object {
        fun of(context: Context) = ThemeStore(context.getSharedPreferences("theme", Context.MODE_PRIVATE))
    }
}
