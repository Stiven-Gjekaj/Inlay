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
import io.github.stivengjekaj.inlay.editor.ListPresets
import io.github.stivengjekaj.inlay.editor.effects
import io.github.stivengjekaj.inlay.editor.kindName
import io.github.stivengjekaj.inlay.editor.withBindings
import io.github.stivengjekaj.inlay.editor.withEffects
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
import io.github.stivengjekaj.inlay.spec.ListLayer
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
    onImportFont: (() -> Unit)? = null,
    onEditRow: ((String) -> Unit)? = null
) {
    val layer = state.selected?.let { io.github.stivengjekaj.inlay.editor.findLayer(state.spec.layers, it) }
    if (layer == null) {
        Text("Tap a layer on the canvas, or in the layers list.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    val id = layer.id
    fun change(mergeKey: String? = null, f: (Layer) -> Layer) = model.update(id, mergeKey, f)
    fun bindingOf(key: String) = layer.bindings[key]
    fun bind(key: String, expression: String?) = change { l ->
        l.withBindings(if (expression == null) l.bindings - key else l.bindings + (key to expression))
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("${layer.kindName}  ${layer.id}", style = MaterialTheme.typography.titleMedium)

        val f = layer.frame
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Bindable("X", bindingOf("x"), { bind("x", it) }) { NumberField("X", f.x, { v -> model.setFrame(id, f.copy(x = v), "x") }) }
        }
        Bindable("Y", bindingOf("y"), { bind("y", it) }) { NumberField("Y", f.y, { v -> model.setFrame(id, f.copy(y = v), "y") }) }
        Bindable("Width", bindingOf("width"), { bind("width", it) }) { NumberField("Width", f.width, { v -> model.setFrame(id, f.copy(width = v), "width") }) }
        Bindable("Height", bindingOf("height"), {
            bind("height", it)
        }) { NumberField("Height", f.height, { v -> model.setFrame(id, f.copy(height = v), "height") }) }
        Bindable("Rotation", bindingOf("rotation"), { bind("rotation", it) }) {
            NumberField("Rotation (degrees)", f.rotation, { v -> model.setFrame(id, f.copy(rotation = v), "rotation") })
        }
        Bindable("Visible", bindingOf("visible"), { bind("visible", it) }) {
            Text("Visible: ${layer.visible}. Bind it to show the layer only at some times.", style = MaterialTheme.typography.bodyMedium)
        }
        Bindable("Opacity", bindingOf("opacity"), { bind("opacity", it) }) {
            Column {
                Text("Opacity ${(layer.opacity * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                Slider(value = layer.opacity, onValueChange = { v -> change("opacity") { it.withOpacity(v) } }, valueRange = 0f..1f)
            }
        }
        Text("When the widget is wider or taller than the design", style = MaterialTheme.typography.labelLarge)
        ChoiceRow(listOf(Resize.SCALE to "Keep its shape", Resize.STRETCH to "Stretch"), layer.resize) { r -> change { it.withResize(r) } }

        when (layer) {
            is RectLayer -> {
                FillEditor(layer.fill, bindingOf("fill.color"), { bind("fill.color", it) }) { fill, key -> change(key) { (it as RectLayer).copy(fill = fill) } }
                StrokeEditor(layer.stroke) { s, key -> change(key) { (it as RectLayer).copy(stroke = s) } }
                Bindable("Corner radius", bindingOf("cornerRadius"), { bind("cornerRadius", it) }) {
                    NumberField("Corner radius", layer.cornerRadius, { v ->
                        change("cornerRadius") { (it as RectLayer).copy(cornerRadius = v.coerceAtLeast(0f)) }
                    })
                }
            }

            is EllipseLayer -> {
                FillEditor(layer.fill, bindingOf("fill.color"), {
                    bind("fill.color", it)
                }) { fill, key -> change(key) { (it as EllipseLayer).copy(fill = fill) } }
                StrokeEditor(layer.stroke) { s, key -> change(key) { (it as EllipseLayer).copy(stroke = s) } }
            }

            is TextLayer -> {
                Bindable("Text", bindingOf("text"), { bind("text", it) }) {
                    var text by remember(layer.id) { mutableStateOf(layer.text) }
                    OutlinedTextField(
                        value = text,
                        onValueChange = { t ->
                            text = t
                            change("text") { (it as TextLayer).copy(text = t) }
                        },
                        label = { Text("Text") },
                        supportingText = { Text("Put a value in braces, such as {battery.level}%") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Bindable("Size", bindingOf("size"), { bind("size", it) }) {
                    NumberField("Size", layer.size, { v -> change("size") { (it as TextLayer).copy(size = v.coerceAtLeast(1f)) } })
                }
                Bindable("Color", bindingOf("color"), { bind("color", it) }) {
                    ColorField("Color", layer.color, { c -> change("color") { (it as TextLayer).copy(color = c) } })
                }
                AlignRow(layer.align) { a -> change { (it as TextLayer).copy(align = a) } }
            }

            is ClockLayer -> {
                var format by remember(layer.id) { mutableStateOf(layer.format) }
                OutlinedTextField(
                    value = format,
                    onValueChange = { t ->
                        format = t
                        change("format") { (it as ClockLayer).copy(format = t) }
                    },
                    label = { Text("Format") },
                    supportingText = { Text("HH:mm, h:mm a, EEEE d MMMM, and so on. The clock ticks by itself.") },
                    modifier = Modifier.fillMaxWidth()
                )
                Bindable("Size", bindingOf("size"), { bind("size", it) }) {
                    NumberField("Size", layer.size, { v -> change("size") { (it as ClockLayer).copy(size = v.coerceAtLeast(1f)) } })
                }
                Bindable("Color", bindingOf("color"), { bind("color", it) }) {
                    ColorField("Color", layer.color, { c -> change("color") { (it as ClockLayer).copy(color = c) } })
                }
                AlignRow(layer.align) { a -> change { (it as ClockLayer).copy(align = a) } }
            }

            is TapLayer -> {
                val action = layer.action
                val kind = when (action) {
                    is TapAction.OpenApp -> "app"
                    is TapAction.Media -> "media"
                    else -> "inlay"
                }
                ChoiceRow(listOf("inlay" to "Open Inlay", "app" to "Open an app", "media" to "Media"), kind) { choice ->
                    change {
                        (it as TapLayer).copy(
                            action = when (choice) {
                                "app" -> TapAction.OpenApp("")
                                "media" -> TapAction.Media(TapAction.Media.PLAY_PAUSE)
                                else -> TapAction.OpenInlay
                            }
                        )
                    }
                }
                if (action is TapAction.Media) {
                    ChoiceRow(
                        listOf(TapAction.Media.PLAY_PAUSE to "Play or pause", TapAction.Media.PREVIOUS to "Previous", TapAction.Media.NEXT to "Next"),
                        action.command
                    ) { c -> change { (it as TapLayer).copy(action = TapAction.Media(c)) } }
                }
                if (action is TapAction.OpenApp) {
                    var pkg by remember(layer.id) { mutableStateOf(action.packageName) }
                    OutlinedTextField(
                        value = pkg,
                        onValueChange = { t ->
                            pkg = t
                            change("package") { (it as TapLayer).copy(action = TapAction.OpenApp(t.trim())) }
                        },
                        label = { Text("App package, such as com.google.android.calendar") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            is ImageLayer -> {
                ChoiceRow(listOf(false to "My picture", true to "Album art of now playing"), layer.asset == ImageLayer.MEDIA_ART) { art ->
                    if (art) change { (it as ImageLayer).copy(asset = ImageLayer.MEDIA_ART) }
                }
                Text("Fit", style = MaterialTheme.typography.labelLarge)
                ChoiceRow(listOf(Fit.COVER to "Cover", Fit.CONTAIN to "Contain", Fit.FILL to "Fill"), layer.fit) { fit ->
                    change { (it as ImageLayer).copy(fit = fit) }
                }
                Bindable("Corner radius", bindingOf("cornerRadius"), { bind("cornerRadius", it) }) {
                    NumberField("Corner radius", layer.cornerRadius, { v ->
                        change("cornerRadius") { (it as ImageLayer).copy(cornerRadius = v.coerceAtLeast(0f)) }
                    })
                }
            }

            is PathLayer -> {
                FillEditor(layer.fill, bindingOf("fill.color"), { bind("fill.color", it) }) { fill, key -> change(key) { (it as PathLayer).copy(fill = fill) } }
                StrokeEditor(layer.stroke) { s, key -> change(key) { (it as PathLayer).copy(stroke = s) } }
                PathDataEditor(layer) { data -> change("data") { (it as PathLayer).copy(data = data) } }
            }

            is ListLayer -> {
                var source by remember(layer.id) { mutableStateOf(layer.source) }
                OutlinedTextField(
                    value = source,
                    onValueChange = { t ->
                        source = t
                        change("source") { (it as ListLayer).copy(source = t.trim()) }
                    },
                    label = { Text("Source") },
                    supportingText = { Text("A list of values, such as calendar.events. A row reads its item as item.title.") },
                    modifier = Modifier.fillMaxWidth()
                )
                NumberField("Row height", layer.rowHeight, { v -> change("rowHeight") { (it as ListLayer).copy(rowHeight = v.coerceIn(8f, 400f)) } })
                Text("Row", style = MaterialTheme.typography.labelLarge)
                ChoiceRow(ListPresets.names, "") { name ->
                    change { (it as ListLayer).copy(row = ListPresets.rows(name, it.frame.width, it.rowHeight)) }
                }
                onEditRow?.let { open ->
                    androidx.compose.material3.OutlinedButton(onClick = { open(layer.id) }) { Text("Edit the row, layer by layer (${layer.row.size})") }
                }
                ChoiceRow(listOf(false to "No lines", true to "Lines between rows"), layer.divider != null) { on ->
                    change { (it as ListLayer).copy(divider = if (on) ArgbColor(0x33FFFFFF) else null) }
                }
                layer.divider?.let { d -> ColorField("Line color", d, { c -> change("divider") { (it as ListLayer).copy(divider = c) } }) }
                Text("The list scrolls on the home screen. It shows at most 20 rows.", style = MaterialTheme.typography.bodySmall)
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
        layer.effects?.let { e -> EffectsEditor(e) { next, key -> change(key) { it.withEffects(next) } } }
    }
}

@Composable
private fun AlignRow(align: TextAlign, onAlign: (TextAlign) -> Unit) =
    ChoiceRow(listOf(TextAlign.START to "Start", TextAlign.CENTER to "Center", TextAlign.END to "End"), align, onAlign)

@Composable
private fun FillEditor(fill: Fill?, colorBinding: String?, onBinding: (String?) -> Unit, onFill: (Fill?, String?) -> Unit) {
    // The key names the field, so that typing in one field is one undo step.
    fun set(next: Fill?, key: String? = null) = onFill(next, key?.let { "fill.$it" })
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
    ChoiceRow(listOf("none" to "None", "solid" to "Color", "linear" to "Linear", "radial" to "Radial", "sweep" to "Sweep"), kind) { k ->
        set(
            when (k) {
                "solid" -> Fill.Solid(first)
                "linear" -> Fill.Linear(0f, listOf(Stop(0f, first), Stop(1f, Palette[3])))
                "radial" -> Fill.Radial(stops = listOf(Stop(0f, first), Stop(1f, Palette[3])))
                "sweep" -> Fill.Sweep(stops = listOf(Stop(0f, first), Stop(0.5f, Palette[3]), Stop(1f, first)))
                else -> null
            }
        )
    }
    when (fill) {
        is Fill.Solid -> Bindable("Fill color", colorBinding, onBinding) { ColorField("Color", fill.color, { set(Fill.Solid(it), "color") }) }

        is Fill.Linear -> {
            val a = fill.stops.firstOrNull()?.color ?: Palette[2]
            val b = fill.stops.lastOrNull()?.color ?: Palette[3]
            ColorField("Start color", a, { set(Fill.Linear(fill.angle, listOf(Stop(0f, it), Stop(1f, b))), "start") })
            ColorField("End color", b, { set(Fill.Linear(fill.angle, listOf(Stop(0f, a), Stop(1f, it))), "end") })
            NumberField("Angle (degrees)", fill.angle, { set(fill.copy(angle = it), "angle") })
        }

        is Fill.Radial -> {
            StopsEditor(fill.stops) { stops, key -> set(fill.copy(stops = stops), key) }
            NumberField("Center X (0 to 1)", fill.cx, { set(fill.copy(cx = it), "cx") })
            NumberField("Center Y (0 to 1)", fill.cy, { set(fill.copy(cy = it), "cy") })
            NumberField("Radius (0 to 1)", fill.radius, { set(fill.copy(radius = it.coerceAtLeast(0.01f)), "radius") })
        }

        is Fill.Sweep -> {
            StopsEditor(fill.stops) { stops, key -> set(fill.copy(stops = stops), key) }
            NumberField("Start angle (degrees)", fill.angle, { set(fill.copy(angle = it), "angle") })
        }

        else -> Unit
    }
}

/** The first and the last stop of a gradient. A middle stop, if there is one, keeps its color. */
@Composable
private fun StopsEditor(stops: List<Stop>, onStops: (List<Stop>, String) -> Unit) {
    val a = stops.firstOrNull()?.color ?: Palette[2]
    val b = stops.lastOrNull()?.color ?: Palette[3]
    val middle = stops.drop(1).dropLast(1)
    ColorField("Start color", a, { onStops(listOf(Stop(0f, it)) + middle + Stop(1f, b), "start") })
    ColorField("End color", b, { onStops(listOf(Stop(0f, a)) + middle + Stop(1f, it), "end") })
}

@Composable
private fun EffectsEditor(e: io.github.stivengjekaj.inlay.editor.LayerEffects, onChange: (io.github.stivengjekaj.inlay.editor.LayerEffects, String?) -> Unit) {
    fun set(next: io.github.stivengjekaj.inlay.editor.LayerEffects, key: String? = null) = onChange(next, key?.let { "effects.$it" })
    Text("Effects", style = MaterialTheme.typography.titleSmall)
    if (e.canShadow) {
        ChoiceRow(listOf(false to "No shadow", true to "Shadow"), e.shadow != null) { on ->
            set(e.copy(shadow = if (on) io.github.stivengjekaj.inlay.spec.Shadow(ArgbColor(0x66000000)) else null))
        }
        e.shadow?.let { sh ->
            ColorField("Shadow color", sh.color, { set(e.copy(shadow = sh.copy(color = it)), "shadow.color") })
            NumberField("Shadow X", sh.dx, { set(e.copy(shadow = sh.copy(dx = it)), "shadow.dx") })
            NumberField("Shadow Y", sh.dy, { set(e.copy(shadow = sh.copy(dy = it)), "shadow.dy") })
            NumberField("Shadow blur", sh.blur, { set(e.copy(shadow = sh.copy(blur = it.coerceIn(0f, 50f))), "shadow.blur") })
        }
    }
    if (e.canBlur) {
        Text("Blur ${formatNumber(e.blur)}", style = MaterialTheme.typography.bodyMedium)
        Slider(value = e.blur, onValueChange = { set(e.copy(blur = it), "blur") }, valueRange = 0f..50f)
        Text("Backdrop blur ${formatNumber(e.backdropBlur)} (blurs the layers below, inside this shape)", style = MaterialTheme.typography.bodyMedium)
        Slider(value = e.backdropBlur, onValueChange = { set(e.copy(backdropBlur = it), "backdropBlur") }, valueRange = 0f..50f)
    }
    Text("Blend", style = MaterialTheme.typography.labelLarge)
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        io.github.stivengjekaj.inlay.spec.Blend.entries.forEach { b ->
            androidx.compose.material3.FilterChip(
                selected = e.blend == b,
                onClick = { set(e.copy(blend = b)) },
                label = { Text(b.name.lowercase().replaceFirstChar { it.uppercase() }) }
            )
        }
    }
    val f = e.filter ?: io.github.stivengjekaj.inlay.spec.Filter()
    fun setFilter(next: io.github.stivengjekaj.inlay.spec.Filter, key: String) =
        set(e.copy(filter = next.takeIf { it != io.github.stivengjekaj.inlay.spec.Filter() }), "filter.$key")
    Text("Saturation ${formatNumber(f.saturation)}", style = MaterialTheme.typography.bodyMedium)
    Slider(value = f.saturation, onValueChange = { setFilter(f.copy(saturation = it), "saturation") }, valueRange = 0f..2f)
    Text("Brightness ${formatNumber(f.brightness)}", style = MaterialTheme.typography.bodyMedium)
    Slider(value = f.brightness, onValueChange = { setFilter(f.copy(brightness = it), "brightness") }, valueRange = -1f..1f)
    Text("Contrast ${formatNumber(f.contrast)}", style = MaterialTheme.typography.bodyMedium)
    Slider(value = f.contrast, onValueChange = { setFilter(f.copy(contrast = it), "contrast") }, valueRange = 0f..2f)
}

@Composable
private fun StrokeEditor(stroke: Stroke?, onStroke: (Stroke?, String?) -> Unit) {
    Text("Outline", style = MaterialTheme.typography.labelLarge)
    ChoiceRow(listOf(false to "None", true to "Outline"), stroke != null) { on -> onStroke(if (on) Stroke(2f, ArgbColor(0xFFEEEAE0.toInt())) else null, null) }
    if (stroke != null) {
        NumberField("Outline width", stroke.width, { onStroke(stroke.copy(width = it.coerceAtLeast(0f)), "stroke.width") })
        ColorField("Outline color", stroke.color, { onStroke(stroke.copy(color = it), "stroke.color") })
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
