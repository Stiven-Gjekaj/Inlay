package io.github.stivengjekaj.inlay.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Path
import android.graphics.RectF
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withSave
import io.github.stivengjekaj.inlay.spec.EllipseLayer
import io.github.stivengjekaj.inlay.spec.Frame
import io.github.stivengjekaj.inlay.spec.ImageLayer
import io.github.stivengjekaj.inlay.spec.Layer
import io.github.stivengjekaj.inlay.spec.PathLayer
import io.github.stivengjekaj.inlay.spec.RectLayer
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/** Layer blur and backdrop blur. Only top-level layers blur. A blur radius is at most 50 design units. */
internal object Blurs {
    const val MAX_DESIGN_RADIUS = 50f

    data class Amount(val layer: Float, val backdrop: Float)

    fun of(layer: Layer): Amount = when (layer) {
        is RectLayer -> Amount(layer.blur, layer.backdropBlur)
        is EllipseLayer -> Amount(layer.blur, layer.backdropBlur)
        is PathLayer -> Amount(layer.blur, layer.backdropBlur)
        is ImageLayer -> Amount(layer.blur, layer.backdropBlur)
        else -> Amount(0f, 0f)
    }

    fun radiusPx(designRadius: Float, placement: Placement): Int =
        (designRadius.coerceIn(0f, MAX_DESIGN_RADIUS) * placement.scale).roundToInt().coerceAtMost(StackBlur.MAX_RADIUS)

    fun blurBitmap(bitmap: Bitmap, radius: Int) {
        if (radius <= 0) return
        val px = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(px, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        StackBlur.blur(px, bitmap.width, bitmap.height, radius)
        bitmap.setPixels(px, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
    }

    /** The outline of a layer in its own design units, or null for a layer kind with no outline. */
    fun shape(layer: Layer, f: Frame): Path? = when (layer) {
        is RectLayer -> Path().apply { addRoundRect(RectF(0f, 0f, f.width, f.height), layer.cornerRadius, layer.cornerRadius, Path.Direction.CW) }

        is EllipseLayer -> Path().apply { addOval(RectF(0f, 0f, f.width, f.height), Path.Direction.CW) }

        is ImageLayer -> Path().apply { addRoundRect(RectF(0f, 0f, f.width, f.height), layer.cornerRadius, layer.cornerRadius, Path.Direction.CW) }

        is PathLayer -> PathCache.parse(layer.data)?.let { source ->
            Path(source).apply {
                transform(
                    Matrix().apply {
                        setScale(
                            f.width / layer.viewWidth.coerceAtLeast(0.01f),
                            f.height / layer.viewHeight.coerceAtLeast(0.01f)
                        )
                    }
                )
            }
        }

        else -> null
    }

    /**
     * Blurs the pixels of [target] under the layer and draws them back inside the outline of the layer. The layers
     * below are already in [target], because the software canvas draws at once.
     */
    fun backdrop(canvas: Canvas, target: Bitmap, layer: Layer, f: Frame, placement: Placement, designRadius: Float) {
        val outline = shape(layer, f) ?: return
        val radius = radiusPx(designRadius, placement)
        if (radius <= 0) return
        val toPx = Matrix().apply {
            postRotate(f.rotation, f.width / 2f, f.height / 2f)
            postTranslate(f.x, f.y)
            postScale(placement.scale, placement.scale)
            postTranslate(placement.offsetX, placement.offsetY)
        }
        val pxOutline = Path(outline).apply { transform(toPx) }
        val bounds = RectF().also { pxOutline.computeBounds(it, true) }
        val left = (floor(bounds.left).toInt() - radius).coerceIn(0, target.width)
        val top = (floor(bounds.top).toInt() - radius).coerceIn(0, target.height)
        val right = (ceil(bounds.right).toInt() + radius).coerceIn(0, target.width)
        val bottom = (ceil(bounds.bottom).toInt() + radius).coerceIn(0, target.height)
        if (right <= left || bottom <= top) return
        val region = createBitmap(right - left, bottom - top)
        Canvas(region).drawBitmap(target, -left.toFloat(), -top.toFloat(), null)
        blurBitmap(region, radius)
        canvas.withSave {
            clipPath(pxOutline)
            drawBitmap(region, left.toFloat(), top.toFloat(), null)
        }
    }
}
