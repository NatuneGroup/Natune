/*
 * Natune (2026)
 * What every ported Natune player style receives from the shared player: the current track, the
 * live player session and view model, and the host's navigation and sheet actions. It stands in for
 * the Android app's PlayerConnection, NavController, MenuState and BottomSheetState.
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.kit

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.playback.PlayerSession
import com.metrolist.shared.settings.NatunePlayerBackgroundStyle
import com.metrolist.shared.ui.player.CanvasLayers
import com.metrolist.shared.ui.player.LocalPlayerPlatform
import com.metrolist.shared.viewmodels.PlayerViewModel
import com.metrolist.shared.viewmodels.PlayerViewModel.PlayerUiState
import com.metrolist.shared.viewmodels.PlayerViewModel.QueueItemUiModel
import com.metrolist.shared.viewmodels.PlayerViewModel.SongUiModel

/** The host's actions, in the vocabulary of the Android player the styles were written against. */
@Stable
class NatunePlayerHostActions(
    val collapse: () -> Unit,
    val togglePlayPause: () -> Unit,
    val skipToNext: () -> Unit,
    val skipToPrevious: () -> Unit,
    /** Moves the scrub position while a seek bar is dragged; nothing is sent to the player yet. */
    val seek: (Long) -> Unit,
    /** Commits the scrub position to the player. */
    val seekFinished: () -> Unit,
    /** Seeks straight to a position, for taps on lyrics and timestamps. */
    val seekTo: (Long) -> Unit,
    val toggleLike: () -> Unit,
    val toggleShuffle: () -> Unit,
    val cycleRepeat: () -> Unit,
    val toggleLyrics: () -> Unit,
    val openQueue: () -> Unit,
    val showMenu: () -> Unit,
    val showSongDetails: () -> Unit,
    val showLyricsMenu: () -> Unit,
    val showSleepTimer: () -> Unit,
    val share: () -> Unit,
    val openCast: () -> Unit,
    val enterAod: () -> Unit,
    val navigateToArtist: (String) -> Unit,
    val navigateToAlbum: (String) -> Unit,
    val playQueueEntry: (Long) -> Unit,
    val removeQueueEntry: (Long) -> Unit,
    val moveQueueEntry: (from: Long, to: Long) -> Unit,
    val addToPlaylist: () -> Unit,
    val navigateToListenTogether: () -> Unit,
    /** Opens an app section from the player; null where the host has no section navigation. */
    val navigateToSection: ((NatuneSection) -> Unit)?,
)

/** One frame of the shared player, as a Natune style reads it. */
@Stable
class NatunePlayerScope(
    val song: SongUiModel,
    val uiState: PlayerUiState,
    val viewModel: PlayerViewModel,
    val session: PlayerSession,
    val isPlaying: Boolean,
    val isLoading: Boolean,
    val positionProvider: () -> Long,
    /** The position under the user's finger while a seek bar is dragged, else null. */
    val sliderPosition: Long?,
    val durationMs: Long,
    val isLiked: Boolean,
    val quality: StreamQuality?,
    val volume: Float,
    val onVolumeChange: (Float) -> Unit,
    val sleepTimerActive: Boolean,
    val isCasting: Boolean,
    val supportsCasting: Boolean,
    val dominantColor: Color,
    val gradientColors: List<Color>,
    val backgroundStyle: NatunePlayerBackgroundStyle,
    /** The app section showing behind the player, where the host tracks one. */
    val currentSection: NatuneSection?,
    val actions: NatunePlayerHostActions,
) {
    val title: String get() = song.title
    val artistNames: String get() = song.artists.joinToString(", ") { it.name }
    val artworkUrl: String? get() = song.displayThumbnail
    val isShuffleOn: Boolean get() = uiState.isShuffleOn
    val repeatMode: Int get() = uiState.repeatMode
    val queueItems: List<QueueItemUiModel> get() = uiState.queueItems
    val queueEntryKeys: List<Long> get() = uiState.queueEntryKeys
    val currentQueueIndex: Int get() = uiState.currentQueueIndex
    val lyrics: List<LyricsEntry> get() = uiState.lyrics
    val isLyricsVisible: Boolean get() = uiState.isLyricsVisible
    val isLive: Boolean get() = uiState.isLive

    /** Previous restarts the track when there is nothing before it, so it is always available. */
    val canSkipPrevious: Boolean get() = true

    val canSkipNext: Boolean
        get() = currentQueueIndex in 0 until queueItems.lastIndex || repeatMode != REPEAT_MODE_OFF

    val nextItem: QueueItemUiModel? get() = queueItems.getOrNull(currentQueueIndex + 1)
}

/**
 * The animated artwork (Spotify canvas, Apple Music motion cover or music-video loop) of [song],
 * drawn with the shared player's canvas layers. [onShowingChange] reports when the animation has
 * actually replaced the still artwork underneath, which is when a style fades its still out.
 */
@Composable
fun NatuneCanvasArtwork(
    song: SongUiModel?,
    isPlaying: Boolean,
    visible: Boolean,
    modifier: Modifier = Modifier,
    preferTall: Boolean = false,
    onShowingChange: (Boolean) -> Unit = {},
) {
    val platform = LocalPlayerPlatform.current
    val layers = remember { CanvasLayers() }
    val layer = if (visible) layers.select(song, platform, preferTall = preferTall) else null
    val showing = layer != null && layers.isVisible
    val currentOnShowingChange = rememberUpdatedState(onShowingChange)
    LaunchedEffect(showing) { currentOnShowingChange.value(showing) }
    if (layer != null) {
        Box(modifier) {
            layers.Render(current = layer, playing = isPlaying, modifier = Modifier.matchParentSize())
        }
    }
}

/** True when [song] has an animated artwork the canvas layers can play. */
@Composable
fun rememberHasCanvas(song: SongUiModel?): Boolean {
    val platform = LocalPlayerPlatform.current
    val layers = remember { CanvasLayers() }
    return layers.select(song, platform) != null
}
