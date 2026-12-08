package io.github.stivengjekaj.inlay.editor.ui

import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import io.github.stivengjekaj.inlay.editor.EditorModel
import io.github.stivengjekaj.inlay.spec.ArgbColor
import io.github.stivengjekaj.inlay.spec.Frame
import io.github.stivengjekaj.inlay.spec.RectLayer
import io.github.stivengjekaj.inlay.spec.Stroke
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PropertiesPanelTest {
    @get:Rule
    val rule = createComposeRule()

    private val rect = RectLayer("r", Frame(10f, 10f, 100f, 50f), cornerRadius = 4f, stroke = Stroke(2f, ArgbColor(-1)))
    private val spec = WidgetSpec(id = "w", name = "W", designWidth = 200f, designHeight = 100f, layers = listOf(rect))

    private fun show(): EditorModel {
        val model = EditorModel(spec)
        model.select("r")
        rule.setContent {
            val state by model.state.collectAsState()
            androidx.compose.foundation.layout.Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                PropertiesPanel(state, model)
            }
        }
        return model
    }

    private fun typeInto(label: String, vararg texts: String) {
        texts.forEach { t ->
            rule.onNode(hasSetTextAction() and hasText(label)).performScrollTo().performTextReplacement(t)
            rule.waitForIdle()
        }
    }

    private fun EditorModel.rect() = state.value.spec.layers.single() as RectLayer

    @Test
    fun typingANumberIsOneUndoStep() {
        val m = show()
        typeInto("Corner radius", "1", "12", "120")
        assertEquals(120f, m.rect().cornerRadius)
        m.undo()
        assertEquals(4f, m.rect().cornerRadius)
        assertFalse(m.state.value.canUndo)
    }

    @Test
    fun typingAFramePositionIsOneUndoStep() {
        val m = show()
        typeInto("X", "3", "30", "35")
        assertEquals(35f, m.rect().frame.x)
        m.undo()
        assertEquals(10f, m.rect().frame.x)
        assertFalse(m.state.value.canUndo)
    }

    @Test
    fun typingAnOutlineWidthIsOneUndoStep() {
        val m = show()
        typeInto("Outline width", "5", "50")
        assertEquals(50f, m.rect().stroke!!.width)
        m.undo()
        assertEquals(2f, m.rect().stroke!!.width)
        assertFalse(m.state.value.canUndo)
    }

    @Test
    fun twoFieldsAreTwoSteps() {
        val m = show()
        typeInto("Corner radius", "8")
        typeInto("Outline width", "6")
        m.undo()
        assertEquals(8f, m.rect().cornerRadius)
        assertEquals(2f, m.rect().stroke!!.width)
    }
}
