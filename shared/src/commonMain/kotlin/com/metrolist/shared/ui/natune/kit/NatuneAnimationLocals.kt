/*
 * Natune (2026)
 * Animation policy shared by every Natune player style, ported from Natune's AnimationLocals.
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.kit

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.MotionDurationScale
import com.metrolist.shared.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import kotlin.coroutines.coroutineContext
import kotlin.math.roundToLong

/** The in-app reduced-motion switch, provided once at the root of the Natune player surfaces. */
val LocalAnimationsDisabled = compositionLocalOf { false }

/**
 * The platform animator duration scale. 1.0 is the default; 0 turns animations off. Compose
 * shortens durations on its own, but springs need to know so they settle without overshoot.
 */
val LocalAnimationScale = compositionLocalOf { 1f }

/** The span [millis] as scaled by [scale]. */
fun scaleDuration(
    millis: Long,
    scale: Float,
): Long = (millis * scale).roundToLong()

/**
 * Waits for a span that mirrors an on-screen animation, scaled with the platform animation scale;
 * returns at once when animations are off. Must run in a composition-scoped coroutine.
 */
suspend fun scaledDelay(millis: Long) {
    val scale = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
    if (scale <= 0f || millis <= 0L) return
    delay(scaleDuration(millis, scale))
}

/**
 * A spring that stays smooth below 1x (no overshoot squeezed into fewer frames) and snaps at 0.
 * At 1x and above it is the plain spring.
 */
fun <T> scaleAwareSpring(
    scale: Float,
    dampingRatio: Float = Spring.DampingRatioNoBouncy,
    stiffness: Float = Spring.StiffnessMedium,
    visibilityThreshold: T? = null,
): FiniteAnimationSpec<T> =
    when {
        scale <= 0f -> {
            snap()
        }

        scale >= 1f -> {
            spring(dampingRatio, stiffness, visibilityThreshold)
        }

        else -> {
            spring(
                dampingRatio = 1f + (dampingRatio - 1f) * scale,
                stiffness = stiffness * (0.5f + 0.5f * scale),
                visibilityThreshold = visibilityThreshold,
            )
        }
    }

/** True when Natune motion should run: not disabled in-app and a non-zero platform scale. */
@Composable
fun natuneMotionEnabled(): Boolean = !LocalAnimationsDisabled.current && LocalAnimationScale.current > 0f

/** Provides the Natune animation locals from the reduced-motion setting and the scale Compose runs at. */
@Composable
fun ProvideNatuneAnimationPolicy(content: @Composable () -> Unit) {
    val reduced = rememberReducedMotion()
    val scale = rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
    CompositionLocalProvider(
        LocalAnimationsDisabled provides (reduced || scale <= 0f),
        LocalAnimationScale provides scale,
        content = content,
    )
}
