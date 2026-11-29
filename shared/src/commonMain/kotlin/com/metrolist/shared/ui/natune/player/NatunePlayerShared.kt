/*
 * Natune (2026)
 * Ported from Natune Android UI (V1-V10, AppleMusic, BitChord, TikTok, SimpMusic, SpatialFlow, Looper, Flamingo) to KMP.
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.player

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.add_to_favorites
import com.metrolist.shared.generated.resources.cast
import com.metrolist.shared.generated.resources.collapse
import com.metrolist.shared.generated.resources.live
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.natune_aod_mode
import com.metrolist.shared.generated.resources.natune_next_up_format
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.now_playing
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.previous
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.generated.resources.remove_from_favorites
import com.metrolist.shared.generated.resources.repeat
import com.metrolist.shared.generated.resources.share
import com.metrolist.shared.generated.resources.shuffle
import com.metrolist.shared.generated.resources.sleep_timer
import com.metrolist.shared.settings.NatunePlayerDesignStyle
import com.metrolist.shared.settings.NatuneSliderStyle
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.natune.glass.LiquidGlassRole
import com.metrolist.shared.ui.natune.glass.LocalLiquidGlassBackdrop
import com.metrolist.shared.ui.natune.glass.liquidGlassMaterial
import com.metrolist.shared.ui.theme.rememberReducedMotion
import org.jetbrains.compose.resources.stringResource

@Immutable
data class NatunePlayerRenderState(
    val songId: String,
    val title: String,
    val artist: String,
    val album: String?,
    val artworkUrl: String?,
    val queueTitle: String?,
    val nextSongTitle: String?,
    val currentLyricLine: String?,
    val dominantColor: Color,
    val isPlaying: Boolean,
    val isLoading: Boolean,
    val isLive: Boolean,
    val isLiked: Boolean,
    val isShuffleOn: Boolean,
    val repeatMode: Int,
    val isLyricsVisible: Boolean,
    val isCasting: Boolean,
    val supportsCasting: Boolean,
    val sleepTimerActive: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val progress: Float,
    val sliderStyle: NatuneSliderStyle,
    val artworkCornerRadiusDp: Float,
    val showLyricsButton: Boolean,
    val showNextUpHint: Boolean,
    val vinylSpinEnabled: Boolean,
)

@Immutable
data class NatunePlayerActions(
    val onCollapse: () -> Unit,
    val onTogglePlayPause: () -> Unit,
    val onPrevious: () -> Unit,
    val onNext: () -> Unit,
    val onSeekFraction: (Float) -> Unit,
    val onSeekFinished: (Float) -> Unit,
    val onToggleLike: () -> Unit,
    val onToggleShuffle: () -> Unit,
    val onToggleRepeat: () -> Unit,
    val onToggleLyrics: () -> Unit,
    val onOpenQueue: () -> Unit,
    val onShowMenu: () -> Unit,
    val onShowSleepTimer: () -> Unit,
    val onShare: () -> Unit,
    val onOpenCast: () -> Unit,
    val onEnterAod: () -> Unit,
    val onArtistClick: () -> Unit,
    val onAlbumClick: () -> Unit,
)

@Composable
internal fun NatuneArtworkCard(
    state: NatunePlayerRenderState,
    shape: Shape,
    modifier: Modifier = Modifier,
    artworkSwipeModifier: Modifier = Modifier,
    overlay: @Composable (Modifier) -> Unit = {},
    isVinyl: Boolean = false,
) {
    val reducedMotion = rememberReducedMotion()
    val rotation =
        if (isVinyl && state.vinylSpinEnabled && state.isPlaying && !reducedMotion) {
            val inf = rememberInfiniteTransition(label = "natuneVinyl")
            inf
                .animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(tween(18_000, easing = LinearEasing), RepeatMode.Restart),
                    label = "natuneVinylDeg",
                ).value
        } else {
            0f
        }

    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .then(artworkSwipeModifier)
                .graphicsLayer { rotationZ = rotation }
                .shadow(20.dp, shape, ambientColor = state.dominantColor.copy(alpha = 0.4f), spotColor = Color.Black.copy(alpha = 0.55f))
                .clip(shape)
                .background(Color.White.copy(alpha = 0.08f)),
    ) {
        if (!state.artworkUrl.isNullOrBlank()) {
            AsyncImage(
                url = state.artworkUrl,
                contentDescription = state.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        overlay(Modifier.fillMaxSize())
        if (isVinyl) {
            Box(
                modifier =
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF121214))
                        .padding(14.dp),
            ) {
                Box(modifier = Modifier.fillMaxSize().clip(CircleShape).background(Color.White.copy(alpha = 0.78f)))
            }
        }
    }
}

@Composable
internal fun NatuneTimeRow(
    state: NatunePlayerRenderState,
    monospace: Boolean = false,
    useRemaining: Boolean = false,
    color: Color = Color.White.copy(alpha = 0.68f),
) {
    val family = if (monospace) FontFamily.Monospace else null
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = if (state.isLive) stringResource(Res.string.live) else formatNatuneTime(state.positionMs),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = family),
            color = color,
        )
        Text(
            text =
                when {
                    state.isLive -> stringResource(Res.string.live)
                    useRemaining -> formatNatuneRemaining(state.positionMs, state.durationMs)
                    else -> formatNatuneTime(state.durationMs)
                },
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = family),
            color = color,
        )
    }
}

@Composable
internal fun NatuneBottomUtilityDock(
    state: NatunePlayerRenderState,
    actions: NatunePlayerActions,
    useGlassPill: Boolean = false,
) {
    val backdrop = LocalLiquidGlassBackdrop.current
    val pillModifier =
        if (useGlassPill) {
            Modifier
                .fillMaxWidth()
                .liquidGlassMaterial(
                    backdrop = backdrop,
                    shape = RoundedCornerShape(26.dp),
                    role = LiquidGlassRole.NavigationBar,
                    fallbackColor = Color.White.copy(alpha = 0.12f),
                ).padding(horizontal = 12.dp, vertical = 4.dp)
        } else {
            Modifier.fillMaxWidth()
        }

    Row(
        modifier = pillModifier,
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (state.showLyricsButton) {
            NatuneDockIcon(
                icon = if (state.isLyricsVisible) MetrolistIcons.Filled.Lyrics else MetrolistIcons.Outlined.Lyrics,
                contentDescription = stringResource(Res.string.lyrics),
                active = state.isLyricsVisible,
                onClick = actions.onToggleLyrics,
            )
        }
        if (state.supportsCasting) {
            NatuneDockIcon(
                icon = if (state.isCasting) MetrolistIcons.Filled.Cast else MetrolistIcons.Outlined.Cast,
                contentDescription = stringResource(Res.string.cast),
                active = state.isCasting,
                onClick = actions.onOpenCast,
            )
        }
        NatuneDockIcon(
            icon = if (state.sleepTimerActive) MetrolistIcons.Filled.Bedtime else MetrolistIcons.Outlined.Bedtime,
            contentDescription = stringResource(Res.string.sleep_timer),
            active = state.sleepTimerActive,
            onClick = actions.onShowSleepTimer,
        )
        NatuneDockIcon(
            icon = MetrolistIcons.Outlined.DarkMode,
            contentDescription = stringResource(Res.string.natune_aod_mode),
            active = false,
            onClick = actions.onEnterAod,
        )
        NatuneDockIcon(
            icon = MetrolistIcons.AutoMirrored.Filled.QueueMusic,
            contentDescription = stringResource(Res.string.queue),
            active = false,
            onClick = actions.onOpenQueue,
        )
    }
}

@Composable
private fun NatuneDockIcon(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick, modifier = Modifier.size(44.dp)) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) Color.White else Color.White.copy(alpha = 0.68f),
            modifier = Modifier.size(22.dp),
        )
    }
}
