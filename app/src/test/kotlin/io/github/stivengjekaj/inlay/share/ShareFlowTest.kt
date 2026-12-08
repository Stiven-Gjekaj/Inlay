package io.github.stivengjekaj.inlay.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Typeface
import androidx.core.graphics.createBitmap
import androidx.test.core.app.ApplicationProvider
import io.github.stivengjekaj.inlay.media.MediaStore
import io.github.stivengjekaj.inlay.render.FontProvider
import io.github.stivengjekaj.inlay.render.WidgetRenderer
import io.github.stivengjekaj.inlay.spec.ArgbColor
import io.github.stivengjekaj.inlay.spec.Frame
import io.github.stivengjekaj.inlay.spec.GroupLayer
import io.github.stivengjekaj.inlay.spec.ImageLayer
import io.github.stivengjekaj.inlay.spec.TextLayer
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import io.github.stivengjekaj.inlay.widget.WidgetStore
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class ShareFlowTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val root: File = Files.createTempDirectory("share").toFile()
    private val media = MediaStore(context.contentResolver, root)
    private val store = WidgetStore(File(root, "widgets"), context.getSharedPreferences("share-test", Context.MODE_PRIVATE))
    private val renderer = WidgetRenderer(FontProvider { Typeface.DEFAULT })

    private fun pictureId(): String {
        val out = ByteArrayOutputStream()
        createBitmap(40, 20).apply { eraseColor(0xFF6FC3B2.toInt()) }.compress(Bitmap.CompressFormat.PNG, 100, out)
        return media.importImageBytes(out.toByteArray())!!
    }

    private fun fontName(): String = media.importFontBytes(context.assets.open("fonts/Lora.ttf").use { it.readBytes() })!!

    private fun widget(asset: String, font: String) = WidgetSpec(
        id = "mine",
        name = "Mine",
        designWidth = 100f,
        designHeight = 100f,
        layers = listOf(
            GroupLayer("g", Frame(0f, 0f, 100f, 100f), children = listOf(ImageLayer("i", Frame(0f, 0f, 50f, 50f), asset = asset))),
            TextLayer("t", Frame(0f, 60f, 100f, 30f), text = "{battery.level}", size = 20f, color = ArgbColor(0xFFFFFFFF.toInt()), font = font)
        )
    )

    @Test
    fun exportCollectsAssets() {
        val id = pictureId()
        val font = fontName()
        val pkg = Exporter(media, renderer).pack(widget(id, font), author = "Me", license = "CC BY-NC 4.0")
        assertEquals(setOf(id), pkg.images.keys)
        assertEquals(setOf(font), pkg.fonts.keys)
        assertEquals("Me", pkg.meta.author)
        assertTrue(pkg.preview!!.isNotEmpty())
    }

    @Test
    fun importMapsAssetIdsAndGivesNewId() {
        val pkg = Exporter(media, renderer).pack(widget(pictureId(), fontName()), "", "CC BY-NC 4.0")
        val other = MediaStore(context.contentResolver, Files.createTempDirectory("phone2").toFile())
        val otherStore = WidgetStore(File(other.imagesDir.parentFile, "widgets"), context.getSharedPreferences("phone2", Context.MODE_PRIVATE))
        val imported = Importer(other, otherStore).import(pkg)
        assertNotEquals("mine", imported.id)
        val image = (imported.layers[0] as GroupLayer).children[0] as ImageLayer
        assertTrue(other.imageFile(image.asset).isFile)
        val text = imported.layers[1] as TextLayer
        assertTrue(other.fontFile(text.font)!!.isFile)
        assertEquals(listOf(imported), otherStore.all())
    }

    private fun listWidget(font: String) = WidgetSpec(
        id = "rows",
        name = "Rows",
        designWidth = 100f,
        designHeight = 100f,
        layers = listOf(
            io.github.stivengjekaj.inlay.spec.ListLayer(
                "l",
                Frame(0f, 0f, 100f, 100f),
                source = "calendar.events",
                row = listOf(TextLayer("t", Frame(0f, 0f, 100f, 20f), text = "{item.title}", size = 12f, color = ArgbColor(-1), font = font))
            )
        )
    )

    @Test
    fun aFontInAListRowGoesWithTheWidget() {
        val font = fontName()
        val pkg = Exporter(media, renderer).pack(listWidget(font), "", "CC BY-NC 4.0")
        assertEquals(setOf(font), pkg.fonts.keys)
        val other = MediaStore(context.contentResolver, Files.createTempDirectory("phone3").toFile())
        val otherStore = WidgetStore(File(other.imagesDir.parentFile, "widgets"), context.getSharedPreferences("phone3", Context.MODE_PRIVATE))
        val imported = Importer(other, otherStore).import(pkg)
        val row = (imported.layers[0] as io.github.stivengjekaj.inlay.spec.ListLayer).row[0] as TextLayer
        assertTrue(other.fontFile(row.font)!!.isFile)
    }

    @Test
    fun importKeepsTheOriginal() {
        val original = widget(pictureId(), "inter")
        store.save(original)
        Importer(media, store).import(Exporter(media, renderer).pack(original, "", "CC BY-NC 4.0"))
        assertEquals(2, store.all().size)
        assertTrue(store.all().any { it == original })
    }

    @Test
    fun previewListsSources() {
        val p = Importer(media, store).preview(Exporter(media, renderer).pack(widget(pictureId(), "inter"), "Ann", "CC BY 4.0"))
        assertEquals(setOf("battery"), p.sources)
        assertEquals(1, p.pictures)
        assertEquals(0, p.fonts)
        assertEquals("Ann", p.author)
        assertEquals("CC BY 4.0", p.license)
    }
}
