package com.metrolist.shared.settings

import com.metrolist.shared.constants.NatuneHideNavigationBarLabelsKey
import com.metrolist.shared.constants.NatuneNavigationBarCompactBehaviorKey
import com.metrolist.shared.constants.NatuneNavigationBarCornerRadiusKey
import com.metrolist.shared.constants.NatuneNavigationBarHeightKey
import com.metrolist.shared.constants.NatuneNavigationBarWidthKey
import com.russhwolf.settings.Settings as KmpSettings

/**
 * Decodes a stored enum name strictly by exact name, falling back to [defaultValue].
 */
inline fun <reified E : Enum<E>> String?.toNatuneEnum(defaultValue: E): E = enumValues<E>().firstOrNull { it.name == this } ?: defaultValue

/**
 * All Natune Android player styles ported into shared KMP, preserving exact declaration order.
 * METROLIST_KMP keeps Metrolist's built-in player available alongside all 17 Natune styles.
 */
enum class NatunePlayerDesignStyle {
    V1,
    V2,
    V3,
    V4,
    V5,
    V6,
    V7,
    V8,
    V9,
    APPLE_MUSIC,
    V10,
    BITCHORD,
    TIKTOK,
    SIMPMUSIC,
    SPATIALFLOW,
    LOOPER,
    FLAMINGO,
    METROLIST_KMP,
    ;

    companion object {
        val Default: NatunePlayerDesignStyle = V4
    }
}

/**
 * Player three-dot and lyrics menu style. APPLE_MUSIC is default; MD3 is Material 3 Expressive.
 */
enum class NatunePlayerMenuStyle {
    APPLE_MUSIC,
    MD3,
    ;

    companion object {
        val Default: NatunePlayerMenuStyle = APPLE_MUSIC
    }
}

/** Preset status derived from independently chosen Natune surfaces. */
enum class NatuneInterfaceStyle {
    MATERIAL_EXPRESSIVE,
    APPLE_MUSIC,
    CUSTOM,
}

/** Stored by position, so new styles go last. METROLIST keeps Metrolist's own slim and floating bars. */
enum class NatuneNavigationBarStyle {
    DEFAULT,
    FLOATING,
    YUMA_PLAYER,
    APPLE_MUSIC,
    SUKISU,
    METROLIST,
}

object NatuneNavigationBarDefaults {
    const val WIDTH = 0.8f
    const val HEIGHT = 1f
    const val OPACITY = 1f
    const val TRANSPARENCY = 0f
    const val LABEL_SPACING = 4f
    const val CORNER_RADIUS = 28f
    const val GLOW_INTENSITY = 1f
}

enum class NatuneNavigationBarCompactBehavior {
    ADAPTIVE,
    ALWAYS_EXPANDED,
    ALWAYS_COMPACT,
}

enum class NatuneSearchBarPosition {
    TOP,
    BOTTOM,
}

enum class NatuneMiniPlayerBackgroundStyle {
    THEME,
    GRADIENT,
    GLOW,
    FROSTED,
    LIQUID_GLASS,
}

enum class NatuneLibraryStyle {
    DEFAULT,
    APPLE_MUSIC,
}

enum class NatuneAppFontPreference {
    DEFAULT,
    SYSTEM,
    INTER,
    CUSTOM,
    PLATFORM,
}

enum class HomeSource { YOUTUBE, SPOTIFY }

/** The Home screen designs. */
enum class NatuneHomeScreenStyle {
    /** Metrolist's home with the quick picks hero carousel on top. */
    NATUNE,
    METROLIST,
}

enum class NatuneQuickPicksDisplayMode { CARD, LIST }

/** Natune player backdrop visual styles. */
enum class NatunePlayerBackgroundStyle {
    GRADIENT,
    BLUR,
    BLUR_GRADIENT,
    ANIMATED_GRADIENT,
    MESH,
    DEFAULT,
    BLACK,
    CUSTOM_IMAGE,
}

/** Natune player progress slider styles (DEFAULT uses stock Material 3 Slider). */
enum class NatuneSliderStyle {
    DEFAULT,
    SQUIGGLY,
    SLIM,
    CAPSULE,
    APPLE_MUSIC,
    BITCHORD,
    SPATIALFLOW,
    LOOPER,
}

/** Backdrop of the Natune lyrics page. */
enum class NatuneLyricsBackgroundStyle {
    DEFAULT,
    MOVING_BLUR,
    FOLLOW_THEME,
    COLORING,
}

