/*
 * Natune KMP (2026)
 * Ported from Natune/ArchiveTune (© Rukamori, © vossgraves, GPL-3.0).
 * Multiplatform Liquid Glass material & surface helpers built on io.github.kyant0:backdrop.
 */

package com.metrolist.shared.ui.natune.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import com.metrolist.shared.settings.LiquidGlassTuningValues
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.settings.currentLiquidGlassTuning
import com.metrolist.shared.ui.theme.rememberReducedMotion
import com.metrolist.shared.ui.utils.supportsNativeBlur
import com.kyant.backdrop.backdrops.layerBackdrop as kyantLayerBackdrop

typealias PlatformBackdrop = Backdrop
typealias LiquidGlassTuning = LiquidGlassTuningValues

val LocalLiquidGlassTuning = compositionLocalOf { LiquidGlassTuning.STOCK }
val LocalLiquidGlassBackdrop = compositionLocalOf<Backdrop?> { null }

@Composable
fun rememberBackdrop(color: Color): PlatformBackdrop = rememberThrottledBackdrop(color)

fun Modifier.layerBackdrop(backdrop: PlatformBackdrop): Modifier =
    when (backdrop) {
        is ThrottledLayerBackdrop -> throttledLayerBackdrop(backdrop)
        is LayerBackdrop -> kyantLayerBackdrop(backdrop)
        else -> this
    }

enum class LiquidGlassRole {
    Surface,
    NavigationBar,
    SelectionLens,
    Card,
    ActionMenu,
}

internal fun liquidGlassAllowed(
    masterEnabled: Boolean,
    platformBlurAllowed: Boolean,
    sourceAvailable: Boolean,
    visible: Boolean,
): Boolean = masterEnabled && platformBlurAllowed && sourceAvailable && visible

internal fun liquidGlassRefractionHeight(
    requestedPx: Float,
    minDimensionPx: Float,
): Float = minOf(requestedPx.coerceAtLeast(0f), minDimensionPx.coerceAtLeast(0f) / 2f)

@Composable
fun rememberLiquidGlassEnabled(): Boolean = Settings.shared.natuneLiquidGlassEnabled && supportsNativeBlur()

@Composable
fun liquidGlassEligible(
    source: Backdrop?,
    visible: Boolean = true,
): Boolean =
    liquidGlassAllowed(
        masterEnabled = rememberLiquidGlassEnabled(),
        platformBlurAllowed = supportsNativeBlur(),
        sourceAvailable = source != null,
        visible = visible,
    )

@Composable
fun glassAwareSurface(): Color = if (rememberLiquidGlassEnabled()) Color.Transparent else MaterialTheme.colorScheme.surface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun glassAwareLargeTopAppBarColors(): TopAppBarColors =
    TopAppBarDefaults.largeTopAppBarColors(
        containerColor = glassAwareSurface(),
        scrolledContainerColor = Color.Transparent,
    )

@Composable
fun glassAwareCardColor(): Color =
    when {
        !rememberLiquidGlassEnabled() -> MaterialTheme.colorScheme.surfaceContainerHigh
        MaterialTheme.colorScheme.surface.luminance() < 0.5f -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
        else -> Color.White.copy(alpha = 0.65f)
    }

@Composable
fun Modifier.glassAwareCardBorder(shape: Shape): Modifier =
    if (!rememberLiquidGlassEnabled()) {
        this
    } else {
        val base = MaterialTheme.colorScheme.primary
        border(
            width = 1.dp,
            brush =
                Brush.verticalGradient(
                    0f to base.copy(alpha = 0.20f),
                    1f to base.copy(alpha = 0.04f),
                ),
            shape = shape,
        )
    }

