package io.github.stivengjekaj.inlay.widget

import io.github.stivengjekaj.inlay.spec.ArgbColor
import io.github.stivengjekaj.inlay.spec.Fill
import io.github.stivengjekaj.inlay.spec.Frame
import io.github.stivengjekaj.inlay.spec.RectLayer
import io.github.stivengjekaj.inlay.spec.TapAction
import io.github.stivengjekaj.inlay.spec.TapLayer
import io.github.stivengjekaj.inlay.spec.TextAlign
import io.github.stivengjekaj.inlay.spec.TextLayer
import io.github.stivengjekaj.inlay.spec.WidgetSpec

/** The specs that a widget shows when it has no spec of its own, or one that this version cannot read. */
object FallbackSpecs {
    private val ink = ArgbColor(0xFF15171C.toInt())
    private val paper = ArgbColor(0xFFEEEAE0.toInt())

    private fun card(id: String, text: String, size: Float) = WidgetSpec(
        id = id,
        name = text,
        designWidth = 250f,
        designHeight = 110f,
        layers = listOf(
            RectLayer("bg", Frame(0f, 0f, 250f, 110f), fill = Fill.Solid(ink), cornerRadius = 24f),
            TextLayer("label", Frame(16f, 40f, 218f, 40f), text = text, size = size, color = paper, align = TextAlign.CENTER),
            TapLayer("open", Frame(0f, 0f, 250f, 110f), action = TapAction.OpenInlay)
        )
    )

    val default: WidgetSpec = card("inlay-default", "Inlay", 28f)
    val update: WidgetSpec = card("inlay-update", "Update Inlay to show this widget", 16f)
}
