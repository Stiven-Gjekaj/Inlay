package io.github.stivengjekaj.inlay.editor.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.stivengjekaj.inlay.editor.EditorModel
import io.github.stivengjekaj.inlay.editor.EditorState
import io.github.stivengjekaj.inlay.editor.kindName
import io.github.stivengjekaj.inlay.editor.withBindings
import io.github.stivengjekaj.inlay.editor.withOpacity
import io.github.stivengjekaj.inlay.editor.withResize
import io.github.stivengjekaj.inlay.spec.ArgbColor
import io.github.stivengjekaj.inlay.spec.ClockLayer
import io.github.stivengjekaj.inlay.spec.EllipseLayer
import io.github.stivengjekaj.inlay.spec.Fill
import io.github.stivengjekaj.inlay.spec.Fit
import io.github.stivengjekaj.inlay.spec.GroupLayer
import io.github.stivengjekaj.inlay.spec.ImageLayer
import io.github.stivengjekaj.inlay.spec.Layer
import io.github.stivengjekaj.inlay.spec.PathLayer
import io.github.stivengjekaj.inlay.spec.RectLayer
import io.github.stivengjekaj.inlay.spec.Resize
import io.github.stivengjekaj.inlay.spec.Stop
import io.github.stivengjekaj.inlay.spec.Stroke
import io.github.stivengjekaj.inlay.spec.TapAction
import io.github.stivengjekaj.inlay.spec.TapLayer
import io.github.stivengjekaj.inlay.spec.TextAlign
import io.github.stivengjekaj.inlay.spec.TextLayer

