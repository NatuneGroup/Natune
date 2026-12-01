/*
 * Natune (2026)
 * Natune settings pages hosted inside the shared settings screen.
 * GPL-3.0 License | Contributors: see git history
 */

@file:OptIn(ExperimentalMaterial3Api::class)

package com.metrolist.shared.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.audio_source_disabled
import com.metrolist.shared.generated.resources.cancel
import com.metrolist.shared.generated.resources.close
import com.metrolist.shared.generated.resources.general
import com.metrolist.shared.generated.resources.jiosaavn_audio_quality
import com.metrolist.shared.generated.resources.jiosaavn_credit
import com.metrolist.shared.generated.resources.jiosaavn_credit_description
import com.metrolist.shared.generated.resources.jiosaavn_enable
import com.metrolist.shared.generated.resources.jiosaavn_enable_description
import com.metrolist.shared.generated.resources.jiosaavn_specific
import com.metrolist.shared.generated.resources.mochy_hide_settings_descriptions
import com.metrolist.shared.generated.resources.mochy_hide_settings_descriptions_description
import com.metrolist.shared.generated.resources.natune_aod_brightness
import com.metrolist.shared.generated.resources.natune_aod_enabled
import com.metrolist.shared.generated.resources.natune_app_font
import com.metrolist.shared.generated.resources.natune_artwork_corner_radius
import com.metrolist.shared.generated.resources.natune_custom_font_pick
import com.metrolist.shared.generated.resources.natune_dark_theme_brightness
import com.metrolist.shared.generated.resources.natune_drag_handle
import com.metrolist.shared.generated.resources.natune_home_design_title
import com.metrolist.shared.generated.resources.natune_home_style
import com.metrolist.shared.generated.resources.natune_home_style_natune
import com.metrolist.shared.generated.resources.natune_interface_style
import com.metrolist.shared.generated.resources.natune_interface_style_description
import com.metrolist.shared.generated.resources.natune_library_style
import com.metrolist.shared.generated.resources.natune_liquid_glass_adaptive
import com.metrolist.shared.generated.resources.natune_liquid_glass_blur
import com.metrolist.shared.generated.resources.natune_liquid_glass_chromatic
import com.metrolist.shared.generated.resources.natune_liquid_glass_depth
import com.metrolist.shared.generated.resources.natune_liquid_glass_enabled
import com.metrolist.shared.generated.resources.natune_liquid_glass_intensity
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
import com.metrolist.shared.generated.resources.natune_nav_bar_style
import com.metrolist.shared.generated.resources.natune_nav_compact_adaptive
import com.metrolist.shared.generated.resources.natune_nav_compact_always_compact
import com.metrolist.shared.generated.resources.natune_nav_compact_always_expanded
import com.metrolist.shared.generated.resources.natune_nav_compact_behavior
import com.metrolist.shared.generated.resources.natune_nav_compact_behavior_desc
import com.metrolist.shared.generated.resources.natune_nav_corner_radius
import com.metrolist.shared.generated.resources.natune_nav_corner_radius_desc
import com.metrolist.shared.generated.resources.natune_nav_dimensions
import com.metrolist.shared.generated.resources.natune_nav_effects
import com.metrolist.shared.generated.resources.natune_nav_frosted
import com.metrolist.shared.generated.resources.natune_nav_frosted_desc
import com.metrolist.shared.generated.resources.natune_nav_frosted_unsupported
import com.metrolist.shared.generated.resources.natune_nav_glow
import com.metrolist.shared.generated.resources.natune_nav_glow_desc
import com.metrolist.shared.generated.resources.natune_nav_glow_intensity
import com.metrolist.shared.generated.resources.natune_nav_glow_intensity_desc
import com.metrolist.shared.generated.resources.natune_nav_height
import com.metrolist.shared.generated.resources.natune_nav_height_desc
import com.metrolist.shared.generated.resources.natune_nav_hide_labels
import com.metrolist.shared.generated.resources.natune_nav_hide_labels_desc
import com.metrolist.shared.generated.resources.natune_nav_hide_on_scroll
import com.metrolist.shared.generated.resources.natune_nav_hide_on_scroll_desc
import com.metrolist.shared.generated.resources.natune_nav_label_spacing
import com.metrolist.shared.generated.resources.natune_nav_label_spacing_desc
import com.metrolist.shared.generated.resources.natune_nav_layout
import com.metrolist.shared.generated.resources.natune_nav_layout_desc
import com.metrolist.shared.generated.resources.natune_nav_liquid
import com.metrolist.shared.generated.resources.natune_nav_liquid_desc
import com.metrolist.shared.generated.resources.natune_nav_liquid_disabled
import com.metrolist.shared.generated.resources.natune_nav_liquid_unsupported
import com.metrolist.shared.generated.resources.natune_nav_opacity
import com.metrolist.shared.generated.resources.natune_nav_opacity_desc
import com.metrolist.shared.generated.resources.natune_nav_reset_dimensions
import com.metrolist.shared.generated.resources.natune_nav_stock_color
import com.metrolist.shared.generated.resources.natune_nav_stock_color_desc
import com.metrolist.shared.generated.resources.natune_nav_style_apple_music
import com.metrolist.shared.generated.resources.natune_nav_style_default
import com.metrolist.shared.generated.resources.natune_nav_style_floating
import com.metrolist.shared.generated.resources.natune_nav_style_sukisu
import com.metrolist.shared.generated.resources.natune_nav_style_yuma
import com.metrolist.shared.generated.resources.natune_nav_tint_frosted
import com.metrolist.shared.generated.resources.natune_nav_tint_frosted_desc
import com.metrolist.shared.generated.resources.natune_nav_title
import com.metrolist.shared.generated.resources.natune_nav_transparency
import com.metrolist.shared.generated.resources.natune_nav_transparency_desc
import com.metrolist.shared.generated.resources.natune_nav_value_dp
import com.metrolist.shared.generated.resources.natune_nav_value_percent
import com.metrolist.shared.generated.resources.natune_nav_width
import com.metrolist.shared.generated.resources.natune_nav_width_desc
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
import com.metrolist.shared.generated.resources.ok
import com.metrolist.shared.generated.resources.playback_sources
import com.metrolist.shared.generated.resources.preferred_sources
import com.metrolist.shared.generated.resources.saavn_quality_160
import com.metrolist.shared.generated.resources.saavn_quality_320
import com.metrolist.shared.generated.resources.saavn_quality_96
import com.metrolist.shared.generated.resources.set_source_priority
import com.metrolist.shared.generated.resources.source_settings
import com.metrolist.shared.generated.resources.spotify_home_enable
import com.metrolist.shared.settings.NatuneAppFontPreference
import com.metrolist.shared.settings.NatuneHomeScreenStyle
import com.metrolist.shared.settings.NatuneInterfaceStyle
import com.metrolist.shared.settings.NatuneNavigationBarCompactBehavior
import com.metrolist.shared.settings.NatuneNavigationBarStyle
import com.metrolist.shared.settings.NatunePlayerDesignStyle
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.settings.applyNatuneInterfaceStyle
import com.metrolist.shared.settings.currentLiquidGlassTuning
import com.metrolist.shared.settings.currentNatuneInterfaceStyle
import com.metrolist.shared.settings.navigationBarCompactBehavior
import com.metrolist.shared.settings.navigationBarDimensionsAreDefault
import com.metrolist.shared.settings.resetLiquidGlassTuning
import com.metrolist.shared.settings.resetNavigationBarDimensions
import com.metrolist.shared.settings.setNatunePlayerMenuStyle
import com.metrolist.shared.settings.setNavigationBarTreatment
import com.metrolist.shared.settings.toNatuneEnum
import com.metrolist.shared.source.AudioSourceConfig
import com.metrolist.shared.source.AudioSourceType
import com.metrolist.shared.source.PlaybackSources
import com.metrolist.shared.source.SaavnAudioQuality
import com.metrolist.shared.spotifyimport.spotifyHomeCatalog
import com.metrolist.shared.ui.components.ExpressiveSwitch
import com.metrolist.shared.ui.components.focusOutline
import com.metrolist.shared.ui.haptics.rememberMetrolistHaptics
import com.metrolist.shared.ui.natune.home.spotifyHomeEnabled
import com.metrolist.shared.ui.natune.kit.NatuneDefaultDialog
import com.metrolist.shared.ui.natune.menu.iconRes
import com.metrolist.shared.ui.natune.menu.labelRes
import com.metrolist.shared.ui.theme.rememberNatuneFontFilePicker
import com.metrolist.shared.ui.theme.saveNatuneCustomFont
import com.metrolist.shared.ui.utils.supportsNativeBlur
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import sh.calvin.reorderable.ReorderableColumn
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
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(NatuneRowGap),
    ) {
        if (!LocalSettingsPageHasTopBar.current) {
            Text(text = title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(bottom = 12.dp))
        }
        content()
        Spacer(Modifier.height(24.dp + LocalSettingsPageBottomPadding.current))
    }
}

