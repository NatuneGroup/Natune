/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * The Natune lyrics page: the Apple-Music-style sheet with a grabber, the track header, the lyrics
 * in the chosen renderer, the scrubber, transport and volume that hide while the song plays and
 * return on touch, and the provider / more / close footer. A drag down from the top dismisses it.
 * It opens with Metrolist's own lyrics transition (see NatunePlayerHost). Kotlin Multiplatform port
 * for Natune.
 */

package com.metrolist.shared.ui.natune.lyrics

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.close
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.lyrics_from_source
import com.metrolist.shared.generated.resources.lyrics_not_found
import com.metrolist.shared.generated.resources.maximum_volume
import com.metrolist.shared.generated.resources.minimum_volume
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.natune_close
import com.metrolist.shared.generated.resources.natune_more_horiz
import com.metrolist.shared.generated.resources.natune_music_note
import com.metrolist.shared.generated.resources.natune_player_fast_forward
import com.metrolist.shared.generated.resources.natune_player_pause
import com.metrolist.shared.generated.resources.natune_player_play
import com.metrolist.shared.generated.resources.natune_player_volume_min
import com.metrolist.shared.generated.resources.natune_player_volume_up
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.previous
import com.metrolist.shared.settings.NatuneLyricsBackgroundStyle
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.BlurredArtworkBackground
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.natune.kit.LocalPlayerPresentation
import com.metrolist.shared.ui.natune.kit.LosslessOrStats
import com.metrolist.shared.ui.natune.kit.MarqueeText
import com.metrolist.shared.ui.natune.kit.NatuneLyricsPane
import com.metrolist.shared.ui.natune.kit.NatunePlayerScope
import com.metrolist.shared.ui.natune.kit.PlayerWindowLayout
import com.metrolist.shared.ui.natune.kit.blurBackdropFootprint
import com.metrolist.shared.ui.natune.kit.makeTimeString
import com.metrolist.shared.ui.natune.kit.movingBlurWanderMaxDriftDp
import com.metrolist.shared.ui.natune.kit.playerSeekDoubleTap
import com.metrolist.shared.ui.natune.kit.rememberBlurWanderDrift
import com.metrolist.shared.ui.natune.player.applemusic.AppleMusicFlatSlider
import com.metrolist.shared.ui.navigation.NavigationBackHandler
import com.metrolist.shared.ui.player.LocalPlayerBackgroundAnimating
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

private val FallbackGradient = listOf(Color(0xFF202020), Color(0xFF141414), Color(0xFF050505))
private val LyricsSwipeStartRegion = 144.dp
private val LyricsSwipeDismissThreshold = 96.dp
private val LyricsSheetSidePadding = 16.dp
private val SheetChromeTarget = 48.dp
private val BackdropBlur = 46.dp
private const val MOVING_BLUR_SCALE = 2.4f
private const val CONTROLS_AUTO_HIDE_MS = 4_000L
private const val SWIPE_DOMINANCE = 1.5f

/** A downward drag far enough, and steep enough, puts the sheet away. */
private fun isLyricsDismissDrag(
    deltaX: Float,
    deltaY: Float,
    thresholdPx: Float,
): Boolean = deltaY >= thresholdPx && deltaY > abs(deltaX) * SWIPE_DOMINANCE

