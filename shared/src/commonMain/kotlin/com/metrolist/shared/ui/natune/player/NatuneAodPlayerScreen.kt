/*
 * Natune (2026)
 * Ported from Natune Android UI (AodPlayerScreen) to KMP.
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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.close
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.previous
import com.metrolist.shared.settings.NatuneSliderStyle
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.theme.rememberReducedMotion
import org.jetbrains.compose.resources.stringResource

/**
 * Pure-KMP Always-On Display (AOD) player surface.
 * Uses OLED-friendly pure black with a subtle artwork ambient halo and gentle anti-burn-in drift.
 */
@Composable
fun NatuneAodPlayerScreen(
    title: String,
    artist: String,
    artworkUrl: String?,
    accentColor: Color,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    currentLyricLine: String?,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onExitAod: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = rememberReducedMotion()
    // Subtle slow pixel drift for OLED burn-in protection.
    val driftOffsetY =
        if (!reducedMotion) {
            val transition = rememberInfiniteTransition(label = "aodBurnInDrift")
            transition
                .animateFloat(
                    initialValue = -6f,
                    targetValue = 6f,
                    animationSpec =
                        infiniteRepeatable(
                            animation = tween(durationMillis = 45_000, easing = LinearEasing),
                            repeatMode = RepeatMode.Reverse,
                        ),
                    label = "aodDriftY",
                ).value
        } else {
            0f
        }

    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(onExitAod) {
                    detectTapGestures(onDoubleTap = { onExitAod() })
                },
    ) {
        // Subtle ambient halo behind the artwork without raising OLED black floor globally.
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors =
                                listOf(
                                    accentColor.copy(alpha = 0.14f),
                                    Color.Transparent,
                                ),
                        ),
                    ),
        )

        IconButton(
            onClick = onExitAod,
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(16.dp),
        ) {
            Icon(
                imageVector = MetrolistIcons.Outlined.Close,
                contentDescription = stringResource(Res.string.close),
                tint = Color.White.copy(alpha = 0.58f),
            )
        }

        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 32.dp, vertical = 48.dp)
                    .graphicsLayer { translationY = driftOffsetY },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (!artworkUrl.isNullOrBlank()) {
                AsyncImage(
                    url = artworkUrl,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier =
                        Modifier
                            .size(164.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .graphicsLayer { alpha = 0.88f },
                )
                Spacer(modifier = Modifier.height(28.dp))
            }

            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White.copy(alpha = 0.90f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )

            if (artist.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = artist,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.56f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }

            if (!currentLyricLine.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(22.dp))
                Text(
                    text = currentLyricLine,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = accentColor.copy(alpha = 0.86f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(0.92f),
                )
            }

            Spacer(modifier = Modifier.height(30.dp))

            NatunePlayerSeekBar(
                style = NatuneSliderStyle.BITCHORD,
                progress = progress,
                isPlaying = isPlaying,
                enabled = durationMs > 0L,
                activeColor = Color.White.copy(alpha = 0.72f),
                inactiveColor = Color.White.copy(alpha = 0.16f),
                onSeekFraction = {},
                onSeekFinished = onSeekFraction,
                modifier = Modifier.fillMaxWidth(0.86f),
            )

            Row(
                modifier = Modifier.fillMaxWidth(0.86f).padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatNatuneTime(positionMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.42f),
                )
                Text(
                    text = formatNatuneRemaining(positionMs, durationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.42f),
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(28.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onPrevious, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = MetrolistIcons.Rounded.SkipPrevious,
                        contentDescription = stringResource(Res.string.previous),
                        tint = Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(30.dp),
                    )
                }

                FilledTonalIconButton(
                    onClick = onTogglePlayPause,
                    shape = CircleShape,
                    colors =
                        IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = Color.White.copy(alpha = 0.14f),
                            contentColor = Color.White.copy(alpha = 0.92f),
                        ),
                    modifier = Modifier.size(62.dp),
                ) {
                    Icon(
                        imageVector = if (isPlaying) MetrolistIcons.Filled.Pause else MetrolistIcons.Filled.PlayArrow,
                        contentDescription = stringResource(if (isPlaying) Res.string.pause else Res.string.play),
                        modifier = Modifier.size(32.dp),
                    )
                }

                IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = MetrolistIcons.Filled.SkipNext,
                        contentDescription = stringResource(Res.string.next),
                        tint = Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
        }
    }
}
