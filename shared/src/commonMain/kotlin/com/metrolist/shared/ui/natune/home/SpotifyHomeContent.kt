/*
 * Adapted from Natune's app/ui/screens/spotifyhome and MuwMx/YumaPlayer at 6eb6438 (GPL-3.0).
 * Only catalog metadata crosses the source switch. Playback stays with the YouTube player.
 */
package com.metrolist.shared.ui.natune.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.album
import com.metrolist.shared.generated.resources.artist
import com.metrolist.shared.generated.resources.close
import com.metrolist.shared.generated.resources.home_load_failed
import com.metrolist.shared.generated.resources.home_switch_source
import com.metrolist.shared.generated.resources.playlist
import com.metrolist.shared.generated.resources.refresh
import com.metrolist.shared.generated.resources.retry
import com.metrolist.shared.generated.resources.spotify_home_empty
import com.metrolist.shared.generated.resources.spotify_home_more_tracks
import com.metrolist.shared.generated.resources.spotify_home_search_hint
import com.metrolist.shared.generated.resources.spotify_sign_in_again
import com.metrolist.shared.generated.resources.youtube_music
import com.metrolist.shared.settings.HomeSource
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.spotifyimport.SpotifyHomeCatalog
import com.metrolist.shared.spotifyimport.SpotifyHomeKind
import com.metrolist.shared.spotifyimport.SpotifyHomeShelf
import com.metrolist.shared.spotifyimport.SpotifyHomeTile
import com.metrolist.shared.spotifyimport.spotifyHomeCatalog
import com.metrolist.shared.ui.components.ContainedLoadingIndicator
import com.metrolist.shared.ui.utils.carouselScroll
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import meow.nyx.spotlib.SpotifyAuthException
import meow.nyx.spotlib.TrackItem
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeMark
import kotlin.time.TimeSource

private val SpotifyHomeFreshness = 5.minutes

class SpotifyHomeState internal constructor() {
    internal var shelves by mutableStateOf<List<SpotifyHomeShelf>?>(null)
    internal var loadedAt: TimeMark? = null
    internal var scrollPosition = 0 to 0
}

@Composable
fun rememberSpotifyHomeState(): SpotifyHomeState = remember(Settings.shared.spotifySession) { SpotifyHomeState() }

