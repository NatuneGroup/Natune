/*
 * Natune (2026)
 * Natune settings pages hosted inside the Mochy settings shell.
 * GPL-3.0 License | Contributors: see git history
 */

@file:OptIn(ExperimentalMaterial3Api::class)

package com.metrolist.shared.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.close
import com.metrolist.shared.generated.resources.mochy_hide_settings_descriptions
import com.metrolist.shared.generated.resources.mochy_hide_settings_descriptions_description
import com.metrolist.shared.generated.resources.mochy_modules_catalog_url
import com.metrolist.shared.generated.resources.mochy_modules_catalog_url_description
import com.metrolist.shared.generated.resources.natune_aod_brightness
import com.metrolist.shared.generated.resources.natune_aod_enabled
import com.metrolist.shared.generated.resources.natune_app_font
import com.metrolist.shared.generated.resources.natune_artwork_corner_radius
import com.metrolist.shared.generated.resources.natune_custom_font_pick
import com.metrolist.shared.generated.resources.natune_dark_theme_brightness
import com.metrolist.shared.generated.resources.natune_home_design_title
import com.metrolist.shared.generated.resources.natune_home_greeting
import com.metrolist.shared.generated.resources.natune_home_greeting_text
import com.metrolist.shared.generated.resources.natune_home_hero
import com.metrolist.shared.generated.resources.natune_home_mood_chips
import com.metrolist.shared.generated.resources.natune_home_quick_picks
import com.metrolist.shared.generated.resources.natune_home_speed_dial
import com.metrolist.shared.generated.resources.natune_home_style
import com.metrolist.shared.generated.resources.natune_interface_style
import com.metrolist.shared.generated.resources.natune_interface_style_description
import com.metrolist.shared.generated.resources.natune_library_style
import com.metrolist.shared.generated.resources.natune_liquid_glass_adaptive
import com.metrolist.shared.generated.resources.natune_liquid_glass_blur
import com.metrolist.shared.generated.resources.natune_liquid_glass_chromatic
import com.metrolist.shared.generated.resources.natune_liquid_glass_depth
import com.metrolist.shared.generated.resources.natune_liquid_glass_enabled
import com.metrolist.shared.generated.resources.natune_liquid_glass_intensity
import com.metrolist.shared.generated.resources.natune_liquid_glass_overview
import com.metrolist.shared.generated.resources.natune_liquid_glass_refraction_amount
import com.metrolist.shared.generated.resources.natune_liquid_glass_refraction_height
import com.metrolist.shared.generated.resources.natune_liquid_glass_reset
import com.metrolist.shared.generated.resources.natune_liquid_glass_shadow
import com.metrolist.shared.generated.resources.natune_liquid_glass_tint
import com.metrolist.shared.generated.resources.natune_liquid_glass_title
import com.metrolist.shared.generated.resources.natune_liquid_glass_vibrancy
import com.metrolist.shared.generated.resources.natune_lyrics_background
import com.metrolist.shared.generated.resources.natune_lyrics_background_description
import com.metrolist.shared.generated.resources.natune_lyrics_blur_inactive
import com.metrolist.shared.generated.resources.natune_lyrics_center
import com.metrolist.shared.generated.resources.natune_lyrics_font_size
import com.metrolist.shared.generated.resources.natune_lyrics_glow_active
import com.metrolist.shared.generated.resources.natune_lyrics_line_spacing
import com.metrolist.shared.generated.resources.natune_lyrics_renderer
import com.metrolist.shared.generated.resources.natune_lyrics_renderer_description
import com.metrolist.shared.generated.resources.natune_lyrics_romanization
import com.metrolist.shared.generated.resources.natune_lyrics_share_dark
import com.metrolist.shared.generated.resources.natune_lyrics_title
import com.metrolist.shared.generated.resources.natune_lyrics_translation
import com.metrolist.shared.generated.resources.natune_lyrics_v2_bounce
import com.metrolist.shared.generated.resources.natune_lyrics_v2_fill_width
import com.metrolist.shared.generated.resources.natune_lyrics_v2_glow
import com.metrolist.shared.generated.resources.natune_lyrics_v2_line_bounce
import com.metrolist.shared.generated.resources.natune_lyrics_v2_soft_reveal
import com.metrolist.shared.generated.resources.natune_lyrics_word_by_word
import com.metrolist.shared.generated.resources.natune_mini_player_background
import com.metrolist.shared.generated.resources.natune_mini_player_background_description
import com.metrolist.shared.generated.resources.natune_nav_bar_compact
import com.metrolist.shared.generated.resources.natune_nav_bar_corner
import com.metrolist.shared.generated.resources.natune_nav_bar_height
import com.metrolist.shared.generated.resources.natune_nav_bar_icon_size
import com.metrolist.shared.generated.resources.natune_nav_bar_labels
import com.metrolist.shared.generated.resources.natune_nav_bar_style
import com.metrolist.shared.generated.resources.natune_nav_bar_width
import com.metrolist.shared.generated.resources.natune_palette_style
import com.metrolist.shared.generated.resources.natune_player_audio_quality_badge
import com.metrolist.shared.generated.resources.natune_player_background_style
import com.metrolist.shared.generated.resources.natune_player_background_style_description
import com.metrolist.shared.generated.resources.natune_player_design_style
import com.metrolist.shared.generated.resources.natune_player_design_style_description
import com.metrolist.shared.generated.resources.natune_player_design_title
import com.metrolist.shared.generated.resources.natune_player_menu_style
import com.metrolist.shared.generated.resources.natune_player_menu_style_description
import com.metrolist.shared.generated.resources.natune_player_show_lyrics_button
import com.metrolist.shared.generated.resources.natune_player_show_next_up_hint
import com.metrolist.shared.generated.resources.natune_player_slider_style
import com.metrolist.shared.generated.resources.natune_player_slider_style_description
import com.metrolist.shared.generated.resources.natune_player_vinyl_spin
import com.metrolist.shared.generated.resources.natune_search_bar_position
import com.metrolist.shared.generated.resources.natune_style_apple_music
import com.metrolist.shared.generated.resources.natune_style_bitchord
import com.metrolist.shared.generated.resources.natune_style_custom
import com.metrolist.shared.generated.resources.natune_style_expressive
import com.metrolist.shared.generated.resources.natune_style_flamingo
import com.metrolist.shared.generated.resources.natune_style_looper
import com.metrolist.shared.generated.resources.natune_style_metrolist
import com.metrolist.shared.generated.resources.natune_style_simpmusic
import com.metrolist.shared.generated.resources.natune_style_spatialflow
import com.metrolist.shared.generated.resources.natune_style_tiktok
import com.metrolist.shared.generated.resources.spotify_home_enable
import com.metrolist.shared.settings.LiquidGlassTuningValues
import com.metrolist.shared.settings.NatuneAppFontPreference
import com.metrolist.shared.settings.NatuneHomeScreenStyle
import com.metrolist.shared.settings.NatuneInterfaceStyle
import com.metrolist.shared.settings.NatuneLibraryStyle
import com.metrolist.shared.settings.NatuneLyricsRendererStyle
import com.metrolist.shared.settings.NatuneMiniPlayerBackgroundStyle
import com.metrolist.shared.settings.NatuneNavigationBarCompactBehavior
import com.metrolist.shared.settings.NatuneNavigationBarStyle
import com.metrolist.shared.settings.NatunePaletteStyle
import com.metrolist.shared.settings.NatunePlayerBackgroundStyle
import com.metrolist.shared.settings.NatunePlayerDesignStyle
import com.metrolist.shared.settings.NatunePlayerMenuStyle
import com.metrolist.shared.settings.NatuneSearchBarPosition
import com.metrolist.shared.settings.NatuneSliderStyle
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.settings.applyNatuneInterfaceStyle
import com.metrolist.shared.settings.currentLiquidGlassTuning
import com.metrolist.shared.settings.currentNatuneInterfaceStyle
import com.metrolist.shared.settings.resetLiquidGlassTuning
import com.metrolist.shared.settings.setNatunePlayerMenuStyle
import com.metrolist.shared.spotifyimport.spotifyHomeCatalog
import com.metrolist.shared.ui.natune.home.spotifyHomeEnabled
import com.metrolist.shared.ui.theme.rememberNatuneFontFilePicker
import com.metrolist.shared.ui.theme.saveNatuneCustomFont
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

