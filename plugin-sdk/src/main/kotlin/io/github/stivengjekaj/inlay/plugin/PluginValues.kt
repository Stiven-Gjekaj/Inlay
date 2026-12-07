// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.stivengjekaj.inlay.plugin

import android.os.Bundle

/** The rules for the values of a plugin. Inlay applies them to each bundle that it gets. */
object PluginValues {
    /**
     * The declared fields of [bundle] that have a valid value of the declared type. A number becomes a Double. The
     * result drops a text longer than [PluginContract.MAX_TEXT], a number that is not finite, and every other key.
     */
    fun clean(bundle: Bundle, metadata: PluginMetadata): Map<String, Any> {
        bundle.classLoader = PluginValues::class.java.classLoader
        val out = LinkedHashMap<String, Any>()
        for (field in metadata.fields.take(PluginContract.MAX_FIELDS)) {
            val raw = runCatching {
                @Suppress("DEPRECATION")
                bundle.get(field.name)
            }.getOrNull() ?: continue
            val value: Any? = when (field.type) {
                FieldType.TEXT -> (raw as? String)?.takeIf { it.length <= PluginContract.MAX_TEXT }

                FieldType.NUMBER -> when (raw) {
                    is Double, is Float, is Int, is Long, is Short, is Byte -> (raw as Number).toDouble().takeIf { it.isFinite() }
                    else -> null
                }

                FieldType.BOOLEAN -> raw as? Boolean
            }
            if (value != null) out[field.name] = value
        }
        return out
    }

    /** The bundle that a plugin sends for [values]. Keys with other value types are left out. */
    fun toBundle(values: Map<String, Any>): Bundle = Bundle().apply {
        values.forEach { (k, v) ->
            when (v) {
                is String -> putString(k, v)
                is Boolean -> putBoolean(k, v)
                is Number -> putDouble(k, v.toDouble())
            }
        }
    }
}
