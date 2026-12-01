/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * TikTok player style — one feed page and its chrome: the mesh backdrop blended from the artwork,
 * the hero artwork (tap to pause, double tap the middle to like with a heart burst, the edges to
 * seek), the action rail on the right, the track identity along the bottom and the progress row.
 * Kotlin Multiplatform port for Natune.
 */

package com.metrolist.shared.ui.natune.player.tiktok

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_like
import com.metrolist.shared.generated.resources.add_to_playlist
import com.metrolist.shared.generated.resources.close_dialog
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.more
import com.metrolist.shared.generated.resources.natune_more_horiz
import com.metrolist.shared.generated.resources.natune_player_close
import com.metrolist.shared.generated.resources.natune_solar_bookmark_linear
import com.metrolist.shared.generated.resources.natune_solar_chat_round_linear
import com.metrolist.shared.generated.resources.natune_solar_heart_bold
import com.metrolist.shared.generated.resources.natune_solar_heart_linear
import com.metrolist.shared.generated.resources.natune_solar_more_vert_linear
import com.metrolist.shared.generated.resources.natune_solar_music_note_2_linear
import com.metrolist.shared.generated.resources.natune_solar_play_linear
import com.metrolist.shared.generated.resources.natune_solar_share_linear
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.share
import com.metrolist.shared.generated.resources.tiktok_seek_step_back
import com.metrolist.shared.generated.resources.tiktok_seek_step_forward
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.natune.kit.LocalPlayerPresentation
import com.metrolist.shared.ui.natune.kit.NatuneLyricsPane
import com.metrolist.shared.ui.natune.kit.NatunePlayerScope
import com.metrolist.shared.ui.natune.kit.SEEK_SKIP_STEP_MS
import com.metrolist.shared.ui.natune.kit.makeTimeString
import com.metrolist.shared.ui.natune.kit.rememberSeekSkip
import com.metrolist.shared.ui.natune.player.NatuneMeshBackdrop
import com.metrolist.shared.ui.natune.player.NatuneMeshPalette
import com.metrolist.shared.ui.player.LocalPlayerPlatform
import com.metrolist.shared.viewmodels.PlayerViewModel.QueueItemUiModel
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The inactive gray the reference uses for everything unselected or secondary. */
internal val TIKTOK_INACTIVE_GRAY = Color(0xFFA9A9B2)
internal val TIKTOK_RED = Color(0xFFFE2C55)
internal val TIKTOK_EMPTY_BACKDROP = Color(0xFF0B0B0F)
internal val TIKTOK_PROGRESS_ROW_HEIGHT = 44.dp

/** Fixed height of the caption row, so the info block never resizes as the lyrics controls come and go. */
private val TIKTOK_CAPTION_ROW_HEIGHT = 40.dp

/** End padding so the title and caption never run under the action rail. */
private val TIKTOK_CAPTION_TEXT_CLEARANCE = 56.dp
private val TIKTOK_HEART_BURST_SIZE = 88.dp
private const val TIKTOK_HEART_BURST_MS = 650
private val TIKTOK_RAIL_WASH_WIDTH = 120.dp
private const val TIKTOK_RAIL_FADE_MS = 180
private val TIKTOK_SLIDER_IDLE = 3.dp
private val TIKTOK_SLIDER_TOUCH_HEIGHT = 30.dp

/** The soft right-edge wash behind the rail, keeping white glyphs legible over light artwork. */
private val TIKTOK_RAIL_WASH = Brush.horizontalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f)))

private val TIKTOK_RAIL_WASH_VERTICAL_FADE =
    Brush.verticalGradient(0.00f to Color.Transparent, 0.28f to Color.Black, 0.90f to Color.Black, 1.00f to Color.Transparent)

/** The artwork dissolves into the mesh it was sampled from at top and bottom, never meeting it in a hard edge. */
private val TIKTOK_ART_EDGE_FADE =
    Brush.verticalGradient(0.00f to Color.Transparent, 0.14f to Color.Black, 0.86f to Color.Black, 1.00f to Color.Transparent)

private val TIKTOK_SCRIM =
    Brush.verticalGradient(
        0.00f to Color.Black.copy(alpha = 0.32f),
        0.22f to Color.Black.copy(alpha = 0.06f),
        0.55f to Color.Black.copy(alpha = 0.08f),
        1.00f to Color.Black.copy(alpha = 0.52f),
    )

