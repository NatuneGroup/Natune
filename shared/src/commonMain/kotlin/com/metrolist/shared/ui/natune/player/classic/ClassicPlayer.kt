/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * The classic Natune player layouts V1, V2, V3, V4 and V6: the swipeable artwork over the host
 * backdrop, the title block with its per-style share / like / more actions, the seek bar in the
 * chosen slider style, the elapsed and total time, and the per-style transport row. Landscape puts
 * the artwork beside the controls. Kotlin Multiplatform port for Natune.
 */

package com.metrolist.shared.ui.natune.player.classic

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_like
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.natune_bedtime
import com.metrolist.shared.generated.resources.natune_player_favorite
import com.metrolist.shared.generated.resources.natune_player_favorite_border
import com.metrolist.shared.generated.resources.natune_player_lyrics
import com.metrolist.shared.generated.resources.natune_player_more_horiz
import com.metrolist.shared.generated.resources.natune_player_queue_music
import com.metrolist.shared.generated.resources.natune_player_repeat
import com.metrolist.shared.generated.resources.natune_player_repeat_one
import com.metrolist.shared.generated.resources.natune_player_share
import com.metrolist.shared.generated.resources.natune_player_shuffle
import com.metrolist.shared.generated.resources.natune_player_skip_next
import com.metrolist.shared.generated.resources.natune_player_skip_previous
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.generated.resources.repeat
import com.metrolist.shared.generated.resources.share
import com.metrolist.shared.generated.resources.shuffle
import com.metrolist.shared.generated.resources.sleep_timer
import com.metrolist.shared.settings.NatunePlayerBackgroundStyle
import com.metrolist.shared.settings.NatunePlayerDesignStyle
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.natune.kit.LocalPlayerPresentation
import com.metrolist.shared.ui.natune.kit.MarqueeText
import com.metrolist.shared.ui.natune.kit.NatuneCanvasArtwork
import com.metrolist.shared.ui.natune.kit.NatunePlayerScope
import com.metrolist.shared.ui.natune.kit.PlayerControlKind
import com.metrolist.shared.ui.natune.kit.PlayerLoadingCrossfade
import com.metrolist.shared.ui.natune.kit.PlayerPlayPauseIcon
import com.metrolist.shared.ui.natune.kit.PlayerTrackTextTransition
import com.metrolist.shared.ui.natune.kit.REPEAT_MODE_OFF
import com.metrolist.shared.ui.natune.kit.REPEAT_MODE_ONE
import com.metrolist.shared.ui.natune.kit.makeTimeString
import com.metrolist.shared.ui.natune.kit.ordinarySleeve
import com.metrolist.shared.ui.natune.kit.playerControlMotion
import com.metrolist.shared.ui.natune.kit.playerPressFeedback
import com.metrolist.shared.ui.natune.kit.playerSeekDoubleTap
import com.metrolist.shared.ui.natune.kit.rememberPlayerControlMotion
import com.metrolist.shared.ui.natune.kit.rememberPlayerPlayShape
import com.metrolist.shared.ui.natune.player.NatunePlayerSeekBar
import com.metrolist.shared.ui.player.LocalPlayerPlatform
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val PlayerHorizontalPadding = 32.dp
private val ThumbnailCornerRadius = 16.dp
private const val DISABLED_ALPHA = 0.4f

/** Colors the classic layouts draw with: on the theme surface when the backdrop is plain, white over any artwork backdrop. */
private class ClassicColors(
    val text: Color,
    val icon: Color,
    val button: Color,
)

@Composable
private fun rememberClassicColors(background: NatunePlayerBackgroundStyle): ClassicColors {
    val scheme = MaterialTheme.colorScheme
    return if (background == NatunePlayerBackgroundStyle.DEFAULT) {
        ClassicColors(text = scheme.onSurface, icon = scheme.surface, button = scheme.onSurface)
    } else {
        ClassicColors(text = Color.White, icon = Color.Black, button = Color.White)
    }
}

