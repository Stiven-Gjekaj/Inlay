package io.github.stivengjekaj.inlay.sources

import io.github.stivengjekaj.inlay.expr.Value

/** What plays now, from the top media session. [app] is the label of the app that plays. */
data class MediaInfo(val title: String, val artist: String, val album: String, val playing: Boolean, val app: String)

/**
 * Now playing. [permission] tells if the person gave Inlay notification access, which the media sessions need.
 * Without it, or with no session, the source gives media.active false and no texts.
 */
class MediaSource(private val permission: () -> Boolean, private val info: () -> MediaInfo?) : DataSource {
    override val namespace = "media"

    override fun values(): Map<String, Value> {
        val allowed = permission()
        val now = if (allowed) info() else null
        return buildMap {
            put("media.permission", Value.Bool(allowed))
            put("media.active", Value.Bool(now != null))
            put("media.playing", Value.Bool(now?.playing == true))
            if (now != null) {
                put("media.title", Value.Str(now.title))
                put("media.artist", Value.Str(now.artist))
                put("media.album", Value.Str(now.album))
                put("media.app", Value.Str(now.app))
            }
        }
    }
}
