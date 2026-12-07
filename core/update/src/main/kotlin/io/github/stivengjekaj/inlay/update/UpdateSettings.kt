package io.github.stivengjekaj.inlay.update

import android.content.Context
import android.content.SharedPreferences

/** The settings of the update check. */
class UpdateSettings(private val prefs: SharedPreferences) {
    var checkEnabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_ENABLED, value).apply()

    var wifiOnly: Boolean
        get() = prefs.getBoolean(KEY_WIFI_ONLY, true)
        set(value) = prefs.edit().putBoolean(KEY_WIFI_ONLY, value).apply()

    var lastCheck: Long
        get() = prefs.getLong(KEY_LAST_CHECK, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_CHECK, value).apply()

    companion object {
        private const val KEY_ENABLED = "update.enabled"
        private const val KEY_WIFI_ONLY = "update.wifi_only"
        private const val KEY_LAST_CHECK = "update.last_check"

        fun of(context: Context) = UpdateSettings(context.getSharedPreferences("updates", Context.MODE_PRIVATE))
    }
}
