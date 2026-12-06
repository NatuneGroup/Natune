package com.metrolist.shared.settings

import com.metrolist.shared.constants.LegacyNatuneLyricsModeKey
import com.metrolist.shared.constants.NatuneAppFontKey
import com.metrolist.shared.constants.NatuneAppleMusicExperienceKey
import com.metrolist.shared.constants.NatuneAppleMusicMenusChosenKey
import com.metrolist.shared.constants.NatuneAppleMusicMenusKey
import com.metrolist.shared.constants.NatuneAppleMusicPaletteKey
import com.metrolist.shared.constants.NatuneAppleMusicSearchBarKey
import com.metrolist.shared.constants.NatuneHomeScreenStyleKey
import com.metrolist.shared.constants.NatuneLibraryStyleKey
import com.metrolist.shared.constants.NatuneLiquidGlassAdaptiveLuminanceKey
import com.metrolist.shared.constants.NatuneLiquidGlassBackdropVibrancyKey
import com.metrolist.shared.constants.NatuneLiquidGlassBlurRadiusKey
import com.metrolist.shared.constants.NatuneLiquidGlassChromaticAberrationKey
import com.metrolist.shared.constants.NatuneLiquidGlassDepth3DKey
import com.metrolist.shared.constants.NatuneLiquidGlassEnabledKey
import com.metrolist.shared.constants.NatuneLiquidGlassIntensityKey
import com.metrolist.shared.constants.NatuneLiquidGlassRefractionAmountKey
import com.metrolist.shared.constants.NatuneLiquidGlassRefractionHeightKey
import com.metrolist.shared.constants.NatuneLiquidGlassShadowDepthKey
import com.metrolist.shared.constants.NatuneLiquidGlassTintOpacityKey
import com.metrolist.shared.constants.NatuneLyricsBlurInactiveKey
import com.metrolist.shared.constants.NatuneLyricsEngineKey
import com.metrolist.shared.constants.NatuneLyricsFontSizeKey
import com.metrolist.shared.constants.NatuneLyricsLineSpacingKey
import com.metrolist.shared.constants.NatuneLyricsStyleKey
import com.metrolist.shared.constants.NatuneMiniPlayerBackgroundStyleKey
import com.metrolist.shared.constants.NatuneNavStyleBeforeAppleMusicKey
import com.metrolist.shared.constants.NatuneNavigationBarStyleKey
import com.metrolist.shared.constants.NatunePlayerArtworkCornerRadiusKey
import com.metrolist.shared.constants.NatunePlayerBackgroundStyleKey
import com.metrolist.shared.constants.NatunePlayerDesignStyleKey
import com.metrolist.shared.constants.NatunePlayerMenuStyleKey
import com.metrolist.shared.constants.NatunePlayerSliderStyleKey
import com.metrolist.shared.constants.NatuneQuickPicksDisplayModeKey
import com.metrolist.shared.constants.NatuneSearchBarPositionKey
import com.metrolist.shared.constants.NatuneStyleBeforeAppleMusicKey
import com.metrolist.shared.constants.PauseOnMuteKey
import com.metrolist.shared.constants.ResumeOnBluetoothConnectKey
import com.metrolist.shared.constants.SponsorBlockEnabledKey

