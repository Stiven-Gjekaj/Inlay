package io.github.stivengjekaj.inlay.theme

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.stivengjekaj.inlay.sources.Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ThemeStoreTest {
    private val store = ThemeStore(ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("theme-test", Context.MODE_PRIVATE))

    @Test
    fun defaultIsTheLogoTheme() = assertEquals(Theme.DEFAULT, store.load())

    @Test
    fun themeRoundTrips() {
        val t = Theme.DEFAULT.copy(colors = Theme.DEFAULT.colors + ("accent" to 0xFF3A5BA0.toInt()), headingFont = "fraunces", useWallpaper = true)
        store.save(t)
        assertEquals(t, store.load())
    }

    @Test
    fun badThemeColorIsRefused() {
        assertFalse(store.setColor("accent", "blue"))
        assertEquals(Theme.DEFAULT.colors["accent"], store.load().colors["accent"])
        assertTrue(store.setColor("accent", "#FF00FF00"))
        assertEquals(0xFF00FF00.toInt(), store.load().colors["accent"])
        assertFalse(store.setColor("unknown", "#FF00FF00"))
    }
}
