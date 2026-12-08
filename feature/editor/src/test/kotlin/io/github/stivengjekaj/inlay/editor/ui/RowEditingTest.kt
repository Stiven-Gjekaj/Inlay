package io.github.stivengjekaj.inlay.editor.ui

import android.graphics.Typeface
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.stivengjekaj.inlay.editor.EditorModel
import io.github.stivengjekaj.inlay.expr.Value
import io.github.stivengjekaj.inlay.render.FontProvider
import io.github.stivengjekaj.inlay.render.WidgetRenderer
import io.github.stivengjekaj.inlay.spec.ArgbColor
import io.github.stivengjekaj.inlay.spec.Frame
import io.github.stivengjekaj.inlay.spec.ListLayer
import io.github.stivengjekaj.inlay.spec.TextLayer
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h2000dp")
class RowEditingTest {
    @get:Rule
    val rule = createComposeRule()

    private val title = TextLayer("title", Frame(8f, 10f, 100f, 20f), text = "{item.title}", size = 14f, color = ArgbColor(-1))
    private val spec = WidgetSpec(
        id = "w",
        name = "W",
        designWidth = 250f,
        designHeight = 110f,
        layers = listOf(ListLayer("list", Frame(0f, 0f, 250f, 110f), source = "calendar.events", rowHeight = 40f, row = listOf(title)))
    )

    @Test
    fun aPersonAddsALayerToTheRow() {
        val model = EditorModel(spec)
        model.select("list")
        var saved: WidgetSpec? = null
        rule.setContent {
            EditorScreen(model, WidgetRenderer(FontProvider { Typeface.DEFAULT }), { { _: String -> Value.None } }, { saved = it }, {}, {})
        }
        rule.onNodeWithText("Edit the row", substring = true).performScrollTo().performClick()
        rule.onNodeWithText("The row of list").assertExists()
        // The row offers only the drawn layers.
        rule.onAllNodesWithText("+ Clock").assertCountEquals(0)
        rule.onNodeWithText("+ Rectangle").performClick()
        rule.onNodeWithText("Done").performClick()
        rule.waitForIdle()
        val row = (model.state.value.spec.layers.single() as ListLayer).row
        assertEquals(2, row.size)
        assertEquals(title, row[0])
        rule.onNodeWithText("Save").performClick()
        assertEquals(row, (saved!!.layers.single() as ListLayer).row)
    }
}
