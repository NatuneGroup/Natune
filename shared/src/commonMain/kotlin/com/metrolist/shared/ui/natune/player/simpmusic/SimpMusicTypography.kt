/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * The SimpMusic player style's type: SimpMusic (github.com/maxrave-dev/SimpMusic, GPL-3.0) renders
 * its whole UI in Poppins with weights per style; this is its Typo.kt mapping, one for one, for the
 * styles the player reads. Colours stay explicit at every call site. Kotlin Multiplatform port.
 */

package com.metrolist.shared.ui.natune.player.simpmusic

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.takeOrElse
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.natune_simpmusic_poppins
import org.jetbrains.compose.resources.Font

@Composable
internal fun simpMusicTypography(): Typography {
    val poppins = FontFamily(Font(Res.font.natune_simpmusic_poppins))

    fun style(
        size: Int,
        weight: FontWeight,
    ) = TextStyle(fontSize = size.sp, fontWeight = weight, fontFamily = poppins)
    return Typography(
        titleSmall = style(13, FontWeight.SemiBold),
        titleMedium = style(18, FontWeight.SemiBold),
        titleLarge = style(25, FontWeight.Bold),
        bodySmall = style(11, FontWeight.Normal),
        bodyMedium = style(13, FontWeight.Normal),
        bodyLarge = style(18, FontWeight.Normal),
        displayLarge = style(20, FontWeight.Normal),
        headlineMedium = style(20, FontWeight.Bold),
        headlineLarge = style(23, FontWeight.Bold),
        labelMedium = style(16, FontWeight.Bold),
        labelSmall = style(14, FontWeight.SemiBold),
    )
}

/** The line height to measure against; every style here sets only a size, so fall back to it. */
internal fun TextStyle.resolvedLineHeight(): TextUnit = lineHeight.takeOrElse { fontSize }
