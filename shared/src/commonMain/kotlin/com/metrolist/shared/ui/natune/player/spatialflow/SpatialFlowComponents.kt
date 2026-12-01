/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * SpatialFlow player style — components: the faded marquee, the artwork-derived surface colour,
 * the blurred backdrop, the split like/dislike chip, the pill chips and the wavy seek bar with its
 * labels. Ported from SpatialFlow (github.com/MythicalSHUB/SpatialFlow, GPL-3.0).
 * Kotlin Multiplatform port for Natune.
 */

package com.metrolist.shared.ui.natune.player.spatialflow

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_like
import com.metrolist.shared.generated.resources.natune_spatialflow_ic_outline_thumbdown
import com.metrolist.shared.generated.resources.natune_spatialflow_ic_outline_thumbup
import com.metrolist.shared.generated.resources.natune_spatialflow_ic_thumbdown
import com.metrolist.shared.generated.resources.natune_spatialflow_ic_thumbup
import com.metrolist.shared.generated.resources.spatialflow_dislike
import com.metrolist.shared.ui.components.BlurredArtworkBackground
import com.metrolist.shared.ui.natune.kit.CodecBadge
import com.metrolist.shared.ui.natune.kit.StreamQuality
import com.metrolist.shared.ui.natune.kit.hslToColor
import com.metrolist.shared.ui.natune.kit.toHsl
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

fun Modifier.basicMarqueeWithFadedEdges(edgeWidth: Dp = 12.dp): Modifier =
    this
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithCache {
            val edgeWidthPx = edgeWidth.toPx()
            val leftBrush = Brush.horizontalGradient(colors = listOf(Color.Transparent, Color.Black), startX = 0f, endX = edgeWidthPx)
            val rightBrush =
                Brush.horizontalGradient(
                    colors = listOf(Color.Black, Color.Transparent),
                    startX = size.width - edgeWidthPx,
                    endX = size.width,
                )
            onDrawWithContent {
                drawContent()
                drawRect(brush = leftBrush, blendMode = BlendMode.DstIn)
                drawRect(brush = rightBrush, blendMode = BlendMode.DstIn)
            }
        }.basicMarquee()
        .padding(horizontal = edgeWidth)

internal fun formatDuration(ms: Long): String {
    val totalSeconds = ms.coerceAtLeast(0L) / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
}

/** The artwork colour at a fixed lightness and clamped saturation; greys stay grey. */
internal fun deriveArtworkSurfaceColor(
    sourceColor: Color,
    isDark: Boolean,
    darkLightness: Float,
    lightLightness: Float,
    darkSaturationRange: ClosedFloatingPointRange<Float>,
    lightSaturationRange: ClosedFloatingPointRange<Float>,
    monochromeSaturationThreshold: Float = 0.06f,
): Color {
    val hsl = sourceColor.toHsl()
    val isMonochrome = hsl[1] < monochromeSaturationThreshold
    hsl[2] = if (isDark) darkLightness else lightLightness
    hsl[1] =
        when {
            isMonochrome -> 0f
            isDark -> hsl[1].coerceIn(darkSaturationRange.start, darkSaturationRange.endInclusive)
            else -> hsl[1].coerceIn(lightSaturationRange.start, lightSaturationRange.endInclusive)
        }
    return hslToColor(hsl)
}

@Composable
internal fun SpatialFlowBlurredBackdrop(
    artUrl: String?,
    // When the canvas owns the player, the canvas scrim replaces this backdrop's own gradient.
    withScrim: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val blurPx = with(LocalDensity.current) { 72.dp.toPx() }
    Box(modifier = modifier) {
        if (artUrl != null) {
            BlurredArtworkBackground(url = artUrl, blurRadiusPx = blurPx, modifier = Modifier.fillMaxSize())
        }
        if (withScrim) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.18f),
                                0.55f to Color.Black.copy(alpha = 0.32f),
                                1f to Color.Black.copy(alpha = 0.60f),
                            ),
                        ),
            )
        }
    }
}

