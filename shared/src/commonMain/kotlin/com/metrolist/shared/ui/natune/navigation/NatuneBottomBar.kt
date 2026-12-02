/*
 * Natune (2026)
 * How Natune's shell (MainActivity) hosts its bottom bar: placement, hide while scrolling and the compact row.
 * ArchiveTune (2026) | © Rukamori — github.com/rukamori | Portions © vossgraves — github.com/vossgraves
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.navigation

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.offset
import com.metrolist.shared.settings.NatuneNavigationBarCompactBehavior
import com.metrolist.shared.settings.NatuneNavigationBarStyle
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.settings.navigationBarCompactBehavior
import com.metrolist.shared.ui.natune.glass.LocalLiquidGlassBackdrop
import com.metrolist.shared.ui.navigation.AdaptiveNavigationItem
import com.metrolist.shared.ui.theme.rememberReducedMotion
import kotlin.math.round

/** The bottom bar the mini player sits with. Null without a Natune bar. */
val LocalCompactBottomBar = compositionLocalOf<NatuneBottomBarState?> { null }

/**
 * Where Natune's bottom bar is and how much room it needs. The bar is drawn over the page, so the shell takes the mini
 * player's position and the page padding from here rather than from the size of the page.
 */
@Stable
class NatuneBottomBarState internal constructor(
    val style: NatuneNavigationBarStyle,
    val barHeight: Dp,
    private val systemInset: Dp,
    private val tabsVisible: Boolean,
    val compact: Boolean,
    private val hiddenByScroll: Boolean,
    val hasEndButton: Boolean,
    val compactFraction: State<Float>,
    internal val endReserve: State<Dp>,
    private val quantizedFraction: State<Float>,
    val scrollModifier: Modifier,
    internal val reducedMotion: Boolean,
) {
    val barVisible: Boolean get() = tabsVisible && !compact && !hiddenByScroll

    internal val bottomInset: Dp get() = systemInset + style.pillBottomInset

    internal val slideDistance: Dp get() = bottomInset + barHeight

    /** The inset under the mini player, before [playerSpacing]. In the compact row it is centred on the bar's line. */
    fun playerInset(
        playerHeight: Dp,
        playerSpacing: Dp,
    ): Dp =
        when {
            barVisible -> slideDistance
            compact && tabsVisible -> (bottomInset + (barHeight - playerHeight) / 2).coerceAtLeast(0.dp) - playerSpacing
            else -> systemInset
        }

    /** The room a page leaves at the bottom. It follows the fold in steps, and stays put when the bar only slides away. */
    fun pageInset(
        playerHeight: Dp,
        playerSpacing: Dp,
        hasPlayer: Boolean,
    ): Dp =
        when {
            !tabsVisible -> {
                val player = if (hasPlayer) playerHeight + playerSpacing else 0.dp
                // The compact buttons stay on the player's line when no song is loaded, so keep the page clear of them.
                val controls = if (compact) compactCentre(playerHeight, playerSpacing) - systemInset + CompactControlSize / 2 else 0.dp
                systemInset + maxOf(player, controls)
            }

            !hasPlayer -> {
                slideDistance
            }

            else -> {
                lerp(
                    slideDistance + playerSpacing + playerHeight,
                    bottomInset + (barHeight + playerHeight) / 2,
                    quantizedFraction.value,
                )
            }
        }

    /** The centre line the compact buttons share with the mini player, measured up from the bottom edge. */
    internal fun compactCentre(
        playerHeight: Dp,
        playerSpacing: Dp,
    ): Dp = if (tabsVisible) bottomInset + barHeight / 2 else systemInset + playerSpacing + playerHeight / 2
}

/**
 * Natune's bottom bar for a screen, or null when [enabled] is false or Metrolist's own bars are selected.
 * [compactAllowed] is false on pages that never show the compact row, such as settings. [hasEndButton] is whether the
 * row has a button on the right.
 */
