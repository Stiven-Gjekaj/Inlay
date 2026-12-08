package io.github.stivengjekaj.inlay.remote

import android.app.PendingIntent
import android.content.Context
import android.util.SizeF
import android.util.TypedValue
import android.view.Gravity
import android.widget.RemoteViews
import io.github.stivengjekaj.inlay.expr.Value
import io.github.stivengjekaj.inlay.render.Placement
import io.github.stivengjekaj.inlay.render.WidgetRenderer
import io.github.stivengjekaj.inlay.render.placementFor
import io.github.stivengjekaj.inlay.spec.ClockLayer
import io.github.stivengjekaj.inlay.spec.ListLayer
import io.github.stivengjekaj.inlay.spec.ListRows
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
    /**
     * One RemoteViews for each size that fits in the bitmap budget. [sizesDp] are the sizes that the launcher
     * reports. [spec] is bound already. The rows of its lists read [scope].
     */
    fun build(spec: WidgetSpec, sizesDp: List<SizeF>, scope: (String) -> Value = { Value.None }): RemoteViews {
        val metrics = context.resources.displayMetrics
        val density = metrics.density
        val byPx = sizesDp.ifEmpty { listOf(SizeF(DEFAULT_WIDTH_DP, DEFAULT_HEIGHT_DP)) }
            .associateBy { BitmapSize((it.width * density).roundToInt(), (it.height * density).roundToInt()) }
        val limit = BitmapBudget.limitBytes(metrics.widthPixels, metrics.heightPixels)
        val kept = BitmapBudget.fit(byPx.keys.toList(), limit) { rowBytes(spec, it, scope) }
        if (kept.size == 1) return buildOne(spec, kept.single(), scope)
        val views = kept.associate { size ->
            val dp = byPx[size] ?: SizeF(size.widthPx / density, size.heightPx / density)
            dp to buildOne(spec, size, scope)
        }
        return RemoteViews(views)
    }

    fun buildOne(spec: WidgetSpec, size: BitmapSize, scope: (String) -> Value = { Value.None }): RemoteViews {
        val root = RemoteViews(context.packageName, R.layout.inlay_widget_root)
        root.setImageViewBitmap(R.id.inlay_canvas, renderer.render(spec, size.widthPx, size.heightPx))
        val placement = placementFor(spec, size.widthPx, size.heightPx)
        val slots = nativeSlots(spec, placement)
        slots.filter { it.layer is ListLayer }.take(LIST_IDS.size).forEachIndexed { i, slot ->
            val id = LIST_IDS[i]
            place(root, id, slot)
            root.setViewVisibility(id, android.view.View.VISIBLE)
            // A host reapplies an update to the same views, so each update sets the opacity again.
            root.setFloat(id, "setAlpha", slot.layer.opacity)
            root.setRemoteAdapter(id, listItems(slot, slot.layer as ListLayer, placement, scope))
        }
        root.removeAllViews(R.id.inlay_natives)
        slots.filter { it.layer !is ListLayer }.forEach { slot -> root.addView(R.id.inlay_natives, nativeView(slot, placement)) }
        return root
    }

    private fun place(view: RemoteViews, id: Int, slot: NativeSlot) {
        val px = TypedValue.COMPLEX_UNIT_PX
        view.setViewLayoutWidth(id, slot.rect.width.toFloat(), px)
        view.setViewLayoutHeight(id, slot.rect.height.toFloat(), px)
        view.setViewLayoutMargin(id, RemoteViews.MARGIN_LEFT, slot.rect.left.toFloat(), px)
        view.setViewLayoutMargin(id, RemoteViews.MARGIN_TOP, slot.rect.top.toFloat(), px)
    }

    /** The bytes of the row bitmaps of all lists at [size]. */
    private fun rowBytes(spec: WidgetSpec, size: BitmapSize, scope: (String) -> Value): Long {
        if (spec.layers.none { it is ListLayer }) return 0L
        val placement = placementFor(spec, size.widthPx, size.heightPx)
        return nativeSlots(spec, placement).filter { it.layer is ListLayer }.take(LIST_IDS.size).sumOf { slot ->
            val list = slot.layer as? ListLayer ?: return@sumOf 0L
            val n = ListRows.count(list, scope)
            n.toLong() * listRowSize(slot, list, placement).bytes
        }
    }

    private fun nativeView(slot: NativeSlot, placement: Placement): RemoteViews {
        val (layout, id) = when (slot.layer) {
            is ClockLayer -> R.layout.inlay_native_clock to R.id.inlay_clock
            else -> R.layout.inlay_native_tap to R.id.inlay_tap
        }
        val view = RemoteViews(context.packageName, layout)
        val px = TypedValue.COMPLEX_UNIT_PX
        place(view, id, slot)
        view.setFloat(id, "setAlpha", slot.layer.opacity)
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

    private fun listItems(slot: NativeSlot, list: ListLayer, placement: Placement, scope: (String) -> Value): RemoteViews.RemoteCollectionItems {
        val size = listRowSize(slot, list, placement)
        val rows = ListRows.rows(list, scope, listRowWidthUnits(slot, placement))
        val items = RemoteViews.RemoteCollectionItems.Builder().setViewTypeCount(1)
        rows.forEachIndexed { i, row ->
            val view = RemoteViews(context.packageName, R.layout.inlay_list_row)
            view.setImageViewBitmap(R.id.inlay_row, renderer.render(row, size.widthPx, size.heightPx))
            items.addItem(i.toLong(), view)
        }
        return items.build()
    }

    private fun gravityOf(align: TextAlign): Int = Gravity.CENTER_VERTICAL or when (align) {
        TextAlign.START -> Gravity.START
        TextAlign.CENTER -> Gravity.CENTER_HORIZONTAL
        TextAlign.END -> Gravity.END
    }

    private companion object {
        /** The lists of the root layout. A widget shows its first two list layers. */
        val LIST_IDS = intArrayOf(R.id.inlay_list_0, R.id.inlay_list_1)
        const val DEFAULT_WIDTH_DP = 250f
        const val DEFAULT_HEIGHT_DP = 110f
    }
}
