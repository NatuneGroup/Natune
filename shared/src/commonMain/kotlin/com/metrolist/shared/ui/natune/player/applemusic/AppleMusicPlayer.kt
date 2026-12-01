/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * Apple Music player style, after vivizzz007/vivi-music's Player_V2 (GPL-3.0): the full-bleed
 * sharp artwork (or canvas) over a moving blurred backdrop, the title row with the star and more
 * chips, the flat scrubber, the transport, the volume capsule and the lyrics / output / queue row.
 * The artwork morphs into a mini header that opens the in-place queue or the inline lyrics, whose
 * backdrop drifts. Kotlin Multiplatform port for Natune.
 */

@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.metrolist.shared.ui.natune.player.applemusic

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.cast
import com.metrolist.shared.generated.resources.close
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.natune_apple_skip_next
import com.metrolist.shared.generated.resources.natune_apple_skip_previous
import com.metrolist.shared.generated.resources.natune_cast
import com.metrolist.shared.generated.resources.natune_close
import com.metrolist.shared.generated.resources.natune_pause_applemusic
import com.metrolist.shared.generated.resources.natune_play_applemusic
import com.metrolist.shared.generated.resources.natune_player_lyrics
import com.metrolist.shared.generated.resources.natune_player_more_horiz
import com.metrolist.shared.generated.resources.natune_player_queue_music
import com.metrolist.shared.generated.resources.natune_player_star
import com.metrolist.shared.generated.resources.natune_player_star_filled
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.previous
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.BlurredArtworkBackground
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.natune.kit.CodecBadge
import com.metrolist.shared.ui.natune.kit.FlamingoAdaptiveCornerShape
import com.metrolist.shared.ui.natune.kit.LocalAnimationsDisabled
import com.metrolist.shared.ui.natune.kit.LocalPlayerPresentation
import com.metrolist.shared.ui.natune.kit.NatuneAnimatedVisibility
import com.metrolist.shared.ui.natune.kit.NatuneCanvasArtwork
import com.metrolist.shared.ui.natune.kit.NatuneLyricsPane
import com.metrolist.shared.ui.natune.kit.NatunePlayerScope
import com.metrolist.shared.ui.natune.kit.PlayerControlKind
import com.metrolist.shared.ui.natune.kit.PlayerLoadingCrossfade
import com.metrolist.shared.ui.natune.kit.PlayerWindowLayout
import com.metrolist.shared.ui.natune.kit.blurBackdropFootprint
import com.metrolist.shared.ui.natune.kit.makeTimeString
import com.metrolist.shared.ui.natune.kit.movingBlurWanderMaxDriftDp
import com.metrolist.shared.ui.natune.kit.ordinarySleeve
import com.metrolist.shared.ui.natune.kit.playerControlMotion
import com.metrolist.shared.ui.natune.kit.playerSeekDoubleTap
import com.metrolist.shared.ui.natune.kit.rememberBlurWanderDrift
import com.metrolist.shared.ui.natune.kit.rememberHasCanvas
import com.metrolist.shared.ui.natune.kit.rememberPlayerControlMotion
import com.metrolist.shared.ui.natune.kit.scaledDelay
import com.metrolist.shared.ui.navigation.NavigationBackHandler
import com.metrolist.shared.ui.player.LocalPlayerPlatform
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

private val AppleMusicContentPadding = 28.dp
private val AppleMusicTransportIconSize = 48.dp
private val AppleMusicPlayPauseIconSize = 80.dp
private val AppleMusicPlayPauseSpinnerSize = 48.dp
private val AppleMusicMiniArtworkSize = 56.dp
private const val AM_LYRICS_BLUR_DRIFT_SCALE = 2.4f
private const val AM_COVER_BLUR_SCALE = 1.2f
private const val AM_LYRICS_BACKDROP_MORPH_MS = 650
private val AmBackdropBlurRadius = 64.dp
private const val APPLE_MUSIC_LYRICS_CONTENT_DEFER_MS = 160L
private const val AM_COVER_ART_KEY = "amCoverArt"

