package io.github.stivengjekaj.inlay.spec

import io.github.stivengjekaj.inlay.expr.Value

/** Turns a list layer and the current values into one bound widget spec for each row. */
object ListRows {
    /** The number of rows of [list]: <source>.count, kept between 0 and [ListLayer.MAX_ROWS]. */
    fun count(list: ListLayer, scope: (String) -> Value): Int = ((scope("${list.source}.count") as? Value.Num)?.v ?: 0.0)
        .takeIf { it.isFinite() }?.toInt()?.coerceIn(0, ListLayer.MAX_ROWS) ?: 0

    /**
     * The rows of [list]: at most [ListLayer.MAX_ROWS], each bound with item.<key> as <source>.<index>.<key>.
     * [widthUnits] is the width of a row in design units: a stretched list is wider than its frame.
     */
    fun rows(list: ListLayer, scope: (String) -> Value, widthUnits: Float = list.frame.width): List<WidgetSpec> {
        val count = count(list, scope)
        val divider = list.divider?.let { RectLayer("${list.id}-divider", Frame(0f, list.rowHeight - 1f, widthUnits, 1f), fill = Fill.Solid(it)) }
        return (0 until count).map { i ->
            val itemScope: (String) -> Value = { name ->
                if (name.startsWith("item.")) scope("${list.source}.$i.${name.removePrefix("item.")}") else scope(name)
            }
            val layers = if (divider != null && i < count - 1) list.row + divider else list.row
            Binder.bind(
                WidgetSpec(id = "${list.id}-$i", name = list.id, designWidth = widthUnits, designHeight = list.rowHeight, layers = layers),
                itemScope
            )
        }
    }
}
