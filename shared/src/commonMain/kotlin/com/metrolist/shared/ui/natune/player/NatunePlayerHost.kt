/*
 * Natune (2026)
 * Natune KMP player host: dispatches every ported Natune player design, its backdrop,
 * and the always-on display surface.
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.playback.LocalPlayerSession
import com.metrolist.shared.playback.PlaybackSeekSource
import com.metrolist.shared.settings.NatunePlayerBackgroundStyle
import com.metrolist.shared.settings.NatunePlayerDesignStyle
import com.metrolist.shared.settings.NatuneSliderStyle
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.natune.kit.LocalPlayerPresentation
import com.metrolist.shared.ui.natune.kit.NatunePlayerHostActions
import com.metrolist.shared.ui.natune.kit.NatunePlayerScope
import com.metrolist.shared.ui.natune.kit.NatuneSection
import com.metrolist.shared.ui.natune.kit.PlayerPresentation
import com.metrolist.shared.ui.natune.kit.ProvideNatuneAnimationPolicy
import com.metrolist.shared.ui.natune.kit.rememberCurrentStreamQuality
import com.metrolist.shared.ui.natune.lyrics.NatuneLyricsScreen
import com.metrolist.shared.ui.natune.player.applemusic.AppleMusicPlayerContent
import com.metrolist.shared.ui.natune.player.bitchord.BitChordPlayerContent
import com.metrolist.shared.ui.natune.player.classic.ClassicPlayerContent
import com.metrolist.shared.ui.natune.player.editorial.EditorialPlayerContent
import com.metrolist.shared.ui.natune.player.flamingo.FlamingoPlayerContent
import com.metrolist.shared.ui.natune.player.immersive.ImmersivePlayerContent
import com.metrolist.shared.ui.natune.player.little.LittlePlayerContent
import com.metrolist.shared.ui.natune.player.looper.LooperPlayerContent
import com.metrolist.shared.ui.natune.player.simpmusic.SimpMusicPlayerContent
import com.metrolist.shared.ui.natune.player.spatialflow.SpatialFlowPlayerContent
import com.metrolist.shared.ui.natune.player.tiktok.TikTokPlayerContent
import com.metrolist.shared.ui.natune.player.v8.V8PlayerContent
import com.metrolist.shared.ui.natune.player.v9.V9PlayerContent
import com.metrolist.shared.ui.player.LocalPlayerBackgroundAnimating
import com.metrolist.shared.viewmodels.PlayerViewModel
import com.metrolist.shared.viewmodels.PlayerViewModel.PlayerUiState
import com.metrolist.shared.viewmodels.PlayerViewModel.SongUiModel

/** Ported styles that paint their own backdrop, so the shared Natune backdrop is not drawn under them. */
private val SelfBackdropStyles =
    setOf(
        NatunePlayerDesignStyle.FLAMINGO,
        NatunePlayerDesignStyle.BITCHORD,
        NatunePlayerDesignStyle.TIKTOK,
        NatunePlayerDesignStyle.SIMPMUSIC,
        NatunePlayerDesignStyle.SPATIALFLOW,
        NatunePlayerDesignStyle.APPLE_MUSIC,
        NatunePlayerDesignStyle.V7,
        NatunePlayerDesignStyle.V8,
        NatunePlayerDesignStyle.V5,
        NatunePlayerDesignStyle.V9,
        NatunePlayerDesignStyle.V10,
    )

/** Ported styles without a queue of their own, which open the shared Natune queue sheet. */
private val ClassicQueueStyles =
    setOf(
        NatunePlayerDesignStyle.V1,
        NatunePlayerDesignStyle.V2,
        NatunePlayerDesignStyle.V3,
        NatunePlayerDesignStyle.V4,
        NatunePlayerDesignStyle.V5,
        NatunePlayerDesignStyle.V6,
        NatunePlayerDesignStyle.V7,
        NatunePlayerDesignStyle.V8,
        NatunePlayerDesignStyle.V9,
        NatunePlayerDesignStyle.V10,
        NatunePlayerDesignStyle.LOOPER,
    )