/** COVER shows the full artwork and title row; QUEUE and LYRICS morph the artwork into a mini header. */
private enum class AppleMusicPlayerState { COVER, QUEUE, LYRICS }

/** A downward drag on the inline lyrics far enough, and steep enough, puts them away. */
private fun isAppleMusicLyricsDismissDrag(
    deltaX: Float,
    deltaY: Float,
    thresholdPx: Float,
): Boolean = deltaY >= thresholdPx && deltaY > abs(deltaX) * 1.5f

@Composable
fun AppleMusicPlayerContent(
    scope: NatunePlayerScope,
    modifier: Modifier = Modifier,
) {
    val presentation = LocalPlayerPresentation.current
    val animationsDisabled = LocalAnimationsDisabled.current
    val actions = scope.actions
    var queueOpen by remember { mutableStateOf(false) }
    var lyricsOpen by remember { mutableStateOf(false) }
    val toggleQueue = {
        lyricsOpen = false
        queueOpen = !queueOpen
    }
    val toggleLyrics = {
        queueOpen = false
        lyricsOpen = !lyricsOpen
    }
    val morphOpen = queueOpen || lyricsOpen
    NavigationBackHandler(enabled = morphOpen) {
        lyricsOpen = false
        queueOpen = false
    }
    val morphState =
        when {
            queueOpen -> AppleMusicPlayerState.QUEUE
            lyricsOpen -> AppleMusicPlayerState.LYRICS
            else -> AppleMusicPlayerState.COVER
        }
    val restoreCover = {
        queueOpen = false
        lyricsOpen = false
    }

    val lyricsBackdropProgress by animateFloatAsState(
        targetValue = if (lyricsOpen) 1f else 0f,
        animationSpec = tween(durationMillis = AM_LYRICS_BACKDROP_MORPH_MS, easing = FastOutSlowInEasing),
        label = "am-lyrics-backdrop-progress",
    )
    var canvasVisibleForLyrics by remember { mutableStateOf(true) }
    LaunchedEffect(lyricsOpen) {
        if (lyricsOpen) {
            canvasVisibleForLyrics = true
            snapshotFlow { lyricsBackdropProgress }.first { it >= 1f }
            canvasVisibleForLyrics = false
        } else {
            canvasVisibleForLyrics = true
        }
    }
    var lyricsBackdropActive by remember { mutableStateOf(false) }
    LaunchedEffect(lyricsOpen) {
        if (lyricsOpen) {
            lyricsBackdropActive = true
        } else {
            snapshotFlow { lyricsBackdropProgress }.first { it <= 0f }
            lyricsBackdropActive = false
        }
    }
    var lyricsContentReady by remember { mutableStateOf(false) }
    LaunchedEffect(lyricsOpen) {
        lyricsContentReady = false
        if (!lyricsOpen) return@LaunchedEffect
        scaledDelay(APPLE_MUSIC_LYRICS_CONTENT_DEFER_MS)
        lyricsContentReady = true
    }

    val density = LocalDensity.current
    val driftDpToPx = with(density) { 1.dp.toPx() }
    val lyricsSwipeDismissThresholdPx = with(density) { 96.dp.toPx() }
    val backdropWanderEnabled = Settings.shared.natuneAppleMusicBackdropWander
    val artworkCornerRadiusDp = presentation.radius(16.dp).coerceAtMost(32.dp)
    val artworkUrl = scope.artworkUrl
    val onOutputClick: () -> Unit = actions.openCast

    Box(modifier = modifier) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val boxMaxHeight = maxHeight
            Box(modifier = Modifier.matchParentSize().background(Color.Black))
            var morphAreaHeightPx by remember { mutableIntStateOf(0) }
            val animatedArtworkEnabled = Settings.shared.natuneAppleMusicAnimatedArtwork
            val videoShowing = scope.uiState.isVideoModeActive
            val canvasActive = animatedArtworkEnabled && rememberHasCanvas(scope.song) && !videoShowing

            if (!videoShowing && !presentation.sharedBackground) {
                val wanderMaxDrift = movingBlurWanderMaxDriftDp(maxWidth, maxHeight)
                val blurWander =
                    rememberBlurWanderDrift(active = lyricsBackdropActive && backdropWanderEnabled, maxDriftDp = wanderMaxDrift)
                val backdropFootprint =
                    remember(maxWidth, maxHeight) {
                        blurBackdropFootprint(
                            width = maxWidth,
                            height = maxHeight,
                            restScale = AM_COVER_BLUR_SCALE,
                            driftScale = AM_LYRICS_BLUR_DRIFT_SCALE,
                            maxDriftDp = wanderMaxDrift,
                        )
                    }
                val blurPx = with(density) { AmBackdropBlurRadius.toPx() }
                Box(modifier = Modifier.matchParentSize().clipToBounds(), contentAlignment = Alignment.Center) {
                    BlurredArtworkBackground(
                        url = artworkUrl,
                        blurRadiusPx = blurPx,
                        modifier =
                            Modifier
                                .requiredSize(backdropFootprint)
                                .graphicsLayer {
                                    val progress = if (backdropWanderEnabled) lyricsBackdropProgress else 0f
                                    val scale = AM_COVER_BLUR_SCALE + (AM_LYRICS_BLUR_DRIFT_SCALE - AM_COVER_BLUR_SCALE) * progress
                                    scaleX = scale
                                    scaleY = scale
                                    if (progress > 0f) {
                                        translationX = blurWander.xDp.floatValue * driftDpToPx * progress
                                        translationY = blurWander.yDp.floatValue * driftDpToPx * progress
                                        rotationZ = blurWander.rotationDeg.floatValue * progress
                                    }
                                },
                    )
                }
                if (canvasActive) {
                    // The canvas itself, blurred, under the controls, and seamed off where the morph area ends.
                    NatuneCanvasArtwork(
                        song = scope.song,
                        isPlaying = scope.isPlaying && canvasVisibleForLyrics,
                        visible = canvasVisibleForLyrics,
                        modifier =
                            Modifier
                                .matchParentSize()
                                .graphicsLayer {
                                    compositingStrategy = CompositingStrategy.Offscreen
                                    scaleX = AM_COVER_BLUR_SCALE
                                    scaleY = AM_COVER_BLUR_SCALE
                                    alpha = 1f - lyricsBackdropProgress
                                }.drawWithContent {
                                    drawContent()
                                    val seam = morphAreaHeightPx.toFloat()
                                    if (seam <= 0f || seam >= size.height) return@drawWithContent
                                    val fadeStart = ((seam - 88.dp.toPx()) / size.height).coerceIn(0f, 1f)
                                    drawRect(
                                        brush = Brush.verticalGradient(fadeStart to Color.Black, (seam / size.height) to Color.Transparent),
                                        blendMode = BlendMode.DstIn,
                                    )
                                },
                    )
                }
                Box(
                    modifier =
                        Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 0.15f),
                                    0.5f to Color.Black.copy(alpha = 0.28f),
                                    1f to Color.Black.copy(alpha = 0.50f),
                                ),
                            ),
                )
            }

            Column(modifier = Modifier.fillMaxSize()) {
                BoxWithConstraints(modifier = Modifier.weight(1f).onSizeChanged { morphAreaHeightPx = it.height }) {
                    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                    val miniHeaderHeight = AppleMusicMiniArtworkSize + 16.dp + topInset
                    val coverShape = FlamingoAdaptiveCornerShape(8.dp, AppleMusicMiniArtworkSize, artworkCornerRadiusDp, 400.dp)
                    SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
                        AnimatedContent(
                            targetState = morphState,
                            transitionSpec = {
                                fadeIn(tween(600, easing = FastOutSlowInEasing)) togetherWith
                                    fadeOut(tween(600, easing = FastOutSlowInEasing))
                            },
                            modifier = Modifier.fillMaxSize(),
                            label = "AppleMusicMorph",
                        ) { targetState ->
                            if (targetState == AppleMusicPlayerState.COVER) {
                                Box(modifier = Modifier.fillMaxSize().playerSeekDoubleTap()) {
                                    AppleMusicSharpArtwork(
                                        scope = scope,
                                        artworkUrl = artworkUrl,
                                        showCanvas = canvasActive,
                                        fadeBottom = !videoShowing,
                                        fullPlayerHeight = boxMaxHeight,
                                        artworkCornerRadiusDp = artworkCornerRadiusDp,
                                        modifier =
                                            Modifier
                                                .fillMaxSize()
                                                .sharedBounds(
                                                    sharedContentState = rememberSharedContentState(key = AM_COVER_ART_KEY),
                                                    animatedVisibilityScope = this@AnimatedContent,
                                                    clipInOverlayDuringTransition = OverlayClip(coverShape),
                                                    boundsTransform =
                                                        BoundsTransform { _, _ ->
                                                            spring(
                                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                                stiffness = Spring.StiffnessMediumLow,
                                                            )
                                                        },
                                                ),
                                    )
                                }
                            } else {
                                Box(modifier = Modifier.fillMaxSize().padding(top = topInset)) {
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        AppleMusicMiniHeader(
                                            scope = scope,
                                            onArtworkClick = restoreCover,
                                            onCloseClick = if (targetState == AppleMusicPlayerState.LYRICS) restoreCover else null,
                                            animatedVisibilityScope = this@AnimatedContent,
                                            coverShape = coverShape,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        if (targetState == AppleMusicPlayerState.QUEUE) {
                                            AppleMusicQueueSheet(
                                                scope = scope,
                                                modifier =
                                                    Modifier.fillMaxSize().animateEnterExit(
                                                        enter =
                                                            slideInVertically(tween(600, easing = FastOutSlowInEasing)) { it / 4 } +
                                                                fadeIn(tween(600)),
                                                        exit =
                                                            fadeOut(tween(400)) +
                                                                slideOutVertically(tween(400, easing = FastOutSlowInEasing)) { it / 4 },
                                                    ),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    NatuneAnimatedVisibility(
                        visible = lyricsOpen,
                        enter = fadeIn(tween(400, easing = FastOutSlowInEasing)),
                        exit = fadeOut(tween(300, easing = FastOutSlowInEasing)),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height((maxHeight - miniHeaderHeight).coerceAtLeast(0.dp))
                                    .offset(y = miniHeaderHeight)
                                    .pointerInput(lyricsOpen, lyricsSwipeDismissThresholdPx) {
                                        if (!lyricsOpen) return@pointerInput
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            while (true) {
                                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                if (!change.pressed) break
                                                val deltaX = change.position.x - down.position.x
                                                val deltaY = change.position.y - down.position.y
                                                if (deltaY < 0f || abs(deltaX) > abs(deltaY)) break
                                                if (deltaY > 0f) change.consume()
                                                if (isAppleMusicLyricsDismissDrag(deltaX, deltaY, lyricsSwipeDismissThresholdPx)) {
                                                    restoreCover()
                                                    break
                                                }
                                            }
                                        }
                                    },
                        ) {
                            if (lyricsContentReady) {
                                NatuneLyricsPane(
                                    scope = scope,
                                    modifier = Modifier.fillMaxSize().padding(horizontal = AppleMusicContentPadding - 16.dp),
                                )
                            }
                        }
                    }
                }

                AppleMusicControlsColumn(
                    scope = scope,
                    availableHeight = boxMaxHeight,
                    onOutputClick = onOutputClick,
                    onQueueClick = toggleQueue,
                    onLyricsClick = toggleLyrics,
                    showTitleRow = !morphOpen,
                    isQueueActive = queueOpen,
                    isLyricsActive = lyricsOpen,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 20.dp),
                )
            }
        }
    }
}

