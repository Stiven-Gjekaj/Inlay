package io.github.stivengjekaj.inlay.render

import io.github.stivengjekaj.inlay.spec.Frame
import io.github.stivengjekaj.inlay.spec.RectLayer
import io.github.stivengjekaj.inlay.spec.Resize
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlacementTest {
    private fun spec(w: Float, h: Float) = WidgetSpec(id = "s", name = "s", designWidth = w, designHeight = h, layers = emptyList())

    @Test
    fun scalesUniformlyAndCenters() {
        val p = placementFor(spec(200f, 100f), 1000, 400)
        assertEquals(4f, p.scale, 0f)
        assertEquals(100f, p.offsetX, 0f)
        assertEquals(0f, p.offsetY, 0f)
        assertEquals(1000, p.widthPx)
        assertEquals(400, p.heightPx)
    }

    @Test
    fun frameToPx() {
        val p = placementFor(spec(200f, 100f), 1000, 400)
        assertEquals(PxRect(140, 40, 200, 100), p.toPx(Frame(10f, 10f, 50f, 25f)))
    }

    @Test
    fun roundsLikeTheBitmap() {
        val p = Placement(widthPx = 100, heightPx = 10, scale = 2.5f, offsetX = 0f, offsetY = 0f)
        val a = p.toPx(Frame(0.3f, 0f, 10.1f, 1f))
        val b = p.toPx(Frame(10.4f, 0f, 5f, 1f))
        assertEquals(a.left + a.width, b.left)
    }

    @Test
    fun tinyWidgetHasPositiveScale() {
        val p = placementFor(spec(200f, 100f), 1, 1)
        assertTrue(p.scale > 0f)
        val r = p.toPx(Frame(10f, 10f, 50f, 25f))
        assertTrue(r.width >= 0 && r.height >= 0)
    }

    @Test
    fun zeroDesignSizeDoesNotDivideByZero() {
        val p = placementFor(spec(0f, 0f), 100, 100)
        assertTrue(p.scale.isFinite() && p.scale > 0f)
    }

    @Test
    fun stretchFillsWideWidget() {
        val p = placementFor(spec(100f, 100f), 400, 200)
        val layer = RectLayer("r", Frame(0f, 0f, 100f, 100f), resize = Resize.STRETCH)
        assertEquals(Frame(-50f, 0f, 200f, 100f), p.layout(layer))
    }

    @Test
    fun stretchKeepsRelativePosition() {
        val p = placementFor(spec(100f, 100f), 400, 200)
        val layer = RectLayer("r", Frame(50f, 10f, 50f, 20f), resize = Resize.STRETCH)
        assertEquals(Frame(50f, 10f, 100f, 20f), p.layout(layer))
    }

    @Test
    fun scaleLayerIsUnchanged() {
        val p = placementFor(spec(100f, 100f), 400, 200)
        val layer = RectLayer("r", Frame(10f, 10f, 20f, 20f))
        assertEquals(layer.frame, p.layout(layer))
    }
}
