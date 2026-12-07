package io.github.stivengjekaj.inlay.share

import io.github.stivengjekaj.inlay.spec.GroupLayer
import io.github.stivengjekaj.inlay.spec.Layer
import io.github.stivengjekaj.inlay.spec.SpecException
import io.github.stivengjekaj.inlay.spec.SpecJson
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipException
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * One shared widget: its spec, its facts, and the pictures and fonts that it uses. Image keys are asset ids, and
 * font keys are user font names such as "user:<file>".
 */
class WidgetPackage(
    val spec: WidgetSpec,
    val meta: Meta,
    val images: Map<String, ByteArray> = emptyMap(),
    val fonts: Map<String, ByteArray> = emptyMap(),
    val preview: ByteArray? = null
)

/** The limits of a shared file (design 7.9). */
data class Limits(
    val totalBytes: Long = 20L * 1024 * 1024,
    val entries: Int = 64,
    val fileBytes: Long = 8L * 1024 * 1024,
    val layers: Int = 200,
    val depth: Int = 8
)

private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

private const val SPEC = "spec.json"
private const val META = "meta.json"
private const val PREVIEW = "preview.png"
private val IMAGE = Regex("images/([0-9a-f]{16})\\.webp")
private val FONT = Regex("fonts/([0-9a-f]{16}\\.(ttf|otf))")
private const val USER_FONT = "user:"

/** Writes a widget file: a zip with spec.json, meta.json, preview.png, images/, and fonts/. */
object PackageWriter {
    fun write(pkg: WidgetPackage, out: OutputStream) {
        ZipOutputStream(out).use { z ->
            fun put(name: String, bytes: ByteArray) {
                z.putNextEntry(ZipEntry(name))
                z.write(bytes)
                z.closeEntry()
            }
            put(SPEC, SpecJson.encode(pkg.spec).toByteArray())
            put(META, json.encodeToString(Meta.serializer(), pkg.meta).toByteArray())
            pkg.preview?.let { put(PREVIEW, it) }
            pkg.images.forEach { (id, bytes) -> put("images/$id.webp", bytes) }
            pkg.fonts.forEach { (name, bytes) -> put("fonts/${name.removePrefix(USER_FONT)}", bytes) }
        }
    }
}

/** Reads a widget file. It checks every limit while it reads, and refuses the whole file on the first fault. */
object PackageReader {
    fun read(input: InputStream, limits: Limits = Limits()): WidgetPackage {
        var specBytes: ByteArray? = null
        var metaBytes: ByteArray? = null
        var preview: ByteArray? = null
        val images = mutableMapOf<String, ByteArray>()
        val fonts = mutableMapOf<String, ByteArray>()
        var total = 0L
        var count = 0
        try {
            ZipInputStream(input).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (++count > limits.entries) throw ShareException("The file has more than ${limits.entries} entries.")
                    val name = entry.name
                    checkName(name)
                    if (entry.isDirectory) continue
                    val bytes = readEntry(zip, minOf(limits.fileBytes, limits.totalBytes - total), name)
                    total += bytes.size
                    when {
                        name == SPEC -> specBytes = bytes
                        name == META -> metaBytes = bytes
                        name == PREVIEW -> preview = bytes
                        IMAGE.matches(name) -> images[IMAGE.matchEntire(name)!!.groupValues[1]] = bytes
                        FONT.matches(name) -> fonts[USER_FONT + FONT.matchEntire(name)!!.groupValues[1]] = bytes
                    }
                }
            }
        } catch (e: ZipException) {
            throw ShareException("The file is not a widget file.", e)
        } catch (e: IOException) {
            throw ShareException("Inlay cannot read the file.", e)
        }
        val raw = specBytes ?: throw ShareException("The file has no spec.json.")
        val spec = try {
            SpecJson.decode(String(raw, Charsets.UTF_8))
        } catch (e: SpecException) {
            throw ShareException(e.message ?: "The spec is not valid.", e)
        }
        checkSpec(spec, limits)
        val meta = metaBytes?.let {
            try {
                json.decodeFromString(Meta.serializer(), String(it, Charsets.UTF_8))
            } catch (e: SerializationException) {
                null
            } catch (e: IllegalArgumentException) {
                null
            }
        } ?: Meta(name = spec.name)
        return WidgetPackage(spec, meta, images, fonts, preview)
    }

    private fun checkName(name: String) {
        if (name.startsWith("/") || name.contains('\\') || name.split('/').any { it == ".." } || name.length > 200 || name.contains(':')) {
            throw ShareException("The file has an entry with a bad name: $name")
        }
    }

    private fun readEntry(zip: ZipInputStream, max: Long, name: String): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(64 * 1024)
        while (true) {
            val n = zip.read(buf)
            if (n < 0) break
            out.write(buf, 0, n)
            if (out.size() > max) throw ShareException("The entry $name is too large, or the file is too large in all.")
        }
        return out.toByteArray()
    }

    private fun checkSpec(spec: WidgetSpec, limits: Limits) {
        var layers = 0
        fun walk(list: List<Layer>, depth: Int) {
            if (depth > limits.depth) throw ShareException("The groups are nested more than ${limits.depth} levels deep.")
            list.forEach {
                if (++layers > limits.layers) throw ShareException("The widget has more than ${limits.layers} layers.")
                if (it is GroupLayer) walk(it.children, depth + 1)
            }
        }
        walk(spec.layers, 1)
    }
}
