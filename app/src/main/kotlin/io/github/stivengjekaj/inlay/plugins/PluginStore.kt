package io.github.stivengjekaj.inlay.plugins

import android.content.Context
import android.content.SharedPreferences

/** The plugins that the person turned on, by namespace. Each plugin is off until the person turns it on. */
class PluginStore(private val prefs: SharedPreferences) {
    fun enabled(): Set<String> = prefs.getStringSet(KEY, emptySet()).orEmpty().toSet()

    fun setEnabled(namespace: String, on: Boolean) {
        val next = if (on) enabled() + namespace else enabled() - namespace
        prefs.edit().putStringSet(KEY, next).apply()
    }

    companion object {
        private const val KEY = "enabled"

        fun of(context: Context) = PluginStore(context.getSharedPreferences("plugins", Context.MODE_PRIVATE))
    }
}
