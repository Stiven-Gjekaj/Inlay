package io.github.stivengjekaj.inlay.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Path
import android.graphics.Typeface
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withSave
import io.github.stivengjekaj.inlay.spec.ClockLayer
import io.github.stivengjekaj.inlay.spec.EllipseLayer
import io.github.stivengjekaj.inlay.spec.Frame
import io.github.stivengjekaj.inlay.spec.GroupLayer
import io.github.stivengjekaj.inlay.spec.Layer
import io.github.stivengjekaj.inlay.spec.PathLayer
import io.github.stivengjekaj.inlay.spec.RectLayer
import io.github.stivengjekaj.inlay.spec.TapLayer
import io.github.stivengjekaj.inlay.spec.TextLayer
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import io.github.stivengjekaj.inlay.spec.isNative
import kotlin.math.roundToInt

/** Gives the typeface for a font name of a text layer. */
fun interface FontProvider {
    fun typeface(name: String): Typeface
}

/**
 * Draws the drawn layers of a widget. The editor preview and the home screen widget use this same class, so that
 * they agree. Native layers are views on top of the bitmap, so this class does not draw them.
 */
class WidgetRenderer(private val fonts: FontProvider) {
    /** A bitmap of the widget at [widthPx] by [heightPx]. A size of 0 or less gives a 1x1 bitmap. */
    fun render(spec: WidgetSpec, widthPx: Int, heightPx: Int): Bitmap {
        val w = widthPx.coerceAtLeast(1)
        val h = heightPx.coerceAtLeast(1)
        val bitmap = createBitmap(w, h)
        draw(Canvas(bitmap), spec, placementFor(spec, w, h))
        return bitmap
    }

    /** Draws on [canvas] in widget pixels. The canvas works in design units after the placement transform. */
    fun draw(canvas: Canvas, spec: WidgetSpec, placement: Placement) {
        canvas.withSave {
            translate(placement.offsetX, placement.offsetY)
            scale(placement.scale, placement.scale)
            spec.layers.forEach { drawLayer(this, it, placement.layout(it)) }
        }
    }

    private fun drawLayer(canvas: Canvas, layer: Layer, f: Frame = layer.frame) {
        if (!layer.visible || layer.isNative || layer.opacity <= 0f) return
        canvas.withSave {
            translate(f.x, f.y)
            if (f.rotation != 0f) rotate(f.rotation, f.width / 2f, f.height / 2f)
            if (layer.opacity < 1f) {
                saveLayerAlpha(0f, 0f, f.width, f.height, (layer.opacity.coerceIn(0f, 1f) * 255).roundToInt())
            }
            when (layer) {
                is RectLayer -> {
                    val r = layer.cornerRadius
                    layer.fill?.let { drawRoundRect(0f, 0f, f.width, f.height, r, r, Paints.fill(it, f.width, f.height)) }
                    layer.stroke?.let { drawRoundRect(0f, 0f, f.width, f.height, r, r, Paints.stroke(it)) }
                }

                is EllipseLayer -> {
                    layer.fill?.let { drawOval(0f, 0f, f.width, f.height, Paints.fill(it, f.width, f.height)) }
                    layer.stroke?.let { drawOval(0f, 0f, f.width, f.height, Paints.stroke(it)) }
                }

                is TextLayer -> TextDrawing.draw(this, layer, fonts.typeface(layer.font))

                is GroupLayer -> layer.children.forEach { drawLayer(this, it) }

                is PathLayer -> PathCache.parse(layer.data)?.let { source ->
                    val path = Path(source).apply {
                        transform(Matrix().apply { setScale(f.width / layer.viewWidth.coerceAtLeast(0.01f), f.height / layer.viewHeight.coerceAtLeast(0.01f)) })
                    }
                    layer.fill?.let { drawPath(path, Paints.fill(it, f.width, f.height)) }
                    layer.stroke?.let { drawPath(path, Paints.stroke(it)) }
                }

                is ClockLayer, is TapLayer -> Unit
            }
        }
    }
}