@Composable
fun rememberNatuneBottomBarState(
    enabled: Boolean,
    tabsVisible: Boolean,
    compactAllowed: Boolean,
    hasEndButton: Boolean,
    pageKey: Any?,
): NatuneBottomBarState? {
    val settings = Settings.shared
    val style = settings.natuneNavigationBarStyle
    if (!enabled || style == NatuneNavigationBarStyle.METROLIST) return null

    val behavior = settings.navigationBarCompactBehavior()
    val hidesOnScroll =
        settings.natuneNavigationBarHideOnScroll && behavior == NatuneNavigationBarCompactBehavior.ALWAYS_EXPANDED
    var scrolledDown by remember { mutableStateOf(false) }
    // Every page starts expanded.
    LaunchedEffect(pageKey) { scrolledDown = false }

    val compact =
        compactAllowed &&
            when (behavior) {
                NatuneNavigationBarCompactBehavior.ALWAYS_COMPACT -> true
                NatuneNavigationBarCompactBehavior.ADAPTIVE -> scrolledDown
                NatuneNavigationBarCompactBehavior.ALWAYS_EXPANDED -> false
            }
    val scrollDrivesBar =
        behavior == NatuneNavigationBarCompactBehavior.ADAPTIVE || (hidesOnScroll && tabsVisible)
    val reducedMotion = rememberReducedMotion()
    val compactFraction =
        animateFloatAsState(
            targetValue = if (compact) 1f else 0f,
            animationSpec =
                if (reducedMotion) {
                    snap()
                } else {
                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                },
            label = "bottomUiCompactFraction",
        )
    // Pages read their padding from this, so a fold re-lays them out a handful of times instead of on every frame.
    val quantizedFraction = remember(compactFraction) { derivedStateOf { round(compactFraction.value * 20f) / 20f } }

    val endReserve =
        animateDpAsState(
            targetValue = if (hasEndButton) CompactControlSize + CompactControlGap else 0.dp,
            label = "miniPlayerEndReserve",
        )

    val threshold = with(LocalDensity.current) { NavigationBarHideScrollThreshold.toPx() }
    val scrollConnection =
        remember(threshold) {
            object : NestedScrollConnection {
                private var travelled = 0f

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    if (source != NestedScrollSource.UserInput || consumed.y == 0f) return Offset.Zero
                    if (travelled != 0f && (travelled < 0f) != (consumed.y < 0f)) travelled = 0f
                    travelled += consumed.y
                    if (travelled <= -threshold) {
                        scrolledDown = true
                        travelled = 0f
                    } else if (travelled >= threshold) {
                        scrolledDown = false
                        travelled = 0f
                    }
                    return Offset.Zero
                }
            }
        }
    val barHeight =
        if (style == NatuneNavigationBarStyle.SUKISU) {
            SukisuNavigationBarHeight
        } else {
            NavigationBarHeight * settings.natuneNavigationBarHeight
        }
    val systemInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val hiddenByScroll = hidesOnScroll && scrolledDown

    return remember(
        style,
        barHeight,
        systemInset,
        tabsVisible,
        compact,
        hiddenByScroll,
        hasEndButton,
        compactFraction,
        endReserve,
        quantizedFraction,
        scrollDrivesBar,
        scrollConnection,
        reducedMotion,
    ) {
        NatuneBottomBarState(
            style = style,
            barHeight = barHeight,
            systemInset = systemInset,
            tabsVisible = tabsVisible,
            compact = compact,
            hiddenByScroll = hiddenByScroll,
            hasEndButton = hasEndButton,
            compactFraction = compactFraction,
            endReserve = endReserve,
            quantizedFraction = quantizedFraction,
            scrollModifier = if (scrollDrivesBar) Modifier.nestedScroll(scrollConnection) else Modifier,
            reducedMotion = reducedMotion,
        )
    }
}

/**
 * Narrows the mini player as the bar folds, so it fits between the round buttons. [inset] is the player's own side
 * margin. The insets are read while laying out, so folding does not recompose the player.
 */
fun Modifier.compactMiniPlayerInset(
    state: NatuneBottomBarState?,
    inset: Dp,
): Modifier =
    if (state == null) {
        this
    } else {
        layout { measurable, constraints ->
            val fraction = state.compactFraction.value.coerceIn(0f, 1f)
            val side = state.style.pillHorizontalInset - inset
            val start = lerp(0.dp, side + CompactControlSize + CompactControlGap, fraction).roundToPx()
            val end = lerp(0.dp, side + state.endReserve.value, fraction).roundToPx()
            val placeable = measurable.measure(constraints.offset(horizontal = -(start + end)))
            layout(constraints.constrainWidth(placeable.width + start + end), placeable.height) {
                placeable.placeRelative(start, 0)
            }
        }
    }

