package io.github.stivengjekaj.inlay.sources

import io.github.stivengjekaj.inlay.expr.Value
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeSourceTest {
    @Test
    fun themeColorsAreText() {
        val v = ThemeSource({ Theme.DEFAULT }, { null }).values()
        assertEquals(Value.Str("#FFF4B23E"), v["theme.accent"])
        assertEquals(Value.Str("#FF15171C"), v["theme.background"])
        assertEquals(Value.Str("inter"), v["theme.headingFont"])
        assertEquals(6, Theme.NAMES.size)
        Theme.NAMES.forEach { assertEquals(true, v["theme.$it"] is Value.Str) }
    }

    @Test
    fun wallpaperReplacesAccents() {
        val theme = Theme.DEFAULT.copy(useWallpaper = true)
        val v = ThemeSource({ theme }, { listOf(0xFF112233.toInt(), 0xFF445566.toInt()) }).values()
        assertEquals(Value.Str("#FF112233"), v["theme.accent"])
        assertEquals(Value.Str("#FF445566"), v["theme.accent2"])
        assertEquals(Value.Str("#FF112233"), v["theme.wallpaper.primary"])
        assertEquals(null, v["theme.wallpaper.tertiary"])
    }

    @Test
    fun noWallpaperColorsGiveNone() {
        val v = ThemeSource({ Theme.DEFAULT.copy(useWallpaper = true) }, { null }).values()
        assertEquals(null, v["theme.wallpaper.primary"])
        assertEquals(Value.Str("#FFF4B23E"), v["theme.accent"])
    }
}
