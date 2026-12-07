package io.github.stivengjekaj.inlay.share

import io.github.stivengjekaj.inlay.spec.Frame
import io.github.stivengjekaj.inlay.spec.GroupLayer
import io.github.stivengjekaj.inlay.spec.ImageLayer
import io.github.stivengjekaj.inlay.spec.Layer
import io.github.stivengjekaj.inlay.spec.RectLayer
import io.github.stivengjekaj.inlay.spec.SpecJson
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WidgetPackageTest {
    private fun spec(vararg layers: Layer) = WidgetSpec(id = "w", name = "W", designWidth = 100f, designHeight = 100f, layers = layers.toList())

    private fun zip(vararg entries: Pair<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            entries.forEach { (n, b) ->
                z.putNextEntry(ZipEntry(n))
                z.write(b)
                z.closeEntry()
            }
        }
        return out.toByteArray()
    }

    private fun read(bytes: ByteArray) = PackageReader.read(ByteArrayInputStream(bytes))

    private fun assertRefused(bytes: ByteArray, part: String) {
        val e = runCatching { read(bytes) }.exceptionOrNull()
        assertTrue("refused: $e", e is ShareException && e.message!!.contains(part, ignoreCase = true))
    }

    private val minimal = SpecJson.encode(spec(RectLayer("r", Frame(0f, 0f, 1f, 1f)))).toByteArray()

    @Test
    fun roundTripKeepsEverything() {
        val pkg = WidgetPackage(
            spec = spec(ImageLayer("i", Frame(0f, 0f, 10f, 10f), asset = "0123456789abcdef")),
            meta = Meta(name = "W", author = "Me"),
            images = mapOf("0123456789abcdef" to byteArrayOf(1, 2, 3)),
            fonts = mapOf("user:fedcba9876543210.ttf" to byteArrayOf(4, 5)),
            preview = byteArrayOf(9)
        )
        val out = ByteArrayOutputStream()
        PackageWriter.write(pkg, out)
        val back = read(out.toByteArray())
        assertEquals(pkg.spec, back.spec)
        assertEquals(pkg.meta, back.meta)
        assertArrayEquals(byteArrayOf(1, 2, 3), back.images.getValue("0123456789abcdef"))
        assertArrayEquals(byteArrayOf(4, 5), back.fonts.getValue("user:fedcba9876543210.ttf"))
        assertArrayEquals(byteArrayOf(9), back.preview)
        assertEquals("CC BY-NC 4.0", back.meta.license)
    }

    @Test
    fun zipSlipIsRefused() = assertRefused(zip("spec.json" to minimal, "../../shared_prefs/x.xml" to byteArrayOf(1)), "name")

    @Test
    fun absoluteNameIsRefused() = assertRefused(zip("spec.json" to minimal, "/data/x" to byteArrayOf(1)), "name")

    @Test
    fun unzippedSizeIsLimited() = assertRefused(zip("spec.json" to minimal, "images/0123456789abcdef.webp" to ByteArray(21 * 1024 * 1024)), "large")

    @Test
    fun tooManyEntriesIsRefused() = assertRefused(zip("spec.json" to minimal, *(0 until 70).map { "x/$it" to byteArrayOf(1) }.toTypedArray()), "entries")

    @Test
    fun missingSpecIsRefused() = assertRefused(zip("meta.json" to "{}".toByteArray()), "spec")

    @Test
    fun tooManyLayersIsRefused() {
        val big = SpecJson.encode(spec(*(0 until 201).map { RectLayer("r$it", Frame(0f, 0f, 1f, 1f)) }.toTypedArray())).toByteArray()
        assertRefused(zip("spec.json" to big), "layers")
    }

    @Test
    fun tooDeepIsRefused() {
        var layer: Layer = RectLayer("leaf", Frame(0f, 0f, 1f, 1f))
        repeat(9) { layer = GroupLayer("g$it", Frame(0f, 0f, 1f, 1f), children = listOf(layer)) }
        assertRefused(zip("spec.json" to SpecJson.encode(spec(layer)).toByteArray()), "deep")
    }

    @Test
    fun newerSchemaIsRefused() =
        assertRefused(
            zip("spec.json" to """{"schemaVersion":9,"id":"x","name":"x","designWidth":1,"designHeight":1,"layers":[]}""".toByteArray()),
            "schemaVersion"
        )

    @Test
    fun unknownEntriesAreIgnored() {
        val back = read(zip("spec.json" to minimal, "notes.txt" to "hi".toByteArray()))
        assertEquals(1, back.spec.layers.size)
        assertTrue(back.images.isEmpty())
    }

    @Test
    fun badAssetNameIsIgnored() {
        val back = read(zip("spec.json" to minimal, "images/not-hex.webp" to byteArrayOf(1)))
        assertTrue(back.images.isEmpty())
    }
}