/** TikTok's legibility scrim: dark at both edges, clear through the middle. */
internal fun Modifier.tiktokScrim(): Modifier = drawBehind { drawRect(TIKTOK_SCRIM) }

/** Ripple-free clickable for the feed's flat chrome. */
@Composable
internal fun Modifier.tiktokNoRippleClickable(
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    return if (enabled) this.clickable(interactionSource = interactionSource, indication = null, onClick = onClick) else this
}

/** One page of the feed. */
@Composable
internal fun TikTokSongPage(
    scope: NatunePlayerScope,
    page: QueueItemUiModel,
    pageKey: Long,
    isCurrentPage: Boolean,
    suppressPauseOverlay: Boolean,
    immersive: Boolean,
    lyricsOpen: Boolean,
    topChromeHeight: Dp,
    bottomChromeHeight: Dp,
    onToggleLyrics: () -> Unit,
    onQueueClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val seekSkip = rememberSeekSkip(scope.session)
    val layoutDirection = LocalLayoutDirection.current
    val heartBursts = remember { mutableStateListOf<TikTokHeartBurst>() }
    var nextHeartBurstId by remember { mutableLongStateOf(0L) }
    val liked = if (isCurrentPage) scope.isLiked else page.isLiked
    val like: (Boolean) -> Unit = { likeOnly ->
        when {
            likeOnly && liked -> Unit
            isCurrentPage -> scope.actions.toggleLike()
            else -> scope.viewModel.toggleLikeQueueEntry(pageKey)
        }
    }
    val artUrl = if (isCurrentPage) scope.artworkUrl else page.thumbnail
    val meshPalette =
        remember(isCurrentPage, scope.dominantColor, scope.gradientColors) {
            if (isCurrentPage) NatuneMeshPalette.fromPlayerColors(scope.dominantColor, scope.gradientColors) else NatuneMeshPalette.Fallback
        }

    Box(modifier = Modifier.fillMaxSize()) {
        if (!LocalPlayerPresentation.current.sharedBackground) {
            NatuneMeshBackdrop(
                palette = meshPalette,
                trackKey = page.id,
                scrimAlpha = 0f,
            )
        }
        Box(modifier = Modifier.fillMaxSize().tiktokScrim())

        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(Modifier.height(topChromeHeight))
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    val artSize = minOf(maxWidth, maxHeight)
                    val cornerRadius = if (artSize < maxWidth) 16.dp else 10.dp
                    val artworkScale by animateFloatAsState(
                        targetValue = if (immersive) 1.04f else 1f,
                        animationSpec = tween(250),
                        label = "tiktokArtworkScale",
                    )
                    val showInlineLyrics = isCurrentPage && lyricsOpen
                    AnimatedContent(
                        targetState = showInlineLyrics,
                        transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(240)) },
                        contentAlignment = Alignment.Center,
                        label = "tiktokCoverOrLyrics",
                    ) { showLyrics ->
                        if (showLyrics) {
                            NatuneLyricsPane(scope = scope, modifier = Modifier.fillMaxSize().padding(vertical = 4.dp, horizontal = 6.dp))
                        } else {
                            Box(
                                modifier =
                                    Modifier
                                        .size(artSize)
                                        .graphicsLayer {
                                            scaleX = artworkScale
                                            scaleY = artworkScale
                                            compositingStrategy = CompositingStrategy.Offscreen
                                        }.drawWithContent {
                                            drawContent()
                                            drawRect(brush = TIKTOK_ART_EDGE_FADE, blendMode = BlendMode.DstIn)
                                        }.then(
                                            if (isCurrentPage) {
                                                Modifier.pointerInput(page.id) {
                                                    detectTapGestures(
                                                        onTap = {
                                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            scope.actions.togglePlayPause()
                                                        },
                                                        onDoubleTap = { tap ->
                                                            val edgeWidth = size.width * 0.3f
                                                            val ltr = layoutDirection == LayoutDirection.Ltr
                                                            val backward = if (ltr) tap.x < edgeWidth else tap.x > size.width - edgeWidth
                                                            val forward = if (ltr) tap.x > size.width - edgeWidth else tap.x < edgeWidth
                                                            if (backward || forward) {
                                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                seekSkip.skip(forward)
                                                            } else {
                                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                like(true)
                                                                heartBursts +=
                                                                    TikTokHeartBurst(nextHeartBurstId++, tap.x.toDp(), tap.y.toDp())
                                                            }
                                                        },
                                                    )
                                                }
                                            } else {
                                                Modifier
                                            },
                                        ),
                            ) {
                                AsyncImage(
                                    url = artUrl,
                                    contentDescription = page.title,
                                    contentScale = ContentScale.Crop,
                                    modifier =
                                        Modifier.fillMaxSize().shadow(
                                            elevation = 18.dp,
                                            shape = RoundedCornerShape(cornerRadius),
                                            clip = true,
                                        ),
                                )
                                TikTokPausedOverlay(visible = isCurrentPage && !scope.isPlaying && !suppressPauseOverlay)
                                heartBursts.forEach { burst ->
                                    key(burst.id) {
                                        TikTokHeartBurstView(burst = burst, onFinished = {
                                            heartBursts.removeAll {
                                                it.id ==
                                                    burst.id
                                            }
                                        })
                                    }
                                }
                            }
                        }
                    }
                    if (!immersive && !showInlineLyrics) {
                        Box(
                            modifier =
                                Modifier
                                    .align(Alignment.CenterEnd)
                                    .fillMaxHeight()
                                    .width(TIKTOK_RAIL_WASH_WIDTH)
                                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                    .drawWithContent {
                                        drawRect(brush = TIKTOK_RAIL_WASH)
                                        drawRect(brush = TIKTOK_RAIL_WASH_VERTICAL_FADE, blendMode = BlendMode.DstIn)
                                    },
                        )
                    }
                }
            }
            if (!immersive && Settings.shared.natuneTikTokMainLyrics && !lyricsOpen) {
                Box(modifier = Modifier.fillMaxWidth().height(TIKTOK_MAIN_LYRICS_HEIGHT).clipToBounds()) {
                    if (isCurrentPage) {
                        TikTokMainLyrics(
                            scope = scope,
                            modifier =
                                Modifier.fillMaxSize().padding(
                                    start = 16.dp,
                                    end = TIKTOK_CAPTION_TEXT_CLEARANCE + 16.dp,
                                    bottom = 4.dp,
                                ),
                        )
                    }
                }
            }
            if (!immersive) {
                TikTokSongInfo(
                    scope = scope,
                    page = page,
                    isCurrentPage = isCurrentPage,
                    onQueueClick = onQueueClick,
                    lyricsControlsVisible = isCurrentPage && lyricsOpen,
                    onCloseLyrics = onToggleLyrics,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 8.dp),
                )
            }
            Spacer(Modifier.height(if (immersive) 0.dp else bottomChromeHeight))
        }

        if (!immersive) {
            TikTokRail(
                scope = scope,
                page = page,
                pageKey = pageKey,
                isCurrentPage = isCurrentPage,
                liked = liked,
                onLike = { like(false) },
                lyricsActive = isCurrentPage && lyricsOpen,
                onToggleLyrics = onToggleLyrics,
                modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = bottomChromeHeight + 8.dp),
            )
        }
    }
}

