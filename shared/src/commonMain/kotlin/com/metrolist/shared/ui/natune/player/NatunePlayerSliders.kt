/*
 * Natune (2026)
 * Ported from Natune Android UI (AppleMusicSlider, BitChordThinSlider, SpatialFlowWavySlider, LooperSlider) to KMP.
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.player

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.shared.settings.NatuneSliderStyle
import com.metrolist.shared.ui.theme.rememberReducedMotion
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

fun formatNatuneTime(ms: Long): String {
    val safeSec = (ms.coerceAtLeast(0L) / 1000L)
    val hours = safeSec / 3600L
    val minutes = (safeSec % 3600L) / 60L
    val seconds = safeSec % 60L
    val secStr = seconds.toString().padStart(2, '0')
    return if (hours > 0L) {
        "$hours:${minutes.toString().padStart(2, '0')}:$secStr"
    } else {
        "$minutes:$secStr"
    }
}

fun formatNatuneRemaining(
    positionMs: Long,
    durationMs: Long,
): String {
    val remaining = (durationMs - positionMs).coerceAtLeast(0L)
    return "-${formatNatuneTime(remaining)}"
}

/**
 * Unified Natune seek bar honoring [style].
 * When [NatuneSliderStyle.DEFAULT] is active, renders the stock Material 3 [Slider] untouched
 * except for palette colors.
 */
