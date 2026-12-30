/*
 * Natune (2026)
 * Ported from Natune Android UI player designs V1-V9 to KMP.
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.player

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.natune_cassette_stereo
import com.metrolist.shared.generated.resources.natune_next_up_format
import com.metrolist.shared.generated.resources.natune_up_next
import com.metrolist.shared.generated.resources.now_playing
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.settings.NatuneSliderStyle
import com.metrolist.shared.ui.icons.MetrolistIcons
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun NatuneStyleTopBar(
    state: NatunePlayerRenderState,
    actions: NatunePlayerActions,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(onClick = actions.onCollapse, modifier = Modifier.size(40.dp)) {
            Icon(
                imageVector = MetrolistIcons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(26.dp),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(Res.string.now_playing),
                style = MaterialTheme.typography.labelSmall,
                color = tint.copy(alpha = 0.6f),
            )
            state.queueTitle?.takeIf { it.isNotBlank() }?.let { title ->
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = tint.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        IconButton(onClick = actions.onShowMenu, modifier = Modifier.size(40.dp)) {
            Icon(
                imageVector = MetrolistIcons.Outlined.MoreVert,
                contentDescription = stringResource(Res.string.more_options),
                tint = tint,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
internal fun NatuneUpNextHint(
    state: NatunePlayerRenderState,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val next = state.nextSongTitle
    if (state.showNextUpHint && !next.isNullOrBlank()) {
        Column(modifier = modifier.fillMaxWidth()) {
            Text(
                text = stringResource(Res.string.natune_up_next),
                style = MaterialTheme.typography.labelSmall,
                color = tint.copy(alpha = 0.5f),
            )
            Text(
                text = stringResource(Res.string.natune_next_up_format, next),
                style = MaterialTheme.typography.bodySmall,
                color = tint.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun Modifier.natuneSafeInsets(): Modifier = windowInsetsPadding(WindowInsets.safeDrawing)

@Composable
internal fun NatuneV1Player(
    state: NatunePlayerRenderState,
    actions: NatunePlayerActions,
    artworkOverlay: @Composable (Modifier) -> Unit,
    artworkSwipeModifier: Modifier,
) {
    Column(
        modifier = Modifier.fillMaxSize().natuneSafeInsets().padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NatuneStyleTopBar(state, actions, Color.White.copy(alpha = 0.86f))
        Spacer(Modifier.height(18.dp))
        NatuneArtworkCard(
            state = state,
            shape = RoundedCornerShape(state.artworkCornerRadiusDp.dp),
            artworkSwipeModifier = artworkSwipeModifier.fillMaxWidth(),
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            overlay = artworkOverlay,
        )
        Spacer(Modifier.height(28.dp))
        NatuneTitleBlock(
            state = state,
            actions = actions,
            titleColor = Color.White,
            subtitleColor = Color.White.copy(alpha = 0.6f),
            titleStyle = MaterialTheme.typography.headlineSmall,
        )
        Spacer(Modifier.height(20.dp))
        NatuneSeekRow(
            state = state,
            actions = actions,
            activeColor = Color.White,
            inactiveColor = Color.White.copy(alpha = 0.24f),
        )
        Spacer(Modifier.height(16.dp))
        NatuneTransportRow(state, actions, tint = Color.White, showShuffleRepeat = true)
        Spacer(Modifier.height(6.dp))
        NatuneBottomUtilityDock(state, actions)
    }
}

@Composable
internal fun NatuneV2Player(
    state: NatunePlayerRenderState,
    actions: NatunePlayerActions,
    artworkOverlay: @Composable (Modifier) -> Unit,
    artworkSwipeModifier: Modifier,
) {
    Box(Modifier.fillMaxSize().natuneSafeInsets()) {
        Box(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp)) {
            NatuneArtworkCard(
                state = state,
                shape = RoundedCornerShape(28.dp),
                artworkSwipeModifier = artworkSwipeModifier.fillMaxSize(),
                modifier = Modifier.fillMaxSize(),
                overlay = artworkOverlay,
            )
            Box(
                modifier =
                    Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.30f),
                                0.45f to Color.Transparent,
                                0.72f to Color.Black.copy(alpha = 0.55f),
                                1f to Color.Black.copy(alpha = 0.92f),
                            ),
                            RoundedCornerShape(28.dp),
                        ),
            )
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 10.dp),
            ) {
                NatuneStyleTopBar(state, actions, Color.White.copy(alpha = 0.9f))
                Spacer(Modifier.weight(1f))
                NatuneTitleBlock(
                    state = state,
                    actions = actions,
                    titleColor = Color.White,
                    subtitleColor = Color.White.copy(alpha = 0.7f),
                    titleStyle = MaterialTheme.typography.headlineMedium,
                )
                Spacer(Modifier.height(12.dp))
                NatuneSeekRow(
                    state = state,
                    actions = actions,
                    activeColor = Color.White,
                    inactiveColor = Color.White.copy(alpha = 0.28f),
                )
                Spacer(Modifier.height(10.dp))
                NatuneTransportRow(state, actions, tint = Color.White, showShuffleRepeat = true)
                Spacer(Modifier.height(4.dp))
                NatuneBottomUtilityDock(state, actions)
            }
        }
    }
}

@Composable
internal fun NatuneV3Player(
    state: NatunePlayerRenderState,
    actions: NatunePlayerActions,
    artworkOverlay: @Composable (Modifier) -> Unit,
    artworkSwipeModifier: Modifier,
) {
    Column(
        modifier = Modifier.fillMaxSize().natuneSafeInsets().padding(horizontal = 28.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NatuneStyleTopBar(state, actions, Color.White.copy(alpha = 0.86f))
        Spacer(Modifier.height(24.dp))
        Text(
            text =
                state.album
                    .orEmpty()
                    .ifBlank { state.artist }
                    .uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.45f),
            letterSpacing = MaterialTheme.typography.labelMedium.letterSpacing * 1.8f,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = state.title,
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Light),
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(20.dp))
        NatuneArtworkCard(
            state = state,
            shape = RoundedCornerShape(4.dp),
            artworkSwipeModifier = artworkSwipeModifier.fillMaxWidth(),
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            overlay = artworkOverlay,
        )
        Spacer(Modifier.height(24.dp))
        NatuneSeekRow(
            state = state,
            actions = actions,
            activeColor = Color.White,
            inactiveColor = Color.White.copy(alpha = 0.22f),
        )
        Spacer(Modifier.height(10.dp))
        NatuneTransportRow(state, actions, tint = Color.White)
        Spacer(Modifier.height(6.dp))
        NatuneBottomUtilityDock(state, actions)
    }
}

@Composable
internal fun NatuneV4Player(
    state: NatunePlayerRenderState,
    actions: NatunePlayerActions,
    artworkOverlay: @Composable (Modifier) -> Unit,
    artworkSwipeModifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxSize().natuneSafeInsets().padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NatuneStyleTopBar(state, actions, scheme.onSurface.copy(alpha = 0.8f))
        Spacer(Modifier.height(14.dp))
        NatuneArtworkCard(
            state = state,
            shape = RoundedCornerShape(state.artworkCornerRadiusDp.dp),
            artworkSwipeModifier = artworkSwipeModifier.fillMaxWidth(),
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            overlay = artworkOverlay,
        )
        Spacer(Modifier.height(24.dp))
        NatuneTitleBlock(
            state = state,
            actions = actions,
            titleColor = scheme.onSurface,
            subtitleColor = scheme.onSurfaceVariant,
            titleStyle = MaterialTheme.typography.headlineSmall,
        )
        Spacer(Modifier.height(18.dp))
        NatuneSeekRow(
            state = state,
            actions = actions,
            activeColor = scheme.primary,
            inactiveColor = scheme.surfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        NatuneTransportRow(state, actions, tint = scheme.primary, showShuffleRepeat = true)
        Spacer(Modifier.height(6.dp))
        NatuneBottomUtilityDock(state, actions, useGlassPill = true)
    }
}

@Composable
internal fun NatuneV5Player(
    state: NatunePlayerRenderState,
    actions: NatunePlayerActions,
    artworkOverlay: @Composable (Modifier) -> Unit,
    artworkSwipeModifier: Modifier,
) {
    Column(
        modifier = Modifier.fillMaxSize().natuneSafeInsets().padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NatuneStyleTopBar(state, actions, Color.White.copy(alpha = 0.86f))
        Spacer(Modifier.weight(1f))
        NatuneArtworkCard(
            state = state,
            shape = CircleShape,
            artworkSwipeModifier = artworkSwipeModifier.size(286.dp),
            modifier = Modifier.size(286.dp),
            overlay = artworkOverlay,
            isVinyl = true,
        )
        Spacer(Modifier.weight(1f))
        NatuneTitleBlock(
            state = state,
            actions = actions,
            titleColor = Color.White,
            subtitleColor = Color.White.copy(alpha = 0.6f),
            titleStyle = MaterialTheme.typography.titleLarge,
            align = TextAlign.Center,
        )
        Spacer(Modifier.height(18.dp))
        NatuneSeekRow(
            state = state,
            actions = actions,
            activeColor = Color.White,
            inactiveColor = Color.White.copy(alpha = 0.22f),
            monospace = true,
            useRemaining = true,
        )
        Spacer(Modifier.height(10.dp))
        NatuneTransportRow(state, actions, tint = Color.White, showShuffleRepeat = true)
        Spacer(Modifier.height(8.dp))
        NatuneBottomUtilityDock(state, actions)
    }
}

@Composable
internal fun NatuneV6Player(
    state: NatunePlayerRenderState,
    actions: NatunePlayerActions,
    artworkOverlay: @Composable (Modifier) -> Unit,
    artworkSwipeModifier: Modifier,
) {
    Column(
        modifier = Modifier.fillMaxSize().natuneSafeInsets().padding(horizontal = 20.dp, vertical = 8.dp),
    ) {
        NatuneStyleTopBar(state, actions, Color.White.copy(alpha = 0.86f))
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            NatuneArtworkCard(
                state = state,
                shape = RoundedCornerShape(14.dp),
                artworkSwipeModifier = artworkSwipeModifier.size(84.dp),
                modifier = Modifier.size(84.dp),
                overlay = artworkOverlay,
            )
            Spacer(Modifier.size(16.dp))
            NatuneTitleBlock(
                state = state,
                actions = actions,
                titleColor = Color.White,
                subtitleColor = Color.White.copy(alpha = 0.6f),
                titleStyle = MaterialTheme.typography.titleMedium,
                maxLines = 2,
            )
        }
        Spacer(Modifier.height(20.dp))
        NatuneSeekRow(
            state = state,
            actions = actions,
            activeColor = Color.White,
            inactiveColor = Color.White.copy(alpha = 0.22f),
            monospace = true,
        )
        Spacer(Modifier.weight(1f))
        NatuneUpNextHint(state, Color.White, Modifier.padding(bottom = 8.dp))
        NatuneTransportRow(state, actions, tint = Color.White, showShuffleRepeat = true)
        Spacer(Modifier.height(8.dp))
        NatuneBottomUtilityDock(state, actions)
    }
}

@Composable
internal fun NatuneV7Player(
    state: NatunePlayerRenderState,
    actions: NatunePlayerActions,
    artworkOverlay: @Composable (Modifier) -> Unit,
    artworkSwipeModifier: Modifier,
) {
    Column(
        modifier = Modifier.fillMaxSize().natuneSafeInsets().padding(horizontal = 18.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NatuneStyleTopBar(state, actions, Color.White.copy(alpha = 0.9f))
        Spacer(Modifier.height(10.dp))
        NatuneArtworkCard(
            state = state,
            shape = RoundedCornerShape(32.dp),
            artworkSwipeModifier = artworkSwipeModifier.fillMaxWidth(),
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            overlay = artworkOverlay,
        )
        Spacer(Modifier.height(26.dp))
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            NatuneTitleBlock(
                state = state,
                actions = actions,
                titleColor = Color.White,
                subtitleColor = Color.White.copy(alpha = 0.65f),
                titleStyle = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.height(12.dp))
            NatuneSeekRow(
                state = state,
                actions = actions,
                activeColor = Color.White,
                inactiveColor = Color.White.copy(alpha = 0.20f),
            )
            Spacer(Modifier.height(10.dp))
            NatuneTransportRow(state, actions, tint = Color.White, showShuffleRepeat = true)
        }
        Spacer(Modifier.height(10.dp))
        NatuneBottomUtilityDock(state, actions, useGlassPill = true)
    }
}

@Composable
internal fun NatuneV8Player(
    state: NatunePlayerRenderState,
    actions: NatunePlayerActions,
    artworkOverlay: @Composable (Modifier) -> Unit,
    artworkSwipeModifier: Modifier,
) {
    Column(
        modifier = Modifier.fillMaxSize().natuneSafeInsets().padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NatuneStyleTopBar(state, actions, Color.White.copy(alpha = 0.86f))
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            NatuneArtworkCard(
                state = state,
                shape = RoundedCornerShape(12.dp),
                artworkSwipeModifier = artworkSwipeModifier.size(64.dp),
                modifier = Modifier.size(64.dp),
                overlay = artworkOverlay,
            )
            Spacer(Modifier.size(14.dp))
            NatuneTitleBlock(
                state = state,
                actions = actions,
                titleColor = Color.White,
                subtitleColor = Color.White.copy(alpha = 0.6f),
                titleStyle = MaterialTheme.typography.titleMedium,
            )
        }
        Spacer(Modifier.weight(1f))
        Text(
            text = state.currentLyricLine ?: stringResource(Res.string.lyrics),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (state.currentLyricLine != null) Color.White else Color.White.copy(alpha = 0.4f),
            textAlign = TextAlign.Center,
            maxLines = 6,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.weight(1f))
        NatuneSeekRow(
            state = state,
            actions = actions,
            activeColor = Color.White,
            inactiveColor = Color.White.copy(alpha = 0.2f),
        )
        Spacer(Modifier.height(12.dp))
        NatuneTransportRow(state, actions, tint = Color.White)
        Spacer(Modifier.height(10.dp))
        NatuneBottomUtilityDock(state, actions)
    }
}

@Composable
internal fun NatuneV9Player(
    state: NatunePlayerRenderState,
    actions: NatunePlayerActions,
    artworkOverlay: @Composable (Modifier) -> Unit,
    artworkSwipeModifier: Modifier,
) {
    val reduced = false
    val reels =
        if (state.isPlaying && !reduced) {
            val transition = rememberInfiniteTransition(label = "cassetteReels")
            val angle by transition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(tween(4_000, easing = LinearEasing), RepeatMode.Restart),
                label = "cassetteAngle",
            )
            angle
        } else {
            0f
        }
    Column(
        modifier = Modifier.fillMaxSize().natuneSafeInsets().padding(horizontal = 22.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NatuneStyleTopBar(state, actions, Color.White.copy(alpha = 0.86f))
        Spacer(Modifier.height(16.dp))
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.45f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF23201B)),
        ) {
            Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(78.dp).graphicsLayer { rotationZ = reels },
                    ) {
                        NatuneArtworkCard(
                            state = state,
                            shape = CircleShape,
                            artworkSwipeModifier = Modifier,
                            modifier = Modifier.size(78.dp),
                            overlay = artworkOverlay,
                        )
                    }
                    Text(
                        text = "▸ ▸ ▸",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White.copy(alpha = 0.35f),
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(78.dp).graphicsLayer { rotationZ = -reels },
                    ) {
                        Box(Modifier.size(78.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)))
                    }
                }
                Spacer(Modifier.height(14.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.18f)),
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = stringResource(Res.string.natune_cassette_stereo),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = Color.White.copy(alpha = 0.35f),
                    )
                }
            }
        }
        Spacer(Modifier.height(26.dp))
        NatuneSeekRow(
            state = state,
            actions = actions,
            activeColor = Color(0xFFF4C57A),
            inactiveColor = Color.White.copy(alpha = 0.2f),
            monospace = true,
            useRemaining = true,
        )
        Spacer(Modifier.height(12.dp))
        NatuneTransportRow(state, actions, tint = Color(0xFFF4C57A), showShuffleRepeat = true)
        Spacer(Modifier.weight(1f))
        NatuneBottomUtilityDock(state, actions)
    }
}

/**
 * Dispatches the Natune portrait player styles that live in this file.
 * Returns false when the style is handled elsewhere (brand or Metrolist native).
 */
