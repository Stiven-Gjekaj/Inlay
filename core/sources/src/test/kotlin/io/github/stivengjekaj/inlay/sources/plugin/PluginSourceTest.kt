package io.github.stivengjekaj.inlay.sources.plugin

import io.github.stivengjekaj.inlay.expr.Value
import org.junit.Assert.assertEquals
import org.junit.Test

class PluginSourceTest {
    @Test
    fun valuesHaveFullNames() {
        val cache = PluginCache()
        cache.put("moon", mapOf("phase" to "Full", "light" to 0.9, "up" to true))
        val values = PluginSource({ setOf("moon") }, cache).values()
        assertEquals(Value.Str("Full"), values["plugin.moon.phase"])
        assertEquals(Value.Num(0.9), values["plugin.moon.light"])
        assertEquals(Value.Bool(true), values["plugin.moon.up"])
        assertEquals(Value.Bool(true), values["plugin.moon.available"])
    }

    @Test
    fun missingPluginGivesNone() {
        val cache = PluginCache()
        cache.put("moon", mapOf("phase" to "Full"))
        val values = PluginSource({ emptySet() }, cache).values()
        assertEquals(null, values["plugin.moon.phase"])
        assertEquals(Value.Bool(false), values["plugin.moon.available"])
    }

    @Test
    fun clearRemovesValues() {
        val cache = PluginCache()
        cache.put("moon", mapOf("phase" to "Full"))
        cache.clear("moon")
        assertEquals(emptyMap<String, Any>(), cache.get("moon"))
    }
}
