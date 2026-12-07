package io.github.stivengjekaj.inlay.render

import android.graphics.BlendMode
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import io.github.stivengjekaj.inlay.spec.Blend
import io.github.stivengjekaj.inlay.spec.Filter
import io.github.stivengjekaj.inlay.spec.Shadow

/** Android paints for the effects of the spec. */
internal object Effects {
    fun blendMode(blend: Blend): BlendMode? = when (blend) {
        Blend.NORMAL -> null
        Blend.MULTIPLY -> BlendMode.MULTIPLY
        Blend.SCREEN -> BlendMode.SCREEN
        Blend.OVERLAY -> BlendMode.OVERLAY
        Blend.DARKEN -> BlendMode.DARKEN
        Blend.LIGHTEN -> BlendMode.LIGHTEN
        Blend.ADD -> BlendMode.PLUS
        Blend.DIFFERENCE -> BlendMode.DIFFERENCE
    }

    /** The matrix of a filter: saturation first, then contrast around the middle gray, then brightness. */
    fun colorMatrix(f: Filter): ColorMatrix {
        val m = ColorMatrix().apply { setSaturation(f.saturation.coerceIn(0f, 3f)) }
        val c = f.contrast.coerceIn(0f, 3f)
        val t = (1f - c) * 128f + f.brightness.coerceIn(-1f, 1f) * 255f
        m.postConcat(ColorMatrix(floatArrayOf(c, 0f, 0f, 0f, t, 0f, c, 0f, 0f, t, 0f, 0f, c, 0f, t, 0f, 0f, 0f, 1f, 0f)))
        return m
    }

    /** The paint of the layer that holds a blend mode or a filter, or null when the layer needs none. */
    fun layerPaint(blend: Blend, filter: Filter?): Paint? {
        val mode = blendMode(blend)
        if (mode == null && filter == null) return null
        return Paint().apply {
            mode?.let { blendMode = it }
            filter?.let { colorFilter = ColorMatrixColorFilter(colorMatrix(it)) }
        }
    }

    fun applyShadow(paint: Paint, shadow: Shadow?) {
        if (shadow == null || shadow.color.argb ushr 24 == 0) return
        paint.setShadowLayer(shadow.blur.coerceIn(0.01f, 50f), shadow.dx, shadow.dy, shadow.color.argb)
    }
}
