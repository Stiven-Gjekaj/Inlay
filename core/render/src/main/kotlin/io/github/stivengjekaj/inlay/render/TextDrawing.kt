package io.github.stivengjekaj.inlay.render

import android.graphics.Canvas
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.graphics.withClip
import io.github.stivengjekaj.inlay.spec.Shadow
import io.github.stivengjekaj.inlay.spec.TextAlign
import io.github.stivengjekaj.inlay.spec.TextLayer
import kotlin.math.ceil

/** Draws a text layer in design units. The text wraps at the frame width and never draws outside the frame. */
internal object TextDrawing {
    fun draw(canvas: Canvas, layer: TextLayer, typeface: Typeface, shadow: Shadow? = null) {
        val f = layer.frame
        if (f.width <= 0f || f.height <= 0f || layer.text.isEmpty()) return
        val paint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = layer.size
            color = layer.color.argb
            isSubpixelText = true
            Effects.applyShadow(this, shadow)
        }
        val alignment = when (layer.align) {
            TextAlign.START -> Layout.Alignment.ALIGN_NORMAL
            TextAlign.CENTER -> Layout.Alignment.ALIGN_CENTER
            TextAlign.END -> Layout.Alignment.ALIGN_OPPOSITE
        }
        val layout = StaticLayout.Builder
            .obtain(layer.text, 0, layer.text.length, paint, ceil(f.width).toInt().coerceAtLeast(1))
            .setAlignment(alignment)
            .setIncludePad(false)
            .build()
        canvas.withClip(0f, 0f, f.width, f.height) { layout.draw(this) }
    }
}