@Composable
private fun NatuneSettingsPage(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(text = title, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))
        content()
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun NatuneSwitchRow(
    title: String,
    description: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            if (!description.isNullOrBlank()) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun NatuneSliderRow(
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    description: String? = null,
    onChange: (Float) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(text = value.roundToInt().toString(), style = MaterialTheme.typography.labelLarge)
        }
        if (!description.isNullOrBlank()) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(value = value, onValueChange = onChange, valueRange = valueRange, steps = steps)
    }
}

@Composable
internal inline fun <reified E : Enum<E>> NatuneEnumChoice(
    title: String,
    description: String?,
    current: E,
    labels: Map<E, String>,
    crossinline onSelect: (E) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().clickable { open = true }.padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            if (!description.isNullOrBlank()) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = labels[current] ?: natuneReadableName(current.name),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(title) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    enumValues<E>().forEach { option ->
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelect(option)
                                        open = false
                                    }.padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = option == current, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Text(labels[option] ?: natuneReadableName(option.name))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { open = false }) { Text(stringResource(Res.string.close)) }
            },
        )
    }
}

internal fun natuneReadableName(name: String): String =
    name.split('_').joinToString(" ") { part ->
        part.lowercase().replaceFirstChar { it.uppercaseChar() }
    }

@Composable
private fun natunePlayerStyleLabel(style: NatunePlayerDesignStyle): String =
    when (style) {
        NatunePlayerDesignStyle.APPLE_MUSIC -> stringResource(Res.string.natune_style_apple_music)
        NatunePlayerDesignStyle.BITCHORD -> stringResource(Res.string.natune_style_bitchord)
        NatunePlayerDesignStyle.TIKTOK -> stringResource(Res.string.natune_style_tiktok)
        NatunePlayerDesignStyle.SIMPMUSIC -> stringResource(Res.string.natune_style_simpmusic)
        NatunePlayerDesignStyle.SPATIALFLOW -> stringResource(Res.string.natune_style_spatialflow)
        NatunePlayerDesignStyle.LOOPER -> stringResource(Res.string.natune_style_looper)
        NatunePlayerDesignStyle.FLAMINGO -> stringResource(Res.string.natune_style_flamingo)
        NatunePlayerDesignStyle.METROLIST_KMP -> stringResource(Res.string.natune_style_metrolist)
        else -> style.name
    }

