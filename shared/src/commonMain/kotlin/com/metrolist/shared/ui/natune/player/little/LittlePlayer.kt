/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * V5 "little" player style: no artwork at all. The page is a container-colored block whose top
 * fills downward with playback progress; dragging inside the filled part seeks, and double tapping
 * the top half or the bottom half skips back or on. Large title and elapsed/total time, with
 * collapse, like, queue and more along the bottom. Kotlin Multiplatform port for Natune.
 */

package com.metrolist.shared.ui.natune.player.little

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.little_player_by_artists
import com.metrolist.shared.generated.resources.natune_expand_more
import com.metrolist.shared.generated.resources.natune_favorite
import com.metrolist.shared.generated.resources.natune_favorite_border
import com.metrolist.shared.generated.resources.natune_more_vert
import com.metrolist.shared.generated.resources.natune_queue_music
import com.metrolist.shared.ui.natune.kit.LocalPlayerPresentation
import com.metrolist.shared.ui.natune.kit.MarqueeText
import com.metrolist.shared.ui.natune.kit.NatunePlayerScope
import com.metrolist.shared.ui.natune.kit.makeTimeString
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToLong

private const val LITTLE_PROGRESS_ALPHA = 0.28f
private const val LITTLE_MIN_SCALE = 0.78f
private const val LITTLE_MAX_SCALE = 1.15f

@Composable
fun LittlePlayerContent(
    scope: NatunePlayerScope,
    modifier: Modifier = Modifier,
) {
    val background = MaterialTheme.colorScheme.primaryContainer
    val textColor = MaterialTheme.colorScheme.onPrimaryContainer
    val position = scope.sliderPosition ?: scope.positionProvider()
    val duration = scope.durationMs
    val progressFraction = if (duration > 0L) (position.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f
    val sharedBackground = LocalPlayerPresentation.current.sharedBackground
    Box(modifier = modifier.fillMaxSize().then(if (sharedBackground) Modifier else Modifier.background(background))) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(progressFraction)
                    .align(Alignment.TopStart)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = LITTLE_PROGRESS_ALPHA)),
        )
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .littlePlayerOverlayGestures(
                        seekEnabled = duration > 0L,
                        durationMs = duration,
                        progressFraction = progressFraction,
                        canSkipPrevious = scope.canSkipPrevious,
                        canSkipNext = scope.canSkipNext,
                        onSeekToPositionMs = scope.actions.seek,
                        onSeekFinished = scope.actions.seekFinished,
                        onSkipPrevious = scope.actions.skipToPrevious,
                        onSkipNext = scope.actions.skipToNext,
                    ).windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            LittleContent(scope = scope, textColor = textColor, positionMs = position)
        }
    }
}

