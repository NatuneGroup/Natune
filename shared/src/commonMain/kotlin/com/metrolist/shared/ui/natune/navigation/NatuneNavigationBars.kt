/*
 * Natune KMP (2026)
 * Ported from Natune/ArchiveTune (© Rukamori, © vossgraves, GPL-3.0) and SukiSU-Ultra (Apache-2.0).
 * All 5 Natune bottom navigation bar styles: DEFAULT, FLOATING, YUMA_PLAYER, APPLE_MUSIC, SUKISU.
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.shared.ui.natune.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.metrolist.shared.settings.NatuneNavigationBarStyle
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.focusOutline
import com.metrolist.shared.ui.natune.glass.LiquidGlassRole
import com.metrolist.shared.ui.natune.glass.LocalLiquidGlassBackdrop
import com.metrolist.shared.ui.natune.glass.liquidGlassEligible
import com.metrolist.shared.ui.natune.glass.liquidGlassMaterial
import com.metrolist.shared.ui.natune.theme.NatuneAppleMusicAccent
import com.metrolist.shared.ui.navigation.AdaptiveNavigationItem
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Unified floating/capsule navigation host implementing Natune's FLOATING, YUMA_PLAYER,
 * APPLE_MUSIC, and SUKISU Liquid Glass bottom bars across Android, Desktop, and iOS.
 */
@Composable
fun <T> NatuneFloatingNavigationBar(
    style: NatuneNavigationBarStyle,
    items: List<AdaptiveNavigationItem<T>>,
    selectedKey: T?,
    onSelect: (T) -> Unit,
    navigationVisible: Boolean,
    separateKey: T?,
    itemModifier: @Composable (T) -> Modifier,
    onBarHeightChanged: (Dp) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val backdrop = LocalLiquidGlassBackdrop.current

    AnimatedVisibility(
        visible = navigationVisible,
        modifier = modifier,
        enter =
            expandVertically(
                animationSpec = spring(dampingRatio = 0.88f, stiffness = 620f),
                expandFrom = Alignment.Bottom,
            ),
        exit =
            shrinkVertically(
                animationSpec = spring(dampingRatio = 0.88f, stiffness = 620f),
                shrinkTowards = Alignment.Bottom,
            ),
    ) {
        val measureModifier =
            Modifier.onSizeChanged { size ->
                onBarHeightChanged(with(density) { size.height.toDp() })
            }
        when (style) {
            NatuneNavigationBarStyle.SUKISU -> {
                NatuneSukisuLiquidNavBar(
                    items = items,
                    selectedKey = selectedKey,
                    onSelect = onSelect,
                    backdrop = backdrop,
                    itemModifier = itemModifier,
                    modifier = measureModifier,
                )
            }

            NatuneNavigationBarStyle.APPLE_MUSIC -> {
                NatuneCapsuleNavBar(
                    items = items,
                    selectedKey = selectedKey,
                    onSelect = onSelect,
                    separateKey = separateKey,
                    backdrop = backdrop,
                    itemModifier = itemModifier,
                    activeTint = NatuneAppleMusicAccent,
                    capsuleTone = CapsuleTone.APPLE_MUSIC,
                    modifier = measureModifier,
                )
            }

            NatuneNavigationBarStyle.YUMA_PLAYER -> {
                NatuneCapsuleNavBar(
                    items = items,
                    selectedKey = selectedKey,
                    onSelect = onSelect,
                    separateKey = null,
                    backdrop = backdrop,
                    itemModifier = itemModifier,
                    activeTint = MaterialTheme.colorScheme.primary,
                    capsuleTone = CapsuleTone.YUMA,
                    modifier = measureModifier,
                )
            }

            NatuneNavigationBarStyle.FLOATING,
            NatuneNavigationBarStyle.DEFAULT,
            -> {
                NatuneCapsuleNavBar(
                    items = items,
                    selectedKey = selectedKey,
                    onSelect = onSelect,
                    separateKey = separateKey,
                    backdrop = backdrop,
                    itemModifier = itemModifier,
                    activeTint = MaterialTheme.colorScheme.primary,
                    capsuleTone = CapsuleTone.FLOATING,
                    modifier = measureModifier,
                )
            }
        }
    }
}

private enum class CapsuleTone {
    FLOATING,
    YUMA,
    APPLE_MUSIC,
}

