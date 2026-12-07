package io.github.stivengjekaj.inlay.media

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.net.Uri
import androidx.core.graphics.scale
import io.github.stivengjekaj.inlay.render.AssetFontProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest

/**
 * Pictures and fonts that the person imports. A picture becomes `images/<id>.webp`, at most [MAX_SIDE] px on its
 * long side. The id is the start of the SHA-256 of the source bytes, so the same file gives the same id.
 */
class MediaStore(private val resolver: ContentResolver, private val root: File) {
    val imagesDir: File get() = File(root, "images")

    fun imageFile(id: String) = File(imagesDir, "$id.webp")

    /** The asset id of the imported picture, or null when the file is not a picture. */
    fun importImage(uri: Uri): String? = read(uri)?.let { importImageBytes(it) }

    /** The asset id of the picture in [bytes], or null when the bytes are not a picture. */
    fun importImageBytes(bytes: ByteArray): String? {
        if (bytes.size > MAX_INPUT_BYTES) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) sample *= 2
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        val long = maxOf(decoded.width, decoded.height)
        val bitmap = if (long > MAX_SIDE) {
            val f = MAX_SIDE.toFloat() / long
            decoded.scale((decoded.width * f).toInt().coerceAtLeast(1), (decoded.height * f).toInt().coerceAtLeast(1))
        } else {
            decoded
        }
        val id = hash(bytes)
        imagesDir.mkdirs()
        val out = imageFile(id)
        if (!out.exists()) {
            val temp = File(imagesDir, "$id.tmp")
            temp.outputStream().use { bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSY, QUALITY, it) }
            if (!temp.renameTo(out)) temp.delete()
        }
        return id
    }

    val fontsDir: File get() = File(root, AssetFontProvider.USER_DIR)

    /** The file of a user font name such as "user:<file>", or null. */
    fun fontFile(name: String): File? {
        val file = name.removePrefix(AssetFontProvider.USER_PREFIX)
        if (!name.startsWith(AssetFontProvider.USER_PREFIX) || !AssetFontProvider.SAFE_FILE.matches(file)) return null
        return File(fontsDir, file)
    }

    /** The imported fonts: the name for the spec, and a label. */
    fun fonts(): List<Pair<String, String>> = fontsDir.listFiles { f -> AssetFontProvider.SAFE_FILE.matches(f.name) }.orEmpty()
        .sortedBy { it.lastModified() }
        .map { AssetFontProvider.USER_PREFIX + it.name to "Imported " + it.name.take(6) }

    /** The spec name of the imported font, or null when Android cannot open the file as a font. */
    fun importFont(uri: Uri): String? = read(uri)?.let { importFontBytes(it) }

    /** The spec name of the font in [bytes], or null when Android cannot open the bytes as a font. */
    fun importFontBytes(bytes: ByteArray): String? {
        if (bytes.size > MAX_INPUT_BYTES) return null
        val ext = if (bytes.size >= 4 && String(bytes, 0, 4, Charsets.ISO_8859_1) == "OTTO") "otf" else "ttf"
        val file = File(fontsDir.apply { mkdirs() }, "${hash(bytes)}.$ext")
        if (!file.exists()) {
            val temp = File(fontsDir, file.name + ".tmp")
            temp.writeBytes(bytes)
            val face = runCatching { Typeface.Builder(temp).build() }.getOrNull()
            if (face == null || face == Typeface.DEFAULT || !looksLikeFont(bytes)) {
                temp.delete()
                return null
            }
            if (!temp.renameTo(file)) {
                temp.delete()
                return null
            }
        }
        return AssetFontProvider.USER_PREFIX + file.name
    }

    /** A TrueType or OpenType file starts with 0x00010000, "true", or "OTTO". */
    private fun looksLikeFont(bytes: ByteArray): Boolean {
        if (bytes.size < 12) return false
        val tag = String(bytes, 0, 4, Charsets.ISO_8859_1)
        return tag == "OTTO" || tag == "true" || (bytes[0].toInt() == 0 && bytes[1].toInt() == 1 && bytes[2].toInt() == 0 && bytes[3].toInt() == 0)
    }

    private fun read(uri: Uri): ByteArray? = try {
        resolver.openInputStream(uri)?.use { readBounded(it, MAX_INPUT_BYTES) }
    } catch (e: IOException) {
        null
    } catch (e: SecurityException) {
        null
    }

    private fun hash(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes).take(8).joinToString("") { "%02x".format(it) }

    companion object {
        const val MAX_SIDE = 2048
        private const val QUALITY = 92
        private const val MAX_INPUT_BYTES = 64 * 1024 * 1024

        fun of(context: Context) = MediaStore(context.contentResolver, context.filesDir)
    }
}

/** All the bytes of [input], or null when there are more than [max]. It works on Android 12, unlike readNBytes. */
fun readBounded(input: InputStream, max: Int): ByteArray? {
    val out = ByteArrayOutputStream()
    val buf = ByteArray(64 * 1024)
    while (true) {
        val n = input.read(buf)
        if (n < 0) break
        out.write(buf, 0, n)
        if (out.size() > max) return null
    }
    return out.toByteArray()
}
