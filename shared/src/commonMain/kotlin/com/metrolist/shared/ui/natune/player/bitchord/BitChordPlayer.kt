/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * The Bitchord player (https://github.com/kushagrasinghx/BitChord NowPlayingScreen): Apple Music's
 * Now Playing, closely — artwork that shrinks when paused, a hairline scrubber with elapsed and
 * remaining either side, oversized transport glyphs, a volume capsule flanked by speaker icons, and
 * lyrics and queue along the bottom, opened inside the player as the sleeve collapses into the
 * header. Kotlin Multiplatform port for Natune.
 */

package com.metrolist.shared.ui.natune.player.bitchord

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.add_to_favorites
import com.metrolist.shared.generated.resources.bitchord_close_lyrics
import com.metrolist.shared.generated.resources.bitchord_lyrics_by
import com.metrolist.shared.generated.resources.bitchord_repeat_all
import com.metrolist.shared.generated.resources.bitchord_repeat_off
import com.metrolist.shared.generated.resources.bitchord_repeat_one
import com.metrolist.shared.generated.resources.bitchord_shuffle_off
import com.metrolist.shared.generated.resources.bitchord_shuffle_on
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.lyrics_menu
import com.metrolist.shared.generated.resources.lyrics_not_found
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.natune_more_horiz
import com.metrolist.shared.generated.resources.natune_player_lyrics
import com.metrolist.shared.generated.resources.natune_player_volume_min
import com.metrolist.shared.generated.resources.natune_player_volume_up
import com.metrolist.shared.generated.resources.natune_queue_music
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.previous
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.generated.resources.remove_from_favorites
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.natune.kit.LocalAnimationsDisabled
import com.metrolist.shared.ui.natune.kit.LocalPlayerPresentation
import com.metrolist.shared.ui.natune.kit.LosslessOrStats
import com.metrolist.shared.ui.natune.kit.NatuneLyricsPane
import com.metrolist.shared.ui.natune.kit.NatunePlayerScope
import com.metrolist.shared.ui.natune.kit.PlayerControlKind
import com.metrolist.shared.ui.natune.kit.PlayerLoadingCrossfade
import com.metrolist.shared.ui.natune.kit.REPEAT_MODE_ALL
import com.metrolist.shared.ui.natune.kit.REPEAT_MODE_OFF
import com.metrolist.shared.ui.natune.kit.REPEAT_MODE_ONE
import com.metrolist.shared.ui.natune.kit.StreamQuality
import com.metrolist.shared.ui.natune.kit.makeTimeString
import com.metrolist.shared.ui.natune.kit.ordinarySleeve
import com.metrolist.shared.ui.natune.kit.playerControlMotion
import com.metrolist.shared.ui.natune.kit.playerSeekDoubleTap
import com.metrolist.shared.ui.natune.kit.rememberPlayerControlMotion
import com.metrolist.shared.ui.natune.player.NatuneMeshBackdrop
import com.metrolist.shared.ui.natune.player.NatuneMeshPalette
import com.metrolist.shared.ui.navigation.NavigationBackHandler
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt

// ── Geometry & timing constants (verbatim from BitChord's NowPlayingScreen) ──

/** How close the reported position has to get to a released scrub before the handle lets go of it. */
internal const val SEEK_SETTLE_TOLERANCE_MS = 1_500L

/** Backstop for a seek that never settles. */
internal const val SEEK_SETTLE_TIMEOUT_MS = 4_000L

internal val THUMB_SIZE = 54.dp
internal val HEADER_HEIGHT = 60.dp
internal val ART_TITLE_GAP = 20.dp

/** How long the sleeve takes to travel the whole way between the full player and the queue's header. */
internal const val QUEUE_TRAVEL_MS = 420

/** How far up the sleeve has to be dragged for a release to carry on opening the queue. */
internal const val QUEUE_CARRY_FRACTION = 0.3f

/** A flick this fast decides the queue on its own. */
internal const val QUEUE_FLICK_VELOCITY = 450f

/** The handle strip above the artwork, which always hands drags to the sheet. */
internal val DISMISS_STRIP_HEIGHT = 44.dp

internal val ART_BOX_TOP_PAD = 14.dp

/** Share of the artwork banner's height given over to its dissolve. */
internal const val HERO_FADE_FRACTION = 0.42f

/** The player's side margin. Scrollable panels reach back across it. */
internal val PLAYER_GUTTER = 30.dp

/** How wide the player's content is ever allowed to get; past this the column centres itself. */
internal val PLAYER_MAX_WIDTH = 560.dp

/** How far a tall screen is allowed to push the transport from the blocks either side of it. */
internal val CONTROL_GAP_SPREAD_MAX = 48.dp

/** After this much of the track, previous restarts it instead of stepping back. */
internal const val BACK_RESTARTS_AFTER_MS = 10_000L

/** Share of a lyric line's own length spent fading out, and its bounds. */
internal const val LYRIC_FADE_FRACTION = 0.28f
internal const val LYRIC_FADE_MIN_MS = 160f
internal const val LYRIC_FADE_MAX_MS = 700f
internal const val UNSUNG_ALPHA_STRIP = 0.55f
internal val GLOW_RADIUS = 9.dp

/** How far behind the sweep's leading edge the bloom reaches, at full strength. */
internal val GLOW_TRAIL = 62.dp
internal const val GLOW_TRAIL_FLOOR = 0.55f
internal const val LYRICS_UNAVAILABLE_HOLD_MS = 5_000L
internal const val LYRICS_UNAVAILABLE_FADE_MS = 900

/** Whether a player given the whole of a window this wide still runs its artwork edge to edge. */
internal fun playerFillsWindow(windowWidth: Dp): Boolean = windowWidth <= PLAYER_MAX_WIDTH + PLAYER_GUTTER * 2

@Composable
fun BitChordPlayerContent(
    scope: NatunePlayerScope,
    modifier: Modifier = Modifier,
) {
    val mediaMetadata = scope.song
    val actions = scope.actions
    val isPlaying = scope.isPlaying
    val duration = scope.durationMs
    val positionProvider = scope.positionProvider
    val density = LocalDensity.current
    val haptics = rememberHaptics()
    val reduceAnimations = LocalAnimationsDisabled.current
    val presentation = LocalPlayerPresentation.current

    val lyrics = remember(scope.lyrics) { scope.lyrics.takeIf { it.isNotEmpty() }?.toBitChordLyrics() }
    val lyricsSynced = remember(scope.lyrics) { scope.lyrics.any { it.time > 0L } }
    val lyricsUnavailable = !scope.uiState.isLyricsLoading && scope.lyrics.isEmpty()
    val lyricsProviderName = scope.uiState.lyricsProvider.orEmpty()

    val queue =
        remember(scope.queueItems, scope.queueEntryKeys) {
            scope.queueItems.zip(scope.queueEntryKeys) { item, key ->
                BitChordQueueSong(key = key, title = item.title, artist = item.artists, thumbnailUrl = item.thumbnail)
            }
        }
    val queueIndex = scope.currentQueueIndex
    val repeatMode = scope.repeatMode
    val shuffleEnabled = scope.isShuffleOn
    val currentSongLiked = scope.isLiked

    var scrubbing by remember { mutableStateOf(false) }
    var scrubValue by remember { mutableFloatStateOf(0f) }
    // The queue lives inside the player, Apple-style, rather than in a sheet.
    var queueOpen by remember { mutableStateOf(false) }
    var lyricsOpen by remember { mutableStateOf(false) }
    LaunchedEffect(mediaMetadata.id) { lyricsOpen = false }

    // Back leaves the lyrics or queue panel for the player; only the player itself collapses.
    val panelOpen = lyricsOpen || queueOpen
    val closePanel = {
        lyricsOpen = false
        queueOpen = false
    }
    NavigationBackHandler(enabled = panelOpen, onBack = closePanel)

    // 0 = full sleeve, 1 = queue. Everything that moves reads off this.
    val queueSlide = remember { mutableFloatStateOf(0f) }
    val queueProgress = queueSlide.floatValue
    var queueDragging by remember { mutableStateOf(false) }
    var queueReleased by remember { mutableIntStateOf(0) }
    LaunchedEffect(queueOpen, queueDragging, queueReleased) {
        if (queueDragging) return@LaunchedEffect
        val target = if (queueOpen) 1f else 0f
        val from = queueSlide.floatValue
        if (from == target) return@LaunchedEffect
        animate(
            initialValue = from,
            targetValue = target,
            animationSpec = tween(durationMillis = (QUEUE_TRAVEL_MS * abs(target - from)).roundToInt(), easing = FastOutSlowInEasing),
        ) { value, _ -> queueSlide.floatValue = value }
    }

    // A horizontal fling anywhere on the player skips tracks; the artwork follows the finger.
    val swipeThreshold = with(density) { 72.dp.toPx() }
    var swipeOffset by remember { mutableFloatStateOf(0f) }
    val swipeSettle by animateFloatAsState(
        targetValue = swipeOffset,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "swipeOffset",
    )

    // After releasing the scrubber, keep showing where it was dropped until the player agrees.
    var pendingSeek by remember { mutableStateOf<Float?>(null) }
    val shownFraction: () -> Float = {
        when {
            scrubbing -> scrubValue
            pendingSeek != null -> pendingSeek ?: 0f
            duration > 0 -> (positionProvider().toFloat() / duration).coerceIn(0f, 1f)
            else -> 0f
        }
    }
    LaunchedEffect(duration, pendingSeek) {
        if (pendingSeek == null) return@LaunchedEffect
        snapshotFlow { positionProvider() }.collect { position ->
            val target = pendingSeek ?: return@collect
            if (duration > 0 && abs(position - (target * duration).toLong()) < SEEK_SETTLE_TOLERANCE_MS) pendingSeek = null
        }
    }
    LaunchedEffect(pendingSeek) {
        if (pendingSeek == null) return@LaunchedEffect
        delay(SEEK_SETTLE_TIMEOUT_MS)
        pendingSeek = null
    }
    LaunchedEffect(mediaMetadata.id) { pendingSeek = null }

    // Signature Apple Music touch: the sleeve shrinks back while paused.
    val artScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.86f,
        animationSpec =
            if (reduceAnimations) {
                snap()
            } else {
                spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessLow,
                )
            },
        label = "artScale",
    )
    // 0 = the ordinary square sleeve, 1 = collapsed into the header.
    val p by animateFloatAsState(
        targetValue = if (lyricsOpen || queueOpen) 1f else 0f,
        animationSpec = if (reduceAnimations) snap() else tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "sleeveCollapse",
    )
    val artUrl = mediaMetadata.displayThumbnail
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val topStrip = DISMISS_STRIP_HEIGHT
    val meshPalette =
        remember(
            scope.dominantColor,
            scope.gradientColors,
        ) { NatuneMeshPalette.fromPlayerColors(scope.dominantColor, scope.gradientColors) }

    // The band of the player a vertical drag belongs to: artwork top to credits bottom, in root coordinates.
    var dismissBandTop by remember { mutableFloatStateOf(0f) }
    var dismissBandBottom by remember { mutableFloatStateOf(0f) }
    val dismissBandSpace = remember { mutableStateOf<LayoutCoordinates?>(null) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        // BitChord's full-bleed artwork is drawn for a phone-width player.
        val heroMode = playerFillsWindow(maxWidth)
        var heroSettled by remember { mutableStateOf(false) }
        LaunchedEffect(artUrl) { if (artUrl != null) heroSettled = true }
        val heroT by animateFloatAsState(
            targetValue = if (heroMode && heroSettled) 1f else 0f,
            animationSpec = if (reduceAnimations) snap() else tween(durationMillis = 420, easing = FastOutSlowInEasing),
            label = "heroCanvas",
        )
        val heroVisible = heroT * (1f - p)
        var heroHeight by remember { mutableStateOf(0.dp) }
        var controlSpread by remember { mutableStateOf(0.dp) }

        if (!presentation.sharedBackground) {
            NatuneMeshBackdrop(palette = meshPalette, trackKey = mediaMetadata.id, animate = !reduceAnimations)
        }

        // The artwork edge to edge, running up behind the status bar and dissolving into the backdrop
        // where the sleeve's bottom edge would have been.
        if (heroHeight > 0.dp && !presentation.hideSleeve) {
            if (heroMode && (p < 0.5f || heroVisible > 0.001f)) {
                AsyncImage(
                    url = artUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier =
                        Modifier
                            .align(Alignment.TopStart)
                            .fillMaxWidth()
                            .height(heroHeight)
                            .graphicsLayer {
                                alpha = heroVisible
                                compositingStrategy = CompositingStrategy.Offscreen
                            }.drawWithContent {
                                drawContent()
                                drawRect(
                                    brush =
                                        Brush.verticalGradient(
                                            colors = listOf(Color.Black, Color.Transparent),
                                            startY = size.height * (1f - HERO_FADE_FRACTION),
                                            endY = size.height,
                                        ),
                                    blendMode = BlendMode.DstIn,
                                )
                            },
                )
            }
            // The status bar and drag handle are white over whatever the artwork has up there.
            if (heroVisible > 0.01f) {
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.TopStart)
                            .fillMaxWidth()
                            .height(statusBarTop + topStrip)
                            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.38f * heroVisible), Color.Transparent))),
                )
            }
        }

        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(top = statusBarTop)
                    .navigationBarsPadding()
                    .pointerInput(presentation.swipeArtwork) {
                        if (!presentation.swipeArtwork) return@pointerInput
                        var total = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { total = 0f },
                            onDragCancel = { swipeOffset = 0f },
                            onDragEnd = {
                                when {
                                    total <= -swipeThreshold && scope.canSkipNext -> {
                                        haptics.play(Haptic.SkipNext)
                                        actions.skipToNext()
                                    }

                                    total >= swipeThreshold && scope.canSkipPrevious -> {
                                        haptics.play(Haptic.SkipPrevious)
                                        actions.skipToPrevious()
                                    }
                                }
                                swipeOffset = 0f
                            },
                            onHorizontalDrag = { _, delta ->
                                total += delta
                                // Damped: it's a hint, not a drag-to-position.
                                swipeOffset = total * 0.35f
                            },
                        )
                    },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // The only strip that passes drags through to the sheet.
            Box(modifier = Modifier.fillMaxWidth().height(topStrip), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .width(38.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White.copy(alpha = 0.32f)),
                )
            }

            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onGloballyPositioned { dismissBandSpace.value = it }
                        .pointerInput(presentation.swipeUpToOpenQueue) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val space = dismissBandSpace.value
                                val y = space?.let { it.positionInRoot().y + down.position.y } ?: down.position.y
                                val panelUp = queueOpen || lyricsOpen || queueSlide.floatValue > 0.01f
                                val bandTop: Float
                                val bandBottom: Float
                                if (panelUp) {
                                    bandTop = space?.positionInRoot()?.y ?: 0f
                                    bandBottom = bandTop + (ART_BOX_TOP_PAD + HEADER_HEIGHT).toPx()
                                } else {
                                    bandTop = dismissBandTop
                                    bandBottom = dismissBandBottom
                                }
                                if (y in bandTop..bandBottom) {
                                    // Off still swallows the drag, so the sheet does not read it as a dismiss.
                                    if (!panelUp && presentation.swipeUpToOpenQueue) {
                                        dragQueueIn(
                                            down = down,
                                            travel = bandBottom - bandTop - HEADER_HEIGHT.toPx(),
                                            slide = queueSlide,
                                            onHold = { queueDragging = it },
                                            onSettle = { open ->
                                                if (open != queueOpen) {
                                                    haptics.play(if (open) Haptic.Expand else Haptic.Tap)
                                                    queueOpen = open
                                                }
                                                queueReleased++
                                            },
                                        )
                                    }
                                    return@awaitEachGesture
                                }
                                // Cross the slop, then hold the gesture so nothing below reaches the sheet.
                                val drag = awaitVerticalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                                if (drag != null) verticalDrag(drag.id) { it.consume() }
                            }
                        }.padding(horizontal = PLAYER_GUTTER),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BoxWithConstraints(
                    modifier =
                        Modifier
                            .weight(1f)
                            .widthIn(max = PLAYER_MAX_WIDTH)
                            .fillMaxWidth()
                            .padding(top = ART_BOX_TOP_PAD, bottom = 18.dp),
                ) {
                    // Height this box would have if the controls below were at their natural size.
                    val roomy = maxHeight + if (lyricsOpen) 0.dp else controlSpread / 3 * 2
                    val wantArt = minOf(maxWidth, roomy - ART_TITLE_GAP - HEADER_HEIGHT)
                    val fullArt = minOf(wantArt, maxHeight - ART_TITLE_GAP - HEADER_HEIGHT).coerceAtLeast(THUMB_SIZE)
                    // What's left once the sleeve, gap and credits have theirs goes to the gaps around the transport.
                    val slack = (roomy - wantArt - ART_TITLE_GAP - HEADER_HEIGHT).coerceAtLeast(0.dp)
                    if (!lyricsOpen) {
                        val target =
                            with(density) {
                                val half =
                                    slack
                                        .coerceAtMost(CONTROL_GAP_SPREAD_MAX * 2)
                                        .toPx()
                                        .div(2f)
                                        .roundToInt()
                                (half * 2).toDp()
                            }
                        // Stepped towards [target] so a late cancellation decays instead of standing.
                        val granted =
                            with(density) {
                                (controlSpread.toPx() + (target.toPx() - controlSpread.toPx()) * 0.4f).roundToInt().toDp()
                            }
                        if (granted != controlSpread) SideEffect { controlSpread = granted }
                    }
                    // Artwork and the title row travel together as one block.
                    val groupTop = (maxHeight - fullArt - ART_TITLE_GAP - HEADER_HEIGHT).coerceAtLeast(0.dp) / 2
                    val artSize = lerp(fullArt, THUMB_SIZE, p)
                    val artTop = lerp(groupTop, 0.dp, p)
                    val artStart = lerp((maxWidth - fullArt) / 2, 0.dp, p)
                    val titleTop = lerp(groupTop + fullArt + ART_TITLE_GAP, 0.dp, p)
                    val titleStart = lerp(0.dp, THUMB_SIZE + 12.dp, p)

                    // Where the full-bleed banner has to stop for the credits below it not to move.
                    val bannerBottom = statusBarTop + topStrip + ART_BOX_TOP_PAD + groupTop + fullArt + ART_TITLE_GAP / 2
                    if (bannerBottom != heroHeight) SideEffect { heroHeight = bannerBottom }

                    Box(
                        modifier =
                            Modifier
                                .offset { IntOffset(artStart.roundToPx(), artTop.roundToPx()) }
                                .size(artSize)
                                .onGloballyPositioned { dismissBandTop = it.boundsInRoot().top }
                                .graphicsLayer {
                                    val idle = artScale + (1f - artScale) * p
                                    scaleX = idle
                                    scaleY = idle
                                    translationX = swipeSettle * (1f - p)
                                }.then(
                                    // Collapsed, the sleeve is the way back.
                                    if (queueOpen || lyricsOpen) {
                                        Modifier.clickable {
                                            queueOpen = false
                                            lyricsOpen = false
                                        }
                                    } else {
                                        Modifier
                                    },
                                ),
                        contentAlignment = Alignment.Center,
                    ) {
                        val sleeveShape = RoundedCornerShape(lerp(presentation.radius(10.dp), 7.dp, p))
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .ordinarySleeve(presentation.hideSleeve)
                                    .graphicsLayer { alpha = 1f - heroVisible }
                                    .shadow(lerp(14.dp, 6.dp, p), sleeveShape)
                                    .clip(sleeveShape)
                                    .background(Color.Black.copy(alpha = 0.18f))
                                    .playerSeekDoubleTap(enabled = !queueOpen && !lyricsOpen),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = BitChordIcons.MusicNote,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.35f),
                                modifier = Modifier.size(lerp(40.dp, 20.dp, p)),
                            )
                            AsyncImage(
                                url = artUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }

                    // A glyph in the gap under the sleeve, hinting which way a release would skip.
                    val swipeHintProgress = (abs(swipeSettle) / swipeThreshold).coerceIn(0f, 1f) * (1f - p)
                    if (swipeHintProgress > 0.01f) {
                        val showNext = swipeSettle < 0f
                        val enabled = if (showNext) scope.canSkipNext else scope.canSkipPrevious
                        val glyph = if (showNext) FastForwardGlyph else FastRewindGlyph
                        Icon(
                            painter = painterResource(glyph.icon),
                            contentDescription = null,
                            tint = Color.White.copy(alpha = swipeHintProgress * if (enabled) 0.85f else 0.3f),
                            modifier =
                                Modifier
                                    .align(Alignment.TopCenter)
                                    .offset(y = artTop + artSize + (ART_TITLE_GAP - 16.dp) / 2)
                                    .size(16.dp)
                                    .graphicsLayer { if (glyph.mirrored) scaleX = -1f },
                        )
                    }

                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .offset(y = titleTop)
                                .padding(start = titleStart)
                                .height(HEADER_HEIGHT)
                                .onGloballyPositioned { dismissBandBottom = it.boundsInRoot().bottom },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            // Shrinks as the header collapses, so the queue's heading doesn't compete.
                            val titleSize = lerp(20.sp, 16.sp, p)
                            Text(
                                text = mediaMetadata.title,
                                style = MaterialTheme.typography.titleLarge.copy(fontSize = titleSize),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.opensPage(mediaMetadata.albumId, onOpen = actions.navigateToAlbum),
                            )
                            Text(
                                text = scope.artistNames,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.W500, fontSize = titleSize),
                                color = Color.White.copy(alpha = 0.55f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.opensPage(mediaMetadata.artists.firstOrNull()?.id, onOpen = actions.navigateToArtist),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        // Beside the credits: liking is about this song, the row below is about the queue.
                        CircleGlyph(
                            icon = if (currentSongLiked) BitChordIcons.HeartFilled else BitChordIcons.Heart,
                            contentDescription =
                                stringResource(
                                    if (currentSongLiked) Res.string.remove_from_favorites else Res.string.add_to_favorites,
                                ),
                            onClick = actions.toggleLike,
                            active = currentSongLiked,
                            iconModifier = Modifier.playerControlMotion(PlayerControlKind.Like, currentSongLiked),
                            haptic = if (currentSongLiked) Haptic.ToggleOff else Haptic.ToggleOn,
                        )
                        Spacer(Modifier.width(8.dp))
                        BitChordMoreGlyph(onClick = actions.showMenu)
                    }

                    if (lyricsOpen) {
                        // The app's own lyrics view, in whichever style the Lyrics settings select.
                        NatuneLyricsPane(
                            scope = scope,
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .padding(top = HEADER_HEIGHT + 10.dp)
                                    .graphicsLayer {
                                        alpha = ((p - 0.45f) / 0.55f).coerceIn(0f, 1f)
                                        translationY = (1f - p) * 26.dp.toPx()
                                    },
                        )
                    }

                    // The queue arrives after the sleeve has finished travelling, and leaves before it comes back.
                    if (!lyricsOpen && queueProgress > 0.01f) {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .padding(top = HEADER_HEIGHT + 10.dp)
                                    .graphicsLayer {
                                        alpha = ((queueProgress - 0.45f) / 0.55f).coerceIn(0f, 1f)
                                        translationY = (1f - queueProgress) * 26.dp.toPx()
                                    },
                        ) {
                            InlineQueue(
                                scope = scope,
                                queue = queue,
                                currentIndex = queueIndex,
                                onJumpTo = { index -> queue.getOrNull(index)?.let { actions.playQueueEntry(it.key) } },
                                onRemove = { index -> queue.getOrNull(index)?.let { actions.removeQueueEntry(it.key) } },
                                onMove = { from, to ->
                                    val fromKey = queue.getOrNull(from)?.key
                                    val toKey = queue.getOrNull(to)?.key
                                    if (fromKey != null && toKey != null) actions.moveQueueEntry(fromKey, toKey)
                                },
                                onClear = {
                                    // Keeps the playing track; everything else in the queue goes.
                                    val current = queue.getOrNull(queueIndex)?.key
                                    scope.viewModel.removeQueueEntries(queue.map { it.key }.filter { it != current }.toSet())
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // One block, measured at its natural height and pinned to the foot of the player.
                Column(
                    modifier = Modifier.widthIn(max = PLAYER_MAX_WIDTH).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // The current lyric, one line above the scrubber, kept in the layout so the controls
                    // under it never jump when the queue slides in.
                    Box(modifier = Modifier.fillMaxWidth().offset(y = 6.dp)) {
                        val openLyrics = {
                            queueOpen = false
                            lyricsOpen = true
                        }
                        when {
                            !lyrics.isNullOrEmpty() -> {
                                BitChordCurrentLyric(
                                    lines = lyrics,
                                    trackKey = mediaMetadata.id,
                                    positionProvider = positionProvider,
                                    lyricsSyncOffset = scope.uiState.lyricsOffsetMs,
                                    isPlaying = isPlaying && !scope.isLoading,
                                    durationMs = duration,
                                    onClick = openLyrics,
                                    modifier = Modifier.fillMaxWidth(),
                                    synced = lyricsSynced,
                                )
                            }

                            lyricsUnavailable -> {
                                LyricsUnavailableLine(trackKey = mediaMetadata.id, modifier = Modifier.fillMaxWidth(), onClick = {
                                    lyricsOpen =
                                        true
                                })
                            }

                            else -> {
                                LyricsLoadingLine(trackKey = mediaMetadata.id, modifier = Modifier.fillMaxWidth(), onClick = {
                                    lyricsOpen =
                                        true
                                })
                            }
                        }
                    }
                    ThinSlider(
                        valueProvider = shownFraction,
                        onValueChange = {
                            scrubbing = true
                            scrubValue = it
                        },
                        onValueChangeFinished = {
                            // On release only: the beat that matters says where the playhead landed.
                            haptics.play(Haptic.Select)
                            pendingSeek = scrubValue
                            if (duration > 0) actions.seekTo((scrubValue * duration).toLong())
                            scrubbing = false
                        },
                    )
                    BitChordScrubTimes(
                        shownFraction = shownFraction,
                        duration = duration,
                        quality = scope.quality,
                        onQualityClick = actions.showSongDetails,
                        modifier = Modifier.offset(y = (-9).dp),
                    )

                    if (lyricsOpen) {
                        Spacer(Modifier.height(16.dp))
                        BitChordLyricsFooter(
                            providerName = lyricsProviderName,
                            hasLyrics = lyrics != null,
                            onLyricsMenu = {
                                haptics.play(Haptic.Tap)
                                actions.showLyricsMenu()
                            },
                            onClose = {
                                haptics.play(Haptic.Tap)
                                lyricsOpen = false
                            },
                        )
                        Spacer(Modifier.height(20.dp))
                    } else {
                        // The transport rides midway between the scrubber above and the volume and toggles below.
                        Spacer(Modifier.height(10.dp + controlSpread / 3))
                        val playPauseMotion = rememberPlayerControlMotion(PlayerControlKind.PlayPause, isPlaying)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BitChordPreviousGlyph(
                                positionProvider = positionProvider,
                                canSkipPrevious = scope.canSkipPrevious,
                                contentDescription = stringResource(Res.string.previous),
                                onClick = actions.skipToPrevious,
                                motion = rememberPlayerControlMotion(PlayerControlKind.Previous),
                            )
                            PlayerLoadingCrossfade(scope.isLoading, {
                                Box(Modifier.size(84.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp, modifier = Modifier.size(38.dp))
                                }
                            }) {
                                TransportGlyph(
                                    icon = TransportIcon.PlayPause(isPlaying),
                                    contentDescription = stringResource(if (isPlaying) Res.string.pause else Res.string.play),
                                    size = 72.dp,
                                    onClick = actions.togglePlayPause,
                                    haptic = if (isPlaying) Haptic.Pause else Haptic.Resume,
                                    motion = playPauseMotion,
                                )
                            }
                            TransportGlyph(
                                icon = FastForwardGlyph,
                                contentDescription = stringResource(Res.string.next),
                                size = 48.dp,
                                onClick = actions.skipToNext,
                                enabled = scope.canSkipNext,
                                haptic = Haptic.SkipNext,
                                motion = rememberPlayerControlMotion(PlayerControlKind.Next),
                            )
                        }

                        Spacer(Modifier.height(12.dp + controlSpread / 3))

                        if (presentation.showVolume) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    painter = painterResource(Res.drawable.natune_player_volume_min),
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.5f),
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                ThinSlider(
                                    valueProvider = { scope.volume },
                                    onValueChange = scope.onVolumeChange,
                                    idleHeight = 6.dp,
                                    activeHeight = 10.dp,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(10.dp))
                                Icon(
                                    painter = painterResource(Res.drawable.natune_player_volume_up),
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.5f),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        // Shuffle and repeat live inside the pill so their state reads without opening
                        // anything; the flanking glyphs open the lyrics panel and the queue.
                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            val widestRow = BOTTOM_GLYPH_DIAMETER * 2 + pillWidth(2)
                            val edgeInset = ((maxWidth - widestRow) / 4).coerceAtLeast(0.dp)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = edgeInset),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BottomGlyph(
                                    icon = Res.drawable.natune_player_lyrics,
                                    contentDescription = stringResource(Res.string.lyrics),
                                    onClick = {
                                        queueOpen = false
                                        lyricsOpen = !lyricsOpen
                                    },
                                    haptic = Haptic.Expand,
                                )
                                Pill {
                                    PillSegment(
                                        icon = BitChordIcons.Shuffle,
                                        contentDescription =
                                            stringResource(
                                                if (shuffleEnabled) Res.string.bitchord_shuffle_on else Res.string.bitchord_shuffle_off,
                                            ),
                                        onClick = actions.toggleShuffle,
                                        highlighted = shuffleEnabled,
                                        haptic = if (shuffleEnabled) Haptic.ToggleOff else Haptic.ToggleOn,
                                        iconModifier = Modifier.playerControlMotion(PlayerControlKind.Shuffle, shuffleEnabled),
                                    )
                                    PillDivider()
                                    PillSegment(
                                        icon = if (repeatMode == REPEAT_MODE_ONE) null else BitChordIcons.Repeat,
                                        label = if (repeatMode == REPEAT_MODE_ONE) "1" else null,
                                        contentDescription =
                                            stringResource(
                                                when (repeatMode) {
                                                    REPEAT_MODE_ONE -> Res.string.bitchord_repeat_one
                                                    REPEAT_MODE_ALL -> Res.string.bitchord_repeat_all
                                                    else -> Res.string.bitchord_repeat_off
                                                },
                                            ),
                                        onClick = actions.cycleRepeat,
                                        highlighted = repeatMode != REPEAT_MODE_OFF,
                                        iconModifier = Modifier.playerControlMotion(PlayerControlKind.Repeat, repeatMode),
                                        haptic =
                                            when (repeatMode) {
                                                REPEAT_MODE_OFF -> Haptic.ToggleOn
                                                REPEAT_MODE_ONE -> Haptic.ToggleOff
                                                else -> Haptic.Select
                                            },
                                    )
                                }
                                BottomGlyph(
                                    icon = Res.drawable.natune_queue_music,
                                    contentDescription = stringResource(Res.string.queue),
                                    onClick = {
                                        lyricsOpen = false
                                        queueOpen = !queueOpen
                                    },
                                    highlighted = queueOpen,
                                    haptic = if (queueOpen) Haptic.Tap else Haptic.Expand,
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun BitChordMoreGlyph(onClick: () -> Unit) {
    val haptics = rememberHaptics()
    Box(
        modifier =
            Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.18f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                    haptics.play(Haptic.Tap)
                    onClick()
                },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(Res.drawable.natune_more_horiz),
            contentDescription = stringResource(Res.string.more_options),
            tint = Color.White,
            modifier = Modifier.size(19.dp),
        )
    }
}

/** The lyrics credit, and beside it the lyrics menu and the way out. */
@Composable
private fun BitChordLyricsFooter(
    providerName: String,
    hasLyrics: Boolean,
    onLyricsMenu: () -> Unit,
    onClose: () -> Unit,
) {
    Row(modifier = Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier =
                Modifier
                    .weight(1f, fill = false)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(Color.White.copy(alpha = 0.10f))
                    .padding(horizontal = 18.dp, vertical = 8.dp),
        ) {
            Text(
                text =
                    when {
                        providerName.isNotBlank() -> stringResource(Res.string.bitchord_lyrics_by, providerName)
                        !hasLyrics -> stringResource(Res.string.lyrics_not_found)
                        else -> stringResource(Res.string.lyrics)
                    },
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        BitChordFooterCircle(onClick = onLyricsMenu) {
            Icon(
                painter = painterResource(Res.drawable.natune_more_horiz),
                contentDescription = stringResource(Res.string.lyrics_menu),
                tint = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.width(8.dp))
        BitChordFooterCircle(onClick = onClose) {
            Icon(
                imageVector = BitChordIcons.ChevronRight,
                contentDescription = stringResource(Res.string.bitchord_close_lyrics),
                tint = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(16.dp).graphicsLayer { rotationZ = 90f },
            )
        }
    }
}

@Composable
private fun BitChordFooterCircle(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .fillMaxHeight()
                .aspectRatio(1f, matchHeightConstraintsFirst = true)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.10f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/**
 * The upward half of the sleeve's vertical gesture: dragged up, the artwork block pulls the queue
 * in behind it, following the finger and settling to whichever end it was nearer on release.
 */
private suspend fun AwaitPointerEventScope.dragQueueIn(
    down: PointerInputChange,
    travel: Float,
    slide: MutableFloatState,
    onHold: (Boolean) -> Unit,
    onSettle: (Boolean) -> Unit,
) {
    // A block with nowhere to travel would divide by nothing and snap the queue open.
    if (travel < 1f) return
    var pulled = 0f
    val drag =
        awaitVerticalTouchSlopOrCancellation(down.id) { change, overSlop ->
            if (overSlop < 0f) {
                pulled = -overSlop
                change.consume()
            }
        }
    if (drag == null || pulled <= 0f) return
    onHold(true)
    val velocity = VelocityTracker()
    velocity.addPointerInputChange(drag)
    slide.floatValue = (pulled / travel).coerceIn(0f, 1f)
    verticalDrag(drag.id) { change ->
        velocity.addPointerInputChange(change)
        pulled -= change.positionChange().y
        slide.floatValue = (pulled / travel).coerceIn(0f, 1f)
        change.consume()
    }
    // A flick decides on its own; anything slower goes to whichever end it got nearer to.
    val flick = -velocity.calculateVelocity().y
    val open =
        when {
            flick >= QUEUE_FLICK_VELOCITY -> true
            flick <= -QUEUE_FLICK_VELOCITY -> false
            else -> slide.floatValue >= QUEUE_CARRY_FRACTION
        }
    onHold(false)
    onSettle(open)
}

@Composable
private fun BitChordScrubTimes(
    shownFraction: () -> Float,
    duration: Long,
    quality: StreamQuality?,
    onQualityClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            ScrubTime { makeTimeString((shownFraction() * duration).toLong()) }
        }
        if (LocalPlayerPresentation.current.showCodec) {
            LosslessOrStats(quality = quality, modifier = Modifier.padding(horizontal = 8.dp), onClick = onQualityClick)
        }
        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            ScrubTime { "-" + makeTimeString(duration - (shownFraction() * duration).toLong()) }
        }
    }
}

@Composable
private fun ScrubTime(label: () -> String) {
    Text(text = label(), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.55f))
}

/** The lyric strip, wrapped so the position read is scoped here rather than in the player. */
@Composable
private fun BitChordCurrentLyric(
    lines: List<LyricLine>,
    trackKey: Any,
    positionProvider: () -> Long,
    lyricsSyncOffset: Int,
    isPlaying: Boolean,
    durationMs: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    synced: Boolean = true,
) {
    CurrentLyricLine(
        lines = lines,
        trackKey = trackKey,
        positionMs = (positionProvider() + lyricsSyncOffset.toLong()).coerceAtLeast(0L),
        isPlaying = isPlaying,
        durationMs = durationMs,
        onClick = onClick,
        modifier = modifier,
        synced = synced,
    )
}
