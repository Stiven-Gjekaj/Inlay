package io.github.stivengjekaj.inlay.remote

import io.github.stivengjekaj.inlay.render.PxRect
import io.github.stivengjekaj.inlay.render.placementFor
import io.github.stivengjekaj.inlay.spec.ArgbColor
import io.github.stivengjekaj.inlay.spec.ClockLayer
import io.github.stivengjekaj.inlay.spec.Frame
import io.github.stivengjekaj.inlay.spec.GroupLayer
import io.github.stivengjekaj.inlay.spec.Layer
import io.github.stivengjekaj.inlay.spec.RectLayer
import io.github.stivengjekaj.inlay.spec.TapAction
import io.github.stivengjekaj.inlay.spec.TapLayer
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import org.junit.Assert.assertEquals
import org.junit.Test

class NativeSlotsTest {
    private val ink = ArgbColor(0xFF000000.toInt())

    private fun spec(vararg layers: Layer) = WidgetSpec(id = "s", name = "s", designWidth = 200f, designHeight = 100f, layers = layers.toList())

    @Test
    fun slotsUsePlacementPixels() {
        val tap = TapLayer("t", Frame(10f, 10f, 50f, 25f), action = TapAction.OpenInlay)
        val s = spec(tap)
        val slots = nativeSlots(s, placementFor(s, 1000, 400))
        assertEquals(listOf(NativeSlot(tap, PxRect(140, 40, 200, 100))), slots)
    }

    @Test
    fun drawnLayersHaveNoSlot() {
        val s = spec(RectLayer("r", Frame(0f, 0f, 10f, 10f)))
        assertEquals(emptyList<NativeSlot>(), nativeSlots(s, placementFor(s, 100, 50)))
    }

    @Test
    fun keepsOrderAndSkipsHidden() {
        val c = ClockLayer("c", Frame(0f, 0f, 10f, 10f), format = "HH:mm", size = 10f, color = ink)
        val hidden = TapLayer("h", Frame(0f, 0f, 10f, 10f), visible = false, action = TapAction.OpenInlay)
        val t = TapLayer("t", Frame(0f, 0f, 10f, 10f), action = TapAction.OpenInlay)
        val s = spec(c, hidden, t)
        assertEquals(listOf("c", "t"), nativeSlots(s, placementFor(s, 200, 100)).map { it.layer.id })
    }

    @Test
    fun ignoresNativeLayerInsideGroup() {
        val inner = TapLayer("t", Frame(0f, 0f, 10f, 10f), action = TapAction.OpenInlay)
        val s = spec(GroupLayer("g", Frame(0f, 0f, 50f, 50f), children = listOf(inner)))
        assertEquals(emptyList<NativeSlot>(), nativeSlots(s, placementFor(s, 200, 100)))
    }
}
