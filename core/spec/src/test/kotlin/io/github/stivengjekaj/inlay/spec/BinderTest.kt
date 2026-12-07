package io.github.stivengjekaj.inlay.spec

import io.github.stivengjekaj.inlay.expr.Value
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class BinderTest {
    private val ink = ArgbColor(0xFF15171C.toInt())
    private val red = ArgbColor(0xFFFF0000.toInt())
    private val frame = Frame(0f, 0f, 100f, 20f)

    private fun spec(vararg layers: Layer) = WidgetSpec(id = "b", name = "b", designWidth = 100f, designHeight = 100f, layers = layers.toList())

    private fun scope(vararg values: Pair<String, Value>): (String) -> Value {
        val map = values.toMap()
        return { map[it] ?: Value.None }
    }

    private fun text(t: String, vararg values: Pair<String, Value>): String =
        (Binder.bind(spec(TextLayer("t", frame, text = t, size = 10f, color = ink)), scope(*values)).layers.single() as TextLayer).text

    private fun rect(bindings: Map<String, String>, vararg values: Pair<String, Value>): RectLayer =
        Binder.bind(spec(RectLayer("r", frame, fill = Fill.Solid(red), bindings = bindings)), scope(*values)).layers.single() as RectLayer

    @Test
    fun textParts() = assertEquals("72%", text("{battery.level}%", "battery.level" to Value.Num(72.0)))

    @Test
    fun noneTextPartIsEmpty() = assertEquals("Next: ", text("Next: {calendar.next.title}"))

    @Test
    fun numberBinding() = assertEquals(144f, rect(mapOf("width" to "battery.level * 2"), "battery.level" to Value.Num(72.0)).frame.width)

    @Test
    fun visibleBinding() = assertFalse(rect(mapOf("visible" to "battery.level < 20"), "battery.level" to Value.Num(72.0)).visible)

    @Test
    fun colorBinding() = assertEquals(
        Fill.Solid(ArgbColor(0xFF00FF00.toInt())),
        rect(mapOf("fill.color" to "if(battery.charging, '#FF00FF00', '#FFFF0000')"), "battery.charging" to Value.Bool(true)).fill
    )

    @Test
    fun badColorKeepsConstant() = assertEquals(Fill.Solid(red), rect(mapOf("fill.color" to "'red'")).fill)

    @Test
    fun failedBindingKeepsConstant() {
        assertEquals(100f, rect(mapOf("width" to "1 / 0")).frame.width)
        assertEquals(100f, rect(mapOf("width" to "*")).frame.width)
        assertEquals(100f, rect(mapOf("width" to "missing.value")).frame.width)
    }

    @Test
    fun unclosedBraceIsLiteral() {
        assertEquals("a {b", text("a {b"))
        assertEquals("{x}", text("{{x}}", "x" to Value.Num(1.0)))
        assertEquals("a {1 +} b", text("a {1 +} b"))
    }

    @Test
    fun groupChildrenBind() {
        val s = spec(GroupLayer("g", frame, children = listOf(TextLayer("t", frame, text = "{x}", size = 10f, color = ink))))
        val child = (Binder.bind(s, scope("x" to Value.Str("hi"))).layers.single() as GroupLayer).children.single() as TextLayer
        assertEquals("hi", child.text)
    }

    @Test
    fun referencesOfSpec() {
        val s = spec(
            TextLayer("t", frame, text = "{battery.level}%", size = 10f, color = ink),
            RectLayer("r", frame, bindings = mapOf("width" to "time.minute * 2"))
        )
        assertEquals(setOf("battery.level", "time.minute"), Binder.references(s))
        assertEquals(setOf("battery", "time"), namespaces(Binder.references(s)))
    }

    @Test
    fun bindingsRoundTripInJson() {
        val s = spec(RectLayer("r", frame, bindings = mapOf("width" to "time.minute")))
        assertEquals(s, SpecJson.decode(SpecJson.encode(s)))
    }

    @Test
    fun m1SpecHasNoBindings() {
        val s = SpecJson.decode(
            """{"id":"m","name":"M","designWidth":1,"designHeight":1,
               "layers":[{"type":"rect","id":"r","frame":{"x":0,"y":0,"width":1,"height":1}}]}"""
        )
        assertEquals(emptyMap<String, String>(), (s.layers.single() as RectLayer).bindings)
    }

    @Test
    fun specWithoutBindingsIsUnchanged() {
        val s = spec(RectLayer("r", frame, fill = Fill.Solid(red)))
        assertEquals(s, Binder.bind(s, scope()))
    }

    @Test
    fun fontBinding() {
        val s = spec(TextLayer("t", frame, text = "a", size = 10f, color = ink, bindings = mapOf("font" to "theme.headingFont")))
        val t = Binder.bind(s, scope("theme.headingFont" to Value.Str("fraunces"))).layers.single() as TextLayer
        assertEquals("fraunces", t.font)
    }

    @Test
    fun listReferencesSourceButNotItems() {
        val list = ListLayer(
            "l",
            frame,
            source = "calendar.events",
            row = listOf(TextLayer("t", frame, text = "{item.title} {theme.accent}", size = 10f, color = ink))
        )
        assertEquals(setOf("calendar.events.count", "theme.accent"), Binder.references(spec(list)))
    }
}