@Composable
fun NatunePlayerSeekBar(
    style: NatuneSliderStyle,
    progress: Float,
    isPlaying: Boolean,
    enabled: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    onSeekFraction: (Float) -> Unit,
    onSeekFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clampedProgress = progress.coerceIn(0f, 1f)
    when (style) {
        NatuneSliderStyle.DEFAULT -> {
            var dragging by remember { mutableStateOf(false) }
            var dragValue by remember { mutableFloatStateOf(clampedProgress) }
            val shown = if (dragging) dragValue else clampedProgress
            Slider(
                value = shown,
                onValueChange = { value ->
                    dragging = true
                    dragValue = value
                    onSeekFraction(value)
                },
                onValueChangeFinished = {
                    val target = dragValue
                    dragging = false
                    onSeekFinished(target)
                },
                enabled = enabled,
                colors =
                    SliderDefaults.colors(
                        thumbColor = activeColor,
                        activeTrackColor = activeColor,
                        inactiveTrackColor = inactiveColor,
                    ),
                modifier = modifier.fillMaxWidth(),
            )
        }

        NatuneSliderStyle.APPLE_MUSIC -> {
            AppleMusicFlatSlider(
                fraction = clampedProgress,
                enabled = enabled,
                fillColor = activeColor,
                trackColor = inactiveColor,
                onFractionChange = onSeekFraction,
                onFractionChangeFinished = onSeekFinished,
                modifier = modifier.fillMaxWidth(),
            )
        }

        NatuneSliderStyle.CAPSULE -> {
            AppleMusicFlatSlider(
                fraction = clampedProgress,
                enabled = enabled,
                idleTrackHeight = 10.dp,
                pressedTrackHeight = 14.dp,
                fillColor = activeColor,
                trackColor = inactiveColor,
                onFractionChange = onSeekFraction,
                onFractionChangeFinished = onSeekFinished,
                modifier = modifier.fillMaxWidth(),
            )
        }

        NatuneSliderStyle.BITCHORD,
        NatuneSliderStyle.SLIM,
        -> {
            BitChordThinSlider(
                fraction = clampedProgress,
                enabled = enabled,
                fillColor = activeColor,
                trackColor = inactiveColor,
                onFractionChange = onSeekFraction,
                onFractionChangeFinished = onSeekFinished,
                modifier = modifier.fillMaxWidth(),
            )
        }

        NatuneSliderStyle.SQUIGGLY,
        NatuneSliderStyle.SPATIALFLOW,
        -> {
            SpatialFlowWavySlider(
                fraction = clampedProgress,
                isPlaying = isPlaying,
                enabled = enabled,
                activeColor = activeColor,
                inactiveColor = inactiveColor,
                onFractionChange = onSeekFraction,
                onFractionChangeFinished = onSeekFinished,
                modifier = modifier.fillMaxWidth(),
            )
        }

        NatuneSliderStyle.LOOPER -> {
            LooperSegmentedSlider(
                fraction = clampedProgress,
                enabled = enabled,
                activeColor = activeColor,
                inactiveColor = inactiveColor,
                onFractionChange = onSeekFraction,
                onFractionChangeFinished = onSeekFinished,
                modifier = modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * Flat Apple-Music-style slider: rounded pill track, no thumb, thickens smoothly while held.
 */
@Composable
fun AppleMusicFlatSlider(
    fraction: Float,
    onFractionChange: (Float) -> Unit,
    onFractionChangeFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    idleTrackHeight: Dp = 6.dp,
    pressedTrackHeight: Dp = 10.dp,
    trackColor: Color = Color.White.copy(alpha = 0.28f),
    fillColor: Color = Color.White,
) {
    val reducedMotion = rememberReducedMotion()
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(fraction) }
    val currentOnChange by rememberUpdatedState(onFractionChange)
    val currentOnFinish by rememberUpdatedState(onFractionChangeFinished)

    val target = (if (dragging) dragFraction else fraction).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = target,
        animationSpec = if (dragging || reducedMotion) snap() else spring(stiffness = Spring.StiffnessMediumLow),
        label = "appleMusicSliderFraction",
    )
    val trackHeight by animateDpAsState(
        targetValue = if (dragging) pressedTrackHeight else idleTrackHeight,
        animationSpec =
            if (reducedMotion) {
                snap()
            } else {
                spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMedium,
                )
            },
        label = "appleMusicSliderHeight",
    )
    val fillAlpha by animateFloatAsState(
        targetValue = if (dragging) 1f else 0.88f,
        animationSpec = if (reducedMotion) snap() else spring(),
        label = "appleMusicSliderAlpha",
    )

    Box(
        modifier =
            modifier
                .height(26.dp)
                .semantics {
                    progressBarRangeInfo = ProgressBarRangeInfo(target, 0f..1f)
                    if (enabled) {
                        setProgress { value ->
                            val clamped = value.coerceIn(0f, 1f)
                            currentOnChange(clamped)
                            currentOnFinish(clamped)
                            true
                        }
                    }
                }.pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        val next = (offset.x / max(size.width.toFloat(), 1f)).coerceIn(0f, 1f)
                        dragFraction = next
                        currentOnChange(next)
                        currentOnFinish(next)
                    }
                }.pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            dragging = true
                            val next = (offset.x / max(size.width.toFloat(), 1f)).coerceIn(0f, 1f)
                            dragFraction = next
                            currentOnChange(next)
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val next = (change.position.x / max(size.width.toFloat(), 1f)).coerceIn(0f, 1f)
                            dragFraction = next
                            currentOnChange(next)
                        },
                        onDragEnd = {
                            val finalValue = dragFraction
                            dragging = false
                            currentOnFinish(finalValue)
                        },
                        onDragCancel = {
                            val finalValue = dragFraction
                            dragging = false
                            currentOnFinish(finalValue)
                        },
                    )
                }.drawBehind {
                    val h = trackHeight.toPx()
                    val top = (size.height - h) / 2f
                    val corner = CornerRadius(h / 2f, h / 2f)
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(0f, top),
                        size = Size(size.width, h),
                        cornerRadius = corner,
                    )
                    val fillW = (size.width * animatedFraction).coerceIn(0f, size.width)
                    if (fillW > 0.5f) {
                        drawRoundRect(
                            color = fillColor.copy(alpha = fillAlpha),
                            topLeft = Offset(0f, top),
                            size = Size(fillW, h),
                            cornerRadius = corner,
                        )
                    }
                },
    )
}

/**
 * BitChord ultra-thin tactile scrubber with subtle pill thumb on drag.
 */
