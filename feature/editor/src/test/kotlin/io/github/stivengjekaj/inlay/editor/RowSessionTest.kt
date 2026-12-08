package io.github.stivengjekaj.inlay.editor

import io.github.stivengjekaj.inlay.expr.Value
import io.github.stivengjekaj.inlay.spec.ArgbColor
import io.github.stivengjekaj.inlay.spec.Frame
import io.github.stivengjekaj.inlay.spec.ListLayer
import io.github.stivengjekaj.inlay.spec.RectLayer
import io.github.stivengjekaj.inlay.spec.TextLayer
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class RowSessionTest {
    private val title = TextLayer("title", Frame(8f, 10f, 100f, 20f), text = "{item.title}", size = 14f, color = ArgbColor(-1))
    private val list = ListLayer("list", Frame(0f, 0f, 200f, 120f), source = "calendar.events", rowHeight = 40f, row = listOf(title))
    private val start =
        WidgetSpec(id = "w", name = "W", designWidth = 200f, designHeight = 120f, layers = listOf(RectLayer("bg", Frame(0f, 0f, 200f, 120f)), list))

    private fun EditorModel.list() = state.value.spec.layers.first { it.id == "list" } as ListLayer

    @Test
    fun theRowOpensAtTheSizeOfARow() {
        val row = RowSession.open(EditorModel(start), "list")!!.model.state.value.spec
        assertEquals(200f, row.designWidth)
        assertEquals(40f, row.designHeight)
        assertEquals(listOf(title), row.layers)
    }

    @Test
    fun aChangeInTheRowGoesIntoTheList() {
        val parent = EditorModel(start)
        val session = RowSession.open(parent, "list")!!
        session.model.add(LayerKind.RECT)
        session.model.update("title", "text") { (it as TextLayer).copy(text = "{item.time}") }
        session.push()
        assertEquals(session.model.state.value.spec.layers, parent.list().row)
        assertEquals("{item.time}", (parent.list().row.first { it.id == "title" } as TextLayer).text)
    }

    @Test
    fun aRowSessionIsOneUndoStepOfTheWidget() {
        val parent = EditorModel(start)
        val session = RowSession.open(parent, "list")!!
        session.model.add(LayerKind.RECT)
        session.push()
        session.model.add(LayerKind.TEXT)
        session.push()
        assertEquals(3, parent.list().row.size)
        parent.undo()
        assertEquals(listOf(title), parent.list().row)
        assertFalse(parent.state.value.canUndo)
    }

    @Test
    fun theRowPreviewReadsTheFirstItem() {
        val session = RowSession.open(EditorModel(start), "list")!!
        val scope = session.scope { name -> if (name == "calendar.events.0.title") Value.Str("Standup") else Value.None }
        assertEquals(Value.Str("Standup"), scope("item.title"))
        assertEquals(Value.None, scope("item.time"))
    }

    @Test
    fun onlyAListHasARow() {
        assertNull(RowSession.open(EditorModel(start), "bg"))
        assertNull(RowSession.open(EditorModel(start), "missing"))
    }

    @Test
    fun theRowOffersOnlyDrawnLayers() = assertEquals(listOf(LayerKind.RECT, LayerKind.ELLIPSE, LayerKind.TEXT), RowSession.KINDS)
}
