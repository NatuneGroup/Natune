/*
 * Natune (2026)
 * Natune KMP player host: dispatches every ported Natune player design, its backdrop,
 * and the always-on display surface.
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.settings.NatunePlayerBackgroundStyle
import com.metrolist.shared.settings.NatunePlayerDesignStyle
import com.metrolist.shared.settings.NatuneSliderStyle

/**
 * Renders the Natune player for [style] on top of the shared player surface.
 * Position is passed as a [State] so only this composable recomposes while playing.
 */
@Composable
fun NatunePlayerHost(
    style: NatunePlayerDesignStyle,
    title: String,
    artist: String,
    album: String?,
    artworkUrl: String?,
    queueTitle: String?,
    nextSongTitle: String?,
    dominantColor: Color,
    gradientColors: List<Color>,
    isPlaying: Boolean,
    isLoading: Boolean,
    isLive: Boolean,
    isLiked: Boolean,
    isShuffleOn: Boolean,
    repeatMode: Int,
    isLyricsVisible: Boolean,
    isCasting: Boolean,
    supportsCasting: Boolean,
    sleepTimerActive: Boolean,
    position: State<Long>,
    durationMs: Long,
    lyrics: List<LyricsEntry>,
    sliderStyle: NatuneSliderStyle,
    backgroundStyle: NatunePlayerBackgroundStyle,
    artworkCornerRadiusDp: Float,
    showLyricsButton: Boolean,
    showNextUpHint: Boolean,
    vinylSpin: Boolean,
    onClose: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Float) -> Unit,
    onToggleLike: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onToggleLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onShowMenu: () -> Unit,
    onShowSleepTimer: () -> Unit,
    onShare: () -> Unit,
    onOpenCast: () -> Unit,
    onArtistClick: () -> Unit,
    onAlbumClick: () -> Unit,
    modifier: Modifier = Modifier,
    artworkSwipeModifier: Modifier = Modifier,
    artworkOverlay: @Composable (Modifier) -> Unit = {},
) {
    val positionMs = position.value.coerceAtLeast(0L)
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    val currentLyricLine =
        remember(lyrics, positionMs) {
            lyrics.lastOrNull { it.time <= positionMs && it.text.isNotBlank() }?.text
        }
    var showAod by rememberSaveable { mutableStateOf(false) }

    val state =
        NatunePlayerRenderState(
            songId = title,
            title = title.ifBlank { artist },
            artist = artist,
            album = album,
            artworkUrl = artworkUrl,
            queueTitle = queueTitle,
            nextSongTitle = nextSongTitle,
            currentLyricLine = currentLyricLine,
            dominantColor = dominantColor,
            isPlaying = isPlaying,
            isLoading = isLoading,
            isLive = isLive,
            isLiked = isLiked,
            isShuffleOn = isShuffleOn,
            repeatMode = repeatMode,
            isLyricsVisible = isLyricsVisible,
            isCasting = isCasting,
            supportsCasting = supportsCasting,
            sleepTimerActive = sleepTimerActive,
            positionMs = positionMs,
            durationMs = durationMs,
            progress = progress,
            sliderStyle = sliderStyle,
            artworkCornerRadiusDp = artworkCornerRadiusDp,
            showLyricsButton = showLyricsButton,
            showNextUpHint = showNextUpHint,
            vinylSpinEnabled = vinylSpin,
        )

    val actions =
        NatunePlayerActions(
            onCollapse = onClose,
            onTogglePlayPause = onTogglePlayPause,
            onPrevious = onPrevious,
            onNext = onNext,
            onSeekFraction = onSeek,
            onSeekFinished = onSeek,
            onToggleLike = onToggleLike,
            onToggleShuffle = onToggleShuffle,
            onToggleRepeat = onToggleRepeat,
            onToggleLyrics = onToggleLyrics,
            onOpenQueue = onOpenQueue,
            onShowMenu = onShowMenu,
            onShowSleepTimer = onShowSleepTimer,
            onShare = onShare,
            onOpenCast = onOpenCast,
            onEnterAod = { showAod = true },
            onArtistClick = onArtistClick,
            onAlbumClick = onAlbumClick,
        )

    if (showAod) {
        NatuneAodPlayerScreen(
            title = state.title,
            artist = state.artist,
            artworkUrl = artworkUrl,
            accentColor = dominantColor,
            isPlaying = isPlaying,
            positionMs = positionMs,
            durationMs = durationMs,
            currentLyricLine = currentLyricLine,
            onTogglePlayPause = onTogglePlayPause,
            onPrevious = onPrevious,
            onNext = onNext,
            onSeekFraction = onSeek,
            onExitAod = { showAod = false },
            modifier = modifier,
        )
        return
    }

    Box(modifier = modifier.fillMaxSize()) {
        NatunePlayerBackdrop(
            backgroundStyle = backgroundStyle,
            artworkUrl = artworkUrl,
            dominantColor = dominantColor,
            gradientColors = gradientColors,
            trackKey = title,
            isAnimating = isPlaying,
            modifier = Modifier.fillMaxSize(),
            forceMesh = style == NatunePlayerDesignStyle.BITCHORD || style == NatunePlayerDesignStyle.TIKTOK,
            forceBlurredArtwork = style == NatunePlayerDesignStyle.APPLE_MUSIC,
        )
        val styleName = style.name
        if (!NatuneBasicStyleContent(styleName, state, actions, artworkOverlay, artworkSwipeModifier)) {
            if (!NatuneBrandStyleContent(styleName, state, actions, artworkOverlay, artworkSwipeModifier)) {
                // Unknown or Metrolist-native style falls back to the expressive Natune player.
                NatuneV4Player(state, actions, artworkOverlay, artworkSwipeModifier)
            }
        }
    }
}
