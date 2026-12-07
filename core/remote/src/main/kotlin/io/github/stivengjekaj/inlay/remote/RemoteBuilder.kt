package io.github.stivengjekaj.inlay.remote

import android.app.PendingIntent
import android.content.Context
import android.util.SizeF
import android.util.TypedValue
import android.view.Gravity
import android.widget.RemoteViews
import io.github.stivengjekaj.inlay.render.Placement
import io.github.stivengjekaj.inlay.render.WidgetRenderer
import io.github.stivengjekaj.inlay.render.placementFor
import io.github.stivengjekaj.inlay.spec.ClockLayer
import io.github.stivengjekaj.inlay.spec.TapAction
import io.github.stivengjekaj.inlay.spec.TapLayer
import io.github.stivengjekaj.inlay.spec.TextAlign
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import kotlin.math.roundToInt

/**
 * Builds the RemoteViews of a widget: one bitmap of the drawn layers, and a native view for each native layer on
 * top of it, at the pixel position that the same placement gives.
 */
class RemoteBuilder(
    private val context: Context,
    private val renderer: WidgetRenderer,
    private val tapIntent: (TapAction) -> PendingIntent
) {
    /** One RemoteViews for each size that fits in the bitmap budget. [sizesDp] are the sizes that the launcher reports. */
    fun build(spec: WidgetSpec, sizesDp: List<SizeF>): RemoteViews {
        val metrics = context.resources.displayMetrics
        val density = metrics.density
        val byPx = sizesDp.ifEmpty { listOf(SizeF(DEFAULT_WIDTH_DP, DEFAULT_HEIGHT_DP)) }
            .associateBy { BitmapSize((it.width * density).roundToInt(), (it.height * density).roundToInt()) }
        val limit = BitmapBudget.limitBytes(metrics.widthPixels, metrics.heightPixels)
        val kept = BitmapBudget.fit(byPx.keys.toList(), limit)
        if (kept.size == 1) return buildOne(spec, kept.single())
        val views = kept.associate { size ->
            val dp = byPx[size] ?: SizeF(size.widthPx / density, size.heightPx / density)
            dp to buildOne(spec, size)
        }
        return RemoteViews(views)
    }

    fun buildOne(spec: WidgetSpec, size: BitmapSize): RemoteViews {
        val root = RemoteViews(context.packageName, R.layout.inlay_widget_root)
        root.setImageViewBitmap(R.id.inlay_canvas, renderer.render(spec, size.widthPx, size.heightPx))
        val placement = placementFor(spec, size.widthPx, size.heightPx)
        nativeSlots(spec, placement).forEach { slot -> root.addView(R.id.inlay_root, nativeView(slot, placement)) }
        return root
    }

    private fun nativeView(slot: NativeSlot, placement: Placement): RemoteViews {
        val (layout, id) = when (slot.layer) {
            is ClockLayer -> R.layout.inlay_native_clock to R.id.inlay_clock
            else -> R.layout.inlay_native_tap to R.id.inlay_tap
        }
        val view = RemoteViews(context.packageName, layout)
        val px = TypedValue.COMPLEX_UNIT_PX
        view.setViewLayoutWidth(id, slot.rect.width.toFloat(), px)
        view.setViewLayoutHeight(id, slot.rect.height.toFloat(), px)
        view.setViewLayoutMargin(id, RemoteViews.MARGIN_LEFT, slot.rect.left.toFloat(), px)
        view.setViewLayoutMargin(id, RemoteViews.MARGIN_TOP, slot.rect.top.toFloat(), px)
        when (val layer = slot.layer) {
            is ClockLayer -> {
                view.setCharSequence(id, "setFormat12Hour", layer.format)
                view.setCharSequence(id, "setFormat24Hour", layer.format)
                view.setTextViewTextSize(id, px, layer.size * placement.scale)
                view.setTextColor(id, layer.color.argb)
                view.setInt(id, "setGravity", gravityOf(layer.align))
            }

            is TapLayer -> view.setOnClickPendingIntent(id, tapIntent(layer.action))

            else -> Unit
        }
        return view
    }

    private fun gravityOf(align: TextAlign): Int = Gravity.CENTER_VERTICAL or when (align) {
        TextAlign.START -> Gravity.START
        TextAlign.CENTER -> Gravity.CENTER_HORIZONTAL
        TextAlign.END -> Gravity.END
    }

    private companion object {
        const val DEFAULT_WIDTH_DP = 250f
        const val DEFAULT_HEIGHT_DP = 110f
    }
}