@Composable
fun Modifier.liquidGlassMaterial(
    backdrop: Backdrop?,
    shape: Shape = CircleShape,
    role: LiquidGlassRole = LiquidGlassRole.Surface,
    interactive: Boolean = false,
    baseColor: Color = Color.Unspecified,
    fallbackColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    progress: () -> Float = { 1f },
    highlight: (() -> Highlight)? = null,
    layerBlock: (GraphicsLayerScope.() -> Unit)? = null,
    onDrawSurface: (DrawScope.() -> Unit)? = null,
): Modifier {
    if (!liquidGlassEligible(backdrop)) return background(fallbackColor, shape)
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val specular = rememberSukisuSpecularHighlight(if (role == LiquidGlassRole.SelectionLens) 90f else -45f)
    val motion = !rememberReducedMotion()
    val scope = rememberCoroutineScope()
    val spotlight = if (interactive && motion) remember(scope) { SukisuInteractiveHighlight(scope) } else null
    DisposableEffect(spotlight) { onDispose { spotlight?.cancel() } }
    val tuning = Settings.shared.currentLiquidGlassTuning()
    val surfaceTintAlpha = if (tuning.adaptiveLuminance) 0.28f else 0.12f
    val tint =
        when (role) {
            LiquidGlassRole.ActionMenu -> Color.Black.copy(alpha = 0.30f)
            LiquidGlassRole.Card -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f)
            LiquidGlassRole.NavigationBar -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.4f)
            LiquidGlassRole.SelectionLens -> (if (dark) Color.White else Color.Black).copy(alpha = 0.1f)
            LiquidGlassRole.Surface -> (if (dark) Color.Black else Color.White).copy(alpha = surfaceTintAlpha)
        }.let { it.copy(alpha = (it.alpha * tuning.tintFactor).coerceIn(0f, 1f)) }

    val activeBackdrop = backdrop ?: return background(fallbackColor, shape)
    val material =
        remember(
            activeBackdrop,
            shape,
            role,
            baseColor,
            tint,
            dark,
            motion,
            specular,
            progress,
            highlight,
            layerBlock,
            onDrawSurface,
            tuning,
        ) {
            Modifier.drawBackdrop(
                backdrop = activeBackdrop,
                shape = { shape },
                effects = {
                    val p = if (motion) progress().coerceIn(0f, 1f) else 0f
                    if (role != LiquidGlassRole.SelectionLens) {
                        padding = maxOf(padding, 40.dp.toPx())
                        if (tuning.backdropVibrancy) vibrancy()
                        blur((if (role == LiquidGlassRole.ActionMenu) 20.dp.toPx() else 4.dp.toPx()) * tuning.blurFactor)
                    }
                    val height =
                        when (role) {
                            LiquidGlassRole.SelectionLens -> 10.dp.toPx() * p
                            LiquidGlassRole.Card -> 2.dp.toPx()
                            LiquidGlassRole.ActionMenu -> 16.dp.toPx()
                            else -> 24.dp.toPx()
                        } * tuning.refractionHeightFactor
                    lens(
                        refractionHeight = liquidGlassRefractionHeight(height, size.minDimension),
                        refractionAmount =
                            when (role) {
                                LiquidGlassRole.SelectionLens -> 14.dp.toPx() * p
                                LiquidGlassRole.Card -> 2.dp.toPx()
                                LiquidGlassRole.ActionMenu -> 40.dp.toPx()
                                else -> size.minDimension / 4f
                            } * tuning.refractionAmountFactor,
                        depthEffect = role == LiquidGlassRole.SelectionLens && tuning.depth3D,
                        chromaticAberration = role == LiquidGlassRole.SelectionLens && tuning.chromaticAberration,
                    )
                },
                highlight = {
                    if (motion) {
                        highlight?.invoke() ?: specular.value.copy(alpha = 0.75f)
                    } else {
                        specular.value.copy(alpha = 0.75f)
                    }
                },
                shadow = {
                    val shadowAlpha = (if (dark) 0.2f else 0.1f) * tuning.shadowFactor
                    if (role == LiquidGlassRole.NavigationBar && shadowAlpha > 0f) {
                        Shadow(radius = 10.dp, color = Color.Black, alpha = shadowAlpha.coerceAtMost(1f))
                    } else {
                        null
                    }
                },
                layerBlock = { if (motion) layerBlock?.invoke(this) },
                onDrawBehind = if (baseColor != Color.Unspecified) ({ drawRect(baseColor) }) else null,
                onDrawSurface = { if (onDrawSurface != null) onDrawSurface.invoke(this) else drawRect(tint) },
            )
        }
    return then(material).then(spotlight?.let { it.modifier.then(it.gestureModifier) } ?: Modifier)
}

@Composable
fun Modifier.liquidGlass(
    backdrop: PlatformBackdrop,
    shape: Shape = CircleShape,
    interactive: Boolean = true,
    baseColor: Color = Color.Unspecified,
): Modifier =
    liquidGlassMaterial(
        backdrop = backdrop,
        shape = shape,
        interactive = interactive,
        baseColor = baseColor,
    )

@Composable
fun LiquidGlassContainer(
    backdrop: PlatformBackdrop,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    interactive: Boolean = false,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.liquidGlass(backdrop, shape, interactive),
        contentAlignment = contentAlignment,
        content = content,
    )
}

@Composable
fun LiquidGlassActionPill(
    backdrop: PlatformBackdrop,
    modifier: Modifier = Modifier,
    interactive: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier =
            modifier
                .height(48.dp)
                .liquidGlass(
                    backdrop = backdrop,
                    shape = RoundedCornerShape(24.dp),
                    interactive = interactive,
                ),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
fun LiquidGlassIconButton(
    backdrop: PlatformBackdrop,
    painter: Painter,
    modifier: Modifier = Modifier.size(48.dp),
    shape: Shape = CircleShape,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    contentDescription: String? = null,
    interactive: Boolean = false,
    onClick: () -> Unit,
) {
    LiquidGlassContainer(
        backdrop = backdrop,
        modifier = modifier,
        shape = shape,
        interactive = interactive,
    ) {
        IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
            Icon(painter = painter, contentDescription = contentDescription, tint = tint)
        }
    }
}

@Composable
fun LiquidGlassIconButton(
    backdrop: PlatformBackdrop,
    imageVector: ImageVector,
    modifier: Modifier = Modifier.size(48.dp),
    shape: Shape = CircleShape,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    contentDescription: String? = null,
    interactive: Boolean = false,
    onClick: () -> Unit,
) {
    LiquidGlassContainer(
        backdrop = backdrop,
        modifier = modifier,
        shape = shape,
        interactive = interactive,
    ) {
        IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
            Icon(imageVector = imageVector, contentDescription = contentDescription, tint = tint)
        }
    }
}
