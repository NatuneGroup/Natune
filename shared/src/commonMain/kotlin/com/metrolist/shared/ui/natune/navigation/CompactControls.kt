/*
 * Natune (2026)
 * Natune's CompactControlCircle: the round buttons beside the compact mini player.
 * ArchiveTune (2026) | © Rukamori — github.com/rukamori | Portions © vossgraves — github.com/vossgraves
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.navigation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.metrolist.shared.ui.natune.glass.PlatformBackdrop
import com.metrolist.shared.ui.natune.glass.glassGlowOverlay
import com.metrolist.shared.ui.natune.glass.liquidGlass
import com.metrolist.shared.ui.natune.glass.liquidGlassEligible

/** Liquid glass when a [backdrop] is available, otherwise a solid circle in the same tone as the mini player. */
@Composable
fun CompactControlCircle(
    painter: Painter,
    contentDescription: String?,
    onClick: () -> Unit,
    backdrop: PlatformBackdrop?,
    glowStrength: Float,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    if (backdrop != null && liquidGlassEligible(backdrop)) {
        Box(
            modifier =
                modifier
                    .size(CompactControlSize)
                    .liquidGlass(
                        backdrop = backdrop,
                        shape = CircleShape,
                        interactive = true,
                        baseColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ).glassGlowOverlay(glowStrength, CircleShape)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painter, contentDescription, Modifier.size(24.dp), tint)
        }
    } else {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier =
                modifier
                    .size(CompactControlSize)
                    // Ahead of the clip: a shadow inside the clipped bounds would never show.
                    .shadow(3.dp, CircleShape)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onClick),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(painter, contentDescription, Modifier.size(24.dp), tint)
            }
        }
    }
}