@Composable
internal fun NatuneBasicStyleContent(
    style: String,
    state: NatunePlayerRenderState,
    actions: NatunePlayerActions,
    artworkOverlay: @Composable (Modifier) -> Unit,
    artworkSwipeModifier: Modifier,
): Boolean {
    when (style) {
        "V1" -> NatuneV1Player(state, actions, artworkOverlay, artworkSwipeModifier)
        "V2" -> NatuneV2Player(state, actions, artworkOverlay, artworkSwipeModifier)
        "V3" -> NatuneV3Player(state, actions, artworkOverlay, artworkSwipeModifier)
        "V4" -> NatuneV4Player(state, actions, artworkOverlay, artworkSwipeModifier)
        "V5" -> NatuneV5Player(state, actions, artworkOverlay, artworkSwipeModifier)
        "V6" -> NatuneV6Player(state, actions, artworkOverlay, artworkSwipeModifier)
        "V7" -> NatuneV7Player(state, actions, artworkOverlay, artworkSwipeModifier)
        "V8" -> NatuneV8Player(state, actions, artworkOverlay, artworkSwipeModifier)
        "V9" -> NatuneV9Player(state, actions, artworkOverlay, artworkSwipeModifier)
        else -> return false
    }
    return true
}

internal fun NatuneSliderStyle.supportsWavy(): Boolean = this == NatuneSliderStyle.SPATIALFLOW || this == NatuneSliderStyle.SQUIGGLY