/** Natune lyrics renderer styles wired to Metrolist's LyricsRepository. */
enum class NatuneLyricsRendererStyle {
    ENHANCED,
    SPOTIFY,
    V2,
    SIMPMUSIC,
    METROLIST,
}

/** Natune palette tonal style presets. */
enum class NatunePaletteStyle {
    TONAL_SPOT,
    VIBRANT,
    EXPRESSIVE,
    CONTENT,
    RAINBOW,
    FRUIT_SALAD,
    NEUTRAL,
    MONOCHROME,
    FIDELITY,
    YUMA,
}

enum class LiquidGlassIntensity {
    SUBTLE,
    STANDARD,
    VIVID,
}

object LiquidGlassTuningDefaults {
    val intensity: LiquidGlassIntensity = LiquidGlassIntensity.STANDARD
    const val REFRACTION_HEIGHT: Float = 0.30f
    const val REFRACTION_AMOUNT: Float = 0.75f
    const val BLUR_RADIUS: Float = 0.65f
    const val TINT_OPACITY: Float = 1.40f
    const val SHADOW_DEPTH: Float = 0.45f
    const val DEPTH_3D: Boolean = true
    const val CHROMATIC_ABERRATION: Boolean = true
    const val BACKDROP_VIBRANCY: Boolean = true
    const val ADAPTIVE_LUMINANCE: Boolean = true
    const val TINT_OPACITY_MAX: Float = 2f
}

data class LiquidGlassTuningValues(
    val intensity: LiquidGlassIntensity = LiquidGlassTuningDefaults.intensity,
    val refractionHeightFraction: Float = LiquidGlassTuningDefaults.REFRACTION_HEIGHT,
    val refractionAmountFraction: Float = LiquidGlassTuningDefaults.REFRACTION_AMOUNT,
    val blurFraction: Float = LiquidGlassTuningDefaults.BLUR_RADIUS,
    val tintFraction: Float = LiquidGlassTuningDefaults.TINT_OPACITY,
    val shadowFraction: Float = LiquidGlassTuningDefaults.SHADOW_DEPTH,
    val depth3D: Boolean = LiquidGlassTuningDefaults.DEPTH_3D,
    val chromaticAberration: Boolean = LiquidGlassTuningDefaults.CHROMATIC_ABERRATION,
    val backdropVibrancy: Boolean = LiquidGlassTuningDefaults.BACKDROP_VIBRANCY,
    val adaptiveLuminance: Boolean = LiquidGlassTuningDefaults.ADAPTIVE_LUMINANCE,
) {
    private val presetRefraction: Float
        get() =
            when (intensity) {
                LiquidGlassIntensity.SUBTLE -> 0.55f
                LiquidGlassIntensity.STANDARD -> 1f
                LiquidGlassIntensity.VIVID -> 1.45f
            }

    private val presetBlur: Float
        get() =
            when (intensity) {
                LiquidGlassIntensity.SUBTLE -> 0.70f
                LiquidGlassIntensity.STANDARD -> 1f
                LiquidGlassIntensity.VIVID -> 1.30f
            }

    val refractionHeightFactor: Float
        get() = relative(refractionHeightFraction, LiquidGlassTuningDefaults.REFRACTION_HEIGHT) * presetRefraction

    val refractionAmountFactor: Float
        get() = relative(refractionAmountFraction, LiquidGlassTuningDefaults.REFRACTION_AMOUNT) * presetRefraction

    val blurFactor: Float
        get() = relative(blurFraction, LiquidGlassTuningDefaults.BLUR_RADIUS) * presetBlur

    val tintFactor: Float
        get() = relative(tintFraction, LiquidGlassTuningDefaults.TINT_OPACITY)

    val shadowFactor: Float
        get() = relative(shadowFraction, LiquidGlassTuningDefaults.SHADOW_DEPTH)

    val saturation: Float
        get() = if (backdropVibrancy) 1.7f else 1.0f

    companion object {
        val STOCK = LiquidGlassTuningValues()

        fun intensityOf(stored: String?): LiquidGlassIntensity =
            LiquidGlassIntensity.entries.firstOrNull { it.name == stored } ?: LiquidGlassTuningDefaults.intensity

        private fun relative(
            value: Float,
            default: Float,
        ): Float = if (value.isFinite()) value.coerceAtLeast(0f) / default else 1f
    }
}