/**
 * The artwork that owns the top of the player: the sleeve centred over the blurred backdrop (shrinking
 * while paused), or the canvas or music video edge to edge, fading out at the bottom into the controls.
 */
@Composable
private fun AppleMusicSharpArtwork(
    scope: NatunePlayerScope,
    artworkUrl: String?,
    showCanvas: Boolean,
    fadeBottom: Boolean,
    fullPlayerHeight: Dp,
    artworkCornerRadiusDp: Dp,
    modifier: Modifier = Modifier,
) {
    val showVideo = scope.uiState.isVideoModeActive
    Box(
        modifier =
            modifier.then(
                if (fadeBottom) {
                    Modifier
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(0.62f to Color.Black, 1f to Color.Transparent),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                } else {
                    Modifier
                },
            ),
    ) {
        when {
            showVideo -> {
                Box(modifier = Modifier.matchParentSize().background(Color.Black))
                LocalPlayerPlatform.current.MusicVideoSurface(
                    modifier = Modifier.matchParentSize(),
                    cornerRadius = 0.dp,
                    fillContainer = true,
                    showControls = false,
                    useSurfaceView = false,
                    onFullscreenClick = null,
                    onPiPClick = null,
                )
            }

            showCanvas -> {
                AsyncImage(
                    url = artworkUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
                NatuneCanvasArtwork(song = scope.song, isPlaying = scope.isPlaying, visible = true, modifier = Modifier.matchParentSize())
            }

            else -> {
                BoxWithConstraints(modifier = Modifier.matchParentSize()) {
                    val horizontalPadding = if (maxWidth < 380.dp) 16.dp else 20.dp
                    val compactHeight = fullPlayerHeight < 760.dp
                    val veryCompactHeight = fullPlayerHeight < 700.dp
                    val artworkMinSize =
                        when {
                            veryCompactHeight -> 200.dp
                            compactHeight -> 216.dp
                            else -> 236.dp
                        }
                    val artworkHeightLimit =
                        minOf(
                            fullPlayerHeight *
                                when {
                                    veryCompactHeight -> 0.32f
                                    compactHeight -> 0.35f
                                    else -> 0.40f
                                },
                            maxHeight * 0.82f,
                        )
                    val artworkSize =
                        (maxWidth - horizontalPadding * 2)
                            .coerceAtMost(minOf(artworkHeightLimit, maxHeight))
                            .coerceAtLeast(minOf(artworkMinSize, maxHeight))
                    val pauseScaleEnabled = Settings.shared.natuneAppleMusicPauseScale
                    val artworkPauseScale by animateFloatAsState(
                        targetValue = if (scope.isPlaying || !pauseScaleEnabled) 1f else 0.92f,
                        animationSpec =
                            if (LocalAnimationsDisabled.current) {
                                snap()
                            } else {
                                tween(
                                    durationMillis = 320,
                                    easing = FastOutSlowInEasing,
                                )
                            },
                        label = "artworkPauseScale",
                    )
                    Box(modifier = Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
                        AsyncImage(
                            url = artworkUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier =
                                Modifier
                                    .size(artworkSize)
                                    .ordinarySleeve(LocalPlayerPresentation.current.hideSleeve)
                                    .graphicsLayer {
                                        scaleX = artworkPauseScale
                                        scaleY = artworkPauseScale
                                        shadowElevation = 8f
                                        clip = true
                                        shape = RoundedCornerShape(artworkCornerRadiusDp)
                                    },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppleMusicControlsColumn(
    scope: NatunePlayerScope,
    availableHeight: Dp,
    onOutputClick: () -> Unit,
    onQueueClick: () -> Unit,
    onLyricsClick: () -> Unit,
    showTitleRow: Boolean,
    isQueueActive: Boolean,
    isLyricsActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val actions = scope.actions
    val compactHeight = PlayerWindowLayout.isCompact(availableHeight.value)
    val veryCompactHeight = PlayerWindowLayout.dropsSecondaryRows(availableHeight.value)
    val titleToScrubberGap =
        if (veryCompactHeight) {
            8.dp
        } else if (compactHeight) {
            14.dp
        } else {
            20.dp
        }
    val scrubberToTransportGap =
        if (veryCompactHeight) {
            12.dp
        } else if (compactHeight) {
            14.dp
        } else {
            18.dp
        }
    val transportToVolumeGap =
        if (veryCompactHeight) {
            8.dp
        } else if (compactHeight) {
            12.dp
        } else {
            16.dp
        }
    val volumeToActionsGap =
        if (veryCompactHeight) {
            12.dp
        } else if (compactHeight) {
            16.dp
        } else {
            22.dp
        }
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = AppleMusicContentPadding), verticalArrangement = Arrangement.Bottom) {
        if (showTitleRow) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    AppleMusicMarqueeLine(
                        text = scope.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        onClick = {
                            scope.song.albumId?.let {
                                actions.collapse()
                                actions.navigateToAlbum(it)
                            }
                        },
                    )
                    AppleMusicMarqueeLine(
                        text = scope.artistNames,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.64f),
                        onClick = {
                            scope.song.artists.firstOrNull()?.id?.let {
                                actions.collapse()
                                actions.navigateToArtist(it)
                            }
                        },
                    )
                }
                Spacer(Modifier.width(12.dp))
                AppleMusicChip(
                    icon = if (scope.isLiked) Res.drawable.natune_player_star_filled else Res.drawable.natune_player_star,
                    iconModifier = Modifier.playerControlMotion(PlayerControlKind.Like, scope.isLiked),
                    tint = Color.White,
                    contentDescription = null,
                    onClick = actions.toggleLike,
                )
                Spacer(Modifier.width(10.dp))
                AppleMusicChip(
                    icon = Res.drawable.natune_player_more_horiz,
                    tint = Color.White,
                    contentDescription = stringResource(Res.string.more_options),
                    onClick = actions.showMenu,
                )
            }
        }

        Spacer(Modifier.height(titleToScrubberGap))
        val currentPosition = scope.sliderPosition ?: scope.positionProvider()
        Column {
            AppleMusicSeekBar(
                position = currentPosition,
                duration = scope.durationMs,
                onScrub = actions.seek,
                onScrubFinished = actions.seekFinished,
            )
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth()) {
                Text(
                    text = makeTimeString(currentPosition),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.55f),
                    modifier = Modifier.align(Alignment.CenterStart),
                )
                if (scope.quality != null && LocalPlayerPresentation.current.showCodec) {
                    CodecBadge(
                        quality = scope.quality,
                        contentColor = Color.White,
                        onClick = actions.showSongDetails,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                Text(
                    text = "-" + makeTimeString((scope.durationMs - currentPosition).coerceAtLeast(0L)),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.55f),
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }
        }

        Spacer(Modifier.height(scrubberToTransportGap))
        val transportIconSize =
            if (veryCompactHeight) {
                40.dp
            } else if (compactHeight) {
                44.dp
            } else {
                AppleMusicTransportIconSize
            }
        val playPauseIconSize =
            if (veryCompactHeight) {
                67.dp
            } else if (compactHeight) {
                73.dp
            } else {
                AppleMusicPlayPauseIconSize
            }
        val playPauseMotion = rememberPlayerControlMotion(PlayerControlKind.PlayPause, scope.isPlaying)
        val previousMotion = rememberPlayerControlMotion(PlayerControlKind.Previous)
        val nextMotion = rememberPlayerControlMotion(PlayerControlKind.Next)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppleMusicTransportButton(
                icon = Res.drawable.natune_apple_skip_previous,
                enabled = scope.canSkipPrevious,
                iconSize = transportIconSize,
                onClick = actions.skipToPrevious,
                contentDescription = stringResource(Res.string.previous),
                motion = previousMotion,
            )
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(playPauseIconSize + 20.dp).clip(CircleShape)) {
                PlayerLoadingCrossfade(scope.isLoading, {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.size(AppleMusicPlayPauseSpinnerSize),
                        strokeWidth = 3.dp,
                    )
                }) {
                    AppleMusicTransportButton(
                        icon = if (scope.isPlaying) Res.drawable.natune_pause_applemusic else Res.drawable.natune_play_applemusic,
                        enabled = true,
                        iconSize = playPauseIconSize,
                        onClick = actions.togglePlayPause,
                        contentDescription = stringResource(if (scope.isPlaying) Res.string.pause else Res.string.play),
                        motion = playPauseMotion,
                    )
                }
            }
            AppleMusicTransportButton(
                icon = Res.drawable.natune_apple_skip_next,
                enabled = scope.canSkipNext,
                iconSize = transportIconSize,
                onClick = actions.skipToNext,
                contentDescription = stringResource(Res.string.next),
                motion = nextMotion,
            )
        }

        Spacer(Modifier.height(transportToVolumeGap))
        if (LocalPlayerPresentation.current.showVolume && !veryCompactHeight) {
            AppleMusicVolumeRow(volume = scope.volume, onVolumeChange = scope.onVolumeChange, modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(volumeToActionsGap))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppleMusicBottomButton(
                icon = Res.drawable.natune_player_lyrics,
                contentDescription = stringResource(Res.string.lyrics),
                onClick = onLyricsClick,
                tint = if (isLyricsActive) Color.White else Color.White.copy(alpha = 0.85f),
            )
            if (scope.supportsCasting) {
                AppleMusicBottomButton(
                    icon = Res.drawable.natune_cast,
                    contentDescription = stringResource(Res.string.cast),
                    onClick = onOutputClick,
                )
            }
            AppleMusicBottomButton(
                icon = Res.drawable.natune_player_queue_music,
                contentDescription = stringResource(Res.string.queue),
                onClick = onQueueClick,
                tint = if (isQueueActive) Color.White else Color.White.copy(alpha = 0.85f),
            )
        }
    }
}

