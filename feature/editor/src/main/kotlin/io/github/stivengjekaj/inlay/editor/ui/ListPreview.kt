package io.github.stivengjekaj.inlay.editor.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import io.github.stivengjekaj.inlay.expr.Value
import io.github.stivengjekaj.inlay.remote.NativeSlot
import io.github.stivengjekaj.inlay.remote.listRowSize
import io.github.stivengjekaj.inlay.remote.listRowWidthUnits
import io.github.stivengjekaj.inlay.render.Placement
import io.github.stivengjekaj.inlay.render.WidgetRenderer
import io.github.stivengjekaj.inlay.spec.ListLayer
import io.github.stivengjekaj.inlay.spec.ListRows

/** The rows of a native list in a preview: the same row bitmaps as on the home screen, without the scroll. */
@Composable
fun ListPreview(slot: NativeSlot, list: ListLayer, placement: Placement, scope: (String) -> Value, renderer: WidgetRenderer) {
    val size = listRowSize(slot, list, placement)
    val w = size.widthPx
    val rowPx = size.heightPx
    val visible = (slot.rect.height + rowPx - 1) / rowPx
    val bitmaps = remember(list, scope, w, rowPx) {
        ListRows.rows(list, scope, listRowWidthUnits(slot, placement)).take(visible).map { renderer.render(it, w, rowPx).asImageBitmap() }
    }
    with(LocalDensity.current) {
        Column(Modifier.offset { IntOffset(slot.rect.left, slot.rect.top) }.size(w.toDp(), slot.rect.height.toDp()).clipToBounds().alpha(list.opacity)) {
            bitmaps.forEach { Image(it, contentDescription = null, modifier = Modifier.size(w.toDp(), rowPx.toDp())) }
        }
    }
}
