/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * Ported from Flamingo (yos.music.player) ui/widgets/effects/YosFloatingLightView.kt — GPLv3,
 * https://github.com/shouryadixitisverycool/Flamingo
 *
 * The colour behind the artwork: the cover, heavily blurred and darkened. With the background
 * effect (moving blur) enabled the backdrop drifts with the shared floating-blur walk, rendered
 * from an oversized footprint so the screen edges are always covered; when leaving the lyrics page
 * an identical copy is laid over it with a dark overlay fading to alpha 0.618.
 * Kotlin Multiplatform port for Natune.
 */

package com.metrolist.shared.ui.natune.player.flamingo

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.metrolist.shared.ui.components.BlurredArtworkBackground
import com.metrolist.shared.ui.natune.kit.blurBackdropFootprint
import com.metrolist.shared.ui.natune.kit.movingBlurWanderMaxDriftDp
import com.metrolist.shared.ui.natune.kit.rememberBlurWanderDrift

object FlamingoPage {
    const val ALBUM = "Album"
    const val PLAYING_LIST = "PlayingList"
    const val LYRIC = "Lyric"
}

private const val FLAMINGO_MOVING_BLUR_SCALE = 1.35f

/** Flamingo's stack blur reduces the cover to a few dozen pixels; this is the same softness at screen scale. */
private val FlamingoFloatingLightBlur = 120.dp

/** The two dark fills Flamingo lays over the saturated cover before blurring it. */
private const val FLAMINGO_FLOATING_LIGHT_SCRIM = 0.42f

@Composable
fun FlamingoFloatingLight(
    modifier: Modifier,
    albumUrl: () -> String?,
    isPlaying: () -> Boolean,
    nowPage: () -> String,
    backgroundEffect: Boolean,
) {
    val url = albumUrl()
    val blurPx = with(LocalDensity.current) { FlamingoFloatingLightBlur.toPx() }
    val lossEffect by remember { derivedStateOf { nowPage() != FlamingoPage.LYRIC } }

    if (url == null) {
        Box(modifier = modifier.background(Color.Black))
        return
    }

    Box(modifier = modifier.background(Color.Black)) {
        if (backgroundEffect) {
            FlamingoMovingBlurImage(url = url, blurRadiusPx = blurPx, isPlaying = isPlaying, modifier = Modifier.fillMaxSize())
        } else {
            BlurredArtworkBackground(
                url = url,
                blurRadiusPx = blurPx,
                scrimAlpha = FLAMINGO_FLOATING_LIGHT_SCRIM,
                modifier = Modifier.fillMaxSize(),
            )
        }

        val alpha by animateFloatAsState(
            targetValue = if (lossEffect) 0.618f else 0f,
            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
            label = "flamingoFloatingLightLoss",
        )
        if (alpha > 0f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { this.alpha = alpha }
                    .background(Color(0x33000000)),
            )
        }
    }
}

@Composable
private fun FlamingoMovingBlurImage(
    url: String,
    blurRadiusPx: Float,
    isPlaying: () -> Boolean,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize().clipToBounds()) {
        val wanderMaxDrift = movingBlurWanderMaxDriftDp(maxWidth, maxHeight)
        val blurWander = rememberBlurWanderDrift(active = isPlaying(), maxDriftDp = wanderMaxDrift)
        val driftFootprint =
            remember(maxWidth, maxHeight) {
                blurBackdropFootprint(
                    width = maxWidth,
                    height = maxHeight,
                    restScale = FLAMINGO_MOVING_BLUR_SCALE,
                    driftScale = FLAMINGO_MOVING_BLUR_SCALE,
                    maxDriftDp = wanderMaxDrift,
                )
            }
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            BlurredArtworkBackground(
                url = url,
                blurRadiusPx = blurRadiusPx,
                scrimAlpha = FLAMINGO_FLOATING_LIGHT_SCRIM,
                modifier =
                    Modifier
                        .requiredSize(driftFootprint)
                        .graphicsLayer {
                            scaleX = FLAMINGO_MOVING_BLUR_SCALE
                            scaleY = FLAMINGO_MOVING_BLUR_SCALE
                            translationX =
                                blurWander.xDp.floatValue.dp
                                    .toPx()
                            translationY =
                                blurWander.yDp.floatValue.dp
                                    .toPx()
                            rotationZ = blurWander.rotationDeg.floatValue
                        },
            )
        }
    }
}
