package io.github.stivengjekaj.inlay.render

import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import io.github.stivengjekaj.inlay.spec.Fill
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
        }
    }

    fun stroke(stroke: Stroke): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = stroke.width
        color = stroke.color.argb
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
