/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * Bitchord player style — haptics, the hairline scrubber, the glyph buttons, the toggle pill and
 * the list plumbing, ported from BitChord (https://github.com/kushagrasinghx/BitChord):
 * ThinSlider.kt and the glyph and helper sections of NowPlayingScreen.kt.
 * Kotlin Multiplatform port for Natune.
 */

package com.metrolist.shared.ui.natune.player.bitchord

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.natune_player_fast_forward
import com.metrolist.shared.ui.haptics.HapticEvent
import com.metrolist.shared.ui.haptics.MetrolistHaptics
import com.metrolist.shared.ui.haptics.rememberMetrolistHaptics
import com.metrolist.shared.ui.natune.kit.LocalAnimationsDisabled
import com.metrolist.shared.ui.natune.kit.PlayerControlMotion
import com.metrolist.shared.ui.natune.kit.PlayerPlayPauseGlyph
import com.metrolist.shared.ui.natune.kit.natuneMotionEnabled
import com.metrolist.shared.ui.natune.kit.playerPressFeedback
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** The beats BitChord plays, routed through the app's haptics setting. */
enum class Haptic {
    Tick,
    Tap,
    Select,
    ToggleOn,
    ToggleOff,
    SkipNext,
    SkipPrevious,
    Resume,
    Pause,
    Expand,
}

class Haptics internal constructor(
    private val haptics: MetrolistHaptics,
) {
    fun play(haptic: Haptic) {
        haptics.perform(
            when (haptic) {
                Haptic.Tick -> HapticEvent.SEGMENT_TICK
                Haptic.Tap, Haptic.SkipNext, Haptic.SkipPrevious, Haptic.Resume, Haptic.Pause -> HapticEvent.PRESS
                Haptic.Select -> HapticEvent.CONFIRM
                Haptic.ToggleOn -> HapticEvent.TOGGLE_ON
                Haptic.ToggleOff -> HapticEvent.TOGGLE_OFF
                Haptic.Expand -> HapticEvent.DRAG_START
            },
        )
    }
}

@Composable
fun rememberHaptics(): Haptics {
    val haptics = rememberMetrolistHaptics()
    return remember(haptics) { Haptics(haptics) }
}

/**
 * Apple Music's scrubber: a hairline capsule with no thumb knob, which thickens under the finger
 * and settles back when it lifts. Drawn directly, since Material's slider always draws a thumb.
 */
@Composable
fun ThinSlider(
    /** Called from the draw scope, never read in composition, so a tick repaints rather than recomposes. */
    valueProvider: () -> Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onValueChangeFinished: (() -> Unit)? = null,
    idleHeight: Dp = 7.dp,
    activeHeight: Dp = 12.dp,
    activeColor: Color = Color.White.copy(alpha = 0.92f),
    inactiveColor: Color = Color.White.copy(alpha = 0.26f),
    onValueChangeStarted: () -> Unit = {},
    onValueChangeCancelled: (() -> Unit)? = onValueChangeFinished,
) {
    // The gesture block runs under a Unit-keyed pointerInput, so re-read the latest callbacks here.
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnValueChangeFinished by rememberUpdatedState(onValueChangeFinished)
    val currentOnStart by rememberUpdatedState(onValueChangeStarted)
    val currentOnCancel by rememberUpdatedState(onValueChangeCancelled)
    val animationsDisabled = LocalAnimationsDisabled.current
    var dragging by remember { mutableStateOf(false) }
    val height by animateDpAsState(
        targetValue = if (dragging) activeHeight else idleHeight,
        animationSpec =
            if (animationsDisabled) {
                snap()
            } else {
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
            },
        label = "sliderHeight",
    )

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                // Generous invisible touch target — the visible bar is only ~7dp.
                .height(activeHeight + 22.dp)
                .semantics {
                    progressBarRangeInfo = ProgressBarRangeInfo(valueProvider().coerceIn(0f, 1f), 0f..1f)
                    setProgress { value ->
                        currentOnStart()
                        currentOnValueChange(value.coerceIn(0f, 1f))
                        currentOnValueChangeFinished?.invoke()
                        true
                    }
                }
                // One gesture loop for both taps and drags, so taps land as seeks too.
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        currentOnStart()
                        dragging = true
                        var released = false
                        try {
                            currentOnValueChange((down.position.x / size.width).coerceIn(0f, 1f))
                            while (true) {
                                val event = awaitPointerEvent()
                                val pointer = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!pointer.pressed) {
                                    pointer.consume()
                                    released = true
                                    break
                                }
                                if (pointer.positionChanged()) {
                                    currentOnValueChange((pointer.position.x / size.width).coerceIn(0f, 1f))
                                    pointer.consume()
                                }
                            }
                        } finally {
                            dragging = false
                            if (released) currentOnValueChangeFinished?.invoke() else currentOnCancel?.invoke()
                        }
                    }
                },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(if (animationsDisabled) (if (dragging) activeHeight else idleHeight) else height),
        ) {
            val radius = CornerRadius(size.height / 2f)
            drawRoundRect(color = inactiveColor, cornerRadius = radius)
            val filled = size.width * valueProvider().coerceIn(0f, 1f)
            if (filled > 0f) {
                drawRoundRect(
                    color = activeColor,
                    size = Size(filled.coerceAtLeast(size.height).coerceAtMost(size.width), size.height),
                    cornerRadius = radius,
                )
            }
        }
    }
}

