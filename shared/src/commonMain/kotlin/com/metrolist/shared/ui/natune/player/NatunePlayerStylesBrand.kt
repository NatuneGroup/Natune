/*
 * Natune (2026)
 * Ported from Natune Android UI brand player designs (V10, Apple Music, BitChord,
 * TikTok, SimpMusic, SpatialFlow, Looper, Flamingo) to KMP.
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.add_to_favorites
import com.metrolist.shared.generated.resources.live
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.natune_cassette_loop_artist
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.previous
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.generated.resources.remove_from_favorites
import com.metrolist.shared.generated.resources.share
import com.metrolist.shared.settings.NatuneSliderStyle
import com.metrolist.shared.ui.components.BlurredArtworkBackground
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.natune.glass.LiquidGlassRole
import com.metrolist.shared.ui.natune.glass.LocalLiquidGlassBackdrop
import com.metrolist.shared.ui.natune.glass.liquidGlassMaterial
import org.jetbrains.compose.resources.stringResource

@Composable
private fun Modifier.natuneInsets(): Modifier = windowInsetsPadding(WindowInsets.safeDrawing)

@Composable
private fun NatuneActionRail(
    state: NatunePlayerRenderState,
    actions: NatunePlayerActions,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        IconButton(onClick = actions.onToggleLike, modifier = Modifier.size(44.dp)) {
            Icon(
                imageVector = if (state.isLiked) MetrolistIcons.Filled.Favorite else MetrolistIcons.Filled.FavoriteBorder,
                contentDescription =
                    stringResource(
                        if (state.isLiked) Res.string.remove_from_favorites else Res.string.add_to_favorites,
                    ),
                tint = if (state.isLiked) Color(0xFFFF4D6D) else tint,
                modifier = Modifier.size(28.dp),
            )
        }
        IconButton(onClick = actions.onToggleLyrics, modifier = Modifier.size(44.dp)) {
            Icon(
                imageVector = if (state.isLyricsVisible) MetrolistIcons.Filled.Lyrics else MetrolistIcons.Outlined.Lyrics,
                contentDescription = stringResource(Res.string.lyrics),
                tint = tint,
                modifier = Modifier.size(26.dp),
            )
        }
        IconButton(onClick = actions.onOpenQueue, modifier = Modifier.size(44.dp)) {
            Icon(
                imageVector = MetrolistIcons.AutoMirrored.Filled.QueueMusic,
                contentDescription = stringResource(Res.string.queue),
                tint = tint,
                modifier = Modifier.size(26.dp),
            )
        }
        IconButton(onClick = actions.onShare, modifier = Modifier.size(44.dp)) {
            Icon(
                imageVector = MetrolistIcons.Filled.Share,
                contentDescription = stringResource(Res.string.share),
                tint = tint,
                modifier = Modifier.size(24.dp),
            )
        }
        IconButton(onClick = actions.onShowMenu, modifier = Modifier.size(44.dp)) {
            Icon(
                imageVector = MetrolistIcons.Filled.MoreVert,
                contentDescription = stringResource(Res.string.more_options),
                tint = tint,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
internal fun NatuneV10Player(
    state: NatunePlayerRenderState,
    actions: NatunePlayerActions,
    artworkOverlay: @Composable (Modifier) -> Unit,
    artworkSwipeModifier: Modifier,
) {
    Box(Modifier.fillMaxSize().natuneInsets()) {
        Box(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 10.dp)) {
            NatuneArtworkCard(
                state = state,
                shape = RoundedCornerShape(26.dp),
                artworkSwipeModifier = artworkSwipeModifier.fillMaxSize(),
                modifier = Modifier.fillMaxSize(),
                overlay = artworkOverlay,
            )
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.35f),
                            0.5f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.9f),
                        ),
                        RoundedCornerShape(26.dp),
                    ),
            )
            Row(
                modifier = Modifier.fillMaxSize().padding(14.dp),
            ) {
                Column(Modifier.weight(1f).fillMaxSize()) {
                    NatuneStyleTopBar(state, actions, Color.White)
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = if (state.isLive) stringResource(Res.string.live) else state.album.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.55f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    NatuneTitleBlock(
                        state = state,
                        actions = actions,
                        titleColor = Color.White,
                        subtitleColor = Color.White.copy(alpha = 0.72f),
                        titleStyle = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                    )
                    Spacer(Modifier.height(10.dp))
                    NatuneSeekRow(
                        state = state,
                        actions = actions,
                        activeColor = Color.White,
                        inactiveColor = Color.White.copy(alpha = 0.26f),
                    )
                    Spacer(Modifier.height(6.dp))
                    NatuneTransportRow(
                        state = state,
                        actions = actions,
                        tint = Color.White,
                        showShuffleRepeat = true,
                        playDiameter = 54.dp,
                    )
                }
                Spacer(Modifier.width(12.dp))
                NatuneActionRail(state, actions, Color.White, Modifier.padding(bottom = 8.dp).align(Alignment.Bottom))
            }
        }
    }
}

@Composable
internal fun NatuneAppleMusicPlayer(
    state: NatunePlayerRenderState,
    actions: NatunePlayerActions,
    artworkOverlay: @Composable (Modifier) -> Unit,
    artworkSwipeModifier: Modifier,
) {
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().weight(1.15f)) {
            NatuneArtworkCard(
                state = state,
                shape = RoundedCornerShape(0.dp),
                artworkSwipeModifier = artworkSwipeModifier.fillMaxSize(),
                modifier = Modifier.fillMaxSize(),
                overlay = artworkOverlay,
            )
            NatuneStyleTopBar(
                state = state,
                actions = actions,
                tint = Color.White,
                modifier = Modifier.align(Alignment.TopCenter).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 10.dp),
            )
        }
        Box(Modifier.fillMaxWidth().weight(1f)) {
            if (!state.artworkUrl.isNullOrBlank()) {
                BlurredArtworkBackground(
                    url = state.artworkUrl,
                    modifier = Modifier.fillMaxSize(),
                    blurRadiusPx = 90f,
                    scrimAlpha = 0.35f,
                )
            } else {
                Box(Modifier.fillMaxSize().background(Color(0xFF141114)))
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.25f),
                            1f to Color.Black.copy(alpha = 0.55f),
                        ),
                    ),
            )
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 22.dp, vertical = 12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = state.title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = state.artist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = actions.onToggleLike) {
                        Icon(
                            imageVector = if (state.isLiked) MetrolistIcons.Filled.Star else MetrolistIcons.Outlined.Star,
                            contentDescription =
                                stringResource(
                                    if (state.isLiked) Res.string.remove_from_favorites else Res.string.add_to_favorites,
                                ),
                            tint = Color.White.copy(alpha = 0.9f),
                        )
                    }
                    IconButton(onClick = actions.onShowMenu) {
                        Icon(
                            imageVector = MetrolistIcons.Filled.MoreVert,
                            contentDescription = stringResource(Res.string.more_options),
                            tint = Color.White.copy(alpha = 0.9f),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                NatunePlayerSeekBar(
                    style = state.sliderStyle,
                    progress = state.progress,
                    isPlaying = state.isPlaying,
                    enabled = state.durationMs > 0L && !state.isLive,
                    activeColor = Color.White,
                    inactiveColor = Color.White.copy(alpha = 0.28f),
                    onSeekFraction = actions.onSeekFraction,
                    onSeekFinished = actions.onSeekFinished,
                    modifier = Modifier.fillMaxWidth(),
                )
                NatuneTimeRow(state, color = Color.White.copy(alpha = 0.6f), useRemaining = true)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = actions.onPrevious, modifier = Modifier.size(64.dp)) {
                        Icon(
                            imageVector = MetrolistIcons.Rounded.SkipPrevious,
                            contentDescription = stringResource(Res.string.previous),
                            tint = Color.White,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                    IconButton(onClick = actions.onTogglePlayPause, modifier = Modifier.size(72.dp)) {
                        Icon(
                            imageVector = if (state.isPlaying) MetrolistIcons.Filled.Pause else MetrolistIcons.Filled.PlayArrow,
                            contentDescription = stringResource(if (state.isPlaying) Res.string.pause else Res.string.play),
                            tint = Color.White,
                            modifier = Modifier.size(56.dp),
                        )
                    }
                    IconButton(onClick = actions.onNext, modifier = Modifier.size(64.dp)) {
                        Icon(
                            imageVector = MetrolistIcons.Filled.SkipNext,
                            contentDescription = stringResource(Res.string.next),
                            tint = Color.White,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                NatuneBottomUtilityDock(state, actions)
            }
        }
    }
}

@Composable
internal fun NatuneBitChordPlayer(
    state: NatunePlayerRenderState,
    actions: NatunePlayerActions,
    artworkOverlay: @Composable (Modifier) -> Unit,
    artworkSwipeModifier: Modifier,
) {
    Column(
        modifier = Modifier.fillMaxSize().natuneInsets().padding(horizontal = 24.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NatuneStyleTopBar(state, actions, Color.White.copy(alpha = 0.85f))
        Spacer(Modifier.height(10.dp))
        NatuneArtworkCard(
            state = state,
            shape = RoundedCornerShape(8.dp),
            artworkSwipeModifier = artworkSwipeModifier.fillMaxWidth(),
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            overlay = artworkOverlay,
        )
        Spacer(Modifier.height(26.dp))
        Text(
            text = state.title,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = state.artist,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            color = Color.White.copy(alpha = 0.55f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(18.dp))
        NatunePlayerSeekBar(
            style = state.sliderStyle,
            progress = state.progress,
            isPlaying = state.isPlaying,
            enabled = state.durationMs > 0L && !state.isLive,
            activeColor = Color.White,
            inactiveColor = Color.White.copy(alpha = 0.2f),
            onSeekFraction = actions.onSeekFraction,
            onSeekFinished = actions.onSeekFinished,
            modifier = Modifier.fillMaxWidth(),
        )
        NatuneTimeRow(state, monospace = true)
        Spacer(Modifier.height(10.dp))
        NatuneTransportRow(state, actions, tint = Color.White, showShuffleRepeat = true)
        Spacer(Modifier.height(8.dp))
        NatuneBottomUtilityDock(state, actions)
    }
}

@Composable
internal fun NatuneTikTokPlayer(
    state: NatunePlayerRenderState,
    actions: NatunePlayerActions,
    artworkOverlay: @Composable (Modifier) -> Unit,
    artworkSwipeModifier: Modifier,
) {
    BoxWithSafeInsets {
        NatuneArtworkCard(
            state = state,
            shape = RoundedCornerShape(0.dp),
            artworkSwipeModifier = artworkSwipeModifier.fillMaxSize(),
            modifier = Modifier.fillMaxSize(),
            overlay = artworkOverlay,
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.4f),
                        0.4f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.85f),
                    ),
                ),
        )
        Row(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
            Column(Modifier.weight(1f).fillMaxSize()) {
                NatuneStyleTopBar(state, actions, Color.White)
                Spacer(Modifier.weight(1f))
                Text(
                    text = "@${state.artist}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = state.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = MetrolistIcons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    NatunePlayerSeekBar(
                        style = state.sliderStyle,
                        progress = state.progress,
                        isPlaying = state.isPlaying,
                        enabled = state.durationMs > 0L && !state.isLive,
                        activeColor = Color.White,
                        inactiveColor = Color.White.copy(alpha = 0.3f),
                        onSeekFraction = actions.onSeekFraction,
                        onSeekFinished = actions.onSeekFinished,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            NatuneActionRail(state, actions, Color.White, Modifier.align(Alignment.Bottom))
        }
    }
}

@Composable
private fun BoxWithSafeInsets(content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing), content = content)
}

@Composable
internal fun NatuneSimpMusicPlayer(
    state: NatunePlayerRenderState,
    actions: NatunePlayerActions,
    artworkOverlay: @Composable (Modifier) -> Unit,
    artworkSwipeModifier: Modifier,
) {
    Column(
        modifier = Modifier.fillMaxSize().natuneInsets().padding(horizontal = 18.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NatuneStyleTopBar(state, actions, Color.White.copy(alpha = 0.9f))
        Spacer(Modifier.height(12.dp))
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(state.dominantColor.copy(alpha = 0.9f), Color(0xFF3B1E63)),
                        ),
                    ).padding(18.dp),
        ) {
            NatuneArtworkCard(
                state = state,
                shape = RoundedCornerShape(20.dp),
                artworkSwipeModifier = artworkSwipeModifier.fillMaxWidth(),
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                overlay = artworkOverlay,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = state.title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = state.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(20.dp))
        NatuneSeekRow(
            state = state,
            actions = actions,
            activeColor = Color.White,
            inactiveColor = Color.White.copy(alpha = 0.22f),
        )
        Spacer(Modifier.height(8.dp))
        NatuneTransportRow(state, actions, tint = Color.White, showShuffleRepeat = true)
        Spacer(Modifier.height(6.dp))
        NatuneBottomUtilityDock(state, actions)
    }
}

@Composable
internal fun NatuneSpatialFlowPlayer(
    state: NatunePlayerRenderState,
    actions: NatunePlayerActions,
    artworkOverlay: @Composable (Modifier) -> Unit,
    artworkSwipeModifier: Modifier,
) {
    val backdrop = LocalLiquidGlassBackdrop.current
    Column(
        modifier = Modifier.fillMaxSize().natuneInsets().padding(horizontal = 22.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NatuneStyleTopBar(state, actions, Color.White.copy(alpha = 0.9f))
        Spacer(Modifier.weight(0.5f))
        NatuneArtworkCard(
            state = state,
            shape = CircleShape,
            artworkSwipeModifier = artworkSwipeModifier.size(268.dp),
            modifier = Modifier.size(268.dp),
            overlay = artworkOverlay,
        )
        Spacer(Modifier.weight(0.5f))
        NatuneTitleBlock(
            state = state,
            actions = actions,
            titleColor = Color.White,
            subtitleColor = Color.White.copy(alpha = 0.6f),
            titleStyle = MaterialTheme.typography.titleLarge,
            align = TextAlign.Center,
        )
        Spacer(Modifier.height(18.dp))
        NatunePlayerSeekBar(
            style = NatuneSliderStyle.SPATIALFLOW,
            progress = state.progress,
            isPlaying = state.isPlaying,
            enabled = state.durationMs > 0L && !state.isLive,
            activeColor = Color.White,
            inactiveColor = Color.White.copy(alpha = 0.24f),
            onSeekFraction = actions.onSeekFraction,
            onSeekFinished = actions.onSeekFinished,
            modifier = Modifier.fillMaxWidth(),
        )
        NatuneTimeRow(state, monospace = true)
        Spacer(Modifier.height(14.dp))
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(32.dp))
                    .liquidGlassMaterial(
                        backdrop = backdrop,
                        shape = RoundedCornerShape(32.dp),
                        role = LiquidGlassRole.Surface,
                        fallbackColor = Color.White.copy(alpha = 0.10f),
                    ).padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = actions.onPrevious, modifier = Modifier.size(52.dp)) {
                Icon(
                    imageVector = MetrolistIcons.Rounded.SkipPrevious,
                    contentDescription = stringResource(Res.string.previous),
                    tint = Color.White,
                    modifier = Modifier.size(28.dp),
                )
            }
            FilledIconButton(
                onClick = actions.onTogglePlayPause,
                shape = CircleShape,
                colors =
                    IconButtonDefaults.filledIconButtonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black,
                    ),
                modifier = Modifier.size(62.dp),
            ) {
                Icon(
                    imageVector = if (state.isPlaying) MetrolistIcons.Filled.Pause else MetrolistIcons.Filled.PlayArrow,
                    contentDescription = stringResource(if (state.isPlaying) Res.string.pause else Res.string.play),
                    modifier = Modifier.size(30.dp),
                )
            }
            IconButton(onClick = actions.onNext, modifier = Modifier.size(52.dp)) {
                Icon(
                    imageVector = MetrolistIcons.Filled.SkipNext,
                    contentDescription = stringResource(Res.string.next),
                    tint = Color.White,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        NatuneBottomUtilityDock(state, actions)
    }
}

@Composable
internal fun NatuneLooperPlayer(
    state: NatunePlayerRenderState,
    actions: NatunePlayerActions,
    artworkOverlay: @Composable (Modifier) -> Unit,
    artworkSwipeModifier: Modifier,
) {
    Column(
        modifier = Modifier.fillMaxSize().natuneInsets().padding(horizontal = 24.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NatuneStyleTopBar(state, actions, Color(0xFF9BE564))
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            NatuneArtworkCard(
                state = state,
                shape = RoundedCornerShape(10.dp),
                artworkSwipeModifier = artworkSwipeModifier.size(72.dp),
                modifier = Modifier.size(72.dp),
                overlay = artworkOverlay,
            )
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    text = state.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(Res.string.natune_cassette_loop_artist, state.artist),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = Color(0xFF9BE564),
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            repeat(16) { index ->
                val active = index / 16f <= state.progress
                Box(
                    Modifier
                        .weight(1f)
                        .height(if (index % 4 == 0) 22.dp else 12.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (active) Color(0xFF9BE564) else Color.White.copy(alpha = 0.14f)),
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        NatuneTransportRow(state, actions, tint = Color(0xFF9BE564), showShuffleRepeat = true)
        Spacer(Modifier.height(10.dp))
        NatuneUpNextHint(state, Color.White)
        Spacer(Modifier.weight(1f))
        NatuneBottomUtilityDock(state, actions)
    }
}

@Composable
internal fun NatuneFlamingoPlayer(
    state: NatunePlayerRenderState,
    actions: NatunePlayerActions,
    artworkOverlay: @Composable (Modifier) -> Unit,
    artworkSwipeModifier: Modifier,
) {
    Column(
        modifier = Modifier.fillMaxSize().natuneInsets().padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NatuneStyleTopBar(state, actions, Color.White.copy(alpha = 0.9f))
        Spacer(Modifier.height(14.dp))
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(36.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFFFF8FB1), Color(0xFFFFC3A0), state.dominantColor),
                        ),
                    ).padding(16.dp),
        ) {
            NatuneArtworkCard(
                state = state,
                shape = RoundedCornerShape(26.dp),
                artworkSwipeModifier = artworkSwipeModifier.fillMaxSize(),
                modifier = Modifier.fillMaxSize(),
                overlay = artworkOverlay,
            )
        }
        Spacer(Modifier.height(22.dp))
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White.copy(alpha = 0.12f))
                    .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            NatuneTitleBlock(
                state = state,
                actions = actions,
                titleColor = Color.White,
                subtitleColor = Color.White.copy(alpha = 0.7f),
                titleStyle = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.height(10.dp))
            NatuneSeekRow(
                state = state,
                actions = actions,
                activeColor = Color(0xFFFF8FB1),
                inactiveColor = Color.White.copy(alpha = 0.22f),
            )
            Spacer(Modifier.height(8.dp))
            NatuneTransportRow(state, actions, tint = Color(0xFFFF8FB1), showShuffleRepeat = true)
        }
        Spacer(Modifier.weight(1f))
        NatuneBottomUtilityDock(state, actions)
    }
}

/** Dispatches brand player styles. Returns false for styles handled elsewhere. */
@Composable
internal fun NatuneBrandStyleContent(
    style: String,
    state: NatunePlayerRenderState,
    actions: NatunePlayerActions,
    artworkOverlay: @Composable (Modifier) -> Unit,
    artworkSwipeModifier: Modifier,
): Boolean {
    when (style) {
        "V10" -> NatuneV10Player(state, actions, artworkOverlay, artworkSwipeModifier)
        "APPLE_MUSIC" -> NatuneAppleMusicPlayer(state, actions, artworkOverlay, artworkSwipeModifier)
        "BITCHORD" -> NatuneBitChordPlayer(state, actions, artworkOverlay, artworkSwipeModifier)
        "TIKTOK" -> NatuneTikTokPlayer(state, actions, artworkOverlay, artworkSwipeModifier)
        "SIMPMUSIC" -> NatuneSimpMusicPlayer(state, actions, artworkOverlay, artworkSwipeModifier)
        "SPATIALFLOW" -> NatuneSpatialFlowPlayer(state, actions, artworkOverlay, artworkSwipeModifier)
        "LOOPER" -> NatuneLooperPlayer(state, actions, artworkOverlay, artworkSwipeModifier)
        "FLAMINGO" -> NatuneFlamingoPlayer(state, actions, artworkOverlay, artworkSwipeModifier)
        else -> return false
    }
    return true
}
