package io.github.stivengjekaj.inlay.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.graphics.createBitmap
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class MediaStoreTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val root: File = Files.createTempDirectory("media").toFile()
    private val store = MediaStore(context.contentResolver, root)

    private fun pngFile(w: Int, h: Int): Uri {
        val f = File(root, "in-$w-$h.png")
        f.outputStream().use { createBitmap(w, h).apply { eraseColor(0xFFF4B23E.toInt()) }.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return Uri.fromFile(f)
    }

    @Test
    fun importScalesDownLargeImage() {
        val id = store.importImage(pngFile(4000, 1000))!!
        val stored = BitmapFactory.decodeFile(store.imageFile(id).path)
        assertEquals(2048, stored.width)
        assertEquals(512, stored.height)
    }

    @Test
    fun sameBytesSameId() {
        val uri = pngFile(30, 20)
        assertEquals(store.importImage(uri), store.importImage(uri))
    }

    @Test
    fun notAnImageIsRefused() {
        val f = File(root, "x.png").apply { writeText("hello") }
        assertNull(store.importImage(Uri.fromFile(f)))
    }

    @Test
    fun badFontIsRefused() {
        val f = File(root, "bad.ttf").apply { writeText("not a font") }
        assertNull(store.importFont(Uri.fromFile(f)))
    }

    @Test
    fun goodFontIsKept() {
        val f = File(root, "good.ttf")
        context.assets.open("fonts/Lora.ttf").use { input -> f.outputStream().use { input.copyTo(it) } }
        val name = store.importFont(Uri.fromFile(f))!!
        assertTrue(name.startsWith("user:"))
        assertTrue(store.fontFile(name)!!.isFile)
        assertEquals(listOf(name), store.fonts().map { it.first })
    }

    @Test
    fun boundedReadStopsAtTheLimit() {
        assertEquals(5, readBounded(java.io.ByteArrayInputStream(ByteArray(5)), 5)!!.size)
        assertNull(readBounded(java.io.ByteArrayInputStream(ByteArray(6)), 5))
        assertEquals(0, readBounded(java.io.ByteArrayInputStream(ByteArray(0)), 5)!!.size)
    }
}