@Composable
private fun NatuneRowText(
    title: String,
    description: String?,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (!description.isNullOrBlank() && !Settings.shared.hideSettingsDescriptions) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private const val NATUNE_DISABLED_ROW_ALPHA = 0.38f

/** A pressable glass row. [interaction] makes it clickable or toggleable. */
@Composable
private fun NatuneGlassRow(
    title: String,
    description: String?,
    first: Boolean,
    last: Boolean,
    enabled: Boolean = true,
    interaction: @Composable (MutableInteractionSource) -> Modifier,
    trailing: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .natunePressScale(interactionSource)
                .natuneGlass(first, last, MaterialTheme.colorScheme)
                .focusOutline(natuneRowShape(first, last))
                .then(interaction(interactionSource))
                .heightIn(min = NatuneRowMinHeight)
                .alpha(if (enabled) 1f else NATUNE_DISABLED_ROW_ALPHA)
                .padding(NatuneRowPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NatuneRowText(title, description, Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        trailing()
    }
}

@Composable
private fun NatuneSwitchRow(
    title: String,
    description: String? = null,
    checked: Boolean,
    first: Boolean = false,
    last: Boolean = false,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    val haptics = rememberMetrolistHaptics()
    NatuneGlassRow(
        title = title,
        description = description,
        first = first,
        last = last,
        enabled = enabled,
        interaction = { source ->
            Modifier.toggleable(
                value = checked,
                enabled = enabled,
                interactionSource = source,
                indication = natuneRowIndication(),
                role = Role.Switch,
                onValueChange = {
                    haptics.toggle(it)
                    onCheckedChange(it)
                },
            )
        },
    ) {
        ExpressiveSwitch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
private fun NatuneSliderRow(
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    description: String? = null,
    first: Boolean = false,
    last: Boolean = false,
    onChange: (Float) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .natuneGlass(first, last, MaterialTheme.colorScheme)
            .padding(NatuneRowPadding),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            NatuneRowText(title, description, Modifier.weight(1f))
            Spacer(Modifier.width(12.dp))
            Text(
                text = natuneSliderValue(value, valueRange),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(value = value, onValueChange = onChange, valueRange = valueRange, steps = steps)
    }
}

/** Short ranges such as 0 to 1 need decimals, or every position reads as 0 or 1. */
private fun natuneSliderValue(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
): String =
    if (range.endInclusive - range.start > 4f) {
        value.roundToInt().toString()
    } else {
        ((value * 100).roundToInt() / 100.0).toString()
    }

@Composable
private inline fun <reified E : Enum<E>> NatuneEnumChoice(
    title: String,
    description: String?,
    current: E,
    labels: Map<E, String>,
    first: Boolean = false,
    last: Boolean = false,
    enabled: Boolean = true,
    crossinline onSelect: (E) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    NatuneGlassRow(
        title = title,
        description = description,
        first = first,
        last = last,
        enabled = enabled,
        interaction = { source ->
            Modifier.clickable(
                interactionSource = source,
                indication = natuneRowIndication(),
                enabled = enabled,
                onClick = { open = true },
            )
        },
    ) {
        Text(
            text = labels[current] ?: natuneReadableName(current.name),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(max = 128.dp),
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
            first = true,
            last = true,
            title = stringResource(Res.string.natune_interface_style),
            description = stringResource(Res.string.natune_interface_style_description),
            current = settings.currentNatuneInterfaceStyle(),
            labels = enumValues<NatuneInterfaceStyle>().associateWith { natuneInterfaceStyleLabel(it) },
            onSelect = { settings.applyNatuneInterfaceStyle(it) },
        )
        Spacer(Modifier.height(12.dp))
        NatuneEnumChoice(
            first = true,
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
            last = true,
            title = stringResource(Res.string.natune_mini_player_background),
            description = stringResource(Res.string.natune_mini_player_background_description),
            current = settings.natuneMiniPlayerBackgroundStyle,
            labels = emptyMap(),
            onSelect = { settings.natuneMiniPlayerBackgroundStyle = it },
        )
        Spacer(Modifier.height(12.dp))
        NatuneSliderRow(
            first = true,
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
            last = true,
            title = stringResource(Res.string.natune_player_audio_quality_badge),
            checked = settings.natunePlayerShowAudioQualityBadge,
            onCheckedChange = { settings.natunePlayerShowAudioQualityBadge = it },
        )
        Spacer(Modifier.height(12.dp))
        NatuneSwitchRow(
            first = true,
            title = stringResource(Res.string.natune_aod_enabled),
            checked = settings.natunePlayerAodEnabled,
            onCheckedChange = { settings.natunePlayerAodEnabled = it },
        )
        NatuneSliderRow(
            last = true,
            title = stringResource(Res.string.natune_aod_brightness),
            value = settings.natunePlayerAodBrightness,
            valueRange = 0.1f..1f,
            onChange = { settings.natunePlayerAodBrightness = it },
        )
        Spacer(Modifier.height(12.dp))
        NatuneSwitchRow(
            first = true,
            last = true,
            title = stringResource(Res.string.mochy_hide_settings_descriptions),
            description = stringResource(Res.string.mochy_hide_settings_descriptions_description),
            checked = settings.hideSettingsDescriptions,
            onCheckedChange = { settings.hideSettingsDescriptions = it },
        )
    }
}

@Composable
fun NatuneLyricsSettingsScreen(modifier: Modifier = Modifier) {
    val settings = Settings.shared
    NatuneSettingsPage(title = stringResource(Res.string.natune_lyrics_title), modifier = modifier) {
        NatuneEnumChoice(
            first = true,
            last = true,
            title = stringResource(Res.string.natune_lyrics_renderer),
            description = stringResource(Res.string.natune_lyrics_renderer_description),
            current = settings.natuneLyricsRendererStyle,
            labels = emptyMap(),
            onSelect = { settings.natuneLyricsRendererStyle = it },
        )
        Spacer(Modifier.height(12.dp))
        NatuneEnumChoice(
            first = true,
            last = true,
            title = stringResource(Res.string.natune_lyrics_background),
            description = stringResource(Res.string.natune_lyrics_background_description),
            current = settings.natuneLyricsBackgroundStyle,
            labels = emptyMap(),
            onSelect = { settings.natuneLyricsBackgroundStyle = it },
        )
        Spacer(Modifier.height(12.dp))
        NatuneSwitchRow(
            first = true,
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
            last = true,
            title = stringResource(Res.string.natune_lyrics_share_dark),
            checked = settings.natuneLyricsShareCardDark,
            onCheckedChange = { settings.natuneLyricsShareCardDark = it },
        )
        Spacer(Modifier.height(12.dp))
        NatuneSliderRow(
            first = true,
            title = stringResource(Res.string.natune_lyrics_font_size),
            value = settings.natuneLyricsFontSize,
            valueRange = 16f..40f,
            onChange = { settings.natuneLyricsFontSize = it },
        )
        NatuneSliderRow(
            last = true,
            title = stringResource(Res.string.natune_lyrics_line_spacing),
            value = settings.natuneLyricsLineSpacing,
            valueRange = 1f..2.2f,
            onChange = { settings.natuneLyricsLineSpacing = it },
        )
        Spacer(Modifier.height(12.dp))
        NatuneSliderRow(
            first = true,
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
            last = true,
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
            first = true,
            title = stringResource(Res.string.natune_liquid_glass_enabled),
            checked = settings.natuneLiquidGlassEnabled,
            onCheckedChange = { settings.natuneLiquidGlassEnabled = it },
        )
        NatuneEnumChoice(
            last = true,
            title = stringResource(Res.string.natune_liquid_glass_intensity),
            description = null,
            current = settings.currentLiquidGlassTuning().intensity,
            labels = emptyMap(),
            onSelect = { settings.natuneLiquidGlassIntensity = it.name },
        )
        Spacer(Modifier.height(12.dp))
        NatuneSliderRow(
            first = true,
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
            last = true,
            title = stringResource(Res.string.natune_liquid_glass_shadow),
            value = settings.natuneLiquidGlassShadowDepth,
            valueRange = 0f..1f,
            onChange = { settings.natuneLiquidGlassShadowDepth = it },
        )
        Spacer(Modifier.height(12.dp))
        NatuneSwitchRow(
            first = true,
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
            last = true,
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
                first = true,
                title = stringResource(Res.string.spotify_home_enable),
                checked = settings.spotifyHomeEnabled,
                onCheckedChange = { settings.spotifyHomeEnabled = it },
            )
        }
        NatuneEnumChoice(
            first = spotifyHomeCatalog == null,
            title = stringResource(Res.string.natune_home_style),
            description = null,
            current = settings.natuneHomeScreenStyle,
            labels =
                mapOf(
                    NatuneHomeScreenStyle.NATUNE to stringResource(Res.string.natune_home_style_natune),
                    NatuneHomeScreenStyle.METROLIST to stringResource(Res.string.natune_style_metrolist),
                ),
            onSelect = { settings.natuneHomeScreenStyle = it },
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
            last = true,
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
        Spacer(Modifier.height(12.dp))
        NatuneEnumChoice(
            first = true,
            title = stringResource(Res.string.natune_palette_style),
            description = null,
            current = settings.natunePaletteStyle,
            labels = emptyMap(),
            onSelect = { settings.natunePaletteStyle = it },
        )
        NatuneSliderRow(
            last = true,
            title = stringResource(Res.string.natune_dark_theme_brightness),
            value = settings.natuneDarkThemeBrightness,
            valueRange = 0f..1f,
            onChange = { settings.natuneDarkThemeBrightness = it },
        )
    }
}

/** Natune's Navigation bar page (NavigationBarSettings). Metrolist's own bars keep their settings in Appearance. */
@Composable
fun NatuneNavigationBarSettingsScreen(modifier: Modifier = Modifier) {
    val settings = Settings.shared
    val style = settings.natuneNavigationBarStyle
    val natuneBar = style != NatuneNavigationBarStyle.METROLIST
    val blurSupported = supportsNativeBlur()
    val fixedDimensions = settings.natuneLiquidGlassNavBarEnabled || style == NatuneNavigationBarStyle.SUKISU
    val dimensionsEnabled = natuneBar && !fixedDimensions
    val ownLayout = style == NatuneNavigationBarStyle.YUMA_PLAYER || style == NatuneNavigationBarStyle.APPLE_MUSIC
    val percent: @Composable (Float) -> String = { stringResource(Res.string.natune_nav_value_percent, (it * 100).roundToInt()) }
    val dp: @Composable (Float) -> String = { stringResource(Res.string.natune_nav_value_dp, it.roundToInt()) }

    NatuneSettingsPage(title = stringResource(Res.string.natune_nav_title), modifier = modifier) {
        NatuneSectionLabel(stringResource(Res.string.general))
        NatuneEnumChoice(
            first = true,
            title = stringResource(Res.string.natune_nav_bar_style),
            description = null,
            current = style,
            labels =
                mapOf(
                    NatuneNavigationBarStyle.DEFAULT to stringResource(Res.string.natune_nav_style_default),
                    NatuneNavigationBarStyle.FLOATING to stringResource(Res.string.natune_nav_style_floating),
                    NatuneNavigationBarStyle.YUMA_PLAYER to stringResource(Res.string.natune_nav_style_yuma),
                    NatuneNavigationBarStyle.APPLE_MUSIC to stringResource(Res.string.natune_nav_style_apple_music),
                    NatuneNavigationBarStyle.SUKISU to stringResource(Res.string.natune_nav_style_sukisu),
                    NatuneNavigationBarStyle.METROLIST to stringResource(Res.string.natune_style_metrolist),
                ),
            onSelect = { settings.natuneNavigationBarStyle = it },
        )
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_nav_layout),
            description = stringResource(Res.string.natune_nav_layout_desc),
            checked = settings.natuneCompactBottomPills,
            enabled = natuneBar && !ownLayout,
            onCheckedChange = { settings.natuneCompactBottomPills = it },
        )
        NatuneEnumChoice(
            title = stringResource(Res.string.natune_nav_compact_behavior),
            description = stringResource(Res.string.natune_nav_compact_behavior_desc),
            current = settings.navigationBarCompactBehavior(),
            labels =
                mapOf(
                    NatuneNavigationBarCompactBehavior.ADAPTIVE to stringResource(Res.string.natune_nav_compact_adaptive),
                    NatuneNavigationBarCompactBehavior.ALWAYS_EXPANDED to
                        stringResource(Res.string.natune_nav_compact_always_expanded),
                    NatuneNavigationBarCompactBehavior.ALWAYS_COMPACT to
                        stringResource(Res.string.natune_nav_compact_always_compact),
                ),
            enabled = natuneBar && style != NatuneNavigationBarStyle.APPLE_MUSIC,
            onSelect = { settings.natuneNavigationBarCompactBehavior = it.name },
        )
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_nav_hide_labels),
            description = stringResource(Res.string.natune_nav_hide_labels_desc),
            checked = settings.natuneHideNavigationBarLabels,
            enabled = natuneBar,
            onCheckedChange = { settings.natuneHideNavigationBarLabels = it },
        )
        NatuneSwitchRow(
            last = true,
            title = stringResource(Res.string.natune_nav_hide_on_scroll),
            description = stringResource(Res.string.natune_nav_hide_on_scroll_desc),
            checked = settings.natuneNavigationBarHideOnScroll,
            enabled = natuneBar,
            onCheckedChange = { settings.natuneNavigationBarHideOnScroll = it },
        )
        Spacer(Modifier.height(12.dp))

        NatuneSectionLabel(stringResource(Res.string.natune_nav_effects))
        NatuneSwitchRow(
            first = true,
            title = stringResource(Res.string.natune_nav_frosted),
            description =
                stringResource(
                    if (blurSupported) Res.string.natune_nav_frosted_desc else Res.string.natune_nav_frosted_unsupported,
                ),
            checked = settings.natuneNavigationBarFrostedBlur,
            enabled = natuneBar && blurSupported,
            onCheckedChange = { settings.setNavigationBarTreatment(frosted = it) },
        )
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_nav_tint_frosted),
            description =
                stringResource(
                    if (blurSupported) Res.string.natune_nav_tint_frosted_desc else Res.string.natune_nav_frosted_unsupported,
                ),
            checked = settings.natuneNavigationBarTintFrostedBlur,
            enabled = natuneBar && blurSupported,
            onCheckedChange = { settings.setNavigationBarTreatment(tinted = it) },
        )
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_nav_liquid),
            description =
                stringResource(
                    when {
                        !blurSupported -> Res.string.natune_nav_liquid_unsupported
                        !settings.natuneLiquidGlassEnabled -> Res.string.natune_nav_liquid_disabled
                        else -> Res.string.natune_nav_liquid_desc
                    },
                ),
            checked = settings.natuneLiquidGlassNavBarEnabled,
            enabled = natuneBar && blurSupported && settings.natuneLiquidGlassEnabled,
            onCheckedChange = { settings.setNavigationBarTreatment(liquidGlass = it) },
        )
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_nav_stock_color),
            description = stringResource(Res.string.natune_nav_stock_color_desc),
            checked = settings.natuneCompactControlsStockColor,
            enabled = natuneBar,
            onCheckedChange = { settings.natuneCompactControlsStockColor = it },
        )
        NatuneSwitchRow(
            title = stringResource(Res.string.natune_nav_glow),
            description = stringResource(Res.string.natune_nav_glow_desc),
            checked = settings.natuneNavigationBarGlassGlow,
            enabled = natuneBar,
            onCheckedChange = { settings.natuneNavigationBarGlassGlow = it },
        )
        NatuneSavedSliderRow(
            last = true,
            title = stringResource(Res.string.natune_nav_glow_intensity),
            description = stringResource(Res.string.natune_nav_glow_intensity_desc),
            value = settings.natuneNavigationBarGlassGlowIntensity,
            valueRange = 0.2f..2f,
            valueLabel = percent,
            enabled = natuneBar && settings.natuneNavigationBarGlassGlow && !settings.natuneCompactControlsStockColor,
            onSave = { settings.natuneNavigationBarGlassGlowIntensity = it },
        )
        Spacer(Modifier.height(12.dp))

        NatuneSectionLabel(stringResource(Res.string.natune_nav_dimensions))
        NatuneSavedSliderRow(
            first = true,
            title = stringResource(Res.string.natune_nav_width),
            description = stringResource(Res.string.natune_nav_width_desc),
            value = settings.natuneNavigationBarWidth,
            valueRange = 0.5f..1f,
            valueLabel = percent,
            enabled = dimensionsEnabled,
            onSave = { settings.natuneNavigationBarWidth = it },
        )
        NatuneSavedSliderRow(
            title = stringResource(Res.string.natune_nav_height),
            description = stringResource(Res.string.natune_nav_height_desc),
            value = settings.natuneNavigationBarHeight,
            valueRange = 0.8f..1.4f,
            valueLabel = percent,
            enabled = dimensionsEnabled,
            onSave = { settings.natuneNavigationBarHeight = it },
        )
        NatuneSavedSliderRow(
            title = stringResource(Res.string.natune_nav_opacity),
            description = stringResource(Res.string.natune_nav_opacity_desc),
            value = settings.natuneNavigationBarOpacity,
            valueRange = 0.2f..1f,
            valueLabel = percent,
            enabled = dimensionsEnabled,
            onSave = { settings.natuneNavigationBarOpacity = it },
        )
        NatuneSavedSliderRow(
            title = stringResource(Res.string.natune_nav_transparency),
            description = stringResource(Res.string.natune_nav_transparency_desc),
            value = settings.natuneNavigationBarTransparency,
            valueRange = 0f..0.95f,
            valueLabel = percent,
            enabled = dimensionsEnabled,
            onSave = { settings.natuneNavigationBarTransparency = it },
        )
        NatuneSavedSliderRow(
            title = stringResource(Res.string.natune_nav_label_spacing),
            description = stringResource(Res.string.natune_nav_label_spacing_desc),
            value = settings.natuneNavigationBarLabelSpacing,
            valueRange = 0f..16f,
            valueLabel = dp,
            enabled = dimensionsEnabled,
            onSave = { settings.natuneNavigationBarLabelSpacing = it },
        )
        NatuneSavedSliderRow(
            title = stringResource(Res.string.natune_nav_corner_radius),
            description = stringResource(Res.string.natune_nav_corner_radius_desc),
            value = settings.natuneNavigationBarCornerRadius,
            valueRange = 0f..48f,
            valueLabel = dp,
            enabled = dimensionsEnabled,
            onSave = { settings.natuneNavigationBarCornerRadius = it },
        )
        val canReset = dimensionsEnabled && !settings.navigationBarDimensionsAreDefault()
        NatuneGlassRow(
            title = stringResource(Res.string.natune_nav_reset_dimensions),
            description = null,
            first = false,
            last = true,
            enabled = canReset,
            interaction = { source ->
                Modifier.clickable(
                    interactionSource = source,
                    indication = natuneRowIndication(),
                    enabled = canReset,
                    onClick = settings::resetNavigationBarDimensions,
                )
            },
        ) {}
    }
}