@Composable
fun NatuneLyricsScreen(
    scope: NatunePlayerScope,
    modifier: Modifier = Modifier,
) {
    val onBack = scope.actions.toggleLyrics
    NavigationBackHandler(enabled = true, onBack = onBack)
    val backgroundStyle = Settings.shared.natuneLyricsBackgroundStyle
    val followTheme = backgroundStyle == NatuneLyricsBackgroundStyle.FOLLOW_THEME
    val foreground = if (followTheme) MaterialTheme.colorScheme.onSurface else Color.White
    val density = LocalDensity.current
    val swipeStartRegionPx = with(density) { LyricsSwipeStartRegion.toPx() }
    val swipeDismissThresholdPx = with(density) { LyricsSwipeDismissThreshold.toPx() }
    val colors = remember(scope.gradientColors) { scope.gradientColors.ifEmpty { FallbackGradient } }

    var controlsVisible by remember { mutableStateOf(true) }
    var interactionEpoch by remember { mutableIntStateOf(0) }
    val scrubbing = scope.sliderPosition != null
    val autoHide = scope.isPlaying && !scrubbing
    LaunchedEffect(autoHide, interactionEpoch) {
        if (!autoHide) {
            controlsVisible = true
            return@LaunchedEffect
        }
        delay(CONTROLS_AUTO_HIDE_MS)
        controlsVisible = false
    }
    val onInteraction: () -> Unit = {
        controlsVisible = true
        interactionEpoch++
    }
    val currentOnInteraction by rememberUpdatedState(onInteraction)
    val currentOnBack by rememberUpdatedState(onBack)

    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxSize()
                .pointerInput(swipeStartRegionPx, swipeDismissThresholdPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        currentOnInteraction()
                        if (down.position.y <= swipeStartRegionPx) {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                val deltaX = change.position.x - down.position.x
                                val deltaY = change.position.y - down.position.y
                                if (deltaY < 0f || abs(deltaX) > abs(deltaY)) break
                                if (deltaY > 0f) change.consume()
                                if (isLyricsDismissDrag(deltaX, deltaY, swipeDismissThresholdPx)) {
                                    currentOnBack()
                                    break
                                }
                            }
                        }
                    }
                },
    ) {
        LyricsScreenBackground(style = backgroundStyle, scope = scope, colors = colors)
        // Swallows touches so nothing underneath the sheet reacts to them.
        Box(Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {})

        val wideArrangement = PlayerWindowLayout.usesWideArrangement(maxWidth.value, maxHeight.value)
        val compactHeight = PlayerWindowLayout.isCompact(maxHeight.value)
        val showVolumeSetting = LocalPlayerPresentation.current.showVolume
        Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
            Grabber(onClick = onBack)
            TrackHeader(
                scope = scope,
                foreground = foreground,
                compact = compactHeight,
                modifier = Modifier.fillMaxWidth().padding(horizontal = LyricsSheetSidePadding),
            )
            if (wideArrangement) {
                val controlsFraction by animateFloatAsState(
                    if (controlsVisible) 1f else 0f,
                    tween(180),
                    label = "lyrics-landscape-controls",
                )
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 36.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NatuneLyricsPane(
                        scope = scope,
                        textColor = foreground,
                        modifier =
                            Modifier.weight(1.15f + 0.85f * (1f - controlsFraction)).fillMaxHeight().padding(
                                end =
                                    32.dp * controlsFraction,
                            ),
                    )
                    if (controlsFraction > 0f) {
                        Column(
                            modifier =
                                Modifier.weight(0.85f * controlsFraction).widthIn(max = 420.dp).graphicsLayer {
                                    alpha =
                                        controlsFraction
                                },
                            verticalArrangement = Arrangement.Center,
                        ) {
                            LyricsControls(
                                scope,
                                foreground,
                                showVolume = showVolumeSetting && !compactHeight,
                                onInteraction,
                                Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            } else {
                NatuneLyricsPane(
                    scope = scope,
                    textColor = foreground,
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = LyricsSheetSidePadding),
                )
                AnimatedVisibility(
                    visible = controlsVisible,
                    enter = fadeIn(tween(120)) + slideInVertically(tween(180)) { it / 6 },
                    exit = fadeOut(tween(90)) + slideOutVertically(tween(140)) { it / 8 },
                ) {
                    LyricsControls(
                        scope = scope,
                        foreground = foreground,
                        showVolume = showVolumeSetting && !compactHeight,
                        onInteraction = onInteraction,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = LyricsSheetSidePadding),
                    )
                }
            }
            LyricsFooter(
                scope = scope,
                foreground = foreground,
                modifier = Modifier.fillMaxWidth().padding(horizontal = LyricsSheetSidePadding, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun LyricsScreenBackground(
    style: NatuneLyricsBackgroundStyle,
    scope: NatunePlayerScope,
    colors: List<Color>,
) {
    Box(
        modifier =
            Modifier.fillMaxSize().background(
                if (style ==
                    NatuneLyricsBackgroundStyle.FOLLOW_THEME
                ) {
                    MaterialTheme.colorScheme.surface
                } else {
                    Color.Black
                },
            ),
    ) {
        when (style) {
            NatuneLyricsBackgroundStyle.DEFAULT -> {
                AppleBackground(scope, colors)
            }

            NatuneLyricsBackgroundStyle.MOVING_BLUR -> {
                MovingBlurBackground(scope, colors)
            }

            NatuneLyricsBackgroundStyle.FOLLOW_THEME -> {
                Unit
            }

            NatuneLyricsBackgroundStyle.COLORING -> {
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(colors.map { it.copy(alpha = 0.92f) }.let { if (it.size >= 2) it else it + Color.Black }),
                    ),
                )
            }
        }
    }
}

@Composable
private fun AppleBackground(
    scope: NatunePlayerScope,
    colors: List<Color>,
) {
    val blurPx = with(LocalDensity.current) { BackdropBlur.toPx() }
    val brush =
        remember(colors) {
            Brush.verticalGradient(
                listOf(
                    colors.getOrElse(0) { FallbackGradient[0] }.copy(alpha = 0.88f),
                    colors.getOrElse(1) { FallbackGradient[1] }.copy(alpha = 0.76f),
                    colors.getOrElse(2) { FallbackGradient[2] }.copy(alpha = 0.96f),
                ),
            )
        }
    val bottomScrim = remember { Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.28f))) }
    Box(modifier = Modifier.fillMaxSize().background(FallbackGradient.last())) {
        Crossfade(targetState = scope.artworkUrl, animationSpec = tween(700), label = "lyrics-apple-background") { url ->
            if (url != null) {
                BlurredArtworkBackground(
                    url = url,
                    blurRadiusPx = blurPx,
                    modifier =
                        Modifier.fillMaxSize().playerSeekDoubleTap().graphicsLayer {
                            alpha =
                                0.62f
                        },
                )
            }
        }
        Box(Modifier.fillMaxSize().background(brush))
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.18f)))
        Box(Modifier.fillMaxSize().background(bottomScrim))
    }
}

