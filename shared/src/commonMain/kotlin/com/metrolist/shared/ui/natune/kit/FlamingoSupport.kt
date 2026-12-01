/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * Player design ported from Flamingo (yos.music.player) by shouryadixit — GPLv3,
 * https://github.com/shouryadixitisverycool/Flamingo
 * All layout constants, drawing code and visual behaviour below originate from
 * Flamingo's ui/widgets/basic + ui/widgets/effects + ui/theme sources.
 * Kotlin Multiplatform port for Natune.
 */

package com.metrolist.shared.ui.natune.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.haptics.HapticEvent
import com.metrolist.shared.ui.haptics.MetrolistHaptics
import kotlin.math.sqrt

/** Draws the content additively over what is below it, Flamingo's glow on light-on-dark text. */
fun Modifier.overlayEffect(): Modifier =
    this.drawWithCache {
        val overlayPaint = Paint().apply { blendMode = BlendMode.Plus }
        val rect = Rect(0f, 0f, size.width, size.height)
        onDrawWithContent {
            val canvas = this.drawContext.canvas
            canvas.saveLayer(rect, overlayPaint)
            drawContent()
            canvas.restore()
        }
    }

enum class ShadowType(
    val blur: Dp,
    val offsetY: Float,
    val offsetX: Float,
    val areaWeight: Float,
) {
    Large(24.dp, 0.08f, 0f, 0.94f),
    Medium(28.dp, 0.08f, 0f, 0.94f),
    Small(24.dp, 0.11f, 0f, 0.94f),
}

/** Flamingo's soft drop shadow: the shape shrunk to [ShadowType.areaWeight], offset and blurred. */
fun Modifier.dropShadow(
    shape: Shape,
    shadowAlpha: Float,
    shadowType: ShadowType,
    overlay: Boolean = false,
): Modifier =
    if (shadowAlpha == 0f) {
        this
    } else {
        this.drawWithCache {
            val color = Color(0xFF000000).copy(alpha = shadowAlpha)
            val height = size.height
            val width = size.width
            val shadowSize = Size(width * shadowType.areaWeight, height * shadowType.areaWeight)
            val shadowOutline = shape.createOutline(shadowSize, layoutDirection, this)
            val paint =
                Paint().apply {
                    this.color = color
                    if (overlay) this.blendMode = BlendMode.Overlay
                }
            val blurPx = shadowType.blur.toPx()
            if (blurPx > 0) setPaintBlurMask(paint, blurPx)
            val offsetX = shadowType.offsetX * width + (width * (1f - shadowType.areaWeight)) / 2
            val offsetY = shadowType.offsetY * height + (height * (1f - shadowType.areaWeight)) / 2
            onDrawBehind {
                val canvas = this.drawContext.canvas
                canvas.save()
                canvas.translate(offsetX, offsetY)
                canvas.drawOutline(shadowOutline, paint)
                canvas.restore()
            }
        }
    }

fun FlamingoSmoothCornerShape(
    roundSize: Dp,
    n: Float = 0.5f,
    mSize: Size? = null,
) = FlamingoSmoothCornerShape(CornerSize(roundSize), n, mSize)

fun FlamingoSmoothCornerShape(
    corner: CornerSize,
    n: Float = 0.5f,
    mSize: Size? = null,
) = FlamingoSmoothCornerShape(corner, corner, corner, corner, n, mSize)

fun FlamingoSmoothCornerShape(
    topStart: Dp = 0.dp,
    topEnd: Dp = 0.dp,
    bottomEnd: Dp = 0.dp,
    bottomStart: Dp = 0.dp,
    n: Float = 0.5f,
    mSize: Size? = null,
) = FlamingoSmoothCornerShape(
    topStart = CornerSize(topStart),
    topEnd = CornerSize(topEnd),
    bottomEnd = CornerSize(bottomEnd),
    bottomStart = CornerSize(bottomStart),
    n = n,
    mSize = mSize,
)

