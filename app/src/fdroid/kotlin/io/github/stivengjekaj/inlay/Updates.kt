package io.github.stivengjekaj.inlay

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable

/** The fdroid build has no updater. F-Droid updates it. */
object Updates : UpdateEntry {
    override val hasUpdater = false

    override fun onCreate(activity: ComponentActivity) = Unit

    @Composable
    override fun SettingsSection() = Unit
}
