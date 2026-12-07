package io.github.stivengjekaj.inlay.render

import androidx.test.core.app.ApplicationProvider
import io.github.stivengjekaj.inlay.spec.ArgbColor
import io.github.stivengjekaj.inlay.spec.Fill
import io.github.stivengjekaj.inlay.spec.Frame
import io.github.stivengjekaj.inlay.spec.Layer
import io.github.stivengjekaj.inlay.spec.RectLayer
import io.github.stivengjekaj.inlay.spec.TextAlign
import io.github.stivengjekaj.inlay.spec.TextLayer
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class TextRenderTest {
    private val fonts = AssetFontProvider(ApplicationProvider.getApplicationContext())
    private val renderer = WidgetRenderer(fonts)
    private val ink = ArgbColor(0xFF15171C.toInt())
    private val paper = ArgbColor(0xFFEEEAE0.toInt())

    private fun spec(vararg layers: Layer) = WidgetSpec(id = "t", name = "t", designWidth = 200f, designHeight = 60f, layers = layers.toList())

    private fun card(align: TextAlign) = spec(
        RectLayer("bg", Frame(0f, 0f, 200f, 60f), fill = Fill.Solid(paper)),
        TextLayer("t", Frame(10f, 10f, 180f, 40f), text = "Inlay 12:30", size = 24f, color = ink, align = align)
    )

    @Test
    fun textStartAligned() = Golden.assertMatches(renderer.render(card(TextAlign.START), 400, 120), "text_start")

    @Test
    fun textCenterAligned() = Golden.assertMatches(renderer.render(card(TextAlign.CENTER), 400, 120), "text_center")

    @Test
    fun longTextClipsToFrame() {
        val frame = Frame(50f, 20f, 100f, 20f)
        val s = spec(TextLayer("t", frame, text = "Inlay ".repeat(70), size = 16f, color = ink))
        val bmp = renderer.render(s, 200, 60)
        var inside = 0
        for (y in 0 until bmp.height) {
            for (x in 0 until bmp.width) {
                val inFrame = x >= 50 && x < 150 && y >= 20 && y < 40
                if (inFrame) {
                    if (bmp.getPixel(x, y) != 0) inside++
                } else {
                    assertEquals("pixel $x,$y is outside the frame", 0, bmp.getPixel(x, y))
                }
            }
        }
        assertTrue("the text draws inside its frame", inside > 0)
    }

    @Test
    fun unknownFontFallsBackToInter() {
        assertEquals(fonts.typeface("inter"), fonts.typeface("no-such-font"))
        assertNotEquals(null, fonts.typeface("inter"))
    }

    @Test
    fun maskTextGradient() {
        val gradient = io.github.stivengjekaj.inlay.spec.Fill.Linear(
            0f,
            listOf(
                io.github.stivengjekaj.inlay.spec.Stop(0f, ArgbColor(0xFF6FC3B2.toInt())),
                io.github.stivengjekaj.inlay.spec.Stop(1f, ArgbColor(0xFFF4B23E.toInt()))
            )
        )
        val s = spec(
            RectLayer("bg", Frame(0f, 0f, 200f, 60f), fill = Fill.Solid(ink)),
            io.github.stivengjekaj.inlay.spec.GroupLayer(
                "g",
                Frame(0f, 0f, 200f, 60f),
                mask = true,
                children = listOf(
                    TextLayer("mask", Frame(10f, 5f, 180f, 50f), text = "INLAY", size = 44f, color = paper, align = TextAlign.CENTER),
                    RectLayer("paint", Frame(0f, 0f, 200f, 60f), fill = gradient)
                )
            )
        )
        Golden.assertMatches(renderer.render(s, 400, 120), "mask_text_gradient")
    }

    @Test
    fun maskWithoutContentDrawsNothing() {
        val only = io.github.stivengjekaj.inlay.spec.GroupLayer(
            "g",
            Frame(0f, 0f, 200f, 60f),
            mask = true,
            children = listOf(RectLayer("m", Frame(0f, 0f, 200f, 60f), fill = Fill.Solid(paper)))
        )
        val empty = io.github.stivengjekaj.inlay.spec.GroupLayer("e", Frame(0f, 0f, 200f, 60f), mask = true)
        listOf(only, empty).forEach { g ->
            val bmp = renderer.render(spec(g), 40, 12)
            for (y in 0 until bmp.height) for (x in 0 until bmp.width) assertEquals(0, bmp.getPixel(x, y))
        }
    }

    @Test
    fun bundledFontsLoad() {
        fun width(name: String) = android.graphics.Paint().apply {
            typeface = fonts.typeface(name)
            textSize = 40f
        }.measureText("Inlay widgets 0123")
        val inter = width("inter")
        AssetFontProvider.BUNDLED.map { it.first }.filter { it != "inter" }.forEach { name ->
            assertNotEquals(name, inter, width(name), 0.01f)
        }
    }

    @Test
    fun missingUserFontFallsBackToInter() = assertEquals(fonts.typeface("inter"), fonts.typeface("user:0123456789abcdef.ttf"))
}
