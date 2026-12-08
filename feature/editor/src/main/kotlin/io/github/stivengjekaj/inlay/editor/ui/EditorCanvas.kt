package io.github.stivengjekaj.inlay.editor.ui

import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import io.github.stivengjekaj.inlay.editor.EditorModel
import io.github.stivengjekaj.inlay.editor.EditorState
import io.github.stivengjekaj.inlay.editor.Handle
import io.github.stivengjekaj.inlay.editor.handleAtBound
import io.github.stivengjekaj.inlay.editor.hitTestBound
import io.github.stivengjekaj.inlay.editor.snap
import io.github.stivengjekaj.inlay.editor.snapLines
import io.github.stivengjekaj.inlay.expr.Value
import io.github.stivengjekaj.inlay.remote.nativeSlots
import io.github.stivengjekaj.inlay.render.WidgetRenderer
import io.github.stivengjekaj.inlay.render.placementFor
import io.github.stivengjekaj.inlay.spec.Binder
import io.github.stivengjekaj.inlay.spec.ClockLayer
import io.github.stivengjekaj.inlay.spec.Frame
import io.github.stivengjekaj.inlay.spec.ListLayer
import io.github.stivengjekaj.inlay.spec.Resize
import io.github.stivengjekaj.inlay.spec.TapLayer
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/** Snapping works within this distance, in design units. */
private const val SNAP_THRESHOLD = 3f

/** A finger can hold a corner handle within this distance, in pixels. */
private const val HANDLE_RADIUS_PX = 48f

/**
 * The editor canvas. It shows the bitmap of the same renderer as the home screen, with live values. A tap selects
 * a layer. A drag moves the selected layer, or resizes it from a corner. Both snap to the design and to the other
 * layers, and show a guide line when they snap.
 */
