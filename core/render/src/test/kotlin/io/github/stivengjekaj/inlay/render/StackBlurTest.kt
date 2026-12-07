package io.github.stivengjekaj.inlay.render

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StackBlurTest {
    @Test
    fun flatImageStaysFlat() {
        val px = IntArray(20 * 10) { 0xFF336699.toInt() }
        StackBlur.blur(px, 20, 10, 4)
        px.forEach { assertEquals(0xFF336699.toInt(), it) }
    }

    @Test
    fun blockSpreads() {
        val w = 41
        val px = IntArray(w * w)
        for (y in 18..22) for (x in 18..22) px[y * w + x] = 0xFFFFFFFF.toInt()
        StackBlur.blur(px, w, w, 3)
        val center = px[20 * w + 20] ushr 24
        val near = px[20 * w + 25] ushr 24
        val far = px[20 * w + 40] ushr 24
        assertTrue("the center keeps the most: $center > $near", center > near)
        assertTrue("a near pixel gets some", near > 0)
        assertEquals(0, far)
    }

    @Test
    fun transparentEdgesDoNotDarken() {
        val px = IntArray(10 * 10) { i -> if (i % 10 < 5) 0xFFFFFFFF.toInt() else 0 }
        StackBlur.blur(px, 10, 10, 2)
        val c = px[5 * 10 + 5]
        assertTrue("half transparent", (c ushr 24) in 1..254)
        assertEquals("stays white where it shows", 0xFF, (c shr 16) and 0xFF)
    }

    @Test
    fun blurIsClampedAndFast() {
        val w = 1080
        val h = 500
        val a = IntArray(w * h) { i -> if ((i / 7) % 2 == 0) 0xFFF4B23E.toInt() else 0xFF15171C.toInt() }
        val b = a.copyOf()
        val start = System.nanoTime()
        StackBlur.blur(a, w, h, 500)
        val ms = (System.nanoTime() - start) / 1_000_000
        StackBlur.blur(b, w, h, StackBlur.MAX_RADIUS)
        assertArrayEquals(b, a)
        assertTrue("took $ms ms", ms < 200)
    }
}
