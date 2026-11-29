/*
 * Natune KMP (2026)
 * Ported from Natune/ArchiveTune (© Rukamori, © vossgraves, GPL-3.0).
 * Palette styles, Apple Music palette accent, Yuma theme surfaces, and dark-brightness scaling.
 */

package com.metrolist.shared.ui.natune.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.materialkolor.PaletteStyle
import com.metrolist.shared.settings.NatunePaletteStyle
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.settings.currentLiquidGlassTuning
import com.metrolist.shared.ui.natune.glass.LocalLiquidGlassTuning

val NatuneDefaultSeedColor = Color(0xFFED5564)
val NatuneAppleMusicAccent = Color(0xFFFA243C)
val NatuneExpressiveSeedColor = Color(0xFF6750A4)
val NatuneYumaSeedColor = Color(0xFFE07A5F)

fun NatunePaletteStyle.toMaterialKolorStyle(): PaletteStyle =
    when (this) {
        NatunePaletteStyle.TONAL_SPOT -> PaletteStyle.TonalSpot
        NatunePaletteStyle.VIBRANT -> PaletteStyle.Vibrant
        NatunePaletteStyle.EXPRESSIVE -> PaletteStyle.Expressive
        NatunePaletteStyle.CONTENT -> PaletteStyle.Content
        NatunePaletteStyle.RAINBOW -> PaletteStyle.Rainbow
        NatunePaletteStyle.FRUIT_SALAD -> PaletteStyle.FruitSalad
        NatunePaletteStyle.NEUTRAL -> PaletteStyle.Neutral
        NatunePaletteStyle.MONOCHROME -> PaletteStyle.Monochrome
        NatunePaletteStyle.FIDELITY -> PaletteStyle.Fidelity
        NatunePaletteStyle.YUMA -> PaletteStyle.Expressive
    }

fun ColorScheme.applyNatuneThemeAdjustments(
    isDark: Boolean,
    settings: Settings = Settings.shared,
): ColorScheme {
    var scheme = this
    if (settings.natuneAppleMusicPalette) {
        scheme =
            scheme.copy(
                primary = NatuneAppleMusicAccent,
                onPrimary = Color.White,
                primaryContainer = NatuneAppleMusicAccent.copy(alpha = if (isDark) 0.24f else 0.14f),
                onPrimaryContainer = if (isDark) Color(0xFFFFD9DC) else Color(0xFF410008),
            )
    }
    if (isDark && settings.natuneYumaThemeEnabled) {
        scheme =
            scheme.copy(
                background = Color(0xFF0E0D0C),
                surface = Color(0xFF121110),
                surfaceContainerLowest = Color(0xFF0A0908),
                surfaceContainerLow = Color(0xFF171514),
                surfaceContainer = Color(0xFF1D1B19),
                surfaceContainerHigh = Color(0xFF252220),
                surfaceContainerHighest = Color(0xFF2E2A27),
            )
    }
    val brightness = settings.natuneDarkThemeBrightness.coerceIn(-0.5f, 0.5f)
    if (isDark && brightness != 0f) {
        val target = if (brightness > 0f) Color(0xFF2A2A2E) else Color.Black
        val fraction = if (brightness > 0f) brightness else -brightness
        scheme =
            scheme.copy(
                background = lerp(scheme.background, target, fraction),
                surface = lerp(scheme.surface, target, fraction),
                surfaceContainerLowest = lerp(scheme.surfaceContainerLowest, target, fraction),
                surfaceContainerLow = lerp(scheme.surfaceContainerLow, target, fraction),
                surfaceContainer = lerp(scheme.surfaceContainer, target, fraction),
                surfaceContainerHigh = lerp(scheme.surfaceContainerHigh, target, fraction),
                surfaceContainerHighest = lerp(scheme.surfaceContainerHighest, target, fraction),
            )
    }
    return scheme
}

@Composable
fun ProvideNatuneThemeContext(content: @Composable () -> Unit) {
    val tuning = Settings.shared.currentLiquidGlassTuning()
    CompositionLocalProvider(LocalLiquidGlassTuning provides tuning) {
        content()
    }
}
