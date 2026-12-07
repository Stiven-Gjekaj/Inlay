package io.github.stivengjekaj.inlay.gallery

import android.content.res.AssetManager
import io.github.stivengjekaj.inlay.spec.SpecJson
import io.github.stivengjekaj.inlay.spec.WidgetSpec

/** The sample widgets that ship in assets/samples/. */
class SampleCatalog(private val assets: AssetManager) {
    fun all(): List<WidgetSpec> = assets.list(DIR).orEmpty()
        .filter { it.endsWith(".json") }
        .sorted()
        .map { name -> assets.open("$DIR/$name").bufferedReader().use { SpecJson.decode(it.readText()) } }

    private companion object {
        const val DIR = "samples"
    }
}