@Composable
internal fun SplitLikeDislikeChip(
    isLiked: Boolean,
    isDisliked: Boolean,
    onLikeClick: () -> Unit,
    onDislikeClick: () -> Unit,
    contentColor: Color,
    accentColor: Color,
    isDark: Boolean,
) {
    val backgroundColor = contentColor.copy(alpha = if (isDark) 0.08f else 0.06f)
    val likeLabel = stringResource(Res.string.action_like)
    Row(
        modifier = Modifier.height(36.dp).clip(CircleShape).background(backgroundColor),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp))
                    .clickable(onClick = onLikeClick)
                    .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                painter =
                    painterResource(
                        if (isLiked) Res.drawable.natune_spatialflow_ic_thumbup else Res.drawable.natune_spatialflow_ic_outline_thumbup,
                    ),
                contentDescription = likeLabel,
                tint = if (isLiked) accentColor else contentColor.copy(alpha = 0.8f),
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = likeLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = if (isLiked) accentColor else contentColor.copy(alpha = 0.8f),
            )
        }
        Spacer(modifier = Modifier.width(1.dp).fillMaxHeight(0.5f).background(contentColor.copy(alpha = 0.15f)))
        Box(
            modifier =
                Modifier
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp))
                    .clickable(onClick = onDislikeClick)
                    .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter =
                    painterResource(
                        if (isDisliked) {
                            Res.drawable.natune_spatialflow_ic_thumbdown
                        } else {
                            Res.drawable.natune_spatialflow_ic_outline_thumbdown
                        },
                    ),
                contentDescription = stringResource(Res.string.spatialflow_dislike),
                tint = if (isDisliked) accentColor else contentColor.copy(alpha = 0.8f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
internal fun PillChip(
    icon: DrawableResource,
    label: String,
    onClick: () -> Unit,
    contentColor: Color,
    accentColor: Color,
    isDark: Boolean,
    isSelected: Boolean = false,
    progress: Float? = null,
    modifier: Modifier = Modifier,
) {
    val backgroundColor =
        if (isSelected) accentColor.copy(alpha = if (isDark) 0.25f else 0.18f) else contentColor.copy(alpha = if (isDark) 0.08f else 0.06f)
    // Only the background reacts to selection; the icon and label tint stay constant.
    val tintColor = contentColor.copy(alpha = 0.8f)
    val progressColor = accentColor.copy(alpha = if (isDark) 0.35f else 0.25f)
    val animatedFill by animateFloatAsState(
        targetValue = progress ?: 0f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 150f),
        label = "DownloadChipProgress",
    )
    Box(
        modifier =
            modifier
                .height(36.dp)
                .clip(CircleShape)
                .background(backgroundColor)
                .drawBehind {
                    if (progress != null &&
                        progress > 0f
                    ) {
                        drawRect(color = progressColor, size = size.copy(width = size.width * animatedFill))
                    }
                }.clickable(onClick = onClick),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(painter = painterResource(icon), contentDescription = label, tint = tintColor, modifier = Modifier.size(18.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = tintColor,
            )
        }
    }
}

@Composable
internal fun WavySliderWithLabels(
    currentPositionProvider: () -> Long,
    duration: Long,
    isPlaying: Boolean,
    onSeekTo: (Long) -> Unit,
    dynamicAccentColor: Color,
    contentColor: Color,
    contentSecondary: Color,
    isDark: Boolean,
    quality: StreamQuality? = null,
    onQualityClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var isScrubbing by remember { mutableStateOf(false) }
    var sliderScrubPos by remember { mutableFloatStateOf(0f) }
    val currentPosition = currentPositionProvider()
    val safeDur = if (duration > 0) duration.toFloat() else 1f
    val displayPos = if (isScrubbing) (sliderScrubPos * safeDur).toLong() else currentPosition
    val progressRatio = (currentPosition.toFloat() / safeDur).coerceIn(0f, 1f)

    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        WavyMusicSlider(
            value = if (isScrubbing) sliderScrubPos else progressRatio,
            onValueChange = {
                isScrubbing = true
                sliderScrubPos = it
            },
            onValueChangeFinished = {
                isScrubbing = false
                onSeekTo((sliderScrubPos * safeDur).toLong())
            },
            activeTrackColor = dynamicAccentColor,
            inactiveTrackColor = contentColor.copy(alpha = if (isDark) 0.08f else 0.06f),
            thumbColor = contentColor,
            isPlaying = isPlaying,
            trackHeight = 4.dp,
            thumbRadius = 6.dp,
            waveAmplitudeWhenPlaying = 6.dp,
            waveLength = 48.dp,
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = formatDuration(displayPos), style = MaterialTheme.typography.labelSmall, color = contentSecondary)
            if (quality != null) CodecBadge(quality = quality, contentColor = contentColor, onClick = onQualityClick)
            Text(text = formatDuration(duration), style = MaterialTheme.typography.labelSmall, color = contentSecondary)
        }
    }
}
