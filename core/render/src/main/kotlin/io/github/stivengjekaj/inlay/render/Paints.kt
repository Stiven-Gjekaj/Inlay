package io.github.stivengjekaj.inlay.render

import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.SweepGradient
import io.github.stivengjekaj.inlay.spec.Fill
import io.github.stivengjekaj.inlay.spec.Stop
import io.github.stivengjekaj.inlay.spec.Stroke
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Paints for fills and strokes, in the design units of a frame of [width] by [height]. */
internal object Paints {
    fun fill(fill: Fill, width: Float, height: Float): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        when (fill) {
            is Fill.Solid -> color = fill.color.argb

            is Fill.Linear -> shader = linear(fill, width, height)

            is Fill.Radial -> stopsOf(fill.stops)?.let { (colors, positions) ->
                if (colors.size == 1) {
                    color = colors[0]
                } else {
                    val r = (maxOf(width, height) * fill.radius).coerceAtLeast(0.01f)
                    shader = RadialGradient(width * fill.cx, height * fill.cy, r, colors, positions, Shader.TileMode.CLAMP)
                }
            }

            is Fill.Sweep -> stopsOf(fill.stops)?.let { (colors, positions) ->
                if (colors.size == 1) {
                    color = colors[0]
                } else {
                    val cx = width * fill.cx
                    val cy = height * fill.cy
                    shader = SweepGradient(cx, cy, colors, positions).apply { setLocalMatrix(Matrix().apply { setRotate(fill.angle, cx, cy) }) }
                }
            }
        }
    }

    fun stroke(stroke: Stroke): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = stroke.width
        color = stroke.color.argb
    }

    /** The colors and positions of the stops, sorted by offset, or null when there are none. */
    private fun stopsOf(stops: List<Stop>): Pair<IntArray, FloatArray>? {
        val sorted = stops.sortedBy { it.offset }.ifEmpty { return null }
        return sorted.map { it.color.argb }.toIntArray() to sorted.map { it.offset.coerceIn(0f, 1f) }.toFloatArray()
    }

    /** The gradient line goes through the center of the frame, and its ends touch the corners of the frame. */
    private fun linear(fill: Fill.Linear, width: Float, height: Float): Shader {
        val stops = fill.stops.sortedBy { it.offset }.ifEmpty { return LinearGradient(0f, 0f, 1f, 0f, 0, 0, Shader.TileMode.CLAMP) }
        val radians = Math.toRadians(fill.angle.toDouble())
        val dx = cos(radians).toFloat()
        val dy = sin(radians).toFloat()
        val half = (abs(width * dx) + abs(height * dy)) / 2f
        val cx = width / 2f
        val cy = height / 2f
        val colors = stops.map { it.color.argb }.toIntArray()
        val positions = stops.map { it.offset.coerceIn(0f, 1f) }.toFloatArray()
        return if (colors.size == 1) {
            LinearGradient(cx - dx * half, cy - dy * half, cx + dx * half, cy + dy * half, colors[0], colors[0], Shader.TileMode.CLAMP)
        } else {
            LinearGradient(cx - dx * half, cy - dy * half, cx + dx * half, cy + dy * half, colors, positions, Shader.TileMode.CLAMP)
        }
    }
}
