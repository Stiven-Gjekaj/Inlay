package io.github.stivengjekaj.inlay.editor

import io.github.stivengjekaj.inlay.spec.Frame
import io.github.stivengjekaj.inlay.spec.GroupLayer
import io.github.stivengjekaj.inlay.spec.RectLayer
import io.github.stivengjekaj.inlay.spec.Resize
import io.github.stivengjekaj.inlay.spec.TextLayer
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorModelTest {
    private val start = WidgetSpec(id = "w", name = "W", designWidth = 200f, designHeight = 100f, layers = listOf(RectLayer("bg", Frame(0f, 0f, 200f, 100f))))

    private fun model() = EditorModel(start)

    private val EditorModel.spec get() = state.value.spec

    @Test
    fun addSelectsNewLayer() {
        val m = model()
        m.add(LayerKind.ELLIPSE)
        assertEquals(2, m.spec.layers.size)
        assertEquals(m.spec.layers.last().id, m.state.value.selected)
    }

    @Test
    fun deleteClearsSelection() {
        val m = model()
        m.select("bg")
        m.delete("bg")
        assertTrue(m.spec.layers.isEmpty())
        assertNull(m.state.value.selected)
    }

    @Test
    fun deleteRemovesALayerInsideAGroup() {
        val frame = Frame(0f, 0f, 100f, 50f)
        val group = GroupLayer("group", frame, children = listOf(RectLayer("card", frame), RectLayer("bar", frame)))
        val m = EditorModel(start.copy(layers = listOf(group)))
        m.select("bar")
        m.delete("bar")
        assertEquals(listOf(group.copy(children = listOf(RectLayer("card", frame)))), m.spec.layers)
        assertNull(m.state.value.selected)
        m.undo()
        assertEquals(listOf(group), m.spec.layers)
    }

    @Test
    fun undoRedoRoundTrip() {
        val m = model()
        m.add(LayerKind.TEXT)
        val after = m.spec
        m.undo()
        assertEquals(start, m.spec)
        assertTrue(m.state.value.canRedo)
        m.redo()
        assertEquals(after, m.spec)
    }

    @Test
    fun newEditClearsRedo() {
        val m = model()
        m.add(LayerKind.TEXT)
        m.undo()
        m.add(LayerKind.RECT)
        assertFalse(m.state.value.canRedo)
    }

    @Test
    fun gestureIsOneUndoStep() {
        val m = model()
        m.beginGesture()
        repeat(10) { m.setFrame("bg", Frame(it.toFloat(), 0f, 200f, 100f)) }
        m.endGesture()
        assertEquals(9f, m.spec.layers[0].frame.x)
        m.undo()
        assertEquals(0f, m.spec.layers[0].frame.x)
        assertFalse(m.state.value.canUndo)
    }

    @Test
    fun undoStackIsBounded() {
        val m = model()
        repeat(150) { m.setFrame("bg", Frame(it.toFloat() + 1f, 0f, 200f, 100f)) }
        var undone = 0
        while (m.state.value.canUndo) {
            m.undo()
            undone++
        }
        assertEquals(100, undone)
    }

    @Test
    fun duplicateGivesUniqueIds() {
        val m = model()
        m.duplicate("bg")
        m.duplicate("bg")
        assertEquals(listOf("bg", "bg-2", "bg-3"), m.spec.layers.map { it.id })
    }

    @Test
    fun moveUpChangesOrder() {
        val m = model()
        m.add(LayerKind.RECT)
        val added = m.spec.layers.last().id
        m.moveDown(added)
        assertEquals(added, m.spec.layers.first().id)
        m.moveUp(added)
        assertEquals(added, m.spec.layers.last().id)
    }

    @Test
    fun resizeKeepsMinimumSize() {
        val m = model()
        m.setFrame("bg", Frame(0f, 0f, -5f, 0f))
        assertEquals(1f, m.spec.layers[0].frame.width)
        assertEquals(1f, m.spec.layers[0].frame.height)
    }

    @Test
    fun updateChangesOneLayer() {
        val m = model()
        m.update("bg") { (it as RectLayer).copy(cornerRadius = 12f) }
        assertEquals(12f, (m.spec.layers[0] as RectLayer).cornerRadius)
    }

    @Test
    fun designSizeChanges() {
        val m = model()
        m.setDesignSize(110f, 110f)
        assertEquals(110f, m.spec.designWidth)
        m.undo()
        assertEquals(200f, m.spec.designWidth)
    }

    @Test
    fun newWidgetHasCardAndText() {
        val w = LayerFactory.newWidget("mine")
        assertEquals(250f, w.designWidth)
        assertEquals(110f, w.designHeight)
        assertEquals(Resize.STRETCH, w.layers[0].resize)
        assertEquals("Hello", (w.layers[1] as TextLayer).text)
    }

    @Test
    fun uniqueIdCountsUp() = assertEquals("rect-3", uniqueId("rect", setOf("rect", "rect-2")))

    @Test
    fun wrapInGroupKeepsPosition() {
        val m = EditorModel(start.copy(layers = listOf(RectLayer("r", Frame(20f, 30f, 40f, 10f)))))
        m.wrapInGroup("r")
        val g = m.spec.layers.single() as GroupLayer
        assertEquals(Frame(20f, 30f, 40f, 10f), g.frame)
        assertEquals(Frame(0f, 0f, 40f, 10f), g.children.single().frame)
        assertEquals("r", g.children.single().id)
    }

    @Test
    fun moveOutOfGroupKeepsPosition() {
        val child = RectLayer("c", Frame(5f, 5f, 10f, 10f))
        val m = EditorModel(start.copy(layers = listOf(GroupLayer("g", Frame(20f, 30f, 50f, 50f), children = listOf(child)))))
        m.moveOutOfGroup("c")
        assertEquals(listOf("g", "c"), m.spec.layers.map { it.id })
        assertEquals(Frame(25f, 35f, 10f, 10f), m.spec.layers[1].frame)
        assertTrue((m.spec.layers[0] as GroupLayer).children.isEmpty())
    }

    @Test
    fun updateFindsChildren() {
        val m = EditorModel(start.copy(layers = listOf(GroupLayer("g", Frame(0f, 0f, 50f, 50f), children = listOf(RectLayer("c", Frame(0f, 0f, 10f, 10f)))))))
        m.select("c")
        assertEquals("c", m.state.value.selected)
        m.update("c") { (it as RectLayer).copy(cornerRadius = 3f) }
        assertEquals(3f, ((m.spec.layers[0] as GroupLayer).children[0] as RectLayer).cornerRadius)
    }

    @Test
    fun setMaskOnGroup() {
        val m = EditorModel(start.copy(layers = listOf(GroupLayer("g", Frame(0f, 0f, 50f, 50f)))))
        m.setMask("g", true)
        assertTrue((m.spec.layers[0] as GroupLayer).mask)
    }

    private fun withText() = EditorModel(
        start.copy(layers = start.layers + TextLayer("t", Frame(0f, 0f, 100f, 20f), text = "", size = 10f, color = EditorColors.paper))
    )

    private fun EditorModel.type(text: String, key: String = "text") = update("t", key) { (it as TextLayer).copy(text = text) }

    private fun EditorModel.text() = (findLayer(spec.layers, "t") as TextLayer).text

    @Test
    fun typingIsOneUndoStep() {
        val m = withText()
        listOf("H", "He", "Hel", "Hell", "Hello").forEach { m.type(it) }
        assertEquals("Hello", m.text())
        m.undo()
        assertEquals("", m.text())
        assertFalse(m.state.value.canUndo)
    }

    @Test
    fun otherFieldStartsANewStep() {
        val m = withText()
        m.type("Hi")
        m.update("t", "size") { (it as TextLayer).copy(size = 20f) }
        m.type("Hi!")
        m.undo()
        assertEquals("Hi", m.text())
        m.undo()
        m.undo()
        assertEquals("", m.text())
    }

    @Test
    fun selectEndsTheRun() {
        val m = withText()
        m.type("A")
        m.select("bg")
        m.select("t")
        m.type("AB")
        m.undo()
        assertEquals("A", m.text())
    }
}
