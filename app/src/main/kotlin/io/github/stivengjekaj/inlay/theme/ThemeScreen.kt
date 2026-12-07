package io.github.stivengjekaj.inlay.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.stivengjekaj.inlay.editor.ui.ColorField
import io.github.stivengjekaj.inlay.sources.Theme
import io.github.stivengjekaj.inlay.spec.ArgbColor

private val LABELS = mapOf(
    "background" to "Background",
    "surface" to "Surface",
    "text" to "Text",
    "muted" to "Muted text",
    "accent" to "Accent",
    "accent2" to "Second accent"
)

/**
 * The global theme. A widget uses it through bindings such as theme.accent, so a change here changes every widget
 * that reads it.
 */
@Composable
fun ThemeScreen(
    initial: Theme,
    fonts: List<Pair<String, String>>,
    wallpaper: List<Int>?,
    warnings: (Theme) -> List<String>,
    onSave: (Theme) -> Unit,
    onBack: () -> Unit
) {
    var theme by remember { mutableStateOf(initial) }
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("Back") }
            Text("Theme", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            Button(onClick = { onSave(theme) }) { Text("Save") }
        }
        Text(
            "A widget follows the theme where a binding reads it, for example theme.accent for a fill color.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Theme.NAMES.forEach { name ->
            ColorField(LABELS.getValue(name), ArgbColor(theme.colors.getValue(name)), { c -> theme = theme.copy(colors = theme.colors + (name to c.argb)) })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Accents from the wallpaper", style = MaterialTheme.typography.bodyLarge)
                Text(
                    if (wallpaper.isNullOrEmpty()) {
                        "Your phone gives no wallpaper colors."
                    } else {
                        "The accent and the second accent take the main colors of your wallpaper."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = theme.useWallpaper, onCheckedChange = { theme = theme.copy(useWallpaper = it) })
        }
        if (!wallpaper.isNullOrEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                wallpaper.forEach { Box(Modifier.size(32.dp).background(Color(it), CircleShape)) }
            }
        }
        Text("Heading font", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            fonts.forEach { (id, label) ->
                FilterChip(selected = theme.headingFont == id, onClick = { theme = theme.copy(headingFont = id) }, label = { Text(label) })
            }
        }
        Text("Body font", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            fonts.forEach { (id, label) ->
                FilterChip(selected = theme.bodyFont == id, onClick = { theme = theme.copy(bodyFont = id) }, label = { Text(label) })
            }
        }
        warnings(theme).forEach { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
        TextButton(onClick = { theme = Theme.DEFAULT }) { Text("Back to the Inlay colors") }
        Box(Modifier.fillMaxWidth())
    }
}
