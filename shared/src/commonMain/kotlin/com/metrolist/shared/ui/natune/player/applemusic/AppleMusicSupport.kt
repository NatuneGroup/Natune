/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * Apple Music player style — the chip, flat slider, volume row, seek bar, transport and bottom
 * buttons and marquee line, after vivizzz007/vivi-music's Player_V2 (GPL-3.0).
 * Kotlin Multiplatform port for Natune.
 */

package com.metrolist.shared.ui.natune.player.applemusic

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.maximum_volume
import com.metrolist.shared.generated.resources.minimum_volume
import com.metrolist.shared.generated.resources.muted
import com.metrolist.shared.generated.resources.natune_player_volume_min
import com.metrolist.shared.generated.resources.natune_player_volume_off
import com.metrolist.shared.generated.resources.natune_player_volume_up
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.natune.kit.LocalAnimationsDisabled
import com.metrolist.shared.ui.natune.kit.PlayerControlCrossfade
import com.metrolist.shared.ui.natune.kit.PlayerControlMotion
import com.metrolist.shared.ui.natune.kit.PlayerTransportIcon
import com.metrolist.shared.ui.natune.kit.playerPressFeedback
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val AppleMusicChipSize = 30.dp
private val AppleMusicSliderTouchHeight = 26.dp
private val AppleMusicSliderIdleTrackHeight = 6.dp
private val AppleMusicSliderPressedTrackHeight = 10.dp
private val AppleMusicVolumeIconSize = 18.dp
internal val AppleMusicBottomIconSize = 26.dp
internal val AppleMusicBottomButtonSize = 48.dp

/** A 30dp translucent disc holding an 18dp glyph: the star, more and close buttons. */
@Composable
internal fun AppleMusicChip(
    icon: DrawableResource,
    tint: Color,
    contentDescription: String?,
    onClick: () -> Unit,
    iconModifier: Modifier = Modifier,
    onPositioned: ((Rect) -> Unit)? = null,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(AppleMusicChipSize)
                .let { base -> if (onPositioned != null) base.onGloballyPositioned { onPositioned(it.boundsInRoot()) } else base }
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f))
                .clickable(onClick = onClick),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp).then(iconModifier),
        )
    }
}

/**
 * Apple Music's flat slider: no thumb, a track that swells while dragged. [directPresentation] draws
 * the live value straight through, for a value (the device volume) the drag itself drives.
 */
