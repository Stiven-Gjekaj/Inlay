package io.github.stivengjekaj.inlay.sources

import io.github.stivengjekaj.inlay.expr.Value
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaSourceTest {
    @Test
    fun playingInfo() {
        val v = MediaSource({ true }, { MediaInfo("Blue in Green", "Miles Davis", "Kind of Blue", playing = true, app = "Music") }).values()
        assertEquals(Value.Bool(true), v["media.permission"])
        assertEquals(Value.Bool(true), v["media.active"])
        assertEquals(Value.Str("Blue in Green"), v["media.title"])
        assertEquals(Value.Str("Miles Davis"), v["media.artist"])
        assertEquals(Value.Str("Kind of Blue"), v["media.album"])
        assertEquals(Value.Bool(true), v["media.playing"])
        assertEquals(Value.Str("Music"), v["media.app"])
    }

    @Test
    fun noSessionGivesInactive() {
        val v = MediaSource({ true }, { null }).values()
        assertEquals(Value.Bool(true), v["media.permission"])
        assertEquals(Value.Bool(false), v["media.active"])
        assertEquals(Value.Bool(false), v["media.playing"])
        assertNull(v["media.title"])
    }

    @Test
    fun noAccessGivesNoPermission() {
        val v = MediaSource({ false }, { MediaInfo("x", "y", "z", true, "a") }).values()
        assertEquals(Value.Bool(false), v["media.permission"])
        assertEquals(Value.Bool(false), v["media.active"])
        assertNull(v["media.title"])
    }
}