@Composable
private fun natuneInterfaceStyleLabel(style: NatuneInterfaceStyle): String =
    when (style) {
        NatuneInterfaceStyle.APPLE_MUSIC -> stringResource(Res.string.natune_style_apple_music)
        NatuneInterfaceStyle.MATERIAL_EXPRESSIVE -> stringResource(Res.string.natune_style_expressive)
        NatuneInterfaceStyle.CUSTOM -> stringResource(Res.string.natune_style_custom)
    }

@Composable
fun NatuneDesignSettingsScreen(modifier: Modifier = Modifier) {
    val settings = Settings.shared
    NatuneSettingsPage(title = stringResource(Res.string.natune_player_design_title), modifier = modifier) {
        NatuneEnumChoice(
            title = stringResource(Res.string.natune_interface_style),
            description = stringResource(Res.string.natune_interface_style_description),
            current = settings.currentNatuneInterfaceStyle(),
            labels = enumValues<NatuneInterfaceStyle>().associateWith { natuneInterfaceStyleLabel(it) },
            onSelect = { settings.applyNatuneInterfaceStyle(it) },
        )
        HorizontalDivider()
        NatuneEnumChoice(
            title = stringResource(Res.string.natune_player_design_style),
            description = stringResource(Res.string.natune_player_design_style_description),
            current = settings.natunePlayerDesignStyle,
            labels = enumValues<NatunePlayerDesignStyle>().associateWith { natunePlayerStyleLabel(it) },
            onSelect = { settings.natunePlayerDesignStyle = it },
        )
        NatuneEnumChoice(
            title = stringResource(Res.string.natune_player_background_style),
            description = stringResource(Res.string.natune_player_background_style_description),
            current = settings.natunePlayerBackgroundStyle,
            labels = emptyMap(),
            onSelect = { settings.natunePlayerBackgroundStyle = it },
        )
        NatuneEnumChoice(
            title = stringResource(Res.string.natune_player_slider_style),
            description = stringResource(Res.string.natune_player_slider_style_description),
            current = settings.natunePlayerSliderStyle,
            labels = emptyMap(),
            onSelect = { settings.natunePlayerSliderStyle = it },
        )
        NatuneEnumChoice(
            title = stringResource(Res.string.natune_player_menu_style),
            description = stringResource(Res.string.natune_player_menu_style_description),
            current = settings.natunePlayerMenuStyle,
            labels = emptyMap(),
            onSelect = { settings.setNatunePlayerMenuStyle(it) },
        )
        NatuneEnumChoice(
            title = stringResource(Res.string.natune_mini_player_background),
            description = stringResource(Res.string.natune_mini_player_background_description),
            current = settings.natuneMiniPlayerBackgroundStyle,
            labels = emptyMap(),
            onSelect = { settings.natuneMiniPlayerBackgroundStyle = it },
        )
        HorizontalDivider()
        NatuneSliderRow(
            title = stringResource(Res.string.natune_artwork_corner_radius),
            value = settings.natunePlayerArtworkCornerRadius,
            valueRange = 0f..48f,
            onChange = { settings.natunePlayerArtworkCornerRadius = it },
        )
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_player_show_lyrics_button),
            checked = settings.natunePlayerShowLyricsButton,
            onCheckedChange = { settings.natunePlayerShowLyricsButton = it },
        )
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_player_show_next_up_hint),
            checked = settings.natunePlayerShowNextUpHint,
            onCheckedChange = { settings.natunePlayerShowNextUpHint = it },
        )
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_player_vinyl_spin),
            checked = settings.natunePlayerVinylSpin,
            onCheckedChange = { settings.natunePlayerVinylSpin = it },
        )
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_player_audio_quality_badge),
            checked = settings.natunePlayerShowAudioQualityBadge,
            onCheckedChange = { settings.natunePlayerShowAudioQualityBadge = it },
        )
        HorizontalDivider()
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_aod_enabled),
            checked = settings.natunePlayerAodEnabled,
            onCheckedChange = { settings.natunePlayerAodEnabled = it },
        )
        NatuneSliderRow(
            title = stringResource(Res.string.natune_aod_brightness),
            value = settings.natunePlayerAodBrightness,
            valueRange = 0.1f..1f,
            onChange = { settings.natunePlayerAodBrightness = it },
        )
        HorizontalDivider()
        NatuneSwitchRow(
            title = stringResource(Res.string.mochy_hide_settings_descriptions),
            description = stringResource(Res.string.mochy_hide_settings_descriptions_description),
            checked = settings.hideSettingsDescriptions,
            onCheckedChange = { settings.hideSettingsDescriptions = it },
        )
        OutlinedTextField(
            value = settings.mochyModulesCatalogUrl,
            onValueChange = { settings.mochyModulesCatalogUrl = it },
            label = { Text(stringResource(Res.string.mochy_modules_catalog_url)) },
            supportingText = { Text(stringResource(Res.string.mochy_modules_catalog_url_description)) },
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            singleLine = true,
        )
    }
}

