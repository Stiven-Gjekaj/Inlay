package io.github.stivengjekaj.inlay.sources.plugin

import org.junit.Assert.assertEquals
import org.junit.Test

class RateLimiterTest {
    @Test
    fun burstGivesTwoUpdates() {
        var now = 1_000_000L
        val limiter = RateLimiter(30_000) { now }
        val decisions = (0 until 100).map {
            now += 10
            limiter.offer("moon")
        }
        assertEquals(RateLimiter.Decision.Now, decisions.first())
        assertEquals(RateLimiter.Decision.Later(1_000_010L + 30_000), decisions[1])
        assertEquals(98, decisions.drop(2).count { it == RateLimiter.Decision.AlreadyWaiting })
    }

    @Test
    fun keysAreSeparate() {
        val limiter = RateLimiter(30_000) { 5L }
        assertEquals(RateLimiter.Decision.Now, limiter.offer("a"))
        assertEquals(RateLimiter.Decision.Now, limiter.offer("b"))
    }

    @Test
    fun afterTheIntervalItIsNowAgain() {
        var now = 0L
        val limiter = RateLimiter(30_000) { now }
        limiter.offer("a")
        now = 30_000
        assertEquals(RateLimiter.Decision.Now, limiter.offer("a"))
    }

    @Test
    fun aDoneWaitAllowsTheNextOne() {
        var now = 0L
        val limiter = RateLimiter(30_000) { now }
        limiter.offer("a")
        now = 10
        assertEquals(RateLimiter.Decision.Later(30_000), limiter.offer("a"))
        now = 30_000
        limiter.done("a")
        now = 30_005
        assertEquals(RateLimiter.Decision.Later(60_000), limiter.offer("a"))
    }

    @Test
    fun tryNowNeverBlocksTheKey() {
        var now = 0L
        val limiter = RateLimiter(30_000) { now }
        assertEquals(true, limiter.tryNow("wake"))
        now = 10
        assertEquals(false, limiter.tryNow("wake"))
        now = 30_000
        assertEquals(true, limiter.tryNow("wake"))
    }
}
