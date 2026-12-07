package io.github.stivengjekaj.inlay.sources.plugin

import io.github.stivengjekaj.inlay.expr.Value
import io.github.stivengjekaj.inlay.sources.DataSource

/**
 * The values of the plugins as plugin.<namespace>.<field>. [available] gives the namespaces of the plugins that are
 * on the device and turned on. Each of them also gives plugin.<namespace>.available. A plugin that is gone gives
 * no values.
 */
class PluginSource(private val available: () -> Set<String>, private val cache: PluginCache) : DataSource {
    override val namespace = "plugin"

    override fun values(): Map<String, Value> {
        val on = available()
        return buildMap {
            (on + cache.namespaces()).forEach { ns -> put("plugin.$ns.available", Value.Bool(ns in on)) }
            on.forEach { ns ->
                cache.get(ns).forEach { (field, v) ->
                    val value = when (v) {
                        is String -> Value.Str(v)
                        is Double -> Value.Num(v)
                        is Boolean -> Value.Bool(v)
                        else -> null
                    }
                    if (value != null) put("plugin.$ns.$field", value)
                }
            }
        }
    }
}