/** TikTok's paused-video affordance: a soft scrim with a play glyph. */
@Composable
private fun TikTokPausedOverlay(visible: Boolean) {
    AnimatedVisibility(
        visible = visible,
        enter =
            fadeIn(tween(150)) +
                scaleIn(
                    initialScale = 0.55f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                ),
        exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.55f, animationSpec = tween(120)),
    ) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(Res.drawable.natune_solar_play_linear),
                contentDescription = stringResource(Res.string.play),
                tint = Color.White.copy(alpha = 0.92f),
                modifier = Modifier.size(64.dp),
            )
        }
    }
}

/** The queue it comes from as a chip, then the bold title and the "artist • album" line. */
@Composable
private fun TikTokSongInfo(
    scope: NatunePlayerScope,
    page: QueueItemUiModel,
    isCurrentPage: Boolean,
    onQueueClick: () -> Unit,
    lyricsControlsVisible: Boolean,
    onCloseLyrics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val queueTitle = scope.uiState.queueTitle
    Column(modifier = modifier) {
        if (lyricsControlsVisible || !queueTitle.isNullOrBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(TIKTOK_CAPTION_ROW_HEIGHT)) {
                if (!queueTitle.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier =
                            Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .tiktokNoRippleClickable(onClick = onQueueClick)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.natune_solar_music_note_2_linear),
                            contentDescription = null,
                            tint = TIKTOK_INACTIVE_GRAY,
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = queueTitle,
                            color = TIKTOK_INACTIVE_GRAY,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                AnimatedVisibility(visible = lyricsControlsVisible, enter = fadeIn(tween(200)), exit = fadeOut(tween(200))) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!queueTitle.isNullOrBlank()) Spacer(Modifier.width(8.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(40.dp).tiktokNoRippleClickable(onClick = onCloseLyrics),
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.natune_player_close),
                                contentDescription = stringResource(Res.string.close_dialog),
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(40.dp).tiktokNoRippleClickable(onClick = scope.actions.showLyricsMenu),
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.natune_more_horiz),
                                contentDescription = stringResource(Res.string.more),
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Text(
            text = page.title,
            color = Color.White,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = TIKTOK_CAPTION_TEXT_CLEARANCE),
        )
        Spacer(Modifier.height(3.dp))
        val album = if (isCurrentPage) scope.song.album else null
        val secondary =
            if (album.isNullOrBlank() ||
                page.artists.isBlank()
            ) {
                page.artists.ifBlank { album.orEmpty() }
            } else {
                "${page.artists} • $album"
            }
        if (secondary.isNotBlank()) {
            Text(
                text = secondary,
                color = TIKTOK_INACTIVE_GRAY,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = TIKTOK_CAPTION_TEXT_CLEARANCE),
            )
        }
    }
}