@Composable
private fun LittleContent(
    scope: NatunePlayerScope,
    textColor: Color,
    positionMs: Long,
) {
    val actions = scope.actions
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val titleColor = textColor.copy(alpha = 0.95f)
        val secondaryColor = textColor.copy(alpha = 0.6f)
        val scale = minOf(maxWidth / 420.dp, maxHeight / 260.dp).coerceIn(LITTLE_MIN_SCALE, LITTLE_MAX_SCALE)
        val titleSize = (56f * scale).sp
        val timeSize = (44f * scale).sp
        val iconSize = (26f * scale).dp
        val timeText =
            remember(positionMs, scope.durationMs) {
                val positionText = makeTimeString(positionMs)
                if (scope.durationMs > 0L) "$positionText/${makeTimeString(scope.durationMs)}" else positionText
            }
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = (18f * scale).dp, vertical = (10f * scale).dp)) {
            Spacer(Modifier.weight(1f))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                    AnimatedContent(
                        targetState = scope.title,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "little_title",
                    ) { title ->
                        Text(
                            text = title,
                            color = titleColor,
                            style = LocalTextStyle.current,
                            fontSize = titleSize,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.height((10f * scale).dp))
                    scope.song.album?.takeIf { it.isNotBlank() }?.let { album ->
                        AnimatedContent(
                            targetState = album,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "little_album",
                        ) { text ->
                            MarqueeText(
                                text = text,
                                color = secondaryColor,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    scope.artistNames.takeIf { it.isNotBlank() }?.let { artists ->
                        AnimatedContent(
                            targetState = artists,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "little_artists",
                        ) { line ->
                            MarqueeText(
                                text = stringResource(Res.string.little_player_by_artists, line),
                                color = secondaryColor,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                Spacer(Modifier.width((16f * scale).dp))
                Text(
                    text = timeText,
                    color = textColor.copy(alpha = 0.85f),
                    fontSize = timeSize,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier.widthIn(min = (140f * scale).dp),
                )
            }
            Spacer(Modifier.height((20f * scale).dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                LittleIcon(Res.drawable.natune_expand_more, textColor.copy(alpha = 0.8f), (28f * scale).dp, actions.collapse)
                Spacer(Modifier.weight(1f))
                LittleIcon(
                    icon = if (scope.isLiked) Res.drawable.natune_favorite else Res.drawable.natune_favorite_border,
                    tint = if (scope.isLiked) MaterialTheme.colorScheme.error.copy(alpha = 0.9f) else textColor.copy(alpha = 0.78f),
                    size = iconSize,
                    onClick = actions.toggleLike,
                )
                Spacer(Modifier.width((18f * scale).dp))
                LittleIcon(Res.drawable.natune_queue_music, textColor.copy(alpha = 0.78f), iconSize, actions.openQueue)
                Spacer(Modifier.width((18f * scale).dp))
                LittleIcon(Res.drawable.natune_more_vert, textColor.copy(alpha = 0.78f), iconSize, actions.showMenu)
            }
        }
    }
}

@Composable
private fun LittleIcon(
    icon: DrawableResource,
    tint: Color,
    size: Dp,
    onClick: () -> Unit,
) {
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        tint = tint,
        modifier =
            Modifier
                .size(
                    size,
                ).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
    )
}

/** Drag inside the filled part to seek by height; double tap the top half to go back, the bottom half to go on. */
@Composable
private fun Modifier.littlePlayerOverlayGestures(
    seekEnabled: Boolean,
    durationMs: Long,
    progressFraction: Float,
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    onSeekToPositionMs: (Long) -> Unit,
    onSeekFinished: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
): Modifier {
    val haptics = LocalHapticFeedback.current
    val viewConfiguration = LocalViewConfiguration.current
    val currentFraction = rememberUpdatedState(progressFraction)
    return pointerInput(seekEnabled, durationMs, canSkipPrevious, canSkipNext) {
        var lastTapUptimeMs = 0L
        var lastTapPosition: Offset? = null
        val doubleTapTimeoutMs = viewConfiguration.doubleTapTimeoutMillis
        val touchSlop = viewConfiguration.touchSlop
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = true)
            var upPosition = down.position
            var upUptime = down.uptimeMillis
            val overlayHeightPx = (currentFraction.value * size.height).coerceAtLeast(24.dp.toPx())
            val seekAllowedFromDown = seekEnabled && durationMs > 0L && down.position.y <= overlayHeightPx
            var isSeeking = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                val change = event.changes.firstOrNull { it.id == down.id } ?: continue
                upPosition = change.position
                upUptime = change.uptimeMillis
                if (!change.pressed) break
                if (!isSeeking && seekAllowedFromDown && (change.position - down.position).getDistance() > touchSlop) isSeeking = true
                if (isSeeking) {
                    val fraction = if (size.height > 0) (change.position.y / size.height.toFloat()).coerceIn(0f, 1f) else 0f
                    onSeekToPositionMs((durationMs.toDouble() * fraction.toDouble()).roundToLong().coerceIn(0L, durationMs))
                    change.consume()
                }
            }
            if (isSeeking) {
                onSeekFinished()
                lastTapUptimeMs = 0L
                lastTapPosition = null
            } else {
                val previousTap = lastTapPosition
                val isDoubleTap =
                    previousTap != null && (upUptime - lastTapUptimeMs) <= doubleTapTimeoutMs &&
                        (upPosition - previousTap).getDistance() <= touchSlop * 2f
                if (isDoubleTap) {
                    val topSide = upPosition.y < size.height / 2f
                    if (topSide && canSkipPrevious) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSkipPrevious()
                    } else if (!topSide && canSkipNext) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSkipNext()
                    }
                    lastTapUptimeMs = 0L
                    lastTapPosition = null
                } else {
                    lastTapUptimeMs = upUptime
                    lastTapPosition = upPosition
                }
            }
        }
    }
}
