/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * SpatialFlow player style — the full-screen lyrics overlay, a port of SpatialFlow's
 * FullScreenLyricsOverlay and its circular-reveal clip (github.com/MythicalSHUB/SpatialFlow,
 * GPL-3.0): the overlay grows from the Lyrics chip, carries the centred "LYRICS • Synced Lyrics"
 * header with the song title, and draws the lyrics with the app's own lyrics view over a moving blur.
 * Kotlin Multiplatform port for Natune.
 */

package com.metrolist.shared.ui.natune.player.spatialflow

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.bitchord_close_lyrics
import com.metrolist.shared.generated.resources.lyrics_menu
import com.metrolist.shared.generated.resources.natune_close
import com.metrolist.shared.generated.resources.natune_more_vert
import com.metrolist.shared.generated.resources.spatialflow_lyrics_header
import com.metrolist.shared.generated.resources.spatialflow_synced_lyrics_suffix
import com.metrolist.shared.ui.components.BlurredArtworkBackground
import com.metrolist.shared.ui.natune.kit.LocalAnimationsDisabled
import com.metrolist.shared.ui.natune.kit.NatuneLyricsPane
import com.metrolist.shared.ui.natune.kit.NatunePlayerScope
import com.metrolist.shared.ui.natune.kit.blurBackdropFootprint
import com.metrolist.shared.ui.natune.kit.movingBlurWanderMaxDriftDp
import com.metrolist.shared.ui.natune.kit.rememberBlurWanderDrift
import com.metrolist.shared.ui.player.LocalPlayerBackgroundAnimating
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.hypot

/** Apple Music's canvas scrim colours, shared with the lyrics overlay's moving-blur backdrop. */
internal val SfCanvasScrimBrush =
    Brush.verticalGradient(
        0f to Color.Black.copy(alpha = 0.25f),
        0.5f to Color.Black.copy(alpha = 0.40f),
        1f to Color.Black.copy(alpha = 0.65f),
    )

/** Clips the content to a circle growing from [centerProvider] (or the upper middle) with [progressProvider]. */
private fun Modifier.circularRevealFrom(
    progressProvider: () -> Float,
    centerProvider: () -> Offset?,
): Modifier =
    this.drawWithCache {
        val revealPath = Path()
        onDrawWithContent {
            val progress = progressProvider()
            if (progress >= 1f) {
                drawContent()
                return@onDrawWithContent
            }
            if (progress <= 0f) return@onDrawWithContent
            val center = centerProvider() ?: Offset(size.width / 2f, size.height / 3f)
            val maxRadius =
                maxOf(
                    hypot(center.x, center.y),
                    hypot(size.width - center.x, center.y),
                    hypot(center.x, size.height - center.y),
                    hypot(size.width - center.x, size.height - center.y),
                )
            val radius = maxRadius * progress
            revealPath.reset()
            revealPath.addOval(Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius))
            clipPath(revealPath, ClipOp.Intersect) { this@onDrawWithContent.drawContent() }
        }
    }