private data class TikTokHeartBurst(
    val id: Long,
    val x: Dp,
    val y: Dp,
)

/** TikTok's double-tap heart: pops in at the tap with an overshoot, then drifts up and fades. */
@Composable
private fun TikTokHeartBurstView(
    burst: TikTokHeartBurst,
    onFinished: () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(burst.id) {
        progress.animateTo(targetValue = 1f, animationSpec = tween(TIKTOK_HEART_BURST_MS, easing = LinearOutSlowInEasing))
        onFinished()
    }
    val p = progress.value
    val scale =
        when {
            p < 0.22f -> 0.2f + (p / 0.22f) * 1.15f
            p < 0.38f -> 1.35f - ((p - 0.22f) / 0.16f) * 0.35f
            else -> 1f
        }
    val alpha = if (p < 0.55f) 1f else 1f - ((p - 0.55f) / 0.45f)
    val rise = 160.dp * (p * p)
    val rotation = ((burst.id % 5) - 2) * 6f
    Icon(
        painter = painterResource(Res.drawable.natune_solar_heart_bold),
        contentDescription = null,
        tint = TIKTOK_RED,
        modifier =
            Modifier
                .offset(x = burst.x - TIKTOK_HEART_BURST_SIZE / 2f, y = burst.y - TIKTOK_HEART_BURST_SIZE / 2f - rise)
                .size(TIKTOK_HEART_BURST_SIZE)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha.coerceIn(0f, 1f)
                    rotationZ = rotation
                },
    )
}

/** The action rail: artist avatar, like, lyrics, add to playlist, share and more. */
@Composable
private fun TikTokRail(
    scope: NatunePlayerScope,
    page: QueueItemUiModel,
    pageKey: Long,
    isCurrentPage: Boolean,
    liked: Boolean,
    onLike: () -> Unit,
    lyricsActive: Boolean,
    onToggleLyrics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val addToPlaylist = LocalPlayerPlatform.current.rememberPlaylistAdder()
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.padding(end = 10.dp).padding(vertical = 6.dp)) {
        AnimatedVisibility(
            visible = !lyricsActive,
            enter = fadeIn(tween(TIKTOK_RAIL_FADE_MS)),
            exit = fadeOut(tween(TIKTOK_RAIL_FADE_MS)),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                TikTokArtistAvatar(scope = scope, page = page, isCurrentPage = isCurrentPage)
                Spacer(Modifier.height(14.dp))
                TikTokLikeRailButton(
                    liked = liked,
                    onLike = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLike()
                    },
                )
                TikTokRailButton(Res.drawable.natune_solar_chat_round_linear, stringResource(Res.string.lyrics)) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleLyrics()
                }
                TikTokRailButton(Res.drawable.natune_solar_bookmark_linear, stringResource(Res.string.add_to_playlist)) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.viewModel.getQueueSong(pageKey)?.let { addToPlaylist(listOf(it)) }
                }
                TikTokRailButton(Res.drawable.natune_solar_share_linear, stringResource(Res.string.share)) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.viewModel.getQueueSong(pageKey)?.let(scope.viewModel::shareSong)
                }
                TikTokRailButton(Res.drawable.natune_solar_more_vert_linear, stringResource(Res.string.more)) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.actions.showMenu()
                }
            }
        }
    }
}

