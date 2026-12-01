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
    val state = rememberSliderState(value = value.coerceIn(valueRange), valueRange = valueRange)
    LaunchedEffect(value, valueRange) {
        val target = value.coerceIn(valueRange)
        if (state.value != target) state.value = target
    }
    Slider(
        state = state,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        onValueChangeFinished = onValueChangeFinished,
        colors = colors,
        interactionSource = interactionSource,
        thumb = thumb,
        track = track,
    )
}
