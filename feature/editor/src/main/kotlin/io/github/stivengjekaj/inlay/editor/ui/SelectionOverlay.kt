package io.github.stivengjekaj.inlay.editor.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import io.github.stivengjekaj.inlay.editor.corners
import io.github.stivengjekaj.inlay.editor.toPx
import io.github.stivengjekaj.inlay.render.Placement
import io.github.stivengjekaj.inlay.spec.TapLayer
import io.github.stivengjekaj.inlay.spec.WidgetSpec

private val selection = Color(0xFFF4B23E)
private val guide = Color(0xFF6FC3B2)
private val tapArea = Color(0x88EEEAE0)

/** The frame and the four handles of the selected layer, the snap guides, and the outlines of tap areas. */
@Composable
fun SelectionOverlay(
    spec: WidgetSpec,
    selected: String?,
    placement: Placement,
    guideX: Float?,
    guideY: Float?,
    showTapAreas: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier) {
        val stroke = 2f
        if (showTapAreas) {
            spec.layers.filter { it is TapLayer && it.id != selected }.forEach { layer ->
                drawPath(
                    outline(placement, placement.layout(layer)),
                    tapArea,
                    style = Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)))
                )
            }
        }
        guideX?.let { x ->
            val px = placement.toPx(x, 0f).x
            drawLine(guide, Offset(px, 0f), Offset(px, size.height), strokeWidth = stroke)
        }
        guideY?.let { y ->
            val py = placement.toPx(0f, y).y
            drawLine(guide, Offset(0f, py), Offset(size.width, py), strokeWidth = stroke)
        }
        val layer = spec.layers.firstOrNull { it.id == selected } ?: return@Canvas
        val frame = placement.layout(layer)
        drawPath(outline(placement, frame), selection, style = Stroke(stroke * 1.5f))
        frame.corners().forEach { c ->
            val p = placement.toPx(c.x, c.y)
            drawCircle(Color.White, radius = 14f, center = Offset(p.x, p.y))
            drawCircle(selection, radius = 14f, center = Offset(p.x, p.y), style = Stroke(stroke * 1.5f))
        }
    }
}

private fun outline(placement: Placement, frame: io.github.stivengjekaj.inlay.spec.Frame): Path {
    val c = frame.corners().map { placement.toPx(it.x, it.y) }
    return Path().apply {
        moveTo(c[0].x, c[0].y)
        lineTo(c[1].x, c[1].y)
        lineTo(c[3].x, c[3].y)
        lineTo(c[2].x, c[2].y)
        close()
    }
}
