package io.github.stivengjekaj.inlay.share

import kotlinx.serialization.Serializable

/** The facts about a shared widget: who made it, and its license. */
@Serializable
data class Meta(
    val name: String,
    val author: String = "",
    val license: String = DEFAULT_LICENSE,
    val created: String = "",
    val app: String = "Inlay"
) {
    companion object {
        const val DEFAULT_LICENSE = "CC BY-NC 4.0"
    }
}
