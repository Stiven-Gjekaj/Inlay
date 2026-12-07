package io.github.stivengjekaj.inlay.remote

import android.app.PendingIntent
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.stivengjekaj.inlay.render.AssetFontProvider
import io.github.stivengjekaj.inlay.render.WidgetRenderer
import io.github.stivengjekaj.inlay.spec.ArgbColor
import io.github.stivengjekaj.inlay.spec.ClockLayer
import io.github.stivengjekaj.inlay.spec.Fill
import io.github.stivengjekaj.inlay.spec.Frame
import io.github.stivengjekaj.inlay.spec.Layer
import io.github.stivengjekaj.inlay.spec.RectLayer
import io.github.stivengjekaj.inlay.spec.TapAction
import io.github.stivengjekaj.inlay.spec.TapLayer
import io.github.stivengjekaj.inlay.spec.TextAlign
import io.github.stivengjekaj.inlay.spec.TextLayer
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RemoteBuilderTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val renderer = WidgetRenderer(AssetFontProvider(context))
    private val builder = RemoteBuilder(context, renderer) {
        PendingIntent.getActivity(context, 0, Intent(Intent.ACTION_MAIN), PendingIntent.FLAG_IMMUTABLE)
    }
    private val ink = ArgbColor(0xFF15171C.toInt())
    private val amber = ArgbColor(0xFFF4B23E.toInt())

    private fun spec(vararg layers: Layer) = WidgetSpec(id = "t", name = "t", designWidth = 200f, designHeight = 100f, layers = layers.toList())

    private fun applyAt(spec: WidgetSpec, w: Int, h: Int): FrameLayout {
        val host = FrameLayout(context)
        val view = builder.buildOne(spec, BitmapSize(w, h)).apply(context, host)
        host.addView(view, ViewGroup.LayoutParams(w, h))
        host.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        host.layout(0, 0, w, h)
        return host
    }

    private fun find(root: View, predicate: (View) -> Boolean): View? {
        if (predicate(root)) return root
        if (root is ViewGroup) for (i in 0 until root.childCount) find(root.getChildAt(i), predicate)?.let { return it }
        return null
    }

    @Test
    fun appliedRemoteViewsMatchesRenderer() {
        val s = spec(
            RectLayer("bg", Frame(0f, 0f, 200f, 100f), fill = Fill.Solid(amber), cornerRadius = 20f),
            TextLayer("t", Frame(20f, 20f, 160f, 40f), text = "Inlay", size = 28f, color = ink),
            TapLayer("tap", Frame(0f, 0f, 200f, 100f), action = TapAction.OpenInlay)
        )
        val host = applyAt(s, 600, 300)
        val shown = Bitmap.createBitmap(600, 300, Bitmap.Config.ARGB_8888)
        host.draw(Canvas(shown))
        val expected = renderer.render(s, 600, 300)
        var differ = 0
        for (y in 0 until 300) for (x in 0 until 600) if (!close(expected.getPixel(x, y), shown.getPixel(x, y))) differ++
        assertTrue("$differ pixels differ", differ <= 600 * 300 / 200)
    }

    @Test
    fun clockSitsAtItsSlot() {
        val s = spec(ClockLayer("c", Frame(10f, 10f, 50f, 25f), format = "HH:mm", size = 12f, color = ink))
        val host = applyAt(s, 1000, 400)
        val clock = find(host) { it is TextClock } as TextClock
        assertEquals(140, clock.left)
        assertEquals(40, clock.top)
        assertEquals(200, clock.width)
        assertEquals(100, clock.height)
        assertEquals("HH:mm", clock.format24Hour.toString())
    }

    @Test
    fun clockCenterAlignSetsGravity() {
        val s = spec(ClockLayer("c", Frame(10f, 10f, 50f, 25f), format = "HH:mm", size = 12f, color = ink, align = TextAlign.CENTER))
        val clock = find(applyAt(s, 1000, 400)) { it is TextClock } as TextClock
        assertEquals(Gravity.CENTER, clock.gravity and Gravity.CENTER)
    }

    @Test
    fun tapHasClickIntent() {
        val s = spec(TapLayer("t", Frame(0f, 0f, 100f, 50f), action = TapAction.OpenInlay))
        val host = applyAt(s, 400, 200)
        val tap = find(host) { it.id == R.id.inlay_tap }!!
        assertTrue(tap.hasOnClickListeners())
    }

    private fun close(a: Int, b: Int): Boolean = intArrayOf(0, 8, 16, 24).all { abs((a ushr it and 0xFF) - (b ushr it and 0xFF)) <= 2 }
}
