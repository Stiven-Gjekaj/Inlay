package io.github.stivengjekaj.inlay.render

import io.github.stivengjekaj.inlay.spec.ArgbColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrastTest {
    private fun c(argb: Long) = ArgbColor(argb.toInt())

    @Test
    fun blackOnWhiteIs21() = assertEquals(21.0, contrastRatio(c(0xFF000000), c(0xFFFFFFFF)), 0.01)

    @Test
    fun sameColorIs1() = assertEquals(1.0, contrastRatio(c(0xFF3A5BA0), c(0xFF3A5BA0)), 0.0001)

    @Test
    fun orderDoesNotMatter() = assertEquals(contrastRatio(c(0xFF000000), c(0xFF777777)), contrastRatio(c(0xFF777777), c(0xFF000000)), 0.0001)

    @Test
    fun amberOnInk() = assertTrue(contrastRatio(c(0xFFF4B23E), c(0xFF15171C)) > 7.0)

    @Test
    fun grayOnGrayIsLow() = assertTrue(contrastRatio(c(0xFF9A9CA3), c(0xFF8A8C93)) < 3.0)

    @Test
    fun minimumByTextSize() {
        assertEquals(4.5, minimumRatio(12f), 0.0)
        assertEquals(3.0, minimumRatio(24f), 0.0)
    }
}
