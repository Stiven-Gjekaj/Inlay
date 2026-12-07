package io.github.stivengjekaj.inlay.widget

import android.content.Context
import android.content.SharedPreferences
import io.github.stivengjekaj.inlay.spec.SpecException
import io.github.stivengjekaj.inlay.spec.SpecJson
import io.github.stivengjekaj.inlay.spec.WidgetSpec
import java.io.File
import java.io.IOException

/** Keeps the widget specs as files in [dir], and which spec each home screen widget shows. */
class WidgetStore(private val dir: File, private val prefs: SharedPreferences) {
    fun save(spec: WidgetSpec) {
        val file = fileFor(spec.id) ?: throw IllegalArgumentException("A widget id has letters, digits, '_' and '-' only: \"${spec.id}\".")
        dir.mkdirs()
        val temp = File(dir, "${spec.id}.json.tmp")
        temp.writeText(SpecJson.encode(spec))
        if (!temp.renameTo(file)) {
            temp.delete()
            throw IOException("Cannot save the widget ${spec.id}.")
        }
    }

    /** Every spec that the person saved, sorted by name. A file that this version cannot read is skipped. */
    fun all(): List<WidgetSpec> = dir.listFiles { f -> f.isFile && f.name.endsWith(".json") }.orEmpty()
        .mapNotNull { f ->
            try {
                SpecJson.decode(f.readText())
            } catch (e: SpecException) {
                null
            } catch (e: IOException) {
                null
            }
        }
        .sortedBy { it.name.lowercase() }

    fun delete(id: String) {
        fileFor(id)?.delete()
    }

    /** The home screen widgets that show the spec [specId]. */
    fun boundIds(specId: String): List<Int> = prefs.all.entries
        .filter { it.key.startsWith(KEY_PREFIX) && it.value == specId }
        .mapNotNull { it.key.removePrefix(KEY_PREFIX).toIntOrNull() }

    fun bind(appWidgetId: Int, specId: String) = prefs.edit().putString(key(appWidgetId), specId).apply()

    fun unbind(appWidgetId: Int) = prefs.edit().remove(key(appWidgetId)).apply()

    /**
     * The spec that the widget shows. With no binding or no file, the default spec. With a file that this version
     * cannot read, the spec that asks the person to update Inlay.
     */
    fun specFor(appWidgetId: Int): WidgetSpec {
        val id = prefs.getString(key(appWidgetId), null) ?: return FallbackSpecs.default
        val file = fileFor(id)?.takeIf { it.isFile } ?: return FallbackSpecs.default
        return try {
            SpecJson.decode(file.readText())
        } catch (e: SpecException) {
            FallbackSpecs.update
        } catch (e: IOException) {
            FallbackSpecs.default
        }
    }

    private fun fileFor(id: String): File? = if (SAFE_ID.matches(id)) File(dir, "$id.json") else null

    private fun key(appWidgetId: Int) = "$KEY_PREFIX$appWidgetId"

    companion object {
        private const val KEY_PREFIX = "widget."
        private val SAFE_ID = Regex("[A-Za-z0-9_-]{1,64}")

        fun of(context: Context): WidgetStore = WidgetStore(
            File(context.filesDir, "widgets"),
            context.getSharedPreferences("widget_bindings", Context.MODE_PRIVATE)
        )
    }
}
