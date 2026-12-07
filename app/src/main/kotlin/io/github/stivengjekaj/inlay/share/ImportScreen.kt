package io.github.stivengjekaj.inlay.share

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import io.github.stivengjekaj.inlay.expr.Value
import io.github.stivengjekaj.inlay.render.WidgetRenderer
import io.github.stivengjekaj.inlay.spec.Binder

/** The preview of a shared widget before the person adds it. */
@Composable
fun ImportScreen(
    pkg: WidgetPackage,
    preview: ImportPreview,
    renderer: WidgetRenderer,
    scope: (String) -> Value,
    onAdd: () -> Unit,
    onCancel: () -> Unit
) {
    val picture = remember(pkg) {
        pkg.preview?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
            ?: renderer.render(Binder.bind(pkg.spec, scope), 600, (600 * pkg.spec.designHeight / pkg.spec.designWidth).toInt())
    }
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Add a shared widget", style = MaterialTheme.typography.headlineSmall)
        Image(picture.asImageBitmap(), contentDescription = preview.name, modifier = Modifier.fillMaxWidth())
        Text(preview.name, style = MaterialTheme.typography.titleLarge)
        if (preview.author.isNotBlank()) Text("By ${preview.author}", style = MaterialTheme.typography.bodyLarge)
        Text("Licence: ${preview.license}", style = MaterialTheme.typography.bodyMedium)
        Text(
            if (preview.sources.isEmpty()) "It reads no data from your phone." else "It reads: ${preview.sources.sorted().joinToString(", ")}.",
            style = MaterialTheme.typography.bodyMedium
        )
        if (preview.pictures + preview.fonts > 0) {
            Text("It brings ${preview.pictures} pictures and ${preview.fonts} fonts.", style = MaterialTheme.typography.bodyMedium)
        }
        Text(
            "The preview comes from the person who shared the widget. Import widgets only from people that you trust.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text("Cancel") }
            Button(onClick = onAdd, modifier = Modifier.weight(1f)) { Text("Add to my widgets") }
        }
    }
}