/** The collapsed header the cover morphs into: thumbnail, title and artist, star, more and close. */
@Composable
private fun SharedTransitionScope.AppleMusicMiniHeader(
    scope: NatunePlayerScope,
    onArtworkClick: () -> Unit,
    onCloseClick: (() -> Unit)?,
    animatedVisibilityScope: AnimatedVisibilityScope,
    coverShape: FlamingoAdaptiveCornerShape,
    modifier: Modifier = Modifier,
) {
    val actions = scope.actions
    Row(
        modifier = modifier.padding(horizontal = AppleMusicContentPadding, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(AppleMusicMiniArtworkSize)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = false, radius = AppleMusicMiniArtworkSize / 2),
                        onClick = onArtworkClick,
                    ).sharedBounds(
                        sharedContentState = rememberSharedContentState(key = AM_COVER_ART_KEY),
                        animatedVisibilityScope = animatedVisibilityScope,
                        clipInOverlayDuringTransition = OverlayClip(coverShape),
                        boundsTransform =
                            BoundsTransform {
                                _,
                                _,
                                ->
                                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                            },
                    ),
        ) {
            AsyncImage(
                url = scope.artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().ordinarySleeve(LocalPlayerPresentation.current.hideSleeve),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            AppleMusicMarqueeLine(
                text = scope.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                onClick = {
                    scope.song.albumId?.let {
                        actions.collapse()
                        actions.navigateToAlbum(it)
                    }
                },
            )
            AppleMusicMarqueeLine(
                text = scope.artistNames,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White.copy(alpha = 0.7f),
                onClick = {
                    scope.song.artists.firstOrNull()?.id?.let {
                        actions.collapse()
                        actions.navigateToArtist(it)
                    }
                },
            )
        }
        AppleMusicChip(
            icon = if (scope.isLiked) Res.drawable.natune_player_star_filled else Res.drawable.natune_player_star,
            iconModifier = Modifier.playerControlMotion(PlayerControlKind.Like, scope.isLiked),
            tint = Color.White,
            contentDescription = null,
            onClick = actions.toggleLike,
        )
        Spacer(Modifier.width(8.dp))
        AppleMusicChip(
            icon = Res.drawable.natune_player_more_horiz,
            tint = Color.White,
            contentDescription = stringResource(Res.string.more_options),
            onClick = if (onCloseClick != null) actions.showLyricsMenu else actions.showMenu,
        )
        if (onCloseClick != null) {
            Spacer(Modifier.width(8.dp))
            AppleMusicChip(
                icon = Res.drawable.natune_close,
                tint = Color.White,
                contentDescription = stringResource(Res.string.close),
                onClick = onCloseClick,
            )
        }
    }
}