@Composable
internal fun AppleMusicFlatSlider(
    fraction: Float,
    onFractionChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onFractionChangeFinished: () -> Unit = {},
    enabled: Boolean = true,
    idleTrackHeight: Dp = AppleMusicSliderIdleTrackHeight,
    pressedTrackHeight: Dp = AppleMusicSliderPressedTrackHeight,
    trackColor: Color = Color.White.copy(alpha = 0.28f),
    fillColor: Color = Color.White,
    onFractionChangeStarted: () -> Unit = {},
    onFractionChangeCancelled: () -> Unit = onFractionChangeFinished,
    directPresentation: Boolean = false,
) {
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(fraction) }
    val seekGrowEnabled = Settings.shared.natuneAppleMusicSeekGrow
    val animationsDisabled = LocalAnimationsDisabled.current
    val currentOnStart by rememberUpdatedState(onFractionChangeStarted)
    val currentOnCancel by rememberUpdatedState(onFractionChangeCancelled)
    val currentOnFractionChange by rememberUpdatedState(onFractionChange)
    val currentOnFractionChangeFinished by rememberUpdatedState(onFractionChangeFinished)
    DisposableEffect(enabled) {
        onDispose {
            if (dragging) {
                dragging = false
                currentOnCancel()
            }
        }
    }
    val target = (if (dragging && !directPresentation) dragFraction else fraction).coerceIn(0f, 1f)
    val targetHeight = if (dragging && seekGrowEnabled) pressedTrackHeight else idleTrackHeight
    val targetFillAlpha = if (dragging && seekGrowEnabled) 1f else 0.85f
    val animatedFraction by animateFloatAsState(
        targetValue = target,
        animationSpec = if (dragging || directPresentation || animationsDisabled) snap() else spring(stiffness = Spring.StiffnessMediumLow),
        label = "appleMusicSliderFraction",
    )
    val trackHeight by animateDpAsState(
        targetValue = targetHeight,
        animationSpec =
            if (animationsDisabled) {
                snap()
            } else {
                spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMedium,
                )
            },
        label = "appleMusicSliderTrackHeight",
    )
    val fillAlpha by animateFloatAsState(
        targetValue = targetFillAlpha,
        animationSpec = if (animationsDisabled) snap() else spring(),
        label = "appleMusicSliderFillAlpha",
    )
    Box(
        modifier =
            modifier
                .height(AppleMusicSliderTouchHeight)
                .semantics {
                    progressBarRangeInfo = ProgressBarRangeInfo(target, 0f..1f)
                    if (enabled) {
                        setProgress { value ->
                            currentOnStart()
                            currentOnFractionChange(value.coerceIn(0f, 1f))
                            currentOnFractionChangeFinished()
                            true
                        }
                    }
                }.pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        currentOnStart()
                        currentOnFractionChange((offset.x / size.width).coerceIn(0f, 1f))
                        currentOnFractionChangeFinished()
                    }
                }.pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            currentOnStart()
                            dragging = true
                            dragFraction = (offset.x / size.width).coerceIn(0f, 1f)
                            currentOnFractionChange(dragFraction)
                        },
                        onDragEnd = {
                            dragging = false
                            currentOnFractionChangeFinished()
                        },
                        onDragCancel = {
                            dragging = false
                            currentOnCancel()
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            dragFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                            currentOnFractionChange(dragFraction)
                        },
                    )
                }.drawBehind {
                    val height = (if (animationsDisabled) targetHeight else trackHeight).toPx()
                    val top = (size.height - height) / 2f
                    val radius = CornerRadius(height / 2f)
                    drawRoundRect(color = trackColor, topLeft = Offset(0f, top), size = Size(size.width, height), cornerRadius = radius)
                    val shown = if (dragging || directPresentation || animationsDisabled) target else animatedFraction
                    drawRoundRect(
                        color = fillColor.copy(alpha = fillColor.alpha * if (animationsDisabled) targetFillAlpha else fillAlpha),
                        topLeft = Offset(0f, top),
                        size = Size(size.width * shown, height),
                        cornerRadius = radius,
                    )
                },
    )
}

/** The volume capsule flanked by the speaker glyphs. */
@Composable
internal fun AppleMusicVolumeRow(
    volume: Float,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = Color.White.copy(alpha = 0.55f),
    trackColor: Color = Color.White.copy(alpha = 0.28f),
    fillColor: Color = Color.White,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        val muted = volume <= 0.001f
        Icon(
            painter = painterResource(if (muted) Res.drawable.natune_player_volume_off else Res.drawable.natune_player_volume_min),
            contentDescription = stringResource(if (muted) Res.string.muted else Res.string.minimum_volume),
            tint = iconTint,
            modifier = Modifier.size(AppleMusicVolumeIconSize),
        )
        Spacer(Modifier.width(12.dp))
        AppleMusicFlatSlider(
            fraction = volume,
            onFractionChange = onVolumeChange,
            directPresentation = true,
            trackColor = trackColor,
            fillColor = fillColor,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        Icon(
            painter = painterResource(Res.drawable.natune_player_volume_up),
            contentDescription = stringResource(Res.string.maximum_volume),
            tint = iconTint,
            modifier = Modifier.size(AppleMusicVolumeIconSize),
        )
    }
}

