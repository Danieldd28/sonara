package com.sonara.app.lyrics

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LyricsTest {
    private fun result(source: LyricsSource, vararg times: Long) =
        LyricsRepository.Result(source, times.map { LyricLine(it, "line $it") })

    @Test
    fun parseLrcReadsCentisecondStamps() {
        val lines = LrcLib.parseLrc("[00:32.07] first\n[01:05.50] second").filterNot { it.isGap }
        assertEquals(listOf(32_070L, 65_500L), lines.map { it.timeMs })
        assertEquals(listOf("first", "second"), lines.map { it.text })
    }

    @Test
    fun parseLrcExpandsMultipleStamps() {
        val lines = LrcLib.parseLrc("[00:12.00][00:45.00]chorus\n[00:20.00]verse").filterNot { it.isGap }
        assertEquals(listOf(12_000L, 20_000L, 45_000L), lines.map { it.timeMs })
    }

    @Test
    fun pickPrefersSyncedOverEarlierPlain() = runBlocking {
        val plain = result(LyricsSource.LRCLIB, 0)
        val synced = result(LyricsSource.BETTER_LYRICS, 1000)
        val picked = LyricsRepository.pick(listOf(LyricsSource.LRCLIB to { plain }, LyricsSource.BETTER_LYRICS to { synced }))
        assertEquals(synced, picked)
    }

    @Test
    fun pickFallsBackToFirstPlainAndSkipsFailures() = runBlocking {
        val plain = result(LyricsSource.YOUTUBE_MUSIC, 0)
        val picked = LyricsRepository.pick(
            listOf(LyricsSource.BETTER_LYRICS to { error("boom") }, LyricsSource.YOUTUBE_MUSIC to { plain }),
        )
        assertEquals(plain, picked)
    }

    @Test
    fun pickReturnsNullWhenNothingFound() = runBlocking {
        assertNull(LyricsRepository.pick(listOf(LyricsSource.LRCLIB to { null })))
    }
}
