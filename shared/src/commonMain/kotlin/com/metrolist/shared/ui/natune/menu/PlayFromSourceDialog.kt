/*
 * Natune (2026)
 * The player menu's "Play from" chooser, ported from Natune's SongSourceDialog (ui/menu/PlayerMenu.kt): pick which
 * source this song plays from, or search every enabled source and swap only the audio.
 * ArchiveTune (2026) | © Rukamori — github.com/rukamori | Portions © vossgraves — github.com/vossgraves
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.cancel
import com.metrolist.shared.generated.resources.download_source_search
import com.metrolist.shared.generated.resources.download_source_search_hint
import com.metrolist.shared.generated.resources.natune_ic_music
import com.metrolist.shared.generated.resources.natune_music_note
import com.metrolist.shared.generated.resources.natune_play
import com.metrolist.shared.generated.resources.natune_provider_deezer
import com.metrolist.shared.generated.resources.natune_provider_jiosaavn
import com.metrolist.shared.generated.resources.natune_provider_qobuz
import com.metrolist.shared.generated.resources.natune_provider_tidal
import com.metrolist.shared.generated.resources.natune_spotify
import com.metrolist.shared.generated.resources.natune_tune
import com.metrolist.shared.generated.resources.play_from
import com.metrolist.shared.generated.resources.play_from_automatic
import com.metrolist.shared.generated.resources.source_amazon_music
import com.metrolist.shared.generated.resources.source_apple_music
import com.metrolist.shared.generated.resources.source_deezer
import com.metrolist.shared.generated.resources.source_jiosaavn
import com.metrolist.shared.generated.resources.source_modules
import com.metrolist.shared.generated.resources.source_monochrome
import com.metrolist.shared.generated.resources.source_none_ready
import com.metrolist.shared.generated.resources.source_qobuz
import com.metrolist.shared.generated.resources.source_qobuz_backup
import com.metrolist.shared.generated.resources.source_qq_music
import com.metrolist.shared.generated.resources.source_search_filter_all
import com.metrolist.shared.generated.resources.source_search_in_progress
import com.metrolist.shared.generated.resources.source_search_no_matches
import com.metrolist.shared.generated.resources.source_search_no_results
import com.metrolist.shared.generated.resources.source_search_offline
import com.metrolist.shared.generated.resources.source_spotify_stream
import com.metrolist.shared.generated.resources.source_tidal
import com.metrolist.shared.generated.resources.source_youtube
import com.metrolist.shared.model.SearchFilter
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.source.AudioSourceType
import com.metrolist.shared.source.PlaybackSources
import com.metrolist.shared.state.GlobalYouTubeRepository
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.natune.kit.NatuneChipsRow
import com.metrolist.shared.ui.natune.kit.NatuneDefaultDialog
import com.metrolist.shared.youtube.playback.PlaybackNetworkStateStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Results and the search that found them, so a row is never used for a newer query or filter. */
private data class PlayFromSearch(
    val query: String,
    val filter: AudioSourceType?,
    val results: List<PlayFromResult>,
    val completed: Boolean = true,
)

/** One row of the cross-source search; a YouTube row carries its song so it can start a radio. */
private data class PlayFromResult(
    val source: AudioSourceType,
    val trackId: String,
    val title: String,
    val artist: String,
    val thumbnailUrl: String?,
    val durationMs: Long?,
    val qualityLabel: String?,
    val songItem: SongItem? = null,
)

