/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * Player design ported from Flamingo (yos.music.player) by shouryadixit — GPLv3,
 * https://github.com/shouryadixitisverycool/Flamingo
 * The Flamingo player (4nx3b/ArchiveTune dev, after Flamingo's NowPlaying): album and queue pages
 * in one surface, the artwork morphing between them, and the animated canvas flying into the
 * playing bar when the queue opens. Kotlin Multiplatform port for Natune.
 */

@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.metrolist.shared.ui.natune.player.flamingo

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.EaseOutQuart
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.maximum_volume
import com.metrolist.shared.generated.resources.minimum_volume
import com.metrolist.shared.generated.resources.natune_artist
import com.metrolist.shared.generated.resources.natune_flamingo_earphone
import com.metrolist.shared.generated.resources.natune_flamingo_np_airplay
import com.metrolist.shared.generated.resources.natune_flamingo_np_favorite
import com.metrolist.shared.generated.resources.natune_flamingo_np_favorited
import com.metrolist.shared.generated.resources.natune_flamingo_np_fforward
import com.metrolist.shared.generated.resources.natune_flamingo_np_lyrics
import com.metrolist.shared.generated.resources.natune_flamingo_np_lyricson
import com.metrolist.shared.generated.resources.natune_flamingo_np_more
import com.metrolist.shared.generated.resources.natune_flamingo_np_more_fill
import com.metrolist.shared.generated.resources.natune_flamingo_np_pause
import com.metrolist.shared.generated.resources.natune_flamingo_np_play
import com.metrolist.shared.generated.resources.natune_flamingo_np_queue
import com.metrolist.shared.generated.resources.natune_flamingo_np_queueon
import com.metrolist.shared.generated.resources.natune_flamingo_np_rewind
import com.metrolist.shared.generated.resources.natune_flamingo_np_volume
import com.metrolist.shared.generated.resources.natune_flamingo_np_volume_full
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.previous
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.BlurredArtworkBackground
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.haptics.rememberMetrolistHaptics
import com.metrolist.shared.ui.natune.kit.CodecBadge
import com.metrolist.shared.ui.natune.kit.FlamingoAdaptiveCornerShape
import com.metrolist.shared.ui.natune.kit.FlamingoHaptics
import com.metrolist.shared.ui.natune.kit.LocalAnimationsDisabled
import com.metrolist.shared.ui.natune.kit.LocalPlayerPresentation
import com.metrolist.shared.ui.natune.kit.MarqueeText
import com.metrolist.shared.ui.natune.kit.NatuneCanvasArtwork
import com.metrolist.shared.ui.natune.kit.NatuneCustomSlider
import com.metrolist.shared.ui.natune.kit.NatunePlayerScope
import com.metrolist.shared.ui.natune.kit.PlayerControlKind
import com.metrolist.shared.ui.natune.kit.PlayerWindowLayout
import com.metrolist.shared.ui.natune.kit.ShadowImageWithCache
import com.metrolist.shared.ui.natune.kit.ShadowType
import com.metrolist.shared.ui.natune.kit.ordinarySleeve
import com.metrolist.shared.ui.natune.kit.overlayEffect
import com.metrolist.shared.ui.natune.kit.playerControlMotion
import com.metrolist.shared.ui.natune.kit.playerSeekDoubleTap
import com.metrolist.shared.ui.natune.kit.rememberAudioOutputName
import com.metrolist.shared.ui.natune.kit.rememberHasCanvas
import com.metrolist.shared.ui.natune.kit.rememberPlayerControlMotion
import com.metrolist.shared.ui.natune.kit.rememberSystemOutputSwitcher
import com.metrolist.shared.ui.navigation.NavigationBackHandler
import com.metrolist.shared.ui.player.LocalPlayerPlatform
import com.metrolist.shared.viewmodels.PlayerViewModel.SongUiModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.TimeSource

private const val ANIM_DURATION_MILLIS = 300
private const val SHARE_ALBUM_KEY = "flamingoAlbum"
private const val FLAMINGO_SHARP_STAGE_FADE_START = 0.50f
private const val FLAMINGO_CANVAS_PAGE_FADE_MS = 650
private const val FLAMINGO_CANVAS_FLIGHT_MS = 600
private val FlamingoCanvasFlightCornerDp = 5.dp
private const val FLAMINGO_CANVAS_FLIGHT_ALPHA_IN_MS = 300
private const val FLAMINGO_CANVAS_FLIGHT_HANDOFF_MS = 280

/** The frost band below the canvas: the cover blurred this far, so it reads as the canvas's own glow. */
private val FlamingoCanvasBackdropBlurRadius = 96.dp

// Alpha-mask stops for the frost band's top edge: the top 16% fades in, so the boundary between the
// band and the plain background above it never reads as a hard seam.
private val FlamingoBandTopFeatherBrush = Brush.verticalGradient(0f to Color.Transparent, 0.16f to Color.Black, 1f to Color.Black)

// The video stays square through departure and cruise and only picks up the bar slot's corner
// radius in the final quarter of the flight, as it lands behind the rounded thumbnail.
private fun canvasFlightCornerT(progress: Float): Float = ((progress - 0.75f) / 0.25f).coerceIn(0f, 1f)

private val FlamingoCanvasScrimBrush =
    Brush.verticalGradient(
        0f to Color.Black.copy(alpha = 0.35f),
        0.5f to Color.Black.copy(alpha = 0.50f),
        1f to Color.Black.copy(alpha = 0.75f),
    )

private val FlamingoSharpStageFadeBrush = Brush.verticalGradient(FLAMINGO_SHARP_STAGE_FADE_START to Color.Black, 1f to Color.Transparent)

private fun formatTime(seconds: Long): String {
    val minutes = seconds / 60
    val secs = seconds % 60
    return "$minutes:${if (secs < 10) "0$secs" else "$secs"}"
}

@Composable
fun FlamingoPlayerContent(
    scope: NatunePlayerScope,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxSize().playerSeekDoubleTap(),
        contentColor = Color.White,
        color = Color.Transparent,
    ) {
        val mediaMetadata = scope.song
        val actions = scope.actions
        val coroutineScope = rememberCoroutineScope()
        val haptics = rememberMetrolistHaptics()
        val density = LocalDensity.current
        val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val animationsDisabled = LocalAnimationsDisabled.current
        val clock = remember { TimeSource.Monotonic.markNow() }

        val presentation = LocalPlayerPresentation.current
        val showVolumeBar = presentation.showVolume
        val albumRadius = presentation.radius(8.dp)
        val albumOverlayShape = remember(albumRadius) { FlamingoAdaptiveCornerShape(5.dp, 69.dp, albumRadius, 400.dp) }
        val backgroundEffect = Settings.shared.natuneFlamingoBackgroundEffect
        val isPlayingStatusLambda = rememberUpdatedState(scope.isPlaying)

        val videoShowing = scope.uiState.isVideoModeActive
        val canvasVisualActive = rememberHasCanvas(mediaMetadata) && !videoShowing
        val canvasFrostAllowed = !presentation.sharedBackground
        var canvasShowing by remember(mediaMetadata.id) { mutableStateOf(false) }
        val canvasBackdropReveal by animateFloatAsState(
            targetValue = if (canvasVisualActive && canvasFrostAllowed && canvasShowing) 1f else 0f,
            animationSpec = if (animationsDisabled) snap() else tween(durationMillis = 650, easing = FastOutSlowInEasing),
            label = "flamingo-canvas-backdrop-reveal",
        )
        val canvasFrostBlurPx = with(density) { FlamingoCanvasBackdropBlurRadius.toPx() }

        var titleTopInRootY by remember { mutableStateOf<Float?>(null) }
        var backgroundTopY by remember { mutableFloatStateOf(0f) }
        var backgroundLeftX by remember { mutableFloatStateOf(0f) }
        var backgroundSizePx by remember { mutableStateOf(IntSize.Zero) }
        val sharpStageHeight: Dp? = titleTopInRootY?.let { top -> with(density) { (top - backgroundTopY).coerceAtLeast(0f).toDp() } }
        // The album-stage rect: player top down to the title row, the region the canvas flight departs from.
        val sharpStageHeightPx: Float =
            titleTopInRootY?.let { top -> (top - backgroundTopY).coerceAtLeast(0f) } ?: (backgroundSizePx.height * 0.55f)

        // Animated height of the bottom controls (0 when hidden); the queue list tracks it.
        var controlsOverlayHeightPx by remember { mutableFloatStateOf(0f) }
        val lastClickTime = remember { mutableLongStateOf(0L) }
        val showControl = rememberSaveable(key = "FlamingoNowPlaying_showControl") { mutableStateOf(true) }
        var nowPage by rememberSaveable(key = "FlamingoNowPlaying_nowPage") { mutableStateOf(FlamingoPage.ALBUM) }
        LaunchedEffect(mediaMetadata.id) { nowPage = FlamingoPage.ALBUM }

        val nowPageLambda = rememberUpdatedState(nowPage)
        val showControlLambda = rememberUpdatedState(showControl.value)

        // The overlay artwork covers the page morph for exactly as long as the transition runs.
        val pageMorphState = remember { MutableTransitionState(nowPage) }
        pageMorphState.targetState = nowPage
        val pageMorphTransition = rememberTransition(pageMorphState, label = "FlamingoPageMorph")
        val pageMorphRunning = !pageMorphState.isIdle
        val overlayArtworkReveal by animateFloatAsState(
            targetValue = if (pageMorphRunning || nowPage != FlamingoPage.ALBUM) 1f else 0f,
            animationSpec = if (animationsDisabled) snap() else tween(durationMillis = 280, easing = FastOutSlowInEasing),
            label = "flamingo-overlay-artwork-reveal",
        )

        // The queue page hands the backdrop back to the floating blurred artwork.
        val pageTakesBackdrop = nowPage == FlamingoPage.PLAYING_LIST
        val canvasSurfacesAlpha by animateFloatAsState(
            targetValue = if (pageTakesBackdrop) 0f else 1f,
            animationSpec =
                if (animationsDisabled) {
                    snap()
                } else {
                    tween(
                        durationMillis = FLAMINGO_CANVAS_PAGE_FADE_MS,
                        easing = FastOutSlowInEasing,
                    )
                },
            label = "flamingo-canvas-surfaces-fade",
        )
        // The stage's video stays visible while it flies into the bar slot; its decoder pauses only
        // once the page fade has actually landed.
        var canvasStagePlaybackActive by remember { mutableStateOf(true) }
        LaunchedEffect(pageTakesBackdrop) {
            if (pageTakesBackdrop) {
                snapshotFlow { canvasSurfacesAlpha }.first { it <= 0f }
                canvasStagePlaybackActive = false
            } else {
                canvasStagePlaybackActive = true
            }
        }

        val canvasStageOnAlbum = nowPage == FlamingoPage.ALBUM
        var canvasStageSurfaceVisible by remember { mutableStateOf(true) }
        val canvasFlightAnim = remember { Animatable(0f) }
        val canvasStageAlphaAnim = remember { Animatable(1f) }
        var canvasFlightSlotRect by remember { mutableStateOf<Rect?>(null) }

        LaunchedEffect(mediaMetadata.id, canvasVisualActive) {
            if (canvasVisualActive && nowPage == FlamingoPage.ALBUM) {
                canvasFlightAnim.snapTo(0f)
                canvasStageAlphaAnim.snapTo(1f)
            }
        }

        // The canvas flight: the video stage itself shrinks from its album geometry into the
        // playing-bar slot; the static artwork only takes over after the flight lands.
        LaunchedEffect(canvasStageOnAlbum) {
            if (canvasStageOnAlbum) {
                canvasStageSurfaceVisible = true
                launch {
                    canvasStageAlphaAnim.animateTo(
                        1f,
                        tween(durationMillis = FLAMINGO_CANVAS_FLIGHT_ALPHA_IN_MS, easing = FastOutSlowInEasing),
                    )
                }
                canvasFlightAnim.animateTo(0f, tween(durationMillis = FLAMINGO_CANVAS_FLIGHT_MS, easing = FastOutSlowInEasing))
            } else {
                canvasFlightAnim.animateTo(1f, tween(durationMillis = FLAMINGO_CANVAS_FLIGHT_MS, easing = FastOutSlowInEasing))
                canvasStageAlphaAnim.animateTo(0f, tween(durationMillis = FLAMINGO_CANVAS_FLIGHT_HANDOFF_MS, easing = FastOutSlowInEasing))
                canvasStageSurfaceVisible = false
            }
        }

        if (nowPage != FlamingoPage.ALBUM) {
            NavigationBackHandler { nowPage = FlamingoPage.ALBUM }
        }

        val artworkUrl = mediaMetadata.displayThumbnail
        var artistPickerOpen by remember { mutableStateOf(false) }

        // Only the lyrics page tucks the controls away; the queue keeps them, as Apple Music does.
        LaunchedEffect(showControlLambda.value, nowPageLambda.value, lastClickTime.longValue) {
            if (nowPageLambda.value != FlamingoPage.LYRIC && !showControlLambda.value) showControl.value = true
            if (showControlLambda.value) {
                val time = 2500L
                delay(time)
                if (clock.elapsedNow().inWholeMilliseconds - lastClickTime.longValue >= time && nowPageLambda.value == FlamingoPage.LYRIC) {
                    showControl.value = false
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val boxMaxHeight = maxHeight
            val landscape = maxWidth > maxHeight
            // A floating pop-up is "portrait" yet only a few hundred dp tall: split its box.
            val stages = PlayerWindowLayout.stackedStages(boxMaxHeight.value)
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .onGloballyPositioned {
                                backgroundTopY = it.positionInRoot().y
                                backgroundLeftX = it.positionInRoot().x
                                backgroundSizePx = it.size
                            },
                ) {
                    if (!presentation.sharedBackground) {
                        FlamingoFloatingLight(
                            albumUrl = { artworkUrl },
                            isPlaying = { isPlayingStatusLambda.value },
                            modifier = Modifier.fillMaxSize(),
                            nowPage = { nowPageLambda.value },
                            backgroundEffect = backgroundEffect,
                        )
                    }

                    if (!videoShowing && canvasVisualActive && !landscape) {
                        val stageFraction = sharpStageHeight?.let { (it / boxMaxHeight).coerceIn(0.1f, 1f) } ?: 0.55f
                        val frostFraction = (1f - FLAMINGO_SHARP_STAGE_FADE_START * stageFraction).coerceIn(0.2f, 1f)

                        // The frost band: the cover blurred into a glow under the canvas. The feather
                        // softens the band's top edge so it never reads as a seam.
                        Box(
                            modifier =
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .fillMaxHeight(frostFraction)
                                    .graphicsLayer {
                                        compositingStrategy = CompositingStrategy.Offscreen
                                        alpha = canvasSurfacesAlpha * canvasBackdropReveal
                                    }.drawWithContent {
                                        drawContent()
                                        drawRect(brush = FlamingoBandTopFeatherBrush, blendMode = BlendMode.DstIn)
                                    },
                        ) {
                            if (canvasFrostAllowed) {
                                BlurredArtworkBackground(
                                    url = artworkUrl,
                                    blurRadiusPx = canvasFrostBlurPx,
                                    modifier = Modifier.matchParentSize(),
                                )
                            }
                        }

                        Box(
                            modifier =
                                Modifier
                                    .matchParentSize()
                                    .graphicsLayer { alpha = canvasSurfacesAlpha * canvasBackdropReveal }
                                    .then(if (presentation.sharedBackground) Modifier else Modifier.background(FlamingoCanvasScrimBrush)),
                        )

                        val flightModifier =
                            canvasFlightSlotRect?.let { slot ->
                                Modifier
                                    .offset {
                                        val eased = canvasFlightAnim.value
                                        IntOffset(
                                            lerp(0f, slot.left - backgroundLeftX, eased).roundToInt(),
                                            lerp(0f, slot.top - backgroundTopY, eased).roundToInt(),
                                        )
                                    }.layout { measurable, _ ->
                                        val eased = canvasFlightAnim.value
                                        val w = lerp(backgroundSizePx.width.toFloat(), slot.width, eased)
                                        val h = lerp(sharpStageHeightPx, slot.height, eased)
                                        val placeable =
                                            measurable.measure(
                                                Constraints.fixed(w.roundToInt().coerceAtLeast(1), h.roundToInt().coerceAtLeast(1)),
                                            )
                                        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                                    }.graphicsLayer {
                                        shape =
                                            RoundedCornerShape(FlamingoCanvasFlightCornerDp * canvasFlightCornerT(canvasFlightAnim.value))
                                        clip = true
                                    }
                            } ?: Modifier

                        FlamingoCanvasStage(
                            song = mediaMetadata,
                            isPlaying = isPlayingStatusLambda.value && canvasStagePlaybackActive,
                            onShowingChange = { canvasShowing = it },
                            stageHeight = sharpStageHeight,
                            fadeStrength = { (1f - canvasFlightAnim.value * 2.5f).coerceIn(0f, 1f) },
                            staticArtworkUrl = artworkUrl,
                            surfacesAlpha = canvasStageAlphaAnim.value,
                            surfacesVisible = canvasStageSurfaceVisible,
                            modifier = flightModifier,
                        )

                        // Static hand-off layer: transparent during the flight, fading in as the stage
                        // lands, then parked at the slot behind the bar's own artwork.
                        val canvasFlightOverlayAlpha = 1f - canvasStageAlphaAnim.value
                        if ((canvasFlightAnim.value > 0.005f || canvasFlightOverlayAlpha > 0.005f) && canvasFlightSlotRect != null) {
                            AsyncImage(
                                url = artworkUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier =
                                    flightModifier.graphicsLayer {
                                        alpha = if (presentation.hideSleeve) 0f else canvasFlightOverlayAlpha
                                    },
                            )
                        }
                    }
                }
            }

            if (!landscape) {
                SharedTransitionLayout {
                    pageMorphTransition.AnimatedContent(
                        transitionSpec = {
                            fadeIn(tween(durationMillis = 600, easing = FastOutSlowInEasing)) togetherWith
                                fadeOut(tween(durationMillis = 600, easing = FastOutSlowInEasing))
                        },
                        modifier = Modifier.fillMaxSize(),
                    ) { page ->
                        val pageBoundsScope = this@AnimatedContent
                        val albumSharedBounds =
                            Modifier.sharedBounds(
                                sharedContentState = rememberSharedContentState(key = SHARE_ALBUM_KEY),
                                animatedVisibilityScope = pageBoundsScope,
                                clipInOverlayDuringTransition = OverlayClip(albumOverlayShape),
                                boundsTransform =
                                    BoundsTransform { _, _ ->
                                        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                                    },
                            )
                        when (page) {
                            FlamingoPage.ALBUM -> {
                                Box(Modifier.fillMaxSize()) {
                                    Column(Modifier.fillMaxSize().clickable(enabled = false, onClick = {})) {
                                        Column(Modifier.padding(top = topInset + 22.dp).fillMaxHeight(stages.artworkFraction)) {
                                            FlamingoAlbum(
                                                modifier = albumSharedBounds,
                                                artworkUrl = artworkUrl,
                                                isPlaying = { isPlayingStatusLambda.value },
                                                canvasActive = canvasVisualActive,
                                                videoShowing = videoShowing,
                                                overlayArtworkReveal = overlayArtworkReveal,
                                            )
                                            AnimatedContent(
                                                targetState = mediaMetadata,
                                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                                modifier =
                                                    Modifier
                                                        .padding(horizontal = 32.dp)
                                                        .onGloballyPositioned { coords -> titleTopInRootY = coords.positionInRoot().y },
                                            ) { metadata ->
                                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                                    Column(Modifier.fillMaxWidth().weight(1f).padding(end = 15.dp)) {
                                                        MarqueeText(
                                                            text = metadata.title,
                                                            fontSize = 19.5.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            modifier = Modifier.fillMaxWidth(),
                                                        )
                                                        MarqueeText(
                                                            text = metadata.artists.joinToString(", ") { it.name },
                                                            fontSize = 18.5.sp,
                                                            color = Color.White.copy(alpha = 0.35f),
                                                            modifier =
                                                                Modifier
                                                                    .fillMaxWidth()
                                                                    .overlayEffect()
                                                                    .clickable(
                                                                        interactionSource = remember { MutableInteractionSource() },
                                                                        indication = null,
                                                                        onClick = {
                                                                            FlamingoHaptics.click(haptics)
                                                                            artistPickerOpen = true
                                                                        },
                                                                    ),
                                                        )
                                                    }
                                                    FlamingoActionButtonsRow(
                                                        currentSongLiked = scope.isLiked,
                                                        onLikeClick = actions.toggleLike,
                                                        onMoreClick = actions.showMenu,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            else -> {
                                Column(
                                    Modifier
                                        .fillMaxSize()
                                        .padding(top = topInset + 22.dp)
                                        .clickable(enabled = false, onClick = {}),
                                ) {
                                    FlamingoPlayingBar(
                                        modifier = albumSharedBounds,
                                        artworkUrl = artworkUrl,
                                        mediaMetadata = mediaMetadata,
                                        currentSongLiked = scope.isLiked,
                                        onLikeClick = actions.toggleLike,
                                        onAlbumClick = { nowPage = FlamingoPage.ALBUM },
                                        onMoreClick = actions.showMenu,
                                        onArtworkSlotPositioned = { canvasFlightSlotRect = it },
                                        onArtistClick = { artistPickerOpen = true },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Column(Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth().padding(top = topInset + 20.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .overlayEffect()
                            .size(width = 32.dp, height = 4.5.dp)
                            .background(Color(0x4DFFFFFF), RoundedCornerShape(2.25.dp)),
                    )
                }
            }

            if (landscape) {
                FlamingoLandscape(
                    scope = scope,
                    queueOpen = nowPage == FlamingoPage.PLAYING_LIST,
                    videoShowing = videoShowing,
                    showVolumeBar = showVolumeBar,
                    availableHeight = boxMaxHeight,
                    nowPage = { nowPageLambda.value },
                    onPlaylist = {
                        nowPage =
                            if (nowPageLambda.value == FlamingoPage.PLAYING_LIST) FlamingoPage.ALBUM else FlamingoPage.PLAYING_LIST
                    },
                    onArtistClick = { artistPickerOpen = true },
                    modifier = Modifier.padding(top = topInset + 28.dp),
                )
            } else {
                AnimatedVisibility(
                    visible = nowPage == FlamingoPage.PLAYING_LIST,
                    enter = fadeIn(tween(ANIM_DURATION_MILLIS)),
                    exit = fadeOut(tween(ANIM_DURATION_MILLIS)),
                    modifier = Modifier.fillMaxSize().padding(top = topInset + 114.dp),
                ) {
                    Column(Modifier.fillMaxSize().clickable(enabled = false, onClick = {})) {
                        FlamingoPlayingList(
                            scope = scope,
                            bottomOverlayPx = { controlsOverlayHeightPx },
                            onControlsPoke = {
                                if (!showControlLambda.value) showControl.value = true
                                lastClickTime.longValue = clock.elapsedNow().inWholeMilliseconds
                            },
                        )
                    }
                }

                Column(Modifier.fillMaxSize().padding(top = topInset), verticalArrangement = Arrangement.Bottom) {
                    Box(Modifier.fillMaxHeight(stages.controlsFraction).fillMaxWidth()) {
                        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Bottom) {
                            AnimatedVisibility(
                                visible = showControl.value,
                                modifier =
                                    Modifier.onGloballyPositioned { coords ->
                                        controlsOverlayHeightPx = coords.size.height.toFloat()
                                    },
                                enter = fadeIn() + expandVertically(expandFrom = Alignment.Top, initialHeight = { (it / 1.4).toInt() }),
                                exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top, targetHeight = { (it / 1.4).toInt() }),
                            ) {
                                FlamingoPlayerControl(
                                    scope = scope,
                                    showVolumeBar = showVolumeBar,
                                    nowPage = { nowPageLambda.value },
                                    // Lyrics open the shared lyrics page every other style uses.
                                    onLyrics = actions.toggleLyrics,
                                    onPlaylist = {
                                        nowPage =
                                            if (nowPageLambda.value ==
                                                FlamingoPage.PLAYING_LIST
                                            ) {
                                                FlamingoPage.ALBUM
                                            } else {
                                                FlamingoPage.PLAYING_LIST
                                            }
                                    },
                                    onSlider = {
                                        showControl.value = true
                                        lastClickTime.longValue = clock.elapsedNow().inWholeMilliseconds
                                    },
                                    onQualityClick = actions.showSongDetails,
                                    availableHeight = boxMaxHeight,
                                    modifier = Modifier.padding(top = stages.topGap),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (artistPickerOpen) {
            FlamingoArtistPickerSheet(
                mediaMetadata = mediaMetadata,
                onOpenArtist = { id ->
                    actions.collapse()
                    actions.navigateToArtist(id)
                },
                onDismiss = { artistPickerOpen = false },
            )
        }
    }
}

@Composable
private fun FlamingoPopupDismissScrim(onDismiss: () -> Unit) {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
    )
}

@Composable
private fun FlamingoPopupPanel(
    alpha: Float,
    scale: Float,
    transformOrigin: TransformOrigin,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier =
            modifier
                .graphicsLayer {
                    this.alpha = alpha
                    this.scaleX = scale
                    this.scaleY = scale
                    this.transformOrigin = transformOrigin
                    this.shadowElevation = 16.dp.toPx()
                    this.shape = RoundedCornerShape(16.dp)
                    this.clip = false
                }.background(Color.Black.copy(alpha = 0.65f * alpha), RoundedCornerShape(16.dp))
                .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}),
        content = content,
    )
}

@Composable
private fun FlamingoArtistPickerSheet(
    mediaMetadata: SongUiModel,
    onOpenArtist: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberMetrolistHaptics()
    val coroutineScope = rememberCoroutineScope()
    var dismissed by remember { mutableStateOf(false) }
    NavigationBackHandler(enabled = !dismissed) { dismissed = true }

    val slideAnim = remember { Animatable(60f) }
    val alphaAnim = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (dismissed) return@LaunchedEffect
        coroutineScope.launch {
            slideAnim.animateTo(
                0f,
                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
            )
        }
        coroutineScope.launch { alphaAnim.animateTo(1f, tween(200)) }
    }
    LaunchedEffect(dismissed) {
        if (!dismissed) return@LaunchedEffect
        coroutineScope.launch { alphaAnim.animateTo(0f, tween(180)) }.join()
        onDismiss()
    }

    // Collaborations stored as one artist ("A & B") are split so each name opens on its own.
    val separators = Settings.shared.artistSeparators
    val splitArtists =
        remember(mediaMetadata.artists, separators) {
            if (separators.isEmpty()) {
                mediaMetadata.artists.map { it.name to it.id }
            } else {
                val separatorRegex = "[${Regex.escape(separators)}]".toRegex()
                mediaMetadata.artists.flatMap { artist ->
                    val parts =
                        artist.name
                            .split(separatorRegex)
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                    if (parts.size > 1) parts.map { it to artist.id } else listOf(artist.name to artist.id)
                }
            }
        }

    Box(modifier = Modifier.fillMaxSize()) {
        FlamingoPopupDismissScrim(onDismiss = { if (!dismissed) dismissed = true })
        val density = LocalDensity.current
        FlamingoPopupPanel(
            alpha = alphaAnim.value,
            scale = 1f,
            transformOrigin = TransformOrigin(0.5f, 1f),
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 30.dp)
                    .graphicsLayer { translationY = with(density) { slideAnim.value.dp.toPx() } }
                    .fillMaxWidth()
                    .widthIn(max = 360.dp),
        ) {
            Column(Modifier.padding(vertical = 8.dp)) {
                splitArtists.forEachIndexed { index, (name, artistId) ->
                    if (index > 0) {
                        Box(
                            modifier =
                                Modifier
                                    .padding(horizontal = 14.dp)
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(Color.White.copy(alpha = 0.16f)),
                        )
                    }
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        FlamingoHaptics.click(haptics)
                                        if (artistId != null) {
                                            dismissed = true
                                            onOpenArtist(artistId)
                                        }
                                    },
                                ).padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(36.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.natune_artist),
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.6f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = name,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Flamingo's landscape layout: the cover on the left, the title and controls on the right. The queue
 * replaces the cover, so it never covers the controls that close it.
 */
@Composable
private fun FlamingoLandscape(
    scope: NatunePlayerScope,
    queueOpen: Boolean,
    videoShowing: Boolean,
    showVolumeBar: Boolean,
    availableHeight: Dp,
    nowPage: () -> String,
    onPlaylist: () -> Unit,
    onArtistClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val actions = scope.actions
    val haptics = rememberMetrolistHaptics()
    val skipActions = rememberUpdatedState(actions)
    val swipe =
        if (LocalPlayerPresentation.current.swipeArtwork) {
            Modifier.pointerInput(Unit) {
                val threshold = 72.dp.toPx()
                var dragged = 0f
                detectHorizontalDragGestures(
                    onDragStart = { dragged = 0f },
                    onDragEnd = {
                        if (dragged <= -threshold) {
                            skipActions.value.skipToNext()
                        } else if (dragged >= threshold) {
                            skipActions.value.skipToPrevious()
                        }
                    },
                ) { change, amount ->
                    change.consume()
                    dragged += amount
                }
            }
        } else {
            Modifier
        }
    Row(
        modifier =
            modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    WindowInsets.systemBars
                        .union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                ),
    ) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
            if (queueOpen) {
                Column(Modifier.fillMaxSize()) {
                    FlamingoPlayingList(scope = scope, bottomOverlayPx = { 0f }, onControlsPoke = {})
                }
            } else if (videoShowing) {
                LocalPlayerPlatform.current.MusicVideoSurface(
                    modifier =
                        Modifier
                            .padding(16.dp)
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(16.dp)),
                    cornerRadius = 16.dp,
                    fillContainer = true,
                    showControls = false,
                    useSurfaceView = false,
                    onFullscreenClick = null,
                    onPiPClick = null,
                )
            } else {
                val available = (maxWidth - 96.dp).coerceAtLeast(0.dp)
                val coverSize = available.coerceAtMost(maxHeight * 0.68f).coerceAtLeast(minOf(220.dp, available, maxHeight))
                Box(Modifier.fillMaxSize().then(swipe), contentAlignment = Alignment.Center) {
                    FlamingoLandscapeCover(scope.artworkUrl, scope.isPlaying, coverSize)
                }
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Bottom) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    MarqueeText(
                        text = scope.title,
                        fontSize = 19.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    MarqueeText(
                        text = scope.artistNames,
                        fontSize = 18.5.sp,
                        color = Color.White.copy(alpha = 0.35f),
                        modifier =
                            Modifier.fillMaxWidth().overlayEffect().clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    FlamingoHaptics.click(haptics)
                                    onArtistClick()
                                },
                            ),
                    )
                }
                FlamingoActionButtonsRow(
                    currentSongLiked = scope.isLiked,
                    onLikeClick = actions.toggleLike,
                    onMoreClick = actions.showMenu,
                )
            }
            FlamingoPlayerControl(
                scope = scope,
                showVolumeBar = showVolumeBar,
                nowPage = nowPage,
                onLyrics = actions.toggleLyrics,
                onPlaylist = onPlaylist,
                onSlider = {},
                onQualityClick = actions.showSongDetails,
                availableHeight = availableHeight,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun FlamingoLandscapeCover(
    artworkUrl: String?,
    isPlaying: Boolean,
    size: Dp,
) {
    val presentation = LocalPlayerPresentation.current
    val springSpec: AnimationSpec<Float> = remember { SpringSpec(stiffness = 300f, dampingRatio = 1f, visibilityThreshold = 0.001f) }
    val tweenSpec: AnimationSpec<Float> = remember { TweenSpec(durationMillis = 350, easing = EaseOutQuart) }
    val scale by animateFloatAsState(
        targetValue = if (isPlaying) 0f else 1f,
        animationSpec =
            when {
                LocalAnimationsDisabled.current -> snap()
                isPlaying -> springSpec
                else -> tweenSpec
            },
        visibilityThreshold = 0.001f,
    )
    val inset = (7 + (27 * scale)).dp
    ShadowImageWithCache(
        dataLambda = { artworkUrl },
        contentDescription = null,
        modifier =
            Modifier
                .size(size)
                .ordinarySleeve(presentation.hideSleeve)
                .graphicsLayer { compositingStrategy = CompositingStrategy.ModulateAlpha }
                .padding(start = inset, end = inset, bottom = inset),
        cornerRadius = presentation.radius(8.dp),
        shadowOverlay = true,
    )
}

@Composable
private fun ColumnScope.FlamingoAlbum(
    modifier: Modifier,
    artworkUrl: String?,
    isPlaying: () -> Boolean,
    canvasActive: Boolean,
    videoShowing: Boolean,
    overlayArtworkReveal: Float,
) {
    val presentation = LocalPlayerPresentation.current
    val animationsDisabled = LocalAnimationsDisabled.current
    if (videoShowing) {
        Box(
            Modifier
                .weight(1f)
                .padding(top = 20.dp)
                .padding(horizontal = 15.dp)
                .padding(bottom = 33.dp),
            contentAlignment = Alignment.Center,
        ) {
            ShadowImageWithCache(
                dataLambda = { artworkUrl },
                contentDescription = null,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .graphicsLayer {
                            compositingStrategy = CompositingStrategy.ModulateAlpha
                            alpha = overlayArtworkReveal.coerceAtLeast(1f / 255f)
                        }.then(modifier),
                shadowOverlay = true,
            )
            LocalPlayerPlatform.current.MusicVideoSurface(
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(16.dp)),
                cornerRadius = 16.dp,
                fillContainer = true,
                showControls = false,
                useSurfaceView = false,
                onFullscreenClick = null,
                onPiPClick = null,
            )
        }
        return
    }

    if (canvasActive) {
        Box(Modifier.weight(1f))
        return
    }

    Box(
        Modifier
            .weight(1f)
            .padding(top = 20.dp)
            .padding(horizontal = 15.dp)
            .padding(bottom = 33.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val springSpec: AnimationSpec<Float> = remember { SpringSpec(stiffness = 300f, dampingRatio = 1f, visibilityThreshold = 0.001f) }
        val tweenSpec: AnimationSpec<Float> = remember { TweenSpec(durationMillis = 350, easing = EaseOutQuart) }
        val scale by animateFloatAsState(
            targetValue = if (isPlaying()) 0f else 1f,
            animationSpec =
                if (animationsDisabled) {
                    snap()
                } else if (isPlaying()) {
                    springSpec
                } else {
                    tweenSpec
                },
            visibilityThreshold = 0.001f,
        )
        val dp = (7 + (27 * scale)).dp
        ShadowImageWithCache(
            dataLambda = { artworkUrl },
            contentDescription = null,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.ModulateAlpha }
                    .padding(start = dp, end = dp, bottom = dp)
                    .then(modifier)
                    .ordinarySleeve(presentation.hideSleeve),
            cornerRadius = presentation.radius(8.dp),
            shadowOverlay = true,
        )
    }
}

@Composable
private fun FlamingoCanvasStage(
    song: SongUiModel,
    isPlaying: Boolean,
    onShowingChange: (Boolean) -> Unit,
    stageHeight: Dp?,
    staticArtworkUrl: String?,
    fadeStrength: () -> Float = { 1f },
    surfacesAlpha: Float = 1f,
    surfacesVisible: Boolean = true,
    modifier: Modifier = Modifier,
) {
    var canvasFrameReady by remember(song.id) { mutableStateOf(false) }
    val staticBaseAlpha by animateFloatAsState(
        targetValue = if (canvasFrameReady) 0f else 1f,
        animationSpec = if (LocalAnimationsDisabled.current) snap() else tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "flamingo-canvas-static-base",
    )
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .then(if (stageHeight != null) Modifier.height(stageHeight) else Modifier.fillMaxHeight(0.55f))
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                    alpha = surfacesAlpha
                }.drawWithContent {
                    drawContent()
                    drawRect(brush = FlamingoSharpStageFadeBrush, blendMode = BlendMode.DstIn, alpha = fadeStrength())
                },
    ) {
        if (staticBaseAlpha > 0.01f) {
            AsyncImage(
                url = staticArtworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize().graphicsLayer { alpha = staticBaseAlpha },
            )
        }
        NatuneCanvasArtwork(
            song = song,
            isPlaying = isPlaying,
            visible = surfacesVisible,
            preferTall = true,
            onShowingChange = {
                canvasFrameReady = it
                onShowingChange(it)
            },
            modifier = Modifier.matchParentSize(),
        )
    }
}

@Composable
private fun FlamingoActionButtonsRow(
    currentSongLiked: Boolean,
    onLikeClick: () -> Unit,
    onMoreClick: () -> Unit,
    playerMenuOpen: Boolean = false,
) {
    val haptics = rememberMetrolistHaptics()
    Row(modifier = Modifier.overlayEffect(), verticalAlignment = Alignment.CenterVertically) {
        val dp = 28.dp
        Box(
            modifier =
                Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(
                        onClick = {
                            FlamingoHaptics.click(haptics)
                            onLikeClick()
                        },
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                    ),
            contentAlignment = Alignment.CenterEnd,
        ) {
            AnimatedContent(
                targetState = currentSongLiked,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier.playerControlMotion(PlayerControlKind.Like, currentSongLiked),
            ) { liked ->
                if (liked) {
                    Icon(
                        painterResource(Res.drawable.natune_flamingo_np_favorited),
                        contentDescription = null,
                        modifier = Modifier.size(dp),
                    )
                } else {
                    Icon(
                        painterResource(Res.drawable.natune_flamingo_np_favorite),
                        contentDescription = null,
                        modifier = Modifier.overlayEffect().size(dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(2.dp))

        Box(
            modifier =
                Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onMoreClick, indication = null, interactionSource = remember { MutableInteractionSource() }),
            contentAlignment = Alignment.CenterStart,
        ) {
            AnimatedContent(
                targetState = playerMenuOpen,
                transitionSpec = { fadeIn(tween(durationMillis = 300)) togetherWith fadeOut(tween(durationMillis = 300)) },
            ) { menuOpen ->
                if (menuOpen) {
                    Icon(
                        painterResource(Res.drawable.natune_flamingo_np_more_fill),
                        contentDescription = null,
                        modifier = Modifier.size(dp),
                    )
                } else {
                    Icon(
                        painterResource(Res.drawable.natune_flamingo_np_more),
                        contentDescription = null,
                        modifier = Modifier.overlayEffect().size(dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun FlamingoPlayingBar(
    modifier: Modifier,
    artworkUrl: String?,
    mediaMetadata: SongUiModel,
    currentSongLiked: Boolean,
    onLikeClick: () -> Unit,
    onAlbumClick: () -> Unit,
    onMoreClick: () -> Unit,
    onArtworkSlotPositioned: ((Rect) -> Unit)? = null,
    onArtistClick: () -> Unit = {},
) {
    val haptics = rememberMetrolistHaptics()
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 22.dp)
            .height(70.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShadowImageWithCache(
            dataLambda = { artworkUrl },
            contentDescription = null,
            modifier =
                modifier
                    .size(69.dp)
                    .ordinarySleeve(LocalPlayerPresentation.current.hideSleeve)
                    .onGloballyPositioned { coordinates ->
                        onArtworkSlotPositioned?.invoke(
                            Rect(
                                offset = coordinates.positionInRoot(),
                                size = Size(coordinates.size.width.toFloat(), coordinates.size.height.toFloat()),
                            ),
                        )
                    }.clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = onAlbumClick),
            cornerRadius = 5.dp,
            shadowType = ShadowType.Small,
            shadowOverlay = true,
        )
        Column(Modifier.fillMaxWidth().weight(1f).padding(start = 12.dp, end = 15.dp)) {
            MarqueeText(
                text = mediaMetadata.title,
                fontSize = 16.5.sp,
                fontWeight = FontWeight.Medium,
                style = LocalTextStyle.current.copy(lineHeight = 16.5.sp),
                modifier = Modifier.fillMaxWidth(),
            )
            MarqueeText(
                text = mediaMetadata.artists.joinToString(", ") { it.name },
                fontSize = 15.sp,
                color = Color.White.copy(alpha = 0.35f),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .overlayEffect()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                FlamingoHaptics.click(haptics)
                                onArtistClick()
                            },
                        ),
            )
        }
        FlamingoActionButtonsRow(currentSongLiked = currentSongLiked, onLikeClick = onLikeClick, onMoreClick = onMoreClick)
    }
}

/** The output button: the earphone glyph and the device name while headphones are connected. */
@Composable
private fun RowScope.FlamingoAirPlay(
    supportsCasting: Boolean,
    onOpenCast: () -> Unit,
) {
    val audioDeviceName = rememberAudioOutputName()
    val showName = audioDeviceName != null
    val systemOutputSwitcher = rememberSystemOutputSwitcher()
    val onOutputClick: () -> Unit = if (supportsCasting) onOpenCast else systemOutputSwitcher ?: {}
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(
        modifier =
            Modifier
                .heightIn(min = 53.dp)
                .height(navBottomInset + 48.dp)
                .weight(1f)
                .clickable(onClick = onOutputClick, indication = null, interactionSource = remember { MutableInteractionSource() }),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.height(36.dp), contentAlignment = Alignment.Center) {
            AnimatedContent(
                targetState = showName,
                transitionSpec = { (scaleIn(initialScale = 0.3f) + fadeIn()).togetherWith(scaleOut(targetScale = 0.3f) + fadeOut()) },
                contentAlignment = Alignment.Center,
            ) { connected ->
                if (connected) {
                    Icon(painterResource(Res.drawable.natune_flamingo_earphone), contentDescription = null, modifier = Modifier.size(27.dp))
                } else {
                    Icon(
                        painterResource(Res.drawable.natune_flamingo_np_airplay),
                        contentDescription = null,
                        modifier = Modifier.size(21.5.dp),
                    )
                }
            }
        }
        AnimatedVisibility(
            showName,
            enter = scaleIn(initialScale = 0.3f) + fadeIn(),
            exit = scaleOut(targetScale = 0.3f) + fadeOut(),
        ) {
            Text(
                text = audioDeviceName.orEmpty(),
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                lineHeight = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FlamingoPlayerControl(
    scope: NatunePlayerScope,
    availableHeight: Dp,
    showVolumeBar: Boolean,
    nowPage: () -> String,
    onLyrics: () -> Unit,
    onPlaylist: () -> Unit,
    onSlider: () -> Unit,
    onQualityClick: () -> Unit = {},
    modifier: Modifier,
) {
    val haptics = rememberMetrolistHaptics()
    val actions = scope.actions
    val playingDuration = scope.durationMs
    val sliderPosition = remember { mutableFloatStateOf(0f) }
    val isSliding = remember { mutableStateOf(false) }
    val playedTime = remember { mutableStateOf("0:00") }
    val remainingTime = remember { mutableStateOf("-0:00") }
    val latestPositionProvider = rememberUpdatedState(scope.positionProvider)
    val latestDuration = rememberUpdatedState(playingDuration)

    // Flamingo ticks its clock once a second rather than on every position update.
    LaunchedEffect(Unit) {
        var lastPosition = -1L
        while (true) {
            val duration = latestDuration.value
            val position = latestPositionProvider.value()
            if (!isSliding.value && duration > 0L) {
                val totalSeconds = position.coerceAtLeast(0) / 1000
                if (totalSeconds != lastPosition) {
                    playedTime.value = formatTime(totalSeconds)
                    sliderPosition.floatValue = position.coerceAtLeast(0).toFloat()
                    remainingTime.value = "-${formatTime(duration.coerceAtLeast(0) / 1000 - totalSeconds)}"
                    lastPosition = totalSeconds
                }
            }
            delay(1000)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 25.dp).padding(bottom = 15.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val sliderEngage by animateFloatAsState(
            targetValue = if (isSliding.value) 1f else 0f,
            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
            label = "flamingoSeekEngage",
        )
        NatuneCustomSlider(
            value = sliderPosition.floatValue,
            onValueChange = { newValue ->
                isSliding.value = true
                sliderPosition.floatValue = newValue
                val newTotalSeconds = newValue.toLong() / 1000
                playedTime.value = formatTime(newTotalSeconds)
                remainingTime.value = "-${formatTime(playingDuration / 1000 - newTotalSeconds)}"
                actions.seek(newValue.toLong())
                onSlider()
            },
            onValueChangeFinished = {
                FlamingoHaptics.longClick(haptics)
                actions.seek(sliderPosition.floatValue.toLong())
                actions.seekFinished()
                isSliding.value = false
            },
            valueRange = 0f..playingDuration.toFloat().coerceAtLeast(0f),
            colors = SliderDefaults.colors(activeTrackColor = Color.White, inactiveTrackColor = Color(0x0DFFFFFF)),
            modifier = Modifier.overlayEffect().alpha(0.45f + 0.4f * sliderEngage).height(18.dp),
            thumb = { Spacer(modifier = Modifier.size(0.dp)) },
            track = { _ ->
                FlamingoTrack(
                    activeFraction = if (playingDuration > 0L) (sliderPosition.floatValue / playingDuration).coerceIn(0f, 1f) else 0f,
                    height = 7.dp + 4.dp * sliderEngage,
                    engage = sliderEngage,
                )
            },
        )

        Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp, horizontal = 7.dp).height(22.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = playedTime.value,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.3.sp,
                    color = Color.White.copy(alpha = 0.3f),
                    modifier = Modifier.overlayEffect(),
                )
                Text(
                    text = remainingTime.value,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.3.sp,
                    color = Color.White.copy(alpha = 0.3f),
                    modifier = Modifier.overlayEffect(),
                )
            }
            if (LocalPlayerPresentation.current.showCodec && scope.quality != null) {
                Box(modifier = Modifier.fillMaxWidth().height(20.dp), contentAlignment = Alignment.Center) {
                    CodecBadge(quality = scope.quality, onClick = onQualityClick)
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val previousMotion = rememberPlayerControlMotion(PlayerControlKind.Previous)
            val nextMotion = rememberPlayerControlMotion(PlayerControlKind.Next)
            Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier =
                        Modifier.size(61.dp).clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = false),
                            onClick = {
                                FlamingoHaptics.click(haptics)
                                previousMotion.tap()
                                actions.skipToPrevious()
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(Res.drawable.natune_flamingo_np_rewind),
                        contentDescription = stringResource(Res.string.previous),
                        modifier = Modifier.fillMaxSize().padding(10.dp).then(previousMotion.modifier),
                    )
                }
                Spacer(modifier = Modifier.width(43.dp))
                Box(
                    modifier =
                        Modifier.size(58.5.dp).clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = false),
                            onClick = {
                                FlamingoHaptics.click(haptics)
                                actions.togglePlayPause()
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = scope.isPlaying,
                        transitionSpec = {
                            (
                                scaleIn(
                                    initialScale = 0.3f,
                                ) + fadeIn()
                            ).togetherWith(scaleOut(targetScale = 0.3f) + fadeOut())
                        },
                    ) { playing ->
                        if (playing) {
                            Icon(
                                painterResource(Res.drawable.natune_flamingo_np_pause),
                                contentDescription = stringResource(Res.string.pause),
                                modifier = Modifier.fillMaxSize().padding(10.dp),
                            )
                        } else {
                            Icon(
                                painterResource(Res.drawable.natune_flamingo_np_play),
                                contentDescription = stringResource(Res.string.play),
                                modifier = Modifier.fillMaxSize().padding(9.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(43.dp))
                Box(
                    modifier =
                        Modifier.size(61.dp).clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = false),
                            onClick = {
                                FlamingoHaptics.click(haptics)
                                nextMotion.tap()
                                actions.skipToNext()
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(Res.drawable.natune_flamingo_np_fforward),
                        contentDescription = stringResource(Res.string.next),
                        modifier = Modifier.fillMaxSize().padding(10.dp).then(nextMotion.modifier),
                    )
                }
            }
        }

        if (showVolumeBar && PlayerWindowLayout.showsVolumeRow(availableHeight.value)) {
            FlamingoVolumeSlider(volume = scope.volume, onVolumeChange = scope.onVolumeChange, onSlider = onSlider)
        }

        Row(
            modifier = Modifier.overlayEffect().fillMaxWidth().alpha(0.4f),
            horizontalArrangement = Arrangement.Center,
        ) {
            val dp = 32.dp
            Box(
                modifier =
                    Modifier
                        .height(36.dp)
                        .weight(1f)
                        .clickable(onClick = onLyrics, indication = null, interactionSource = remember { MutableInteractionSource() }),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(targetState = scope.isLyricsVisible, transitionSpec = { fadeIn() togetherWith fadeOut() }) { lyricsOn ->
                    Icon(
                        painterResource(if (lyricsOn) Res.drawable.natune_flamingo_np_lyricson else Res.drawable.natune_flamingo_np_lyrics),
                        contentDescription = null,
                        modifier = Modifier.size(dp),
                    )
                }
            }
            Spacer(modifier = Modifier.weight(0.1f))
            FlamingoAirPlay(supportsCasting = scope.supportsCasting, onOpenCast = scope.actions.openCast)
            Spacer(modifier = Modifier.weight(0.1f))
            Box(
                modifier =
                    Modifier
                        .height(36.dp)
                        .weight(1f)
                        .clickable(onClick = onPlaylist, indication = null, interactionSource = remember { MutableInteractionSource() }),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = nowPage() == FlamingoPage.PLAYING_LIST,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                ) { queueOn ->
                    Icon(
                        painterResource(if (queueOn) Res.drawable.natune_flamingo_np_queueon else Res.drawable.natune_flamingo_np_queue),
                        contentDescription = null,
                        modifier = Modifier.size(dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FlamingoVolumeSlider(
    volume: Float,
    onVolumeChange: (Float) -> Unit,
    onSlider: () -> Unit,
) {
    val haptics = rememberMetrolistHaptics()
    val interactions = remember { MutableInteractionSource() }
    val sliding by interactions.collectIsDraggedAsState()
    val animationsDisabled = LocalAnimationsDisabled.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .padding(end = 1.5.dp)
                .padding(horizontal = 8.dp)
                .padding(top = 4.dp, bottom = 2.5.dp)
                .overlayEffect()
                .alpha(0.45f),
    ) {
        Icon(
            painter = painterResource(Res.drawable.natune_flamingo_np_volume),
            contentDescription = stringResource(Res.string.minimum_volume),
            modifier = Modifier.size(20.dp),
        )
        val volumeEngage by animateFloatAsState(
            targetValue = if (sliding) 1f else 0f,
            animationSpec = if (animationsDisabled) snap() else tween(durationMillis = 180, easing = FastOutSlowInEasing),
            label = "flamingoVolumeEngage",
        )
        NatuneCustomSlider(
            value = volume,
            onValueChange = { newValue ->
                onVolumeChange(newValue)
                onSlider()
            },
            valueRange = 0f..1f,
            interactionSource = interactions,
            colors = SliderDefaults.colors(activeTrackColor = Color.White, inactiveTrackColor = Color(0x0DFFFFFF)),
            modifier = Modifier.weight(1f).padding(start = 1.5.dp, end = 5.dp),
            thumb = { Spacer(modifier = Modifier.size(0.dp)) },
            track = { _ ->
                FlamingoTrack(
                    activeFraction = volume.coerceIn(0f, 1f),
                    height = 7.dp + 4.dp * volumeEngage,
                    engage = volumeEngage,
                )
            },
            onValueChangeFinished = { FlamingoHaptics.longClick(haptics) },
        )
        Icon(
            painter = painterResource(Res.drawable.natune_flamingo_np_volume_full),
            contentDescription = stringResource(Res.string.maximum_volume),
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun FlamingoTrack(
    activeFraction: Float,
    modifier: Modifier = Modifier,
    height: Dp,
    engage: Float = 0f,
) {
    val inactiveTrackColor = Color.White.copy(alpha = 0.5f)
    val activeTrackColor = Color.White
    Box(modifier.fillMaxWidth().height(height)) {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val isRtl = layoutDirection == LayoutDirection.Rtl
            val sliderLeft = Offset(0f, center.y)
            val sliderRight = Offset(size.width, center.y)
            val sliderStart = if (isRtl) sliderRight else sliderLeft
            val sliderEnd = if (isRtl) sliderLeft else sliderRight
            val trackStrokeWidth = height.toPx()

            if (engage > 0.01f) {
                val halo1 = trackStrokeWidth + 4.dp.toPx() * engage
                drawRoundRect(
                    color = activeTrackColor.copy(alpha = 0.10f * engage),
                    topLeft = Offset(0f, center.y - halo1 / 2f),
                    size = Size(size.width, halo1),
                    cornerRadius = CornerRadius(halo1 / 2f),
                )
                val halo2 = trackStrokeWidth + 8.dp.toPx() * engage
                drawRoundRect(
                    color = activeTrackColor.copy(alpha = 0.05f * engage),
                    topLeft = Offset(0f, center.y - halo2 / 2f),
                    size = Size(size.width, halo2),
                    cornerRadius = CornerRadius(halo2 / 2f),
                )
            }

            drawRoundRect(
                color = inactiveTrackColor,
                topLeft = Offset(0f, center.y - trackStrokeWidth / 2f),
                size = Size(size.width, trackStrokeWidth),
                cornerRadius = CornerRadius(trackStrokeWidth / 2f),
            )
            val sliderValueEnd = Offset(sliderStart.x + (sliderEnd.x - sliderStart.x) * activeFraction, center.y)
            val activeLeft = minOf(sliderStart.x, sliderValueEnd.x)
            val activeWidth = abs(sliderValueEnd.x - sliderStart.x)
            if (activeWidth > 0f) {
                drawRoundRect(
                    color = activeTrackColor,
                    topLeft = Offset(activeLeft, center.y - trackStrokeWidth / 2f),
                    size = Size(activeWidth, trackStrokeWidth),
                    cornerRadius = CornerRadius(trackStrokeWidth / 2f),
                )
            }
        }
    }
}
