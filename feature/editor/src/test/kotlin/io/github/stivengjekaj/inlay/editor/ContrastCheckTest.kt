package io.github.stivengjekaj.inlay.editor

import io.github.stivengjekaj.inlay.spec.ArgbColor
import io.github.stivengjekaj.inlay.spec.Fill
import io.github.stivengjekaj.inlay.spec.Frame
import io.github.stivengjekaj.inlay.spec.Layer
import io.github.stivengjekaj.inlay.spec.RectLayer
import io.github.stivengjekaj.inlay.spec.TextLayer
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ContrastCheckTest {
    private val ink = ArgbColor(0xFF15171C.toInt())
    private val amber = ArgbColor(0xFFF4B23E.toInt())
    private val text = TextLayer("t", Frame(20f, 20f, 60f, 20f), text = "Hi", size = 12f, color = amber)

    private fun spec(vararg layers: Layer) = WidgetSpec(id = "c", name = "c", designWidth = 100f, designHeight = 100f, layers = layers.toList())

    @Test
    fun findsCardUnderText() = assertEquals(ink, backgroundUnder(spec(RectLayer("card", Frame(0f, 0f, 100f, 100f), fill = Fill.Solid(ink)), text), text))

    @Test
    fun takesTheTopLayerBelow() {
        val small = RectLayer("chip", Frame(10f, 10f, 80f, 40f), fill = Fill.Solid(amber))
        assertEquals(amber, backgroundUnder(spec(RectLayer("card", Frame(0f, 0f, 100f, 100f), fill = Fill.Solid(ink)), small, text), text))
    }

    @Test
    fun ignoresLayersAboveAndHidden() {
        val hidden = RectLayer("h", Frame(0f, 0f, 100f, 100f), visible = false, fill = Fill.Solid(amber))
        val above = RectLayer("a", Frame(0f, 0f, 100f, 100f), fill = Fill.Solid(amber))
        assertEquals(ink, backgroundUnder(spec(RectLayer("card", Frame(0f, 0f, 100f, 100f), fill = Fill.Solid(ink)), hidden, text, above), text))
    }

    @Test
    fun nothingUnderGivesNull() = assertNull(backgroundUnder(spec(text), text))
}
