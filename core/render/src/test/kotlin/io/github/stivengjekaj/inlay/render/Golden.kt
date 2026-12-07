package io.github.stivengjekaj.inlay.render

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import kotlin.math.abs
import org.junit.Assert.fail

/**
 * Compares a bitmap with a reference PNG in src/test/resources/golden/.
 * Run the tests with -Pinlay.recordGoldens=true to write a missing reference. Look at each new file before you commit it.
 */
object Golden {
    private val dir = File("src/test/resources/golden")

    /** A pixel differs when one channel differs by more than this value. */
    private const val CHANNEL_TOLERANCE = 2

    /** The test fails when more than this part of the pixels differ. */
    private const val PIXEL_TOLERANCE = 0.005

    fun assertMatches(bitmap: Bitmap, name: String) {
        val file = File(dir, "$name.png")
        if (!file.exists()) {
            if (System.getProperty("inlay.recordGoldens") == "true") {
                dir.mkdirs()
                file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                fail("recorded $name")
            }
            fail("No golden image $file. Run the tests with -Pinlay.recordGoldens=true.")
        }
        val expected = BitmapFactory.decodeFile(file.path) ?: error("Cannot read $file")
        assertSimilar(expected, bitmap, name)
    }

    fun assertSimilar(expected: Bitmap, actual: Bitmap, name: String) {
        if (expected.width != actual.width || expected.height != actual.height) {
            fail("$name: size ${actual.width}x${actual.height}, expected ${expected.width}x${expected.height}")
        }
        var differ = 0
        for (y in 0 until expected.height) {
            for (x in 0 until expected.width) {
                if (!close(expected.getPixel(x, y), actual.getPixel(x, y))) differ++
            }
        }
        val part = differ.toDouble() / (expected.width * expected.height)
        if (part > PIXEL_TOLERANCE) fail("$name: $differ pixels differ (${"%.2f".format(part * 100)} percent)")
    }

    private fun close(a: Int, b: Int): Boolean {
        for (shift in intArrayOf(0, 8, 16, 24)) {
            if (abs((a ushr shift and 0xFF) - (b ushr shift and 0xFF)) > CHANNEL_TOLERANCE) return false
        }
        return true
    }
}
