package io.github.stivengjekaj.inlay.plugins

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.stivengjekaj.inlay.sources.plugin.PluginInfo

/** The plugin apps on the phone. A plugin gives no values until the person turns it on here. */
@Composable
fun PluginsScreen(plugins: List<PluginInfo>, enabled: Set<String>, onToggle: (String, Boolean) -> Unit, onBack: () -> Unit) {
    var on by remember { mutableStateOf(enabled) }
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("Back") }
            Text("Plugins", style = MaterialTheme.typography.headlineSmall)
        }
        Text(
            "A plugin is a separate app that gives values to your widgets. Turn a plugin on before a widget can read it.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (plugins.isEmpty()) {
            Text("No plugin is on this phone.", style = MaterialTheme.typography.bodyLarge)
        }
        plugins.forEach { p ->
            val ns = p.metadata.namespace
            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(p.metadata.label, style = MaterialTheme.typography.titleMedium)
                    Text("From ${p.appLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    p.metadata.fields.forEach { f ->
                        Text("plugin.$ns.${f.name}: ${f.label}", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Switch(
                    checked = ns in on,
                    onCheckedChange = { checked ->
                        on = if (checked) on + ns else on - ns
                        onToggle(ns, checked)
                    }
                )
            }
        }
    }
}