@Composable
fun SpotifyHomeContent(
    state: SpotifyHomeState,
    onSearchYouTube: (String) -> Unit,
    login: SpotifyHomeLoginContent,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val catalog = spotifyHomeCatalog ?: return
    val session = Settings.shared.spotifySession
    var revision by remember(state) { mutableIntStateOf(0) }
    var refreshing by remember(state) { mutableStateOf(false) }
    var failed by remember(session) { mutableStateOf(false) }
    var expired by remember(session) { mutableStateOf(false) }
    var signingIn by remember { mutableStateOf(false) }
    var playlist by remember(session) { mutableStateOf<SpotifyHomeTile?>(null) }
    val listState = remember(state) { LazyListState(state.scrollPosition.first, state.scrollPosition.second) }
    LaunchedEffect(state, listState) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }.collect { state.scrollPosition = it }
    }
    LaunchedEffect(state, session, revision) {
        if (revision == 0 && state.loadedAt?.elapsedNow()?.let { it < SpotifyHomeFreshness } == true) return@LaunchedEffect
        refreshing = true
        failed = false
        expired = false
        try {
            val shelves = catalog.shelves(session)
            ensureActive()
            state.shelves = shelves
            state.loadedAt = TimeSource.Monotonic.markNow()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            failed = true
            expired = error is SpotifyAuthException
            if (expired) {
                state.shelves = null
                state.loadedAt = null
            }
        } finally {
            refreshing = false
        }
    }
    Box(modifier.fillMaxSize()) {
        val loaded = state.shelves
        if (!loaded.isNullOrEmpty()) {
            LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = contentPadding) {
                item {
                    Text(stringResource(Res.string.spotify_home_search_hint), Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                }
                items(loaded) { shelf ->
                    NatuneSectionHeader(shelf.title)
                    val state = rememberLazyListState()
                    LazyRow(
                        Modifier.carouselScroll(state),
                        state = state,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(shelf.tiles, key = { it.uri }) { tile ->
                            SpotifyHomeCard(tile) {
                                if (tile.kind == SpotifyHomeKind.PLAYLIST &&
                                    (tile.uri.startsWith("spotify:playlist:") || tile.uri == "spotify:collection:tracks")
                                ) {
                                    playlist = tile
                                } else {
                                    onSearchYouTube(
                                        listOfNotNull(
                                            tile.name,
                                            tile.subtitle.takeIf { tile.kind == SpotifyHomeKind.ALBUM },
                                        ).joinToString(" "),
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    if (failed) {
                        Text(stringResource(Res.string.home_load_failed), Modifier.padding(horizontal = 16.dp))
                    }
                    TextButton(onClick = { revision++ }, enabled = !refreshing) {
                        Text(stringResource(if (failed) Res.string.retry else Res.string.refresh))
                    }
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(contentPadding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (loaded == null && !failed) {
                    ContainedLoadingIndicator()
                } else {
                    Text(stringResource(if (failed) Res.string.home_load_failed else Res.string.spotify_home_empty))
                    if (expired) {
                        TextButton(onClick = { signingIn = true }) { Text(stringResource(Res.string.spotify_sign_in_again)) }
                    }
                    TextButton(onClick = { revision++ }, enabled = !refreshing) { Text(stringResource(Res.string.retry)) }
                    TextButton(onClick = { Settings.shared.homeSource = HomeSource.YOUTUBE.name }) {
                        Text(stringResource(Res.string.home_switch_source, stringResource(Res.string.youtube_music)))
                    }
                }
            }
        }
    }
    if (signingIn) SpotifyHomeLogin(login) { signingIn = false }
    playlist?.let { tile ->
        key(session, tile.uri) {
            SpotifyHomePlaylist(catalog, session, tile, onDismiss = { playlist = null }) { query ->
                playlist = null
                onSearchYouTube(query)
            }
        }
    }
}

@Composable
private fun SpotifyHomeCard(
    tile: SpotifyHomeTile,
    onClick: () -> Unit,
) {
    val shape = if (tile.kind == SpotifyHomeKind.ARTIST) CircleShape else RoundedCornerShape(12.dp)
    Column(
        Modifier
            .width(152.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(bottom = 8.dp),
    ) {
        AsyncImage(tile.image, null, Modifier.size(152.dp).clip(shape), contentScale = ContentScale.Crop)
        Text(tile.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(
            tile.subtitle ?: stringResource(
                when (tile.kind) {
                    SpotifyHomeKind.PLAYLIST -> Res.string.playlist
                    SpotifyHomeKind.ALBUM -> Res.string.album
                    SpotifyHomeKind.ARTIST -> Res.string.artist
                },
            ),
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SpotifyHomePlaylist(
    catalog: SpotifyHomeCatalog,
    session: String,
    tile: SpotifyHomeTile,
    onDismiss: () -> Unit,
    onSearch: (String) -> Unit,
) {
    var tracks by remember { mutableStateOf(emptyList<TrackItem>()) }
    var offset by remember { mutableIntStateOf(0) }
    var next by remember { mutableStateOf<Int?>(null) }
    var retry by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(offset, retry) {
        busy = true
        failed = false
        try {
            val page = catalog.tracks(session, tile.uri, offset)
            tracks = tracks + page.items
            next = page.nextOffset
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            failed = true
        } finally {
            busy = false
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tile.name) },
        text = {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                items(tracks) { track ->
                    val artists = track.artists.joinToString(", ")
                    Column(Modifier.fillMaxWidth().clickable { onSearch("${track.name} $artists".trim()) }.padding(vertical = 8.dp)) {
                        Text(track.name, style = MaterialTheme.typography.titleSmall)
                        if (artists.isNotEmpty()) Text(artists, style = MaterialTheme.typography.bodySmall)
                    }
                }
                item {
                    when {
                        busy -> {
                            ContainedLoadingIndicator()
                        }

                        failed -> {
                            TextButton(onClick = { retry++ }) { Text(stringResource(Res.string.retry)) }
                        }

                        next != null -> {
                            TextButton(
                                onClick = { next?.let { offset = it } },
                            ) { Text(stringResource(Res.string.spotify_home_more_tracks)) }
                        }

                        tracks.isEmpty() -> {
                            Text(stringResource(Res.string.spotify_home_empty))
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.close)) } },
    )
}