@Composable
fun NatuneLyricsSettingsScreen(modifier: Modifier = Modifier) {
    val settings = Settings.shared
    NatuneSettingsPage(title = stringResource(Res.string.natune_lyrics_title), modifier = modifier) {
        NatuneEnumChoice(
            title = stringResource(Res.string.natune_lyrics_renderer),
            description = stringResource(Res.string.natune_lyrics_renderer_description),
            current = settings.natuneLyricsRendererStyle,
            labels = emptyMap(),
            onSelect = { settings.natuneLyricsRendererStyle = it },
        )
        HorizontalDivider()
        NatuneEnumChoice(
            title = stringResource(Res.string.natune_lyrics_background),
            description = stringResource(Res.string.natune_lyrics_background_description),
            current = settings.natuneLyricsBackgroundStyle,
            labels = emptyMap(),
            onSelect = { settings.natuneLyricsBackgroundStyle = it },
        )
        HorizontalDivider()
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_lyrics_word_by_word),
            checked = settings.natuneLyricsWordByWordEnabled,
            onCheckedChange = { settings.natuneLyricsWordByWordEnabled = it },
        )
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_lyrics_blur_inactive),
            checked = settings.natuneLyricsBlurInactive,
            onCheckedChange = { settings.natuneLyricsBlurInactive = it },
        )
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_lyrics_glow_active),
            checked = settings.natuneLyricsGlowActive,
            onCheckedChange = { settings.natuneLyricsGlowActive = it },
        )
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_lyrics_center),
            checked = settings.natuneLyricsCenterAligned,
            onCheckedChange = { settings.natuneLyricsCenterAligned = it },
        )
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_lyrics_romanization),
            checked = settings.natuneLyricsShowRomanization,
            onCheckedChange = { settings.natuneLyricsShowRomanization = it },
        )
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_lyrics_translation),
            checked = settings.natuneLyricsShowTranslation,
            onCheckedChange = { settings.natuneLyricsShowTranslation = it },
        )
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_lyrics_share_dark),
            checked = settings.natuneLyricsShareCardDark,
            onCheckedChange = { settings.natuneLyricsShareCardDark = it },
        )
        HorizontalDivider()
        NatuneSliderRow(
            title = stringResource(Res.string.natune_lyrics_font_size),
            value = settings.natuneLyricsFontSize,
            valueRange = 16f..40f,
            onChange = { settings.natuneLyricsFontSize = it },
        )
        NatuneSliderRow(
            title = stringResource(Res.string.natune_lyrics_line_spacing),
            value = settings.natuneLyricsLineSpacing,
            valueRange = 1f..2.2f,
            onChange = { settings.natuneLyricsLineSpacing = it },
        )
        HorizontalDivider()
        NatuneSliderRow(
            title = stringResource(Res.string.natune_lyrics_v2_bounce),
            value = settings.natuneLyricsV2BounceFactor,
            valueRange = 0f..2f,
            onChange = { settings.natuneLyricsV2BounceFactor = it },
        )
        NatuneSliderRow(
            title = stringResource(Res.string.natune_lyrics_v2_glow),
            value = settings.natuneLyricsV2GlowFactor,
            valueRange = 0f..2f,
            onChange = { settings.natuneLyricsV2GlowFactor = it },
        )
        NatuneSliderRow(
            title = stringResource(Res.string.natune_lyrics_v2_fill_width),
            value = settings.natuneLyricsV2FillTransitionWidth,
            valueRange = 0f..24f,
            onChange = { settings.natuneLyricsV2FillTransitionWidth = it },
        )
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_lyrics_v2_line_bounce),
            checked = settings.natuneLyricsV2LrcBounce,
            onCheckedChange = { settings.natuneLyricsV2LrcBounce = it },
        )
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_lyrics_v2_soft_reveal),
            checked = settings.natuneLyricsV2SoftWordReveal,
            onCheckedChange = { settings.natuneLyricsV2SoftWordReveal = it },
        )
    }
}

