/*
 * Natune (2026)
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.kit

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asSkiaPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import org.jetbrains.skia.BlendMode
import org.jetbrains.skia.FilterBlurMode
import org.jetbrains.skia.MaskFilter
import org.jetbrains.skia.Paint

internal actual fun DrawScope.drawBlurredOutline(
    outline: Outline,
    color: Color,
    blurRadiusPx: Float,
    overlay: Boolean,
) {
    val path = Path().apply { addOutline(outline) }.asSkiaPath()
    val paint =
        Paint().apply {
            this.color = color.toArgb()
            if (overlay) blendMode = BlendMode.OVERLAY
            // Android's BlurMaskFilter takes a radius; Skia takes a sigma, which is about half of it.
            if (blurRadiusPx > 0f) maskFilter = MaskFilter.makeBlur(FilterBlurMode.NORMAL, blurRadiusPx / 2f)
        }
    drawIntoCanvas { canvas -> canvas.nativeCanvas.drawPath(path, paint) }
}
