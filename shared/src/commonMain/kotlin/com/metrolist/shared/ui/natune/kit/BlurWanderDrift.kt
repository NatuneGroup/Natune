/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 * Kotlin Multiplatform port for Natune.
 */

package com.metrolist.shared.ui.natune.kit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Drift for the heavily blurred artwork behind lyrics, shared by every "moving blur" style so all
 * of them move identically. The anchor drifts between random targets spread over the whole
 * reachable disc; each leg is cosine-eased, so velocity is zero at every waypoint.
 */
class BlurWanderDrift(
    private val random: Random = Random.Default,
    private val maxDriftDp: Float = DEFAULT_WANDER_RADIUS_DP,
) {
    private val xState = mutableFloatStateOf(0f)
    private val yState = mutableFloatStateOf(0f)
    private val rotationState = mutableFloatStateOf(0f)

    /** Horizontal offset in dp, in `-maxDriftDp..maxDriftDp`. */
    val xDp: FloatState get() = xState

    /** Vertical offset in dp, in `-maxDriftDp..maxDriftDp`. */
    val yDp: FloatState get() = yState

    /** Rotation of the backdrop about its own centre, in degrees; unbounded on purpose. */
    val rotationDeg: FloatState get() = rotationState

    private var fromX = 0f
    private var fromY = 0f
    private var toX = 0f
    private var toY = 0f
    private var fromRotation = 0f
    private var toRotation = 0f
    private var legDurationMs = 0f
    private var legElapsedMs = 0f

    init {
        startNextLeg()
    }

    /** Advances the walk by [deltaMs]; legs roll over inside the same call, so dropped frames are caught up. */
    fun advance(deltaMs: Float) {
        if (deltaMs <= 0f) return
        legElapsedMs += deltaMs
        while (legElapsedMs >= legDurationMs) {
            legElapsedMs -= legDurationMs
            startNextLeg()
        }
        val t = legElapsedMs / legDurationMs
        val eased = 0.5f - 0.5f * cos(PI.toFloat() * t)
        xState.floatValue = fromX + (toX - fromX) * eased
        yState.floatValue = fromY + (toY - fromY) * eased
        rotationState.floatValue = fromRotation + (toRotation - fromRotation) * eased
    }

    private fun startNextLeg() {
        fromX = toX
        fromY = toY
        fromRotation = toRotation
        // Uniform-area sampling over the full disc, so the colour mass regularly crosses the display bounds.
        val radius = maxDriftDp * sqrt(random.nextFloat())
        val angle = random.nextFloat() * TWO_PI
        toX = cos(angle) * radius
        toY = sin(angle) * radius
        val rotationSign = if (random.nextBoolean()) 1f else -1f
        val rotationSpan = MIN_LEG_ROTATION_DEGREES + random.nextFloat() * (MAX_LEG_ROTATION_DEGREES - MIN_LEG_ROTATION_DEGREES)
        toRotation = fromRotation + rotationSign * rotationSpan
        val distance = hypot(toX - fromX, toY - fromY)
        legDurationMs = (distance / WANDER_SPEED_DP_PER_SECOND * 1000f).coerceIn(MIN_LEG_DURATION_MS, MAX_LEG_DURATION_MS)
    }

    companion object {
        /** Legacy fixed amplitude, used only when no screen size is known. */
        const val DEFAULT_WANDER_RADIUS_DP = 120f
        private const val WANDER_SPEED_DP_PER_SECOND = 26f
        private const val MIN_LEG_DURATION_MS = 6_000f
        private const val MAX_LEG_DURATION_MS = 26_000f
        private const val MIN_LEG_ROTATION_DEGREES = 18f
        private const val MAX_LEG_ROTATION_DEGREES = 55f
        private const val TWO_PI = (2.0 * PI).toFloat()
    }
}

/** Screen-proportional wander amplitude: ~85% of the half-diagonal in any direction. */
fun movingBlurWanderMaxDriftDp(
    width: Dp,
    height: Dp,
): Float {
    val w = width.value
    val h = height.value
    if (w <= 0f || h <= 0f) return BlurWanderDrift.DEFAULT_WANDER_RADIUS_DP
    return (hypot(w, h) / 2f) * 0.85f
}

/** The footprint a drifting, rotating backdrop must occupy so its own corners never swing into view. */
fun blurBackdropFootprint(
    width: Dp,
    height: Dp,
    restScale: Float,
    driftScale: Float,
    maxDriftDp: Float = BlurWanderDrift.DEFAULT_WANDER_RADIUS_DP,
): DpSize {
    val w = width.value
    val h = height.value
    if (w <= 0f || h <= 0f || restScale <= 0f || driftScale <= 0f) return DpSize(width, height)
    val corner = hypot(w, h) / 2f
    val requiredAtRest = 2f * corner / restScale
    val requiredAtFullDrift = 2f * (corner + maxDriftDp) / driftScale
    val required = max(requiredAtRest, requiredAtFullDrift) * BLUR_BACKDROP_COVER_SAFETY
    return DpSize(max(w, required).dp, max(h, required).dp)
}

private const val BLUR_BACKDROP_COVER_SAFETY = 1.02f

/** Remembers a [BlurWanderDrift] and advances it from the frame clock while [active]. */
@Composable
fun rememberBlurWanderDrift(
    active: Boolean,
    maxDriftDp: Float = BlurWanderDrift.DEFAULT_WANDER_RADIUS_DP,
): BlurWanderDrift {
    val drift = remember(maxDriftDp) { BlurWanderDrift(maxDriftDp = maxDriftDp) }
    val animationsDisabled = LocalAnimationsDisabled.current
    val animatorScale = LocalAnimationScale.current
    LaunchedEffect(drift, active, animationsDisabled, animatorScale) {
        if (!active || animationsDisabled || animatorScale <= 0f) return@LaunchedEffect
        var lastFrameNanos = 0L
        while (isActive) {
            withFrameNanos { frameTimeNanos ->
                if (lastFrameNanos != 0L) drift.advance((frameTimeNanos - lastFrameNanos) / 1_000_000f / animatorScale)
                lastFrameNanos = frameTimeNanos
            }
        }
    }
    return drift
}