/**
 * Natune's "Play from" dialog for [song]. Picking a source pins it for this song and reloads the song from it; a
 * search result from another source pins that exact track and swaps only the audio; a YouTube result starts a radio.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PlayFromSourceDialog(
    song: SongItem,
    onDismiss: () -> Unit,
    onReloadCurrent: () -> Unit,
    onPlaySong: (SongItem) -> Unit,
) {
    val sources = PlaybackSources.availableSources()
    val searchableSources = PlaybackSources.searchableSources(sources)
    val network by PlaybackNetworkStateStore.state.collectAsState()
    val selected = remember(song.id) { PlaybackSources.override(song.id) }
    val initialSearchQuery =
        remember(song.id) {
            (listOf(song.title) + song.artists.map { it.name }).map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" ")
        }
    var searchMode by rememberSaveable(song.id) { mutableStateOf(false) }
    var searchField by rememberSaveable(song.id, stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue("")) }
    var sourceFilter by rememberSaveable(song.id) { mutableStateOf<AudioSourceType?>(null) }
    LaunchedEffect(searchableSources) { if (sourceFilter !in searchableSources) sourceFilter = null }

    val canSearch = searchMode && network.connected
    val search by produceState(
        initialValue = PlayFromSearch("", null, emptyList()),
        key1 = searchField.text,
        key2 = sourceFilter,
        key3 = canSearch to searchableSources,
    ) {
        val query = searchField.text.trim()
        val filter = sourceFilter
        if (!canSearch || query.length < 2 || (filter != null && filter !in searchableSources)) {
            value = PlayFromSearch(query, filter, emptyList())
            return@produceState
        }
        value = PlayFromSearch(query, filter, emptyList(), completed = false)
        delay(350L)
        val results =
            coroutineScope {
                val chosenSources = searchableSources.filter { filter == null || filter == it }
                val external = async { PlaybackSources.search(query, chosenSources, limit = 8) }
                val songs =
                    if (AudioSourceType.YOUTUBE !in chosenSources) {
                        emptyList()
                    } else {
                        try {
                            withTimeoutOrNull(10_000L) {
                                GlobalYouTubeRepository.instance
                                    .searchFiltered(query, SearchFilter.SONG)
                                    .items
                                    .filterIsInstance<SongItem>()
                            }.orEmpty()
                        } catch (cancellation: CancellationException) {
                            throw cancellation
                        } catch (_: Exception) {
                            emptyList()
                        }
                    }
                songs.map { item ->
                    PlayFromResult(
                        source = AudioSourceType.YOUTUBE,
                        trackId = item.id,
                        title = item.title,
                        artist = item.artists.joinToString(", ") { it.name },
                        thumbnailUrl = item.thumbnail,
                        durationMs = item.duration?.times(1000L),
                        qualityLabel = null,
                        songItem = item,
                    )
                } +
                    external.await().map { hit ->
                        PlayFromResult(
                            source = hit.source,
                            trackId = hit.trackId,
                            title = hit.title,
                            artist = hit.artist,
                            thumbnailUrl = hit.thumbnailUrl,
                            durationMs = hit.durationMs,
                            qualityLabel = hit.qualityLabel,
                        )
                    }
            }
        value = PlayFromSearch(query, filter, results.distinctBy { it.source to it.trackId })
    }
    val results = search.results
    val resultsCurrent = search.completed && search.query == searchField.text.trim() && search.filter == sourceFilter

    NatuneDefaultDialog(
        onDismiss = onDismiss,
        modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
        constrainContentHeight = true,
        buttons = {
            TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(Res.string.cancel))
            }
        },
    ) {
        Column(modifier = Modifier.padding(top = 4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(Res.string.play_from),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    enabled = searchableSources.isNotEmpty() || searchMode,
                    onClick = {
                        searchMode = !searchMode
                        val text = if (searchMode) initialSearchQuery else ""
                        searchField = TextFieldValue(text, TextRange(text.length))
                        if (!searchMode) sourceFilter = null
                    },
                ) {
                    Icon(
                        imageVector = MetrolistIcons.Outlined.Search,
                        contentDescription = stringResource(Res.string.download_source_search),
                        tint = if (searchMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            if (searchMode) {
                OutlinedTextField(
                    value = searchField,
                    onValueChange = { searchField = it },
                    placeholder = { Text(stringResource(Res.string.download_source_search_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                )
                NatuneChipsRow(
                    chips =
                        (
                            listOf<Pair<AudioSourceType?, String>>(null to stringResource(Res.string.source_search_filter_all)) +
                                ChipOrder.map { it to stringResource(it.labelRes()) }
                        ).filter { (source, _) -> source == null || source in searchableSources },
                    currentValue = sourceFilter,
                    onValueUpdate = { sourceFilter = it },
                    icons = buildMap<AudioSourceType?, DrawableResource> { ChipOrder.forEach { put(it, it.iconRes()) } },
                )
                when {
                    !network.connected -> {
                        PlayFromMessage(stringResource(Res.string.source_search_offline))
                    }

                    searchField.text.trim().length < 2 -> {
                        PlayFromMessage(stringResource(Res.string.source_search_no_results))
                    }

                    !resultsCurrent -> {
                        PlayFromMessage(stringResource(Res.string.source_search_in_progress))
                    }

                    results.isEmpty() -> {
                        PlayFromMessage(stringResource(Res.string.source_search_no_matches))
                    }

                    else -> {
                        LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                            items(results, key = { result -> "${result.source.name}:${result.trackId}" }) { result ->
                                SourceSearchResultRow(result, enabled = resultsCurrent) {
                                    val picked = result.songItem
                                    if (picked != null) {
                                        PlaybackSources.setOverride(picked.id, AudioSourceType.YOUTUBE)
                                        onPlaySong(picked)
                                    } else {
                                        PlaybackSources.setOverride(song.id, result.source, result.trackId)
                                        onReloadCurrent()
                                    }
                                    onDismiss()
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            }
                        }
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp).selectableGroup()) {
                    item {
                        SongSourceRow(
                            icon = Res.drawable.natune_tune,
                            label = stringResource(Res.string.play_from_automatic),
                            checked = selected == null,
                            onClick = {
                                PlaybackSources.setOverride(song.id, null)
                                onReloadCurrent()
                                onDismiss()
                            },
                        )
                    }
                    if (sources.isEmpty()) {
                        item { PlayFromMessage(stringResource(Res.string.source_none_ready)) }
                    }
                    items(sources, key = { it.name }) { source ->
                        SongSourceRow(
                            icon = source.iconRes(),
                            label = stringResource(source.labelRes()),
                            checked = selected == source,
                            onClick = {
                                PlaybackSources.setOverride(song.id, source)
                                onReloadCurrent()
                                onDismiss()
                            },
                        )
                    }
                }
            }
        }
    }
}

/** The filter chips in Natune's order. */
private val ChipOrder =
    listOf(
        AudioSourceType.TIDAL,
        AudioSourceType.QOBUZ,
        AudioSourceType.QOBUZ_BACKUP,
        AudioSourceType.DEEZER,
        AudioSourceType.APPLE,
        AudioSourceType.AMAZON,
        AudioSourceType.QQ,
        AudioSourceType.SPOTIFY,
        AudioSourceType.MONOCHROME,
        AudioSourceType.MODULES,
        AudioSourceType.JIOSAAVN,
        AudioSourceType.YOUTUBE,
    )

