package io.github.stivengjekaj.inlay.editor

import io.github.stivengjekaj.inlay.spec.ArgbColor
import io.github.stivengjekaj.inlay.spec.Blend
import io.github.stivengjekaj.inlay.spec.ClockLayer
import io.github.stivengjekaj.inlay.spec.EllipseLayer
import io.github.stivengjekaj.inlay.spec.Fill
import io.github.stivengjekaj.inlay.spec.Filter
import io.github.stivengjekaj.inlay.spec.Frame
import io.github.stivengjekaj.inlay.spec.GroupLayer
import io.github.stivengjekaj.inlay.spec.ImageLayer
import io.github.stivengjekaj.inlay.spec.Layer
import io.github.stivengjekaj.inlay.spec.ListLayer
import io.github.stivengjekaj.inlay.spec.PathLayer
import io.github.stivengjekaj.inlay.spec.RectLayer
import io.github.stivengjekaj.inlay.spec.Resize
import io.github.stivengjekaj.inlay.spec.Shadow
import io.github.stivengjekaj.inlay.spec.TapAction
import io.github.stivengjekaj.inlay.spec.TapLayer
import io.github.stivengjekaj.inlay.spec.TextAlign
import io.github.stivengjekaj.inlay.spec.TextLayer
import io.github.stivengjekaj.inlay.spec.WidgetSpec

/** The kinds of layer that the add menu offers. */
enum class LayerKind { RECT, ELLIPSE, TEXT, CLOCK, TAP, PATH, LIST }

/** The colors of new layers. They match the logo of Inlay. */
object EditorColors {
    val ink = ArgbColor(0xFF15171C.toInt())
    val paper = ArgbColor(0xFFEEEAE0.toInt())
    val amber = ArgbColor(0xFFF4B23E.toInt())
    val teal = ArgbColor(0xFF6FC3B2.toInt())
    val muted = ArgbColor(0xFF9A9CA3.toInt())

    /** The card of a new widget. It is lighter than the app background, so that the card shows in the editor. */
    val slate = ArgbColor(0xFF2A2E37.toInt())
}

object LayerFactory {
    /** A new layer at the center of the design, at half the design width. */
    fun create(kind: LayerKind, id: String, designWidth: Float, designHeight: Float): Layer {
        val w = designWidth / 2f
        val h = when (kind) {
            LayerKind.TEXT, LayerKind.CLOCK -> minOf(designHeight / 2f, 32f)
            LayerKind.TAP, LayerKind.LIST -> designHeight
            else -> minOf(designHeight / 2f, w)
        }
        val frame = if (kind == LayerKind.TAP || kind == LayerKind.LIST) {
            Frame(0f, 0f, designWidth, designHeight)
        } else {
            Frame((designWidth - w) / 2f, (designHeight - h) / 2f, w, h)
        }
        return when (kind) {
            LayerKind.RECT -> RectLayer(id, frame, fill = Fill.Solid(EditorColors.amber), cornerRadius = 12f)

            LayerKind.ELLIPSE -> EllipseLayer(id, frame, fill = Fill.Solid(EditorColors.teal))

            LayerKind.TEXT -> TextLayer(id, frame, text = "Text", size = 20f, color = EditorColors.paper, align = TextAlign.CENTER)

            LayerKind.CLOCK -> ClockLayer(id, frame, format = "HH:mm", size = 24f, color = EditorColors.paper, align = TextAlign.CENTER)

            LayerKind.TAP -> TapLayer(id, frame, action = TapAction.OpenInlay)

            LayerKind.LIST -> ListLayer(id, frame, source = "calendar.events", rowHeight = 36f, row = ListPresets.rows("agenda", frame.width, 36f))

            LayerKind.PATH -> PathLayer(
                id,
                frame.copy(height = frame.width.coerceAtMost(designHeight)),
                data = PathPresets.all.first().second,
                fill = Fill.Solid(EditorColors.amber)
            )
        }
    }

    /** A new widget: a card that stretches, with a centered text. A person changes it from there. */
    fun newWidget(id: String): WidgetSpec = WidgetSpec(
        id = id,
        name = "My widget",
        designWidth = 250f,
        designHeight = 110f,
        layers = listOf(
            RectLayer("card", Frame(0f, 0f, 250f, 110f), fill = Fill.Solid(EditorColors.slate), cornerRadius = 24f, resize = Resize.STRETCH),
            TextLayer("text", Frame(20f, 35f, 210f, 40f), text = "Hello", size = 28f, color = EditorColors.paper, align = TextAlign.CENTER)
        )
    )
}

/** [base], or [base]-2, [base]-3, and so on: the first one that is not taken. */
fun uniqueId(base: String, taken: Set<String>): String {
    if (base !in taken) return base
    var n = 2
    while ("$base-$n" in taken) n++
    return "$base-$n"
}

fun Layer.withFrame(frame: Frame): Layer = when (this) {
    is RectLayer -> copy(frame = frame)
    is EllipseLayer -> copy(frame = frame)
    is TextLayer -> copy(frame = frame)
    is GroupLayer -> copy(frame = frame)
    is ClockLayer -> copy(frame = frame)
    is TapLayer -> copy(frame = frame)
    is PathLayer -> copy(frame = frame)
    is ImageLayer -> copy(frame = frame)
    is ListLayer -> copy(frame = frame)
}

