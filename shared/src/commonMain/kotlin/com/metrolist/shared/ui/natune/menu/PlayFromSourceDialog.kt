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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.cancel
import com.metrolist.shared.generated.resources.download_source_search
import com.metrolist.shared.generated.resources.download_source_search_hint
import com.metrolist.shared.generated.resources.flamingo_quality_unverified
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
import com.metrolist.shared.generated.resources.quality_badge_aac
import com.metrolist.shared.generated.resources.quality_badge_lossless
import com.metrolist.shared.generated.resources.quality_badge_saavn
import com.metrolist.shared.generated.resources.source_apple_music
import com.metrolist.shared.generated.resources.source_deezer
import com.metrolist.shared.generated.resources.source_jiosaavn
import com.metrolist.shared.generated.resources.source_qobuz
import com.metrolist.shared.generated.resources.source_qq_music
import com.metrolist.shared.generated.resources.source_search_filter_all
import com.metrolist.shared.generated.resources.source_search_no_backend
import com.metrolist.shared.generated.resources.source_search_no_results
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Results and the search that found them, so a row is never used for a newer query or filter. */
private data class PlayFromSearch(
    val query: String,
    val filter: AudioSourceType?,
    val results: List<PlayFromResult>,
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
    val sources = remember { PlaybackSources.availableSources() }
    val selected = remember(song.id) { PlaybackSources.override(song.id) }
    val initialSearchQuery =
        remember(song.id) {
            (listOf(song.title) + song.artists.map { it.name }).map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" ")
        }
    var searchMode by rememberSaveable { mutableStateOf(false) }
    var searchField by remember { mutableStateOf(TextFieldValue("")) }
    var sourceFilter by rememberSaveable { mutableStateOf<AudioSourceType?>(null) }
    LaunchedEffect(sources) { if (sourceFilter !in sources) sourceFilter = null }

    val aacLabel = stringResource(Res.string.quality_badge_aac)
    val saavnLabel = stringResource(Res.string.quality_badge_saavn)
    val declaredLosslessLabel =
        stringResource(Res.string.flamingo_quality_unverified, stringResource(Res.string.quality_badge_lossless))
    val noResultsText = stringResource(Res.string.source_search_no_results)
    val noBackendText = stringResource(Res.string.source_search_no_backend)

    val searchableSources = remember { setOf(AudioSourceType.YOUTUBE) + PlaybackSources.registered.value.keys }
    val backendMissing = sourceFilter != null && sourceFilter !in searchableSources

    val search by produceState(
        initialValue = PlayFromSearch("", null, emptyList()),
        key1 = searchField.text,
        key2 = sourceFilter,
        key3 = searchMode to sources,
    ) {
        val query = searchField.text
        val filter = sourceFilter
        if (!searchMode || query.length < 2 || backendMissing) {
            value = PlayFromSearch(query, filter, emptyList())
            return@produceState
        }
        delay(350L)
        val out = mutableListOf<PlayFromResult>()
        if (AudioSourceType.YOUTUBE in sources && (filter == null || filter == AudioSourceType.YOUTUBE)) {
            val songs =
                try {
                    GlobalYouTubeRepository.instance
                        .searchFiltered(query, SearchFilter.SONG)
                        .items
                        .filterIsInstance<SongItem>()
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    emptyList()
                }
            songs.forEach { item ->
                out +=
                    PlayFromResult(
                        source = AudioSourceType.YOUTUBE,
                        trackId = item.id,
                        title = item.title,
                        artist = item.artists.joinToString(", ") { it.name },
                        thumbnailUrl = item.thumbnail,
                        durationMs = item.duration?.times(1000L),
                        qualityLabel = aacLabel,
                        songItem = item,
                    )
            }
        }
        val others = sources.filter { it != AudioSourceType.YOUTUBE && (filter == null || filter == it) }
        PlaybackSources.search(query, others, limit = 8).forEach { hit ->
            out +=
                PlayFromResult(
                    source = hit.source,
                    trackId = hit.trackId,
                    title = hit.title,
                    artist = hit.artist,
                    thumbnailUrl = hit.thumbnailUrl,
                    durationMs = hit.durationMs,
                    qualityLabel =
                        when (hit.source) {
                            AudioSourceType.JIOSAAVN -> saavnLabel
                            AudioSourceType.TIDAL, AudioSourceType.QOBUZ -> declaredLosslessLabel
                            else -> hit.qualityLabel
                        },
                )
        }
        value = PlayFromSearch(query, filter, out)
    }
    val results = search.results
    // Older rows stay visible but cannot be picked until the current search returns.
    val resultsCurrent = search.query == searchField.text && search.filter == sourceFilter

    NatuneDefaultDialog(
        onDismiss = onDismiss,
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
                        ).filter { (source, _) -> source == null || source in sources },
                    currentValue = sourceFilter,
                    onValueUpdate = { sourceFilter = it },
                    icons = buildMap<AudioSourceType?, DrawableResource> { ChipOrder.forEach { put(it, it.iconRes()) } },
                )
                when {
                    backendMissing -> {
                        PlayFromMessage(noBackendText)
                    }

                    searchField.text.length < 2 || results.isEmpty() -> {
                        PlayFromMessage(noResultsText)
                    }

                    else -> {
                        LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                            items(results, key = { result -> "${result.source.name}:${result.trackId}" }) { result ->
                                SourceSearchResultRow(result, enabled = resultsCurrent) {
                                    val picked = result.songItem
                                    if (picked != null) {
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
                // "Automatic" clears the pin so the song follows the preferred source order.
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
                sources.forEach { source ->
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

/** The filter chips in Natune's order. */
private val ChipOrder =
    listOf(
        AudioSourceType.TIDAL,
        AudioSourceType.QOBUZ,
        AudioSourceType.DEEZER,
        AudioSourceType.APPLE,
        AudioSourceType.QQ,
        AudioSourceType.SPOTIFY,
        AudioSourceType.JIOSAAVN,
        AudioSourceType.YOUTUBE,
    )

fun AudioSourceType.labelRes(): StringResource =
    when (this) {
        AudioSourceType.TIDAL -> Res.string.source_tidal
        AudioSourceType.QOBUZ -> Res.string.source_qobuz
        AudioSourceType.DEEZER -> Res.string.source_deezer
        AudioSourceType.APPLE -> Res.string.source_apple_music
        AudioSourceType.QQ -> Res.string.source_qq_music
        AudioSourceType.SPOTIFY -> Res.string.source_spotify_stream
        AudioSourceType.JIOSAAVN -> Res.string.source_jiosaavn
        AudioSourceType.YOUTUBE -> Res.string.source_youtube
    }

fun AudioSourceType.iconRes(): DrawableResource =
    when (this) {
        AudioSourceType.TIDAL -> Res.drawable.natune_provider_tidal
        AudioSourceType.QOBUZ -> Res.drawable.natune_provider_qobuz
        AudioSourceType.DEEZER -> Res.drawable.natune_provider_deezer
        AudioSourceType.APPLE, AudioSourceType.QQ -> Res.drawable.natune_ic_music
        AudioSourceType.SPOTIFY -> Res.drawable.natune_spotify
        AudioSourceType.JIOSAAVN -> Res.drawable.natune_provider_jiosaavn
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
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = checked, onClick = onClick)
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.padding(horizontal = 12.dp).size(24.dp),
        )
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}
