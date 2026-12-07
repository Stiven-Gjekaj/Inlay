package io.github.stivengjekaj.inlay.share

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** The name and the licence that go into the widgets that the person shares. */
class ShareSettings(context: Context) {
    private val prefs = context.getSharedPreferences("share", Context.MODE_PRIVATE)

    var author: String
        get() = prefs.getString("author", "").orEmpty()
        set(value) = prefs.edit().putString("author", value.take(80)).apply()

    var license: String
        get() = prefs.getString("license", Meta.DEFAULT_LICENSE) ?: Meta.DEFAULT_LICENSE
        set(value) = prefs.edit().putString("license", value).apply()

    companion object {
        val LICENSES = listOf("CC BY-NC 4.0", "CC BY 4.0", "CC BY-SA 4.0", "CC0 1.0")
    }
}

@Composable
fun ShareSettingsSection() {
    val context = LocalContext.current
    val settings = remember { ShareSettings(context) }
    var author by remember { mutableStateOf(settings.author) }
    var license by remember { mutableStateOf(settings.license) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Sharing", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = author,
                onValueChange = {
                    author = it
                    settings.author = it
                },
                label = { Text("Your name for shared widgets (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Text("Licence of the widgets that you share", style = MaterialTheme.typography.labelLarge)
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ShareSettings.LICENSES.forEach { l ->
                    FilterChip(selected = license == l, onClick = {
                        license = l
                        settings.license = l
                    }, label = { Text(l) })
                }
            }
        }
    }
}
