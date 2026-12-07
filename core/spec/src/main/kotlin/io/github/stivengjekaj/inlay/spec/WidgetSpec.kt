package io.github.stivengjekaj.inlay.spec

import kotlinx.serialization.Serializable

/** A widget design. [designWidth] and [designHeight] are in design units (dp). */
@Serializable
data class WidgetSpec(
    val schemaVersion: Int = SpecJson.CURRENT_SCHEMA,
    val id: String,
    val name: String,
    val designWidth: Float,
    val designHeight: Float,
    val layers: List<Layer>
)
