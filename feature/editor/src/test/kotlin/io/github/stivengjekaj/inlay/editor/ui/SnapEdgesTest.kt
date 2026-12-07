package io.github.stivengjekaj.inlay.editor.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SnapEdgesTest {
    @Test
    fun centerSnapsToTheMiddleLine() = assertEquals(40f to 50f, snapEdges(start = 41f, size = 20f, lines = listOf(0f, 50f, 100f)))

    @Test
    fun endSnapsToTheEdge() = assertEquals(80f to 100f, snapEdges(start = 78.5f, size = 20f, lines = listOf(100f)))

    @Test
    fun farFromLinesRoundsToTheGrid() {
        val (start, line) = snapEdges(start = 23.7f, size = 10f, lines = listOf(80f))
        assertEquals(24f, start)
        assertNull(line)
    }
}
