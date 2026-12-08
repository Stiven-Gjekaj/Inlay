package io.github.stivengjekaj.inlay.share

import android.graphics.Bitmap
import io.github.stivengjekaj.inlay.expr.Value
import io.github.stivengjekaj.inlay.media.MediaStore
import io.github.stivengjekaj.inlay.render.WidgetRenderer
import io.github.stivengjekaj.inlay.spec.Binder
import io.github.stivengjekaj.inlay.spec.GroupLayer
import io.github.stivengjekaj.inlay.spec.ImageLayer
import io.github.stivengjekaj.inlay.spec.Layer
import io.github.stivengjekaj.inlay.spec.ListLayer
import io.github.stivengjekaj.inlay.spec.TextLayer
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import kotlin.math.roundToInt

/** Packs a widget with the pictures and fonts that it names, and a preview picture. */
class Exporter(private val media: MediaStore, private val renderer: WidgetRenderer) {
    /** [scope] gives the values for the preview picture. */
    fun pack(spec: WidgetSpec, author: String, license: String, scope: (String) -> Value = { Value.None }): WidgetPackage {
        val images = mutableMapOf<String, ByteArray>()
        val fonts = mutableMapOf<String, ByteArray>()
        fun walk(layers: List<Layer>) {
            layers.forEach { l ->
                when (l) {
                    is ImageLayer -> media.imageFile(l.asset).takeIf { it.isFile }?.let { images[l.asset] = it.readBytes() }
                    is TextLayer -> media.fontFile(l.font)?.takeIf { it.isFile }?.let { fonts[l.font] = it.readBytes() }
                    is GroupLayer -> walk(l.children)
                    is ListLayer -> walk(l.row)
                    else -> Unit
                }
            }
        }
        walk(spec.layers)
        val w = PREVIEW_WIDTH
        val h = (w * spec.designHeight / spec.designWidth.coerceAtLeast(1f)).roundToInt().coerceIn(1, PREVIEW_WIDTH * 2)
        val preview = ByteArrayOutputStream().also {
            renderer.render(Binder.bind(spec, scope), w, h).compress(Bitmap.CompressFormat.PNG, 100, it)
        }.toByteArray()
        val meta = Meta(name = spec.name, author = author.trim(), license = license.ifBlank { Meta.DEFAULT_LICENSE }, created = LocalDate.now().toString())
        return WidgetPackage(spec, meta, images, fonts, preview)
    }

    private companion object {
        const val PREVIEW_WIDTH = 600
    }
}
