package io.github.stivengjekaj.inlay.spec

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonPrimitive

/** Reads and writes the JSON form of a [WidgetSpec]. */
object SpecJson {
    const val CURRENT_SCHEMA = 1

    private val json = Json {
        classDiscriminator = "type"
        ignoreUnknownKeys = true
        encodeDefaults = false
    }

    fun encode(spec: WidgetSpec): String = json.encodeToString(WidgetSpec.serializer(), spec)

    /** Throws [SpecException] for any text that is not a spec of a version that this code knows. */
    fun decode(text: String): WidgetSpec {
        try {
            val tree = json.parseToJsonElement(text) as? JsonObject
                ?: throw SpecException("A widget spec is a JSON object.")
            val version = tree["schemaVersion"]?.jsonPrimitive?.int ?: CURRENT_SCHEMA
            if (version > CURRENT_SCHEMA) {
                throw SpecException("The widget has schemaVersion $version. This version of Inlay reads up to $CURRENT_SCHEMA.")
            }
            return json.decodeFromJsonElement(WidgetSpec.serializer(), tree)
        } catch (e: SpecException) {
            throw e
        } catch (e: SerializationException) {
            throw SpecException(e.message ?: "The widget spec is not valid.", e)
        } catch (e: IllegalArgumentException) {
            throw SpecException(e.message ?: "The widget spec is not valid.", e)
        }
    }
}
