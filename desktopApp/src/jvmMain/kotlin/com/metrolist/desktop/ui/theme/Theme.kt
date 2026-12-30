/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.desktop.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import com.metrolist.desktop.state.app.UiState
import com.metrolist.desktop.utils.DesktopFontManager
import com.metrolist.desktop.utils.MatugenColors
import com.metrolist.desktop.utils.MatugenPalette
import com.metrolist.shared.settings.FontOption
import com.metrolist.shared.settings.NatuneAppFontPreference
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.theme.MetrolistTypography
import com.metrolist.shared.ui.theme.currentAppLocaleList
import com.metrolist.shared.ui.theme.localeAwareSystemFontFamily
import com.metrolist.shared.ui.theme.rememberDynamicColorScheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.metrolist.shared.ui.theme.MetrolistTheme as SharedMetrolistTheme

@Composable
private fun appFontFamily(languageTag: String): FontFamily? {
    val option =
        when (Settings.shared.natuneAppFont) {
            NatuneAppFontPreference.PLATFORM -> Settings.shared.appFont.takeIf { Settings.shared.hasSavedAppFont }
            NatuneAppFontPreference.CUSTOM -> FontOption.CUSTOM
            else -> null
        } ?: return null
    val systemFamily = localeAwareSystemFontFamily(languageTag)
    if (option == FontOption.SYSTEM) return systemFamily
    val revision = DesktopFontManager.revision
    val family by produceState<FontFamily?>(null, option, revision, languageTag) {
        value =
            withContext(Dispatchers.IO) {
                // Skia does not use TextStyle locales to choose a fallback font.
                DesktopFontManager.loadFontFamily(option)?.let {
                    if (DesktopFontManager.supportsLanguage(option, languageTag)) it else systemFamily
                }
            }
    }
    return family
}

@Composable
fun AppTypography(): Typography {
    val localeList = currentAppLocaleList()
    return MetrolistTypography(localeList, appFontFamily(localeList[0].toLanguageTag()))
}

/** Matugen has no contrast level, so high contrast generates a scheme from its primary color. */
@Composable
private fun matugenScheme(
    palette: MatugenPalette?,
    isDark: Boolean,
): ColorScheme? {
    val scheme = palette?.let { if (isDark) it.dark else it.light } ?: return null
    return if (Settings.shared.usesHighContrast) rememberDynamicColorScheme(scheme.primary, isDark) else scheme
}

@Composable
fun MetrolistTheme(
    seedColor: Color = UiState.seedColor,
    pureBlack: Boolean = Settings.shared.isPureBlackTheme(),
    content: @Composable () -> Unit,
) {
    val isDark = Settings.shared.getCurrentThemeIsDark()
    val matugen = MatugenColors.palette

    SharedMetrolistTheme(
        seedColor = seedColor,
        darkTheme = isDark,
        pureBlack = pureBlack,
        seedFromArtwork = UiState.seedFromArtwork,
        colorScheme = matugenScheme(matugen, isDark),
        playerDarkColorScheme = matugenScheme(matugen, isDark = true),
        typography = AppTypography(),
        content = content,
    )
}
