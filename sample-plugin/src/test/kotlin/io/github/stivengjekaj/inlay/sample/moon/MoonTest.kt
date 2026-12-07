// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.stivengjekaj.inlay.sample.moon

import org.junit.Assert.assertEquals
import org.junit.Test

class MoonTest {
    // 2000-01-06 18:14 UTC: a known new moon.
    private val newMoon = 947_182_440_000L

    @Test
    fun newMoonOn2000Jan6() {
        val m = moonAt(newMoon)
        assertEquals("New moon", m.phase)
        assertEquals(0.0, m.illumination, 0.001)
        assertEquals(0.0, m.ageDays, 0.01)
    }

    @Test
    fun fullMoonHalfCycleLater() {
        val m = moonAt(newMoon + (SYNODIC_DAYS / 2 * DAY_MILLIS).toLong())
        assertEquals("Full moon", m.phase)
        assertEquals(1.0, m.illumination, 0.001)
    }

    @Test
    fun firstQuarterIsHalfLit() {
        val m = moonAt(newMoon + (SYNODIC_DAYS / 4 * DAY_MILLIS).toLong())
        assertEquals("First quarter", m.phase)
        assertEquals(0.5, m.illumination, 0.001)
    }

    @Test
    fun beforeTheReferenceStillWorks() {
        val m = moonAt(newMoon - (SYNODIC_DAYS / 2 * DAY_MILLIS).toLong())
        assertEquals("Full moon", m.phase)
    }
}