@Composable
private fun TikTokArtistAvatar(
    scope: NatunePlayerScope,
    page: QueueItemUiModel,
    isCurrentPage: Boolean,
) {
    val haptics = LocalHapticFeedback.current
    val artist = if (isCurrentPage) scope.song.artists.firstOrNull() else null
    val artistId = artist?.id
    val avatarUrl = artist?.thumbnail ?: page.thumbnail
    Box(
        modifier =
            Modifier.size(40.dp).tiktokNoRippleClickable(enabled = artistId != null) {
                if (artistId == null) return@tiktokNoRippleClickable
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                scope.actions.collapse()
                scope.actions.navigateToArtist(artistId)
            },
    ) {
        AsyncImage(
            url = avatarUrl,
            contentDescription = artist?.name,
            contentScale = ContentScale.Crop,
            modifier =
                Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .border(1.5.dp, Color.White.copy(alpha = 0.95f), CircleShape),
        )
        if (artistId != null) {
            // The red plus is TikTok's follow badge; here it opens the artist page, where subscribing lives.
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 2.dp, y = 2.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(TIKTOK_RED)
                        .semantics { contentDescription = artist.name },
            ) {
                Canvas(modifier = Modifier.size(9.dp)) {
                    val stroke = 1.6.dp.toPx()
                    val half = stroke / 2f
                    drawLine(
                        Color.White,
                        Offset(half, size.height / 2f),
                        Offset(size.width - half, size.height / 2f),
                        stroke,
                        StrokeCap.Round,
                    )
                    drawLine(
                        Color.White,
                        Offset(size.width / 2f, half),
                        Offset(size.width / 2f, size.height - half),
                        stroke,
                        StrokeCap.Round,
                    )
                }
            }
        }
    }
}

@Composable
private fun TikTokLikeRailButton(
    liked: Boolean,
    onLike: () -> Unit,
) {
    val scale = remember { Animatable(1f) }
    var wasLiked by remember { mutableStateOf(liked) }
    LaunchedEffect(liked) {
        if (liked && !wasLiked) {
            scale.snapTo(0.2f)
            scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        } else if (!liked && wasLiked) {
            scale.snapTo(0.85f)
            scale.animateTo(1f, spring(stiffness = Spring.StiffnessMediumLow))
        }
        wasLiked = liked
    }
    Box(modifier = Modifier.width(48.dp).tiktokNoRippleClickable(onClick = onLike), contentAlignment = Alignment.Center) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier.size(30.dp).graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                },
        ) {
            TikTokRailGlyph(
                icon = if (liked) Res.drawable.natune_solar_heart_bold else Res.drawable.natune_solar_heart_linear,
                contentDescription = stringResource(Res.string.action_like),
                tint = if (liked) TIKTOK_RED else Color.White,
            )
        }
    }
    Spacer(Modifier.height(2.dp))
}

@Composable
private fun TikTokRailButton(
    icon: DrawableResource,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(modifier = Modifier.size(48.dp).tiktokNoRippleClickable(onClick = onClick), contentAlignment = Alignment.Center) {
        TikTokRailGlyph(icon = icon, contentDescription = contentDescription, tint = Color.White)
    }
    Spacer(Modifier.height(2.dp))
}

/** A rail glyph over its own soft shadow, so it reads on any artwork. */
@Composable
private fun TikTokRailGlyph(
    icon: DrawableResource,
    contentDescription: String,
    tint: Color,
) {
    Box(modifier = Modifier.size(30.dp)) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = Color.Black.copy(alpha = 0.35f),
            modifier = Modifier.fillMaxSize().offset(y = 1.dp).blur(2.dp, BlurredEdgeTreatment.Unbounded),
        )
        Icon(painter = painterResource(icon), contentDescription = contentDescription, tint = tint, modifier = Modifier.fillMaxSize())
    }
}

