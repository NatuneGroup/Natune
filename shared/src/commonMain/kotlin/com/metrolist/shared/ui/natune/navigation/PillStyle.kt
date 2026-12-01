/*
 * Natune (2026)
 * Natune's PillStyle: the geometry and material its bottom chrome shares.
 * ArchiveTune (2026) | © Rukamori — github.com/rukamori | Portions © vossgraves — github.com/vossgraves
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.navigation

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.metrolist.shared.settings.NatuneNavigationBarDefaults
import com.metrolist.shared.settings.NatuneNavigationBarStyle
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.natune.glass.LocalLiquidGlassBackdrop
import com.metrolist.shared.ui.natune.glass.rememberLiquidGlassEnabled

// Frosted backdrop blur radius, in px (RenderEffect works in raw pixels). Shared by the navigation
// bar and the mini player's frosted background so the two read as one material.
const val PILL_FROST_BLUR_RADIUS_PX = 60f

// How much of the blurred backdrop shows through the opaque base. The base is always fully opaque
// and the blurred content is composited on top at this alpha, so page brightness can only ever
// modulate the surface by this fraction — and an empty backdrop layer simply yields a solid pill.
const val PILL_FROST_OVERLAY_ALPHA = 0.30f

// The tinted variant sits on a dark translucent base, so a higher overlay alpha lets the blurred
// app content read through it as tinted glass.
const val PILL_TINT_FROST_OVERLAY_ALPHA = 0.45f

private const val APPLE_PILL_CONTAINER_ALPHA = 0.92f
private const val FROSTED_TINT_CONTAINER_ALPHA = 0.85f
private val PillBorderWidth = 1.dp

enum class PillRole {
    NAVIGATION_BAR,
    MINI_PLAYER,
    STANDALONE,
}

enum class PillBackdrop {
    NONE,
    FROSTED,
    LIQUID_GLASS,
}

val NatuneNavigationBarStyle.floats: Boolean
    get() =
        this == NatuneNavigationBarStyle.FLOATING || this == NatuneNavigationBarStyle.APPLE_MUSIC ||
            this == NatuneNavigationBarStyle.SUKISU

val NatuneNavigationBarStyle.pillHorizontalInset: Dp
    get() = if (floats) FloatingNavigationBarHorizontalPadding else NavigationBarHorizontalPadding

val NatuneNavigationBarStyle.pillBottomInset: Dp
    get() = if (floats) FloatingNavigationBarBottomPadding else NavigationBarBottomPadding

val NatuneNavigationBarStyle.pillMaxWidth: Dp
    get() = if (this == NatuneNavigationBarStyle.DEFAULT) NavigationBarMaxWidth else FloatingNavigationBarMaxWidth

/**
 * The geometry and material of the bottom chrome, resolved once from the navigation bar style the
 * user picked in Appearance. The navigation bar, the mini player and the bottom search pill all read
 * it, so they share a corner radius, insets, elevation, hairline and surface tone instead of each
 * hard-coding its own. Ported from the baseline PillStyle.
 *
 * [containerColor] is the navigation bar's own surface (frosted, tinted, pure-black, translucent);
 * [raisedContainerColor] is the tone of the surfaces stacked above it. The search pill sits inside
 * the content that the frosted and liquid-glass backdrops record, so it cannot sample them without
 * rendering recursively — it takes the raised tone and the shared shape and elevation only.
 */
