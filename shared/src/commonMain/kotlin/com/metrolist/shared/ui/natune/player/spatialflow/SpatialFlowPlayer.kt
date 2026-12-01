/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * SpatialFlow player style: a port of SpatialFlow's FullPlayer (github.com/MythicalSHUB/SpatialFlow,
 * GPL-3.0, ui/player/FullPlayer.kt) — the "NOW PLAYING" header, the artwork pager, the marquee
 * metadata row, the horizontally scrolling pill-chip row, the wavy seek bar, the M3 Expressive
 * ButtonGroup transport with animated corners, the swipe-up queue handle, the circular-reveal lyrics
 * overlay, the sliding queue drawer and the sleep-timer sheet. Kotlin Multiplatform port for Natune.
 */

package com.metrolist.shared.ui.natune.player.spatialflow

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.downloaded
import com.metrolist.shared.generated.resources.looper_collapse_player
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.natune_more_vert
import com.metrolist.shared.generated.resources.natune_spatialflow_ic_download
import com.metrolist.shared.generated.resources.natune_spatialflow_ic_downloaded
import com.metrolist.shared.generated.resources.natune_spatialflow_ic_keyboard_arrow_down
import com.metrolist.shared.generated.resources.natune_spatialflow_ic_lyrics
import com.metrolist.shared.generated.resources.natune_spatialflow_ic_pause
import com.metrolist.shared.generated.resources.natune_spatialflow_ic_play
import com.metrolist.shared.generated.resources.natune_spatialflow_ic_share
import com.metrolist.shared.generated.resources.natune_spatialflow_ic_skip_next
import com.metrolist.shared.generated.resources.natune_spatialflow_ic_skip_previous
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.previous
import com.metrolist.shared.generated.resources.share
import com.metrolist.shared.generated.resources.spatialflow_download
import com.metrolist.shared.generated.resources.spatialflow_now_playing
import com.metrolist.shared.generated.resources.spatialflow_open_queue
import com.metrolist.shared.ui.natune.kit.LocalAnimationsDisabled
import com.metrolist.shared.ui.natune.kit.LocalPlayerPresentation
import com.metrolist.shared.ui.natune.kit.NatuneCanvasArtwork
import com.metrolist.shared.ui.natune.kit.NatunePlayerScope
import com.metrolist.shared.ui.natune.kit.PlayerControlCrossfade
import com.metrolist.shared.ui.natune.kit.PlayerControlKind
import com.metrolist.shared.ui.natune.kit.PlayerLoadingCrossfade
import com.metrolist.shared.ui.natune.kit.PlayerTransportIcon
import com.metrolist.shared.ui.natune.kit.PlayerWindowLayout
import com.metrolist.shared.ui.natune.kit.hslToColor
import com.metrolist.shared.ui.natune.kit.rememberHasCanvas
import com.metrolist.shared.ui.natune.kit.rememberPlayerControlMotion
import com.metrolist.shared.ui.natune.kit.scaledDelay
import com.metrolist.shared.ui.natune.kit.toHsl
import com.metrolist.shared.ui.navigation.NavigationBackHandler
import com.metrolist.shared.ui.player.LocalPlayerPlatform
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

// Apple Music's sharp-stage fade: the canvas stays crisp for the top 62% of the stage and dissolves
// over the last 38%, so it ends around the song title instead of running behind the controls.
private val SfSharpStageFadeBrush = Brush.verticalGradient(0.62f to Color.Black, 1f to Color.Transparent)

