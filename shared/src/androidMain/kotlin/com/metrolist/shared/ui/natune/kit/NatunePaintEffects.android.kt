/*
 * Natune (2026)
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.kit

import android.graphics.BlurMaskFilter
import androidx.compose.ui.graphics.Paint

// Compose still offers no non-deprecated way to reach the platform paint from common-typed Paint.
@Suppress("DEPRECATION")
internal actual fun setPaintBlurMask(
    paint: Paint,
    radiusPx: Float,
) {
    paint.asFrameworkPaint().maskFilter = if (radiusPx > 0f) BlurMaskFilter(radiusPx, BlurMaskFilter.Blur.NORMAL) else null
}
