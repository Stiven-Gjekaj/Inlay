package io.github.stivengjekaj.inlay.render

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File

/** Gives the picture for an asset id of a picture layer, or null when the device does not have it. */
fun interface ImageProvider {
    fun image(asset: String): Bitmap?
}

/** Pictures in a folder, as `<asset>.webp`. It keeps the last pictures that it decoded, up to [maxBytes]. */
class FileImageProvider(private val dir: File, private val maxBytes: Long = 64L * 1024 * 1024) : ImageProvider {
    private val cache = object : LinkedHashMap<String, Bitmap>(16, 0.75f, true) {}

    override fun image(asset: String): Bitmap? = synchronized(cache) {
        cache[asset]?.let { return it }
        if (!SAFE.matches(asset)) return null
        val file = File(dir, "$asset.webp").takeIf { it.isFile } ?: return null
        val bmp = BitmapFactory.decodeFile(file.path) ?: return null
        cache[asset] = bmp
        var total = cache.values.sumOf { it.allocationByteCount.toLong() }
        val it = cache.entries.iterator()
        while (total > maxBytes && it.hasNext()) {
            val e = it.next()
            if (e.key == asset) continue
            total -= e.value.allocationByteCount
            it.remove()
        }
        bmp
    }

    private companion object {
        val SAFE = Regex("[0-9a-f]{16}")
    }
}
