/*
 * Natune (2026)
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.kit

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb

internal actual fun DrawScope.drawBlurredOutline(
    outline: Outline,
    color: Color,
    blurRadiusPx: Float,
    overlay: Boolean,
) {
    val path = Path().apply { addOutline(outline) }.asAndroidPath()
    val paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color.toArgb()
            if (overlay) xfermode = PorterDuffXfermode(PorterDuff.Mode.OVERLAY)
            if (blurRadiusPx > 0f) maskFilter = BlurMaskFilter(blurRadiusPx, BlurMaskFilter.Blur.NORMAL)
        }
    drawIntoCanvas { canvas -> canvas.nativeCanvas.drawPath(path, paint) }
}
