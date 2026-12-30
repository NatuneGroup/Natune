/*
 * Natune (2026)
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.kit

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope

/**
 * Draws [outline] in [color] with a Gaussian mask blur of [blurRadiusPx], as Natune's soft drop shadows
 * do. [overlay] blends it with the Overlay blend mode.
 */
internal expect fun DrawScope.drawBlurredOutline(
    outline: Outline,
    color: Color,
    blurRadiusPx: Float,
    overlay: Boolean,
)

/** The outline as a path, for platform canvases that draw paths rather than outlines. */
internal fun Outline.toNatunePath(): Path =
    when (this) {
        is Outline.Rectangle -> Path().apply { addRect(rect) }
        is Outline.Rounded -> Path().apply { addRoundRect(roundRect) }
        is Outline.Generic -> path
    }
