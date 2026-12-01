package com.metrolist.android.ui.menu

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.metrolist.android.playback.DownloadQueueState
import com.metrolist.android.playback.SongDownloadManager
import com.metrolist.android.playback.isRunnable
import com.metrolist.shared.model.PlaylistItem
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.ui.menu.MediaDownloadState
import com.metrolist.shared.ui.natune.screens.NatuneMediaDetailDownload
import org.koin.compose.koinInject

/** The download button in the playlist header, backed by the same [action] as the playlist menu. */
@Composable
internal fun rememberPlaylistHeaderDownload(
    playlist: PlaylistItem,
    songs: List<SongItem>,
    downloadedSongIds: Set<String>,
    action: MediaDownloadAction,
): NatuneMediaDetailDownload {
    val downloadManager: SongDownloadManager = koinInject()
    val requests by downloadManager.requests.collectAsState()
    val songIds = remember(songs) { songs.mapTo(mutableSetOf()) { it.id } }
    val pending =
        remember(requests, songIds) {
            requests.filter { it.song.id in songIds && (it.state.isRunnable || it.state == DownloadQueueState.PAUSED) }
        }
    if (pending.isEmpty()) {
        return NatuneMediaDetailDownload(
            state = if (action.isDownloaded) MediaDownloadState.DOWNLOADED else MediaDownloadState.NOT_DOWNLOADED,
            onClick = action.invoke,
        )
    }
    val partial =
        pending.sumOf { request ->
            val total = request.totalBytes ?: 0L
            if (total > 0L) (request.downloadedBytes.toDouble() / total).coerceIn(0.0, 1.0) else 0.0
        }
    val finished = songIds.count { it in downloadedSongIds }
    return NatuneMediaDetailDownload(
        state = MediaDownloadState.DOWNLOADING,
        progress = ((finished + partial) / songIds.size).toFloat().coerceIn(0f, 1f),
        onClick = {
            // A tracked playlist downloads its missing songs again, so stop tracking it first.
            downloadManager.stopTrackingPlaylist(playlist.id)
            pending.forEach { downloadManager.cancel(it.song) }
        },
    )
}
