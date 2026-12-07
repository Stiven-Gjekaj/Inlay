package io.github.stivengjekaj.inlay

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable

/**
 * The part of the app that updates it. Each build flavor has an object `Updates` that implements this interface:
 * the github flavor with the updater, and the fdroid flavor with nothing.
 */
interface UpdateEntry {
    val hasUpdater: Boolean

    /** Schedules the daily check, and installs a ready update when the person tapped the notification. */
    fun onCreate(activity: ComponentActivity)

    /** The section of the settings for updates. */
    @Composable
    fun SettingsSection()
}
