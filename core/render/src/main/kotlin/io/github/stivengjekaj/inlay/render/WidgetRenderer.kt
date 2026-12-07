package io.github.stivengjekaj.inlay.render

import android.graphics.Bitmap
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withSave
import io.github.stivengjekaj.inlay.spec.Blend
import io.github.stivengjekaj.inlay.spec.ClockLayer
import io.github.stivengjekaj.inlay.spec.EllipseLayer
import io.github.stivengjekaj.inlay.spec.Filter
import io.github.stivengjekaj.inlay.spec.Frame
import io.github.stivengjekaj.inlay.spec.GroupLayer
import io.github.stivengjekaj.inlay.spec.ImageLayer
import io.github.stivengjekaj.inlay.spec.Layer
import io.github.stivengjekaj.inlay.spec.ListLayer
import io.github.stivengjekaj.inlay.spec.PathLayer
import io.github.stivengjekaj.inlay.spec.RectLayer
import io.github.stivengjekaj.inlay.spec.Shadow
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
class WidgetRenderer(private val fonts: FontProvider, private val images: ImageProvider = ImageProvider { null }) {
    private fun effectsOf(layer: Layer): Pair<Blend, Filter?>? = when (layer) {
        is RectLayer -> layer.blend to layer.filter
        is EllipseLayer -> layer.blend to layer.filter
        is TextLayer -> layer.blend to layer.filter
        is PathLayer -> layer.blend to layer.filter
        is ImageLayer -> layer.blend to layer.filter
        is GroupLayer -> layer.blend to layer.filter
        else -> null
    }

    private fun shadowOf(layer: Layer): Shadow? = when (layer) {
        is RectLayer -> layer.shadow
        is EllipseLayer -> layer.shadow
        is TextLayer -> layer.shadow
        is PathLayer -> layer.shadow
        is ImageLayer -> layer.shadow
        else -> null
    }

    /** A bitmap of the widget at [widthPx] by [heightPx]. A size of 0 or less gives a 1x1 bitmap. */
    fun render(spec: WidgetSpec, widthPx: Int, heightPx: Int): Bitmap {
        val w = widthPx.coerceAtLeast(1)
        val h = heightPx.coerceAtLeast(1)
        val bitmap = createBitmap(w, h)
        draw(Canvas(bitmap), spec, placementFor(spec, w, h), bitmap)
        return bitmap
    }

    /**
     * Draws on [canvas] in widget pixels. The canvas works in design units after the placement transform.
     * [target] is the bitmap behind the canvas. A backdrop blur needs it, and without it draws the layer only.
     */
    fun draw(canvas: Canvas, spec: WidgetSpec, placement: Placement, target: Bitmap? = null) {
        spec.layers.forEach { layer ->
            val frame = placement.layout(layer)
            val blur = Blurs.of(layer)
            if (layer.visible && !layer.isNative && blur.backdrop > 0f && target != null) {
                Blurs.backdrop(canvas, target, layer, frame, placement, blur.backdrop)
            }
            if (layer.visible && !layer.isNative && blur.layer > 0f) {
                val off = createBitmap(canvas.width.coerceAtLeast(1), canvas.height.coerceAtLeast(1))
                Canvas(off).withSave {
                    translate(placement.offsetX, placement.offsetY)
                    scale(placement.scale, placement.scale)
                    drawLayer(this, layer, frame)
                }
                Blurs.blurBitmap(off, Blurs.radiusPx(blur.layer, placement))
                canvas.drawBitmap(off, 0f, 0f, null)
            } else {
                canvas.withSave {
                    translate(placement.offsetX, placement.offsetY)
                    scale(placement.scale, placement.scale)
                    drawLayer(this, layer, frame)
                }
            }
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
            effectsOf(layer)?.let { (blend, filter) -> Effects.layerPaint(blend, filter)?.let { saveLayer(null, it) } }
            val shadow = shadowOf(layer)
            when (layer) {
                is RectLayer -> {
                    val r = layer.cornerRadius
                    layer.fill?.let {
                        drawRoundRect(0f, 0f, f.width, f.height, r, r, Paints.fill(it, f.width, f.height).also { p -> Effects.applyShadow(p, shadow) })
                    }
                    layer.stroke?.let {
                        drawRoundRect(
                            0f,
                            0f,
                            f.width,
                            f.height,
                            r,
                            r,
                            Paints.stroke(it).also { p ->
                                if (layer.fill ==
                                    null
                                ) {
                                    Effects.applyShadow(p, shadow)
                                }
                            }
                        )
                    }
                }

                is EllipseLayer -> {
                    layer.fill?.let { drawOval(0f, 0f, f.width, f.height, Paints.fill(it, f.width, f.height).also { p -> Effects.applyShadow(p, shadow) }) }
                    layer.stroke?.let {
                        drawOval(
                            0f,
                            0f,
                            f.width,
                            f.height,
                            Paints.stroke(it).also { p ->
                                if (layer.fill ==
                                    null
                                ) {
                                    Effects.applyShadow(p, shadow)
                                }
                            }
                        )
                    }
                }

                is TextLayer -> TextDrawing.draw(this, layer, fonts.typeface(layer.font), shadow)

                is GroupLayer -> if (!layer.mask) {
                    layer.children.forEach { drawLayer(this, it) }
                } else if (layer.children.size >= 2) {
                    saveLayer(null, null)
                    layer.children.drop(1).forEach { drawLayer(this, it) }
                    saveLayer(null, Paint().apply { blendMode = BlendMode.DST_IN })
                    drawLayer(this, layer.children.first())
                    restore()
                    restore()
                }

                is PathLayer -> PathCache.parse(layer.data)?.let { source ->
                    val path = Path(source).apply {
                        transform(Matrix().apply { setScale(f.width / layer.viewWidth.coerceAtLeast(0.01f), f.height / layer.viewHeight.coerceAtLeast(0.01f)) })
                    }
                    layer.fill?.let { drawPath(path, Paints.fill(it, f.width, f.height).also { p -> Effects.applyShadow(p, shadow) }) }
                    layer.stroke?.let { drawPath(path, Paints.stroke(it).also { p -> if (layer.fill == null) Effects.applyShadow(p, shadow) }) }
                }

                is ImageLayer -> images.image(layer.asset)?.let { bmp -> ImageDrawing.draw(this, bmp, layer, f, shadow) }

                is ClockLayer, is TapLayer, is ListLayer -> Unit
            }
        }
    }
}
