/*
 * Natune (2026)
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.kit

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

private const val MIN_SPAN = 1e-6f

/**
 * A Material 3 slider with a custom thumb and track, driven by a plain value as the Natune styles
 * were written against. The slider state follows [value] while it changes and reports drags through
 * [onValueChange].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NatuneCustomSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
    colors: SliderColors = SliderDefaults.colors(),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    thumb: @Composable (SliderState) -> Unit,
    track: @Composable (SliderState) -> Unit,
) {
    val start = valueRange.start
    val span = (valueRange.endInclusive - start).coerceAtLeast(MIN_SPAN)
    val normalized = ((value - start) / span).coerceIn(0f, 1f)
    val state = rememberSliderState(value = normalized)
    LaunchedEffect(normalized) {
        if (state.value != normalized) state.value = normalized
    }
    Slider(
        state = state,
        onValueChange = { onValueChange(start + it * span) },
        modifier = modifier,
        enabled = enabled,
        onValueChangeFinished = onValueChangeFinished,
        colors = colors,
        interactionSource = interactionSource,
        thumb = thumb,
        track = track,
    )
}
