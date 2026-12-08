package io.github.stivengjekaj.inlay.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.stivengjekaj.inlay.expr.Value
import io.github.stivengjekaj.inlay.render.WidgetRenderer
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** What the gallery can do with a widget. */
class GalleryActions(
    val onPlace: (WidgetSpec) -> Unit,
    val onNew: () -> Unit,
    val onEdit: (WidgetSpec) -> Unit,
    val onEditCopy: (WidgetSpec) -> Unit,
    val onDelete: (WidgetSpec) -> Unit,
    val isOnHomeScreen: (WidgetSpec) -> Boolean,
    val onShareFile: (WidgetSpec) -> Unit = {},
    val shareText: (WidgetSpec) -> String? = { null },
    val onCopyText: (String) -> Unit = {},
    val onImportFile: () -> Unit = {},
    val onPaste: () -> Unit = {},
    val onTheme: () -> Unit = {},
    val onPlugins: () -> Unit = {},
    val onWeather: () -> Unit = {}
)

/** The widgets of the person, then the samples. */
@Composable
fun GalleryScreen(
    myWidgets: List<WidgetSpec>,
    samples: List<WidgetSpec>,
    renderer: WidgetRenderer,
    canPin: Boolean,
    readValues: () -> (String) -> Value,
    actions: GalleryActions,
    modifier: Modifier = Modifier,
    footer: @Composable () -> Unit = {}
) {
    // The previews show live values. They read the sources again at each whole minute while the screen shows.
    var minute by remember { mutableLongStateOf(System.currentTimeMillis() / 60_000) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000 - System.currentTimeMillis() % 60_000)
            minute = System.currentTimeMillis() / 60_000
        }
    }
    // The read queries the calendar, so it runs off the main thread. The previews show no values until it is done.
    val scope by produceState<(String) -> Value>(initialValue = { Value.None }, minute) {
        value = withContext(Dispatchers.IO) { readValues() }
    }
    var deleting by remember { mutableStateOf<WidgetSpec?>(null) }
    var sharing by remember { mutableStateOf<WidgetSpec?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize().safeDrawingPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(Modifier.padding(bottom = 8.dp)) {
                Text("Inlay", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onBackground)
                Text("Home screen widgets, drawn to the pixel.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text(
                        "My widgets",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = actions.onNew) { Text("New widget") }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = actions.onImportFile) { Text("Import a file") }
                    TextButton(onClick = actions.onPaste) { Text("Paste a text") }
                    TextButton(onClick = actions.onTheme) { Text("Theme") }
                    TextButton(onClick = actions.onPlugins) { Text("Plugins") }
                    TextButton(onClick = actions.onWeather) { Text("Weather") }
                }
            }
        }
        if (myWidgets.isEmpty()) {
            item {
                Text(
                    "Tap New widget, or Edit a copy on a sample below.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        items(myWidgets, key = { "mine-" + it.id }) { spec ->
            WidgetCard(spec, renderer, scope, canPin, actions.onPlace) {
                TextButton(onClick = { actions.onEdit(spec) }) { Text("Edit") }
                TextButton(onClick = { sharing = spec }) { Text("Share") }
                TextButton(onClick = { deleting = spec }) { Text("Delete") }
            }
        }
        item { Text("Samples", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground) }
        items(samples, key = { "sample-" + it.id }) { spec ->
            WidgetCard(spec, renderer, scope, canPin, actions.onPlace) {
                TextButton(onClick = { actions.onEditCopy(spec) }) { Text("Edit a copy") }
            }
        }
        item { footer() }
    }

    sharing?.let { spec ->
        val text = remember(spec) { actions.shareText(spec) }
        AlertDialog(
            onDismissRequest = { sharing = null },
            title = { Text("Share ${spec.name}") },
            text = {
                Text(
                    if (text == null) {
                        "The widget has pictures or imported fonts, so it goes as a file. Its licence is in your settings."
                    } else {
                        "Send it as a file, or copy it as a short text for a message."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    actions.onShareFile(spec)
                    sharing = null
                }) { Text("Share as a file") }
            },
            dismissButton = {
                if (text != null) {
                    TextButton(onClick = {
                        actions.onCopyText(text)
                        sharing = null
                    }) { Text("Copy as text") }
                }
            }
        )
    }

    deleting?.let { spec ->
        val onHome = actions.isOnHomeScreen(spec)
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete ${spec.name}?") },
            text = {
                Text(
                    if (onHome) {
                        "This widget is on your home screen. It then shows the Inlay card until you remove it there."
                    } else {
                        "You cannot undo this."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    actions.onDelete(spec)
                    deleting = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun WidgetCard(
    spec: WidgetSpec,
    renderer: WidgetRenderer,
    scope: (String) -> Value,
    canPin: Boolean,
    onPlace: (WidgetSpec) -> Unit,
    extra: @Composable () -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(spec.name, style = MaterialTheme.typography.titleMedium)
            WidgetPreview(spec, renderer, scope)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (canPin) OutlinedButton(onClick = { onPlace(spec) }) { Text("Place") }
                extra()
            }
            if (!canPin) {
                Text(
                    "Your launcher cannot place widgets from an app. Add the Inlay widget from the widget list of your launcher.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