/** A slider that saves once the drag ends, not on every frame. */
@Composable
private fun NatuneSavedSliderRow(
    title: String,
    description: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueLabel: @Composable (Float) -> String,
    enabled: Boolean,
    first: Boolean = false,
    last: Boolean = false,
    onSave: (Float) -> Unit,
) {
    var sliderValue by remember(value) { mutableFloatStateOf(value.coerceIn(valueRange)) }
    Column(
        Modifier
            .fillMaxWidth()
            .natuneGlass(first, last, MaterialTheme.colorScheme)
            .alpha(if (enabled) 1f else NATUNE_DISABLED_ROW_ALPHA)
            .padding(NatuneRowPadding),
    ) {
        NatuneRowText("$title · ${valueLabel(sliderValue)}", description)
        Spacer(Modifier.height(10.dp))
        Slider(
            value = sliderValue,
            onValueChange = { sliderValue = it },
            onValueChangeFinished = { onSave(sliderValue) },
            valueRange = valueRange,
            enabled = enabled,
        )
    }
}

/** Natune's Sources page (PlaybackSourceSections): the preferred order and each working source's switches. */
@Composable
fun NatuneSourcesSettingsScreen(modifier: Modifier = Modifier) {
    val settings = Settings.shared
    var showOrderDialog by remember { mutableStateOf(false) }
    val order = AudioSourceConfig.parseOrder(settings.audioSourceOrder)
    val preferred = order.firstOrNull { PlaybackSources.enabledFlag(it, settings) } ?: AudioSourceType.YOUTUBE
    NatuneSettingsPage(title = stringResource(Res.string.source_settings), modifier = modifier) {
        NatuneSectionLabel(stringResource(Res.string.playback_sources))
        NatuneGlassRow(
            title = stringResource(Res.string.preferred_sources),
            description = stringResource(preferred.labelRes()),
            first = true,
            last = true,
            interaction = { source ->
                Modifier.clickable(interactionSource = source, indication = natuneRowIndication(), onClick = { showOrderDialog = true })
            },
        ) {
            Icon(painterResource(preferred.iconRes()), contentDescription = null, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(12.dp))
        NatuneSectionLabel(stringResource(Res.string.jiosaavn_specific))
        NatuneSwitchRow(
            title = stringResource(Res.string.jiosaavn_enable),
            description = stringResource(Res.string.jiosaavn_enable_description),
            checked = settings.enableSaavnStreaming,
            first = true,
            onCheckedChange = { settings.enableSaavnStreaming = it },
        )
        NatuneEnumChoice(
            title = stringResource(Res.string.jiosaavn_audio_quality),
            description = null,
            current = settings.saavnAudioQuality.toNatuneEnum(SaavnAudioQuality.QUALITY_320),
            labels =
                mapOf(
                    SaavnAudioQuality.QUALITY_320 to stringResource(Res.string.saavn_quality_320),
                    SaavnAudioQuality.QUALITY_160 to stringResource(Res.string.saavn_quality_160),
                    SaavnAudioQuality.QUALITY_96 to stringResource(Res.string.saavn_quality_96),
                ),
            onSelect = { settings.saavnAudioQuality = it.name },
        )
        // Credit row, required by vivi-music's GPL-3.0 porting guidelines.
        NatuneGlassRow(
            title = stringResource(Res.string.jiosaavn_credit),
            description = stringResource(Res.string.jiosaavn_credit_description),
            first = false,
            last = true,
            interaction = { Modifier },
        ) {}
    }
    if (showOrderDialog) {
        SourceOrderDialog(
            initialOrder = order,
            isEnabled = { PlaybackSources.enabledFlag(it, settings) },
            onDismiss = { showOrderDialog = false },
            onConfirm = { newOrder ->
                // Dragging a source to the top means it should play, so a disabled top source is switched on.
                // Spotify is enabled only through its streaming sign-in, so it is never switched on here.
                newOrder.firstOrNull()?.let { top ->
                    if (top != AudioSourceType.SPOTIFY && !PlaybackSources.enabledFlag(top, settings)) {
                        PlaybackSources.setEnabled(top, true, settings)
                    }
                }
                PlaybackSources.setOrder(newOrder, settings)
                showOrderDialog = false
            },
        )
    }
}

@Composable
private fun NatuneSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, top = 4.dp, bottom = 8.dp),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SourceOrderDialog(
    initialOrder: List<AudioSourceType>,
    isEnabled: (AudioSourceType) -> Boolean,
    onDismiss: () -> Unit,
    onConfirm: (List<AudioSourceType>) -> Unit,
) {
    val sources = remember { mutableStateListOf(*initialOrder.toTypedArray()) }
    NatuneDefaultDialog(
        onDismiss = onDismiss,
        buttons = {
            TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) { Text(stringResource(Res.string.cancel)) }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { onConfirm(sources.toList()) }, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(Res.string.ok))
            }
        },
    ) {
        Column(modifier = Modifier.padding(top = 4.dp)) {
            Text(
                text = stringResource(Res.string.set_source_priority),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            ReorderableColumn(
                list = sources.toList(),
                onSettle = { from, to -> sources.add(to, sources.removeAt(from)) },
                modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
            ) { index, source, _ ->
                key(source) {
                    ReorderableItem {
                        val isFirst = index == 0
                        val containerColor =
                            if (isFirst) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
                        val contentColor =
                            if (isFirst) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = if (index < sources.size - 1) 4.dp else 0.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(containerColor)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = contentColor.copy(alpha = 0.7f),
                                modifier = Modifier.size(20.dp),
                            )
                            Icon(
                                painter = painterResource(source.iconRes()),
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(source.labelRes()),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = contentColor,
                                )
                                if (!isEnabled(source)) {
                                    Text(
                                        text = stringResource(Res.string.audio_source_disabled),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = contentColor.copy(alpha = 0.7f),
                                    )
                                }
                            }
                            Icon(
                                painter = painterResource(Res.drawable.natune_drag_handle),
                                contentDescription = null,
                                tint = contentColor.copy(alpha = 0.6f),
                                modifier = Modifier.size(20.dp).draggableHandle(),
                            )
                        }
                    }
                }
            }
        }
    }
}