@Composable
fun NatuneLiquidGlassSettingsScreen(modifier: Modifier = Modifier) {
    val settings = Settings.shared
    NatuneSettingsPage(title = stringResource(Res.string.natune_liquid_glass_title), modifier = modifier) {
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_liquid_glass_enabled),
            checked = settings.natuneLiquidGlassEnabled,
            onCheckedChange = { settings.natuneLiquidGlassEnabled = it },
        )
        NatuneEnumChoice(
            title = stringResource(Res.string.natune_liquid_glass_intensity),
            description = null,
            current = settings.currentLiquidGlassTuning().intensity,
            labels = emptyMap(),
            onSelect = { settings.natuneLiquidGlassIntensity = it.name },
        )
        HorizontalDivider()
        NatuneSliderRow(
            title = stringResource(Res.string.natune_liquid_glass_refraction_height),
            value = settings.natuneLiquidGlassRefractionHeight,
            valueRange = 0f..1f,
            onChange = { settings.natuneLiquidGlassRefractionHeight = it },
        )
        NatuneSliderRow(
            title = stringResource(Res.string.natune_liquid_glass_refraction_amount),
            value = settings.natuneLiquidGlassRefractionAmount,
            valueRange = 0f..2f,
            onChange = { settings.natuneLiquidGlassRefractionAmount = it },
        )
        NatuneSliderRow(
            title = stringResource(Res.string.natune_liquid_glass_blur),
            value = settings.natuneLiquidGlassBlurRadius,
            valueRange = 0f..2f,
            onChange = { settings.natuneLiquidGlassBlurRadius = it },
        )
        NatuneSliderRow(
            title = stringResource(Res.string.natune_liquid_glass_tint),
            value = settings.natuneLiquidGlassTintOpacity,
            valueRange = 0f..2f,
            onChange = { settings.natuneLiquidGlassTintOpacity = it },
        )
        NatuneSliderRow(
            title = stringResource(Res.string.natune_liquid_glass_shadow),
            value = settings.natuneLiquidGlassShadowDepth,
            valueRange = 0f..1f,
            onChange = { settings.natuneLiquidGlassShadowDepth = it },
        )
        HorizontalDivider()
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_liquid_glass_depth),
            checked = settings.natuneLiquidGlassDepth3D,
            onCheckedChange = { settings.natuneLiquidGlassDepth3D = it },
        )
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_liquid_glass_chromatic),
            checked = settings.natuneLiquidGlassChromaticAberration,
            onCheckedChange = { settings.natuneLiquidGlassChromaticAberration = it },
        )
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_liquid_glass_vibrancy),
            checked = settings.natuneLiquidGlassBackdropVibrancy,
            onCheckedChange = { settings.natuneLiquidGlassBackdropVibrancy = it },
        )
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_liquid_glass_adaptive),
            checked = settings.natuneLiquidGlassAdaptiveLuminance,
            onCheckedChange = { settings.natuneLiquidGlassAdaptiveLuminance = it },
        )
        Spacer(Modifier.height(8.dp))
        TextButton(
            onClick = { settings.resetLiquidGlassTuning() },
        ) {
            Text(stringResource(Res.string.natune_liquid_glass_reset))
        }
    }
}

