package io.github.stivengjekaj.inlay.plugins

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PluginStoreTest {
    private val store = PluginStore(ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("plugin-test", Context.MODE_PRIVATE))

    @Test
    fun offByDefault() = assertEquals(emptySet<String>(), store.enabled())

    @Test
    fun turnOnAndOff() {
        store.setEnabled("moon", true)
        store.setEnabled("tide", true)
        assertEquals(setOf("moon", "tide"), store.enabled())
        store.setEnabled("moon", false)
        assertEquals(setOf("tide"), store.enabled())
    }
}