fun Settings.currentLiquidGlassTuning(): LiquidGlassTuningValues =
    LiquidGlassTuningValues(
        intensity = LiquidGlassTuningValues.intensityOf(natuneLiquidGlassIntensity),
        refractionHeightFraction = natuneLiquidGlassRefractionHeight,
        refractionAmountFraction = natuneLiquidGlassRefractionAmount,
        blurFraction = natuneLiquidGlassBlurRadius,
        tintFraction = natuneLiquidGlassTintOpacity,
        shadowFraction = natuneLiquidGlassShadowDepth,
        depth3D = natuneLiquidGlassDepth3D,
        chromaticAberration = natuneLiquidGlassChromaticAberration,
        backdropVibrancy = natuneLiquidGlassBackdropVibrancy,
        adaptiveLuminance = natuneLiquidGlassAdaptiveLuminance,
    )

fun Settings.resetLiquidGlassTuning() {
    natuneLiquidGlassIntensity = LiquidGlassTuningDefaults.intensity.name
    natuneLiquidGlassRefractionHeight = LiquidGlassTuningDefaults.REFRACTION_HEIGHT
    natuneLiquidGlassRefractionAmount = LiquidGlassTuningDefaults.REFRACTION_AMOUNT
    natuneLiquidGlassBlurRadius = LiquidGlassTuningDefaults.BLUR_RADIUS
    natuneLiquidGlassTintOpacity = LiquidGlassTuningDefaults.TINT_OPACITY
    natuneLiquidGlassShadowDepth = LiquidGlassTuningDefaults.SHADOW_DEPTH
    natuneLiquidGlassDepth3D = LiquidGlassTuningDefaults.DEPTH_3D
    natuneLiquidGlassChromaticAberration = LiquidGlassTuningDefaults.CHROMATIC_ABERRATION
    natuneLiquidGlassBackdropVibrancy = LiquidGlassTuningDefaults.BACKDROP_VIBRANCY
    natuneLiquidGlassAdaptiveLuminance = LiquidGlassTuningDefaults.ADAPTIVE_LUMINANCE
}

/**
 * Coordinates the atomic Natune Apple Music preset vs independent surface switches.
 */
fun Settings.applyNatuneInterfaceStyle(style: NatuneInterfaceStyle) {
    if (style == NatuneInterfaceStyle.CUSTOM || currentNatuneInterfaceStyle() == style) return
    val enabled = style == NatuneInterfaceStyle.APPLE_MUSIC
    val currentPlayer = natunePlayerDesignStyle
    val currentNav = natuneNavigationBarStyle
    natuneAppleMusicExperience = enabled
    natuneLibraryStyle = if (enabled) NatuneLibraryStyle.APPLE_MUSIC else NatuneLibraryStyle.DEFAULT
    natuneAppleMusicMenus = enabled
    natuneAppleMusicMenusChosen = true
    natunePlayerMenuStyle = if (enabled) NatunePlayerMenuStyle.APPLE_MUSIC else NatunePlayerMenuStyle.MD3
    natuneAppleMusicSearchBar = enabled
    natuneAppleMusicPalette = enabled

    if (enabled) {
        if (currentPlayer != NatunePlayerDesignStyle.APPLE_MUSIC) {
            natuneStyleBeforeAppleMusic = currentPlayer.name
        }
        if (currentNav != NatuneNavigationBarStyle.APPLE_MUSIC) {
            natuneNavStyleBeforeAppleMusic = currentNav.name
        }
        natunePlayerDesignStyle = NatunePlayerDesignStyle.APPLE_MUSIC
        natuneNavigationBarStyle = NatuneNavigationBarStyle.APPLE_MUSIC
    } else {
        if (currentPlayer == NatunePlayerDesignStyle.APPLE_MUSIC) {
            val restored = natuneStyleBeforeAppleMusic.toNatuneEnum(NatunePlayerDesignStyle.Default)
            natunePlayerDesignStyle =
                if (restored == NatunePlayerDesignStyle.APPLE_MUSIC) NatunePlayerDesignStyle.Default else restored
        }
        if (currentNav == NatuneNavigationBarStyle.APPLE_MUSIC) {
            val restored = natuneNavStyleBeforeAppleMusic.toNatuneEnum(NatuneNavigationBarStyle.DEFAULT)
            natuneNavigationBarStyle =
                if (restored == NatuneNavigationBarStyle.APPLE_MUSIC) NatuneNavigationBarStyle.DEFAULT else restored
        }
    }
}

