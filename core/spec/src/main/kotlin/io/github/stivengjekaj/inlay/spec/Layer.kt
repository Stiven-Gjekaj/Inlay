package io.github.stivengjekaj.inlay.spec

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A rectangle in design units. [rotation] is in degrees, clockwise, around the center. */
@Serializable
data class Frame(val x: Float, val y: Float, val width: Float, val height: Float, val rotation: Float = 0f)

@Serializable
sealed interface Layer {
    val id: String
    val frame: Frame
    val opacity: Float
    val visible: Boolean

    /** Property name to expression. See Binder for the names. */
    val bindings: Map<String, String>

    /** How a top-level layer follows a widget whose aspect differs from the design. */
    val resize: Resize
}

@Serializable
enum class Resize {
    /** The layer scales with the design, which stays centered. */
    @SerialName("scale")
    SCALE,

    /** The layer grows with the extra space of the widget. Its stroke and text keep their size. */
    @SerialName("stretch")
    STRETCH
}

/** A native layer is a view on top of the bitmap. The renderer does not draw it. */
val Layer.isNative: Boolean get() = this is ClockLayer || this is TapLayer || this is ListLayer

@Serializable
@SerialName("rect")
data class RectLayer(
    override val id: String,
    override val frame: Frame,
    override val opacity: Float = 1f,
    override val visible: Boolean = true,
    override val bindings: Map<String, String> = emptyMap(),
    override val resize: Resize = Resize.SCALE,
    val fill: Fill? = null,
    val stroke: Stroke? = null,
    val cornerRadius: Float = 0f,
    val shadow: Shadow? = null,
    val blend: Blend = Blend.NORMAL,
    val filter: Filter? = null,
    /** A blur of the layer itself, in design units. */
    val blur: Float = 0f,
    /** A blur of the layers below, seen through the shape of this layer, in design units. */
    val backdropBlur: Float = 0f
) : Layer

@Serializable
@SerialName("ellipse")
data class EllipseLayer(
    override val id: String,
    override val frame: Frame,
    override val opacity: Float = 1f,
    override val visible: Boolean = true,
    override val bindings: Map<String, String> = emptyMap(),
    override val resize: Resize = Resize.SCALE,
    val fill: Fill? = null,
    val stroke: Stroke? = null,
    val shadow: Shadow? = null,
    val blend: Blend = Blend.NORMAL,
    val filter: Filter? = null,
    /** A blur of the layer itself, in design units. */
    val blur: Float = 0f,
    /** A blur of the layers below, seen through the shape of this layer, in design units. */
    val backdropBlur: Float = 0f
) : Layer

@Serializable
enum class TextAlign {
    @SerialName("start")
    START,

    @SerialName("center")
    CENTER,

    @SerialName("end")
    END
}

/** [size] is the text size in design units. */
@Serializable
@SerialName("text")
data class TextLayer(
    override val id: String,
    override val frame: Frame,
    override val opacity: Float = 1f,
    override val visible: Boolean = true,
    override val bindings: Map<String, String> = emptyMap(),
    override val resize: Resize = Resize.SCALE,
    val text: String,
    val size: Float,
    val color: ArgbColor,
    val align: TextAlign = TextAlign.START,
    val font: String = "inter",
    val shadow: Shadow? = null,
    val blend: Blend = Blend.NORMAL,
    val filter: Filter? = null
) : Layer

/**
 * A free shape from SVG path data. The data is in a view box of [viewWidth] by [viewHeight], and the renderer
 * scales the view box to the frame.
 */
@Serializable
@SerialName("path")
data class PathLayer(
    override val id: String,
    override val frame: Frame,
    override val opacity: Float = 1f,
    override val visible: Boolean = true,
    override val bindings: Map<String, String> = emptyMap(),
    override val resize: Resize = Resize.SCALE,
    val data: String,
    val viewWidth: Float = 100f,
    val viewHeight: Float = 100f,
    val fill: Fill? = null,
    val stroke: Stroke? = null,
    val shadow: Shadow? = null,
    val blend: Blend = Blend.NORMAL,
    val filter: Filter? = null,
    /** A blur of the layer itself, in design units. */
    val blur: Float = 0f,
    /** A blur of the layers below, seen through the shape of this layer, in design units. */
    val backdropBlur: Float = 0f
) : Layer