class PillStyle(
    val navigationStyle: NatuneNavigationBarStyle,
    val backdrop: PillBackdrop,
    val tinted: Boolean,
    val cornerRadius: Dp,
    val widthFraction: Float,
    val containerColor: Color,
    val raisedContainerColor: Color,
    val contentColor: Color,
    val tintedContent: Color,
    val compact: Boolean,
    borderColor: Color?,
) {
    val horizontalInset: Dp get() = navigationStyle.pillHorizontalInset
    val bottomInset: Dp get() = navigationStyle.pillBottomInset
    val maxWidth: Dp get() = navigationStyle.pillMaxWidth * (if (compact) 0.9f else 1f)
    val isDocked: Boolean get() = navigationStyle == NatuneNavigationBarStyle.DEFAULT
    val tonalElevation: Dp get() = NavigationBarDefaults.Elevation
    val shadowElevation: Dp
        get() = if (navigationStyle.floats) 8.dp else NavigationBarDefaults.Elevation
    val border: BorderStroke? = borderColor?.let { BorderStroke(PillBorderWidth, it) }

    /**
     * Docked pills pinch toward the junction with their neighbour as [proximity] rises; floating and
     * Apple Music pills never dock, so they keep one radius on every corner.
     */
    fun shape(
        role: PillRole,
        proximity: Float = 0f,
    ): Shape {
        if (backdrop == PillBackdrop.LIQUID_GLASS && role != PillRole.MINI_PLAYER) {
            return RoundedCornerShape(percent = 50)
        }
        if (navigationStyle == NatuneNavigationBarStyle.APPLE_MUSIC) return RoundedCornerShape(percent = 50)
        if (!isDocked) return RoundedCornerShape(cornerRadius)
        val docking = proximity.coerceIn(0f, 1f)
        val standalone = if (compact) 24.dp else FloatingBarStandaloneCornerRadius
        val outerRadius = if (compact) 20.dp else FloatingBarOuterCornerRadius
        val junctionRadius = if (compact) 10.dp else FloatingBarJunctionCornerRadius
        return when (role) {
            PillRole.NAVIGATION_BAR -> {
                val top = lerp(standalone, junctionRadius, docking)
                val bottom = lerp(standalone, outerRadius, docking)
                RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
            }

            PillRole.MINI_PLAYER -> {
                val top = lerp(standalone, outerRadius, docking)
                val bottom = lerp(standalone, junctionRadius, docking)
                RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
            }

            PillRole.STANDALONE -> {
                RoundedCornerShape(standalone)
            }
        }
    }
}

// The baseline dimensions the bottom chrome shares.
val NavigationBarHorizontalPadding = 12.dp
val NavigationBarBottomPadding = 10.dp
val NavigationBarMaxWidth = 420.dp
val FloatingBarStandaloneCornerRadius = 32.dp
val FloatingBarOuterCornerRadius = 28.dp
val FloatingBarJunctionCornerRadius = 12.dp
val NavigationBarHeight = 78.dp
val FloatingNavigationBarHorizontalPadding = 24.dp
val FloatingNavigationBarBottomPadding = 16.dp
val FloatingNavigationBarMaxWidth = 360.dp
val NavigationBarHideScrollThreshold = 14.dp
val CompactControlSize = 56.dp
val CompactControlGap = 12.dp
val NavigationItemsMaxWidth = 360.dp
val NavigationItemVerticalPadding = 8.dp

val NavigationBarAnimationSpec =
    spring<Dp>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessLow,
    )

/** The glow strength for the bar. "Stock colours" turns the glow off. */
fun Settings.navigationBarGlowStrength(): Float =
    if (natuneNavigationBarGlassGlow && !natuneCompactControlsStockColor) natuneNavigationBarGlassGlowIntensity else 0f

/** The pill the current settings describe, resolved against what this device can draw. */
@Composable
fun rememberPillStyle(style: NatuneNavigationBarStyle = Settings.shared.natuneNavigationBarStyle): PillStyle {
    val settings = Settings.shared
    return rememberPillStyle(
        style = style,
        pureBlack = MaterialTheme.colorScheme.background == Color.Black,
        frostedBlur = settings.natuneNavigationBarFrostedBlur,
        tintFrostedBlur = settings.natuneNavigationBarTintFrostedBlur,
        liquidGlass =
            rememberLiquidGlassEnabled() && settings.natuneLiquidGlassNavBarEnabled &&
                !settings.natuneCompactControlsStockColor,
        frostedBackdropAvailable = LocalNavigationBarBackdrop.current != null,
        liquidGlassBackdropAvailable = LocalLiquidGlassBackdrop.current != null,
    )
}

