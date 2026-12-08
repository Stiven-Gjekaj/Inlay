package io.github.stivengjekaj.inlay.share

import io.github.stivengjekaj.inlay.spec.ArgbColor
import io.github.stivengjekaj.inlay.spec.Frame
import io.github.stivengjekaj.inlay.spec.ImageLayer
import io.github.stivengjekaj.inlay.spec.Layer
import io.github.stivengjekaj.inlay.spec.RectLayer
import io.github.stivengjekaj.inlay.spec.TextLayer
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.Deflater
import java.util.zip.DeflaterOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareTextTest {
    private fun spec(vararg layers: Layer) = WidgetSpec(id = "w", name = "W", designWidth = 100f, designHeight = 100f, layers = layers.toList())

    private val plain = spec(
        RectLayer("r", Frame(0f, 0f, 100f, 100f), bindings = mapOf("width" to "battery.level")),
        TextLayer("t", Frame(0f, 0f, 100f, 20f), text = "{time.hour}", size = 12f, color = ArgbColor(0xFF000000.toInt()))
    )

    private fun refused(text: String, part: String) {
        val e = runCatching { ShareText.decode(text) }.exceptionOrNull()
        assertTrue("refused: $e", e is ShareException && e.message!!.contains(part, ignoreCase = true))
    }

    private fun packed(json: String): String {
        val out = ByteArrayOutputStream()
        DeflaterOutputStream(out, Deflater(Deflater.BEST_COMPRESSION)).use { it.write(json.toByteArray()) }
        return ShareText.PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray())
    }

    @Test
    fun roundTrip() {
        val text = ShareText.encode(plain)!!
        assertTrue(text.startsWith("inlay1:"))
        assertEquals(plain, ShareText.decode(text))
    }

    @Test
    fun specWithPictureHasNoText() = assertNull(ShareText.encode(spec(ImageLayer("i", Frame(0f, 0f, 1f, 1f), asset = "0123456789abcdef"))))

    @Test
    fun albumArtHasAText() {
        val art = spec(ImageLayer("i", Frame(0f, 0f, 1f, 1f), asset = "media:art"))
        assertEquals(art, ShareText.decode(ShareText.encode(art)!!))
    }

    @Test
    fun albumArtWithAPictureHasNoText() =
        assertNull(
            ShareText.encode(
                spec(ImageLayer("a", Frame(0f, 0f, 1f, 1f), asset = "media:art"), ImageLayer("i", Frame(0f, 0f, 1f, 1f), asset = "0123456789abcdef"))
            )
        )

    @Test
    fun specWithUserFontHasNoText() =
        assertNull(
            ShareText.encode(spec(TextLayer("t", Frame(0f, 0f, 1f, 1f), text = "a", size = 1f, color = ArgbColor(0), font = "user:0123456789abcdef.ttf")))
        )

    @Test
    fun aUserFontInAListRowHasNoText() {
        val row = TextLayer("t", Frame(0f, 0f, 1f, 1f), text = "a", size = 1f, color = ArgbColor(0), font = "user:0123456789abcdef.ttf")
        assertNull(ShareText.encode(spec(io.github.stivengjekaj.inlay.spec.ListLayer("l", Frame(0f, 0f, 1f, 1f), source = "s", row = listOf(row)))))
    }

    @Test
    fun textInsideAMessage() = assertEquals(plain, ShareText.decode("Look at this: ${ShareText.encode(plain)} nice, right?"))

    @Test
    fun garbageIsRefused() {
        refused("hello", "no Inlay widget")
        refused("inlay1:!!!!", "Inlay widget")
        refused("inlay1:" + Base64.getUrlEncoder().encodeToString("plain".toByteArray()), "not")
    }

    @Test
    fun newerSchemaIsRefused() = refused(packed("""{"schemaVersion":7,"id":"x","name":"x","designWidth":1,"designHeight":1,"layers":[]}"""), "schemaVersion")

    @Test
    fun hugeTextIsRefused() = refused("inlay1:" + "A".repeat(70_000), "long")

    @Test
    fun hugeInflateIsRefused() = refused(packed(" ".repeat(2_000_000)), "large")
}