/** How a picture fills its frame. */
@Serializable
enum class Fit {
    /** The picture covers the frame, and the parts outside the frame do not show. */
    @SerialName("cover")
    COVER,

    /** The whole picture shows inside the frame. */
    @SerialName("contain")
    CONTAIN,

    /** The picture takes the size of the frame, and can lose its aspect. */
    @SerialName("fill")
    FILL
}

/** A picture from the app storage. [asset] is the id that the import gave, or [MEDIA_ART] for the album art of now playing. */
@Serializable
@SerialName("image")
data class ImageLayer(
    override val id: String,
    override val frame: Frame,
    override val opacity: Float = 1f,
    override val visible: Boolean = true,
    override val bindings: Map<String, String> = emptyMap(),
    override val resize: Resize = Resize.SCALE,
    val asset: String,
    val fit: Fit = Fit.COVER,
    val cornerRadius: Float = 0f,
    val shadow: Shadow? = null,
    val blend: Blend = Blend.NORMAL,
    val filter: Filter? = null,
    val blur: Float = 0f,
    val backdropBlur: Float = 0f
) : Layer {
    companion object {
        /** The asset of the album art of now playing. No file holds it, so a widget with only this picture can go as a text. */
        const val MEDIA_ART = "media:art"
    }
}

/** The frames of the children are relative to the frame of the group. */
@Serializable
@SerialName("group")
data class GroupLayer(
    override val id: String,
    override val frame: Frame,
    override val opacity: Float = 1f,
    override val visible: Boolean = true,
    override val bindings: Map<String, String> = emptyMap(),
    override val resize: Resize = Resize.SCALE,
    val children: List<Layer> = emptyList(),
    val shadow: Shadow? = null,
    val blend: Blend = Blend.NORMAL,
    val filter: Filter? = null,
    /** With a mask, the first child is the mask: the group shows the other children only where the mask is opaque. */
    val mask: Boolean = false
) : Layer

/** A native clock text. [format] uses the patterns of android.text.format.DateFormat. */
@Serializable
@SerialName("clock")
data class ClockLayer(
    override val id: String,
    override val frame: Frame,
    override val opacity: Float = 1f,
    override val visible: Boolean = true,
    override val bindings: Map<String, String> = emptyMap(),
    override val resize: Resize = Resize.SCALE,
    val format: String,
    val size: Float,
    val color: ArgbColor,
    val align: TextAlign = TextAlign.START
) : Layer

/**
 * A native list that scrolls. It shows one row for each item of [source], at most [MAX_ROWS]. A source gives
 * <source>.count and, for each item, <source>.<index>.<key>. The [row] layers read the keys of their item as
 * item.<key>, and all other names as usual. Their frames are relative to the row, which is as wide as the list and
 * [rowHeight] high.
 */
@Serializable
@SerialName("list")
data class ListLayer(
    override val id: String,
    override val frame: Frame,
    override val opacity: Float = 1f,
    override val visible: Boolean = true,
    override val bindings: Map<String, String> = emptyMap(),
    override val resize: Resize = Resize.SCALE,
    val source: String,
    val rowHeight: Float = 40f,
    val row: List<Layer> = emptyList(),
    /** A line of one design unit at the bottom of each row except the last. */
    val divider: ArgbColor? = null
) : Layer {
    companion object {
        const val MAX_ROWS = 20
    }
}

/** A native area that does [action] when the person taps it. */
@Serializable
@SerialName("tap")
data class TapLayer(
    override val id: String,
    override val frame: Frame,
    override val opacity: Float = 1f,
    override val visible: Boolean = true,
    override val bindings: Map<String, String> = emptyMap(),
    override val resize: Resize = Resize.SCALE,
    val action: TapAction
) : Layer

@Serializable
sealed interface TapAction {
    @Serializable
    @SerialName("open_inlay")
    data object OpenInlay : TapAction

    @Serializable
    @SerialName("open_app")
    data class OpenApp(val packageName: String) : TapAction

    /** Sends [command] to the app that plays media now. It needs notification access. */
    @Serializable
    @SerialName("media")
    data class Media(val command: String) : TapAction {
        companion object {
            const val PLAY_PAUSE = "play_pause"
            const val NEXT = "next"
            const val PREVIOUS = "previous"
            val ALL = listOf(PLAY_PAUSE, NEXT, PREVIOUS)
        }
    }
}
