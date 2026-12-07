package io.github.stivengjekaj.inlay.editor

import io.github.stivengjekaj.inlay.spec.ArgbColor
import io.github.stivengjekaj.inlay.spec.EllipseLayer
import io.github.stivengjekaj.inlay.spec.Fill
import io.github.stivengjekaj.inlay.spec.Layer
import io.github.stivengjekaj.inlay.spec.PathLayer
import io.github.stivengjekaj.inlay.spec.RectLayer
import io.github.stivengjekaj.inlay.spec.TextLayer
import io.github.stivengjekaj.inlay.spec.WidgetSpec

/**
 * The solid fill color right under the center of a top-level text layer: the top visible layer below it whose
 * frame holds the center. Null when no solid fill is there, for example over a gradient or a picture.
 */
fun backgroundUnder(spec: WidgetSpec, text: TextLayer): ArgbColor? {
    val index = spec.layers.indexOfFirst { it.id == text.id }
    if (index <= 0) return null
    val cx = text.frame.x + text.frame.width / 2f
    val cy = text.frame.y + text.frame.height / 2f
    for (i in index - 1 downTo 0) {
        val l = spec.layers[i]
        if (!l.visible || !l.frame.contains(cx, cy)) continue
        return solidFill(l)
    }
    return null
}

private fun solidFill(layer: Layer): ArgbColor? = when (layer) {
    is RectLayer -> (layer.fill as? Fill.Solid)?.color
    is EllipseLayer -> (layer.fill as? Fill.Solid)?.color
    is PathLayer -> (layer.fill as? Fill.Solid)?.color
    else -> null
}
