package com.sonara.app.innertube

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Test

class InnertubeParserTest {
    private fun suggestion(vararg runs: String) =
        """{ "searchSuggestionRenderer": { "suggestion": { "runs": [ ${runs.joinToString(",") { """{ "text": "$it" }""" }} ] } } }"""

    private fun row(videoId: String, setVideoId: String) = """
        { "musicResponsiveListItemRenderer": {
          "playlistItemData": { "videoId": "$videoId", "playlistSetVideoId": "$setVideoId" },
          "flexColumns": [
            { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [ { "text": "Song $videoId" } ] } } },
            { "musicResponsiveListItemFlexColumnRenderer": { "text": { "runs": [ { "text": "Artist" } ] } } }
          ]
        } }"""

    @Test
    fun suggestionsJoinRunsIntoQueryStrings() {
        val response = Json.parseToJsonElement(
            """{ "contents": [ { "searchSuggestionsSectionRenderer": { "contents": [ ${suggestion("radiohead")}, ${suggestion("radiohead", " creep")} ] } } ] }""",
        ).jsonObject
        assertEquals(listOf("radiohead", "radiohead creep"), InnertubeParser.parseSearchSuggestions(response))
    }

    @Test
    fun appendedContinuationPageReadsAsNextRows() {
        val page = Json.parseToJsonElement(
            """
            { "onResponseReceivedActions": [ { "appendContinuationItemsAction": { "continuationItems": [
              ${row("aaaaaaaaaaa", "SET1")}, ${row("bbbbbbbbbbb", "SET2")},
              { "continuationItemRenderer": { "continuationEndpoint": { "continuationCommand": { "token": "PAGE3" } } } }
            ] } } ] }
            """,
        )
        val shelf = InnertubeParser.parsePlaylistShelf(page)!!
        assertEquals(listOf("SET1", "SET2"), shelf.songs.map { it.setVideoId })
        assertEquals("PAGE3", shelf.continuation)
    }

    @Test
    fun songRowsMapToSongsWithTitle() {
        val songs = InnertubeParser.collectSongsDeep(Json.parseToJsonElement("""{ "contents": [ ${row("ccccccccccc", "S")} ] }"""))
        assertEquals(listOf("ccccccccccc"), songs.map { it.videoId })
        assertEquals("Song ccccccccccc", songs.single().title)
    }

    @Test
    fun continuationTokenIsNullWithoutRenderer() {
        assertEquals(null, InnertubeParser.continuationToken(Json.parseToJsonElement("""{ "contents": [] }""")))
    }
}