/** Ported styles that show the lyrics inside their own pages instead of the host's lyrics overlay. */
private val OwnLyricsStyles =
    setOf(
        NatunePlayerDesignStyle.BITCHORD,
        NatunePlayerDesignStyle.TIKTOK,
        NatunePlayerDesignStyle.SIMPMUSIC,
        NatunePlayerDesignStyle.SPATIALFLOW,
        NatunePlayerDesignStyle.APPLE_MUSIC,
    )

/**
 * Renders the Natune player for [style] on top of the shared player surface.
 * Position is passed as a [State] so only the parts that read it recompose while playing.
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
    viewModel: PlayerViewModel? = null,
    uiState: PlayerUiState? = null,
    song: SongUiModel? = null,
    artworkSwipeEnabled: Boolean = true,
    onShowSongDetails: () -> Unit = {},
    onShowLyricsMenu: () -> Unit = {},
    onNavigateToArtist: (String) -> Unit = {},
    onNavigateToAlbum: (String) -> Unit = {},
    onAddToPlaylist: () -> Unit = {},
    onNavigateToListenTogether: () -> Unit = {},
    onNavigateToSection: ((NatuneSection) -> Unit)? = null,
    currentSection: NatuneSection? = null,
) {
    var showAod by rememberSaveable { mutableStateOf(false) }

    if (showAod) {
        val positionMs = position.value.coerceAtLeast(0L)
        val currentLyricLine =
            remember(lyrics, positionMs) {
                lyrics.lastOrNull { it.time <= positionMs && it.text.isNotBlank() }?.text
            }
        NatuneAodPlayerScreen(
            title = title.ifBlank { artist },
            artist = artist,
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

    val session = LocalPlayerSession.current
    var sliderPosition by remember { mutableStateOf<Long?>(null) }
    val volume = session?.volume?.collectAsState()?.value ?: 1f
    val quality = rememberCurrentStreamQuality()
    var showClassicQueue by remember { mutableStateOf(false) }
    val portedScope =
        if (viewModel != null && uiState != null && song != null && session != null && style in NatunePortedStyles) {
            NatunePlayerScope(
                song = song,
                uiState = uiState,
                viewModel = viewModel,
                session = session,
                isPlaying = isPlaying,
                isLoading = isLoading,
                positionProvider = { position.value },
                sliderPosition = sliderPosition,
                durationMs = durationMs,
                isLiked = isLiked,
                quality = quality,
                volume = volume,
                onVolumeChange = session::setVolume,
                sleepTimerActive = sleepTimerActive,
                isCasting = isCasting,
                supportsCasting = supportsCasting,
                dominantColor = dominantColor,
                gradientColors = gradientColors,
                backgroundStyle = backgroundStyle,
                currentSection = currentSection,
                actions =
                    NatunePlayerHostActions(
                        collapse = onClose,
                        togglePlayPause = onTogglePlayPause,
                        skipToNext = onNext,
                        skipToPrevious = onPrevious,
                        seek = { sliderPosition = it },
                        seekFinished = {
                            sliderPosition?.let { session.seekTo(it, PlaybackSeekSource.Other) }
                            sliderPosition = null
                        },
                        seekTo = { session.seekTo(it, PlaybackSeekSource.Other) },
                        toggleLike = onToggleLike,
                        toggleShuffle = onToggleShuffle,
                        cycleRepeat = onToggleRepeat,
                        toggleLyrics = onToggleLyrics,
                        openQueue = if (style in ClassicQueueStyles) ({ showClassicQueue = true }) else onOpenQueue,
                        showMenu = onShowMenu,
                        showSongDetails = onShowSongDetails,
                        showLyricsMenu = onShowLyricsMenu,
                        showSleepTimer = onShowSleepTimer,
                        share = onShare,
                        openCast = onOpenCast,
                        enterAod = { showAod = true },
                        navigateToArtist = onNavigateToArtist,
                        navigateToAlbum = onNavigateToAlbum,
                        playQueueEntry = { viewModel.playQueueEntry(it) },
                        removeQueueEntry = { viewModel.removeQueueEntry(it) },
                        moveQueueEntry = { from, to -> viewModel.moveQueueEntry(from, to) },
                        addToPlaylist = onAddToPlaylist,
                        navigateToListenTogether = onNavigateToListenTogether,
                        navigateToSection = onNavigateToSection,
                    ),
            )
        } else {
            null
        }
    val lyricsTransition =
        if (portedScope != null && style !in OwnLyricsStyles) {
            updateTransition(isLyricsVisible, label = "Natune lyrics")
        } else {
            null
        }

    ProvideNatuneAnimationPolicy {
        CompositionLocalProvider(
            LocalPlayerPresentation provides
                PlayerPresentation(
                    sharedBackground = style !in SelfBackdropStyles,
                    sleeveRadius = artworkCornerRadiusDp,
                    swipeArtwork = artworkSwipeEnabled,
                    showCodec = Settings.shared.showCodecOnPlayer,
                    swipeUpToOpenQueue = Settings.shared.swipeUpToOpenQueue,
                ),
        ) {
            Box(modifier = modifier.fillMaxSize()) {
                if (portedScope == null || style !in SelfBackdropStyles) {
                    NatunePlayerBackdrop(
                        backgroundStyle = backgroundStyle,
                        artworkUrl = artworkUrl,
                        dominantColor = dominantColor,
                        gradientColors = gradientColors,
                        trackKey = title,
                        isAnimating =
                            isPlaying && LocalPlayerBackgroundAnimating.current &&
                                !(lyricsTransition != null && isLyricsVisible),
                        modifier =
                            Modifier.fillMaxSize().drawWithContent {
                                if (lyricsTransition?.let { it.currentState && it.targetState && !it.isRunning } != true) {
                                    drawContent()
                                }
                            },
                        forceMesh = style == NatunePlayerDesignStyle.BITCHORD || style == NatunePlayerDesignStyle.TIKTOK,
                        forceBlurredArtwork = style == NatunePlayerDesignStyle.APPLE_MUSIC,
                    )
                }
                if (portedScope != null) {
                    NatunePortedStyleContent(style, portedScope)
                    AnimatedVisibility(
                        visible = showClassicQueue && style in ClassicQueueStyles,
                        enter = fadeIn(tween(250)),
                        exit = fadeOut(tween(200)),
                    ) {
                        NatuneClassicQueueOverlay(portedScope, onClose = { showClassicQueue = false })
                    }
                    lyricsTransition?.AnimatedVisibility(
                        visible = { it },
                        // Metrolist's own lyrics transition: the page fades in a beat after the player starts to fade out.
                        enter = fadeIn(animationSpec = tween(400, delayMillis = 90)),
                        exit = fadeOut(animationSpec = tween(400)),
                    ) {
                        NatuneLyricsScreen(portedScope, Modifier.fillMaxSize())
                    }
                } else {
                    NatuneLegacyStyleContent(
                        style = style,
                        title = title,
                        artist = artist,
                        album = album,
                        artworkUrl = artworkUrl,
                        queueTitle = queueTitle,
                        nextSongTitle = nextSongTitle,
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
                        position = position,
                        durationMs = durationMs,
                        lyrics = lyrics,
                        sliderStyle = sliderStyle,
                        artworkCornerRadiusDp = artworkCornerRadiusDp,
                        showLyricsButton = showLyricsButton,
                        showNextUpHint = showNextUpHint,
                        vinylSpin = vinylSpin,
                        actions =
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
                            ),
                        artworkSwipeModifier = artworkSwipeModifier,
                        artworkOverlay = artworkOverlay,
                    )
                }
            }
        }
    }
}

/** The Natune styles that have a full port into shared code. */
internal val NatunePortedStyles: Set<NatunePlayerDesignStyle> =
    setOf(
        NatunePlayerDesignStyle.LOOPER,
        NatunePlayerDesignStyle.FLAMINGO,
        NatunePlayerDesignStyle.BITCHORD,
        NatunePlayerDesignStyle.SPATIALFLOW,
        NatunePlayerDesignStyle.SIMPMUSIC,
        NatunePlayerDesignStyle.APPLE_MUSIC,
        NatunePlayerDesignStyle.TIKTOK,
        NatunePlayerDesignStyle.V7,
        NatunePlayerDesignStyle.V10,
        NatunePlayerDesignStyle.V8,
        NatunePlayerDesignStyle.V9,
        NatunePlayerDesignStyle.V5,
        NatunePlayerDesignStyle.V1,
        NatunePlayerDesignStyle.V2,
        NatunePlayerDesignStyle.V3,
        NatunePlayerDesignStyle.V4,
        NatunePlayerDesignStyle.V6,
    )

