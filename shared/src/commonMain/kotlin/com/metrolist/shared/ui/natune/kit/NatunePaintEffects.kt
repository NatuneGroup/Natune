/*
 * Natune (2026)
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.kit

import androidx.compose.ui.graphics.Paint

/** Gives [paint] a Gaussian mask blur of [radiusPx], as Natune's soft drop shadows draw with. */
internal expect fun setPaintBlurMask(
    paint: Paint,
    radiusPx: Float,
)
