package io.github.stivengjekaj.inlay

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.lifecycle.lifecycleScope
import io.github.stivengjekaj.inlay.update.ApkInstaller
import io.github.stivengjekaj.inlay.update.UpdateRepository
import io.github.stivengjekaj.inlay.update.UpdateSettings
import io.github.stivengjekaj.inlay.update.UpdateState
import io.github.stivengjekaj.inlay.update.UpdateWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The github build updates itself from the releases of the repository. */
object Updates : UpdateEntry {
    override val hasUpdater = true

    override fun onCreate(activity: ComponentActivity) {
        UpdateWorker.schedule(activity)
        val settings = UpdateSettings.of(activity)
        if (settings.checkEnabled && activity.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            activity.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 0)
        }
        if (activity.intent.getBooleanExtra(UpdateWorker.EXTRA_INSTALL, false)) {
            activity.intent.removeExtra(UpdateWorker.EXTRA_INSTALL)
            activity.lifecycleScope.launch { installNewest(activity) }
        }
    }

    /** Installs the downloaded update. If the cache lost the file, it checks and downloads again first. */
    suspend fun installNewest(activity: ComponentActivity) {
        val repo = UpdateRepository.get(activity)
        val ready = repo.state.value as? UpdateState.Ready
        val file = ready?.file?.takeIf { it.isFile } ?: repo.check()?.let { repo.download(it) } ?: return
        withContext(Dispatchers.IO) { ApkInstaller.install(activity, file) }
    }

    @Composable
    override fun SettingsSection() = UpdateSection()
}
