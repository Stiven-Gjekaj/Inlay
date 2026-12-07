package io.github.stivengjekaj.inlay.render

import android.graphics.Typeface
import io.github.stivengjekaj.inlay.spec.ArgbColor
import io.github.stivengjekaj.inlay.spec.Blend
import io.github.stivengjekaj.inlay.spec.ClockLayer
import io.github.stivengjekaj.inlay.spec.EllipseLayer
import io.github.stivengjekaj.inlay.spec.Fill
import io.github.stivengjekaj.inlay.spec.Filter
import io.github.stivengjekaj.inlay.spec.Fit
import io.github.stivengjekaj.inlay.spec.Frame
import io.github.stivengjekaj.inlay.spec.GroupLayer
import io.github.stivengjekaj.inlay.spec.ImageLayer
import io.github.stivengjekaj.inlay.spec.Layer
import io.github.stivengjekaj.inlay.spec.PathLayer
import io.github.stivengjekaj.inlay.spec.RectLayer
import io.github.stivengjekaj.inlay.spec.Resize
import io.github.stivengjekaj.inlay.spec.Shadow
import io.github.stivengjekaj.inlay.spec.Stop
import io.github.stivengjekaj.inlay.spec.Stroke
import io.github.stivengjekaj.inlay.spec.TapAction
import io.github.stivengjekaj.inlay.spec.TapLayer
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class ShapeRenderTest {
    private val renderer = WidgetRenderer(FontProvider { Typeface.DEFAULT })
    private val amber = ArgbColor(0xFFF4B23E.toInt())
    private val ink = ArgbColor(0xFF15171C.toInt())
    private val paper = ArgbColor(0xFFEEEAE0.toInt())

    private fun spec(vararg layers: Layer) = WidgetSpec(id = "t", name = "t", designWidth = 100f, designHeight = 100f, layers = layers.toList())

    private fun assertAllTransparent(spec: WidgetSpec) {
        val bmp = renderer.render(spec, 50, 50)
        for (y in 0 until bmp.height) for (x in 0 until bmp.width) assertEquals(0, bmp.getPixel(x, y))
    }

    @Test
    fun roundedRectWithStroke() {
        val s = spec(RectLayer("r", Frame(10f, 10f, 80f, 60f), fill = Fill.Solid(amber), stroke = Stroke(4f, ink), cornerRadius = 12f))
        Golden.assertMatches(renderer.render(s, 200, 200), "rounded_rect_stroke")
    }

    @Test
    fun ellipseWithLinearGradient() {
        val s = spec(EllipseLayer("e", Frame(10f, 20f, 80f, 60f), fill = Fill.Linear(45f, listOf(Stop(0f, amber), Stop(1f, ink)))))
        Golden.assertMatches(renderer.render(s, 200, 200), "ellipse_linear_45")
    }

    @Test
    fun rotatedGroupWithOpacity() {
        val s = spec(
            RectLayer("bg", Frame(0f, 0f, 100f, 100f), fill = Fill.Solid(paper)),
            GroupLayer(
                "g",
                Frame(20f, 20f, 60f, 60f, rotation = 30f),
                opacity = 0.5f,
                children = listOf(
                    RectLayer("a", Frame(0f, 0f, 30f, 60f), fill = Fill.Solid(amber)),
                    RectLayer("b", Frame(30f, 0f, 30f, 60f), fill = Fill.Solid(ink))
                )
            )
        )
        Golden.assertMatches(renderer.render(s, 200, 200), "group_rotated_half")
    }

    @Test
    fun nativeLayersDrawNothing() = assertAllTransparent(
        spec(
            ClockLayer("c", Frame(0f, 0f, 100f, 50f), format = "HH:mm", size = 20f, color = ink),
            TapLayer("t", Frame(0f, 0f, 100f, 100f), action = TapAction.OpenInlay)
        )
    )

    @Test
    fun hiddenLayerDrawsNothing() = assertAllTransparent(
        spec(RectLayer("r", Frame(0f, 0f, 100f, 100f), visible = false, fill = Fill.Solid(ink)))
    )

    @Test
    fun zeroSizeGivesOnePixel() {
        val bmp = renderer.render(spec(RectLayer("r", Frame(0f, 0f, 100f, 100f), fill = Fill.Solid(ink))), 0, 0)
        assertEquals(1, bmp.width)
        assertEquals(1, bmp.height)
    }

    @Test
    fun solidFillHasExactColor() {
        val bmp = renderer.render(spec(RectLayer("r", Frame(0f, 0f, 100f, 100f), fill = Fill.Solid(amber))), 20, 20)
        assertEquals(amber.argb, bmp.getPixel(10, 10))
    }

    @Test
    fun stretchBackground() {
        val s = spec(
            RectLayer("bg", Frame(0f, 0f, 100f, 100f), fill = Fill.Solid(ink), cornerRadius = 20f, resize = Resize.STRETCH),
            EllipseLayer("dot", Frame(25f, 25f, 50f, 50f), fill = Fill.Solid(amber))
        )
        Golden.assertMatches(renderer.render(s, 400, 200), "stretch_background")
    }

    @Test
    fun radialFill() {
        val s = spec(RectLayer("r", Frame(0f, 0f, 100f, 100f), fill = Fill.Radial(0.5f, 0.5f, 0.5f, listOf(Stop(0f, amber), Stop(1f, ink)))))
        Golden.assertMatches(renderer.render(s, 200, 200), "radial_fill")
    }

    @Test
    fun sweepFill() {
        val s =
            spec(EllipseLayer("e", Frame(0f, 0f, 100f, 100f), fill = Fill.Sweep(0.5f, 0.5f, -90f, listOf(Stop(0f, amber), Stop(0.5f, paper), Stop(1f, amber)))))
        Golden.assertMatches(renderer.render(s, 200, 200), "sweep_fill")
    }

    @Test
    fun radialWithOneStop() {
        val bmp = renderer.render(spec(RectLayer("r", Frame(0f, 0f, 100f, 100f), fill = Fill.Radial(stops = listOf(Stop(0f, amber))))), 20, 20)
        assertEquals(amber.argb, bmp.getPixel(10, 10))
        assertEquals(amber.argb, bmp.getPixel(1, 1))
    }

    @Test
    fun pathStarStroke() {
        val star = "M50,5 L61,38 L95,38 L67,59 L78,92 L50,72 L22,92 L33,59 L5,38 L39,38 Z"
        val s = spec(PathLayer("star", Frame(10f, 10f, 80f, 80f), data = star, fill = Fill.Solid(amber), stroke = Stroke(3f, ink)))
        Golden.assertMatches(renderer.render(s, 200, 200), "path_star_stroke")
    }

    @Test
    fun badPathDataDrawsNothing() = assertAllTransparent(spec(PathLayer("bad", Frame(0f, 0f, 100f, 100f), data = "M 10 Q", fill = Fill.Solid(ink))))

    @Test
    fun shadowCard() {
        val s = spec(
            RectLayer("bg", Frame(0f, 0f, 100f, 100f), fill = Fill.Solid(paper)),
            RectLayer(
                "card",
                Frame(20f, 20f, 60f, 50f),
                fill = Fill.Solid(amber),
                cornerRadius = 10f,
                shadow = Shadow(ArgbColor(0x80000000.toInt()), 0f, 6f, 8f)
            )
        )
        Golden.assertMatches(renderer.render(s, 200, 200), "shadow_card")
    }

    @Test
    fun blendMultiply() {
        val s = spec(
            RectLayer("bg", Frame(0f, 0f, 100f, 100f), fill = Fill.Solid(amber)),
            EllipseLayer("dot", Frame(25f, 25f, 50f, 50f), fill = Fill.Solid(ArgbColor(0xFF6FC3B2.toInt())), blend = Blend.MULTIPLY)
        )
        val bmp = renderer.render(s, 200, 200)
        Golden.assertMatches(bmp, "blend_multiply")
        val c = bmp.getPixel(100, 100)
        assertTrue("multiply darkens", android.graphics.Color.red(c) < 0x6F && android.graphics.Color.green(c) < 0xB2)
    }

    @Test
    fun filterGray() {
        val s = spec(RectLayer("r", Frame(0f, 0f, 100f, 100f), fill = Fill.Solid(amber), filter = Filter(saturation = 0f)))
        val c = renderer.render(s, 20, 20).getPixel(10, 10)
        assertEquals(android.graphics.Color.red(c).toDouble(), android.graphics.Color.green(c).toDouble(), 2.0)
        assertEquals(android.graphics.Color.green(c).toDouble(), android.graphics.Color.blue(c).toDouble(), 2.0)
        Golden.assertMatches(renderer.render(s, 200, 200), "filter_gray")
    }

    @Test
    fun filterIdentityIsUnchanged() {
        val plain = renderer.render(spec(RectLayer("r", Frame(10f, 10f, 80f, 80f), fill = Fill.Solid(amber), cornerRadius = 12f)), 100, 100)
        val filtered = renderer.render(
            spec(RectLayer("r", Frame(10f, 10f, 80f, 80f), fill = Fill.Solid(amber), cornerRadius = 12f, filter = Filter())),
            100,
            100
        )
        Golden.assertSimilar(plain, filtered, "identity filter")
    }

    @Test
    fun layerBlur() {
        val s = spec(
            RectLayer("bg", Frame(0f, 0f, 100f, 100f), fill = Fill.Solid(paper)),
            EllipseLayer("dot", Frame(25f, 25f, 50f, 50f), fill = Fill.Solid(amber), blur = 6f)
        )
        Golden.assertMatches(renderer.render(s, 200, 200), "layer_blur")
    }

    @Test
    fun backdropBlur() {
        val stripes = (0 until 10).map { i -> RectLayer("s$i", Frame(i * 10f, 0f, 5f, 100f), fill = Fill.Solid(if (i % 2 == 0) amber else ink)) }
        val glass = RectLayer("glass", Frame(15f, 30f, 70f, 40f), fill = Fill.Solid(ArgbColor(0x66EEEAE0)), cornerRadius = 12f, backdropBlur = 6f)
        Golden.assertMatches(renderer.render(spec(*(stripes + glass).toTypedArray()), 200, 200), "backdrop_blur")
    }

    private val checker by lazy {
        androidx.core.graphics.createBitmap(4, 2).apply {
            setPixel(0, 0, 0xFFF4B23E.toInt())
            setPixel(1, 0, 0xFFF4B23E.toInt())
            setPixel(2, 0, 0xFF6FC3B2.toInt())
            setPixel(3, 0, 0xFF6FC3B2.toInt())
            setPixel(0, 1, 0xFF15171C.toInt())
            setPixel(1, 1, 0xFF15171C.toInt())
            setPixel(2, 1, 0xFFEEEAE0.toInt())
            setPixel(3, 1, 0xFFEEEAE0.toInt())
        }
    }

    @Test
    fun imageCoverRounded() {
        val r = WidgetRenderer({ android.graphics.Typeface.DEFAULT }, { if (it == "pic") checker else null })
        val s = spec(ImageLayer("img", Frame(10f, 10f, 80f, 80f), asset = "pic", fit = Fit.COVER, cornerRadius = 16f))
        Golden.assertMatches(r.render(s, 200, 200), "image_cover_rounded")
    }

    @Test
    fun missingImageDrawsNothing() = assertAllTransparent(spec(ImageLayer("img", Frame(0f, 0f, 100f, 100f), asset = "gone")))
}
