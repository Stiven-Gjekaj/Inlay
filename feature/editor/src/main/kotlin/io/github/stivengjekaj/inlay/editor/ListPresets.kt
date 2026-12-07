package io.github.stivengjekaj.inlay.editor

import io.github.stivengjekaj.inlay.spec.Frame
import io.github.stivengjekaj.inlay.spec.Layer
import io.github.stivengjekaj.inlay.spec.TextAlign
import io.github.stivengjekaj.inlay.spec.TextLayer

/** Ready rows for a list layer. Each row reads its item as item.<key>, as calendar.events gives. */
object ListPresets {
    val names = listOf("agenda" to "Time and title", "title" to "Title only", "day" to "Day and title")

    fun rows(name: String, width: Float, height: Float): List<Layer> {
        val y = (height - 20f) / 2f
        val muted = EditorColors.muted
        val paper = EditorColors.paper
        return when (name) {
            "title" -> listOf(TextLayer("title", Frame(12f, y, width - 24f, 20f), text = "{item.title}", size = 14f, color = paper))

            "day" -> listOf(
                TextLayer("day", Frame(12f, y, 52f, 20f), text = "{item.day}", size = 13f, color = EditorColors.amber),
                TextLayer("title", Frame(68f, y, width - 80f, 20f), text = "{item.title}", size = 14f, color = paper)
            )

            else -> listOf(
                TextLayer("time", Frame(12f, y, 64f, 20f), text = "{item.time}", size = 13f, color = muted),
                TextLayer("title", Frame(80f, y, width - 92f, 20f), text = "{item.title}", size = 14f, color = paper, align = TextAlign.START)
            )
        }
    }
}
