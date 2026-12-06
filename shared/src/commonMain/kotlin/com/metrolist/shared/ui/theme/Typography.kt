/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.mochy_inter_bold
import com.metrolist.shared.generated.resources.mochy_inter_medium
import com.metrolist.shared.generated.resources.mochy_inter_regular
import com.metrolist.shared.generated.resources.mochy_inter_semibold
import com.metrolist.shared.generated.resources.natune_poppins
import com.metrolist.shared.generated.resources.natune_sfpro_display_bold
import com.metrolist.shared.settings.NatuneAppFontPreference
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.settings.resolveAppLanguageTag
import com.metrolist.shared.state.GlobalYouTube
import org.jetbrains.compose.resources.Font

@Composable
fun mochyInterFontFamily(): FontFamily =
    FontFamily(
        Font(Res.font.mochy_inter_regular, FontWeight.Normal),
        Font(Res.font.mochy_inter_medium, FontWeight.Medium),
        Font(Res.font.mochy_inter_semibold, FontWeight.SemiBold),
        Font(Res.font.mochy_inter_bold, FontWeight.Bold),
    )

/** Natune's default app font: Poppins. */
@Composable
fun natunePoppinsFontFamily(): FontFamily = FontFamily(Font(Res.font.natune_poppins, FontWeight.Normal))

/**
 * The font lyrics are drawn in: SF Pro Display Bold while the app font is the Natune default, otherwise
 * the font the reader chose for the app.
 */
@Composable
fun natuneLyricsFontFamily(): FontFamily {
    val appFamily = MaterialTheme.typography.bodyLarge.fontFamily
    return if (appFamily == natunePoppinsFontFamily()) {
        FontFamily(Font(Res.font.natune_sfpro_display_bold, FontWeight.Normal))
    } else {
        appFamily ?: FontFamily.Default
    }
}

@Composable
fun currentAppLocaleList(): LocaleList = resolveAppLocaleList(Settings.shared.appLanguage, systemLocaleList())

@Composable
internal expect fun systemLocaleList(): LocaleList

internal fun resolveAppLocaleList(
    configuredLanguage: String,
    systemLocales: LocaleList,
): LocaleList {
    if (configuredLanguage.isBlank() || configuredLanguage.equals(GlobalYouTube.SYSTEM, ignoreCase = true)) {
        return systemLocales
    }
    val primaryTag = resolveAppLanguageTag(configuredLanguage, systemLocales.map { it.toLanguageTag() })
    if (primaryTag.isBlank()) return systemLocales
    val primary = Locale(primaryTag)
    val fallbacks = systemLocales.localeList.filterNot { it.toLanguageTag().equals(primaryTag, ignoreCase = true) }
    return LocaleList(listOf(primary) + fallbacks)
}

@Composable
expect fun localeAwareSystemFontFamily(languageTag: String): FontFamily

internal val LocalPlatformAppFont = compositionLocalOf<FontFamily?> { null }

@Composable
fun MetrolistTypography(
    localeList: LocaleList = currentAppLocaleList(),
    font: FontFamily? = null,
    platformFont: FontFamily? = LocalPlatformAppFont.current,
): Typography {
    val resolvedFont =
        font ?: when (Settings.shared.natuneAppFont) {
            NatuneAppFontPreference.INTER -> mochyInterFontFamily()
            NatuneAppFontPreference.DEFAULT -> natunePoppinsFontFamily()
            NatuneAppFontPreference.CUSTOM -> rememberNatuneCustomFontFamily() ?: platformFont ?: natunePoppinsFontFamily()
            NatuneAppFontPreference.SYSTEM -> localeAwareSystemFontFamily(localeList[0].toLanguageTag())
            NatuneAppFontPreference.PLATFORM -> platformFont ?: natunePoppinsFontFamily()
        }
    return remember(localeList, resolvedFont) {
        val font = resolvedFont
        Typography(
            fontFamily = font,
            displayLarge =
                TextStyle(
                    fontFamily = font,
                    fontWeight = FontWeight.Normal,
                    localeList = localeList,
                    fontSize = 57.sp,
                    lineHeight = 64.sp,
                    letterSpacing = 0.sp,
                ),
            displayMedium =
                TextStyle(
                    fontFamily = font,
                    fontWeight = FontWeight.Normal,
                    fontSize = 45.sp,
                    localeList = localeList,
                    lineHeight = 52.sp,
                    letterSpacing = 0.sp,
                ),
            displaySmall =
                TextStyle(
                    fontFamily = font,
                    fontWeight = FontWeight.Normal,
                    fontSize = 36.sp,
                    localeList = localeList,
                    lineHeight = 44.sp,
                    letterSpacing = 0.sp,
                ),
            headlineLarge =
                TextStyle(
                    fontFamily = font,
                    fontWeight = FontWeight.Normal,
                    fontSize = 32.sp,
                    localeList = localeList,
                    lineHeight = 40.sp,
                    letterSpacing = 0.sp,
                ),
            headlineMedium =
                TextStyle(
                    fontFamily = font,
                    fontWeight = FontWeight.Normal,
                    fontSize = 28.sp,
                    localeList = localeList,
                    lineHeight = 36.sp,
                    letterSpacing = 0.sp,
                ),
            headlineSmall =
                TextStyle(
                    fontFamily = font,
                    fontWeight = FontWeight.Normal,
                    fontSize = 24.sp,
                    localeList = localeList,
                    lineHeight = 32.sp,
                    letterSpacing = 0.sp,
                ),
            titleLarge =
                TextStyle(
                    fontFamily = font,
                    fontWeight = FontWeight.Normal,
                    localeList = localeList,
                    fontSize = 22.sp,
                    lineHeight = 28.sp,
                    letterSpacing = 0.sp,
                ),
            titleMedium =
                TextStyle(
                    fontFamily = font,
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp,
                    localeList = localeList,
                    lineHeight = 24.sp,
                    letterSpacing = 0.15.sp,
                ),
            titleSmall =
                TextStyle(
                    fontFamily = font,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    localeList = localeList,
                    lineHeight = 20.sp,
                    letterSpacing = 0.1.sp,
                ),
            bodyLarge =
                TextStyle(
                    fontFamily = font,
                    fontWeight = FontWeight.Normal,
                    fontSize = 16.sp,
                    localeList = localeList,
                    lineHeight = 24.sp,
                    letterSpacing = 0.5.sp,
                ),
            bodyMedium =
                TextStyle(
                    fontFamily = font,
                    fontWeight = FontWeight.Normal,
                    fontSize = 14.sp,
                    localeList = localeList,
                    lineHeight = 20.sp,
                    letterSpacing = 0.25.sp,
                ),
            bodySmall =
                TextStyle(
                    fontFamily = font,
                    fontWeight = FontWeight.Normal,
                    fontSize = 12.sp,
                    localeList = localeList,
                    lineHeight = 16.sp,
                    letterSpacing = 0.4.sp,
                ),
            labelLarge =
                TextStyle(
                    fontFamily = font,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    localeList = localeList,
                    lineHeight = 20.sp,
                    letterSpacing = 0.1.sp,
                ),
            labelMedium =
                TextStyle(
                    fontFamily = font,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    localeList = localeList,
                    lineHeight = 16.sp,
                    letterSpacing = 0.5.sp,
                ),
            labelSmall =
                TextStyle(
                    fontFamily = font,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    localeList = localeList,
                    lineHeight = 16.sp,
                    letterSpacing = 0.5.sp,
                ),
        )
    }
}