@Composable
internal fun SpatialFlowLyricsOverlay(
    scope: NatunePlayerScope,
    contentReady: Boolean,
    backgroundBrush: Brush,
    artUrl: String?,
    revealProgressProvider: () -> Float,
    revealCenterProvider: () -> Offset?,
    contentColor: Color,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasSyncedLyrics = scope.lyrics.any { it.time > 0L }
    Box(
        modifier =
            modifier
                .circularRevealFrom(progressProvider = revealProgressProvider, centerProvider = revealCenterProvider)
                .background(backgroundBrush)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}),
    ) {
        SpatialFlowLyricsMovingBlur(artUrl = artUrl, modifier = Modifier.matchParentSize())

        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = scope.actions.showLyricsMenu) {
                    Icon(
                        painter = painterResource(Res.drawable.natune_more_vert),
                        contentDescription = stringResource(Res.string.lyrics_menu),
                        tint = contentColor.copy(alpha = 0.8f),
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.basicMarqueeWithFadedEdges(edgeWidth = 8.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.spatialflow_lyrics_header),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = contentColor.copy(alpha = 0.5f),
                            letterSpacing = 1.sp,
                        )
                        AnimatedVisibility(
                            visible = hasSyncedLyrics,
                            enter =
                                fadeIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)) +
                                    slideInHorizontally(initialOffsetX = { it / 2 }),
                            exit = fadeOut() + slideOutHorizontally(),
                        ) {
                            Text(
                                text = stringResource(Res.string.spatialflow_synced_lyrics_suffix),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = contentColor.copy(alpha = 0.4f),
                                letterSpacing = 1.sp,
                            )
                        }
                    }
                    Text(
                        text = scope.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                        maxLines = 1,
                        modifier = Modifier.basicMarqueeWithFadedEdges(edgeWidth = 8.dp),
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        painter = painterResource(Res.drawable.natune_close),
                        contentDescription = stringResource(Res.string.bitchord_close_lyrics),
                        tint = contentColor.copy(alpha = 0.8f),
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                // The lyrics compose once the reveal has nearly finished, so their first frame does not
                // land in the middle of the circular clip.
                if (contentReady) NatuneLyricsPane(scope = scope, modifier = Modifier.fillMaxSize(), textColor = contentColor)
            }
        }
    }
}

private const val SF_LYRICS_BLUR_REST_SCALE = 1.2f
private const val SF_LYRICS_BLUR_DRIFT_SCALE = 2.4f
private val SfLyricsBlurRadius = 64.dp

/** Apple Music's moving blur: the artwork blurred, drifting and scaling up as the overlay settles. */
@Composable
private fun SpatialFlowLyricsMovingBlur(
    artUrl: String?,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val driftDpToPx = with(density) { 1.dp.toPx() }
    val blurPx = with(density) { SfLyricsBlurRadius.toPx() }
    val animationsDisabled = LocalAnimationsDisabled.current
    val morph = remember { Animatable(if (animationsDisabled) 1f else 0f) }
    LaunchedEffect(animationsDisabled) {
        if (animationsDisabled) morph.snapTo(1f) else morph.animateTo(1f, tween(durationMillis = 650, easing = FastOutSlowInEasing))
    }
    BoxWithConstraints(modifier = modifier.fillMaxSize().clipToBounds()) {
        val wanderMaxDrift = movingBlurWanderMaxDriftDp(maxWidth, maxHeight)
        val blurWander =
            rememberBlurWanderDrift(active = artUrl != null && LocalPlayerBackgroundAnimating.current, maxDriftDp = wanderMaxDrift)
        val driftFootprint =
            remember(maxWidth, maxHeight) {
                blurBackdropFootprint(
                    width = maxWidth,
                    height = maxHeight,
                    restScale = SF_LYRICS_BLUR_REST_SCALE,
                    driftScale = SF_LYRICS_BLUR_DRIFT_SCALE,
                    maxDriftDp = wanderMaxDrift,
                )
            }
        if (artUrl != null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                BlurredArtworkBackground(
                    url = artUrl,
                    blurRadiusPx = blurPx,
                    modifier =
                        Modifier
                            .requiredSize(driftFootprint)
                            .graphicsLayer {
                                val scale =
                                    SF_LYRICS_BLUR_REST_SCALE + (SF_LYRICS_BLUR_DRIFT_SCALE - SF_LYRICS_BLUR_REST_SCALE) * morph.value
                                scaleX = scale
                                scaleY = scale
                                translationX = blurWander.xDp.floatValue * driftDpToPx * morph.value
                                translationY = blurWander.yDp.floatValue * driftDpToPx * morph.value
                            },
                )
            }
        }
        Box(modifier = Modifier.fillMaxSize().background(SfCanvasScrimBrush))
    }
}