/** The bar for the current style, sliding away as [NatuneBottomBarState] hides or folds it. */
@Composable
internal fun <T> BoxScope.NatuneBottomBar(
    state: NatuneBottomBarState,
    items: List<AdaptiveNavigationItem<T>>,
    selectedKey: T?,
    onSelect: (T) -> Unit,
    itemModifier: @Composable (T) -> Modifier,
) {
    val visibleHeight by animateDpAsState(
        targetValue = if (state.barVisible) state.barHeight else 0.dp,
        animationSpec = if (state.reducedMotion) snap() else NavigationBarAnimationSpec,
        label = "bottomNavigationBarHeight",
    )
    val onScreen by remember(state) { derivedStateOf { visibleHeight > 0.dp && state.compactFraction.value < 1f } }
    if (!onScreen) return

    val barModifier =
        Modifier
            .align(Alignment.BottomCenter)
            .padding(horizontal = state.style.pillHorizontalInset)
            .padding(bottom = state.bottomInset)
            .height(state.barHeight)
    Box(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .height(state.slideDistance)
            .graphicsLayer {
                val shown = visibleHeight.coerceIn(0.dp, state.barHeight) / state.barHeight
                translationY = state.slideDistance.toPx() * (1f - shown)
                alpha = 1f - state.compactFraction.value * 0.9f
            },
    ) {
        if (state.style == NatuneNavigationBarStyle.SUKISU) {
            SukisuNavigationBar(
                items = items,
                selected = { it == selectedKey },
                onSelect = onSelect,
                itemModifier = itemModifier,
                // "Stock colours" draws the bar without glass.
                backdrop = LocalLiquidGlassBackdrop.current.takeIf { !Settings.shared.natuneCompactControlsStockColor },
                hideLabels = Settings.shared.natuneHideNavigationBarLabels,
                modifier = barModifier,
            )
        } else {
            FloatingNavigationToolbar(
                items = items,
                pureBlack = MaterialTheme.colorScheme.background == Color.Black,
                style = state.style,
                isSelected = { it == selectedKey },
                onItemClick = onSelect,
                itemModifier = itemModifier,
                modifier = barModifier,
            )
        }
    }
}

/** The compact row's round buttons: [start] on the left, and [end] on the right when the page has one. */
@Composable
internal fun <T> BoxScope.NatuneCompactControls(
    state: NatuneBottomBarState,
    start: AdaptiveNavigationItem<T>?,
    end: AdaptiveNavigationItem<T>?,
    onSelect: (T) -> Unit,
    playerHeight: Dp,
    playerSpacing: Dp,
) {
    val rowBottom by animateDpAsState(
        targetValue = state.compactCentre(playerHeight, playerSpacing) - CompactControlSize / 2,
        animationSpec =
            if (state.reducedMotion) {
                snap()
            } else {
                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
            },
        label = "compactRowBottom",
    )
    val visible by remember(state) { derivedStateOf { state.compactFraction.value > 0.01f } }
    if (!visible || !state.compact) return

    val settings = Settings.shared
    // The buttons stand in for the bar, so they are only glass when the bar would be.
    val backdrop =
        LocalLiquidGlassBackdrop.current.takeIf {
            (settings.natuneLiquidGlassNavBarEnabled || state.style == NatuneNavigationBarStyle.SUKISU) &&
                !settings.natuneCompactControlsStockColor
        }
    val glow = if (backdrop != null) settings.navigationBarGlowStrength() else 0f
    Box(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .offset { IntOffset(0, -rowBottom.roundToPx()) }
            .padding(horizontal = state.style.pillHorizontalInset)
            .height(CompactControlSize)
            .graphicsLayer {
                val fraction = state.compactFraction.value
                alpha = fraction
                translationY = (1f - fraction) * (CompactControlSize + 8.dp).toPx()
            },
    ) {
        if (start != null) {
            CompactControlCircle(
                painter = start.natunePainter(selected = true),
                contentDescription = start.label,
                onClick = { onSelect(start.key) },
                backdrop = backdrop,
                glowStrength = glow,
                modifier = Modifier.align(Alignment.CenterStart),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        if (end != null) {
            CompactControlCircle(
                painter = end.natunePainter(selected = false),
                contentDescription = end.label,
                onClick = { onSelect(end.key) },
                backdrop = backdrop,
                glowStrength = glow,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
    }
}
