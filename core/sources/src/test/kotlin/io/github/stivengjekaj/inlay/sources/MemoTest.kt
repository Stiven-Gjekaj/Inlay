package io.github.stivengjekaj.inlay.sources

import org.junit.Assert.assertEquals
import org.junit.Test

class MemoTest {
    @Test
    fun memoKeepsAValueForItsTime() {
        var now = 0L
        var loads = 0
        val memo = Memo(60_000, { now }) { ++loads }
        assertEquals(1, memo.get())
        now = 59_999
        assertEquals(1, memo.get())
        now = 60_000
        assertEquals(2, memo.get())
        assertEquals(2, loads)
    }

    @Test
    fun clearLoadsAgain() {
        var loads = 0
        val memo = Memo(60_000, { 5L }) { ++loads }
        memo.get()
        memo.clear()
        assertEquals(2, memo.get())
    }
}
