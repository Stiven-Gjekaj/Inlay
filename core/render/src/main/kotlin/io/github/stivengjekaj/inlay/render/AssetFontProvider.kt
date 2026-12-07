package io.github.stivengjekaj.inlay.render

import android.content.Context
import android.graphics.Typeface
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * The fonts of text layers: the fonts that Inlay bundles in assets/fonts/, and the fonts that the person imported,
 * as "user:<file>" in files/fonts/. An unknown name, or a user font that is not on the device, gives Inter.
 */
class AssetFontProvider(context: Context) : FontProvider {
    private val assets = context.applicationContext.assets
    private val userDir = File(context.applicationContext.filesDir, USER_DIR)
    private val cache = ConcurrentHashMap<String, Typeface>()

    override fun typeface(name: String): Typeface {
        cache[name]?.let { return it }
        val face = userFont(name) ?: bundled(name)
        cache[name] = face
        return face
    }

    private fun bundled(name: String): Typeface {
        val file = FILES[name] ?: FILES.getValue(DEFAULT)
        return cache.getOrPut("asset:$file") { Typeface.createFromAsset(assets, "fonts/$file") }
    }

    private fun userFont(name: String): Typeface? {
        if (!name.startsWith(USER_PREFIX)) return null
        val file = name.removePrefix(USER_PREFIX)
        if (!SAFE_FILE.matches(file)) return null
        val f = File(userDir, file).takeIf { it.isFile } ?: return null
        return runCatching { Typeface.Builder(f).build() }.getOrNull()
    }

    companion object {
        const val DEFAULT = "inter"
        const val USER_PREFIX = "user:"
        const val USER_DIR = "fonts"
        val SAFE_FILE = Regex("[0-9a-f]{16}\\.(ttf|otf)")

        /** The bundled fonts: the name in the spec, and the label in the editor. All of them are SIL OFL. */
        val BUNDLED: List<Pair<String, String>> = listOf(
            "inter" to "Inter",
            "space-grotesk" to "Space Grotesk",
            "nunito" to "Nunito",
            "atkinson" to "Atkinson Hyperlegible",
            "fraunces" to "Fraunces",
            "lora" to "Lora",
            "jetbrains-mono" to "JetBrains Mono",
            "plex-mono" to "IBM Plex Mono"
        )

        private val FILES = mapOf(
            "inter" to "Inter.ttf",
            "space-grotesk" to "SpaceGrotesk.ttf",
            "nunito" to "Nunito.ttf",
            "atkinson" to "AtkinsonHyperlegible.ttf",
            "fraunces" to "Fraunces.ttf",
            "lora" to "Lora.ttf",
            "jetbrains-mono" to "JetBrainsMono.ttf",
            "plex-mono" to "IBMPlexMono.ttf"
        )
    }
}
