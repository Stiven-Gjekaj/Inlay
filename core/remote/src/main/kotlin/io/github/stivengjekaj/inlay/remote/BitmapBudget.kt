package io.github.stivengjekaj.inlay.remote

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sqrt

/** The size of one widget bitmap in pixels. */
data class BitmapSize(val widthPx: Int, val heightPx: Int) {
    val bytes: Long get() = widthPx.toLong() * heightPx * BYTES_PER_PIXEL

    companion object {
        const val BYTES_PER_PIXEL = 4
    }
}

/** Keeps the bitmaps of one widget update under the memory limit of RemoteViews. */
object BitmapBudget {
    /** Android refuses RemoteViews whose bitmaps use more than 1.5 times the bytes of one screen. */
    fun limitBytes(screenWidthPx: Int, screenHeightPx: Int): Long =
        screenWidthPx.toLong() * screenHeightPx * BitmapSize.BYTES_PER_PIXEL * 3 / 2

    /**
     * The sizes to render, from largest to smallest, while their sum fits in [limitBytes]. When the largest size
     * alone does not fit, it is the only size, scaled down by the same factor on both axes until it fits.
     * [extraBytes] are the other bitmaps of one size, such as the rows of its lists.
     */
    fun fit(sizes: List<BitmapSize>, limitBytes: Long, extraBytes: (BitmapSize) -> Long = { 0L }): List<BitmapSize> {
        val clean = sizes.map { BitmapSize(max(1, it.widthPx), max(1, it.heightPx)) }.distinct().sortedByDescending { it.bytes }
        if (clean.isEmpty()) return emptyList()
        val kept = mutableListOf<BitmapSize>()
        var used = 0L
        for (size in clean) {
            val cost = size.bytes + extraBytes(size)
            if (used + cost <= limitBytes) {
                kept += size
                used += cost
            }
        }
        return kept.ifEmpty { listOf(scaleDown(clean.first(), limitBytes)) }
    }

    private fun scaleDown(size: BitmapSize, limitBytes: Long): BitmapSize {
        val factor = sqrt(limitBytes.toDouble() / size.bytes)
        var w = max(1, floor(size.widthPx * factor).toInt())
        var h = max(1, floor(size.heightPx * factor).toInt())
        while (BitmapSize(w, h).bytes > limitBytes && (w > 1 || h > 1)) {
            w = max(1, w - 1)
            h = max(1, h - 1)
        }
        return BitmapSize(w, h)
    }
}
