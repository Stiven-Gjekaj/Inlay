package io.github.stivengjekaj.inlay.sources.plugin

import java.util.concurrent.ConcurrentHashMap

/** The last clean values of each plugin, by namespace. It lives in memory: a new process binds the plugins again. */
class PluginCache {
    private val values = ConcurrentHashMap<String, Map<String, Any>>()

    fun put(namespace: String, values: Map<String, Any>) {
        this.values[namespace] = values.toMap()
    }

    fun get(namespace: String): Map<String, Any> = values[namespace].orEmpty()

    fun clear(namespace: String) {
        values.remove(namespace)
    }

    fun namespaces(): Set<String> = values.keys.toSet()
}
