package io.github.stivengjekaj.inlay.media

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.graphics.scale
import java.io.File
import java.io.IOException
import java.security.MessageDigest

/**
 * Pictures and fonts that the person imports. A picture becomes `images/<id>.webp`, at most [MAX_SIDE] px on its
 * long side. The id is the start of the SHA-256 of the source bytes, so the same file gives the same id.
 */
class MediaStore(private val resolver: ContentResolver, private val root: File) {
    val imagesDir: File get() = File(root, "images")

    fun imageFile(id: String) = File(imagesDir, "$id.webp")

    /** The asset id of the imported picture, or null when the file is not a picture. */
    fun importImage(uri: Uri): String? {
        val bytes = read(uri) ?: return null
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

    private fun read(uri: Uri): ByteArray? = try {
        resolver.openInputStream(uri)?.use { input ->
            val bytes = input.readNBytes(MAX_INPUT_BYTES + 1)
            if (bytes.size > MAX_INPUT_BYTES) null else bytes
        }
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