/**
 * The chosen compact behaviour. Until one is picked, "Hide while scrolling" decides between folding the bar and always
 * showing it. Apple Music is the one-row layout by definition.
 */
fun Settings.navigationBarCompactBehavior(): NatuneNavigationBarCompactBehavior =
    if (natuneNavigationBarStyle == NatuneNavigationBarStyle.APPLE_MUSIC) {
        NatuneNavigationBarCompactBehavior.ALWAYS_COMPACT
    } else {
        NatuneNavigationBarCompactBehavior.entries.firstOrNull { it.name == natuneNavigationBarCompactBehavior }
            ?: if (natuneNavigationBarHideOnScroll) {
                NatuneNavigationBarCompactBehavior.ADAPTIVE
            } else {
                NatuneNavigationBarCompactBehavior.ALWAYS_EXPANDED
            }
    }

fun Settings.navigationBarDimensionsAreDefault(): Boolean =
    natuneNavigationBarWidth == NatuneNavigationBarDefaults.WIDTH &&
        natuneNavigationBarHeight == NatuneNavigationBarDefaults.HEIGHT &&
        natuneNavigationBarOpacity == NatuneNavigationBarDefaults.OPACITY &&
        natuneNavigationBarTransparency == NatuneNavigationBarDefaults.TRANSPARENCY &&
        natuneNavigationBarLabelSpacing == NatuneNavigationBarDefaults.LABEL_SPACING &&
        natuneNavigationBarCornerRadius == NatuneNavigationBarDefaults.CORNER_RADIUS

fun Settings.resetNavigationBarDimensions() {
    natuneNavigationBarWidth = NatuneNavigationBarDefaults.WIDTH
    natuneNavigationBarHeight = NatuneNavigationBarDefaults.HEIGHT
    natuneNavigationBarOpacity = NatuneNavigationBarDefaults.OPACITY
    natuneNavigationBarTransparency = NatuneNavigationBarDefaults.TRANSPARENCY
    natuneNavigationBarLabelSpacing = NatuneNavigationBarDefaults.LABEL_SPACING
    natuneNavigationBarCornerRadius = NatuneNavigationBarDefaults.CORNER_RADIUS
}

/** The frosted, tinted and Liquid Glass bars replace one another, so choosing one turns the others off. */
fun Settings.setNavigationBarTreatment(
    frosted: Boolean = false,
    tinted: Boolean = false,
    liquidGlass: Boolean = false,
) {
    natuneNavigationBarFrostedBlur = frosted
    natuneNavigationBarTintFrostedBlur = tinted
    natuneLiquidGlassNavBarEnabled = liquidGlass
}

fun Settings.setNatunePlayerMenuStyle(style: NatunePlayerMenuStyle) {
    natunePlayerMenuStyle = style
    natuneAppleMusicMenus = style == NatunePlayerMenuStyle.APPLE_MUSIC
    natuneAppleMusicMenusChosen = true
}

fun Settings.currentNatuneInterfaceStyle(): NatuneInterfaceStyle {
    val chosenMenus = if (natuneAppleMusicMenusChosen) natunePlayerMenuStyle == NatunePlayerMenuStyle.APPLE_MUSIC else null
    val surfaces =
        listOfNotNull(
            natunePlayerDesignStyle == NatunePlayerDesignStyle.APPLE_MUSIC,
            natuneLibraryStyle == NatuneLibraryStyle.APPLE_MUSIC,
            natuneNavigationBarStyle == NatuneNavigationBarStyle.APPLE_MUSIC,
            chosenMenus,
            natuneAppleMusicSearchBar,
            natuneAppleMusicPalette,
        )
    return when {
        surfaces.all { it } -> NatuneInterfaceStyle.APPLE_MUSIC
        surfaces.none { it } -> NatuneInterfaceStyle.MATERIAL_EXPRESSIVE
        else -> NatuneInterfaceStyle.CUSTOM
    }
}

