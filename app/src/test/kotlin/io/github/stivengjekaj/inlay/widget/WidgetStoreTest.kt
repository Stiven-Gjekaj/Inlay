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

    @Test
    fun allListsSavedSpecs() {
        store.save(spec)
        store.save(spec.copy(id = "other", name = "Other"))
        assertEquals(setOf("card", "other"), store.all().map { it.id }.toSet())
    }

    @Test
    fun deleteRemovesFile() {
        store.save(spec)
        store.delete("card")
        assertEquals(emptyList<WidgetSpec>(), store.all())
        assertEquals(false, File(dir, "card.json").exists())
    }

    @Test
    fun boundIdsFindsWidgets() {
        store.bind(1, "card")
        store.bind(2, "other")
        store.bind(3, "card")
        assertEquals(listOf(1, 3), store.boundIds("card").sorted())
    }

    @Test
    fun saveKeepsBindings() {
        val bound = spec.copy(layers = listOf(RectLayer("r", Frame(0f, 0f, 1f, 1f), bindings = mapOf("width" to "battery.level"))))
        store.save(bound)
        store.bind(4, "card")
        assertEquals(bound, store.specFor(4))
    }

    @Test
    fun brokenFileIsSkippedInAll() {
        store.save(spec)
        File(dir, "bad.json").writeText("{")
        assertEquals(listOf("card"), store.all().map { it.id })
    }
}