@Composable
fun BitChordThinSlider(
    fraction: Float,
    onFractionChange: (Float) -> Unit,
    onFractionChangeFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    trackColor: Color = Color.White.copy(alpha = 0.22f),
    fillColor: Color = Color.White,
) {
    val reducedMotion = rememberReducedMotion()
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(fraction) }
    val currentOnChange by rememberUpdatedState(onFractionChange)
    val currentOnFinish by rememberUpdatedState(onFractionChangeFinished)

    val shown = (if (dragging) dragFraction else fraction).coerceIn(0f, 1f)
    val thumbRadius by animateDpAsState(
        targetValue = if (dragging) 6.dp else 3.5.dp,
        animationSpec = if (reducedMotion) snap() else spring(stiffness = Spring.StiffnessMedium),
        label = "bitChordThumb",
    )

    Box(
        modifier =
            modifier
                .height(26.dp)
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        val next = (offset.x / max(size.width.toFloat(), 1f)).coerceIn(0f, 1f)
                        dragFraction = next
                        currentOnChange(next)
                        currentOnFinish(next)
                    }
                }.pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            dragging = true
                            val next = (offset.x / max(size.width.toFloat(), 1f)).coerceIn(0f, 1f)
                            dragFraction = next
                            currentOnChange(next)
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val next = (change.position.x / max(size.width.toFloat(), 1f)).coerceIn(0f, 1f)
                            dragFraction = next
                            currentOnChange(next)
                        },
                        onDragEnd = {
                            val finalValue = dragFraction
                            dragging = false
                            currentOnFinish(finalValue)
                        },
                        onDragCancel = {
                            val finalValue = dragFraction
                            dragging = false
                            currentOnFinish(finalValue)
                        },
                    )
                }.drawBehind {
                    val trackH = 3.dp.toPx()
                    val cy = size.height / 2f
                    val corner = CornerRadius(trackH / 2f, trackH / 2f)
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(0f, cy - trackH / 2f),
                        size = Size(size.width, trackH),
                        cornerRadius = corner,
                    )
                    val fillW = (size.width * shown).coerceIn(0f, size.width)
                    drawRoundRect(
                        color = fillColor,
                        topLeft = Offset(0f, cy - trackH / 2f),
                        size = Size(fillW, trackH),
                        cornerRadius = corner,
                    )
                    drawCircle(
                        color = fillColor,
                        radius = thumbRadius.toPx(),
                        center = Offset(fillW.coerceIn(thumbRadius.toPx(), size.width - thumbRadius.toPx()), cy),
                    )
                },
    )
}

/**
 * SpatialFlow animated sine-wave progress scrubber. Smoothly flattens when paused or dragging.
 */
@Composable
fun SpatialFlowWavySlider(
    fraction: Float,
    isPlaying: Boolean,
    onFractionChange: (Float) -> Unit,
    onFractionChangeFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    activeColor: Color = Color.White,
    inactiveColor: Color = Color.White.copy(alpha = 0.25f),
) {
    val reducedMotion = rememberReducedMotion()
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(fraction) }
    val currentOnChange by rememberUpdatedState(onFractionChange)
    val currentOnFinish by rememberUpdatedState(onFractionChangeFinished)

    val shown = (if (dragging) dragFraction else fraction).coerceIn(0f, 1f)
    val waveAmplitude by animateFloatAsState(
        targetValue = if (isPlaying && !dragging && !reducedMotion) 1f else 0f,
        animationSpec = tween(durationMillis = 360),
        label = "spatialFlowAmplitude",
    )
    val phase =
        if (isPlaying && !dragging && !reducedMotion) {
            val transition = rememberInfiniteTransition(label = "spatialFlowWave")
            transition
                .animateFloat(
                    initialValue = 0f,
                    targetValue = (2.0 * PI).toFloat(),
                    animationSpec =
                        infiniteRepeatable(
                            animation = tween(durationMillis = 1_600, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart,
                        ),
                    label = "spatialFlowPhase",
                ).value
        } else {
            0f
        }

    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .height(28.dp)
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        val next = (offset.x / max(size.width.toFloat(), 1f)).coerceIn(0f, 1f)
                        dragFraction = next
                        currentOnChange(next)
                        currentOnFinish(next)
                    }
                }.pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            dragging = true
                            val next = (offset.x / max(size.width.toFloat(), 1f)).coerceIn(0f, 1f)
                            dragFraction = next
                            currentOnChange(next)
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val next = (change.position.x / max(size.width.toFloat(), 1f)).coerceIn(0f, 1f)
                            dragFraction = next
                            currentOnChange(next)
                        },
                        onDragEnd = {
                            val finalValue = dragFraction
                            dragging = false
                            currentOnFinish(finalValue)
                        },
                        onDragCancel = {
                            val finalValue = dragFraction
                            dragging = false
                            currentOnFinish(finalValue)
                        },
                    )
                },
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(20.dp)) {
            val cy = size.height / 2f
            val splitX = (size.width * shown).coerceIn(0f, size.width)
            val strokePx = 3.5.dp.toPx()

            // Inactive straight track
            if (splitX < size.width) {
                drawLine(
                    color = inactiveColor,
                    start = Offset(splitX, cy),
                    end = Offset(size.width, cy),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round,
                )
            }

            // Active wavy track
            if (splitX > 1f) {
                val ampPx = 3.2.dp.toPx() * waveAmplitude
                val wavelengthPx = 22.dp.toPx()
                val step = 3.dp.toPx()
                val path = Path()
                var x = 0f
                var first = true
                while (x <= splitX) {
                    val y = cy + sin((x / wavelengthPx) * (2.0 * PI).toFloat() - phase) * ampPx
                    if (first) {
                        path.moveTo(x, y)
                        first = false
                    } else {
                        path.lineTo(x, y)
                    }
                    x += step
                }
                val endY = cy + sin((splitX / wavelengthPx) * (2.0 * PI).toFloat() - phase) * ampPx
                path.lineTo(splitX, endY)
                drawPath(
                    path = path,
                    color = activeColor,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }

            // Capsule thumb
            val pillW = 4.dp.toPx()
            val pillH = if (dragging) 16.dp.toPx() else 13.dp.toPx()
            val thumbX = splitX.coerceIn(pillW / 2f, size.width - pillW / 2f)
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(thumbX - pillW / 2f, cy - pillH / 2f),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(pillW / 2f, pillW / 2f),
            )
        }
    }
}