// Saved by this app before its navigation bars used Natune's settings: other names, the height in dp around a 64 dp
// default and the compact mode stored by position. The icon size and the Mochy settings have no replacement.
private const val OLD_COMPACT_BEHAVIOR_KEY = "natuneNavigationBarCompactBehavior"
private const val OLD_HEIGHT_KEY = "natuneNavigationBarHeight"
private const val OLD_WIDTH_KEY = "natuneNavigationBarWidth"
private const val OLD_CORNER_RADIUS_KEY = "natuneNavigationBarCornerRadius"
private const val OLD_SHOW_LABELS_KEY = "natuneNavigationBarShowLabels"
private const val OLD_DEFAULT_HEIGHT_DP = 64f
private val droppedOldSettingKeys =
    setOf("natuneNavigationBarIconSize", "mochyModulesCatalogUrl", "mochyModulesStateJson", "mochyProfilePhotoUri")
private val oldNavigationSettingKeys =
    setOf(OLD_COMPACT_BEHAVIOR_KEY, OLD_HEIGHT_KEY, OLD_WIDTH_KEY, OLD_CORNER_RADIUS_KEY, OLD_SHOW_LABELS_KEY) +
        droppedOldSettingKeys

/** The current setting for an old one, or null when it has no replacement or is damaged. */
private fun currentNavigationSetting(
    key: String,
    value: Any,
): PortableSetting? {
    val number = (value as? Float)?.takeIf(Float::isFinite)
    return when (key) {
        OLD_COMPACT_BEHAVIOR_KEY -> {
            (value as? Int)
                ?.let(NatuneNavigationBarCompactBehavior.entries::getOrNull)
                ?.let { PortableSetting(NatuneNavigationBarCompactBehaviorKey, SettingType.STRING, it.name) }
        }

        OLD_HEIGHT_KEY -> {
            number?.let {
                PortableSetting(
                    NatuneNavigationBarHeightKey,
                    SettingType.FLOAT,
                    (it / OLD_DEFAULT_HEIGHT_DP).coerceIn(0.8f, 1.4f).toString(),
                )
            }
        }

        OLD_WIDTH_KEY -> {
            number?.let { PortableSetting(NatuneNavigationBarWidthKey, SettingType.FLOAT, it.coerceIn(0.5f, 1f).toString()) }
        }

        OLD_CORNER_RADIUS_KEY -> {
            number?.let { PortableSetting(NatuneNavigationBarCornerRadiusKey, SettingType.FLOAT, it.coerceIn(0f, 48f).toString()) }
        }

        OLD_SHOW_LABELS_KEY -> {
            (value as? Boolean)?.let { PortableSetting(NatuneHideNavigationBarLabelsKey, SettingType.BOOLEAN, (!it).toString()) }
        }

        else -> {
            null
        }
    }
}

private fun PortableSetting.typedValue(): Any? =
    when (type) {
        SettingType.STRING -> value
        SettingType.BOOLEAN -> value.toBooleanStrictOrNull()
        SettingType.INT -> value.toIntOrNull()
        SettingType.LONG -> value.toLongOrNull()
        SettingType.FLOAT -> value.toFloatOrNull()
    }

/** Converts navigation bar settings from a backup made before the port. A current setting in the same backup wins. */
internal fun PortableSettings.withCurrentNavigationSettings(): PortableSettings {
    if (entries.none { it.key in oldNavigationSettingKeys }) return this
    val kept = entries.filterNot { it.key in oldNavigationSettingKeys }
    val keys = kept.mapTo(mutableSetOf(), PortableSetting::key)
    val converted =
        entries
            .mapNotNull { entry -> entry.typedValue()?.let { currentNavigationSetting(entry.key, it) } }
            .filter { it.key !in keys }
    return copy(entries = kept + converted)
}

/** The same conversion for an install upgraded from before the port. */
internal fun KmpSettings.migrateOldNavigationSettings() {
    val stored = oldNavigationSettingKeys.filterTo(mutableSetOf(), ::hasKey)
    if (stored.isEmpty()) return
    val converted =
        stored.mapNotNull { key ->
            val value =
                runCatching {
                    when (key) {
                        OLD_COMPACT_BEHAVIOR_KEY -> getIntOrNull(key)
                        OLD_SHOW_LABELS_KEY -> getBooleanOrNull(key)
                        in droppedOldSettingKeys -> null
                        else -> getFloatOrNull(key)
                    }
                }.getOrNull()
            value?.let { currentNavigationSetting(key, it) }?.takeUnless { hasKey(it.key) }
        }
    applyBatch(converted, stored)
}
