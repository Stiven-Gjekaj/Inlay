package io.github.stivengjekaj.inlay.spec

import io.github.stivengjekaj.inlay.expr.Value

/** Turns a list layer and the current values into one bound widget spec for each row. */
object ListRows {
    /** The rows of each top level list layer of [spec], by layer id. */
    fun all(spec: WidgetSpec, scope: (String) -> Value): Map<String, List<WidgetSpec>> =
        spec.layers.filterIsInstance<ListLayer>().associate { it.id to rows(it, scope) }

    /** The rows of [list]: at most [ListLayer.MAX_ROWS], each bound with item.<key> as <source>.<index>.<key>. */
    fun rows(list: ListLayer, scope: (String) -> Value): List<WidgetSpec> {
        val count = ((scope("${list.source}.count") as? Value.Num)?.v ?: 0.0)
            .takeIf { it.isFinite() }?.toInt()?.coerceIn(0, ListLayer.MAX_ROWS) ?: 0
        val divider = list.divider?.let { RectLayer("${list.id}-divider", Frame(0f, list.rowHeight - 1f, list.frame.width, 1f), fill = Fill.Solid(it)) }
        return (0 until count).map { i ->
            val itemScope: (String) -> Value = { name ->
                if (name.startsWith("item.")) scope("${list.source}.$i.${name.removePrefix("item.")}") else scope(name)
            }
            val layers = if (divider != null && i < count - 1) list.row + divider else list.row
            Binder.bind(
                WidgetSpec(id = "${list.id}-$i", name = list.id, designWidth = list.frame.width, designHeight = list.rowHeight, layers = layers),
                itemScope
            )
        }
    }
}
