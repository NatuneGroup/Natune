/*
 * Natune (2026)
 * Natune's glass settings cards, ported from its SettingsComponents, Preference and YumaModifiers.
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Indication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.ui.components.focusOutline
import com.metrolist.shared.ui.components.singleLineMarquee
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.natune.kit.scaleAwareSpring
import com.metrolist.shared.ui.theme.rememberReducedMotion
import com.metrolist.shared.ui.utils.segmentedGroupShape
import kotlin.math.absoluteValue

internal val NatuneRowGap = 1.5.dp
internal val NatuneRowMinHeight = 72.dp
internal val NatuneRowIconSize = 25.dp
internal val NatuneRowIconSpacing = 16.dp
internal val NatuneRowPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)

private const val PRESSED_SCALE = 0.96f

internal val ColorScheme.natuneGlassColor: Color
    get() = if (isDark) onSurface.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.65f)

@Composable
internal fun natuneCardColor(
    interactionSource: InteractionSource,
    selected: Boolean = false,
): Color {
    val pressed by interactionSource.collectIsPressedAsState()
    val colors = MaterialTheme.colorScheme
    val color by animateColorAsState(
        targetValue =
            when {
                pressed -> colors.surfaceContainerHighest
                selected -> colors.secondaryContainer
                else -> colors.natuneGlassColor
            },
        animationSpec = if (rememberReducedMotion()) snap() else tween(120),
        label = "settingsCard",
    )
    return color
}

internal fun natuneRowShape(
    first: Boolean,
    last: Boolean,
): Shape = connectedShape(first, last, outer = 22.dp, inner = 5.dp)

/**
 * The glass behind one row. Only a group's outer edges get the bright top and faint bottom stroke,
 * so a stack of rows reads as one pane lit from above.
 */
internal fun Modifier.natuneGlass(
    first: Boolean,
    last: Boolean,
    colors: ColorScheme,
    container: Color = colors.natuneGlassColor,
    shape: Shape = natuneRowShape(first, last),
): Modifier {
    val stroke =
        Brush.verticalGradient(
            listOf(
                colors.primary.copy(alpha = if (first) 0.20f else 0.08f),
                colors.primary.copy(alpha = if (last) 0.04f else 0.08f),
            ),
        )
    return clip(shape).background(container).border(0.5.dp, stroke, shape)
}

/** Natune's press spring. Apply it before [natuneGlass], or the card stays still while its content shrinks. */
@Composable
internal fun Modifier.natunePressScale(interactionSource: InteractionSource): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = rememberReducedMotion()
    val motionScale = rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
    val scale =
        animateFloatAsState(
            targetValue = if (pressed && !reducedMotion) PRESSED_SCALE else 1f,
            animationSpec = scaleAwareSpring(motionScale, dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
            label = "natunePressScale",
        )
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/** The press spring is the feedback; with reduced motion there is none, so the ripple takes over. */
@Composable
internal fun natuneRowIndication(): Indication? = if (rememberReducedMotion()) ripple() else null

/** Natune varies the icon shape down a group. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun natuneRowIconShape(index: Int): Shape =
    when (index % 4) {
        0 -> MaterialShapes.Ghostish.toShape()
        1 -> MaterialShapes.Clover4Leaf.toShape()
        2 -> MaterialShapes.Cookie9Sided.toShape()
        else -> MaterialShapes.Pill.toShape()
    }

@Composable
internal fun NatuneRowIcon(
    shape: Shape,
    modifier: Modifier = Modifier,
    content: @Composable (tint: Color) -> Unit,
) {
    Box(
        modifier = modifier.size(46.dp).clip(shape).background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center,
    ) {
        content(MaterialTheme.colorScheme.onPrimary)
    }
}

/** One page on the settings home. In the wide layout's page list, [selected] marks the page shown beside it. */
@Composable
internal fun NatuneSettingsPageRow(
    title: String,
    subtitle: String?,
    icon: ImageVector,
    customIcon: (@Composable (Color) -> Unit)?,
    first: Boolean,
    last: Boolean,
    onClick: () -> Unit,
    selected: Boolean? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = rememberReducedMotion()
    val shape = segmentedGroupShape(first, last, pressed && !reduceMotion)
    val colors = MaterialTheme.colorScheme
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .natunePressScale(interactionSource)
                .natuneGlass(first, last, colors, natuneCardColor(interactionSource, selected == true), shape)
                .focusOutline(shape)
                .then(
                    if (selected == null) {
                        Modifier.clickable(interactionSource = interactionSource, indication = natuneRowIndication(), onClick = onClick)
                    } else {
                        Modifier.selectable(
                            selected = selected,
                            interactionSource = interactionSource,
                            indication = natuneRowIndication(),
                            role = Role.Tab,
                            onClick = onClick,
                        )
                    },
                ).heightIn(min = NatuneRowMinHeight)
                .padding(NatuneRowPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NatuneRowIcon(natuneRowIconShape(title.hashCode().absoluteValue)) { tint ->
            if (customIcon != null) {
                customIcon(tint)
            } else {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(NatuneRowIconSize))
            }
        }
        Spacer(Modifier.width(NatuneRowIconSpacing))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.singleLineMarquee(),
                )
            }
        }
        Spacer(Modifier.width(4.dp))
        Icon(
            imageVector = MetrolistIcons.Outlined.ChevronRight,
            contentDescription = null,
            tint = colors.onSurfaceVariant.copy(alpha = 0.3f),
            modifier = Modifier.size(18.dp),
        )
    }
}

/** YumaPlayer's label above a group of rows. */
@Composable
internal fun NatuneSettingsSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    val style = MaterialTheme.typography.labelSmall
    Text(
        text = text.uppercase(),
        style = style,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = style.letterSpacing * 1.2f,
        modifier = modifier.padding(horizontal = 20.dp, vertical = 6.dp).semantics { heading() },
    )
}
