package io.github.stivengjekaj.inlay.spec

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/** A color as one ARGB integer. JSON writes it as "#AARRGGBB". "#RRGGBB" is opaque. */
@Serializable(with = ArgbColorSerializer::class)
@JvmInline
value class ArgbColor(val argb: Int) {
    override fun toString(): String = "#%08X".format(argb)

    companion object {
        fun parse(text: String): ArgbColor {
            if (!text.startsWith("#")) throw SpecException("A color must start with '#': \"$text\".")
            val hex = text.substring(1)
            if (hex.length != 6 && hex.length != 8) throw SpecException("A color has 6 or 8 hex digits: \"$text\".")
            val value = hex.toLongOrNull(16) ?: throw SpecException("A color has hex digits only: \"$text\".")
            val argb = if (hex.length == 6) value or 0xFF000000L else value
            return ArgbColor(argb.toInt())
        }
    }
}

object ArgbColorSerializer : KSerializer<ArgbColor> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("ArgbColor", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: ArgbColor) = encoder.encodeString(value.toString())

    override fun deserialize(decoder: Decoder): ArgbColor = ArgbColor.parse(decoder.decodeString())
}
