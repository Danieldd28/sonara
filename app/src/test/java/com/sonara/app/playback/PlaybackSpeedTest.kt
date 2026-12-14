package com.sonara.app.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackSpeedTest {
    @Test
    fun snapClampsToSupportedRange() {
        assertEquals(PlaybackSpeed.MIN, PlaybackSpeed.snap(0.1f), 0f)
        assertEquals(PlaybackSpeed.MAX, PlaybackSpeed.snap(5f), 0f)
    }

    @Test
    fun snapRoundsToFineStep() {
        assertEquals(1.25f, PlaybackSpeed.snap(1.26f), 0.0001f)
    }

    @Test
    fun snapFallsBackToDefaultForNaN() {
        assertEquals(PlaybackSpeed.DEFAULT, PlaybackSpeed.snap(Float.NaN), 0f)
    }

    @Test
    fun presetsAreAlreadySnappedAndSpanTheRange() {
        assertTrue(PlaybackSpeed.PRESETS.all { PlaybackSpeed.snap(it) == it })
        assertEquals(0.5f, PlaybackSpeed.PRESETS.first(), 0f)
        assertEquals(2.0f, PlaybackSpeed.PRESETS.last(), 0f)
    }
}
