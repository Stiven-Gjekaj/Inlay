package io.github.stivengjekaj.inlay.remote

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.test.core.app.ApplicationProvider
import io.github.stivengjekaj.inlay.render.AssetFontProvider
import io.github.stivengjekaj.inlay.render.WidgetRenderer
import io.github.stivengjekaj.inlay.render.placementFor
import io.github.stivengjekaj.inlay.spec.ArgbColor
import io.github.stivengjekaj.inlay.spec.ClockLayer
import io.github.stivengjekaj.inlay.spec.Frame
import io.github.stivengjekaj.inlay.spec.ListLayer
import io.github.stivengjekaj.inlay.spec.Resize
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class RemoteBuilderTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val white = ArgbColor(0xFFFFFFFF.toInt())
    private val builder = RemoteBuilder(context, WidgetRenderer(AssetFontProvider(context))) {
        PendingIntent.getActivity(context, 0, Intent(), PendingIntent.FLAG_IMMUTABLE)
    }

    private fun clockAt(x: Float) = WidgetSpec(
        id = "c",
        name = "c",
        designWidth = 200f,
        designHeight = 100f,
        layers = listOf(ClockLayer("clock", Frame(x, 10f, 80f, 30f), format = "HH:mm", size = 20f, color = white))
    )

    @Test
    fun anUpdateReplacesTheOldNativeViews() {
        val size = BitmapSize(400, 200)
        val parent = FrameLayout(context)
        val view = builder.buildOne(clockAt(10f), size).apply(context, parent)
        builder.buildOne(clockAt(100f), size).reapply(context, view)
        builder.buildOne(clockAt(60f), size).reapply(context, view)
        val natives = view.findViewById<ViewGroup>(R.id.inlay_natives)
        assertEquals(1, natives.childCount)
    }

    @Test
    fun rowHeightFollowsTheWidgetScale() {
        val list = ListLayer("l", Frame(0f, 0f, 100f, 100f), resize = Resize.STRETCH, source = "s", rowHeight = 20f)
        val spec = WidgetSpec(id = "w", name = "w", designWidth = 100f, designHeight = 100f, layers = listOf(list))
        // The widget is three times as wide as high: the scale is 2, and the stretched list is 600 px wide.
        val placement = placementFor(spec, 600, 200)
        val slot = nativeSlots(spec, placement).single()
        assertEquals(BitmapSize(600, 40), listRowSize(slot, list, placement))
        assertEquals(300f, listRowWidthUnits(slot, placement))
    }

    private fun listSpec(opacity: Float) = WidgetSpec(
        id = "l",
        name = "l",
        designWidth = 200f,
        designHeight = 100f,
        layers = listOf(ListLayer("list", Frame(0f, 0f, 200f, 100f), opacity = opacity, source = "s", rowHeight = 20f))
    )

    @Test
    fun aListKeepsItsOpacity() {
        val size = BitmapSize(400, 200)
        val view = builder.buildOne(listSpec(0.4f), size).apply(context, FrameLayout(context))
        assertEquals(0.4f, view.findViewById<android.view.View>(R.id.inlay_list_0).alpha, 0.001f)
        builder.buildOne(listSpec(1f), size).reapply(context, view)
        assertEquals(1f, view.findViewById<android.view.View>(R.id.inlay_list_0).alpha, 0.001f)
    }

    @Test
    fun aClockKeepsItsOpacity() {
        val spec = clockAt(10f).let { s -> s.copy(layers = s.layers.map { (it as ClockLayer).copy(opacity = 0.5f) }) }
        val view = builder.buildOne(spec, BitmapSize(400, 200)).apply(context, FrameLayout(context))
        val clock = view.findViewById<ViewGroup>(R.id.inlay_natives).getChildAt(0).let { it.findViewById<android.view.View>(R.id.inlay_clock) ?: it }
        assertEquals(0.5f, clock.alpha, 0.001f)
    }
}
