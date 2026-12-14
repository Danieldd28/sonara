package com.sonara.app.lyrics

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

object LyricsRepository {

    data class Result(val source: LyricsSource, val lines: List<LyricLine>)

    suspend fun lyrics(
        videoId: String,
        title: String,
        artist: String,
        durationMs: Long,
        album: String? = null,
    ): Result? = coroutineScope {
        val searchTitle = title.forLyricsSearch()
        val searchArtist = artist.artistForLyricsSearch()
        val racing = LyricsSource.entries.map { source ->
            source to async(Dispatchers.IO) {
                runCatching { fetch(source, videoId, searchTitle, searchArtist, durationMs, album) }
                    .getOrNull()
                    ?.let { Result(source, it.withBackgroundVocals()) }
            }
        }
        try {
            pick(racing.map { (source, job) -> source to suspend { job.await() } })
        } finally {
            racing.forEach { it.second.cancel() }
        }
    }

    internal suspend fun pick(racing: List<Pair<LyricsSource, suspend () -> Result?>>): Result? {
        var plain: Result? = null
        for ((_, await) in racing) {
            val found = runCatching { await() }.getOrNull() ?: continue
            if (found.lines.any { it.timeMs > 0 }) return found
            if (plain == null) plain = found
        }
        return plain
    }

    private suspend fun fetch(
        source: LyricsSource,
        videoId: String,
        title: String,
        artist: String,
        durationMs: Long,
        album: String?,
    ): List<LyricLine>? = when (source) {
        LyricsSource.BETTER_LYRICS -> BetterLyrics.lyrics(title, artist, durationMs, album)
        LyricsSource.YOUTUBE_MUSIC -> YouTubeMusicLyrics.lyrics(videoId)
        LyricsSource.LRCLIB -> LrcLib.lyrics(title, artist, durationMs)
    }
}
