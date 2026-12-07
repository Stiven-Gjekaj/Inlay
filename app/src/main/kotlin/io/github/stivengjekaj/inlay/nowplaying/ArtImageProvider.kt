package io.github.stivengjekaj.inlay.nowplaying

import android.graphics.Bitmap
import io.github.stivengjekaj.inlay.render.ImageProvider

/** The album art for the asset media:art, and the pictures of [files] for all other assets. */
class ArtImageProvider(private val files: ImageProvider) : ImageProvider {
    override fun image(asset: String): Bitmap? = if (asset == NowPlaying.ART_ASSET) NowPlaying.art else files.image(asset)
}