// Pre-KMP Android stored style names; shared Settings stores these enums as ordinals.
internal fun mappedNatunePreferences(read: (String) -> Any?): Map<String, Any> =
    buildMap {
        putAll(mappedNatuneEqualizerProfiles(read))
        putAll(mappedNatuneDspEffects(read))

        fun add(
            source: String,
            target: String,
            convert: (Any) -> Any?,
        ) {
            if (read(target) == null) read(source)?.let(convert)?.let { put(target, it) }
        }

        fun choice(
            source: String,
            target: String,
            choices: List<Enum<*>>,
            aliases: Map<String, String> = emptyMap(),
        ) = add(source, target) { raw ->
            val name = (raw as? String)?.let { aliases[it] ?: it }
            choices.firstOrNull { it.name == name }?.ordinal
        }

        fun flag(
            source: String,
            target: String,
        ) = add(source, target) { it as? Boolean }

        fun inverted(
            source: String,
            target: String,
        ) = add(source, target) { (it as? Boolean)?.not() }

        fun number(
            source: String,
            target: String,
        ) = add(source, target) { (it as? Number)?.toFloat()?.takeIf(Float::isFinite) }

        choice("playerDesignStyle", NatunePlayerDesignStyleKey, NatunePlayerDesignStyle.entries)
        choice(
            "homeScreenStyle",
            NatuneHomeScreenStyleKey,
            NatuneHomeScreenStyle.entries,
            listOf("EXPRESSIVE", "BITCHORD", "MUZO", "CLASSIC").associateWith { NatuneHomeScreenStyle.NATUNE.name },
        )
        choice("player_menu_style", NatunePlayerMenuStyleKey, NatunePlayerMenuStyle.entries)
        choice("quickPicksDisplayMode", NatuneQuickPicksDisplayModeKey, NatuneQuickPicksDisplayMode.entries)
        choice("fontPreference", NatuneAppFontKey, NatuneAppFontPreference.entries)
        if (read("fontPreference") == null) {
            add("useSystemFont", NatuneAppFontKey) { value -> NatuneAppFontPreference.SYSTEM.ordinal.takeIf { value == true } }
        }
        choice("navigationBarStyle", NatuneNavigationBarStyleKey, NatuneNavigationBarStyle.entries)
        choice("searchBarPosition", NatuneSearchBarPositionKey, NatuneSearchBarPosition.entries)
        choice("libraryStyle", NatuneLibraryStyleKey, NatuneLibraryStyle.entries)
        choice("playerBackgroundStyle", NatunePlayerBackgroundStyleKey, NatunePlayerBackgroundStyle.entries)
        choice("miniPlayerBackgroundStyle", NatuneMiniPlayerBackgroundStyleKey, NatuneMiniPlayerBackgroundStyle.entries)
        choice("sliderStyle", NatunePlayerSliderStyleKey, NatuneSliderStyle.entries, mapOf("Standard" to "DEFAULT", "Wavy" to "SQUIGGLY"))
        legacyNatuneLyricsChoices(read(LegacyNatuneLyricsModeKey) ?: read("lyricsMode")).forEach { (key, value) ->
            if (read(key) == null) put(key, value)
        }
        inverted("hide_liked_songs_card", "showLikedPlaylist")
        inverted("hide_offline_card", "showDownloadedPlaylist")
        inverted("hide_cached_card", "showCachedPlaylist")
        inverted("hide_top50_card", "showTopPlaylist")
        flag("pauseOnDeviceMute", PauseOnMuteKey)
        flag("autoStartOnBluetooth", ResumeOnBluetoothConnectKey)
        flag("sponsor_block_enabled", SponsorBlockEnabledKey)
        flag("permanentShuffle", "persistentShuffleAcrossQueues")
        flag("hideVideo", "hideVideoSongs")
        flag("enableUpdateNotification", "updateNotifications")
        flag("apple_music_experience", NatuneAppleMusicExperienceKey)
        flag("apple_music_menus", NatuneAppleMusicMenusKey)
        flag("apple_music_search_bar", NatuneAppleMusicSearchBarKey)
        flag("apple_music_palette", NatuneAppleMusicPaletteKey)
        add("player_menu_style", NatuneAppleMusicMenusChosenKey) { value ->
            true.takeIf {
                NatunePlayerMenuStyle.entries.any {
                    it.name ==
                        value
                }
            }
        }
        add("style_before_apple_music", NatuneStyleBeforeAppleMusicKey) { it as? String }
        add("navigation_style_before_apple_music", NatuneNavStyleBeforeAppleMusicKey) { it as? String }
        number("thumbnailCornerRadius", NatunePlayerArtworkCornerRadiusKey)
        number("lyricsTextSize", NatuneLyricsFontSizeKey)
        number("lyricsLineSpacing", NatuneLyricsLineSpacingKey)
        flag("lyricsLineBlur", NatuneLyricsBlurInactiveKey)
        flag("liquidGlassEnabled", NatuneLiquidGlassEnabledKey)
        add("liquidGlassIntensity", NatuneLiquidGlassIntensityKey) { value ->
            (value as? String)?.takeIf { name ->
                LiquidGlassIntensity.entries.any {
                    it.name ==
                        name
                }
            }
        }
        number("liquidGlassRefractionHeight", NatuneLiquidGlassRefractionHeightKey)
        number("liquidGlassRefractionAmount", NatuneLiquidGlassRefractionAmountKey)
        number("liquidGlassBlurRadius", NatuneLiquidGlassBlurRadiusKey)
        number("liquidGlassTintOpacity", NatuneLiquidGlassTintOpacityKey)
        number("liquidGlassShadowDepth", NatuneLiquidGlassShadowDepthKey)
        flag("liquidGlassDepth3D", NatuneLiquidGlassDepth3DKey)
        flag("liquidGlassChromaticAberration", NatuneLiquidGlassChromaticAberrationKey)
        flag("liquidGlassBackdropVibrancy", NatuneLiquidGlassBackdropVibrancyKey)
        flag("liquidGlassAdaptiveLuminance", NatuneLiquidGlassAdaptiveLuminanceKey)
    }

// Pre-KMP stored enum names; earlier KMP settings and portable backups stored ordinals.
internal fun legacyNatuneLyricsChoices(mode: Any?): Map<String, Int> {
    val stored = mode?.toString()
    val engine =
        when (stored) {
            "0", "1", "2", "ENHANCED", "SPOTIFY", "V2" -> NatuneLyricsEngine.ENHANCED
            "3", "4", "SIMPMUSIC", "METROLIST" -> NatuneLyricsEngine.METROLIST
            else -> return emptyMap()
        }
    val style = if (stored == "3" || stored == "SIMPMUSIC") NatuneLyricsStyle.SIMPMUSIC else NatuneLyricsStyle.DEFAULT
    return mapOf(NatuneLyricsEngineKey to engine.ordinal, NatuneLyricsStyleKey to style.ordinal)
}
