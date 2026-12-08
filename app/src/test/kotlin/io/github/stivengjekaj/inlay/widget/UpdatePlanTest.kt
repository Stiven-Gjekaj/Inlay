package io.github.stivengjekaj.inlay.widget

import io.github.stivengjekaj.inlay.spec.ArgbColor
import io.github.stivengjekaj.inlay.spec.ClockLayer
import io.github.stivengjekaj.inlay.spec.Frame
import io.github.stivengjekaj.inlay.spec.Layer
import io.github.stivengjekaj.inlay.spec.RectLayer
import io.github.stivengjekaj.inlay.spec.TextLayer
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import org.junit.Assert.assertEquals
import org.junit.Test

class UpdatePlanTest {
    private val ink = ArgbColor(0xFF000000.toInt())
    private val frame = Frame(0f, 0f, 10f, 10f)

    private fun spec(vararg layers: Layer) = WidgetSpec(id = "p", name = "p", designWidth = 10f, designHeight = 10f, layers = layers.toList())

    @Test
    fun planForTimeAddsMinuteTick() =
        assertEquals(
            UpdatePlan(minuteTick = true, battery = false, calendar = false, periodic = true),
            planFor(listOf(spec(RectLayer("r", frame, bindings = mapOf("width" to "time.minute")))))
        )

    @Test
    fun planWithoutTimeHasNoTick() =
        assertEquals(
            UpdatePlan(minuteTick = false, battery = false, calendar = false, periodic = false),
            planFor(listOf(spec(ClockLayer("c", frame, format = "HH:mm", size = 10f, color = ink))))
        )

    @Test
    fun planForBattery() = assertEquals(
        UpdatePlan(minuteTick = false, battery = true, calendar = false, periodic = true),
        planFor(listOf(spec(TextLayer("t", frame, text = "{battery.level}%", size = 10f, color = ink))))
    )

    @Test
    fun planForCalendarAcrossWidgets() = assertEquals(
        UpdatePlan(minuteTick = true, battery = false, calendar = true, periodic = true),
        planFor(
            listOf(
                spec(TextLayer("t", frame, text = "{calendar.next.title}", size = 10f, color = ink)),
                spec(TextLayer("u", frame, text = "{time.hour}", size = 10f, color = ink))
            )
        )
    )

    @Test
    fun noWidgetsNoWork() = assertEquals(UpdatePlan(false, false, false, false), planFor(emptyList()))

    @Test
    fun nextMinuteIsWholeMinute() {
        assertEquals(180_000L, nextMinute(125_000L))
        assertEquals(180_000L, nextMinute(120_000L))
    }

    @Test
    fun pluginNamespaces() {
        val plan = planFor(
            listOf(
                spec(TextLayer("t", frame, text = "{plugin.moon.phase} {plugin.tide.height}", size = 10f, color = ink)),
                spec(RectLayer("r", frame, bindings = mapOf("visible" to "plugin.moon.available")))
            )
        )
        assertEquals(setOf("moon", "tide"), plan.plugins)
        assertEquals(true, plan.periodic)
        assertEquals(emptySet<String>(), planFor(listOf(spec(TextLayer("t", frame, text = "{battery.level}", size = 10f, color = ink)))).plugins)
    }

    @Test
    fun deviceAndMediaFlags() {
        val plan = planFor(listOf(spec(TextLayer("t", frame, text = "{device.ringer} {media.title}", size = 10f, color = ink))))
        assertEquals(true, plan.device)
        assertEquals(true, plan.media)
        assertEquals(false, planFor(listOf(spec(TextLayer("t", frame, text = "{battery.level}", size = 10f, color = ink)))).device)
    }

    @Test
    fun weatherFlag() {
        assertEquals(true, planFor(listOf(spec(TextLayer("t", frame, text = "{weather.temp}", size = 10f, color = ink)))).weather)
        assertEquals(false, planFor(listOf(spec(TextLayer("t", frame, text = "{time.hour}", size = 10f, color = ink)))).weather)
    }

    @Test
    fun themeFlag() {
        assertEquals(true, planFor(listOf(spec(RectLayer("r", frame, bindings = mapOf("fill.color" to "theme.accent"))))).theme)
        assertEquals(false, planFor(listOf(spec(TextLayer("t", frame, text = "{time.hour}", size = 10f, color = ink)))).theme)
    }
}
