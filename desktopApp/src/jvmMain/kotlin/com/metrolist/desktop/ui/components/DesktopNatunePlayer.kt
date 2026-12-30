package com.metrolist.desktop.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import com.metrolist.desktop.deviceconnect.DesktopDeviceConnect
import com.metrolist.desktop.state.app.AppState
import com.metrolist.desktop.state.playback.ListenTogetherState
import com.metrolist.desktop.state.playback.PlayerState
import com.metrolist.desktop.storage.DownloadManager
import com.metrolist.innertubex.extraction.ContentHints
import com.metrolist.shared.api.musicvideo.MusicVideoResolver
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.playback.LocalPlayerSession
import com.metrolist.shared.repository.LyricsRepository
import com.metrolist.shared.settings.MusicVideoQuality
import com.metrolist.shared.settings.targetHeight
import com.metrolist.shared.ui.components.EXPANDED_ANCHOR
import com.metrolist.shared.ui.components.rememberBottomSheetState
import com.metrolist.shared.ui.mobile.MobilePlayerPlatform
import com.metrolist.shared.ui.playback.LocalPlaybackController
import com.metrolist.shared.ui.playback.PlaybackControllerPlayerSession
import com.metrolist.shared.ui.player.LocalPlayerPlatform
import com.metrolist.shared.ui.player.PlayerScreen
import com.metrolist.shared.ui.theme.getGradientColors
import com.metrolist.shared.viewmodels.PlayerArtworkColors
import com.metrolist.shared.viewmodels.PlayerPlatformServices
import com.metrolist.shared.viewmodels.PlayerViewModel
import com.metrolist.shared.youtube.extraction.models.toContentHints
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.mp.KoinPlatform

/** The phone's player screen with Natune's player styles, for a window taller than it is wide. */
@Composable
internal fun DesktopNatunePlayer(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val playbackController = LocalPlaybackController.current
    val platformContext = LocalPlatformContext.current
    val scope = rememberCoroutineScope()
    val playerSession = remember(playbackController, scope) { PlaybackControllerPlayerSession(playbackController, scope) }
    val playerPlatform =
        remember {
            MobilePlayerPlatform(
                database = KoinPlatform.getKoin().get<MusicDatabase>(),
                onDownloadSongs = { songs -> songs.forEach(DownloadManager::download) },
                onRemoveDownloads = { songIds -> DownloadManager.deleteDownloads(songIds) },
                onAddToPlaylist = { songs -> PlayerState.showAddToPlaylistSongs = songs },
                listenTogether = ListenTogetherState.listenTogetherManager,
                touchExplorationEnabled = false,
                shareLyrics = { null },
                lyricsFilePicker = { onPicked -> rememberLyricsFilePicker(onPicked) },
                deviceConnect = DesktopDeviceConnect.manager,
                supportsCasting = true,
            )
        }
    val viewModel =
        remember(playerSession, scope) {
            val koin = KoinPlatform.getKoin()
            PlayerViewModel(
                playerConnection = playerSession,
                imageLoader = SingletonImageLoader.get(platformContext),
                platformContext = platformContext,
                platform = DesktopPlayerPlatformServices,
                lyricsRepository = koin.get<LyricsRepository>(),
                animatedArtworkService = AppState.animatedArtworkService,
                musicVideoResolver = koin.get<MusicVideoResolver>(),
                viewModelScope = scope,
            )
        }
    CompositionLocalProvider(
        LocalPlayerSession provides playerSession,
        LocalPlayerPlatform provides playerPlatform,
    ) {
        BoxWithConstraints(modifier.fillMaxSize()) {
            val sheetState = rememberBottomSheetState(dismissedBound = 0.dp, expandedBound = maxHeight, initialAnchor = EXPANDED_ANCHOR)
            PlayerScreen(viewModel = viewModel, bottomSheetState = sheetState, onClose = onClose)
        }
    }
}

private object DesktopPlayerPlatformServices : PlayerPlatformServices {
    override suspend fun extractArtworkColors(
        songId: String,
        thumbnailUrl: String,
    ): PlayerArtworkColors? {
        val seed =
            try {
                withContext(Dispatchers.IO) { loadArtworkTheme(PlatformContext.INSTANCE, thumbnailUrl) }.seedColor
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                return null
            }
        return PlayerArtworkColors(dominant = seed, gradient = getGradientColors(seed))
    }

    // Desktop has no share sheet, so sharing copies the text.
    override fun shareText(text: String) {
        AppState.copyToClipboard(text)
    }

    override fun copyText(text: String): Boolean {
        AppState.copyToClipboard(text)
        // AppState reports asynchronous clipboard completion instead of claiming success here.
        return false
    }

    override suspend fun spotifyCanvas(
        title: String,
        artist: String,
        album: String?,
        durationMs: Long?,
        primaryArtist: String?,
        videoId: String?,
    ): String? =
        AppState.directCanvasProvider.getSpotifyCanvas(
            title = title,
            artist = artist,
            album = album,
            duration = durationMs,
            primaryArtist = primaryArtist,
            videoId = videoId,
        )

    override fun musicVideoCanvasHints(
        song: SongItem,
        quality: MusicVideoQuality,
    ): ContentHints = song.toContentHints().let { it.copy(maxVideoHeight = quality.targetHeight ?: it.maxVideoHeight) }
}
