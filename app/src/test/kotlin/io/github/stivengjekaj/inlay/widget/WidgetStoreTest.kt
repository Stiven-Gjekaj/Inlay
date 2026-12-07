package io.github.stivengjekaj.inlay.widget

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.stivengjekaj.inlay.spec.Frame
import io.github.stivengjekaj.inlay.spec.RectLayer
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WidgetStoreTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val dir: File = Files.createTempDirectory("specs").toFile()
    private val store = WidgetStore(dir, context.getSharedPreferences("test-bindings", Context.MODE_PRIVATE))
    private val spec = WidgetSpec(id = "card", name = "Card", designWidth = 100f, designHeight = 50f, layers = listOf(RectLayer("r", Frame(0f, 0f, 1f, 1f))))

    @Test
    fun boundSpecIsReturned() {
        store.save(spec)
        store.bind(7, "card")
        assertEquals(spec, store.specFor(7))
    }

    @Test
    fun missingSpecGivesDefault() {
        store.bind(8, "gone")
        assertEquals(FallbackSpecs.default, store.specFor(8))
        assertEquals(FallbackSpecs.default, store.specFor(999))
    }

    @Test
    fun brokenSpecGivesFallback() {
        File(dir, "future.json").writeText("""{"schemaVersion":99,"id":"future","name":"F","designWidth":1,"designHeight":1,"layers":[]}""")
        store.bind(9, "future")
        assertEquals(FallbackSpecs.update, store.specFor(9))
    }

    @Test
    fun unbindForgetsTheWidget() {
        store.save(spec)
        store.bind(10, "card")
        store.unbind(10)
        assertEquals(FallbackSpecs.default, store.specFor(10))
    }

    @Test
    fun idWithPathPartsCannotLeaveTheFolder() {
        store.bind(11, "../../etc/passwd")
        assertEquals(FallbackSpecs.default, store.specFor(11))
    }
}