// When lyrics open, the canvas fades out over this span and its playback then stops.
private const val SF_LYRICS_BACKDROP_MORPH_MS = 650

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SpatialFlowPlayerContent(
    scope: NatunePlayerScope,
    modifier: Modifier = Modifier,
) {
    val mediaMetadata = scope.song
    val actions = scope.actions
    val isPlaying = scope.isPlaying
    val presentation = LocalPlayerPresentation.current
    val animationsDisabled = LocalAnimationsDisabled.current
    val haptic = LocalHapticFeedback.current
    val platform = LocalPlayerPlatform.current

    val isDark = isSystemInDarkTheme()
    val contentColor = if (isDark) Color.White else Color(0xFF1C1B1F)
    val contentSecondary = contentColor.copy(alpha = 0.6f)

    val artUrl = scope.artworkUrl
    val playerBackgroundColor = scope.dominantColor
    val dynamicAccentColor =
        remember(playerBackgroundColor, isDark) {
            val hsl = playerBackgroundColor.toHsl()
            when {
                hsl[1] < 0.08f -> {
                    if (isDark) Color.White else Color(0xFF1C1B1F)
                }

                isDark -> {
                    playerBackgroundColor
                }

                else -> {
                    hsl[2] = hsl[2].coerceAtMost(0.45f)
                    hsl[1] = hsl[1].coerceAtLeast(0.6f)
                    hslToColor(hsl)
                }
            }
        }
    val backgroundBrush =
        remember(playerBackgroundColor, isDark) {
            SolidColor(
                deriveArtworkSurfaceColor(
                    sourceColor = playerBackgroundColor,
                    isDark = isDark,
                    darkLightness = 0.155f,
                    lightLightness = 0.835f,
                    darkSaturationRange = 0.32f..0.54f,
                    lightSaturationRange = 0.30f..0.48f,
                ),
            )
        }
    val lyricsBackgroundBrush =
        remember(playerBackgroundColor, isDark) {
            SolidColor(
                deriveArtworkSurfaceColor(
                    sourceColor = playerBackgroundColor,
                    isDark = isDark,
                    darkLightness = 0.145f,
                    lightLightness = 0.825f,
                    darkSaturationRange = 0.32f..0.54f,
                    lightSaturationRange = 0.30f..0.48f,
                ),
            )
        }

    var lyricsModeEnabled by rememberSaveable(mediaMetadata.id) { mutableStateOf(false) }
    var queueExpanded by rememberSaveable { mutableStateOf(false) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    val sleepTimerState by scope.session.sleepTimerState.collectAsState()
    val sleepTimerMode =
        when {
            sleepTimerState.stopAfterCurrentSong -> SpatialFlowSleepTimerMode.END_OF_SONG
            sleepTimerState.isActive -> SpatialFlowSleepTimerMode.CUSTOM
            else -> SpatialFlowSleepTimerMode.OFF
        }

    NavigationBackHandler(enabled = lyricsModeEnabled || queueExpanded) {
        if (lyricsModeEnabled) lyricsModeEnabled = false else queueExpanded = false
    }

    // The canvas stays composed while lyrics are open: playback freezes the instant they open and
    // the surface drops once the fade has run, so it resumes from the same frame when they close.
    val canvasAvailable = rememberHasCanvas(mediaMetadata) && !scope.uiState.isVideoModeActive
    var canvasPlayingForLyrics by remember { mutableStateOf(true) }
    var canvasSurfacesForLyrics by remember { mutableStateOf(true) }
    LaunchedEffect(lyricsModeEnabled, animationsDisabled) {
        if (lyricsModeEnabled) {
            canvasPlayingForLyrics = false
            canvasSurfacesForLyrics = true
            if (!animationsDisabled) scaledDelay(SF_LYRICS_BACKDROP_MORPH_MS.toLong())
            canvasSurfacesForLyrics = false
        } else {
            canvasPlayingForLyrics = true
            canvasSurfacesForLyrics = true
        }
    }
    val lyricsBackdropProgress by animateFloatAsState(
        targetValue = if (lyricsModeEnabled) 1f else 0f,
        animationSpec =
            if (animationsDisabled) {
                snap()
            } else {
                tween(
                    durationMillis = SF_LYRICS_BACKDROP_MORPH_MS,
                    easing = FastOutSlowInEasing,
                )
            },
        label = "SfLyricsCanvasFade",
    )
    // The sharp stage ends where the song title begins.
    val density = LocalDensity.current
    var playerRootTopY by remember { mutableFloatStateOf(0f) }
    var titleTopInRootY by remember { mutableStateOf<Float?>(null) }
    val sharpStageHeight: Dp? = titleTopInRootY?.let { top -> with(density) { (top - playerRootTopY).coerceAtLeast(0f).toDp() } }

    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxSize()
                .then(if (presentation.sharedBackground) Modifier else Modifier.background(backgroundBrush))
                .onGloballyPositioned { playerRootTopY = it.positionInRoot().y },
    ) {
        if (!presentation.sharedBackground) {
            SpatialFlowBlurredBackdrop(artUrl = artUrl, withScrim = !canvasAvailable, modifier = Modifier.matchParentSize())
        }
        if (canvasAvailable) {
            if (!presentation.sharedBackground) Box(modifier = Modifier.matchParentSize().background(SfCanvasScrimBrush))
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .then(if (sharpStageHeight != null) Modifier.height(sharpStageHeight) else Modifier.fillMaxHeight(0.55f))
                        .graphicsLayer {
                            compositingStrategy = CompositingStrategy.Offscreen
                            alpha = 1f - lyricsBackdropProgress
                        }.drawWithContent {
                            drawContent()
                            drawRect(brush = SfSharpStageFadeBrush, blendMode = BlendMode.DstIn)
                        },
            ) {
                NatuneCanvasArtwork(
                    song = mediaMetadata,
                    isPlaying = isPlaying && canvasPlayingForLyrics,
                    visible = canvasSurfacesForLyrics,
                    preferTall = true,
                    modifier = Modifier.matchParentSize(),
                )
            }
        }

        MaterialTheme(typography = rememberSpatialFlowTypography()) {
            val artSize = PlayerWindowLayout.stackedArtwork(maxWidth, maxHeight)
            // SpatialFlow centres the artwork slot by formula, not by flexible spacers.
            val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val minTopOffset = statusBarTopDp + 68.dp
            val topOffset = ((maxHeight - artSize) / 2f - 220.dp).coerceAtLeast(minTopOffset)
            var lyricsButtonCenterInRoot by remember { mutableStateOf<Offset?>(null) }
            val lyricsRevealProgress by animateFloatAsState(
                targetValue = if (lyricsModeEnabled) 1f else 0f,
                animationSpec = if (animationsDisabled) snap() else tween(durationMillis = 340, easing = FastOutSlowInEasing),
                label = "LyricsCircularReveal",
            )
            val lyricsContentReady = lyricsRevealProgress > 0.8f
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(top = statusBarTopDp)
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = actions.collapse) {
                        Icon(
                            painter = painterResource(Res.drawable.natune_spatialflow_ic_keyboard_arrow_down),
                            contentDescription = stringResource(Res.string.looper_collapse_player),
                            tint = contentColor.copy(alpha = 0.8f),
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Text(
                        text = stringResource(Res.string.spatialflow_now_playing),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = contentSecondary,
                    )
                    IconButton(onClick = actions.showMenu) {
                        Icon(
                            painter = painterResource(Res.drawable.natune_more_vert),
                            contentDescription = stringResource(Res.string.more_options),
                            tint = contentColor.copy(alpha = 0.8f),
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }

                if (canvasAvailable) {
                    // The sharp video owns the area above the title row, so the stack goes to the lower third.
                    Spacer(modifier = Modifier.weight(1f))
                } else {
                    Spacer(modifier = Modifier.height(topOffset - (statusBarTopDp + 68.dp)))
                    SpatialFlowArtworkPager(
                        currentArtUrl = artUrl,
                        queue = scope.queueItems,
                        currentIndex = scope.currentQueueIndex,
                        userScrollEnabled = presentation.swipeArtwork && !lyricsModeEnabled && !queueExpanded,
                        cornerRadius = presentation.radius(16.dp),
                        shadowElevation = 16.dp,
                        onPlaySongAtIndex = { index -> scope.queueEntryKeys.getOrNull(index)?.let(actions.playQueueEntry) },
                        modifier = Modifier.size(artSize),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                            .onGloballyPositioned { titleTopInRootY = it.positionInRoot().y },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = mediaMetadata.title,
                            style =
                                if (canvasAvailable) {
                                    MaterialTheme.typography.displayMedium
                                } else {
                                    MaterialTheme.typography.headlineMediumEmphasized
                                },
                            fontWeight = FontWeight.Bold,
                            color = contentColor,
                            maxLines = 1,
                            modifier = Modifier.basicMarqueeWithFadedEdges(),
                        )
                        Spacer(modifier = Modifier.height(if (canvasAvailable) 6.dp else 4.dp))
                        Box(
                            modifier =
                                Modifier.fillMaxWidth().clickable {
                                    mediaMetadata.artists.firstOrNull()?.id?.let { artistId ->
                                        actions.collapse()
                                        actions.navigateToArtist(artistId)
                                    }
                                },
                        ) {
                            Text(
                                text = scope.artistNames,
                                style = if (canvasAvailable) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
                                color = contentSecondary,
                                maxLines = 1,
                                modifier = Modifier.basicMarqueeWithFadedEdges(),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .layout { measurable, constraints ->
                                val pad = 20.dp.roundToPx()
                                val placeable = measurable.measure(constraints.copy(maxWidth = constraints.maxWidth + 2 * pad))
                                layout(placeable.width - 2 * pad, placeable.height) { placeable.place(-pad, 0) }
                            }.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Spacer(modifier = Modifier.width(12.dp))
                    SplitLikeDislikeChip(
                        isLiked = scope.isLiked,
                        isDisliked = false,
                        onLikeClick = actions.toggleLike,
                        onDislikeClick = { scope.viewModel.toggleDislikeCurrentSong() },
                        contentColor = contentColor,
                        accentColor = dynamicAccentColor,
                        isDark = isDark,
                    )
                    PillChip(
                        icon = Res.drawable.natune_spatialflow_ic_lyrics,
                        label = stringResource(Res.string.lyrics),
                        isSelected = lyricsModeEnabled,
                        onClick = { lyricsModeEnabled = true },
                        contentColor = contentColor,
                        accentColor = dynamicAccentColor,
                        isDark = isDark,
                        modifier =
                            Modifier.onGloballyPositioned { coordinates ->
                                val position = coordinates.positionInRoot()
                                lyricsButtonCenterInRoot =
                                    Offset(position.x + coordinates.size.width / 2f, position.y + coordinates.size.height / 2f)
                            },
                    )
                    PillChip(
                        icon = Res.drawable.natune_spatialflow_ic_share,
                        label = stringResource(Res.string.share),
                        onClick = actions.share,
                        contentColor = contentColor,
                        accentColor = dynamicAccentColor,
                        isDark = isDark,
                    )
                    val downloaded = mediaMetadata.id in platform.downloadedSongIds()
                    val downloadSongs = platform.rememberSongDownloader()
                    PillChip(
                        icon =
                            if (downloaded) {
                                Res.drawable.natune_spatialflow_ic_downloaded
                            } else {
                                Res.drawable.natune_spatialflow_ic_download
                            },
                        label = stringResource(if (downloaded) Res.string.downloaded else Res.string.spatialflow_download),
                        isSelected = downloaded,
                        onClick = { if (!downloaded) downloadSongs(listOf(mediaMetadata.toSongItem())) },
                        contentColor = contentColor,
                        accentColor = dynamicAccentColor,
                        isDark = isDark,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }

                // Fixed 24dp, straight from FullPlayer.kt — a weighted spacer opened a gap here.
                Spacer(modifier = Modifier.height(24.dp))

                WavySliderWithLabels(
                    currentPositionProvider = scope.positionProvider,
                    duration = scope.durationMs,
                    isPlaying = isPlaying,
                    onSeekTo = actions.seekTo,
                    dynamicAccentColor = dynamicAccentColor,
                    contentColor = contentColor,
                    contentSecondary = contentSecondary,
                    isDark = isDark,
                    quality = scope.quality.takeIf { presentation.showCodec },
                    onQualityClick = actions.showSongDetails,
                )

                Spacer(modifier = Modifier.height(16.dp))

                val playPauseMotion = rememberPlayerControlMotion(PlayerControlKind.PlayPause, isPlaying)
                val previousMotion = rememberPlayerControlMotion(PlayerControlKind.Previous)
                val nextMotion = rememberPlayerControlMotion(PlayerControlKind.Next)
                val sideContainer = contentColor.copy(alpha = if (isDark) 0.08f else 0.06f)
                val previousLabel = stringResource(Res.string.previous)
                val nextLabel = stringResource(Res.string.next)
                val playLabel = stringResource(if (isPlaying) Res.string.pause else Res.string.play)
                ButtonGroup(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), expandedRatio = 0.3f, overflowIndicator = {}) {
                    val groupScope = this
                    val transportButton: @Composable (
                        Float,
                        Color,
                        Color,
                        Boolean,
                        () -> Unit,
                        @Composable () -> Unit,
                    ) -> Unit = { weight, container, content, enabled, onClick, glyph ->
                        val interactionSource = remember { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()
                        val cornerRadius by animateDpAsState(
                            targetValue = if (isPressed) 12.dp else 28.dp,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                            label = "TransportCorner",
                        )
                        Button(
                            onClick = onClick,
                            modifier = with(groupScope) { Modifier.animateWidth(interactionSource).weight(weight).height(76.dp) },
                            interactionSource = interactionSource,
                            shape = RoundedCornerShape(cornerRadius),
                            colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
                            contentPadding = PaddingValues(0.dp),
                            enabled = enabled,
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { glyph() }
                        }
                    }
                    customItem(
                        buttonGroupContent = {
                            transportButton(
                                1f,
                                sideContainer,
                                contentColor,
                                scope.canSkipPrevious,
                                previousMotion.onClick(actions.skipToPrevious),
                            ) {
                                TransportDrawable(Res.drawable.natune_spatialflow_ic_skip_previous, previousLabel, previousMotion.modifier)
                            }
                        },
                        menuContent = {},
                    )
                    customItem(
                        buttonGroupContent = {
                            transportButton(
                                1.2f,
                                dynamicAccentColor,
                                if (isDark) Color(0xFF1C1B1F) else Color.White,
                                true,
                                actions.togglePlayPause,
                            ) {
                                PlayerLoadingCrossfade(
                                    scope.isLoading && !isPlaying,
                                    { CircularWavyProgressIndicator(modifier = Modifier.size(42.dp)) },
                                ) {
                                    PlayerControlCrossfade(
                                        if (isPlaying) {
                                            Res.drawable.natune_spatialflow_ic_pause
                                        } else {
                                            Res.drawable.natune_spatialflow_ic_play
                                        },
                                    ) { playGlyph ->
                                        PlayerTransportIcon(
                                            iconRes = playGlyph,
                                            contentDescription = playLabel,
                                            modifier = Modifier.size(42.dp).then(playPauseMotion.modifier),
                                        )
                                    }
                                }
                            }
                        },
                        menuContent = {},
                    )
                    customItem(
                        buttonGroupContent = {
                            transportButton(1f, sideContainer, contentColor, scope.canSkipNext, nextMotion.onClick(actions.skipToNext)) {
                                TransportDrawable(Res.drawable.natune_spatialflow_ic_skip_next, nextLabel, nextMotion.modifier)
                            }
                        },
                        menuContent = {},
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .pointerInput(presentation.swipeUpToOpenQueue) {
                                if (!presentation.swipeUpToOpenQueue) return@pointerInput
                                detectVerticalDragGestures { _, dragAmount ->
                                    if (dragAmount < -10f && !queueExpanded && !lyricsModeEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        queueExpanded = true
                                    }
                                }
                            }.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                queueExpanded = true
                            },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.natune_spatialflow_ic_keyboard_arrow_down),
                        contentDescription = stringResource(Res.string.spatialflow_open_queue),
                        tint = contentColor.copy(alpha = 0.5f),
                        modifier = Modifier.size(32.dp).graphicsLayer { rotationZ = 180f },
                    )
                }
            }

            if (lyricsRevealProgress > 0f) {
                SpatialFlowLyricsOverlay(
                    scope = scope,
                    contentReady = lyricsContentReady,
                    backgroundBrush = lyricsBackgroundBrush,
                    artUrl = artUrl,
                    revealProgressProvider = { lyricsRevealProgress },
                    revealCenterProvider = { lyricsButtonCenterInRoot },
                    contentColor = contentColor,
                    onDismiss = { lyricsModeEnabled = false },
                    modifier = Modifier.fillMaxSize(),
                )
            }

            SlidingQueueDrawer(
                scope = scope,
                isQueueExpanded = queueExpanded,
                onQueueExpandedChange = { queueExpanded = it },
                sleepTimerMode = sleepTimerMode,
                onReorderQueue = { from, to ->
                    val keys = scope.queueEntryKeys
                    val fromKey = keys.getOrNull(from)
                    val toKey = keys.getOrNull(to)
                    if (from != to && fromKey != null && toKey != null) actions.moveQueueEntry(fromKey, toKey)
                },
                onPlaySongAtIndex = { index -> scope.queueEntryKeys.getOrNull(index)?.let(actions.playQueueEntry) },
                onShowSleepTimerDialog = { showSleepTimerDialog = true },
                playerBackgroundColor = playerBackgroundColor,
                dynamicAccentColor = dynamicAccentColor,
                isDark = isDark,
            )

            if (showSleepTimerDialog) {
                SpatialFlowSleepTimerSheet(
                    onDismissRequest = { showSleepTimerDialog = false },
                    remainingMs = sleepTimerState.remainingMs,
                    sleepTimerMode = sleepTimerMode,
                    onStartTimer = { minutes -> scope.session.startSleepTimer(minutes * 60_000L, fadeOut = false) },
                    onCancelTimer = { scope.session.cancelSleepTimer() },
                    onSetEndOfSong = { enable ->
                        if (enable) scope.session.stopAfterCurrentSong(fadeOut = false) else scope.session.cancelSleepTimer()
                    },
                )
            }
        }
    }
}

@Composable
private fun TransportDrawable(
    icon: DrawableResource,
    contentDescription: String,
    motionModifier: Modifier,
) {
    Icon(painter = painterResource(icon), contentDescription = contentDescription, modifier = Modifier.size(36.dp).then(motionModifier))
}
