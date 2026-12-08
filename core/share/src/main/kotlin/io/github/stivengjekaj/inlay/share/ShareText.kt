package io.github.stivengjekaj.inlay.share

import io.github.stivengjekaj.inlay.spec.GroupLayer
import io.github.stivengjekaj.inlay.spec.ImageLayer
import io.github.stivengjekaj.inlay.spec.Layer
import io.github.stivengjekaj.inlay.spec.ListLayer
import io.github.stivengjekaj.inlay.spec.SpecException
import io.github.stivengjekaj.inlay.spec.SpecJson
import io.github.stivengjekaj.inlay.spec.TextLayer
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.Deflater
import java.util.zip.DeflaterOutputStream
import java.util.zip.Inflater
import java.util.zip.InflaterInputStream
import java.util.zip.ZipException

/**
 * A widget as a short text that a person can paste into a message: "inlay1:" and the deflated spec JSON in
 * base64url. Only a widget with no pictures and no imported fonts has a share text. The album art of now playing is not a
 * picture file, so it does not count.
 */
object ShareText {
    const val PREFIX = "inlay1:"
    private const val MAX_TEXT = 64 * 1024
    private const val MAX_JSON = 1024 * 1024
    private val TOKEN = Regex("inlay1:[A-Za-z0-9_-]+")

    fun encode(spec: WidgetSpec): String? {
        if (usesAssets(spec.layers)) return null
        val out = ByteArrayOutputStream()
        DeflaterOutputStream(out, Deflater(Deflater.BEST_COMPRESSION)).use { it.write(SpecJson.encode(spec).toByteArray()) }
        return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray())
    }

    /** The widget in [text]. The text can hold other words around the share text. */
    fun decode(text: String): WidgetSpec {
        if (text.length > MAX_TEXT) throw ShareException("The text is too long to be a widget.")
        val token = TOKEN.find(text)?.value ?: throw ShareException("The text has no Inlay widget.")
        val packed = try {
            Base64.getUrlDecoder().decode(token.removePrefix(PREFIX))
        } catch (e: IllegalArgumentException) {
            throw ShareException("The text is not an Inlay widget.", e)
        }
        val json = try {
            inflate(packed)
        } catch (e: ZipException) {
            throw ShareException("The text is not an Inlay widget.", e)
        }
        return try {
            SpecJson.decode(json)
        } catch (e: SpecException) {
            throw ShareException(e.message ?: "The text is not an Inlay widget.", e)
        }
    }

    private fun inflate(bytes: ByteArray): String {
        val out = ByteArrayOutputStream()
        InflaterInputStream(bytes.inputStream(), Inflater()).use { input ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                out.write(buf, 0, n)
                if (out.size() > MAX_JSON) throw ShareException("The widget in the text is too large.")
            }
        }
        return out.toString(Charsets.UTF_8.name())
    }

    private fun usesAssets(layers: List<Layer>): Boolean = layers.any {
        (it is ImageLayer && it.asset != ImageLayer.MEDIA_ART) || (it is TextLayer && it.font.startsWith("user:")) ||
            (it is GroupLayer && usesAssets(it.children)) ||
            (it is ListLayer && usesAssets(it.row))
    }
}
