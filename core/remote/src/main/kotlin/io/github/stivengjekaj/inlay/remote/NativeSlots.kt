package io.github.stivengjekaj.inlay.remote

import io.github.stivengjekaj.inlay.render.Placement
import io.github.stivengjekaj.inlay.render.PxRect
import io.github.stivengjekaj.inlay.spec.Layer
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import io.github.stivengjekaj.inlay.spec.isNative

/** Where one native layer goes, in widget pixels. */
data class NativeSlot(val layer: Layer, val rect: PxRect)

/**
 * The native layers of the widget in their order, with their pixel rectangles. M1 places native layers at the top
 * level only, and ignores a native layer inside a group (PROGRESS.md, D4).
 */
fun nativeSlots(spec: WidgetSpec, placement: Placement): List<NativeSlot> = spec.layers
    .filter { it.isNative && it.visible }
    .map { NativeSlot(it, placement.toPx(placement.layout(it))) }
