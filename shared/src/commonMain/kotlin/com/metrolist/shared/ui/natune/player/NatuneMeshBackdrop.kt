/*
 * Natune (2026)
 * Ported from Natune Android UI (ArchiveTune / BitChord MeshBackdrop) to KMP.
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.metrolist.shared.settings.NatunePlayerBackgroundStyle
import com.metrolist.shared.ui.components.BlurredArtworkBackground
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.theme.rememberReducedMotion
import com.metrolist.shared.ui.utils.artworkBlur
import com.metrolist.shared.ui.utils.supportsNativeBlur
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val FallbackMeshColors =
    listOf(
        Color(0xFF3A1C71),
        Color(0xFFD76D77),
        Color(0xFF2B5876),
        Color(0xFFFFAF7B),
    )

private val BlobAnchors =
    floatArrayOf(
        0.20f,
        0.25f,
        0.80f,
        0.20f,
        0.75f,
        0.80f,
        0.25f,
        0.75f,
    )

private val BlobSpeeds = floatArrayOf(1f, -0.7f, 0.85f, -1.15f)
private const val DRIFT_RADIANS = (PI * 0.45).toFloat()
private const val CROSSFADE_MILLIS = 1_400
private const val DRIFT_MILLIS = 7_500

@Immutable
data class NatuneMeshPalette(
    val colors: List<Color>,
) {
    val base: Color get() = colors.firstOrNull()?.dimmedForMesh() ?: Color(0xFF141118)

    companion object {
        val Fallback = NatuneMeshPalette(FallbackMeshColors.map { it.tunedForMesh() })

        fun fromPlayerColors(
            dominant: Color,
            gradientColors: List<Color>,
        ): NatuneMeshPalette {
            val baseList =
                buildList {
                    add(dominant)
                    gradientColors.forEach { color ->
                        if (color != Color.Black && size < 4) add(color)
                    }
                }
            val filled =
                buildList {
                    for (i in 0 until 4) {
                        val raw =
                            baseList.getOrElse(i) {
                                when (i) {
                                    1 -> lerp(dominant, Color(0xFF8B5CF6), 0.35f)
                                    2 -> lerp(dominant, Color(0xFF0EA5E9), 0.35f)
                                    else -> lerp(dominant, Color(0xFFF43F5E), 0.28f)
                                }
                            }
                        add(raw.tunedForMesh())
                    }
                }
            return NatuneMeshPalette(filled)
        }
    }
}

private fun Color.tunedForMesh(): Color {
    val maxChannel = maxOf(red, green, blue)
    val minChannel = minOf(red, green, blue)
    val luminance = 0.299f * red + 0.587f * green + 0.114f * blue
    val boost =
        when {
            luminance < 0.18f -> 1.45f
            luminance > 0.72f -> 0.72f
            else -> 1.0f
        }
    val saturationLift = if (maxChannel - minChannel < 0.12f) 1.05f else 1.15f
    val r = (red * boost * saturationLift).coerceIn(0.06f, 0.88f)
    val g = (green * boost * saturationLift).coerceIn(0.06f, 0.88f)
    val b = (blue * boost * saturationLift).coerceIn(0.08f, 0.90f)
    return Color(r, g, b, 1f)
}

private fun Color.dimmedForMesh(): Color =
    Color(
        red = (red * 0.24f).coerceIn(0.03f, 0.22f),
        green = (green * 0.24f).coerceIn(0.03f, 0.22f),
        blue = (blue * 0.26f).coerceIn(0.04f, 0.25f),
        alpha = 1f,
    )

/**
 * Pure-KMP four-blob drifting mesh gradient backdrop derived from Natune's MeshBackdrop.
 * Crossfades cleanly on track changes and settles gracefully without continuous background burn.
 */
