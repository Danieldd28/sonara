package com.sonara.app.localfiles

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocalAudioTest {
    @Test
    fun usesTagsWhenPresent() {
        val song = LocalAudio.songFromTags("content://a/1", "Title", "Artist", "Album", 185_000, "x.mp3")
        assertEquals("local:content://a/1", song.videoId)
        assertEquals("Title", song.title)
        assertEquals("Artist", song.artist)
        assertEquals("Album", song.albumName)
        assertEquals("3:05", song.durationText)
        assertEquals("content://a/1", song.localUri)
    }

    @Test
    fun fallsBackToFileNameAndUnknownArtist() {
        val song = LocalAudio.songFromTags("content://a/2", " ", null, "", null, "My Song.final.flac")
        assertEquals("My Song.final", song.title)
        assertEquals("Unknown artist", song.artist)
        assertNull(song.albumName)
        assertNull(song.durationText)
    }

    @Test
    fun formatsLongDurations() {
        assertEquals("65:07", LocalAudio.formatDuration(3_907_000))
    }
}
