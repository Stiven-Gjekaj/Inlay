package io.github.stivengjekaj.inlay.editor

import io.github.stivengjekaj.inlay.expr.Value
import io.github.stivengjekaj.inlay.render.Placement
import io.github.stivengjekaj.inlay.spec.Binder
import io.github.stivengjekaj.inlay.spec.Frame
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/** A point in widget pixels. */
data class Px(val x: Float, val y: Float)

/** The part of a selected layer that a drag holds. */
enum class Handle { MOVE, TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }

/** The lines that a moved layer can snap to, in design units. */
data class SnapLines(val x: List<Float>, val y: List<Float>)

/** A point in widget pixels as a point in design units. */
fun Placement.toDesign(xPx: Float, yPx: Float): Px = Px((xPx - offsetX) / scale, (yPx - offsetY) / scale)

/** A point in design units as a point in widget pixels. */
fun Placement.toPx(x: Float, y: Float): Px = Px(offsetX + x * scale, offsetY + y * scale)

/** True when the design point is inside the frame, after the rotation of the frame around its center. */
fun Frame.contains(x: Float, y: Float): Boolean {
    val local = unrotate(this, x, y)
    return local.x in this.x..(this.x + width) && local.y in this.y..(this.y + height)
}

private fun unrotate(f: Frame, x: Float, y: Float): Px {
    if (f.rotation == 0f) return Px(x, y)
    val cx = f.x + f.width / 2f
    val cy = f.y + f.height / 2f
    val r = Math.toRadians(-f.rotation.toDouble())
    val dx = x - cx
    val dy = y - cy
    return Px((cx + dx * cos(r) - dy * sin(r)).toFloat(), (cy + dx * sin(r) + dy * cos(r)).toFloat())
}

/** The four corners of the frame in design units, after the rotation: top left, top right, bottom left, bottom right. */
fun Frame.corners(): List<Px> {
    val cx = x + width / 2f
    val cy = y + height / 2f
    val r = Math.toRadians(rotation.toDouble())
    return listOf(Px(x, y), Px(x + width, y), Px(x, y + height), Px(x + width, y + height)).map { p ->
        val dx = p.x - cx
        val dy = p.y - cy
        Px((cx + dx * cos(r) - dy * sin(r)).toFloat(), (cy + dx * sin(r) + dy * cos(r)).toFloat())
    }
}

/** The id of the top visible top-level layer at the pixel point, or null. Native layers count too. */
fun hitTest(spec: WidgetSpec, placement: Placement, xPx: Float, yPx: Float): String? {
    val p = placement.toDesign(xPx, yPx)
    return spec.layers.lastOrNull { it.visible && placement.layout(it).contains(p.x, p.y) }?.id
}

/** [hitTest] on the bound spec: a layer whose bindings move it is hit where the renderer draws it. */
fun hitTestBound(spec: WidgetSpec, scope: (String) -> Value, placement: Placement, xPx: Float, yPx: Float): String? =
    hitTest(Binder.bind(spec, scope), placement, xPx, yPx)

/** The handle of [frame] at the pixel point: a corner within [radiusPx], else MOVE inside the frame, else null. */
fun handleAt(frame: Frame, placement: Placement, xPx: Float, yPx: Float, radiusPx: Float): Handle? {
    val corners = frame.corners().map { placement.toPx(it.x, it.y) }
    val handles = listOf(Handle.TOP_LEFT, Handle.TOP_RIGHT, Handle.BOTTOM_LEFT, Handle.BOTTOM_RIGHT)
    corners.forEachIndexed { i, c -> if (hypot(c.x - xPx, c.y - yPx) <= radiusPx) return handles[i] }
    val p = placement.toDesign(xPx, yPx)
    return if (frame.contains(p.x, p.y)) Handle.MOVE else null
}

/** The handle of the selected layer at the pixel point, or null. The handles sit where the renderer draws the layer, after its bindings. */
fun handleAtBound(spec: WidgetSpec, scope: (String) -> Value, selected: String?, placement: Placement, xPx: Float, yPx: Float, radiusPx: Float): Handle? {
    if (spec.layers.none { it.id == selected }) return null
    val layer = Binder.bind(spec, scope).layers.firstOrNull { it.id == selected } ?: return null
    return handleAt(placement.layout(layer), placement, xPx, yPx, radiusPx)
}

/** The nearest candidate within [threshold], else the value rounded to the 1 unit grid. */
fun snap(value: Float, candidates: List<Float>, threshold: Float): Float =
    candidates.filter { abs(it - value) <= threshold }.minByOrNull { abs(it - value) } ?: value.roundToInt().toFloat()

/** The edges and centers of the design and of each other top-level layer. */
fun snapLines(spec: WidgetSpec, exceptId: String): SnapLines {
    val xs = mutableListOf(0f, spec.designWidth / 2f, spec.designWidth)
    val ys = mutableListOf(0f, spec.designHeight / 2f, spec.designHeight)
    spec.layers.filter { it.id != exceptId && it.visible }.forEach { l ->
        val f = l.frame
        xs += listOf(f.x, f.x + f.width / 2f, f.x + f.width)
        ys += listOf(f.y, f.y + f.height / 2f, f.y + f.height)
    }
    return SnapLines(xs.distinct(), ys.distinct())
}
