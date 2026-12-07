package io.github.stivengjekaj.inlay.spec

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class SpecJsonTest {
    private val white = ArgbColor(0xFFFFFFFF.toInt())
    private val ink = ArgbColor(0xFF15171C.toInt())

    private fun allKinds() = WidgetSpec(
        id = "all",
        name = "All kinds",
        designWidth = 200f,
        designHeight = 100f,
        layers = listOf(
            RectLayer(
                id = "r",
                frame = Frame(0f, 0f, 200f, 100f),
                fill = Fill.Solid(ink),
                stroke = Stroke(2f, white),
                cornerRadius = 16f
            ),
            EllipseLayer(
                id = "e",
                frame = Frame(10f, 10f, 40f, 40f, rotation = 15f),
                opacity = 0.5f,
                fill = Fill.Linear(45f, listOf(Stop(0f, white), Stop(1f, ink)))
            ),
            TextLayer(id = "t", frame = Frame(60f, 10f, 120f, 30f), text = "Inlay", size = 20f, color = white, align = TextAlign.CENTER),
            GroupLayer(
                id = "g",
                frame = Frame(0f, 50f, 100f, 50f),
                visible = false,
                children = listOf(RectLayer(id = "gr", frame = Frame(0f, 0f, 10f, 10f)))
            ),
            ClockLayer(id = "c", frame = Frame(100f, 50f, 100f, 30f), format = "HH:mm", size = 24f, color = white, align = TextAlign.END),
            TapLayer(id = "tap", frame = Frame(0f, 0f, 200f, 100f), action = TapAction.OpenApp("com.example")),
            TapLayer(id = "tap2", frame = Frame(0f, 0f, 20f, 20f), action = TapAction.OpenInlay),
            TapLayer(id = "tap3", frame = Frame(0f, 0f, 20f, 20f), action = TapAction.Media(TapAction.Media.NEXT)),
            ListLayer(
                id = "list",
                frame = Frame(0f, 0f, 200f, 100f),
                source = "calendar.events",
                rowHeight = 30f,
                row = listOf(TextLayer(id = "rt", frame = Frame(8f, 4f, 180f, 20f), text = "{item.title}", size = 12f, color = white)),
                divider = ink
            )
        )
    )

    @Test
    fun roundTripKeepsAllLayerKinds() {
        val spec = allKinds()
        val text = SpecJson.encode(spec)
        assertEquals(spec, SpecJson.decode(text))
        assertEquals(text, SpecJson.encode(SpecJson.decode(text)))
    }

    @Test
    fun decodesMinimalWidget() {
        val spec = SpecJson.decode(
            """{"id":"m","name":"M","designWidth":100,"designHeight":50,
               "layers":[{"type":"rect","id":"r","frame":{"x":0,"y":0,"width":100,"height":50},
               "fill":{"type":"solid","color":"#FF3A5BA0"}}]}"""
        )
        assertEquals(1, spec.schemaVersion)
        val rect = spec.layers.single() as RectLayer
        assertEquals(Fill.Solid(ArgbColor(0xFF3A5BA0.toInt())), rect.fill)
        assertEquals(1f, rect.opacity)
        assertTrue(rect.visible)
    }

    @Test
    fun nativeKinds() {
        val native = allKinds().layers.filter { it.isNative }.map { it.id }
        assertEquals(listOf("c", "tap", "tap2", "tap3", "list"), native)
    }

    @Test
    fun rejectsNewerSchemaVersion() {
        val e = assertThrows<SpecException> {
            SpecJson.decode("""{"schemaVersion":2,"id":"x","name":"x","designWidth":1,"designHeight":1,"layers":[]}""")
        }
        assertTrue(e.message!!.contains("schemaVersion 2"), e.message)
    }

    @Test
    fun rejectsUnknownLayerType() {
        val e = assertThrows<SpecException> {
            SpecJson.decode(
                """{"id":"x","name":"x","designWidth":1,"designHeight":1,
                   "layers":[{"type":"hologram","id":"h","frame":{"x":0,"y":0,"width":1,"height":1}}]}"""
            )
        }
        assertTrue(e.message!!.contains("hologram"), e.message)
    }

    @Test
    fun rejectsMalformedJson() {
        assertThrows<SpecException> { SpecJson.decode("{") }
        assertThrows<SpecException> { SpecJson.decode("[]") }
    }

    @Test
    fun rejectsBadColorInsideSpec() {
        assertThrows<SpecException> {
            SpecJson.decode(
                """{"id":"x","name":"x","designWidth":1,"designHeight":1,
                   "layers":[{"type":"rect","id":"r","frame":{"x":0,"y":0,"width":1,"height":1},
                   "fill":{"type":"solid","color":"red"}}]}"""
            )
        }
    }

    @Test
    fun radialAndSweepRoundTrip() {
        val s = WidgetSpec(
            id = "g",
            name = "g",
            designWidth = 10f,
            designHeight = 10f,
            layers = listOf(
                RectLayer("r", Frame(0f, 0f, 10f, 10f), fill = Fill.Radial(0.3f, 0.4f, 0.6f, listOf(Stop(0f, white), Stop(1f, ink)))),
                EllipseLayer("e", Frame(0f, 0f, 10f, 10f), fill = Fill.Sweep(angle = 90f, stops = listOf(Stop(0f, white), Stop(1f, ink))))
            )
        )
        assertEquals(s, SpecJson.decode(SpecJson.encode(s)))
    }

    @Test
    fun pathRoundTrip() {
        val s = WidgetSpec(
            id = "p",
            name = "p",
            designWidth = 10f,
            designHeight = 10f,
            layers = listOf(PathLayer("p", Frame(0f, 0f, 10f, 10f), data = "M0,0 L10,10 Z", viewWidth = 10f, viewHeight = 10f, fill = Fill.Solid(ink)))
        )
        assertEquals(s, SpecJson.decode(SpecJson.encode(s)))
    }

    @Test
    fun mediaActionJson() {
        val text = SpecJson.encode(allKinds())
        assertTrue(text.contains("\"type\":\"media\",\"command\":\"next\""))
    }
}
