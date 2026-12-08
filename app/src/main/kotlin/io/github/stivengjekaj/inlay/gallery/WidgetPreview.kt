package io.github.stivengjekaj.inlay.gallery

import android.text.format.DateFormat
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.stivengjekaj.inlay.editor.ui.ListPreview
import io.github.stivengjekaj.inlay.expr.Value
import io.github.stivengjekaj.inlay.remote.nativeSlots
import io.github.stivengjekaj.inlay.render.WidgetRenderer
import io.github.stivengjekaj.inlay.render.placementFor
import io.github.stivengjekaj.inlay.spec.Binder
import io.github.stivengjekaj.inlay.spec.ClockLayer
import io.github.stivengjekaj.inlay.spec.ListLayer
import io.github.stivengjekaj.inlay.spec.TextAlign
import io.github.stivengjekaj.inlay.spec.WidgetSpec

/**
 * The preview of a widget. The bitmap comes from the same renderer as the home screen widget. The clock layers are
 * Compose text at the same pixel slots as the native views.
 */
@Composable
fun WidgetPreview(source: WidgetSpec, renderer: WidgetRenderer, scope: (String) -> Value, modifier: Modifier = Modifier) {
    val spec = remember(source, scope) { Binder.bind(source, scope) }
    BoxWithConstraints(
        modifier
            .widthIn(max = (source.designWidth * PREVIEW_SCALE).dp)
            .fillMaxWidth()
            .aspectRatio(source.designWidth / source.designHeight)
    ) {
        val density = LocalDensity.current
        val w = with(density) { maxWidth.roundToPx() }
        val h = with(density) { maxHeight.roundToPx() }
        val bitmap = remember(spec, w, h) { renderer.render(spec, w, h).asImageBitmap() }
        val placement = remember(spec, w, h) { placementFor(spec, w, h) }
        Box {
            Image(bitmap = bitmap, contentDescription = spec.name)
            val now = remember { System.currentTimeMillis() }
            nativeSlots(spec, placement).forEach { slot ->
                (slot.layer as? ListLayer)?.let { ListPreview(slot, it, placement, scope, renderer) }
                val layer = slot.layer as? ClockLayer ?: return@forEach
                with(density) {
                    Text(
                        text = DateFormat.format(layer.format, now).toString(),
                        style = TextStyle(color = Color(layer.color.argb), fontSize = (layer.size * placement.scale).toSp()),
                        maxLines = 1,
                        textAlign = when (layer.align) {
                            TextAlign.START -> androidx.compose.ui.text.style.TextAlign.Start
                            TextAlign.CENTER -> androidx.compose.ui.text.style.TextAlign.Center
                            TextAlign.END -> androidx.compose.ui.text.style.TextAlign.End
                        },
                        modifier = Modifier
                            .offset { IntOffset(slot.rect.left, slot.rect.top) }
                            .size(slot.rect.width.toDp(), slot.rect.height.toDp())
                    )
                }
            }
        }
    }
}

/** A preview is at most this many times the design size, so that a small widget does not fill the screen. */
private const val PREVIEW_SCALE = 1.6f