@Composable
fun EditorCanvas(state: EditorState, model: EditorModel, renderer: WidgetRenderer, scope: (String) -> Value, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier) {
        val spec = state.spec
        val aspect = spec.designWidth / spec.designHeight
        val wPx = min(constraints.maxWidth.toFloat(), constraints.maxHeight * aspect).toInt().coerceAtLeast(1)
        val hPx = (wPx / aspect).toInt().coerceAtLeast(1)
        val density = LocalDensity.current
        val bound = remember(spec, scope) { Binder.bind(spec, scope) }
        val bitmap = remember(bound, wPx, hPx) { renderer.render(bound, wPx, hPx).asImageBitmap() }
        val placement = remember(spec, wPx, hPx) { placementFor(spec, wPx, hPx) }
        val current by rememberUpdatedState(state)
        var guideX by remember { mutableStateOf<Float?>(null) }
        var guideY by remember { mutableStateOf<Float?>(null) }

        Box(
            Modifier
                .size(with(density) { wPx.toDp() }, with(density) { hPx.toDp() })
                .pointerInput(placement) {
                    detectTapGestures { p -> model.select(hitTestBound(current.spec, scope, placement, p.x, p.y)) }
                }
                .pointerInput(placement) {
                    var id: String? = null
                    var handle: Handle? = null
                    var start = Frame(0f, 0f, 0f, 0f)
                    var total = Offset.Zero
                    var stretchX = 1f
                    var stretchY = 1f
                    detectDragGestures(
                        onDragStart = { p ->
                            val s = current.spec
                            val selected = s.layers.firstOrNull { it.id == current.selected }
                            val onSelected = handleAtBound(s, scope, current.selected, placement, p.x, p.y, HANDLE_RADIUS_PX)
                            val layer = if (onSelected != null) selected else s.layers.firstOrNull { it.id == hitTestBound(s, scope, placement, p.x, p.y) }
                            id = layer?.id
                            handle = onSelected ?: if (layer != null) Handle.MOVE else null
                            if (layer != null) {
                                model.select(layer.id)
                                start = layer.frame
                                val shown = placement.layout(layer)
                                stretchX = if (layer.resize == Resize.STRETCH) layer.frame.width / shown.width else 1f
                                stretchY = if (layer.resize == Resize.STRETCH) layer.frame.height / shown.height else 1f
                                total = Offset.Zero
                                model.beginGesture()
                            }
                        },
                        onDragEnd = {
                            model.endGesture()
                            guideX = null
                            guideY = null
                        },
                        onDragCancel = {
                            model.endGesture()
                            guideX = null
                            guideY = null
                        },
                        onDrag = { change, delta ->
                            val layerId = id ?: return@detectDragGestures
                            change.consume()
                            total += delta
                            val dx = total.x / placement.scale * stretchX
                            val dy = total.y / placement.scale * stretchY
                            val lines = snapLines(current.spec, layerId)
                            val next = when (handle) {
                                Handle.MOVE -> {
                                    val x = snapEdges(start.x + dx, start.width, lines.x)
                                    val y = snapEdges(start.y + dy, start.height, lines.y)
                                    guideX = x.second
                                    guideY = y.second
                                    start.copy(x = x.first, y = y.first)
                                }

                                Handle.BOTTOM_RIGHT -> start.copy(
                                    width = snap(start.x + start.width + dx, lines.x, SNAP_THRESHOLD) - start.x,
                                    height = snap(start.y + start.height + dy, lines.y, SNAP_THRESHOLD) - start.y
                                )

                                Handle.TOP_LEFT -> {
                                    val x = snap(start.x + dx, lines.x, SNAP_THRESHOLD)
                                    val y = snap(start.y + dy, lines.y, SNAP_THRESHOLD)
                                    start.copy(x = x, y = y, width = start.x + start.width - x, height = start.y + start.height - y)
                                }

                                Handle.TOP_RIGHT -> {
                                    val y = snap(start.y + dy, lines.y, SNAP_THRESHOLD)
                                    start.copy(
                                        y = y,
                                        width = snap(start.x + start.width + dx, lines.x, SNAP_THRESHOLD) - start.x,
                                        height =
                                            start.y + start.height - y
                                    )
                                }

                                Handle.BOTTOM_LEFT -> {
                                    val x = snap(start.x + dx, lines.x, SNAP_THRESHOLD)
                                    start.copy(
                                        x = x,
                                        width = start.x + start.width - x,
                                        height =
                                            snap(start.y + start.height + dy, lines.y, SNAP_THRESHOLD) - start.y
                                    )
                                }

                                null -> return@detectDragGestures
                            }
                            model.setFrame(layerId, next)
                        }
                    )
                }
        ) {
            Checkerboard(Modifier.fillMaxSize())
            Image(bitmap = bitmap, contentDescription = spec.name, modifier = Modifier.fillMaxSize())
            val now = remember(scope) { System.currentTimeMillis() }
            nativeSlots(bound, placement).forEach { slot ->
                (slot.layer as? ListLayer)?.let { ListPreview(slot, it, placement, scope, renderer) }
                val layer = slot.layer as? ClockLayer ?: return@forEach
                with(density) {
                    Text(
                        text = DateFormat.format(layer.format, now).toString(),
                        style = TextStyle(color = Color(layer.color.argb), fontSize = (layer.size * placement.scale).toSp()),
                        maxLines = 1,
                        modifier = Modifier.offset {
                            IntOffset(slot.rect.left, slot.rect.top)
                        }.size(slot.rect.width.toDp(), slot.rect.height.toDp()).alpha(layer.opacity)
                    )
                }
            }
            SelectionOverlay(
                spec = bound,
                selected = state.selected,
                placement = placement,
                guideX = guideX,
                guideY = guideY,
                showTapAreas = spec.layers.any { it is TapLayer },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/** Snaps the start, the center, or the end of a span, whichever is nearest to a line. Gives the start and the line. */
internal fun snapEdges(start: Float, size: Float, lines: List<Float>): Pair<Float, Float?> {
    var best: Pair<Float, Float?> = start.roundToInt().toFloat() to null
    var bestDistance = Float.MAX_VALUE
    for ((offset, edge) in listOf(0f to start, size / 2f to start + size / 2f, size to start + size)) {
        val line = lines.filter { abs(it - edge) <= SNAP_THRESHOLD }.minByOrNull { abs(it - edge) } ?: continue
        val d = abs(line - edge)
        if (d < bestDistance) {
            bestDistance = d
            best = (line - offset) to line
        }
    }
    return best
}

/** A gray and white pattern that shows where the widget is transparent. */
@Composable
private fun Checkerboard(modifier: Modifier) {
    Canvas(modifier) {
        val cell = 12.dp.toPx()
        var y = 0f
        var row = 0
        while (y < size.height) {
            var x = if (row % 2 == 0) 0f else cell
            while (x < size.width) {
                drawRect(Color(0x22FFFFFF), Offset(x, y), Size(cell, cell))
                x += cell * 2
            }
            y += cell
            row++
        }
    }
}

private val Int.dp get() = androidx.compose.ui.unit.Dp(this.toFloat())
