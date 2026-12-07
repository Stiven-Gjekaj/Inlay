package io.github.stivengjekaj.inlay.editor

import io.github.stivengjekaj.inlay.spec.Frame
import io.github.stivengjekaj.inlay.spec.Layer
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class EditorState(val spec: WidgetSpec, val selected: String?, val canUndo: Boolean, val canRedo: Boolean)

/**
 * The state of the editor and every change to it. Each change is one undo step, except the changes between
 * [beginGesture] and [endGesture], which are one step together. The undo stack keeps the last [MAX_UNDO] steps.
 */
class EditorModel(initial: WidgetSpec) {
    private var spec = initial
    private var selected: String? = null
    private val undo = ArrayDeque<WidgetSpec>()
    private val redo = ArrayDeque<WidgetSpec>()
    private var gestureBase: WidgetSpec? = null

    private val _state = MutableStateFlow(EditorState(initial, null, canUndo = false, canRedo = false))
    val state: StateFlow<EditorState> = _state.asStateFlow()

    fun select(id: String?) {
        selected = id?.takeIf { want -> spec.layers.any { it.id == want } }
        publish()
    }

    fun add(kind: LayerKind) {
        val id = uniqueId(kind.name.lowercase(), ids())
        commit(spec.copy(layers = spec.layers + LayerFactory.create(kind, id, spec.designWidth, spec.designHeight)))
        selected = id
        publish()
    }

    fun delete(id: String) {
        commit(spec.copy(layers = spec.layers.filter { it.id != id }))
        if (selected == id) selected = null
        publish()
    }

    /** A copy of the layer, 8 units down and right, at the top of the order. */
    fun duplicate(id: String) {
        val layer = spec.layers.firstOrNull { it.id == id } ?: return
        val base = id.replace(Regex("-\\d+$"), "")
        val copy = layer.withId(uniqueId(base, ids())).let { it.withFrame(it.frame.copy(x = it.frame.x + 8f, y = it.frame.y + 8f)) }
        commit(spec.copy(layers = spec.layers + copy))
        selected = copy.id
        publish()
    }

    /** Toward the top of the order: drawn later, above the others. */
    fun moveUp(id: String) = move(id, +1)

    fun moveDown(id: String) = move(id, -1)

    private fun move(id: String, by: Int) {
        val i = spec.layers.indexOfFirst { it.id == id }
        val j = i + by
        if (i < 0 || j !in spec.layers.indices) return
        val list = spec.layers.toMutableList()
        list.add(j, list.removeAt(i))
        commit(spec.copy(layers = list))
    }

    fun update(id: String, change: (Layer) -> Layer) {
        commit(spec.copy(layers = spec.layers.map { if (it.id == id) change(it) else it }))
    }

    /** The frame keeps a minimum size of 1 by 1. */
    fun setFrame(id: String, frame: Frame) =
        update(id) { it.withFrame(frame.copy(width = frame.width.coerceAtLeast(1f), height = frame.height.coerceAtLeast(1f))) }

    fun setDesignSize(width: Float, height: Float) =
        commit(spec.copy(designWidth = width.coerceAtLeast(1f), designHeight = height.coerceAtLeast(1f)))

    fun rename(name: String) = commit(spec.copy(name = name))

    fun beginGesture() {
        if (gestureBase == null) gestureBase = spec
    }

    fun endGesture() {
        val base = gestureBase ?: return
        gestureBase = null
        if (base != spec) push(base)
        publish()
    }

    fun undo() {
        val previous = undo.removeLastOrNull() ?: return
        redo.addLast(spec)
        spec = previous
        fixSelection()
        publish()
    }

    fun redo() {
        val next = redo.removeLastOrNull() ?: return
        undo.addLast(spec)
        spec = next
        fixSelection()
        publish()
    }

    private fun commit(next: WidgetSpec) {
        if (next == spec) return
        if (gestureBase == null) push(spec)
        spec = next
        publish()
    }

    private fun push(previous: WidgetSpec) {
        undo.addLast(previous)
        while (undo.size > MAX_UNDO) undo.removeFirst()
        redo.clear()
    }

    private fun fixSelection() {
        if (selected != null && spec.layers.none { it.id == selected }) selected = null
    }

    private fun ids() = spec.layers.map { it.id }.toSet()

    private fun publish() {
        _state.value = EditorState(spec, selected, canUndo = undo.isNotEmpty(), canRedo = redo.isNotEmpty())
    }

    companion object {
        const val MAX_UNDO = 100
    }
}
