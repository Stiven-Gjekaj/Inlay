package io.github.stivengjekaj.inlay.spec

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed interface Fill {
    @Serializable
    @SerialName("solid")
    data class Solid(val color: ArgbColor) : Fill

    /** [angle] is in degrees. 0 goes from left to right. A positive angle turns clockwise. */
    @Serializable
    @SerialName("linear")
    data class Linear(val angle: Float, val stops: List<Stop>) : Fill

    /** [cx] and [cy] are parts of the frame size. [radius] is a part of the longer side of the frame. */
    @Serializable
    @SerialName("radial")
    data class Radial(val cx: Float = 0.5f, val cy: Float = 0.5f, val radius: Float = 0.5f, val stops: List<Stop>) : Fill

    /** A gradient around a center. [angle] turns the start of the gradient clockwise, in degrees. */
    @Serializable
    @SerialName("sweep")
    data class Sweep(val cx: Float = 0.5f, val cy: Float = 0.5f, val angle: Float = 0f, val stops: List<Stop>) : Fill
}

/** [offset] is from 0 to 1 along the gradient. */
@Serializable
data class Stop(val offset: Float, val color: ArgbColor)

/** [width] is in design units. The stroke is centered on the edge of the shape. */
@Serializable
data class Stroke(val width: Float, val color: ArgbColor)