@Composable
fun NatuneMeshBackdrop(
    palette: NatuneMeshPalette,
    modifier: Modifier = Modifier,
    trackKey: Any? = null,
    blobAlpha: Float = 0.82f,
    scrimAlpha: Float = 0.26f,
    animate: Boolean = true,
) {
    val reducedMotion = rememberReducedMotion()
    var previousPalette by remember { mutableStateOf(palette) }
    var currentPalette by remember { mutableStateOf(palette) }
    val blendProgress = remember { Animatable(1f) }
    val driftProgress = remember { Animatable(0f) }

    LaunchedEffect(palette, trackKey) {
        if (palette != currentPalette) {
            previousPalette = currentPalette
            currentPalette = palette
            if (reducedMotion || !animate) {
                blendProgress.snapTo(1f)
            } else {
                blendProgress.snapTo(0f)
                blendProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = CROSSFADE_MILLIS, easing = FastOutSlowInEasing),
                )
            }
        }
    }

    LaunchedEffect(trackKey, animate, reducedMotion) {
        if (reducedMotion || !animate) return@LaunchedEffect
        val target = driftProgress.value + DRIFT_RADIANS
        driftProgress.animateTo(
            targetValue = target,
            animationSpec = tween(durationMillis = DRIFT_MILLIS, easing = FastOutSlowInEasing),
        )
    }

    Canvas(
        modifier = modifier.fillMaxSize().clipToBounds(),
    ) {
        val t = blendProgress.value.coerceIn(0f, 1f)
        val angleBase = driftProgress.value
        val baseColor = lerp(previousPalette.base, currentPalette.base, t)
        drawRect(color = baseColor)

        val minDim = min(size.width, size.height)
        val radius = minDim * 0.82f
        val orbit = minDim * 0.14f

        for (i in 0 until 4) {
            val fromColor = previousPalette.colors.getOrElse(i) { FallbackMeshColors[i] }
            val toColor = currentPalette.colors.getOrElse(i) { FallbackMeshColors[i] }
            val color = lerp(fromColor, toColor, t)
            val phase = angleBase * BlobSpeeds[i] + i * 1.57f
            val cx = size.width * BlobAnchors[i * 2] + cos(phase) * orbit
            val cy = size.height * BlobAnchors[i * 2 + 1] + sin(phase) * orbit
            val center = Offset(cx, cy)

            drawCircle(
                brush =
                    Brush.radialGradient(
                        colorStops =
                            arrayOf(
                                0.0f to color.copy(alpha = blobAlpha),
                                0.45f to color.copy(alpha = blobAlpha * 0.52f),
                                0.78f to color.copy(alpha = blobAlpha * 0.16f),
                                1.0f to Color.Transparent,
                            ),
                        center = center,
                        radius = radius,
                    ),
                radius = radius,
                center = center,
            )
        }

        if (scrimAlpha > 0f) {
            drawRect(
                brush =
                    Brush.verticalGradient(
                        colors =
                            listOf(
                                Color.Black.copy(alpha = scrimAlpha * 0.55f),
                                Color.Black.copy(alpha = scrimAlpha * 0.35f),
                                Color.Black.copy(alpha = scrimAlpha),
                            ),
                    ),
            )
        }
    }
}

/**
 * Shared Natune player backdrop supporting solid black, blur, mesh, gradient, and animated gradient.
 */
@Composable
fun NatunePlayerBackdrop(
    backgroundStyle: NatunePlayerBackgroundStyle,
    artworkUrl: String?,
    dominantColor: Color,
    gradientColors: List<Color>,
    trackKey: Any?,
    isAnimating: Boolean,
    modifier: Modifier = Modifier,
    forceMesh: Boolean = false,
    forceBlurredArtwork: Boolean = false,
) {
    val effectiveStyle =
        when {
            forceMesh && backgroundStyle == NatunePlayerBackgroundStyle.DEFAULT -> NatunePlayerBackgroundStyle.MESH
            forceBlurredArtwork && backgroundStyle == NatunePlayerBackgroundStyle.DEFAULT -> NatunePlayerBackgroundStyle.BLUR
            else -> backgroundStyle
        }
    val palette =
        remember(dominantColor, gradientColors) {
            NatuneMeshPalette.fromPlayerColors(dominantColor, gradientColors)
        }

    Box(modifier = modifier.fillMaxSize()) {
        when (effectiveStyle) {
            NatunePlayerBackgroundStyle.BLACK -> {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black))
            }

            NatunePlayerBackgroundStyle.MESH,
            NatunePlayerBackgroundStyle.ANIMATED_GRADIENT,
            -> {
                NatuneMeshBackdrop(
                    palette = palette,
                    trackKey = trackKey,
                    animate = isAnimating,
                )
            }

            NatunePlayerBackgroundStyle.BLUR,
            NatunePlayerBackgroundStyle.BLUR_GRADIENT,
            -> {
                Box(modifier = Modifier.fillMaxSize().background(palette.base))
                if (!artworkUrl.isNullOrBlank()) {
                    val blurPx = with(LocalDensity.current) { 72.dp.toPx() }
                    if (supportsNativeBlur()) {
                        AsyncImage(
                            url = artworkUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().artworkBlur(48.dp, palette.base),
                        )
                    } else {
                        BlurredArtworkBackground(
                            url = artworkUrl,
                            modifier = Modifier.fillMaxSize(),
                            blurRadiusPx = blurPx,
                            crossfade = true,
                        )
                    }
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors =
                                            listOf(
                                                Color.Black.copy(alpha = 0.28f),
                                                Color.Black.copy(alpha = 0.44f),
                                                Color.Black.copy(alpha = 0.72f),
                                            ),
                                    ),
                                ),
                    )
                }
            }

            NatunePlayerBackgroundStyle.GRADIENT,
            NatunePlayerBackgroundStyle.CUSTOM_IMAGE,
            NatunePlayerBackgroundStyle.DEFAULT,
            -> {
                val stops =
                    remember(dominantColor, gradientColors) {
                        val base = gradientColors.ifEmpty { listOf(dominantColor, Color.Black) }
                        if (base.size >= 3) base else listOf(dominantColor.copy(alpha = 0.85f), palette.base, Color.Black)
                    }
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(colors = stops))
                            .background(Color.Black.copy(alpha = 0.26f)),
                )
            }
        }
    }
}
