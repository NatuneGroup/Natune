/*
 * Natune (2026)
 * The per-song menu a Natune queue row opens: the shared queue menu, wired to the queue entry it
 * was opened for.
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.kit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.metrolist.shared.ui.player.LocalPlayerPlatform

@Composable
fun NatuneQueueItemMenu(
    scope: NatunePlayerScope,
    entryKey: Long,
    onDismiss: () -> Unit,
) {
    val platform = LocalPlayerPlatform.current
    val viewModel = scope.viewModel
    val download = platform.rememberSongDownloader()
    val song = viewModel.getQueueSong(entryKey)
    if (song == null) {
        LaunchedEffect(entryKey) { onDismiss() }
        return
    }
    val index = scope.queueEntryKeys.indexOf(entryKey)
    val item = scope.queueItems.getOrNull(index)
    platform.QueueMenu(
        song = song,
        durationText = item?.duration?.takeIf { it > 0L }?.let(::makeTimeString),
        isLiked = item?.isLiked == true,
        onDismiss = onDismiss,
        onRemoveFromQueue = if (index != scope.currentQueueIndex) ({ viewModel.removeQueueEntry(entryKey) }) else null,
        onPlayNext = { viewModel.playNextQueueEntry(entryKey) },
        onStartRadio = { viewModel.startRadio(song) },
        onAddToQueue = { viewModel.addQueueEntry(entryKey) },
        onLike = { viewModel.toggleLikeQueueEntry(entryKey) },
        onGoToAlbum =
            song.album?.id?.let { albumId ->
                {
                    scope.actions.collapse()
                    scope.actions.navigateToAlbum(albumId)
                }
            },
        onGoToArtist = { artistId ->
            scope.actions.collapse()
            scope.actions.navigateToArtist(artistId)
        },
        onShare = { viewModel.shareSong(song) },
        onAltShare = { viewModel.copySongLink(song) },
        onDownload = { download(listOf(song)) },
        onNavigateToListenTogether = {
            platform.prepareListenTogetherQueueImport(song.title, listOf(song))
            scope.actions.navigateToListenTogether()
        },
    )
}