/**
 * Translucent circular button used for the track menu and the like control. [active] brightens
 * the disc rather than only the glyph: on a white-ish sleeve a white icon has no tint left to change.
 */
@Composable
internal fun CircleGlyph(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    active: Boolean = false,
    haptic: Haptic = Haptic.Tap,
    iconModifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    val discAlpha by animateFloatAsState(targetValue = if (active) 0.34f else 0.18f, label = "glyphDisc")
    Box(
        modifier =
            Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = discAlpha))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                    haptics.play(haptic)
                    onClick()
                },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(19.dp).then(iconModifier),
        )
    }
}

/** What a transport glyph draws: the morphing play/pause glyph, or a drawable mirrored for rewind. */
internal sealed interface TransportIcon {
    data class PlayPause(
        val playing: Boolean,
    ) : TransportIcon

    data class Glyph(
        val icon: DrawableResource,
        val mirrored: Boolean = false,
    ) : TransportIcon
}

internal val FastForwardGlyph = TransportIcon.Glyph(Res.drawable.natune_player_fast_forward)
internal val FastRewindGlyph = TransportIcon.Glyph(Res.drawable.natune_player_fast_forward, mirrored = true)

/**
 * Transport glyphs. The circular clip belongs on the touch target, never on the icon, which would
 * shave the corners off wide glyphs like fast-forward.
 */
@Composable
internal fun TransportGlyph(
    icon: TransportIcon,
    contentDescription: String,
    size: Dp,
    onClick: () -> Unit,
    enabled: Boolean = true,
    haptic: Haptic = Haptic.Tap,
    motion: PlayerControlMotion? = null,
) {
    val haptics = rememberHaptics()
    // Faded rather than hidden: the row keeps its shape at the ends of a queue.
    val alpha by animateFloatAsState(targetValue = if (enabled) 1f else 0.3f, label = "transportAlpha")
    Box(
        modifier =
            Modifier
                .size(size + 12.dp)
                .playerPressFeedback()
                .clip(CircleShape)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, enabled = enabled) {
                    haptics.play(haptic)
                    motion?.tap()
                    onClick()
                },
        contentAlignment = Alignment.Center,
    ) {
        when (icon) {
            is TransportIcon.PlayPause -> {
                PlayerPlayPauseGlyph(
                    icon.playing,
                    Color.White.copy(alpha = alpha),
                    Modifier.size(size).then(motion?.modifier ?: Modifier),
                    natuneMotionEnabled(),
                    contentDescription,
                )
            }

            is TransportIcon.Glyph -> {
                Icon(
                    painter = painterResource(icon.icon),
                    contentDescription = contentDescription,
                    tint = Color.White.copy(alpha = alpha),
                    modifier =
                        Modifier
                            .size(size)
                            .then(motion?.modifier ?: Modifier)
                            .graphicsLayer { if (icon.mirrored) scaleX = -1f },
                )
            }
        }
    }
}

/** The back glyph, in its own composable so its position read is scoped here. */
@Composable
internal fun BitChordPreviousGlyph(
    positionProvider: () -> Long,
    canSkipPrevious: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    motion: PlayerControlMotion? = null,
) {
    TransportGlyph(
        icon = FastRewindGlyph,
        contentDescription = contentDescription,
        size = 48.dp,
        onClick = onClick,
        motion = motion,
        // Lit whenever back has something to do: a track to step to, or enough elapsed to restart this one.
        enabled = canSkipPrevious || positionProvider() > BACK_RESTARTS_AFTER_MS,
        haptic = Haptic.SkipPrevious,
    )
}

