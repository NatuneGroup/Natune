/*
 * Natune (2026)
 * Natune settings pages hosted inside the shared settings screen.
 * GPL-3.0 License | Contributors: see git history
 */

@file:OptIn(ExperimentalMaterial3Api::class)

package com.metrolist.shared.ui.settings

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.metrolist.shared.archivepool.ArchivePoolConfig
import com.metrolist.shared.archivepool.ArchivePoolRefresh
import com.metrolist.shared.constants.ArchivePoolCustomBaseUrlKey
import com.metrolist.shared.constants.ArchivePoolCustomReadKeyKey
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.app_font_inter
import com.metrolist.shared.generated.resources.app_font_system
import com.metrolist.shared.generated.resources.archivepool_custom_base_url
import com.metrolist.shared.generated.resources.archivepool_custom_base_url_description
import com.metrolist.shared.generated.resources.archivepool_enable
import com.metrolist.shared.generated.resources.archivepool_enable_description
import com.metrolist.shared.generated.resources.archivepool_read_key
import com.metrolist.shared.generated.resources.archivepool_refresh_now
import com.metrolist.shared.generated.resources.archivepool_settings
import com.metrolist.shared.generated.resources.audio_quality
import com.metrolist.shared.generated.resources.audio_quality_high
import com.metrolist.shared.generated.resources.audio_quality_low
import com.metrolist.shared.generated.resources.audio_source_disabled
import com.metrolist.shared.generated.resources.cancel
import com.metrolist.shared.generated.resources.edit
import com.metrolist.shared.generated.resources.flamingo_quality_hires_lossless
import com.metrolist.shared.generated.resources.flamingo_quality_lossless
import com.metrolist.shared.generated.resources.general
import com.metrolist.shared.generated.resources.jiosaavn_audio_quality
import com.metrolist.shared.generated.resources.jiosaavn_credit
import com.metrolist.shared.generated.resources.jiosaavn_credit_description
import com.metrolist.shared.generated.resources.jiosaavn_enable
import com.metrolist.shared.generated.resources.jiosaavn_enable_description
import com.metrolist.shared.generated.resources.jiosaavn_specific
import com.metrolist.shared.generated.resources.mochy_hide_settings_descriptions
import com.metrolist.shared.generated.resources.mochy_hide_settings_descriptions_description
import com.metrolist.shared.generated.resources.monochrome_enable
import com.metrolist.shared.generated.resources.monochrome_enable_description
import com.metrolist.shared.generated.resources.monochrome_refresh_now
import com.metrolist.shared.generated.resources.monochrome_settings
import com.metrolist.shared.generated.resources.natune_aod_brightness
import com.metrolist.shared.generated.resources.natune_aod_enabled
import com.metrolist.shared.generated.resources.natune_app_font
import com.metrolist.shared.generated.resources.natune_app_font_platform
import com.metrolist.shared.generated.resources.natune_app_font_poppins
import com.metrolist.shared.generated.resources.natune_artwork_corner_radius
import com.metrolist.shared.generated.resources.natune_custom_font_pick
import com.metrolist.shared.generated.resources.natune_dark_theme_brightness
import com.metrolist.shared.generated.resources.natune_home_design_title
import com.metrolist.shared.generated.resources.natune_home_style
import com.metrolist.shared.generated.resources.natune_home_style_natune
import com.metrolist.shared.generated.resources.natune_interface_style
import com.metrolist.shared.generated.resources.natune_interface_style_description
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
import com.metrolist.shared.generated.resources.natune_quick_picks_cards
import com.metrolist.shared.generated.resources.natune_quick_picks_layout
import com.metrolist.shared.generated.resources.natune_quick_picks_list
import com.metrolist.shared.generated.resources.natune_slider_capsule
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
import com.metrolist.shared.generated.resources.refreshing
import com.metrolist.shared.generated.resources.saavn_quality_160
import com.metrolist.shared.generated.resources.saavn_quality_320
import com.metrolist.shared.generated.resources.saavn_quality_96
import com.metrolist.shared.generated.resources.save
import com.metrolist.shared.generated.resources.set_source_priority
import com.metrolist.shared.generated.resources.slider_standard
import com.metrolist.shared.generated.resources.slim
import com.metrolist.shared.generated.resources.source_amazon_enable
import com.metrolist.shared.generated.resources.source_amazon_enable_description
import com.metrolist.shared.generated.resources.source_amazon_music
import com.metrolist.shared.generated.resources.source_amazon_operator_token
import com.metrolist.shared.generated.resources.source_apple_unavailable
import com.metrolist.shared.generated.resources.source_apple_unavailable_description
import com.metrolist.shared.generated.resources.source_backup_base_url
import com.metrolist.shared.generated.resources.source_credential_configured
import com.metrolist.shared.generated.resources.source_credential_empty
import com.metrolist.shared.generated.resources.source_custom_instances
import com.metrolist.shared.generated.resources.source_custom_instances_description
import com.metrolist.shared.generated.resources.source_deezer
import com.metrolist.shared.generated.resources.source_deezer_enable
import com.metrolist.shared.generated.resources.source_deezer_enable_description
import com.metrolist.shared.generated.resources.source_none_ready
import com.metrolist.shared.generated.resources.source_pool_https_required
import com.metrolist.shared.generated.resources.source_qobuz
import com.metrolist.shared.generated.resources.source_qobuz_backup
import com.metrolist.shared.generated.resources.source_qobuz_backup_enable
import com.metrolist.shared.generated.resources.source_qobuz_backup_enable_description
import com.metrolist.shared.generated.resources.source_qobuz_enable
import com.metrolist.shared.generated.resources.source_qobuz_enable_description
import com.metrolist.shared.generated.resources.source_qq_enable
import com.metrolist.shared.generated.resources.source_qq_enable_description
import com.metrolist.shared.generated.resources.source_qq_key
import com.metrolist.shared.generated.resources.source_qq_login_qq
import com.metrolist.shared.generated.resources.source_qq_login_type
import com.metrolist.shared.generated.resources.source_qq_login_wechat
import com.metrolist.shared.generated.resources.source_qq_music
import com.metrolist.shared.generated.resources.source_qq_uin
import com.metrolist.shared.generated.resources.source_quality_flac
import com.metrolist.shared.generated.resources.source_quality_hd
import com.metrolist.shared.generated.resources.source_quality_hi_res
import com.metrolist.shared.generated.resources.source_quality_maximum
import com.metrolist.shared.generated.resources.source_quality_mp3
import com.metrolist.shared.generated.resources.source_quality_ultra_hd
import com.metrolist.shared.generated.resources.source_refresh_complete
import com.metrolist.shared.generated.resources.source_refresh_failed
import com.metrolist.shared.generated.resources.source_settings
import com.metrolist.shared.generated.resources.source_tidal
import com.metrolist.shared.generated.resources.source_tidal_access_token
import com.metrolist.shared.generated.resources.source_tidal_country_code
import com.metrolist.shared.generated.resources.source_tidal_country_code_description
import com.metrolist.shared.generated.resources.source_tidal_enable
import com.metrolist.shared.generated.resources.source_tidal_enable_description
import com.metrolist.shared.generated.resources.source_youtube
import com.metrolist.shared.generated.resources.source_youtube_enable_description
import com.metrolist.shared.generated.resources.spotify_home_enable
import com.metrolist.shared.generated.resources.squiggly
import com.metrolist.shared.settings.NatuneAppFontPreference
import com.metrolist.shared.settings.NatuneHomeScreenStyle
import com.metrolist.shared.settings.NatuneInterfaceStyle
import com.metrolist.shared.settings.NatuneNavigationBarCompactBehavior
import com.metrolist.shared.settings.NatuneNavigationBarStyle
import com.metrolist.shared.settings.NatunePlayerDesignStyle
import com.metrolist.shared.settings.NatuneQuickPicksDisplayMode
import com.metrolist.shared.settings.NatuneSliderStyle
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
import com.metrolist.shared.source.AudioSourceType
import com.metrolist.shared.source.MonochromeScrape
import com.metrolist.shared.source.PlaybackSources
import com.metrolist.shared.source.SaavnAudioQuality
import com.metrolist.shared.source.providers.httpsEndpointOrNull
import com.metrolist.shared.spotifyimport.spotifyHomeCatalog
import com.metrolist.shared.ui.components.ExpressiveSwitch
import com.metrolist.shared.ui.components.ReorderMenu
import com.metrolist.shared.ui.components.focusOutline
import com.metrolist.shared.ui.haptics.rememberMetrolistHaptics
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.natune.home.spotifyHomeEnabled
import com.metrolist.shared.ui.natune.kit.NatuneDefaultDialog
import com.metrolist.shared.ui.natune.menu.iconRes
import com.metrolist.shared.ui.natune.menu.labelRes
import com.metrolist.shared.ui.natune.player.NatunePlayerSeekBar
import com.metrolist.shared.ui.theme.rememberNatuneFontFilePicker
import com.metrolist.shared.ui.theme.rememberReducedMotion
import com.metrolist.shared.ui.theme.saveNatuneCustomFont
import com.metrolist.shared.ui.utils.segmentedGroupShape
import com.metrolist.shared.ui.utils.supportsNativeBlur
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.StringResource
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
    val pressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = rememberReducedMotion()
    val shape = segmentedGroupShape(first, last, pressed && !reduceMotion)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .natunePressScale(interactionSource)
                .natuneGlass(first, last, MaterialTheme.colorScheme, natuneCardColor(interactionSource), shape)
                .focusOutline(shape)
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
        val options = remember { enumValues<E>().toList() }
        val listState = rememberLazyListState(initialFirstVisibleItemIndex = (current.ordinal - 1).coerceAtLeast(0))
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val scope = rememberCoroutineScope()
        var selecting by remember { mutableStateOf(false) }
        val colors = MaterialTheme.colorScheme
        ModalBottomSheet(
            onDismissRequest = { open = false },
            sheetState = sheetState,
            containerColor = Color.Transparent,
            contentColor = colors.onSurface,
            dragHandle = null,
        ) {
            Surface(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 20.dp)
                        .navigationBarsPadding(),
                shape = RoundedCornerShape(28.dp),
                color = colors.surfaceContainerHigh,
                border = BorderStroke(0.5.dp, colors.outlineVariant.copy(alpha = 0.6f)),
                tonalElevation = 6.dp,
                shadowElevation = 10.dp,
            ) {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    Spacer(
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(width = 40.dp, height = 4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(colors.onSurfaceVariant.copy(alpha = 0.35f)),
                    )
                    Text(
                        title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 12.dp, bottom = 16.dp),
                    )
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp).selectableGroup(),
                        verticalArrangement = Arrangement.spacedBy(NatuneRowGap),
                    ) {
                        itemsIndexed(options, key = { _, option -> option.name }) { index, option ->
                            val selected = option == current
                            val itemFirst = index == 0
                            val itemLast = index == options.lastIndex
                            val interactionSource = remember { MutableInteractionSource() }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .natunePressScale(interactionSource)
                                        .natuneGlass(itemFirst, itemLast, colors, natuneCardColor(interactionSource, selected))
                                        .focusOutline(natuneRowShape(itemFirst, itemLast))
                                        .selectable(
                                            selected = selected,
                                            interactionSource = interactionSource,
                                            indication = natuneRowIndication(),
                                            enabled = !selecting,
                                            role = Role.RadioButton,
                                            onClick = {
                                                selecting = true
                                                onSelect(option)
                                                scope.launch {
                                                    sheetState.hide()
                                                    open = false
                                                }
                                            },
                                        ).heightIn(min = 52.dp)
                                        .padding(horizontal = 18.dp, vertical = 14.dp),
                            ) {
                                Text(
                                    labels[option] ?: natuneReadableName(option.name),
                                    Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) colors.primary else colors.onSurface,
                                )
                                if (selected) {
                                    Icon(
                                        MetrolistIcons.Filled.Check,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.padding(start = 12.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NatuneSeekBarPreview(style: NatuneSliderStyle) {
    val scale = rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
    val reducedMotion = rememberReducedMotion() || scale <= 0f
    val progress = remember { Animatable(0.25f) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            progress.snapTo(0.65f)
        } else {
            progress.animateTo(0.65f, tween(1_000, easing = LinearEasing))
        }
    }
    val colors = MaterialTheme.colorScheme
    val modifier = Modifier.fillMaxWidth().clearAndSetSemantics {}
    if (style == NatuneSliderStyle.DEFAULT) {
        Slider(
            value = progress.value,
            onValueChange = {},
            modifier = modifier,
            enabled = false,
            colors =
                SliderDefaults.colors(
                    disabledThumbColor = colors.primary,
                    disabledActiveTrackColor = colors.primary,
                    disabledInactiveTrackColor = colors.outlineVariant,
                ),
        )
    } else {
        NatunePlayerSeekBar(
            style = style,
            progress = progress.value,
            isPlaying = progress.isRunning && !reducedMotion,
            enabled = false,
            activeColor = colors.primary,
            inactiveColor = colors.outlineVariant,
            onSeekFraction = {},
            onSeekFinished = {},
            modifier = modifier,
        )
    }
}

@Composable
private fun NatuneSliderStyleChoice(
    title: String,
    description: String?,
    current: NatuneSliderStyle,
    onSelect: (NatuneSliderStyle) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    NatuneGlassRow(
        title = title,
        description = description,
        first = false,
        last = false,
        interaction = { source ->
            Modifier.clickable(
                interactionSource = source,
                indication = natuneRowIndication(),
                onClick = { open = true },
            )
        },
    ) {
        Text(
            text = natuneSliderStyleLabel(current),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(max = 128.dp),
        )
    }
    if (open) {
        NatuneDefaultDialog(
            onDismiss = { open = false },
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
            title = { Text(title) },
            contentScrollable = true,
            buttons = {
                TextButton(onClick = { open = false }, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(Res.string.cancel))
                }
            },
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NatuneSliderStyle.entries.toList().chunked(3).forEach { styleRow ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        styleRow.forEach { style ->
                            NatuneSliderStyleOptionCard(
                                style = style,
                                selected = style == current,
                                onClick = {
                                    onSelect(style)
                                    open = false
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(3 - styleRow.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NatuneSliderStyleOptionCard(
    style: NatuneSliderStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    val color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier =
            modifier
                .clip(shape)
                .border(1.dp, color, shape)
                .focusOutline(shape)
                .selectable(
                    selected = selected,
                    onClick = onClick,
                    role = Role.RadioButton,
                ).heightIn(min = 88.dp)
                .padding(8.dp),
    ) {
        NatuneSeekBarPreview(style)
        Text(
            text = natuneSliderStyleLabel(style),
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun natuneSliderStyleLabel(style: NatuneSliderStyle): String =
    stringResource(
        when (style) {
            NatuneSliderStyle.DEFAULT -> Res.string.slider_standard
            NatuneSliderStyle.SQUIGGLY -> Res.string.squiggly
            NatuneSliderStyle.SLIM -> Res.string.slim
            NatuneSliderStyle.CAPSULE -> Res.string.natune_slider_capsule
            NatuneSliderStyle.APPLE_MUSIC -> Res.string.natune_style_apple_music
            NatuneSliderStyle.BITCHORD -> Res.string.natune_style_bitchord
            NatuneSliderStyle.SPATIALFLOW -> Res.string.natune_style_spatialflow
            NatuneSliderStyle.LOOPER -> Res.string.natune_style_looper
        },
    )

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
        NatuneSliderStyleChoice(
            title = stringResource(Res.string.natune_player_slider_style),
            description = stringResource(Res.string.natune_player_slider_style_description),
            current = settings.natunePlayerSliderStyle,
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
        if (settings.natuneHomeScreenStyle == NatuneHomeScreenStyle.NATUNE) {
            NatuneEnumChoice(
                title = stringResource(Res.string.natune_quick_picks_layout),
                description = null,
                current = settings.natuneQuickPicksDisplayMode,
                labels =
                    mapOf(
                        NatuneQuickPicksDisplayMode.CARD to stringResource(Res.string.natune_quick_picks_cards),
                        NatuneQuickPicksDisplayMode.LIST to stringResource(Res.string.natune_quick_picks_list),
                    ),
                onSelect = { settings.natuneQuickPicksDisplayMode = it },
            )
        }
        // The search bar position and library style choices return once Search and Library use them. Their saved and
        // restored values are kept.
        NatuneEnumChoice(
            last = true,
            title = stringResource(Res.string.natune_app_font),
            description = null,
            current = settings.natuneAppFont,
            labels =
                mapOf(
                    NatuneAppFontPreference.DEFAULT to stringResource(Res.string.natune_app_font_poppins),
                    NatuneAppFontPreference.SYSTEM to stringResource(Res.string.app_font_system),
                    NatuneAppFontPreference.INTER to stringResource(Res.string.app_font_inter),
                    NatuneAppFontPreference.CUSTOM to stringResource(Res.string.natune_style_custom),
                    NatuneAppFontPreference.PLATFORM to stringResource(Res.string.natune_app_font_platform),
                ),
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

private enum class TidalSourceQuality(
    val label: StringResource,
) {
    LOW(Res.string.audio_quality_low),
    HIGH(Res.string.audio_quality_high),
    LOSSLESS(Res.string.flamingo_quality_lossless),
    HI_RES_LOSSLESS(Res.string.flamingo_quality_hires_lossless),
}

private enum class QobuzSourceQuality(
    val label: StringResource,
) {
    MP3(Res.string.source_quality_mp3),
    FLAC(Res.string.source_quality_flac),
    HI_RES(Res.string.source_quality_hi_res),
    MAX(Res.string.source_quality_maximum),
}

private enum class AmazonSourceQuality(
    val label: StringResource,
) {
    ULTRA_HD(Res.string.source_quality_ultra_hd),
    HD(Res.string.source_quality_hd),
    STANDARD(Res.string.slider_standard),
}

private enum class QqSourceQuality(
    val label: StringResource,
) {
    LOSSLESS(Res.string.flamingo_quality_lossless),
    HIGH(Res.string.audio_quality_high),
    STANDARD(Res.string.slider_standard),
}

private enum class QqLoginType(
    val value: Int,
) {
    QQ(1),
    WECHAT(2),
}

/** A source credential or endpoint edited in a dialog, with secrets never repeated on the settings row. */
@Composable
private fun NatuneSourceTextRow(
    title: String,
    value: String,
    description: String?,
    first: Boolean = false,
    last: Boolean = false,
    secret: Boolean = false,
    multiline: Boolean = false,
    inputError: ((String) -> String?)? = null,
    onSave: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    var draft by remember(open) { mutableStateOf(if (open) value else "") }
    val summary =
        when {
            secret -> stringResource(if (value.isBlank()) Res.string.source_credential_empty else Res.string.source_credential_configured)
            value.isNotBlank() && !multiline -> value
            else -> description
        }
    NatuneGlassRow(
        title = title,
        description = summary,
        first = first,
        last = last,
        interaction = { source ->
            Modifier.clickable(interactionSource = source, indication = natuneRowIndication(), onClick = { open = true })
        },
    ) {
        Text(stringResource(Res.string.edit), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
    }
    if (open) {
        val error = inputError?.invoke(draft.trim())
        NatuneDefaultDialog(
            onDismiss = { open = false },
            modifier = Modifier.widthIn(max = 560.dp),
            title = { Text(title) },
            buttons = {
                TextButton(onClick = { open = false }, shapes = ButtonDefaults.shapes()) { Text(stringResource(Res.string.cancel)) }
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = {
                        onSave(draft.trim())
                        open = false
                    },
                    enabled = error == null,
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(Res.string.save))
                }
            },
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(title) },
                singleLine = !multiline,
                minLines = if (multiline) 4 else 1,
                isError = error != null,
                supportingText = if (error == null) null else ({ Text(error) }),
                visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = if (secret) KeyboardOptions(keyboardType = KeyboardType.Password) else KeyboardOptions.Default,
            )
        }
    }
}

@Composable
private fun NatuneSourceRefreshRow(
    title: String,
    enabled: Boolean,
    refresh: suspend () -> Boolean,
) {
    val scope = rememberCoroutineScope()
    var running by remember { mutableStateOf(false) }
    var result by remember(enabled) { mutableStateOf<Boolean?>(null) }
    NatuneGlassRow(
        title = title,
        description =
            when {
                running -> stringResource(Res.string.refreshing)
                result == true -> stringResource(Res.string.source_refresh_complete)
                result == false -> stringResource(Res.string.source_refresh_failed)
                else -> null
            },
        first = false,
        last = true,
        enabled = enabled && !running,
        interaction = { source ->
            Modifier.clickable(
                interactionSource = source,
                indication = natuneRowIndication(),
                enabled = enabled && !running,
                role = Role.Button,
                onClick = {
                    running = true
                    scope.launch {
                        try {
                            result = withContext(Dispatchers.IO) { refresh() }
                        } catch (cancel: CancellationException) {
                            throw cancel
                        } catch (_: Exception) {
                            result = false
                        } finally {
                            running = false
                        }
                    }
                },
            )
        },
    ) {}
}

/** Natune's Sources page (PlaybackSourceSections): the preferred order and each working source's switches. */
@Composable
fun NatuneSourcesSettingsScreen(modifier: Modifier = Modifier) {
    val settings = Settings.shared
    var showOrderDialog by remember { mutableStateOf(false) }
    val refreshScope = rememberCoroutineScope()
    val registered by PlaybackSources.registered.collectAsState()
    val savedOrder = PlaybackSources.order(settings)
    val order =
        remember(savedOrder, registered) {
            savedOrder.filter { it == AudioSourceType.YOUTUBE || (it in registered && it != AudioSourceType.APPLE) }
        }
    val preferred = PlaybackSources.availableSources(settings).firstOrNull()
    NatuneSettingsPage(title = stringResource(Res.string.source_settings), modifier = modifier) {
        NatuneSectionLabel(stringResource(Res.string.playback_sources))
        NatuneGlassRow(
            title = stringResource(Res.string.preferred_sources),
            description = stringResource(preferred?.labelRes() ?: Res.string.source_none_ready),
            first = true,
            last = false,
            interaction = { source ->
                Modifier.clickable(interactionSource = source, indication = natuneRowIndication(), onClick = { showOrderDialog = true })
            },
        ) {
            if (preferred != null) {
                Icon(painterResource(preferred.iconRes()), contentDescription = null, modifier = Modifier.size(24.dp))
            }
        }
        NatuneSwitchRow(
            title = stringResource(Res.string.source_youtube),
            description = stringResource(Res.string.source_youtube_enable_description),
            checked = settings.youtubeSourceEnabled,
            last = true,
            onCheckedChange = { PlaybackSources.setEnabled(AudioSourceType.YOUTUBE, it, settings) },
        )
        Spacer(Modifier.height(12.dp))
        NatuneSectionLabel(stringResource(Res.string.source_tidal))
        NatuneSwitchRow(
            title = stringResource(Res.string.source_tidal_enable),
            description = stringResource(Res.string.source_tidal_enable_description),
            checked = settings.tidalEnabled,
            first = true,
            onCheckedChange = { PlaybackSources.setEnabled(AudioSourceType.TIDAL, it, settings) },
        )
        NatuneEnumChoice(
            title = stringResource(Res.string.audio_quality),
            description = null,
            current =
                when (settings.tidalAudioQuality.trim().uppercase()) {
                    "FLAC" -> TidalSourceQuality.LOSSLESS
                    "AAC_320" -> TidalSourceQuality.HIGH
                    else -> settings.tidalAudioQuality.toNatuneEnum(TidalSourceQuality.LOSSLESS)
                },
            labels = TidalSourceQuality.entries.associateWith { stringResource(it.label) },
            onSelect = { settings.tidalAudioQuality = it.name },
        )
        NatuneSourceTextRow(
            title = stringResource(Res.string.source_tidal_access_token),
            value = settings.tidalAccessToken,
            description = null,
            secret = true,
            onSave = { settings.tidalAccessToken = it },
        )
        NatuneSourceTextRow(
            title = stringResource(Res.string.source_tidal_country_code),
            value = settings.tidalCountryCode,
            description = stringResource(Res.string.source_tidal_country_code_description),
            onSave = { settings.tidalCountryCode = it.uppercase() },
        )
        NatuneSourceTextRow(
            title = stringResource(Res.string.source_custom_instances),
            value = settings.tidalCustomInstances,
            description = stringResource(Res.string.source_custom_instances_description),
            last = true,
            multiline = true,
            onSave = { settings.tidalCustomInstances = it },
        )
        Spacer(Modifier.height(12.dp))
        NatuneSectionLabel(stringResource(Res.string.source_qobuz))
        NatuneSwitchRow(
            title = stringResource(Res.string.source_qobuz_enable),
            description = stringResource(Res.string.source_qobuz_enable_description),
            checked = settings.qobuzEnabled,
            first = true,
            onCheckedChange = { PlaybackSources.setEnabled(AudioSourceType.QOBUZ, it, settings) },
        )
        NatuneEnumChoice(
            title = stringResource(Res.string.audio_quality),
            description = null,
            current = settings.qobuzAudioQuality.toNatuneEnum(QobuzSourceQuality.FLAC),
            labels = QobuzSourceQuality.entries.associateWith { stringResource(it.label) },
            onSelect = { settings.qobuzAudioQuality = it.name },
        )
        NatuneSourceTextRow(
            title = stringResource(Res.string.source_custom_instances),
            value = settings.qobuzCustomInstances,
            description = stringResource(Res.string.source_custom_instances_description),
            last = true,
            multiline = true,
            onSave = { settings.qobuzCustomInstances = it },
        )
        Spacer(Modifier.height(12.dp))
        NatuneSectionLabel(stringResource(Res.string.source_qobuz_backup))
        NatuneSwitchRow(
            title = stringResource(Res.string.source_qobuz_backup_enable),
            description = stringResource(Res.string.source_qobuz_backup_enable_description),
            checked = settings.qobuzBackupEnabled,
            first = true,
            onCheckedChange = { PlaybackSources.setEnabled(AudioSourceType.QOBUZ_BACKUP, it, settings) },
        )
        NatuneSourceTextRow(
            title = stringResource(Res.string.source_backup_base_url),
            value = settings.qobuzBackupBaseUrl,
            description = null,
            last = true,
            onSave = { settings.qobuzBackupBaseUrl = it },
        )
        Spacer(Modifier.height(12.dp))
        NatuneSectionLabel(stringResource(Res.string.source_deezer))
        NatuneSwitchRow(
            title = stringResource(Res.string.source_deezer_enable),
            description = stringResource(Res.string.source_deezer_enable_description),
            checked = settings.deezerEnabled,
            first = true,
            onCheckedChange = { PlaybackSources.setEnabled(AudioSourceType.DEEZER, it, settings) },
        )
        NatuneSourceTextRow(
            title = stringResource(Res.string.source_custom_instances),
            value = settings.deezerCustomInstances,
            description = stringResource(Res.string.source_custom_instances_description),
            last = true,
            multiline = true,
            onSave = { settings.deezerCustomInstances = it },
        )
        Spacer(Modifier.height(12.dp))
        NatuneSectionLabel(stringResource(Res.string.source_amazon_music))
        NatuneSwitchRow(
            title = stringResource(Res.string.source_amazon_enable),
            description = stringResource(Res.string.source_amazon_enable_description),
            checked = settings.amazonEnabled,
            first = true,
            onCheckedChange = { PlaybackSources.setEnabled(AudioSourceType.AMAZON, it, settings) },
        )
        NatuneEnumChoice(
            title = stringResource(Res.string.audio_quality),
            description = null,
            current = settings.amazonAudioQuality.toNatuneEnum(AmazonSourceQuality.HD),
            labels = AmazonSourceQuality.entries.associateWith { stringResource(it.label) },
            onSelect = { settings.amazonAudioQuality = it.name },
        )
        NatuneSourceTextRow(
            title = stringResource(Res.string.source_custom_instances),
            value = settings.amazonCustomInstances,
            description = stringResource(Res.string.source_custom_instances_description),
            multiline = true,
            onSave = { settings.amazonCustomInstances = it },
        )
        NatuneSourceTextRow(
            title = stringResource(Res.string.source_amazon_operator_token),
            value = settings.amazonOperatorToken,
            description = null,
            last = true,
            secret = true,
            onSave = { settings.amazonOperatorToken = it },
        )
        Spacer(Modifier.height(12.dp))
        NatuneSectionLabel(stringResource(Res.string.source_qq_music))
        NatuneSwitchRow(
            title = stringResource(Res.string.source_qq_enable),
            description = stringResource(Res.string.source_qq_enable_description),
            checked = settings.qqMusicEnabled,
            first = true,
            onCheckedChange = { PlaybackSources.setEnabled(AudioSourceType.QQ, it, settings) },
        )
        NatuneEnumChoice(
            title = stringResource(Res.string.audio_quality),
            description = null,
            current = settings.qqMusicAudioQuality.toNatuneEnum(QqSourceQuality.LOSSLESS),
            labels = QqSourceQuality.entries.associateWith { stringResource(it.label) },
            onSelect = { settings.qqMusicAudioQuality = it.name },
        )
        NatuneSourceTextRow(
            title = stringResource(Res.string.source_qq_uin),
            value = settings.qqMusicUin,
            description = null,
            onSave = { settings.qqMusicUin = it },
        )
        NatuneSourceTextRow(
            title = stringResource(Res.string.source_qq_key),
            value = settings.qqMusicKey,
            description = null,
            secret = true,
            onSave = { settings.qqMusicKey = it },
        )
        NatuneEnumChoice(
            title = stringResource(Res.string.source_qq_login_type),
            description = null,
            current = QqLoginType.entries.firstOrNull { it.value == settings.qqMusicLoginType } ?: QqLoginType.QQ,
            labels =
                mapOf(
                    QqLoginType.QQ to stringResource(Res.string.source_qq_login_qq),
                    QqLoginType.WECHAT to stringResource(Res.string.source_qq_login_wechat),
                ),
            last = true,
            onSelect = { settings.qqMusicLoginType = it.value },
        )
        Spacer(Modifier.height(12.dp))
        NatuneGlassRow(
            title = stringResource(Res.string.source_apple_unavailable),
            description = stringResource(Res.string.source_apple_unavailable_description),
            first = true,
            last = true,
            interaction = { Modifier },
        ) {}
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
        Spacer(Modifier.height(12.dp))
        NatuneSectionLabel(stringResource(Res.string.monochrome_settings))
        NatuneSwitchRow(
            title = stringResource(Res.string.monochrome_enable),
            description = stringResource(Res.string.monochrome_enable_description),
            checked = settings.monochromeEnabled,
            first = true,
            onCheckedChange = { settings.monochromeEnabled = it },
        )
        NatuneSourceRefreshRow(
            title = stringResource(Res.string.monochrome_refresh_now),
            enabled = settings.monochromeEnabled,
            refresh = MonochromeScrape::refreshNow,
        )
        Spacer(Modifier.height(12.dp))
        NatuneSectionLabel(stringResource(Res.string.archivepool_settings))
        NatuneSwitchRow(
            title = stringResource(Res.string.archivepool_enable),
            description = stringResource(Res.string.archivepool_enable_description),
            checked = settings.archivePoolEnabled,
            first = true,
            onCheckedChange = { enabled ->
                settings.archivePoolEnabled = enabled
                if (enabled) refreshScope.launch(Dispatchers.IO) { ArchivePoolRefresh.refreshIfDue() }
            },
        )
        val poolUrlError = stringResource(Res.string.source_pool_https_required)
        NatuneSourceTextRow(
            title = stringResource(Res.string.archivepool_custom_base_url),
            value = settings.archivePoolCustomBaseUrl,
            description = stringResource(Res.string.archivepool_custom_base_url_description, ArchivePoolConfig.DEFAULT_PRIMARY),
            inputError = { if (it.isNotEmpty() && httpsEndpointOrNull(it) == null) poolUrlError else null },
            onSave = { input ->
                val base = httpsEndpointOrNull(input).orEmpty()
                if (base != httpsEndpointOrNull(settings.archivePoolCustomBaseUrl).orEmpty()) {
                    settings.applyStringBatch(mapOf(ArchivePoolCustomReadKeyKey to "", ArchivePoolCustomBaseUrlKey to base))
                    if (settings.archivePoolEnabled) refreshScope.launch(Dispatchers.IO) { ArchivePoolRefresh.refreshIfDue() }
                }
            },
        )
        NatuneSourceTextRow(
            title = stringResource(Res.string.archivepool_read_key),
            value = settings.archivePoolCustomReadKey,
            description = null,
            secret = true,
            onSave = { key ->
                if (key != settings.archivePoolCustomReadKey) {
                    settings.archivePoolCustomReadKey = key
                    if (settings.archivePoolEnabled) refreshScope.launch(Dispatchers.IO) { ArchivePoolRefresh.refreshIfDue() }
                }
            },
        )
        NatuneSourceRefreshRow(
            title = stringResource(Res.string.archivepool_refresh_now),
            enabled = settings.archivePoolEnabled,
            refresh = ArchivePoolRefresh::refreshNow,
        )
    }
    if (showOrderDialog) {
        SourceOrderDialog(
            initialOrder = order,
            isEnabled = { PlaybackSources.enabledFlag(it, settings) },
            onDismiss = { showOrderDialog = false },
            onConfirm = { newOrder ->
                val reordered = newOrder.iterator()
                PlaybackSources.setOrder(
                    savedOrder.map { if (it in order) reordered.next() else it },
                    settings,
                )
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
    val sources = remember(initialOrder) { mutableStateListOf(*initialOrder.toTypedArray()) }

    fun moveSource(
        from: Int,
        to: Int,
    ) {
        sources.add(to, sources.removeAt(from))
    }
    NatuneDefaultDialog(
        onDismiss = onDismiss,
        constrainContentHeight = true,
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
                onSettle = ::moveSource,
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
                            ReorderMenu(
                                onMoveUp = if (index > 0) ({ moveSource(index, index - 1) }) else null,
                                onMoveDown = if (index < sources.lastIndex) ({ moveSource(index, index + 1) }) else null,
                                onMoveToTop = if (index > 0) ({ moveSource(index, 0) }) else null,
                                onMoveToBottom = if (index < sources.lastIndex) ({ moveSource(index, sources.lastIndex) }) else null,
                                dragHandleModifier = Modifier.draggableHandle(),
                            )
                        }
                    }
                }
            }
        }
    }
}
