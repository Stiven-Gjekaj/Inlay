package io.github.stivengjekaj.inlay.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.core.graphics.withClip
import io.github.stivengjekaj.inlay.spec.Fit
import io.github.stivengjekaj.inlay.spec.Frame
import io.github.stivengjekaj.inlay.spec.ImageLayer
import io.github.stivengjekaj.inlay.spec.Shadow

/** Draws a picture into its frame, with its fit, its corner radius, and its shadow. */
internal object ImageDrawing {
    fun draw(canvas: Canvas, bitmap: Bitmap, layer: ImageLayer, f: Frame, shadow: Shadow?) {
        if (f.width <= 0f || f.height <= 0f || bitmap.width <= 0 || bitmap.height <= 0) return
        val r = layer.cornerRadius
        if (shadow != null) {
            // The shadow comes from an opaque shape under the picture. The picture then covers the shape.
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF000000.toInt() }
            Effects.applyShadow(paint, shadow)
            canvas.drawRoundRect(0f, 0f, f.width, f.height, r, r, paint)
        }
        val dst = when (layer.fit) {
            Fit.FILL -> RectF(0f, 0f, f.width, f.height)

            Fit.COVER, Fit.CONTAIN -> {
                val sx = f.width / bitmap.width
                val sy = f.height / bitmap.height
                val s = if (layer.fit == Fit.COVER) maxOf(sx, sy) else minOf(sx, sy)
                val w = bitmap.width * s
                val h = bitmap.height * s
                RectF((f.width - w) / 2f, (f.height - h) / 2f, (f.width + w) / 2f, (f.height + h) / 2f)
            }
        }
        val clip = Path().apply { addRoundRect(RectF(0f, 0f, f.width, f.height), r, r, Path.Direction.CW) }
        canvas.withClip(clip) { drawBitmap(bitmap, null, dst, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)) }
    }
}