@Composable
fun ClassicPlayerContent(
    scope: NatunePlayerScope,
    style: NatunePlayerDesignStyle,
    modifier: Modifier = Modifier,
) {
    val colors = rememberClassicColors(scope.backgroundStyle)
    BoxWithConstraints(modifier = modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        val landscape = maxWidth > maxHeight
        val landscapeArtworkSize = minOf(maxWidth, maxHeight) * 0.4f
        if (landscape) {
            Row(modifier = Modifier.fillMaxSize().padding(bottom = 48.dp)) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    ClassicArtworkPager(scope, Modifier.size(landscapeArtworkSize))
                }
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.weight(1f))
                    ClassicControls(scope, style, colors)
                    Spacer(Modifier.weight(1f))
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    ClassicArtworkPager(scope, Modifier.fillMaxWidth().padding(horizontal = PlayerHorizontalPadding).aspectRatio(1f))
                }
                ClassicControls(scope, style, colors)
                Spacer(Modifier.height(12.dp))
                ClassicBottomDock(scope, colors.text)
            }
        }
    }
}

/** The artwork of every queued track in a pager: a settled swipe skips to that track; tapping opens the lyrics. */
@Composable
private fun ClassicArtworkPager(
    scope: NatunePlayerScope,
    modifier: Modifier = Modifier,
) {
    val presentation = LocalPlayerPresentation.current
    val items = scope.queueItems
    val index = scope.currentQueueIndex.coerceAtLeast(0)
    val keys = scope.queueEntryKeys
    val pagerState = rememberPagerState(initialPage = index) { items.size.coerceAtLeast(1) }
    val currentIndex = rememberUpdatedState(index)
    val currentKeys = rememberUpdatedState(keys)
    LaunchedEffect(pagerState, presentation.swipeArtwork) {
        if (!presentation.swipeArtwork) return@LaunchedEffect
        snapshotFlow { pagerState.settledPage }.collect { settled ->
            val live = currentIndex.value
            if (settled == live) return@collect
            when (settled) {
                live + 1 -> scope.actions.skipToNext()
                live - 1 -> scope.actions.skipToPrevious()
                else -> currentKeys.value.getOrNull(settled)?.let(scope.actions.playQueueEntry)
            }
        }
    }
    LaunchedEffect(index, items.size) {
        if (items.isNotEmpty() && pagerState.currentPage != index && index in items.indices && !pagerState.isScrollInProgress) {
            pagerState.animateScrollToPage(index)
        }
    }
    val shape = RoundedCornerShape(presentation.radius(ThumbnailCornerRadius))
    val showVideo = scope.uiState.isVideoModeActive
    HorizontalPager(state = pagerState, userScrollEnabled = presentation.swipeArtwork && !showVideo, modifier = modifier) { page ->
        val current = page == index
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .ordinarySleeve(presentation.hideSleeve)
                    .clip(shape)
                    .then(if (current) Modifier.playerSeekDoubleTap(onTap = scope.actions.toggleLyrics) else Modifier),
        ) {
            if (current && showVideo) {
                LocalPlayerPlatform.current.MusicVideoSurface(
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = 0.dp,
                    fillContainer = true,
                    showControls = false,
                    useSurfaceView = false,
                    onFullscreenClick = null,
                    onPiPClick = null,
                )
            } else {
                AsyncImage(
                    url = if (current) scope.artworkUrl else items.getOrNull(page)?.thumbnail,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (current) {
                    NatuneCanvasArtwork(
                        song = scope.song,
                        isPlaying = scope.isPlaying,
                        visible = true,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
private fun ClassicControls(
    scope: NatunePlayerScope,
    style: NatunePlayerDesignStyle,
    colors: ClassicColors,
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = PlayerHorizontalPadding),
    ) {
        Column(modifier = Modifier.weight(1f)) { ClassicTitleSection(scope, colors.text) }
        Spacer(Modifier.width(12.dp))
        ClassicTopActions(scope, style, colors)
    }
    Spacer(Modifier.height(12.dp))
    val duration = scope.durationMs.coerceAtLeast(0L)
    val position = scope.sliderPosition ?: scope.positionProvider()
    NatunePlayerSeekBar(
        style = Settings.shared.natunePlayerSliderStyle,
        progress = if (duration > 0L) position.toFloat() / duration.toFloat() else 0f,
        isPlaying = scope.isPlaying,
        enabled = duration > 0L,
        activeColor = colors.button,
        inactiveColor = colors.button.copy(alpha = 0.24f),
        onSeekFraction = { scope.actions.seek((it * duration).toLong()) },
        onSeekFinished = { scope.actions.seekFinished() },
        modifier = Modifier.padding(horizontal = PlayerHorizontalPadding),
    )
    Spacer(Modifier.height(4.dp))
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = PlayerHorizontalPadding + 4.dp)) {
        Text(
            makeTimeString(position),
            style = MaterialTheme.typography.labelMedium,
            color = colors.text,
            maxLines = 1,
            modifier = Modifier.align(Alignment.CenterStart),
        )
        Text(
            text = if (duration > 0L) makeTimeString(duration) else "",
            style = MaterialTheme.typography.labelMedium,
            color = colors.text,
            maxLines = 1,
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
    Spacer(Modifier.height(12.dp))
    ClassicPlaybackControls(scope, style, colors)
}

@Composable
private fun ClassicTitleSection(
    scope: NatunePlayerScope,
    textColor: Color,
) {
    val actions = scope.actions
    Column(modifier = Modifier.fillMaxWidth()) {
        PlayerTrackTextTransition(targetState = scope.title) { title ->
            MarqueeText(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = textColor,
                modifier =
                    Modifier.fillMaxWidth().clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
                        scope.song.albumId?.let {
                            actions.collapse()
                            actions.navigateToAlbum(it)
                        }
                    },
            )
        }
        Spacer(Modifier.height(6.dp))
        PlayerTrackTextTransition(targetState = scope.artistNames) { artists ->
            MarqueeText(
                text = artists,
                style = MaterialTheme.typography.titleMedium,
                fontSize = 16.sp,
                color = textColor,
                modifier =
                    Modifier.fillMaxWidth().clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
                        scope.song.artists.firstOrNull()?.id?.let {
                            actions.collapse()
                            actions.navigateToArtist(it)
                        }
                    },
            )
        }
    }
}

/** The title row's trailing actions, whose shape and color change with each style. */
@Composable
private fun ClassicTopActions(
    scope: NatunePlayerScope,
    style: NatunePlayerDesignStyle,
    colors: ClassicColors,
) {
    val actions = scope.actions
    val liked = scope.isLiked
    val likeMotion = rememberPlayerControlMotion(PlayerControlKind.Like, liked)
    val error = MaterialTheme.colorScheme.error
    val likeIcon = if (liked) Res.drawable.natune_player_favorite else Res.drawable.natune_player_favorite_border
    when (style) {
        NatunePlayerDesignStyle.V2 -> {
            val shareShape = RoundedCornerShape(topStart = 50.dp, bottomStart = 50.dp, topEnd = 10.dp, bottomEnd = 10.dp)
            val favShape = RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp, topEnd = 50.dp, bottomEnd = 50.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                ActionBox(
                    Res.drawable.natune_player_share,
                    stringResource(Res.string.share),
                    42.dp,
                    shareShape,
                    colors.button,
                    colors.icon,
                    24.dp,
                    onClick = actions.share,
                )
                ActionBox(
                    likeIcon,
                    stringResource(Res.string.action_like),
                    42.dp,
                    favShape,
                    colors.button,
                    colors.icon,
                    24.dp,
                    likeMotion.modifier,
                    actions.toggleLike,
                )
            }
        }

        NatunePlayerDesignStyle.V3 -> {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                ActionBox(
                    Res.drawable.natune_player_share,
                    stringResource(Res.string.share),
                    36.dp,
                    RoundedCornerShape(12.dp),
                    Color.Transparent,
                    colors.text.copy(alpha = 0.7f),
                    20.dp,
                    onClick = actions.share,
                )
                ActionBox(
                    icon = likeIcon,
                    contentDescription = stringResource(Res.string.action_like),
                    size = 36.dp,
                    shape = RoundedCornerShape(12.dp),
                    container = Color.Transparent,
                    tint = if (liked) error.copy(alpha = 0.9f) else colors.text.copy(alpha = 0.7f),
                    iconSize = 20.dp,
                    iconModifier = likeMotion.modifier,
                    onClick = actions.toggleLike,
                )
            }
        }

        NatunePlayerDesignStyle.V4 -> {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                val shape = RoundedCornerShape(14.dp)
                ActionBox(
                    Res.drawable.natune_player_share,
                    stringResource(Res.string.share),
                    44.dp,
                    shape,
                    colors.text.copy(alpha = 0.12f),
                    colors.text,
                    22.dp,
                    onClick = actions.share,
                )
                ActionBox(
                    icon = likeIcon,
                    contentDescription = stringResource(Res.string.action_like),
                    size = 44.dp,
                    shape = shape,
                    container = if (liked) error.copy(alpha = 0.25f) else colors.text.copy(alpha = 0.12f),
                    tint = if (liked) error else colors.text,
                    iconSize = 22.dp,
                    iconModifier = likeMotion.modifier,
                    onClick = actions.toggleLike,
                )
                ActionBox(
                    Res.drawable.natune_player_more_horiz,
                    stringResource(Res.string.more_options),
                    44.dp,
                    shape,
                    colors.text.copy(alpha = 0.12f),
                    colors.text,
                    22.dp,
                    onClick = actions.showMenu,
                )
            }
        }

        NatunePlayerDesignStyle.V6 -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                ActionBox(
                    Res.drawable.natune_player_share,
                    stringResource(Res.string.share),
                    42.dp,
                    RoundedCornerShape(topStart = 50.dp, bottomStart = 50.dp, topEnd = 6.dp, bottomEnd = 6.dp),
                    colors.text.copy(alpha = 0.12f),
                    colors.text,
                    20.dp,
                    onClick = actions.share,
                )
                ActionBox(
                    icon = likeIcon,
                    contentDescription = stringResource(Res.string.action_like),
                    size = 42.dp,
                    shape = RoundedCornerShape(50),
                    container = if (liked) error.copy(alpha = 0.18f) else colors.text.copy(alpha = 0.12f),
                    tint = if (liked) error else colors.text,
                    iconSize = 20.dp,
                    iconModifier = likeMotion.modifier,
                    onClick = actions.toggleLike,
                )
                ActionBox(
                    Res.drawable.natune_player_more_horiz,
                    stringResource(Res.string.more_options),
                    42.dp,
                    RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 50.dp, bottomEnd = 50.dp),
                    colors.text.copy(alpha = 0.12f),
                    colors.text,
                    20.dp,
                    onClick = actions.showMenu,
                )
            }
        }

        else -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ActionBox(
                    Res.drawable.natune_player_share,
                    stringResource(Res.string.share),
                    40.dp,
                    RoundedCornerShape(24.dp),
                    colors.button,
                    colors.icon,
                    24.dp,
                    onClick = actions.share,
                )
                Spacer(Modifier.size(12.dp))
                ActionBox(
                    Res.drawable.natune_player_more_horiz,
                    stringResource(Res.string.more_options),
                    40.dp,
                    RoundedCornerShape(24.dp),
                    colors.button,
                    colors.icon,
                    24.dp,
                    onClick = actions.showMenu,
                )
            }
        }
    }
}

