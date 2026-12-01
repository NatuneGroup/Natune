/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.metrolist.shared.ui.natune.player.looper

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.natune_looper_jost_bold
import com.metrolist.shared.generated.resources.natune_looper_jost_medium
import com.metrolist.shared.generated.resources.natune_looper_jost_regular
import com.metrolist.shared.generated.resources.natune_looper_jost_semibold
import org.jetbrains.compose.resources.Font

@Composable
internal fun looperJost(): FontFamily =
    FontFamily(
        Font(Res.font.natune_looper_jost_regular, FontWeight.Normal),
        Font(Res.font.natune_looper_jost_medium, FontWeight.Medium),
        Font(Res.font.natune_looper_jost_semibold, FontWeight.SemiBold),
        Font(Res.font.natune_looper_jost_bold, FontWeight.Bold),
    )

@Composable
internal fun looperTypography(): Typography {
    val jost = looperJost()
    return Typography(
        titleLarge = TextStyle(fontFamily = jost, fontWeight = FontWeight.Bold, fontSize = 24.sp, letterSpacing = 0.3.sp),
        titleMedium = TextStyle(fontFamily = jost, fontWeight = FontWeight.Normal, fontSize = 18.sp, letterSpacing = 0.2.sp),
        titleSmall = TextStyle(fontFamily = jost, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
        bodyLarge = TextStyle(fontFamily = jost, fontWeight = FontWeight.Normal, fontSize = 16.sp),
        bodyMedium = TextStyle(fontFamily = jost, fontWeight = FontWeight.Medium, fontSize = 14.sp),
        bodySmall = TextStyle(fontFamily = jost, fontWeight = FontWeight.Normal, fontSize = 12.sp),
        labelLarge = TextStyle(fontFamily = jost, fontWeight = FontWeight.Medium, fontSize = 14.sp),
        labelMedium = TextStyle(fontFamily = jost, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, fontFeatureSettings = "tnum"),
        labelSmall = TextStyle(fontFamily = jost, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, letterSpacing = 0.5.sp),
    )
}
