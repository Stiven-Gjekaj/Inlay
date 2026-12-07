package io.github.stivengjekaj.inlay.render

import io.github.stivengjekaj.inlay.spec.ArgbColor
import kotlin.math.pow

/** The WCAG 2 contrast ratio of two opaque colors, from 1 to 21. The alpha of the colors is ignored. */
fun contrastRatio(a: ArgbColor, b: ArgbColor): Double {
    val la = luminance(a)
    val lb = luminance(b)
    return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
}

/** The ratio that WCAG AA asks for: 3 for large text (24 units or more), else 4.5. */
fun minimumRatio(textSize: Float): Double = if (textSize >= LARGE_TEXT) 3.0 else 4.5

private const val LARGE_TEXT = 24f

private fun luminance(c: ArgbColor): Double {
    fun channel(v: Int): Double {
        val s = v / 255.0
        return if (s <= 0.04045) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * channel((c.argb shr 16) and 0xFF) + 0.7152 * channel((c.argb shr 8) and 0xFF) + 0.0722 * channel(c.argb and 0xFF)
}
