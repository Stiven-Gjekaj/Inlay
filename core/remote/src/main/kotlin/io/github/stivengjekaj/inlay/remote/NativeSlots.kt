package io.github.stivengjekaj.inlay.remote

import io.github.stivengjekaj.inlay.render.Placement
import io.github.stivengjekaj.inlay.render.PxRect
import io.github.stivengjekaj.inlay.spec.Layer
import io.github.stivengjekaj.inlay.spec.ListLayer
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import io.github.stivengjekaj.inlay.spec.isNative
import kotlin.math.roundToInt

/** Where one native layer goes, in widget pixels. */
data class NativeSlot(val layer: Layer, val rect: PxRect)

/**
 * The native layers of the widget in their order, with their pixel rectangles. M1 places native layers at the top
 * level only, and ignores a native layer inside a group (PROGRESS.md, D4).
 */
fun nativeSlots(spec: WidgetSpec, placement: Placement): List<NativeSlot> = spec.layers
    .filter { it.isNative && it.visible }
    .map { NativeSlot(it, placement.toPx(placement.layout(it))) }

/** The pixel size of one row of [list]: as wide as the list, and the row height at the scale of the widget. */
fun listRowSize(slot: NativeSlot, list: ListLayer, placement: Placement) =
    BitmapSize(slot.rect.width.coerceAtLeast(1), (list.rowHeight * placement.scale).roundToInt().coerceAtLeast(1))

/** The width of the list in design units at the scale of the widget. A stretched list is wider than its frame. */
fun listRowWidthUnits(slot: NativeSlot, placement: Placement): Float = slot.rect.width / placement.scale.coerceAtLeast(0.0001f)
