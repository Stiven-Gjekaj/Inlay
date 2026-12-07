package io.github.stivengjekaj.inlay.editor

import io.github.stivengjekaj.inlay.render.PathCache
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PathPresetsTest {
    @Test
    fun everyPresetParses() {
        assertTrue(PathPresets.all.size >= 6)
        PathPresets.all.forEach { (name, data) -> assertNotNull(name, PathCache.parse(data)) }
    }
}
