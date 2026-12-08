package io.github.stivengjekaj.inlay.share

import io.github.stivengjekaj.inlay.media.MediaStore
import io.github.stivengjekaj.inlay.spec.Binder
import io.github.stivengjekaj.inlay.spec.GroupLayer
import io.github.stivengjekaj.inlay.spec.ImageLayer
import io.github.stivengjekaj.inlay.spec.Layer
import io.github.stivengjekaj.inlay.spec.ListLayer
import io.github.stivengjekaj.inlay.spec.TextLayer
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import io.github.stivengjekaj.inlay.spec.namespaces
import io.github.stivengjekaj.inlay.widget.WidgetStore

/** What a person sees before an import. */
data class ImportPreview(val name: String, val author: String, val license: String, val sources: Set<String>, val pictures: Int, val fonts: Int)

/**
 * Adds a shared widget to my widgets. It stores the pictures and fonts through the media store, puts their new
 * ids into the spec, and gives the widget a new id, so that it never replaces a widget of the person.
 */
class Importer(private val media: MediaStore, private val store: WidgetStore) {
    fun preview(pkg: WidgetPackage) = ImportPreview(
        name = pkg.meta.name.ifBlank { pkg.spec.name },
        author = pkg.meta.author,
        license = pkg.meta.license,
        sources = namespaces(Binder.references(pkg.spec)),
        pictures = pkg.images.size,
        fonts = pkg.fonts.size
    )

    fun import(pkg: WidgetPackage): WidgetSpec {
        val images = pkg.images.mapNotNull { (old, bytes) -> media.importImageBytes(bytes)?.let { old to it } }.toMap()
        val fonts = pkg.fonts.mapNotNull { (old, bytes) -> media.importFontBytes(bytes)?.let { old to it } }.toMap()
        fun map(layers: List<Layer>): List<Layer> = layers.map { l ->
            when (l) {
                is ImageLayer -> l.copy(asset = images[l.asset] ?: l.asset)
                is TextLayer -> l.copy(font = fonts[l.font] ?: l.font)
                is GroupLayer -> l.copy(children = map(l.children))
                is ListLayer -> l.copy(row = map(l.row))
                else -> l
            }
        }
        val spec = pkg.spec.copy(id = newId(), name = pkg.meta.name.ifBlank { pkg.spec.name }, layers = map(pkg.spec.layers))
        store.save(spec)
        return spec
    }

    private fun newId(): String {
        val taken = store.all().map { it.id }.toSet()
        var n = System.currentTimeMillis()
        while ("w${n.toString(36)}" in taken) n++
        return "w${n.toString(36)}"
    }
}
