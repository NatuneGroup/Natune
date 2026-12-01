/*
 * Natune (2026)
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.kit

import androidx.compose.ui.graphics.Paint
import org.jetbrains.skia.FilterBlurMode
import org.jetbrains.skia.MaskFilter

// Compose still offers no non-deprecated way to reach the platform paint from common-typed Paint.
@Suppress("DEPRECATION")
internal actual fun setPaintBlurMask(
    paint: Paint,
    radiusPx: Float,
) {
    // Android's BlurMaskFilter takes a radius; Skia takes a sigma, which is about half of it.
    paint.asFrameworkPaint().maskFilter = if (radiusPx > 0f) MaskFilter.makeBlur(FilterBlurMode.NORMAL, radiusPx / 2f) else null
}
