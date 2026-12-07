package io.github.stivengjekaj.inlay.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BitmapBudgetTest {
    private val limit = BitmapBudget.limitBytes(1080, 2400)

    private fun bytes(s: BitmapSize) = s.widthPx.toLong() * s.heightPx * 4

    @Test
    fun limitIsScreenTimesSix() = assertEquals(1080L * 2400 * 4 * 3 / 2, limit)

    @Test
    fun twoSizesThatFitAreKept() {
        val sizes = listOf(BitmapSize(1000, 400), BitmapSize(400, 1000))
        assertEquals(sizes.toSet(), BitmapBudget.fit(sizes, limit).toSet())
    }

    @Test
    fun overflowDropsSmallest() {
        val big = BitmapSize(1080, 1500)
        val mid = BitmapSize(1080, 1400)
        val small = BitmapSize(1000, 1000)
        val kept = BitmapBudget.fit(listOf(small, big, mid), limit)
        assertEquals(setOf(big, mid), kept.toSet())
        assertTrue(kept.sumOf { bytes(it) } <= limit)
    }

    @Test
    fun giantSizeIsScaledDown() {
        val kept = BitmapBudget.fit(listOf(BitmapSize(4000, 4000)), limit)
        assertEquals(1, kept.size)
        val s = kept.single()
        assertTrue(bytes(s) <= limit)
        assertEquals(1.0, s.widthPx.toDouble() / s.heightPx, 0.01)
    }

    @Test
    fun emptyAndZeroSizes() {
        assertEquals(emptyList<BitmapSize>(), BitmapBudget.fit(emptyList(), limit))
        assertEquals(listOf(BitmapSize(1, 1)), BitmapBudget.fit(listOf(BitmapSize(0, -5)), limit))
    }

    @Test
    fun extraBytesCount() {
        val a = BitmapSize(1000, 1000)
        val b = BitmapSize(900, 900)
        // Without extra bytes both fit. The rows of each size make the smaller one too much.
        assertEquals(setOf(a, b), BitmapBudget.fit(listOf(a, b), limit).toSet())
        assertEquals(listOf(a), BitmapBudget.fit(listOf(a, b), limit) { it.bytes * 2 })
    }
}
