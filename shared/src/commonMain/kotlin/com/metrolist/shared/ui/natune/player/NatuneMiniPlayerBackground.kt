/*
 * Natune (2026)
 * Natune mini player backgrounds: gradient, glow, frosted and liquid glass.
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.metrolist.shared.settings.NatuneMiniPlayerBackgroundStyle
import com.metrolist.shared.ui.components.BlurredArtworkBackground
import com.metrolist.shared.ui.theme.getGradientColors

/**
 * Draws the selected Natune mini player surface. [THEME] draws nothing so the
 * existing metrolist mini player styling stays authoritative.
 */
@Composable
fun NatuneMiniPlayerBackground(
    style: NatuneMiniPlayerBackgroundStyle,
    artworkUrl: String?,
    seedColor: Color,
    modifier: Modifier = Modifier,
) {
    if (style == NatuneMiniPlayerBackgroundStyle.THEME) return
    val gradient = getGradientColors(seedColor)
    Box(modifier = modifier.fillMaxSize()) {
        when (style) {
            NatuneMiniPlayerBackgroundStyle.GRADIENT -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Brush.horizontalGradient(gradient))
                        .background(Color.Black.copy(alpha = 0.18f)),
                )
            }

            NatuneMiniPlayerBackgroundStyle.GLOW -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color(0xFF141118))
                        .background(
                            Brush.radialGradient(
                                colors = listOf(seedColor.copy(alpha = 0.55f), Color.Transparent),
                            ),
                        ),
                )
            }

            NatuneMiniPlayerBackgroundStyle.FROSTED -> {
                if (!artworkUrl.isNullOrBlank()) {
                    BlurredArtworkBackground(
                        url = artworkUrl,
                        modifier = Modifier.fillMaxSize(),
                        blurRadiusPx = 60f,
                        scrimAlpha = 0.45f,
                    )
                } else {
                    Box(Modifier.fillMaxSize().background(Color(0xFF1B1720)))
                }
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)))
            }

            NatuneMiniPlayerBackgroundStyle.LIQUID_GLASS -> {
                if (!artworkUrl.isNullOrBlank()) {
                    BlurredArtworkBackground(
                        url = artworkUrl,
                        modifier = Modifier.fillMaxSize(),
                        blurRadiusPx = 44f,
                        scrimAlpha = 0.3f,
                    )
                } else {
                    Box(Modifier.fillMaxSize().background(Color(0xFF1B1720)))
                }
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(28.dp)),
                )
            }

            NatuneMiniPlayerBackgroundStyle.THEME -> {
                Unit
            }
        }
    }
}
