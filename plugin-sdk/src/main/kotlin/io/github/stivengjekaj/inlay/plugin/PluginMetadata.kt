// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.stivengjekaj.inlay.plugin

import org.xmlpull.v1.XmlPullParser

enum class FieldType { TEXT, NUMBER, BOOLEAN }

data class Field(val name: String, val type: FieldType, val label: String)

/** What a plugin gives: widgets read each field as plugin.<namespace>.<field>. */
data class PluginMetadata(val namespace: String, val label: String, val fields: List<Field>)

/**
 * Reads the metadata file of a plugin:
 *
 *     <inlay-plugin namespace="moon" label="Moon">
 *         <field name="phase" type="text" label="Phase" />
 *     </inlay-plugin>
 *
 * It gives null for a file with a fault. It does not guess.
 */
object PluginMetadataParser {
    private const val ROOT = "inlay-plugin"
    private const val FIELD = "field"

    fun parse(parser: XmlPullParser): PluginMetadata? = runCatching { read(parser) }.getOrNull()

    private fun read(parser: XmlPullParser): PluginMetadata? {
        var namespace: String? = null
        var label = ""
        val fields = mutableListOf<Field>()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                when {
                    parser.depth == 1 && parser.name == ROOT -> {
                        namespace = parser.attr("namespace") ?: return null
                        label = parser.attr("label") ?: namespace
                    }

                    parser.depth == 1 -> return null

                    parser.depth == 2 && parser.name == FIELD -> fields += field(parser) ?: return null
                }
            }
            event = parser.next()
        }
        val ns = namespace ?: return null
        val names = fields.map { it.name }
        val valid = PluginContract.NAME.matches(ns) &&
            fields.isNotEmpty() &&
            fields.size <= PluginContract.MAX_FIELDS &&
            names.size == names.toSet().size
        return if (valid) PluginMetadata(ns, label.take(PluginContract.MAX_TEXT), fields) else null
    }

    private fun field(parser: XmlPullParser): Field? {
        val name = parser.attr("name")?.takeIf { PluginContract.NAME.matches(it) } ?: return null
        val type = when (parser.attr("type")) {
            "text" -> FieldType.TEXT
            "number" -> FieldType.NUMBER
            "boolean" -> FieldType.BOOLEAN
            else -> return null
        }
        return Field(name, type, (parser.attr("label") ?: name).take(PluginContract.MAX_TEXT))
    }

    private fun XmlPullParser.attr(name: String): String? = getAttributeValue(null, name)
}