fun AudioSourceType.labelRes(): StringResource =
    when (this) {
        AudioSourceType.TIDAL -> Res.string.source_tidal
        AudioSourceType.QOBUZ -> Res.string.source_qobuz
        AudioSourceType.QOBUZ_BACKUP -> Res.string.source_qobuz_backup
        AudioSourceType.DEEZER -> Res.string.source_deezer
        AudioSourceType.APPLE -> Res.string.source_apple_music
        AudioSourceType.AMAZON -> Res.string.source_amazon_music
        AudioSourceType.QQ -> Res.string.source_qq_music
        AudioSourceType.SPOTIFY -> Res.string.source_spotify_stream
        AudioSourceType.JIOSAAVN -> Res.string.source_jiosaavn
        AudioSourceType.MONOCHROME -> Res.string.source_monochrome
        AudioSourceType.MODULES -> Res.string.source_modules
        AudioSourceType.YOUTUBE -> Res.string.source_youtube
    }

fun AudioSourceType.iconRes(): DrawableResource =
    when (this) {
        AudioSourceType.TIDAL -> Res.drawable.natune_provider_tidal
        AudioSourceType.QOBUZ, AudioSourceType.QOBUZ_BACKUP -> Res.drawable.natune_provider_qobuz
        AudioSourceType.DEEZER -> Res.drawable.natune_provider_deezer
        AudioSourceType.APPLE, AudioSourceType.QQ, AudioSourceType.AMAZON -> Res.drawable.natune_ic_music
        AudioSourceType.SPOTIFY -> Res.drawable.natune_spotify
        AudioSourceType.JIOSAAVN -> Res.drawable.natune_provider_jiosaavn
        AudioSourceType.MONOCHROME, AudioSourceType.MODULES -> Res.drawable.natune_tune
        AudioSourceType.YOUTUBE -> Res.drawable.natune_play
    }

@Composable
private fun PlayFromMessage(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
    )
}

@Composable
private fun SourceSearchResultRow(
    result: PlayFromResult,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .alpha(if (enabled) 1f else 0.5f)
                .clickable(enabled = enabled, onClick = onClick)
                .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!result.thumbnailUrl.isNullOrBlank()) {
            AsyncImage(
                url = result.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)),
            )
        } else {
            Box(
                modifier =
                    Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(Res.drawable.natune_music_note),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = result.title,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface,
            )
            val subtitle =
                buildString {
                    append(result.artist)
                    result.durationMs?.let { ms ->
                        val totalSec = ms / 1000
                        append(" · ").append(totalSec / 60).append(':').append((totalSec % 60).toString().padStart(2, '0'))
                    }
                }
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        val quality = result.qualityLabel
        if (!quality.isNullOrBlank()) {
            Surface(shape = RoundedCornerShape(4.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                Text(
                    text = quality,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
        }
        Icon(
            painter = painterResource(result.source.iconRes()),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun SongSourceRow(
    icon: DrawableResource,
    label: String,
    checked: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .selectable(selected = checked, role = Role.RadioButton, onClick = onClick)
                .heightIn(min = 48.dp)
                .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = checked, onClick = null)
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.padding(horizontal = 12.dp).size(24.dp),
        )
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}
