package io.github.stivengjekaj.inlay.render

import android.graphics.Path
import androidx.core.graphics.PathParser

/** Parses SVG path data, and keeps the last parsed paths. Bad data gives null. */
object PathCache {
    private const val SIZE = 64
    private val cache = object : LinkedHashMap<String, Path?>(SIZE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Path?>?) = size > SIZE
    }

    fun parse(data: String): Path? = synchronized(cache) {
        if (cache.containsKey(data)) return cache[data]
        val path = runCatching { PathParser.createPathFromPathData(data) }.getOrNull()?.takeIf { !it.isEmpty }
        cache[data] = path
        path
    }
}