/** Diameter of the glyphs flanking the capsule, which the row is sized around. */
internal val BOTTOM_GLYPH_DIAMETER = 48.dp

/** Height of the capsule, at Material's 48dp minimum touch target. */
private val BOTTOM_ACTION_HEIGHT = 48.dp

/** Width of one [PillSegment]; the capsule is a whole number of these. */
private val PILL_SEGMENT_WIDTH = 54.dp

private val PILL_ICON_SIZE = 24.dp

/** Outer width of an n-segment capsule, dividers included. */
internal fun pillWidth(segments: Int): Dp = PILL_SEGMENT_WIDTH * segments + 1.dp * (segments - 1)

@Composable
internal fun BottomGlyph(
    icon: DrawableResource,
    contentDescription: String,
    onClick: () -> Unit,
    highlighted: Boolean = false,
    haptic: Haptic = Haptic.Tap,
) {
    val haptics = rememberHaptics()
    Box(
        modifier =
            Modifier
                .size(BOTTOM_GLYPH_DIAMETER)
                .clip(CircleShape)
                .background(if (highlighted) Color.White.copy(alpha = 0.20f) else Color.Transparent)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                    haptics.play(haptic)
                    onClick()
                }.semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = Color.White.copy(alpha = if (highlighted) 1f else 0.75f),
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
internal fun Pill(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.height(BOTTOM_ACTION_HEIGHT).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
internal fun PillDivider() {
    Box(Modifier.width(1.dp).height(20.dp).background(Color.White.copy(alpha = 0.20f)))
}

/** One control inside a [Pill]; its highlight fills its share of the capsule edge to edge. */
@Composable
internal fun PillSegment(
    contentDescription: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    label: String? = null,
    highlighted: Boolean = false,
    haptic: Haptic = Haptic.Tap,
    iconModifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    Box(
        modifier =
            Modifier
                .width(PILL_SEGMENT_WIDTH)
                .height(BOTTOM_ACTION_HEIGHT)
                .background(if (highlighted) Color.White.copy(alpha = 0.14f) else Color.Transparent)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                    haptics.play(haptic)
                    onClick()
                }.semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        val tint = Color.White.copy(alpha = if (highlighted) 1f else 0.75f)
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(PILL_ICON_SIZE).then(iconModifier))
        } else if (label != null) {
            Text(text = label, color = tint, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = iconModifier)
        }
    }
}

/** A credit that links somewhere, when [browseId] is known. */
internal fun Modifier.opensPage(
    browseId: String?,
    onOpen: (String) -> Unit,
): Modifier = if (browseId == null) this else clip(RoundedCornerShape(6.dp)).clickable { onOpen(browseId) }

/**
 * Swallows whatever scroll the queue list itself didn't use, so the player's sheet does not read
 * the leftover as "drag me down" and slide the player away.
 */
internal fun keepScrollInList(listState: LazyListState) =
    object : NestedScrollConnection {
        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset = available

        override suspend fun onPreFling(available: Velocity): Velocity =
            if (available.y > 0f && !listState.canScrollBackward) available else Velocity.Zero

        override suspend fun onPostFling(
            consumed: Velocity,
            available: Velocity,
        ): Velocity = available
    }

/** Measures a child wider than its slot by [gutter] each side and places it back over that margin. */
internal fun Modifier.bleedHorizontally(gutter: Dp): Modifier =
    layout { measurable, constraints ->
        val extra = gutter.roundToPx() * 2
        val widened =
            if (constraints.hasBoundedWidth) {
                constraints.copy(minWidth = constraints.minWidth + extra, maxWidth = constraints.maxWidth + extra)
            } else {
                constraints
            }
        val placeable = measurable.measure(widened)
        val width = (placeable.width - extra).coerceAtLeast(0)
        layout(width, placeable.height) { placeable.place(-(placeable.width - width) / 2, 0) }
    }

/** Softens the list where it meets the header and the scrubber. */
internal fun Modifier.fadingEdges(): Modifier =
    this
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            val fade = 28.dp.toPx()
            drawRect(
                brush = Brush.verticalGradient(colors = listOf(Color.Transparent, Color.Black), startY = 0f, endY = fade),
                blendMode = BlendMode.DstIn,
            )
            drawRect(
                brush =
                    Brush.verticalGradient(
                        colors = listOf(Color.Black, Color.Transparent),
                        startY = size.height - fade,
                        endY = size.height,
                    ),
                blendMode = BlendMode.DstIn,
            )
        }
