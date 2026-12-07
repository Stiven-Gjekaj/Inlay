package io.github.stivengjekaj.inlay.render

import io.github.stivengjekaj.inlay.spec.Frame
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** A rectangle in whole widget pixels. */
data class PxRect(val left: Int, val top: Int, val width: Int, val height: Int)

/**
 * How the design fits into a widget of [widthPx] by [heightPx] pixels.
 * [scale] is the number of pixels for one design unit. The offsets center the design.
 */
data class Placement(val widthPx: Int, val heightPx: Int, val scale: Float, val offsetX: Float, val offsetY: Float) {
    /**
     * The frame in whole pixels, without the rotation. Each edge rounds on its own, so two frames that touch in
     * design units also touch in pixels. The bitmap and the native views use this same rounding.
     */
    fun toPx(frame: Frame): PxRect {
        val left = (offsetX + frame.x * scale).roundToInt()
        val top = (offsetY + frame.y * scale).roundToInt()
        val right = (offsetX + (frame.x + frame.width) * scale).roundToInt()
        val bottom = (offsetY + (frame.y + frame.height) * scale).roundToInt()
        return PxRect(left, top, max(0, right - left), max(0, bottom - top))
    }
}

private const val MIN_SCALE = 1e-4f

/** M1 scales the design by the same factor on both axes, so that it fits, and centers it (PROGRESS.md, D3). */
fun placementFor(spec: WidgetSpec, widthPx: Int, heightPx: Int): Placement {
    val w = max(0, widthPx)
    val h = max(0, heightPx)
    val dw = if (spec.designWidth > 0f) spec.designWidth else 1f
    val dh = if (spec.designHeight > 0f) spec.designHeight else 1f
    val scale = max(MIN_SCALE, min(w / dw, h / dh))
    return Placement(w, h, scale, (w - dw * scale) / 2f, (h - dh * scale) / 2f)
}
