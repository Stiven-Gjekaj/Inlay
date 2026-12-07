package io.github.stivengjekaj.inlay

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.stivengjekaj.inlay.update.UpdateRepository
import io.github.stivengjekaj.inlay.update.UpdateSettings
import io.github.stivengjekaj.inlay.update.UpdateState
import io.github.stivengjekaj.inlay.update.UpdateWorker
import kotlinx.coroutines.launch

/** The settings of the update check, a "Check now" button, and the notes of a new release. */
@Composable
fun UpdateSection() {
    val context = LocalContext.current
    val repo = remember { UpdateRepository.get(context) }
    val settings = remember { UpdateSettings.of(context) }
    val state by repo.state.collectAsStateWithLifecycle()
    var enabled by remember { mutableStateOf(settings.checkEnabled) }
    var wifiOnly by remember { mutableStateOf(settings.wifiOnly) }
    val scope = rememberCoroutineScope()

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Updates", style = MaterialTheme.typography.titleMedium)
            Text("Installed version ${repo.installedVersion}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SwitchRow("Check for updates each day", enabled) {
                enabled = it
                settings.checkEnabled = it
                UpdateWorker.schedule(context)
            }
            SwitchRow("Download on Wi-Fi only", wifiOnly) {
                wifiOnly = it
                settings.wifiOnly = it
                UpdateWorker.schedule(context)
            }
            Text(describe(state), style = MaterialTheme.typography.bodyMedium)
            (state as? UpdateState.Available)?.update?.notes?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            (state as? UpdateState.Ready)?.update?.notes?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { scope.launch { repo.check() } }) { Text("Check now") }
                when (val s = state) {
                    is UpdateState.Available -> Button(onClick = { scope.launch { repo.download(s.update) } }) { Text("Download") }
                    is UpdateState.Ready -> Button(onClick = { scope.launch { Updates.installNewest(context as ComponentActivity) } }) { Text("Install") }
                    else -> Unit
                }
            }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

private fun describe(state: UpdateState): String = when (state) {
    UpdateState.Idle -> "Not checked yet."

    UpdateState.Checking -> "Checking..."

    is UpdateState.UpToDate -> "Inlay is up to date."

    is UpdateState.Available -> "Inlay ${state.update.version} is available."

    is UpdateState.Downloading -> "Downloading Inlay ${state.update.version}" + (state.progress?.let { ": ${(it * 100).toInt()} percent" } ?: "...")

    is UpdateState.Ready -> "Inlay ${state.update.version} is ready to install."

    is UpdateState.Failed -> when (state.reason) {
        UpdateState.Reason.NETWORK -> "Inlay could not reach GitHub."
        UpdateState.Reason.DOWNLOAD -> "The download did not finish."
        UpdateState.Reason.SIGNATURE -> "The update has a different signature, so Inlay did not keep it."
    }
}