/**
 * Looper studio-style bar scrubber with tactile capsule indicator.
 */
@Composable
fun LooperSegmentedSlider(
    fraction: Float,
    onFractionChange: (Float) -> Unit,
    onFractionChangeFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    activeColor: Color = Color.White,
    inactiveColor: Color = Color.White.copy(alpha = 0.20f),
) {
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(fraction) }
    val currentOnChange by rememberUpdatedState(onFractionChange)
    val currentOnFinish by rememberUpdatedState(onFractionChangeFinished)
    val shown = (if (dragging) dragFraction else fraction).coerceIn(0f, 1f)

    Box(
        modifier =
            modifier
                .height(28.dp)
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        val next = (offset.x / max(size.width.toFloat(), 1f)).coerceIn(0f, 1f)
                        dragFraction = next
                        currentOnChange(next)
                        currentOnFinish(next)
                    }
                }.pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            dragging = true
                            val next = (offset.x / max(size.width.toFloat(), 1f)).coerceIn(0f, 1f)
                            dragFraction = next
                            currentOnChange(next)
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val next = (change.position.x / max(size.width.toFloat(), 1f)).coerceIn(0f, 1f)
                            dragFraction = next
                            currentOnChange(next)
                        },
                        onDragEnd = {
                            val finalValue = dragFraction
                            dragging = false
                            currentOnFinish(finalValue)
                        },
                        onDragCancel = {
                            val finalValue = dragFraction
                            dragging = false
                            currentOnFinish(finalValue)
                        },
                    )
                }.drawBehind {
                    val segments = 32
                    val gap = 3.dp.toPx()
                    val segWidth = ((size.width - gap * (segments - 1)) / segments).coerceAtLeast(2f)
                    val cy = size.height / 2f
                    for (i in 0 until segments) {
                        val segFraction = (i + 0.5f) / segments
                        val active = segFraction <= shown
                        val barH = if (i % 4 == 0) 14.dp.toPx() else 9.dp.toPx()
                        val x = i * (segWidth + gap)
                        drawRoundRect(
                            color = if (active) activeColor else inactiveColor,
                            topLeft = Offset(x, cy - barH / 2f),
                            size = Size(segWidth, barH),
                            cornerRadius = CornerRadius(segWidth / 2f, segWidth / 2f),
                        )
                    }
                },
    )
}
