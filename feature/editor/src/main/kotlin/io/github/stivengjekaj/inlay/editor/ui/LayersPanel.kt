package io.github.stivengjekaj.inlay.editor.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.stivengjekaj.inlay.editor.EditorModel
import io.github.stivengjekaj.inlay.editor.EditorState
import io.github.stivengjekaj.inlay.editor.kindName
import io.github.stivengjekaj.inlay.editor.withVisible

/** The layers, the top layer first. Each row selects its layer, and has its own actions. */
@Composable
fun LayersPanel(state: EditorState, model: EditorModel) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (state.spec.layers.isEmpty()) Text("No layers. Add one above.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        state.spec.layers.asReversed().forEach { layer ->
            val selected = layer.id == state.selected
            Column(
                Modifier.fillMaxWidth()
                    .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else Color.Transparent)
                    .clickable { model.select(layer.id) }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${layer.kindName}  ${layer.id}" + if (layer.visible) "" else "  (hidden)",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (selected) {
                    Row {
                        TextButton(onClick = { model.update(layer.id) { it.withVisible(!it.visible) } }) { Text(if (layer.visible) "Hide" else "Show") }
                        TextButton(onClick = { model.moveUp(layer.id) }) { Text("Up") }
                        TextButton(onClick = { model.moveDown(layer.id) }) { Text("Down") }
                        TextButton(onClick = { model.duplicate(layer.id) }) { Text("Copy") }
                        TextButton(onClick = { model.delete(layer.id) }) { Text("Delete") }
                    }
                }
            }
        }
    }
}
