package io.github.stivengjekaj.inlay.sources

/** Keeps the value of [load] for [ttlMillis]. Then the next [get] loads it again. [clear] forgets it at once. */
class Memo<T>(private val ttlMillis: Long, private val now: () -> Long = System::currentTimeMillis, private val load: () -> T) {
    private var value: T? = null
    private var loadedAt = 0L
    private var has = false

    @Synchronized
    fun get(): T {
        val t = now()
        if (!has || t - loadedAt >= ttlMillis) {
            value = load()
            loadedAt = t
            has = true
        }
        @Suppress("UNCHECKED_CAST")
        return value as T
    }

    @Synchronized
    fun clear() {
        has = false
        value = null
    }
}