/** A continuous ("squircle") corner shape; [n] controls how far the curve reaches along each edge. */
@Stable
class FlamingoSmoothCornerShape(
    topStart: CornerSize,
    topEnd: CornerSize,
    bottomEnd: CornerSize,
    bottomStart: CornerSize,
    private val n: Float = 0.5f,
    private val mSize: Size? = null,
) : CornerBasedShape(
        topStart = topStart,
        topEnd = topEnd,
        bottomStart = bottomStart,
        bottomEnd = bottomEnd,
    ) {
    override fun createOutline(
        size: Size,
        topStart: Float,
        topEnd: Float,
        bottomEnd: Float,
        bottomStart: Float,
        layoutDirection: LayoutDirection,
    ) = if (topStart + topEnd + bottomEnd + bottomStart == 0f) {
        Outline.Rectangle(size.toRect())
    } else {
        Outline.Generic(
            Path().apply {
                val width = mSize?.width ?: size.width
                val height = mSize?.height ?: size.height
                val c1 = calcCoordinates(topStart)
                val c2 = calcCoordinates(bottomStart)
                val c3 = calcCoordinates(bottomEnd)
                val c4 = calcCoordinates(topEnd)

                moveTo(c1[0], 0f)
                if (topStart != 0f) {
                    cubicTo(c1[1], 0f, c1[2], 0f, c1[3], c1[4])
                    if (n != 1f) cubicTo(c1[6], c1[5], c1[5], c1[6], c1[4], c1[3])
                    cubicTo(0f, c1[2], 0f, c1[1], 0f, c1[0])
                }
                lineTo(0f, height - c2[0])
                if (bottomStart != 0f) {
                    cubicTo(0f, height - c2[1], 0f, height - c2[2], c2[4], height - c2[3])
                    if (n != 1f) cubicTo(c2[5], height - c2[6], c2[6], height - c2[5], c2[3], height - c2[4])
                    cubicTo(c2[2], height, c2[1], height, c2[0], height)
                }
                lineTo(width - c3[0], height)
                if (bottomEnd != 0f) {
                    cubicTo(width - c3[1], height, width - c3[2], height, width - c3[3], height - c3[4])
                    if (n != 1f) {
                        cubicTo(width - c3[6], height - c3[5], width - c3[5], height - c3[6], width - c3[4], height - c3[3])
                    }
                    cubicTo(width, height - c3[2], width, height - c3[1], width, height - c3[0])
                }
                lineTo(width, c4[0])
                if (topEnd != 0f) {
                    cubicTo(width, c4[1], width, c4[2], width - c4[4], c4[3])
                    if (n != 1f) cubicTo(width - c4[5], c4[6], width - c4[6], c4[5], width - c4[3], c4[4])
                    cubicTo(width - c4[2], 0f, width - c4[1], 0f, width - c4[0], 0f)
                }
                lineTo(c1[0], 0f)
                close()
            },
        )
    }

    private fun calcCoordinates(rad: Float): FloatArray {
        val x = n * rad * 2f / 3f
        val sq = sqrt(1f + n * n)
        val p1 = sq * x
        val p2 = n * x / sq
        val p3 = p2 * n
        val p4 = p2 + rad / sq
        val p5 = p4 * (1f - n)
        val p7 = p5 + p1 * 4f
        val p8 = p5 + p1 * 2f
        val p9 = p5 + p1
        val p10 = p5 + p3
        val dx = rad / sq * (1f - n)
        val d = sqrt(rad * rad - dx * dx / 2f)
        val handle = (rad - d) / dx * sqrt(2f) * 4f / 3f
        val p11 = rad / sq * n
        val p12 = rad / sq
        val p13 = p2 + p11 * handle
        val p14 = p10 - p12 * handle
        return floatArrayOf(p7, p8, p9, p10, p2, p13, p14)
    }

    override fun copy(
        topStart: CornerSize,
        topEnd: CornerSize,
        bottomEnd: CornerSize,
        bottomStart: CornerSize,
    ) = FlamingoSmoothCornerShape(
        topStart = topStart,
        topEnd = topEnd,
        bottomStart = bottomStart,
        bottomEnd = bottomEnd,
    )
}

/** A square artwork with Flamingo's smooth corners and soft drop shadow. */
@Composable
fun ShadowImageWithCache(
    dataLambda: () -> String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shadowAlpha: Float = 0.23f,
    shadowType: ShadowType = ShadowType.Large,
    shadowOverlay: Boolean = false,
    cornerRadius: Dp = 8.dp,
    overlayContent: (@Composable BoxScope.() -> Unit)? = null,
) {
    val shape = FlamingoSmoothCornerShape(cornerRadius)
    val url = dataLambda()
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .dropShadow(shape, shadowAlpha, shadowType, shadowOverlay)
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                    clip = true
                    this.shape = shape
                },
    ) {
        if (url != null) {
            // No placeholder: on a skip the slot stays empty for the round trip instead of flashing
            // a generic artwork, and upcoming thumbnails are prefetched by the player.
            AsyncImage(
                url = url,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(modifier = Modifier.fillMaxSize().background(Color.Transparent))
        }
        overlayContent?.invoke(this)
    }
}

/** Flamingo's click, long-click and double-click vibrations, routed through the app haptics setting. */
@Stable
object FlamingoHaptics {
    fun click(haptics: MetrolistHaptics) = haptics.perform(HapticEvent.PRESS)

    fun longClick(haptics: MetrolistHaptics) = haptics.perform(HapticEvent.LONG_PRESS)

    fun doubleClick(haptics: MetrolistHaptics) = haptics.perform(HapticEvent.CONFIRM)
}

/**
 * Corner interpolation for a shared-element clip: the radius morphs between the playing-bar
 * thumbnail and the album square as the bounds travel, so the clip never falls back to sharp
 * corners mid-flight.
 */
class FlamingoAdaptiveCornerShape(
    private val smallRadius: Dp,
    private val smallSize: Dp,
    private val largeRadius: Dp,
    private val largeSize: Dp,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val elementSize = minOf(size.width, size.height)
        val smallSizePx = with(density) { smallSize.toPx() }
        val largeSizePx = with(density) { largeSize.toPx() }
        val t =
            if (largeSizePx > smallSizePx) {
                ((elementSize - smallSizePx) / (largeSizePx - smallSizePx)).coerceIn(0f, 1f)
            } else {
                1f
            }
        val smallRadiusPx = with(density) { smallRadius.toPx() }
        val largeRadiusPx = with(density) { largeRadius.toPx() }
        val radius = smallRadiusPx + (largeRadiusPx - smallRadiusPx) * t
        return Outline.Rounded(
            RoundRect(left = 0f, top = 0f, right = size.width, bottom = size.height, cornerRadius = CornerRadius(radius, radius)),
        )
    }
}
