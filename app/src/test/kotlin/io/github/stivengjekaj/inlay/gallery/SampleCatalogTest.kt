package io.github.stivengjekaj.inlay.gallery

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.stivengjekaj.inlay.spec.isNative
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SampleCatalogTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun sampleCatalogDecodesEverySample() {
        val files = context.assets.list("samples")!!.filter { it.endsWith(".json") }
        val samples = SampleCatalog(context.assets).all()
        assertEquals(files.size, samples.size)
        assertTrue(samples.isNotEmpty())
        assertEquals(samples.size, samples.map { it.id }.toSet().size)
        samples.forEach { s -> assertTrue("${s.id} has a native layer", s.layers.any { it.isNative }) }
    }
}
