package io.github.stivengjekaj.inlay.editor

import io.github.stivengjekaj.inlay.spec.Frame
import io.github.stivengjekaj.inlay.spec.GroupLayer
import io.github.stivengjekaj.inlay.spec.ImageLayer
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
        mergeRun = null
        selected = id?.takeIf { findLayer(spec.layers, it) != null }
        publish()
    }

    fun add(kind: LayerKind) {
        val id = uniqueId(kind.name.lowercase(), ids())
        commit(spec.copy(layers = spec.layers + LayerFactory.create(kind, id, spec.designWidth, spec.designHeight)))
        selected = id
        publish()
    }

    /** A new picture layer, centered, at half the design width, with the aspect of the picture. */
    fun addImage(asset: String, aspect: Float) {
        val id = uniqueId("picture", ids())
        val w = spec.designWidth / 2f
        val h = (w / aspect.coerceIn(0.05f, 20f)).coerceAtMost(spec.designHeight)
        val frame = Frame((spec.designWidth - w) / 2f, (spec.designHeight - h) / 2f, w, h)
        commit(spec.copy(layers = spec.layers + ImageLayer(id, frame, asset = asset, cornerRadius = 12f)))
        selected = id
        publish()
    }

    fun delete(id: String) {
        commit(spec.copy(layers = removeLayer(spec.layers, id)))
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

    /**
     * Changes the layer [id], at the top level or inside a group. Changes with the same [mergeKey] on the same layer, one after the other, are one undo
     * step, so that typing a word in a field is one step. Any other change, a selection, undo, or redo ends the run.
     */
    fun update(id: String, mergeKey: String? = null, change: (Layer) -> Layer) {
        val next = spec.copy(layers = mapLayers(spec.layers, id, change))
        if (next == spec) return
        val run = mergeKey?.let { id to it }
        if (run != null && run == mergeRun && gestureBase == null && undo.isNotEmpty()) {
            spec = next
            redo.clear()
            publish()
            return
        }
        commit(next)
        mergeRun = run
    }

    // The layer and the field of the run of changes that update() merges into one undo step.
    private var mergeRun: Pair<String, String>? = null

    /** Puts the layer into a new group with the same frame. The layer keeps its place on the canvas. */
    fun wrapInGroup(id: String) {
        val i = spec.layers.indexOfFirst { it.id == id }
        if (i < 0) return
        val layer = spec.layers[i]
        val f = layer.frame
        val group = GroupLayer(uniqueId("group", allIds()), Frame(f.x, f.y, f.width, f.height), children = listOf(layer.withFrame(f.copy(x = 0f, y = 0f))))
        commit(spec.copy(layers = spec.layers.toMutableList().also { it[i] = group }))
        selected = group.id
        publish()
    }

    /** Moves a child of a top-level group to the top level, just above the group, at the same place on the canvas. */
    fun moveOutOfGroup(id: String) {
        val gi = spec.layers.indexOfFirst { g -> g is GroupLayer && g.children.any { it.id == id } }
        if (gi < 0) return
        val group = spec.layers[gi] as GroupLayer
        val child = group.children.first { it.id == id }
        val moved = child.withFrame(child.frame.copy(x = group.frame.x + child.frame.x, y = group.frame.y + child.frame.y))
        val list = spec.layers.toMutableList()
        list[gi] = group.copy(children = group.children.filter { it.id != id })
        list.add(gi + 1, moved)
        commit(spec.copy(layers = list))
    }

    fun setMask(groupId: String, on: Boolean) = update(groupId) { if (it is GroupLayer) it.copy(mask = on) else it }

    /** The frame keeps a minimum size of 1 by 1. Changes with the same [mergeKey] are one undo step, as in [update]. */
    fun setFrame(id: String, frame: Frame, mergeKey: String? = null) =
        update(id, mergeKey) { it.withFrame(frame.copy(width = frame.width.coerceAtLeast(1f), height = frame.height.coerceAtLeast(1f))) }

    fun setDesignSize(width: Float, height: Float) =
        commit(spec.copy(designWidth = width.coerceAtLeast(1f), designHeight = height.coerceAtLeast(1f)))

    fun rename(name: String) = commit(spec.copy(name = name))

    fun beginGesture() {
        mergeRun = null
        if (gestureBase == null) gestureBase = spec
    }

    fun endGesture() {
        val base = gestureBase ?: return
        gestureBase = null
        if (base != spec) push(base)
        publish()
    }

    fun undo() {
        mergeRun = null
        val previous = undo.removeLastOrNull() ?: return
        redo.addLast(spec)
        spec = previous
        fixSelection()
        publish()
    }

    fun redo() {
        mergeRun = null
        val next = redo.removeLastOrNull() ?: return
        undo.addLast(spec)
        spec = next
        fixSelection()
        publish()
    }

    private fun commit(next: WidgetSpec) {
        mergeRun = null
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
        if (selected != null && findLayer(spec.layers, selected!!) == null) selected = null
    }

    private fun ids() = allIds()

    private fun allIds(): Set<String> = buildSet {
        fun walk(layers: List<Layer>) {
            layers.forEach {
                add(it.id)
                if (it is GroupLayer) walk(it.children)
            }
        }
        walk(spec.layers)
    }

    private fun publish() {
        _state.value = EditorState(spec, selected, canUndo = undo.isNotEmpty(), canRedo = redo.isNotEmpty())
    }

    companion object {
        const val MAX_UNDO = 100
    }
}

/** The layer [id], at the top level or inside a group, or null. */
fun findLayer(layers: List<Layer>, id: String): Layer? {
    layers.forEach { l ->
        if (l.id == id) return l
        if (l is GroupLayer) findLayer(l.children, id)?.let { return it }
    }
    return null
}

/** Every layer, at the top level or inside a group, without [id]. A group that held only it stays, empty. */
private fun removeLayer(layers: List<Layer>, id: String): List<Layer> = layers.filter { it.id != id }.map { l ->
    if (l is GroupLayer) l.copy(children = removeLayer(l.children, id)) else l
}

private fun mapLayers(layers: List<Layer>, id: String, change: (Layer) -> Layer): List<Layer> = layers.map { l ->
    when {
        l.id == id -> change(l)
        l is GroupLayer -> l.copy(children = mapLayers(l.children, id, change))
        else -> l
    }
}