fun Layer.withId(id: String): Layer = when (this) {
    is RectLayer -> copy(id = id)
    is EllipseLayer -> copy(id = id)
    is TextLayer -> copy(id = id)
    is GroupLayer -> copy(id = id)
    is ClockLayer -> copy(id = id)
    is TapLayer -> copy(id = id)
    is PathLayer -> copy(id = id)
    is ImageLayer -> copy(id = id)
    is ListLayer -> copy(id = id)
}

fun Layer.withVisible(visible: Boolean): Layer = when (this) {
    is RectLayer -> copy(visible = visible)
    is EllipseLayer -> copy(visible = visible)
    is TextLayer -> copy(visible = visible)
    is GroupLayer -> copy(visible = visible)
    is ClockLayer -> copy(visible = visible)
    is TapLayer -> copy(visible = visible)
    is PathLayer -> copy(visible = visible)
    is ImageLayer -> copy(visible = visible)
    is ListLayer -> copy(visible = visible)
}

fun Layer.withBindings(bindings: Map<String, String>): Layer = when (this) {
    is RectLayer -> copy(bindings = bindings)
    is EllipseLayer -> copy(bindings = bindings)
    is TextLayer -> copy(bindings = bindings)
    is GroupLayer -> copy(bindings = bindings)
    is ClockLayer -> copy(bindings = bindings)
    is TapLayer -> copy(bindings = bindings)
    is PathLayer -> copy(bindings = bindings)
    is ImageLayer -> copy(bindings = bindings)
    is ListLayer -> copy(bindings = bindings)
}

fun Layer.withOpacity(opacity: Float): Layer = when (this) {
    is RectLayer -> copy(opacity = opacity)
    is EllipseLayer -> copy(opacity = opacity)
    is TextLayer -> copy(opacity = opacity)
    is GroupLayer -> copy(opacity = opacity)
    is ClockLayer -> copy(opacity = opacity)
    is TapLayer -> copy(opacity = opacity)
    is PathLayer -> copy(opacity = opacity)
    is ImageLayer -> copy(opacity = opacity)
    is ListLayer -> copy(opacity = opacity)
}

fun Layer.withResize(resize: Resize): Layer = when (this) {
    is RectLayer -> copy(resize = resize)
    is EllipseLayer -> copy(resize = resize)
    is TextLayer -> copy(resize = resize)
    is GroupLayer -> copy(resize = resize)
    is ClockLayer -> copy(resize = resize)
    is TapLayer -> copy(resize = resize)
    is PathLayer -> copy(resize = resize)
    is ImageLayer -> copy(resize = resize)
    is ListLayer -> copy(resize = resize)
}

/** A short name for the layers list. */
val Layer.kindName: String
    get() = when (this) {
        is RectLayer -> "Rectangle"
        is EllipseLayer -> "Ellipse"
        is TextLayer -> "Text"
        is GroupLayer -> "Group"
        is ClockLayer -> "Clock"
        is TapLayer -> "Tap area"
        is PathLayer -> "Path"
        is ImageLayer -> "Picture"
        is ListLayer -> "List"
    }

/** The effects of a layer kind that has them. Other kinds give the defaults. */
data class LayerEffects(
    val shadow: Shadow?,
    val blend: Blend,
    val filter: Filter?,
    val blur: Float,
    val backdropBlur: Float,
    val canBlur: Boolean,
    val canShadow: Boolean
)

val Layer.effects: LayerEffects?
    get() = when (this) {
        is RectLayer -> LayerEffects(shadow, blend, filter, blur, backdropBlur, canBlur = true, canShadow = true)
        is EllipseLayer -> LayerEffects(shadow, blend, filter, blur, backdropBlur, canBlur = true, canShadow = true)
        is PathLayer -> LayerEffects(shadow, blend, filter, blur, backdropBlur, canBlur = true, canShadow = true)
        is ImageLayer -> LayerEffects(shadow, blend, filter, blur, backdropBlur, canBlur = true, canShadow = true)
        is TextLayer -> LayerEffects(shadow, blend, filter, 0f, 0f, canBlur = false, canShadow = true)
        is GroupLayer -> LayerEffects(null, blend, filter, 0f, 0f, canBlur = false, canShadow = false)
        else -> null
    }

fun Layer.withEffects(e: LayerEffects): Layer = when (this) {
    is RectLayer -> copy(shadow = e.shadow, blend = e.blend, filter = e.filter, blur = e.blur, backdropBlur = e.backdropBlur)
    is EllipseLayer -> copy(shadow = e.shadow, blend = e.blend, filter = e.filter, blur = e.blur, backdropBlur = e.backdropBlur)
    is PathLayer -> copy(shadow = e.shadow, blend = e.blend, filter = e.filter, blur = e.blur, backdropBlur = e.backdropBlur)
    is ImageLayer -> copy(shadow = e.shadow, blend = e.blend, filter = e.filter, blur = e.blur, backdropBlur = e.backdropBlur)
    is TextLayer -> copy(shadow = e.shadow, blend = e.blend, filter = e.filter)
    is GroupLayer -> copy(blend = e.blend, filter = e.filter)
    else -> this
}