@Composable
fun NatuneHomeDesignSettingsScreen(modifier: Modifier = Modifier) {
    val settings = Settings.shared
    NatuneSettingsPage(title = stringResource(Res.string.natune_home_design_title), modifier = modifier) {
        if (spotifyHomeCatalog != null) {
            NatuneSwitchRow(
                title = stringResource(Res.string.spotify_home_enable),
                checked = settings.spotifyHomeEnabled,
                onCheckedChange = { settings.spotifyHomeEnabled = it },
            )
        }
        NatuneEnumChoice(
            title = stringResource(Res.string.natune_home_style),
            description = null,
            current = settings.natuneHomeScreenStyle,
            labels = emptyMap(),
            onSelect = { settings.natuneHomeScreenStyle = it },
        )
        NatuneEnumChoice(
            title = stringResource(Res.string.natune_nav_bar_style),
            description = null,
            current = settings.natuneNavigationBarStyle,
            labels = emptyMap(),
            onSelect = { settings.natuneNavigationBarStyle = it },
        )
        NatuneEnumChoice(
            title = stringResource(Res.string.natune_nav_bar_compact),
            description = null,
            current = settings.natuneNavigationBarCompactBehavior,
            labels = emptyMap(),
            onSelect = { settings.natuneNavigationBarCompactBehavior = it },
        )
        NatuneEnumChoice(
            title = stringResource(Res.string.natune_search_bar_position),
            description = null,
            current = settings.natuneSearchBarPosition,
            labels = emptyMap(),
            onSelect = { settings.natuneSearchBarPosition = it },
        )
        NatuneEnumChoice(
            title = stringResource(Res.string.natune_library_style),
            description = null,
            current = settings.natuneLibraryStyle,
            labels = emptyMap(),
            onSelect = { settings.natuneLibraryStyle = it },
        )
        NatuneEnumChoice(
            title = stringResource(Res.string.natune_app_font),
            description = null,
            current = settings.natuneAppFont,
            labels = emptyMap(),
            onSelect = { settings.natuneAppFont = it },
        )
        if (settings.natuneAppFont == NatuneAppFontPreference.CUSTOM) {
            val pickFont = rememberNatuneFontFilePicker { bytes -> saveNatuneCustomFont(bytes) }
            TextButton(onClick = pickFont, modifier = Modifier.padding(horizontal = 12.dp)) {
                Text(stringResource(Res.string.natune_custom_font_pick))
            }
        }
        NatuneEnumChoice(
            title = stringResource(Res.string.natune_palette_style),
            description = null,
            current = settings.natunePaletteStyle,
            labels = emptyMap(),
            onSelect = { settings.natunePaletteStyle = it },
        )
        HorizontalDivider()
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_home_quick_picks),
            checked = settings.natuneHomeShowQuickPicks,
            onCheckedChange = { settings.natuneHomeShowQuickPicks = it },
        )
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_home_speed_dial),
            checked = settings.natuneHomeShowSpeedDial,
            onCheckedChange = { settings.natuneHomeShowSpeedDial = it },
        )
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_home_hero),
            checked = settings.natuneHomeShowHeroCard,
            onCheckedChange = { settings.natuneHomeShowHeroCard = it },
        )
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_home_mood_chips),
            checked = settings.natuneHomeShowMoodChips,
            onCheckedChange = { settings.natuneHomeShowMoodChips = it },
        )
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_home_greeting),
            checked = settings.natuneHomeShowGreeting,
            onCheckedChange = { settings.natuneHomeShowGreeting = it },
        )
        OutlinedTextField(
            value = settings.natuneHomeGreetingText,
            onValueChange = { settings.natuneHomeGreetingText = it },
            label = { Text(stringResource(Res.string.natune_home_greeting_text)) },
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            singleLine = true,
        )
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_nav_bar_labels),
            checked = settings.natuneNavigationBarShowLabels,
            onCheckedChange = { settings.natuneNavigationBarShowLabels = it },
        )
        HorizontalDivider()
        NatuneSliderRow(
            title = stringResource(Res.string.natune_nav_bar_height),
            value = settings.natuneNavigationBarHeight,
            valueRange = 48f..88f,
            onChange = { settings.natuneNavigationBarHeight = it },
        )
        NatuneSliderRow(
            title = stringResource(Res.string.natune_nav_bar_width),
            value = settings.natuneNavigationBarWidth,
            valueRange = 0.6f..1f,
            onChange = { settings.natuneNavigationBarWidth = it },
        )
        NatuneSliderRow(
            title = stringResource(Res.string.natune_nav_bar_corner),
            value = settings.natuneNavigationBarCornerRadius,
            valueRange = 8f..40f,
            onChange = { settings.natuneNavigationBarCornerRadius = it },
        )
        NatuneSliderRow(
            title = stringResource(Res.string.natune_nav_bar_icon_size),
            value = settings.natuneNavigationBarIconSize,
            valueRange = 18f..30f,
            onChange = { settings.natuneNavigationBarIconSize = it },
        )
        NatuneSliderRow(
            title = stringResource(Res.string.natune_dark_theme_brightness),
            value = settings.natuneDarkThemeBrightness,
            valueRange = 0f..1f,
            onChange = { settings.natuneDarkThemeBrightness = it },
        )
    }
}