/** The properties of the selected layer. Each field changes the spec at once. */
@Composable
fun PropertiesPanel(
    state: EditorState,
    model: EditorModel,
    fonts: List<Pair<String, String>> = io.github.stivengjekaj.inlay.render.AssetFontProvider.BUNDLED,
    onImportFont: (() -> Unit)? = null
) {
    val layer = state.selected?.let { io.github.stivengjekaj.inlay.editor.findLayer(state.spec.layers, it) }
    if (layer == null) {
        Text("Tap a layer on the canvas, or in the layers list.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    val id = layer.id
    fun change(f: (Layer) -> Layer) = model.update(id, f)
    fun bindingOf(key: String) = layer.bindings[key]
    fun bind(key: String, expression: String?) = change { l ->
        l.withBindings(if (expression == null) l.bindings - key else l.bindings + (key to expression))
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("${layer.kindName}  ${layer.id}", style = MaterialTheme.typography.titleMedium)

        val f = layer.frame
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Bindable("X", bindingOf("x"), { bind("x", it) }) { NumberField("X", f.x, { v -> model.setFrame(id, f.copy(x = v)) }) }
        }
        Bindable("Y", bindingOf("y"), { bind("y", it) }) { NumberField("Y", f.y, { v -> model.setFrame(id, f.copy(y = v)) }) }
        Bindable("Width", bindingOf("width"), { bind("width", it) }) { NumberField("Width", f.width, { v -> model.setFrame(id, f.copy(width = v)) }) }
        Bindable("Height", bindingOf("height"), { bind("height", it) }) { NumberField("Height", f.height, { v -> model.setFrame(id, f.copy(height = v)) }) }
        Bindable("Rotation", bindingOf("rotation"), { bind("rotation", it) }) {
            NumberField("Rotation (degrees)", f.rotation, { v -> model.setFrame(id, f.copy(rotation = v)) })
        }
        Bindable("Visible", bindingOf("visible"), { bind("visible", it) }) {
            Text("Visible: ${layer.visible}. Bind it to show the layer only at some times.", style = MaterialTheme.typography.bodyMedium)
        }
        Bindable("Opacity", bindingOf("opacity"), { bind("opacity", it) }) {
            Column {
                Text("Opacity ${(layer.opacity * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                Slider(value = layer.opacity, onValueChange = { v -> change { it.withOpacity(v) } }, valueRange = 0f..1f)
            }
        }
        Text("When the widget is wider or taller than the design", style = MaterialTheme.typography.labelLarge)
        ChoiceRow(listOf(Resize.SCALE to "Keep its shape", Resize.STRETCH to "Stretch"), layer.resize) { r -> change { it.withResize(r) } }

        when (layer) {
            is RectLayer -> {
                FillEditor(layer.fill, bindingOf("fill.color"), { bind("fill.color", it) }) { fill -> change { (it as RectLayer).copy(fill = fill) } }
                StrokeEditor(layer.stroke) { s -> change { (it as RectLayer).copy(stroke = s) } }
                Bindable("Corner radius", bindingOf("cornerRadius"), { bind("cornerRadius", it) }) {
                    NumberField("Corner radius", layer.cornerRadius, { v -> change { (it as RectLayer).copy(cornerRadius = v.coerceAtLeast(0f)) } })
                }
            }

            is EllipseLayer -> {
                FillEditor(layer.fill, bindingOf("fill.color"), { bind("fill.color", it) }) { fill -> change { (it as EllipseLayer).copy(fill = fill) } }
                StrokeEditor(layer.stroke) { s -> change { (it as EllipseLayer).copy(stroke = s) } }
            }

            is TextLayer -> {
                Bindable("Text", bindingOf("text"), { bind("text", it) }) {
                    var text by remember(layer.id) { mutableStateOf(layer.text) }
                    OutlinedTextField(
                        value = text,
                        onValueChange = { t ->
                            text = t
                            change { (it as TextLayer).copy(text = t) }
                        },
                        label = { Text("Text") },
                        supportingText = { Text("Put a value in braces, such as {battery.level}%") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Bindable("Size", bindingOf("size"), { bind("size", it) }) {
                    NumberField("Size", layer.size, { v -> change { (it as TextLayer).copy(size = v.coerceAtLeast(1f)) } })
                }
                Bindable("Color", bindingOf("color"), { bind("color", it) }) {
                    ColorField("Color", layer.color, { c -> change { (it as TextLayer).copy(color = c) } })
                }
                AlignRow(layer.align) { a -> change { (it as TextLayer).copy(align = a) } }
            }

            is ClockLayer -> {
                var format by remember(layer.id) { mutableStateOf(layer.format) }
                OutlinedTextField(
                    value = format,
                    onValueChange = { t ->
                        format = t
                        change { (it as ClockLayer).copy(format = t) }
                    },
                    label = { Text("Format") },
                    supportingText = { Text("HH:mm, h:mm a, EEEE d MMMM, and so on. The clock ticks by itself.") },
                    modifier = Modifier.fillMaxWidth()
                )
                Bindable("Size", bindingOf("size"), { bind("size", it) }) {
                    NumberField("Size", layer.size, { v -> change { (it as ClockLayer).copy(size = v.coerceAtLeast(1f)) } })
                }
                Bindable("Color", bindingOf("color"), { bind("color", it) }) {
                    ColorField("Color", layer.color, { c -> change { (it as ClockLayer).copy(color = c) } })
                }
                AlignRow(layer.align) { a -> change { (it as ClockLayer).copy(align = a) } }
            }

            is TapLayer -> {
                val action = layer.action
                ChoiceRow(listOf("inlay" to "Open Inlay", "app" to "Open an app"), if (action is TapAction.OpenApp) "app" else "inlay") { choice ->
                    change { (it as TapLayer).copy(action = if (choice == "app") TapAction.OpenApp("") else TapAction.OpenInlay) }
                }
                if (action is TapAction.OpenApp) {
                    var pkg by remember(layer.id) { mutableStateOf(action.packageName) }
                    OutlinedTextField(
                        value = pkg,
                        onValueChange = { t ->
                            pkg = t
                            change { (it as TapLayer).copy(action = TapAction.OpenApp(t.trim())) }
                        },
                        label = { Text("App package, such as com.google.android.calendar") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            is ImageLayer -> {
                Text("Fit", style = MaterialTheme.typography.labelLarge)
                ChoiceRow(listOf(Fit.COVER to "Cover", Fit.CONTAIN to "Contain", Fit.FILL to "Fill"), layer.fit) { fit ->
                    change { (it as ImageLayer).copy(fit = fit) }
                }
                Bindable("Corner radius", bindingOf("cornerRadius"), { bind("cornerRadius", it) }) {
                    NumberField("Corner radius", layer.cornerRadius, { v -> change { (it as ImageLayer).copy(cornerRadius = v.coerceAtLeast(0f)) } })
                }
            }

            is PathLayer -> {
                FillEditor(layer.fill, bindingOf("fill.color"), { bind("fill.color", it) }) { fill -> change { (it as PathLayer).copy(fill = fill) } }
                StrokeEditor(layer.stroke) { s -> change { (it as PathLayer).copy(stroke = s) } }
                PathDataEditor(layer) { data -> change { (it as PathLayer).copy(data = data) } }
            }

            is GroupLayer -> {
                Text("A group moves its layers together. Their frames are inside the frame of the group.", style = MaterialTheme.typography.bodyMedium)
                ChoiceRow(listOf(false to "Normal group", true to "Mask"), layer.mask) { on -> model.setMask(layer.id, on) }
                if (layer.mask) {
                    Text(
                        "The first layer in the group is the mask. The others show only where the mask is opaque.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun AlignRow(align: TextAlign, onAlign: (TextAlign) -> Unit) =
    ChoiceRow(listOf(TextAlign.START to "Start", TextAlign.CENTER to "Center", TextAlign.END to "End"), align, onAlign)

@Composable
private fun FillEditor(fill: Fill?, colorBinding: String?, onBinding: (String?) -> Unit, onFill: (Fill?) -> Unit) {
    Text("Fill", style = MaterialTheme.typography.labelLarge)
    val kind = when (fill) {
        null -> "none"
        is Fill.Solid -> "solid"
        is Fill.Linear -> "linear"
        is Fill.Radial -> "radial"
        is Fill.Sweep -> "sweep"
    }
    val first = when (fill) {
        is Fill.Solid -> fill.color
        is Fill.Linear -> fill.stops.firstOrNull()?.color ?: Palette[2]
        is Fill.Radial -> fill.stops.firstOrNull()?.color ?: Palette[2]
        is Fill.Sweep -> fill.stops.firstOrNull()?.color ?: Palette[2]
        null -> Palette[2]
    }
    ChoiceRow(listOf("none" to "None", "solid" to "Color", "linear" to "Gradient"), kind) { k ->
        onFill(
            when (k) {
                "solid" -> Fill.Solid(first)
                "linear" -> Fill.Linear(0f, listOf(Stop(0f, first), Stop(1f, Palette[3])))
                else -> null
            }
        )
    }
    when (fill) {
        is Fill.Solid -> Bindable("Fill color", colorBinding, onBinding) { ColorField("Color", fill.color, { onFill(Fill.Solid(it)) }) }

        is Fill.Linear -> {
            val a = fill.stops.firstOrNull()?.color ?: Palette[2]
            val b = fill.stops.lastOrNull()?.color ?: Palette[3]
            ColorField("Start color", a, { onFill(Fill.Linear(fill.angle, listOf(Stop(0f, it), Stop(1f, b)))) })
            ColorField("End color", b, { onFill(Fill.Linear(fill.angle, listOf(Stop(0f, a), Stop(1f, it)))) })
            NumberField("Angle (degrees)", fill.angle, { onFill(fill.copy(angle = it)) })
        }

        else -> Unit
    }
}

@Composable
private fun StrokeEditor(stroke: Stroke?, onStroke: (Stroke?) -> Unit) {
    Text("Outline", style = MaterialTheme.typography.labelLarge)
    ChoiceRow(listOf(false to "None", true to "Outline"), stroke != null) { on -> onStroke(if (on) Stroke(2f, ArgbColor(0xFFEEEAE0.toInt())) else null) }
    if (stroke != null) {
        NumberField("Outline width", stroke.width, { onStroke(stroke.copy(width = it.coerceAtLeast(0f))) })
        ColorField("Outline color", stroke.color, { onStroke(stroke.copy(color = it)) })
    }
}

@Composable
private fun PathDataEditor(layer: PathLayer, onData: (String) -> Unit) {
    Text("Shape", style = MaterialTheme.typography.labelLarge)
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        io.github.stivengjekaj.inlay.editor.PathPresets.all.forEach { (name, data) ->
            androidx.compose.material3.FilterChip(selected = layer.data == data, onClick = { onData(data) }, label = { Text(name) })
        }
    }
    var text by remember(layer.id) { mutableStateOf(layer.data) }
    val ok = io.github.stivengjekaj.inlay.render.PathCache.parse(text) != null
    OutlinedTextField(
        value = text,
        onValueChange = { t ->
            text = t
            if (io.github.stivengjekaj.inlay.render.PathCache.parse(t) != null) onData(t)
        },
        label = { Text("SVG path data, in a ${formatNumber(layer.viewWidth)} by ${formatNumber(layer.viewHeight)} box") },
        isError = !ok,
        supportingText = { Text(if (ok) "M, L, C, Q, A, and Z, as in SVG." else "This path data does not parse.") },
        modifier = Modifier.fillMaxWidth()
    )
}