@Composable
private fun ActionBox(
    icon: DrawableResource,
    contentDescription: String,
    size: Dp,
    shape: Shape,
    container: Color,
    tint: Color,
    iconSize: Dp,
    iconModifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(size)
                .clip(shape)
                .background(container)
                .clickable(onClick = onClick),
    ) {
        Icon(painterResource(icon), contentDescription, Modifier.size(iconSize).then(iconModifier), tint = tint)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ClassicPlaybackControls(
    scope: NatunePlayerScope,
    style: NatunePlayerDesignStyle,
    colors: ClassicColors,
) {
    val haptic = LocalHapticFeedback.current
    val actions = scope.actions
    val isPlaying = scope.isPlaying
    val playPauseMotion = rememberPlayerControlMotion(PlayerControlKind.PlayPause, isPlaying)
    val previousMotion = rememberPlayerControlMotion(PlayerControlKind.Previous)
    val nextMotion = rememberPlayerControlMotion(PlayerControlKind.Next)
    val shuffleMotion = rememberPlayerControlMotion(PlayerControlKind.Shuffle, scope.isShuffleOn)
    val repeatMotion = rememberPlayerControlMotion(PlayerControlKind.Repeat, scope.repeatMode)
    val likeMotion = rememberPlayerControlMotion(PlayerControlKind.Like, scope.isLiked)
    val cinematicCorner by animateDpAsState(
        targetValue = if (isPlaying) 28.dp else 44.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "cinematicPlayPauseCorner",
    )
    val previous = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        previousMotion.tap()
        actions.skipToPrevious()
    }
    val next = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        nextMotion.tap()
        actions.skipToNext()
    }
    val playPause = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        actions.togglePlayPause()
    }
    val repeatIcon = if (scope.repeatMode == REPEAT_MODE_ONE) Res.drawable.natune_player_repeat_one else Res.drawable.natune_player_repeat
    val spinner: @Composable (
        Dp,
        Color,
    ) -> Unit = { size, color -> CircularWavyProgressIndicator(modifier = Modifier.size(size), color = color) }
    val playGlyph: @Composable (Dp, Color, Modifier) -> Unit = { size, tint, mod ->
        PlayerPlayPauseIcon(ended = false, playing = isPlaying, motion = playPauseMotion, iconSize = size, modifier = mod, tint = tint)
    }
    when (style) {
        NatunePlayerDesignStyle.V2 -> {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val playHeight = maxWidth / 6f
                val playWidth = playHeight * 1.6f
                val sideHeight = playHeight * 0.8f
                val sideWidth = sideHeight * 1.3f
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FilledTonalIconButton(
                        onClick = previous,
                        enabled = scope.canSkipPrevious,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = colors.button, contentColor = colors.icon),
                        modifier =
                            Modifier
                                .size(
                                    width = sideWidth,
                                    height = sideHeight,
                                ).playerPressFeedback()
                                .clip(RoundedCornerShape(32.dp)),
                    ) {
                        Icon(
                            painterResource(Res.drawable.natune_player_skip_previous),
                            null,
                            Modifier.size(32.dp).then(previousMotion.modifier),
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    FilledIconButton(
                        onClick = playPause,
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = colors.button, contentColor = colors.icon),
                        modifier =
                            Modifier
                                .size(
                                    width = playWidth,
                                    height = playHeight,
                                ).playerPressFeedback()
                                .clip(rememberPlayerPlayShape(isPlaying, RoundedCornerShape(32.dp))),
                    ) {
                        PlayerLoadingCrossfade(
                            scope.isLoading,
                            { spinner(42.dp, colors.icon) },
                        ) { playGlyph(42.dp, colors.icon, Modifier) }
                    }
                    Spacer(Modifier.width(16.dp))
                    FilledTonalIconButton(
                        onClick = next,
                        enabled = scope.canSkipNext,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = colors.button, contentColor = colors.icon),
                        modifier =
                            Modifier
                                .size(
                                    width = sideWidth,
                                    height = sideHeight,
                                ).playerPressFeedback()
                                .clip(RoundedCornerShape(32.dp)),
                    ) {
                        Icon(
                            painterResource(Res.drawable.natune_player_skip_next),
                            null,
                            Modifier.size(32.dp).then(nextMotion.modifier),
                        )
                    }
                }
            }
        }

        NatunePlayerDesignStyle.V3 -> {
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = PlayerHorizontalPadding),
            ) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = actions.toggleShuffle),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(Res.drawable.natune_player_shuffle),
                        stringResource(Res.string.shuffle),
                        Modifier.size(22.dp).then(shuffleMotion.modifier),
                        tint = colors.text.copy(alpha = if (scope.isShuffleOn) 1f else DISABLED_ALPHA),
                    )
                }
                Box(
                    Modifier
                        .size(
                            52.dp,
                        ).clip(
                            RoundedCornerShape(14.dp),
                        ).background(colors.text.copy(alpha = 0.08f))
                        .clickable(enabled = scope.canSkipPrevious, onClick = previous),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(Res.drawable.natune_player_skip_previous),
                        null,
                        Modifier.size(26.dp).then(previousMotion.modifier),
                        tint = colors.text.copy(alpha = if (scope.canSkipPrevious) 0.9f else DISABLED_ALPHA),
                    )
                }
                Box(
                    Modifier
                        .size(70.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.text)
                        .clickable(onClick = playPause),
                    contentAlignment = Alignment.Center,
                ) {
                    PlayerLoadingCrossfade(scope.isLoading, { spinner(32.dp, colors.icon) }) { playGlyph(34.dp, colors.icon, Modifier) }
                }
                Box(
                    Modifier
                        .size(
                            52.dp,
                        ).clip(
                            RoundedCornerShape(14.dp),
                        ).background(colors.text.copy(alpha = 0.08f))
                        .clickable(enabled = scope.canSkipNext, onClick = next),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(Res.drawable.natune_player_skip_next),
                        null,
                        Modifier.size(26.dp).then(nextMotion.modifier),
                        tint = colors.text.copy(alpha = if (scope.canSkipNext) 0.9f else DISABLED_ALPHA),
                    )
                }
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = actions.cycleRepeat),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(repeatIcon),
                        stringResource(Res.string.repeat),
                        Modifier.size(22.dp).then(repeatMotion.modifier),
                        tint =
                            colors.text.copy(
                                alpha =
                                    if (scope.repeatMode ==
                                        REPEAT_MODE_OFF
                                    ) {
                                        DISABLED_ALPHA
                                    } else {
                                        1f
                                    },
                            ),
                    )
                }
            }
        }

        NatunePlayerDesignStyle.V4 -> {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(horizontal = PlayerHorizontalPadding)) {
                val centerSize = 88.dp
                val sideTotal = (maxWidth - centerSize - 40.dp) / 2f
                val scale = ((sideTotal - 12.dp) / (56.dp + 46.dp)).coerceIn(0.6f, 1f)
                val large = 56.dp * scale
                val small = 46.dp * scale
                val gap = 12.dp * scale
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            onClick = actions.toggleShuffle,
                            shape = RoundedCornerShape(16.dp * scale),
                            color = colors.text.copy(alpha = if (scope.isShuffleOn) 0.2f else 0.08f),
                            modifier = Modifier.size(small),
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    painterResource(Res.drawable.natune_player_shuffle),
                                    stringResource(Res.string.shuffle),
                                    Modifier.size(22.dp * scale).then(shuffleMotion.modifier),
                                    tint = colors.text.copy(alpha = if (scope.isShuffleOn) 1f else 0.6f),
                                )
                            }
                        }
                        Spacer(Modifier.width(gap))
                        Surface(
                            onClick = previous,
                            enabled = scope.canSkipPrevious,
                            shape = RoundedCornerShape(18.dp * scale),
                            color = colors.text.copy(alpha = 0.15f),
                            modifier = Modifier.size(large),
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    painterResource(Res.drawable.natune_player_skip_previous),
                                    null,
                                    Modifier.size(28.dp * scale).then(previousMotion.modifier),
                                    tint = colors.text.copy(alpha = if (scope.canSkipPrevious) 1f else DISABLED_ALPHA),
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = playPause,
                        shape = RoundedCornerShape(cinematicCorner),
                        color = colors.button,
                        modifier = Modifier.padding(horizontal = 20.dp).size(centerSize),
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            PlayerLoadingCrossfade(
                                scope.isLoading,
                                { spinner(40.dp, colors.icon) },
                            ) { playGlyph(44.dp, colors.icon, Modifier) }
                        }
                    }
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            onClick = next,
                            enabled = scope.canSkipNext,
                            shape = RoundedCornerShape(18.dp * scale),
                            color = colors.text.copy(alpha = 0.15f),
                            modifier = Modifier.size(large),
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    painterResource(Res.drawable.natune_player_skip_next),
                                    null,
                                    Modifier.size(28.dp * scale).then(nextMotion.modifier),
                                    tint = colors.text.copy(alpha = if (scope.canSkipNext) 1f else DISABLED_ALPHA),
                                )
                            }
                        }
                        Spacer(Modifier.width(gap))
                        Surface(
                            onClick = actions.cycleRepeat,
                            shape = RoundedCornerShape(16.dp * scale),
                            color = colors.text.copy(alpha = if (scope.repeatMode != REPEAT_MODE_OFF) 0.2f else 0.08f),
                            modifier = Modifier.size(small),
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    painterResource(repeatIcon),
                                    stringResource(Res.string.repeat),
                                    Modifier.size(22.dp * scale).then(repeatMotion.modifier),
                                    tint =
                                        colors.text.copy(
                                            alpha =
                                                if (scope.repeatMode ==
                                                    REPEAT_MODE_OFF
                                                ) {
                                                    0.6f
                                                } else {
                                                    1f
                                                },
                                        ),
                                )
                            }
                        }
                    }
                }
            }
        }

        NatunePlayerDesignStyle.V6 -> {
            val scheme = MaterialTheme.colorScheme
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().padding(horizontal = PlayerHorizontalPadding),
            ) {
                Surface(shape = RoundedCornerShape(28.dp), color = colors.text.copy(alpha = 0.08f), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            onClick = previous,
                            enabled = scope.canSkipPrevious,
                            shape = RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp, topEnd = 8.dp, bottomEnd = 8.dp),
                            color = scheme.secondaryContainer,
                            modifier = Modifier.weight(1f).height(56.dp),
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    painterResource(Res.drawable.natune_player_skip_previous),
                                    null,
                                    Modifier.size(28.dp).then(previousMotion.modifier),
                                    tint = scheme.onSecondaryContainer.copy(alpha = if (scope.canSkipPrevious) 1f else DISABLED_ALPHA),
                                )
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            onClick = playPause,
                            shape = RoundedCornerShape(28.dp),
                            color = colors.button,
                            modifier = Modifier.size(width = 88.dp, height = 80.dp),
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                PlayerLoadingCrossfade(
                                    scope.isLoading,
                                    { spinner(40.dp, colors.icon) },
                                ) { playGlyph(44.dp, colors.icon, Modifier) }
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            onClick = next,
                            enabled = scope.canSkipNext,
                            shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 22.dp, bottomEnd = 22.dp),
                            color = scheme.secondaryContainer,
                            modifier = Modifier.weight(1f).height(56.dp),
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    painterResource(Res.drawable.natune_player_skip_next),
                                    null,
                                    Modifier.size(28.dp).then(nextMotion.modifier),
                                    tint = scheme.onSecondaryContainer.copy(alpha = if (scope.canSkipNext) 1f else DISABLED_ALPHA),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Surface(
                        onClick = actions.toggleShuffle,
                        shape = RoundedCornerShape(50),
                        color = if (scope.isShuffleOn) scheme.tertiaryContainer else colors.text.copy(alpha = 0.08f),
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                painterResource(Res.drawable.natune_player_shuffle),
                                stringResource(Res.string.shuffle),
                                Modifier.size(20.dp).then(shuffleMotion.modifier),
                                tint = if (scope.isShuffleOn) scheme.onTertiaryContainer else colors.text.copy(alpha = 0.5f),
                            )
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Surface(
                        onClick = actions.cycleRepeat,
                        shape = RoundedCornerShape(50),
                        color = if (scope.repeatMode != REPEAT_MODE_OFF) scheme.tertiaryContainer else colors.text.copy(alpha = 0.08f),
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                painterResource(repeatIcon),
                                stringResource(Res.string.repeat),
                                Modifier.size(20.dp).then(repeatMotion.modifier),
                                tint =
                                    if (scope.repeatMode !=
                                        REPEAT_MODE_OFF
                                    ) {
                                        scheme.onTertiaryContainer
                                    } else {
                                        colors.text.copy(alpha = 0.5f)
                                    },
                            )
                        }
                    }
                }
            }
        }

        else -> {
            val playPauseRoundness by animateDpAsState(if (isPlaying) 24.dp else 36.dp, label = "playPauseRoundness")
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = PlayerHorizontalPadding),
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(repeatIcon),
                        contentDescription = stringResource(Res.string.repeat),
                        tint = colors.text,
                        modifier =
                            Modifier
                                .size(32.dp)
                                .padding(4.dp)
                                .alpha(
                                    if (scope.repeatMode ==
                                        REPEAT_MODE_OFF
                                    ) {
                                        0.5f
                                    } else {
                                        1f
                                    },
                                ).then(repeatMotion.modifier)
                                .clickable(onClick = actions.cycleRepeat),
                    )
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Icon(
                        painterResource(Res.drawable.natune_player_skip_previous),
                        null,
                        Modifier
                            .size(
                                32.dp,
                            ).alpha(
                                if (scope.canSkipPrevious) 1f else DISABLED_ALPHA,
                            ).then(previousMotion.modifier)
                            .clickable(enabled = scope.canSkipPrevious, onClick = previous),
                        tint = colors.text,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .size(
                            72.dp,
                        ).clip(RoundedCornerShape(playPauseRoundness))
                        .background(colors.button)
                        .clickable(onClick = playPause),
                    contentAlignment = Alignment.Center,
                ) {
                    PlayerLoadingCrossfade(scope.isLoading, { spinner(36.dp, colors.icon) }) { playGlyph(36.dp, colors.icon, Modifier) }
                }
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Icon(
                        painterResource(Res.drawable.natune_player_skip_next),
                        null,
                        Modifier
                            .size(
                                32.dp,
                            ).alpha(
                                if (scope.canSkipNext) 1f else DISABLED_ALPHA,
                            ).then(nextMotion.modifier)
                            .clickable(enabled = scope.canSkipNext, onClick = next),
                        tint = colors.text,
                    )
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Icon(
                        painter =
                            painterResource(
                                if (scope.isLiked) Res.drawable.natune_player_favorite else Res.drawable.natune_player_favorite_border,
                            ),
                        contentDescription = stringResource(Res.string.action_like),
                        tint = if (scope.isLiked) MaterialTheme.colorScheme.error else colors.text,
                        modifier =
                            Modifier
                                .size(32.dp)
                                .padding(4.dp)
                                .then(likeMotion.modifier)
                                .clickable(onClick = actions.toggleLike),
                    )
                }
            }
        }
    }
}

/** The row under the controls, standing in for the queue sheet's peek: lyrics, sleep timer and the queue. */
@Composable
private fun ClassicBottomDock(
    scope: NatunePlayerScope,
    tint: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = PlayerHorizontalPadding, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        DockButton(Res.drawable.natune_player_lyrics, stringResource(Res.string.lyrics), tint, scope.actions.toggleLyrics)
        DockButton(
            Res.drawable.natune_bedtime,
            stringResource(Res.string.sleep_timer),
            if (scope.sleepTimerActive) MaterialTheme.colorScheme.primary else tint,
            scope.actions.showSleepTimer,
        )
        DockButton(Res.drawable.natune_player_queue_music, stringResource(Res.string.queue), tint, scope.actions.openQueue)
    }
}

@Composable
private fun DockButton(
    icon: DrawableResource,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Box(Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), contentDescription, Modifier.size(24.dp), tint = tint.copy(alpha = 0.85f))
    }
}