/** The progress row pinned to the bottom: elapsed, a step back, the hairline slider, a step on, total. */
@Composable
internal fun TikTokProgressRow(
    scope: NatunePlayerScope,
    modifier: Modifier = Modifier,
) {
    val durationMs = scope.durationMs
    val positionMs = scope.sliderPosition ?: scope.positionProvider()
    val seekEnabled = durationMs > 0L
    val seekSkip = rememberSeekSkip(scope.session)
    val stepSeconds = (SEEK_SKIP_STEP_MS / 1000L).toInt()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(
                    TIKTOK_PROGRESS_ROW_HEIGHT,
                ).padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(text = makeTimeString(positionMs), color = TIKTOK_INACTIVE_GRAY, fontSize = 12.sp, maxLines = 1)
        Spacer(Modifier.width(8.dp))
        TikTokSeekStepButton(label = stringResource(Res.string.tiktok_seek_step_back, stepSeconds), enabled = seekEnabled) {
            seekSkip.skip(forward = false)
        }
        TikTokProgressSlider(
            positionMs = positionMs,
            durationMs = durationMs,
            enabled = seekEnabled,
            onSeek = scope.actions.seek,
            onSeekFinished = scope.actions.seekFinished,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        TikTokSeekStepButton(label = stringResource(Res.string.tiktok_seek_step_forward, stepSeconds), enabled = seekEnabled) {
            seekSkip.skip(forward = true)
        }
        Spacer(Modifier.width(10.dp))
        Text(text = if (seekEnabled) makeTimeString(durationMs) else "—:—", color = TIKTOK_INACTIVE_GRAY, fontSize = 12.sp, maxLines = 1)
    }
}

@Composable
private fun TikTokSeekStepButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Text(
        text = label,
        color = if (enabled) Color.White else TIKTOK_INACTIVE_GRAY.copy(alpha = 0.5f),
        fontSize = 13.sp,
        maxLines = 1,
        modifier = Modifier.clickable(enabled = enabled, onClick = onClick).padding(horizontal = 6.dp, vertical = 4.dp),
    )
}

@Composable
private fun TikTokProgressSlider(
    positionMs: Long,
    durationMs: Long,
    enabled: Boolean,
    onSeek: (Long) -> Unit,
    onSeekFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableStateOf(0f) }
    val fraction = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    val displayFraction = if (dragging) dragFraction else fraction
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                .height(TIKTOK_SLIDER_TOUCH_HEIGHT)
                .then(
                    if (enabled) {
                        Modifier
                            .pointerInput(durationMs) {
                                detectHorizontalDragGestures(
                                    onDragStart = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        dragging = true
                                        dragFraction = fraction
                                    },
                                    onHorizontalDrag = { change, _ ->
                                        change.consume()
                                        dragFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        onSeek((dragFraction * durationMs).toLong())
                                    },
                                    onDragEnd = {
                                        dragging = false
                                        onSeekFinished()
                                    },
                                    onDragCancel = {
                                        dragging = false
                                        onSeekFinished()
                                    },
                                )
                            }.pointerInput(durationMs) {
                                detectTapGestures(
                                    onTap = { offset ->
                                        dragFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        onSeek((dragFraction * durationMs).toLong())
                                        onSeekFinished()
                                    },
                                )
                            }
                    } else {
                        Modifier
                    },
                ),
    ) {
        Canvas(modifier = Modifier.weight(1f).height(TIKTOK_SLIDER_IDLE)) {
            val barHeight = TIKTOK_SLIDER_IDLE.toPx()
            val centerY = size.height / 2f
            val corner = CornerRadius(barHeight / 2f, barHeight / 2f)
            drawRoundRect(
                color = Color.White.copy(alpha = 0.28f),
                topLeft = Offset(0f, centerY - barHeight / 2f),
                size = Size(size.width, barHeight),
                cornerRadius = corner,
            )
            val playedWidth = size.width * displayFraction
            if (playedWidth > 0f) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.95f),
                    topLeft = Offset(0f, centerY - barHeight / 2f),
                    size = Size(playedWidth.coerceAtLeast(barHeight), barHeight),
                    cornerRadius = corner,
                )
            }
            if (dragging) drawCircle(color = Color.White, radius = 6.dp.toPx(), center = Offset(playedWidth, centerY))
        }
    }
}