/** The 26dp-tall seek track: tap to jump, drag to scrub, the track swelling while held. */
@Composable
internal fun AppleMusicSeekBar(
    position: Long,
    duration: Long,
    onScrub: (Long) -> Unit,
    onScrubFinished: () -> Unit,
) {
    val enabled = duration > 0L
    val seekGrowEnabled = Settings.shared.natuneAppleMusicSeekGrow
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val playedFraction = if (duration > 0L) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val shownFraction = if (dragging) dragFraction else playedFraction
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(26.dp)
                .pointerInput(enabled, duration) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        onScrub(((offset.x / size.width).coerceIn(0f, 1f) * duration).toLong())
                        onScrubFinished()
                    }
                }.pointerInput(enabled, duration) {
                    if (!enabled) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            dragging = true
                            dragFraction = (offset.x / size.width).coerceIn(0f, 1f)
                            onScrub((dragFraction * duration).toLong())
                        },
                        onDragEnd = {
                            dragging = false
                            onScrubFinished()
                        },
                        onDragCancel = { dragging = false },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            dragFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                            onScrub((dragFraction * duration).toLong())
                        },
                    )
                }.drawWithContent {
                    val swelling = dragging && seekGrowEnabled
                    val trackHeight = if (swelling) 10.dp.toPx() else 7.dp.toPx()
                    val top = (size.height - trackHeight) / 2f
                    val radius = CornerRadius(trackHeight / 2f)
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.28f),
                        topLeft = Offset(0f, top),
                        size = Size(size.width, trackHeight),
                        cornerRadius = radius,
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = if (swelling) 1f else 0.85f),
                        topLeft = Offset(0f, top),
                        size = Size(size.width * shownFraction, trackHeight),
                        cornerRadius = radius,
                    )
                },
    )
}

@Composable
internal fun AppleMusicTransportButton(
    icon: DrawableResource,
    enabled: Boolean,
    iconSize: Dp,
    onClick: () -> Unit,
    contentDescription: String?,
    motion: PlayerControlMotion? = null,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(iconSize + 20.dp)
                .playerPressFeedback()
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = false, radius = iconSize / 2 + 10.dp),
                    enabled = enabled,
                    onClick = {
                        motion?.tap()
                        onClick()
                    },
                ),
    ) {
        PlayerControlCrossfade(icon) { glyph ->
            PlayerTransportIcon(
                iconRes = glyph,
                contentDescription = contentDescription,
                tint = Color.White.copy(alpha = if (enabled) 1f else 0.4f),
                modifier = Modifier.size(iconSize).then(motion?.modifier ?: Modifier),
            )
        }
    }
}

@Composable
internal fun AppleMusicBottomButton(
    icon: DrawableResource,
    contentDescription: String?,
    onClick: () -> Unit,
    tint: Color = Color.White.copy(alpha = 0.85f),
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(AppleMusicBottomButtonSize)
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = false, radius = AppleMusicBottomButtonSize / 2),
                    onClick = onClick,
                ),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(AppleMusicBottomIconSize),
        )
    }
}

/** A title or artist line that scrolls when it does not fit and opens its page when tapped. */
@Composable
internal fun AppleMusicMarqueeLine(
    text: String,
    style: TextStyle,
    color: Color,
    onClick: () -> Unit,
    fontWeight: FontWeight? = null,
) {
    val titleMarqueeEnabled = Settings.shared.natuneAppleMusicTitleMarquee
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var viewport by remember { mutableIntStateOf(0) }
    val hasOverflow = viewport > 0 && (layout?.size?.width ?: 0) > viewport
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .clipToBounds()
                .onSizeChanged { viewport = it.width }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
    ) {
        Text(
            text = text,
            style = style,
            fontWeight = fontWeight,
            color = color,
            maxLines = 1,
            overflow = if (titleMarqueeEnabled && hasOverflow) TextOverflow.Clip else TextOverflow.Ellipsis,
            onTextLayout = { layout = it },
            modifier =
                if (titleMarqueeEnabled) {
                    Modifier.fillMaxWidth().basicMarquee(iterations = Int.MAX_VALUE)
                } else {
                    Modifier.fillMaxWidth()
                },
        )
    }
}
