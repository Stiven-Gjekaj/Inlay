package io.github.stivengjekaj.inlay.spec

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A drop shadow under the layer. [dx], [dy], and [blur] are in design units. */
@Serializable
data class Shadow(val color: ArgbColor, val dx: Float = 0f, val dy: Float = 4f, val blur: Float = 8f)

/** How a layer mixes with the layers below it. */
@Serializable
enum class Blend {
    @SerialName("normal")
    NORMAL,

    @SerialName("multiply")
    MULTIPLY,

    @SerialName("screen")
    SCREEN,

    @SerialName("overlay")
    OVERLAY,

    @SerialName("darken")
    DARKEN,

    @SerialName("lighten")
    LIGHTEN,

    @SerialName("add")
    ADD,

    @SerialName("difference")
    DIFFERENCE
}

/** A color filter. The defaults change nothing. [saturation] 0 is gray, [brightness] is from -1 to 1. */
@Serializable
data class Filter(val saturation: Float = 1f, val brightness: Float = 0f, val contrast: Float = 1f)
