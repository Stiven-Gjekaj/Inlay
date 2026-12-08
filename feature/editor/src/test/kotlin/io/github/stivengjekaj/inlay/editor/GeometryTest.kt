package io.github.stivengjekaj.inlay.editor

import io.github.stivengjekaj.inlay.render.placementFor
import io.github.stivengjekaj.inlay.spec.Frame
import io.github.stivengjekaj.inlay.spec.Layer
import io.github.stivengjekaj.inlay.spec.RectLayer
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeometryTest {
    private fun spec(vararg layers: Layer) = WidgetSpec(id = "g", name = "g", designWidth = 100f, designHeight = 100f, layers = layers.toList())

    private val identity = placementFor(spec(), 100, 100)

    @Test
    fun hitTestFindsTopLayer() {
        val s = spec(RectLayer("a", Frame(0f, 0f, 60f, 60f)), RectLayer("b", Frame(40f, 40f, 60f, 60f)))
        assertEquals("b", hitTest(s, identity, 50f, 50f))
        assertEquals("a", hitTest(s, identity, 10f, 10f))
        assertNull(hitTest(s, identity, 90f, 10f))
    }

    @Test
    fun hitTestSkipsHidden() {
        val s = spec(RectLayer("a", Frame(0f, 0f, 100f, 100f)), RectLayer("b", Frame(0f, 0f, 100f, 100f), visible = false))
        assertEquals("a", hitTest(s, identity, 50f, 50f))
    }

    @Test
    fun hitTestRespectsRotation() {
        val s = spec(RectLayer("bar", Frame(0f, 45f, 100f, 10f, rotation = 90f)))
        assertEquals("bar", hitTest(s, identity, 50f, 10f))
        assertNull(hitTest(s, identity, 95f, 50f))
    }

    @Test
    fun hitTestUsesPlacementScale() {
        val s = spec(RectLayer("a", Frame(10f, 10f, 10f, 10f)))
        val p = placementFor(s, 400, 200)
        assertEquals("a", hitTest(s, p, 100f + 15f * 2f, 15f * 2f))
    }

    @Test
    fun handleAtCorner() {
        val f = Frame(20f, 20f, 40f, 40f)
        assertEquals(Handle.TOP_LEFT, handleAt(f, identity, 21f, 19f, 6f))
        assertEquals(Handle.BOTTOM_RIGHT, handleAt(f, identity, 60f, 61f, 6f))
        assertEquals(Handle.MOVE, handleAt(f, identity, 40f, 40f, 6f))
        assertNull(handleAt(f, identity, 90f, 90f, 6f))
    }

    @Test
    fun snapToNearEdge() = assertEquals(50f, snap(49.2f, listOf(50f), 2f), 0f)

    @Test
    fun snapRoundsToGrid() = assertEquals(33f, snap(33.4f, emptyList(), 2f), 0f)

    @Test
    fun snapLinesHoldEdgesAndCenters() {
        val s = spec(RectLayer("a", Frame(10f, 20f, 30f, 40f)), RectLayer("b", Frame(0f, 0f, 5f, 5f)))
        val lines = snapLines(s, exceptId = "b")
        assertTrue(lines.x.containsAll(listOf(0f, 50f, 100f, 10f, 25f, 40f)))
        assertTrue(lines.y.containsAll(listOf(0f, 50f, 100f, 20f, 40f, 60f)))
        assertTrue(5f !in lines.x)
    }

    @Test
    fun tapSelectsTheBoundFrame() {
        val moved = RectLayer("m", Frame(0f, 0f, 20f, 20f), bindings = mapOf("x" to "60"))
        val s = spec(moved)
        val scope: (String) -> io.github.stivengjekaj.inlay.expr.Value = { io.github.stivengjekaj.inlay.expr.Value.None }
        assertEquals("m", hitTestBound(s, scope, identity, 70f, 10f))
        assertNull(hitTestBound(s, scope, identity, 10f, 10f))
    }

    @Test
    fun handlesSitOnTheBoundFrame() {
        val moved = RectLayer("m", Frame(0f, 0f, 20f, 20f), bindings = mapOf("x" to "60"))
        val s = spec(moved)
        val scope: (String) -> io.github.stivengjekaj.inlay.expr.Value = { io.github.stivengjekaj.inlay.expr.Value.None }
        assertEquals(Handle.TOP_LEFT, handleAtBound(s, scope, "m", identity, 60f, 0f, 5f))
        assertEquals(Handle.BOTTOM_RIGHT, handleAtBound(s, scope, "m", identity, 80f, 20f, 5f))
        assertEquals(Handle.MOVE, handleAtBound(s, scope, "m", identity, 70f, 10f, 5f))
        assertNull(handleAtBound(s, scope, "m", identity, 10f, 10f, 5f))
        assertNull(handleAtBound(s, scope, null, identity, 70f, 10f, 5f))
    }
}