@Composable
fun rememberPillStyle(
    style: NatuneNavigationBarStyle,
    pureBlack: Boolean,
    frostedBlur: Boolean,
    tintFrostedBlur: Boolean,
    liquidGlass: Boolean,
    frostedBackdropAvailable: Boolean,
    liquidGlassBackdropAvailable: Boolean,
): PillStyle {
    val colors = MaterialTheme.colorScheme
    val settings = Settings.shared
    val compactBottomPills = settings.natuneCompactBottomPills
    val useCompactPills =
        compactBottomPills && style != NatuneNavigationBarStyle.YUMA_PLAYER && style != NatuneNavigationBarStyle.APPLE_MUSIC
    val widthPreference = settings.natuneNavigationBarWidth
    val opacity = settings.natuneNavigationBarOpacity
    val transparency = settings.natuneNavigationBarTransparency
    val cornerRadiusPreference = settings.natuneNavigationBarCornerRadius
    val surfaceContainer = colors.surfaceContainer
    val surfaceContainerHigh = colors.surfaceContainerHigh
    val outlineVariant = colors.outlineVariant
    val onSurface = colors.onSurface
    val primary = colors.primary
    val schemeIsDark = pureBlack || colors.background.luminance() < 0.5f

    val isYumaPlayer = style == NatuneNavigationBarStyle.YUMA_PLAYER
    // Both Apple-flavoured bars sit on a neutral translucent surface with a hairline edge.
    val isNeutralCapsule = isYumaPlayer || style == NatuneNavigationBarStyle.APPLE_MUSIC
    // The host only provides these backdrops where the platform can blur.
    val canLiquidGlass = liquidGlass && liquidGlassBackdropAvailable
    val canBlurBackdrop = (frostedBlur || tintFrostedBlur) && frostedBackdropAvailable
    val tintedBase = if (schemeIsDark) lerp(Color.Black, primary, 0.30f) else lerp(Color.White, primary, 0.26f)
    val tintedContent = if (schemeIsDark) Color.White else lerp(primary, Color.Black, 0.55f)
    val containerColor =
        when {
            // Transparent so the liquid-glass shader tint shows through.
            canLiquidGlass -> {
                Color.Transparent
            }

            canBlurBackdrop -> {
                when {
                    tintFrostedBlur -> tintedBase.copy(alpha = FROSTED_TINT_CONTAINER_ALPHA)

                    // Pure black still needs some surface under the blur, or the frost is invisible.
                    pureBlack -> Color.Black.copy(alpha = 0.45f)

                    else -> surfaceContainer
                }
            }

            tintFrostedBlur -> {
                tintedBase
            }

            pureBlack -> {
                Color.Black
            }

            isNeutralCapsule -> {
                surfaceContainer.copy(alpha = APPLE_PILL_CONTAINER_ALPHA)
            }

            // Transparency applies only without a frost overlay, which already provides the
            // see-through effect; adding it there would double-count.
            else -> {
                surfaceContainer.copy(alpha = (opacity * (1f - transparency)).coerceIn(0.05f, 1f))
            }
        }

    return PillStyle(
        navigationStyle = style,
        backdrop =
            when {
                canLiquidGlass -> PillBackdrop.LIQUID_GLASS
                canBlurBackdrop -> PillBackdrop.FROSTED
                else -> PillBackdrop.NONE
            },
        tinted = tintFrostedBlur,
        cornerRadius =
            if (useCompactPills) {
                20.dp
            } else if (style == NatuneNavigationBarStyle.DEFAULT) {
                FloatingBarStandaloneCornerRadius
            } else {
                cornerRadiusPreference.dp
            },
        widthFraction =
            when (style) {
                NatuneNavigationBarStyle.YUMA_PLAYER -> {
                    if (widthPreference == NatuneNavigationBarDefaults.WIDTH) 0.94f else widthPreference.coerceIn(0.6f, 1f)
                }

                // 4nx3b's bar geometry: the user's width (80% by default), never a fixed narrow
                // pill that three labelled tabs cannot fit in.
                NatuneNavigationBarStyle.APPLE_MUSIC -> {
                    widthPreference.coerceIn(0.5f, 1f)
                }

                NatuneNavigationBarStyle.FLOATING -> {
                    widthPreference.coerceIn(0.5f, 1f) * (if (useCompactPills) 0.9f else 1f)
                }

                NatuneNavigationBarStyle.SUKISU -> {
                    widthPreference.coerceIn(0.5f, 1f) * (if (useCompactPills) 0.9f else 1f)
                }

                NatuneNavigationBarStyle.DEFAULT, NatuneNavigationBarStyle.METROLIST -> {
                    if (useCompactPills) 0.88f else 1f
                }
            },
        containerColor = containerColor,
        raisedContainerColor =
            if (isNeutralCapsule) surfaceContainerHigh.copy(alpha = APPLE_PILL_CONTAINER_ALPHA) else surfaceContainerHigh,
        contentColor =
            when {
                tintFrostedBlur -> tintedContent
                pureBlack -> Color.White
                else -> onSurface
            },
        tintedContent = tintedContent,
        compact = useCompactPills,
        borderColor = if (isNeutralCapsule) outlineVariant else null,
    )
}
