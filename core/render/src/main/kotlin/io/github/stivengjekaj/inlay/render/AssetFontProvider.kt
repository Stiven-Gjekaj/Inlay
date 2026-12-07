package io.github.stivengjekaj.inlay.render

import android.content.Context
import android.graphics.Typeface
import java.util.concurrent.ConcurrentHashMap

/** The fonts that Inlay bundles in assets/fonts/. An unknown name gives Inter. */
class AssetFontProvider(context: Context) : FontProvider {
    private val assets = context.applicationContext.assets
    private val cache = ConcurrentHashMap<String, Typeface>()

    override fun typeface(name: String): Typeface {
        val file = FILES[name] ?: FILES.getValue(DEFAULT)
        return cache.getOrPut(file) { Typeface.createFromAsset(assets, "fonts/$file") }
    }

    companion object {
        const val DEFAULT = "inter"
        private val FILES = mapOf(DEFAULT to "Inter.ttf")
    }
}