@Composable
private fun NatunePortedStyleContent(
    style: NatunePlayerDesignStyle,
    scope: NatunePlayerScope,
) {
    when (style) {
        NatunePlayerDesignStyle.LOOPER -> {
            LooperPlayerContent(
                scope = scope,
                onLyricsClick = scope.actions.toggleLyrics,
                onQueueClick = scope.actions.openQueue,
                lyricsVisible = scope.isLyricsVisible,
            )
        }

        NatunePlayerDesignStyle.FLAMINGO -> {
            FlamingoPlayerContent(scope = scope)
        }

        NatunePlayerDesignStyle.BITCHORD -> {
            BitChordPlayerContent(scope = scope)
        }

        NatunePlayerDesignStyle.SPATIALFLOW -> {
            SpatialFlowPlayerContent(scope = scope)
        }

        NatunePlayerDesignStyle.SIMPMUSIC -> {
            SimpMusicPlayerContent(scope = scope)
        }

        NatunePlayerDesignStyle.APPLE_MUSIC -> {
            AppleMusicPlayerContent(scope = scope)
        }

        NatunePlayerDesignStyle.TIKTOK -> {
            TikTokPlayerContent(scope = scope)
        }

        NatunePlayerDesignStyle.V7 -> {
            NatuneV7DockLayout(scope) { bottomPadding ->
                ImmersivePlayerContent(scope = scope, contentBottomPadding = bottomPadding)
            }
        }

        NatunePlayerDesignStyle.V10 -> {
            EditorialPlayerContent(scope = scope)
        }

        NatunePlayerDesignStyle.V8 -> {
            NatuneV7DockLayout(scope) { bottomPadding ->
                V8PlayerContent(scope = scope, contentBottomPadding = bottomPadding)
            }
        }

        NatunePlayerDesignStyle.V9 -> {
            V9PlayerContent(scope = scope)
        }

        NatunePlayerDesignStyle.V5 -> {
            LittlePlayerContent(scope = scope)
        }

        NatunePlayerDesignStyle.V1,
        NatunePlayerDesignStyle.V2,
        NatunePlayerDesignStyle.V3,
        NatunePlayerDesignStyle.V4,
        NatunePlayerDesignStyle.V6,
        -> {
            ClassicPlayerContent(scope = scope, style = style)
        }

        else -> {
            Unit
        }
    }
}

@Composable
private fun NatuneLegacyStyleContent(
    style: NatunePlayerDesignStyle,
    title: String,
    artist: String,
    album: String?,
    artworkUrl: String?,
    queueTitle: String?,
    nextSongTitle: String?,
    dominantColor: Color,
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
    artworkCornerRadiusDp: Float,
    showLyricsButton: Boolean,
    showNextUpHint: Boolean,
    vinylSpin: Boolean,
    actions: NatunePlayerActions,
    artworkSwipeModifier: Modifier,
    artworkOverlay: @Composable (Modifier) -> Unit,
) {
    val positionMs = position.value.coerceAtLeast(0L)
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    val currentLyricLine =
        remember(lyrics, positionMs) {
            lyrics.lastOrNull { it.time <= positionMs && it.text.isNotBlank() }?.text
        }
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
    val styleName = style.name
    if (!NatuneBasicStyleContent(styleName, state, actions, artworkOverlay, artworkSwipeModifier)) {
        if (!NatuneBrandStyleContent(styleName, state, actions, artworkOverlay, artworkSwipeModifier)) {
            // Unknown or Metrolist-native style falls back to the expressive Natune player.
            NatuneV4Player(state, actions, artworkOverlay, artworkSwipeModifier)
        }
    }
}
