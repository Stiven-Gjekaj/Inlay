// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.stivengjekaj.inlay.plugin

import android.os.Bundle
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PluginValuesTest {
    private val meta = PluginMetadata(
        "moon",
        "Moon",
        listOf(Field("phase", FieldType.TEXT, "Phase"), Field("light", FieldType.NUMBER, "Light"), Field("up", FieldType.BOOLEAN, "Up"))
    )

    @Test
    fun goodValuesPass() {
        val b = Bundle().apply {
            putString("phase", "Full")
            putDouble("light", 0.98)
            putBoolean("up", true)
        }
        assertEquals(mapOf("phase" to "Full", "light" to 0.98, "up" to true), PluginValues.clean(b, meta))
    }

    @Test
    fun intAndLongAndFloatBecomeDouble() {
        val b = Bundle().apply { putInt("light", 3) }
        assertEquals(mapOf("light" to 3.0), PluginValues.clean(b, meta))
        assertEquals(mapOf("light" to 4.0), PluginValues.clean(Bundle().apply { putLong("light", 4L) }, meta))
        assertEquals(mapOf("light" to 0.5), PluginValues.clean(Bundle().apply { putFloat("light", 0.5f) }, meta))
    }

    @Test
    fun badValuesAreDropped() {
        val b = Bundle().apply {
            putString("phase", "x".repeat(1_000_000))
            putDouble("light", Double.NaN)
            putBundle("up", Bundle().apply { putBoolean("up", true) })
            putString("other", "undeclared")
            for (i in 0 until 1000) putString("f$i", "v")
        }
        assertEquals(emptyMap<String, Any>(), PluginValues.clean(b, meta))
        val wrongType = Bundle().apply {
            putString("light", "12")
            putDouble("phase", 1.0)
            putDouble("up", Double.POSITIVE_INFINITY)
        }
        assertEquals(emptyMap<String, Any>(), PluginValues.clean(wrongType, meta))
    }

    @Test
    fun textAtTheLimitPasses() {
        val text = "y".repeat(PluginContract.MAX_TEXT)
        assertEquals(mapOf("phase" to text), PluginValues.clean(Bundle().apply { putString("phase", text) }, meta))
    }
}
