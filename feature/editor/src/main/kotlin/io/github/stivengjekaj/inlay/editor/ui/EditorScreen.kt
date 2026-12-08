package io.github.stivengjekaj.inlay.editor.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.stivengjekaj.inlay.editor.EditorModel
import io.github.stivengjekaj.inlay.editor.LayerKind
import io.github.stivengjekaj.inlay.editor.RowSession
import io.github.stivengjekaj.inlay.expr.Value
import io.github.stivengjekaj.inlay.render.WidgetRenderer
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import kotlinx.coroutines.delay

/** The sizes of common launcher cells, as design sizes. */
val SizePresets = listOf("2x1" to (110f to 40f), "2x2" to (110f to 110f), "4x1" to (250f to 40f), "4x2" to (250f to 110f), "4x4" to (250f to 250f))

/** The editor: the canvas, the size presets, the add menu, and the layers and properties panels. */
@Composable
fun EditorScreen(
    model: EditorModel,
    renderer: WidgetRenderer,
    readValues: () -> (String) -> Value,
    onSave: (WidgetSpec) -> Unit,
    onPlace: (WidgetSpec) -> Unit,
    onBack: () -> Unit,
    onAddPicture: (() -> Unit)? = null,
    fonts: () -> List<Pair<String, String>> = { io.github.stivengjekaj.inlay.render.AssetFontProvider.BUNDLED },
    onImportFont: (() -> Unit)? = null
) {
    val state by model.state.collectAsStateWithLifecycle()
    var minute by remember { mutableLongStateOf(System.currentTimeMillis() / 60_000) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000 - System.currentTimeMillis() % 60_000)
            minute = System.currentTimeMillis() / 60_000
        }
    }
    val scope = remember(minute) { readValues() }
    var tab by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf(state.spec.name) }

    // While a person edits the row of a list, the canvas and the panels show the row, and each change goes back into the list.
    var rowListId by remember { mutableStateOf<String?>(null) }
    val session = remember(rowListId) { rowListId?.let { RowSession.open(model, it) } }
    val active = session?.model ?: model
    val activeState by active.state.collectAsStateWithLifecycle()
    LaunchedEffect(session) { session?.model?.state?.collect { session.push() } }
    val activeScope = remember(session, scope) { session?.scope(scope) ?: scope }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (session == null) {
                TextButton(onClick = onBack) { Text("Back") }
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        model.rename(it)
                    },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            } else {
                TextButton(onClick = {
                    session.push()
                    rowListId = null
                }) { Text("Done") }
                Text("The row of ${session.listId}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            }
            TextButton(onClick = active::undo, enabled = activeState.canUndo) { Text("Undo") }
            TextButton(onClick = active::redo, enabled = activeState.canRedo) { Text("Redo") }
        }
        Box(Modifier.fillMaxWidth().height(260.dp).padding(16.dp), contentAlignment = Alignment.Center) {
            EditorCanvas(activeState, active, renderer, activeScope, Modifier.fillMaxSize())
        }
        if (session == null) {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SizePresets.forEach { (label, size) ->
                    val on = state.spec.designWidth == size.first && state.spec.designHeight == size.second
                    FilterChip(selected = on, onClick = { model.setDesignSize(size.first, size.second) }, label = { Text(label) })
                }
            }
        } else {
            Text(
                "One row of the list. A row reads its item as item.title, item.time, and so on. The preview shows the first item.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                LayerKind.RECT to "+ Rectangle",
                LayerKind.ELLIPSE to "+ Ellipse",
                LayerKind.TEXT to "+ Text",
                LayerKind.CLOCK to "+ Clock",
                LayerKind.TAP to "+ Tap area",
                LayerKind.LIST to "+ List"
            )
                .filter { (kind, _) -> session == null || kind in RowSession.KINDS }
                .forEach { (kind, label) -> OutlinedButton(onClick = { active.add(kind) }) { Text(label) } }
            if (session == null) onAddPicture?.let { pick -> OutlinedButton(onClick = pick) { Text("+ Picture") } }
        }
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Properties") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Layers") })
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
            if (tab == 0) {
                PropertiesPanel(activeState, active, fonts(), onImportFont, onEditRow = if (session == null) ({ rowListId = it }) else null)
            } else {
                LayersPanel(activeState, active)
            }
        }
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                session?.push()
                onSave(model.state.value.spec)
            }, modifier = Modifier.weight(1f)) { Text("Save") }
            Button(onClick = {
                session?.push()
                onPlace(model.state.value.spec)
            }, modifier = Modifier.weight(1f)) { Text("Place on home screen") }
        }
        Text(
            "Widgets update when a value that they read changes.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
        )
    }
}