@Composable
private fun MovingBlurBackground(
    scope: NatunePlayerScope,
    colors: List<Color>,
) {
    val blurPx = with(LocalDensity.current) { BackdropBlur.toPx() }
    val brush =
        remember(colors) {
            Brush.verticalGradient(
                listOf(
                    colors.getOrElse(0) { FallbackGradient[0] }.copy(alpha = 0.55f),
                    colors.getOrElse(1) { FallbackGradient[1] }.copy(alpha = 0.42f),
                    colors.getOrElse(2) { FallbackGradient[2] }.copy(alpha = 0.62f),
                ),
            )
        }
    val bottomScrim = remember { Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.10f))) }
    val driftToPx = with(LocalDensity.current) { 1.dp.toPx() }
    BoxWithConstraints(modifier = Modifier.fillMaxSize().clipToBounds().background(FallbackGradient.last())) {
        val maxDrift = movingBlurWanderMaxDriftDp(maxWidth, maxHeight)
        val wander =
            rememberBlurWanderDrift(
                active = scope.isLyricsVisible && scope.artworkUrl != null && LocalPlayerBackgroundAnimating.current,
                maxDriftDp = maxDrift,
            )
        val footprint =
            remember(maxWidth, maxHeight) { blurBackdropFootprint(maxWidth, maxHeight, MOVING_BLUR_SCALE, MOVING_BLUR_SCALE, maxDrift) }
        Crossfade(targetState = scope.artworkUrl, animationSpec = tween(700), label = "lyrics-moving-blur-bg") { url ->
            if (url != null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    BlurredArtworkBackground(
                        url = url,
                        blurRadiusPx = blurPx,
                        modifier =
                            Modifier
                                .requiredSize(footprint)
                                .playerSeekDoubleTap()
                                .graphicsLayer {
                                    scaleX = MOVING_BLUR_SCALE
                                    scaleY = MOVING_BLUR_SCALE
                                    translationX = wander.xDp.floatValue * driftToPx
                                    translationY = wander.yDp.floatValue * driftToPx
                                    rotationZ = wander.rotationDeg.floatValue
                                },
                    )
                }
            }
        }
        Box(Modifier.fillMaxSize().background(brush))
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.18f)))
        Box(Modifier.fillMaxSize().background(bottomScrim))
    }
}

