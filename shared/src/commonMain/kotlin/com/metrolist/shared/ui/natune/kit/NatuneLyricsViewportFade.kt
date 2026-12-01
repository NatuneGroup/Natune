/*
 * Natune (2026)
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.kit

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val DefaultTopFade = 56.dp
private val DefaultBottomFade = 96.dp
private const val MAX_EDGE_FRACTION = 0.22f

/**
 * Fades the lyrics out at the top and bottom of the viewport. On a short viewport each fade is capped
 * to a fraction of its height so the two never swallow the line in between.
 */
fun Modifier.natuneLyricsViewportFade(
    top: Dp = DefaultTopFade,
    bottom: Dp = DefaultBottomFade,
): Modifier =
    graphicsLayer {
        compositingStrategy = CompositingStrategy.Offscreen
        clip = true
    }.drawWithCache {
        val height = size.height
        val maxEdge = height * MAX_EDGE_FRACTION
        val topFraction = (top.toPx().coerceAtMost(maxEdge) / height).coerceIn(0f, 0.5f)
        val bottomFraction = (bottom.toPx().coerceAtMost(maxEdge) / height).coerceIn(0f, 0.5f)
        val brush =
            Brush.verticalGradient(
                0f to Color.Transparent,
                topFraction to Color.Black,
                (1f - bottomFraction) to Color.Black,
                1f to Color.Transparent,
            )
        onDrawWithContent {
            drawContent()
            drawRect(brush = brush, blendMode = BlendMode.DstIn)
        }
    }
