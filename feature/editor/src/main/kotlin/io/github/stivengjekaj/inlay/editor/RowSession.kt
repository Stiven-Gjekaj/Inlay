package io.github.stivengjekaj.inlay.editor

import io.github.stivengjekaj.inlay.expr.Value
import io.github.stivengjekaj.inlay.spec.ListLayer
import io.github.stivengjekaj.inlay.spec.WidgetSpec

/**
 * The row of a list layer, open in its own editor model. The row is a design of one row: the width of the list and
 * the row height. [push] puts the row back into the list. All pushes of one session are one undo step of the widget.
 */
class RowSession private constructor(private val parent: EditorModel, val listId: String, list: ListLayer) {
    val model = EditorModel(WidgetSpec(id = listId, name = listId, designWidth = list.frame.width, designHeight = list.rowHeight, layers = list.row))

    private val source = list.source

    /** Puts the layers of the row into the list. */
    fun push() = parent.update(listId, MERGE_KEY) { (it as? ListLayer)?.copy(row = model.state.value.spec.layers) ?: it }

    /** The values for the row preview: item.<key> reads the first item of the list. */
    fun scope(widget: (String) -> Value): (String) -> Value = { name ->
        if (name.startsWith("item.")) widget("$source.0.${name.removePrefix("item.")}") else widget(name)
    }

    companion object {
        /** A row is one bitmap, so it holds only drawn layers. */
        val KINDS = listOf(LayerKind.RECT, LayerKind.ELLIPSE, LayerKind.TEXT)

        private const val MERGE_KEY = "row"

        /** The session for the list [listId], or null when [listId] is not a list. */
        fun open(parent: EditorModel, listId: String): RowSession? {
            val list = findLayer(parent.state.value.spec.layers, listId) as? ListLayer ?: return null
            return RowSession(parent, listId, list)
        }
    }
}