@Composable
private fun Grabber(onClick: () -> Unit) {
    val description = stringResource(Res.string.close)
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(28.dp)
                .semantics { contentDescription = description }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ),
    )
}

/** The cover beside the title and artist, the cover as tall as the two lines of text. */
@Composable
private fun TrackHeader(
    scope: NatunePlayerScope,
    foreground: Color,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val gap = with(LocalDensity.current) { (if (compact) 8.dp else 14.dp).roundToPx() }
    Layout(
        modifier = modifier.fillMaxWidth(),
        content = {
            Box(
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(foreground.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    url = scope.artworkUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (scope.artworkUrl == null) {
                    Icon(
                        painterResource(Res.drawable.natune_music_note),
                        null,
                        Modifier.fillMaxSize(0.42f),
                        tint = foreground.copy(alpha = 0.72f),
                    )
                }
            }
            Column(verticalArrangement = Arrangement.Center) {
                MarqueeText(
                    text = scope.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = foreground,
                )
                MarqueeText(text = scope.artistNames, style = MaterialTheme.typography.bodyLarge, color = foreground.copy(alpha = 0.72f))
            }
        },
    ) { measurables, constraints ->
        val usable = (constraints.maxWidth - gap).coerceAtLeast(0)
        val textHeight = measurables[1].minIntrinsicHeight(usable)
        val reservedEdge = textHeight.coerceIn(0, usable)
        val text =
            measurables[1].measure(
                Constraints(maxWidth = (constraints.maxWidth - reservedEdge - gap).coerceAtLeast(0), maxHeight = constraints.maxHeight),
            )
        val edge = text.height.coerceIn(0, usable)
        val artwork = measurables[0].measure(Constraints.fixed(edge, edge))
        val height = constraints.constrainHeight(maxOf(text.height, artwork.height))
        layout(constraints.maxWidth, height) {
            artwork.placeRelative(0, (height - artwork.height) / 2)
            text.placeRelative(edge + gap, (height - text.height) / 2)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LyricsControls(
    scope: NatunePlayerScope,
    foreground: Color,
    showVolume: Boolean,
    onInteraction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val actions = scope.actions
    val duration = scope.durationMs
    val hasDuration = duration > 0L
    val safeDuration = if (hasDuration) duration else 1L
    val position = (scope.sliderPosition ?: scope.positionProvider()).coerceIn(0L, safeDuration)
    val remaining = (safeDuration - position).coerceAtLeast(0L)
    Column(modifier = modifier.offset(y = (-4).dp), horizontalAlignment = Alignment.CenterHorizontally) {
        AppleMusicFlatSlider(
            fraction = position.toFloat() / safeDuration.toFloat(),
            onFractionChange = { actions.seek((it * safeDuration).toLong()) },
            onFractionChangeFinished = actions.seekFinished,
            enabled = hasDuration,
            idleTrackHeight = 8.dp,
            pressedTrackHeight = 8.dp,
            trackColor = foreground.copy(alpha = 0.28f),
            fillColor = foreground.copy(alpha = 0.94f),
            modifier = Modifier.fillMaxWidth(),
        )
        Box(modifier = Modifier.fillMaxWidth().padding(top = 2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(makeTimeString(position), style = MaterialTheme.typography.labelMedium, color = foreground.copy(alpha = 0.54f))
                Text(
                    if (hasDuration) "-${makeTimeString(remaining)}" else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = foreground.copy(alpha = 0.54f),
                )
            }
            if (LocalPlayerPresentation.current.showCodec) {
                LosslessOrStats(
                    quality = scope.quality,
                    contentColor = foreground,
                    modifier = Modifier.align(Alignment.Center).padding(horizontal = 8.dp),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LyricsTransportButton(
                Res.drawable.natune_player_fast_forward,
                stringResource(Res.string.previous),
                44.dp,
                68.dp,
                foreground,
                mirrored = true,
            ) {
                onInteraction()
                actions.skipToPrevious()
            }
            IconButton(
                onClick = {
                    onInteraction()
                    actions.togglePlayPause()
                },
                modifier = Modifier.size(74.dp),
            ) {
                if (scope.isLoading) {
                    CircularWavyProgressIndicator(modifier = Modifier.size(42.dp), color = foreground)
                } else {
                    Icon(
                        painter =
                            painterResource(
                                if (scope.isPlaying) Res.drawable.natune_player_pause else Res.drawable.natune_player_play,
                            ),
                        contentDescription = stringResource(if (scope.isPlaying) Res.string.pause else Res.string.play),
                        tint = foreground,
                        modifier = Modifier.size(54.dp),
                    )
                }
            }
            LyricsTransportButton(
                Res.drawable.natune_player_fast_forward,
                stringResource(Res.string.next),
                44.dp,
                68.dp,
                foreground,
                mirrored = false,
            ) {
                onInteraction()
                actions.skipToNext()
            }
        }
        if (showVolume) {
            Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painterResource(Res.drawable.natune_player_volume_min),
                    stringResource(Res.string.minimum_volume),
                    Modifier.size(17.dp),
                    tint = foreground.copy(alpha = 0.66f),
                )
                AppleMusicFlatSlider(
                    fraction = scope.volume.coerceIn(0f, 1f),
                    onFractionChange = {
                        onInteraction()
                        scope.onVolumeChange(it)
                    },
                    idleTrackHeight = 8.dp,
                    pressedTrackHeight = 8.dp,
                    trackColor = foreground.copy(alpha = 0.24f),
                    fillColor = foreground.copy(alpha = 0.88f),
                    modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
                )
                Icon(
                    painterResource(Res.drawable.natune_player_volume_up),
                    stringResource(Res.string.maximum_volume),
                    Modifier.size(19.dp),
                    tint = foreground.copy(alpha = 0.66f),
                )
            }
        }
    }
}

@Composable
private fun LyricsFooter(
    scope: NatunePlayerScope,
    foreground: Color,
    modifier: Modifier = Modifier,
) {
    val providerName = scope.uiState.lyricsProvider.orEmpty()
    Row(
        modifier = modifier.padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
    ) {
        Box(
            modifier =
                Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .background(foreground.copy(alpha = 0.10f))
                    .clickable(onClick = scope.actions.showLyricsMenu)
                    .padding(horizontal = 16.dp, vertical = 7.dp),
        ) {
            Text(
                text =
                    when {
                        providerName.isNotBlank() -> stringResource(Res.string.lyrics_from_source, providerName)
                        scope.lyrics.isNotEmpty() -> stringResource(Res.string.lyrics)
                        else -> stringResource(Res.string.lyrics_not_found)
                    },
                style = MaterialTheme.typography.labelLarge,
                color = foreground.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        LyricsTransportButton(
            Res.drawable.natune_more_horiz,
            stringResource(Res.string.more_options),
            20.dp,
            SheetChromeTarget,
            foreground.copy(alpha = 0.75f),
            onClick = scope.actions.showLyricsMenu,
        )
        LyricsTransportButton(
            Res.drawable.natune_close,
            stringResource(Res.string.close),
            20.dp,
            SheetChromeTarget,
            foreground.copy(alpha = 0.75f),
            onClick = scope.actions.toggleLyrics,
        )
    }
}

@Composable
private fun LyricsTransportButton(
    icon: DrawableResource,
    contentDescription: String?,
    iconSize: Dp,
    touchSize: Dp,
    foreground: Color,
    mirrored: Boolean = false,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick, modifier = Modifier.size(touchSize)) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            tint = foreground,
            modifier = Modifier.size(iconSize).graphicsLayer { if (mirrored) scaleX = -1f },
        )
    }
}
