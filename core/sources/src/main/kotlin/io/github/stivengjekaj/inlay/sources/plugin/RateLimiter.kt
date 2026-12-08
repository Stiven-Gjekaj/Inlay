package io.github.stivengjekaj.inlay.sources.plugin

/**
 * Limits how often one key (a plugin) causes an update: at most one each [intervalMillis]. A value that comes too
 * soon waits for one update later. Values that come while one waits go out with it.
 */
class RateLimiter(private val intervalMillis: Long = 30_000, private val now: () -> Long = System::currentTimeMillis) {
    sealed interface Decision {
        data object Now : Decision

        data class Later(val atMillis: Long) : Decision

        data object AlreadyWaiting : Decision
    }

    private val last = HashMap<String, Long>()
    private val waiting = HashSet<String>()

    @Synchronized
    fun offer(key: String): Decision {
        if (key in waiting) return Decision.AlreadyWaiting
        val t = now()
        val previous = last[key]
        if (previous == null || t - previous >= intervalMillis) {
            last[key] = t
            return Decision.Now
        }
        waiting += key
        return Decision.Later(previous + intervalMillis)
    }

    /**
     * True when [key] may cause an update now. Unlike [offer], a false answer plans nothing: the caller drops the
     * event. A caller that gets [Decision.Later] from [offer] must call [done] when the late update runs.
     */
    @Synchronized
    fun tryNow(key: String): Boolean {
        if (key in waiting) return false
        val t = now()
        val previous = last[key]
        if (previous != null && t - previous < intervalMillis) return false
        last[key] = t
        return true
    }

    /** The update that waited for [key] ran. */
    @Synchronized
    fun done(key: String) {
        waiting -= key
        last[key] = now()
    }
}