@Composable
private fun <T> NatuneCapsuleNavBar(
    items: List<AdaptiveNavigationItem<T>>,
    selectedKey: T?,
    onSelect: (T) -> Unit,
    separateKey: T?,
    backdrop: Backdrop?,
    itemModifier: @Composable (T) -> Modifier,
    activeTint: Color,
    capsuleTone: CapsuleTone,
    modifier: Modifier = Modifier,
) {
    val settings = Settings.shared
    val barHeight = settings.natuneNavigationBarHeight.coerceIn(52f, 84f).dp
    val cornerRadius = settings.natuneNavigationBarCornerRadius.coerceIn(14f, 42f).dp
    val iconSize = settings.natuneNavigationBarIconSize.coerceIn(18f, 30f).dp
    val showLabels = settings.natuneNavigationBarShowLabels
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val glassActive = liquidGlassEligible(backdrop)

    val pillItems = if (separateKey != null) items.filter { it.key != separateKey } else items
    val separateItem = separateKey?.let { key -> items.firstOrNull { it.key == key } }

    val capsuleShape = RoundedCornerShape(cornerRadius)
    val fallbackContainer =
        when (capsuleTone) {
            CapsuleTone.YUMA -> {
                if (dark) Color(0xE61C1B1A) else Color(0xE6F7F5F2)
            }

            CapsuleTone.APPLE_MUSIC -> {
                if (dark) Color(0xE618181A) else Color(0xF0FAFAFC)
            }

            CapsuleTone.FLOATING -> {
                MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f)
            }
        }
    val borderBrush =
        Brush.verticalGradient(
            0f to (if (dark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.70f)),
            1f to (if (dark) Color.White.copy(alpha = 0.04f) else Color.Black.copy(alpha = 0.08f)),
        )

    Row(
        modifier =
            modifier
                .wrapContentWidth()
                .windowInsetsPadding(ShortNavigationBarDefaults.windowInsets)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .wrapContentWidth()
                    .height(barHeight)
                    .clip(capsuleShape)
                    .liquidGlassMaterial(
                        backdrop = backdrop,
                        shape = capsuleShape,
                        role = LiquidGlassRole.NavigationBar,
                        interactive = true,
                        fallbackColor = fallbackContainer,
                    ).border(1.dp, borderBrush, capsuleShape)
                    .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                pillItems.forEach { item ->
                    val selected = item.key == selectedKey
                    val pillColor by animateColorAsState(
                        targetValue =
                            when {
                                !selected -> Color.Transparent
                                capsuleTone == CapsuleTone.APPLE_MUSIC -> activeTint.copy(alpha = 0.16f)
                                glassActive -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
                                else -> MaterialTheme.colorScheme.secondaryContainer
                            },
                        label = "natuneNavPill",
                    )
                    val contentColor by animateColorAsState(
                        targetValue =
                            if (selected) {
                                if (capsuleTone == CapsuleTone.APPLE_MUSIC) activeTint else MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        label = "natuneNavContent",
                    )
                    val horizontalPad by animateDpAsState(
                        targetValue = if (selected) 16.dp else 12.dp,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 600f),
                        label = "natuneNavPad",
                    )
                    val interactionSource = remember { MutableInteractionSource() }
                    Box(
                        modifier =
                            itemModifier(item.key)
                                .height((barHeight - 14.dp).coerceAtLeast(38.dp))
                                .clip(CircleShape)
                                .background(pillColor)
                                .focusOutline(CircleShape)
                                .selectable(
                                    selected = selected,
                                    onClick = { onSelect(item.key) },
                                    role = Role.Tab,
                                    interactionSource = interactionSource,
                                    indication = ripple(bounded = true),
                                ).padding(horizontal = horizontalPad),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (capsuleTone == CapsuleTone.APPLE_MUSIC && showLabels) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Crossfade(targetState = selected, label = "appleNavIcon") { isSel ->
                                    Icon(
                                        imageVector = if (isSel) item.selectedIcon else item.icon,
                                        contentDescription = item.label,
                                        tint = contentColor,
                                        modifier = Modifier.size(iconSize),
                                    )
                                }
                                Text(
                                    text = item.label,
                                    fontSize = 10.sp,
                                    lineHeight = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = contentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Crossfade(targetState = selected, label = "capsuleNavIcon") { isSel ->
                                    Icon(
                                        imageVector = if (isSel) item.selectedIcon else item.icon,
                                        contentDescription = item.label,
                                        tint = contentColor,
                                        modifier = Modifier.size(iconSize),
                                    )
                                }
                                if (showLabels && (selected || capsuleTone == CapsuleTone.YUMA)) {
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = contentColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (separateItem != null) {
            val selected = separateItem.key == selectedKey
            val separateTint by animateColorAsState(
                targetValue =
                    if (selected) {
                        if (capsuleTone == CapsuleTone.APPLE_MUSIC) activeTint else MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                label = "separateNavTint",
            )
            Surface(
                modifier =
                    itemModifier(separateItem.key)
                        .size(barHeight)
                        .clip(CircleShape)
                        .liquidGlassMaterial(
                            backdrop = backdrop,
                            shape = CircleShape,
                            role = LiquidGlassRole.NavigationBar,
                            interactive = true,
                            fallbackColor = if (selected) MaterialTheme.colorScheme.secondaryContainer else fallbackContainer,
                        ).border(1.dp, borderBrush, CircleShape)
                        .selectable(
                            selected = selected,
                            onClick = { onSelect(separateItem.key) },
                            role = Role.Tab,
                        ),
                color = Color.Transparent,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (selected) separateItem.selectedIcon else separateItem.icon,
                        contentDescription = separateItem.label,
                        tint = separateTint,
                        modifier = Modifier.size(iconSize),
                    )
                }
            }
        }
    }
}

/**
 * SukiSU Liquid Glass navigation bar with a live refractive selection lens sliding over a
 * combined backdrop and spring rubber-band drag physics.
 */
@Composable
fun <T> NatuneSukisuLiquidNavBar(
    items: List<AdaptiveNavigationItem<T>>,
    selectedKey: T?,
    onSelect: (T) -> Unit,
    backdrop: Backdrop?,
    itemModifier: @Composable (T) -> Modifier,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val showLabels = Settings.shared.natuneNavigationBarShowLabels
    val selectedIndex = items.indexOfFirst { it.key == selectedKey }.coerceAtLeast(0)
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val tabsBackdrop = rememberLayerBackdrop()
    val combinedBackdrop = backdrop?.let { rememberCombinedBackdrop(it, tabsBackdrop) }
    val glassActive = liquidGlassEligible(backdrop)

    var totalWidthPx by remember { mutableFloatStateOf(0f) }
    val tabWidthPx by remember(items.size) {
        derivedStateOf { if (items.isEmpty()) 0f else totalWidthPx / items.size }
    }
    val pillFraction = remember { Animatable(selectedIndex.toFloat()) }
    LaunchedEffect(selectedIndex) {
        pillFraction.animateTo(
            targetValue = selectedIndex.toFloat(),
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        )
    }

    val barHeight = 64.dp
    val pillPadding = 4.dp
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    Box(
        modifier =
            modifier
                .windowInsetsPadding(ShortNavigationBarDefaults.windowInsets)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .height(barHeight)
                .clip(CircleShape)
                .liquidGlassMaterial(
                    backdrop = backdrop,
                    shape = CircleShape,
                    role = LiquidGlassRole.NavigationBar,
                    interactive = true,
                    fallbackColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
                ).border(
                    width = 1.dp,
                    brush =
                        Brush.verticalGradient(
                            0f to Color.White.copy(alpha = if (dark) 0.22f else 0.75f),
                            1f to Color.White.copy(alpha = if (dark) 0.05f else 0.15f),
                        ),
                    shape = CircleShape,
                ).pointerInput(items) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val targetIdx = pillFraction.value.roundToInt().coerceIn(0, items.lastIndex)
                            onSelect(items[targetIdx].key)
                            scope.launch {
                                pillFraction.animateTo(
                                    targetIdx.toFloat(),
                                    spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                                )
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                pillFraction.animateTo(
                                    selectedIndex.toFloat(),
                                    spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                                )
                            }
                        },
                    ) { change, dragAmount ->
                        change.consume()
                        if (tabWidthPx > 0f) {
                            val next = (pillFraction.value + dragAmount / tabWidthPx).coerceIn(-0.15f, items.lastIndex + 0.15f)
                            scope.launch { pillFraction.snapTo(next) }
                        }
                    }
                },
    ) {
        // Underlying tabs row captured into tabsBackdrop so the glass lens refracts them.
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(pillPadding)
                    .onGloballyPositioned { coords -> totalWidthPx = coords.size.width.toFloat() }
                    .then(if (glassActive) Modifier.layerBackdrop(tabsBackdrop) else Modifier),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, item ->
                val isSel = index == selectedIndex
                val contentColor by animateColorAsState(
                    targetValue = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "sukisuTabColor",
                )
                Column(
                    modifier =
                        itemModifier(item.key)
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .selectable(
                                selected = isSel,
                                onClick = { onSelect(item.key) },
                                role = Role.Tab,
                            ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = if (isSel) item.selectedIcon else item.icon,
                        contentDescription = item.label,
                        tint = contentColor,
                        modifier = Modifier.size(22.dp),
                    )
                    if (showLabels) {
                        Text(
                            text = item.label,
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Floating refractive selection lens riding above the active tab.
        if (tabWidthPx > 0f) {
            val pillWidthDp = with(density) { tabWidthPx.toDp() }
            val clampedX = pillFraction.value.coerceIn(0f, items.lastIndex.toFloat()) * tabWidthPx
            Box(
                modifier =
                    Modifier
                        .padding(pillPadding)
                        .offset { IntOffset(clampedX.roundToInt(), 0) }
                        .width(pillWidthDp)
                        .fillMaxHeight()
                        .graphicsLayer { alpha = 0.96f }
                        .clip(CircleShape)
                        .liquidGlassMaterial(
                            backdrop = combinedBackdrop,
                            shape = CircleShape,
                            role = LiquidGlassRole.SelectionLens,
                            interactive = false,
                            fallbackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        ),
            )
        }
    }
}
