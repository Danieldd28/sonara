package com.sonara.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sonara.app.innertube.YtMusicRepository
import com.sonara.app.model.CARD_ART_PX
import com.sonara.app.model.HomeShelf
import com.sonara.app.model.SearchFilter
import com.sonara.app.model.SearchResult
import com.sonara.app.model.ShelfItem
import com.sonara.app.model.Song
import com.sonara.app.model.artworkAt

private val SEARCH_FILTERS = SearchFilter.entries.filterNot { it.requiresAuth }

fun ShelfItem.toSong(): Song? = videoId?.let { Song(it, title, subtitle, thumbnailUrl, isVideo = isVideo) }

@Composable
fun Shelf(shelf: HomeShelf, onItem: (ShelfItem) -> Unit) {
    Column(Modifier.padding(vertical = 8.dp)) {
        Text(shelf.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 16.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 12.dp)) {
            items(shelf.items) { item ->
                Column(Modifier.padding(4.dp).clickable { onItem(item) }) {
                    Art(item.thumbnailUrl.artworkAt(CARD_ART_PX), 120)
                    Text(item.title, maxLines = 1, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun HomeScreen(shelfClick: (ShelfItem) -> Unit) {
    val feed by loadState(Unit) { YtMusicRepository.home() }
    Loaded(feed) { home ->
        LazyColumn(Modifier.fillMaxSize()) { items(home.shelves) { Shelf(it, shelfClick) } }
    }
}

@Composable
fun SearchScreen(env: UiEnv, openBrowse: (String, String) -> Unit) {
    var query by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(SearchFilter.ALL) }
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(8.dp), singleLine = true, label = { Text("Search YouTube Music") })
        Button({ submitted = query }, Modifier.padding(horizontal = 8.dp), enabled = query.isNotBlank()) { Text("Search") }
        LazyRow(contentPadding = PaddingValues(8.dp)) {
            items(SEARCH_FILTERS) { FilterChip(it == filter, { filter = it }, { Text(it.label) }, Modifier.padding(end = 6.dp)) }
        }
        if (submitted.isNotBlank()) SearchResults(env, submitted, filter, openBrowse)
    }
}

@Composable
private fun SearchResults(env: UiEnv, query: String, filter: SearchFilter, openBrowse: (String, String) -> Unit) {
    val page by loadState(query to filter) { YtMusicRepository.searchPage(query, filter) }
    Loaded(page) { result ->
        val tracks = result.rows.mapNotNull { (it as? SearchResult.Track)?.song ?: (it as? SearchResult.TopTrack)?.song }
        LazyColumn {
            items(result.rows) { row ->
                when (row) {
                    is SearchResult.Browse -> ListItem(
                        headlineContent = { Text(row.item.title, maxLines = 1) },
                        supportingContent = { Text(row.item.subtitle, maxLines = 1) },
                        leadingContent = { Art(row.item.thumbnailUrl.artworkAt(CARD_ART_PX)) },
                        modifier = Modifier.clickable { openBrowse(row.item.browseId, row.item.title) },
                    )
                    is SearchResult.Track -> env.songRow(row.song) { env.queue.playNow(tracks, tracks.indexOf(row.song)) }
                    is SearchResult.TopTrack -> env.songRow(row.song) { env.queue.playNow(tracks, tracks.indexOf(row.song)) }
                }
            }
        }
    }
}

@Composable
fun DetailScreen(env: UiEnv, browseId: String, title: String, openBrowse: (String, String) -> Unit) {
    val page by loadState(browseId) { loadDetail(browseId) }
    Loaded(page) { detail ->
        LazyColumn(Modifier.fillMaxSize()) {
            item { Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(16.dp)) }
            item {
                Row(Modifier.padding(horizontal = 16.dp)) {
                    Button({ env.queue.playNow(detail.songs) }, enabled = detail.songs.isNotEmpty()) { Text("Play all") }
                }
            }
            items(detail.songs) { song -> env.songRow(song) { env.queue.playNow(detail.songs, detail.songs.indexOf(song)) } }
            items(detail.sections) { shelf ->
                Shelf(shelf) { item -> item.toSong()?.let { env.queue.playNow(listOf(it)) } ?: item.browseId?.let { openBrowse(it, item.title) } }
            }
        }
    }
}

private class Detail(val songs: List<Song>, val sections: List<HomeShelf>)

private suspend fun loadDetail(browseId: String): Result<Detail> =
    if (browseId.startsWith("UC")) YtMusicRepository.artistPage(browseId).map { Detail(it.songs, it.sections) }
    else YtMusicRepository.browseSongs(browseId).map { Detail(it.songs, emptyList()) }
