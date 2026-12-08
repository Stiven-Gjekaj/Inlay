package io.github.stivengjekaj.inlay.gallery

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private const val SOURCE = "https://github.com/Stiven-Gjekaj/Inlay"

/** The version, the licences, the privacy facts, and the links to the source and the issues. */
@Composable
fun AboutSection() {
    val context = LocalContext.current
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"
    }
    fun open(url: String) = runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("About Inlay $version", style = MaterialTheme.typography.titleMedium)
            Text("The code is GPL-3.0. Widgets that you share are CC BY-NC 4.0 unless you choose another licence.", style = MaterialTheme.typography.bodyMedium)
            Text(
                "No account, no analytics. Inlay uses the network only for weather, when you turn it on, and for the update check of the GitHub build.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { open(SOURCE) }) { Text("Source code") }
                TextButton(onClick = { open("$SOURCE/issues") }) { Text("Report a problem") }
                TextButton(onClick = { open("$SOURCE/blob/main/docs/plugins.md") }) { Text("Make a plugin") }
            }
        }
    }
}
