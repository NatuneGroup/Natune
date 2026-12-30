/*
 * Natune (2026)
 * The motion vocabulary shared by every Natune player style and the mini player, ported from
 * Natune's PlayerMotionKit and PlayerControlMotion.
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.kit

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.natune_pause
import com.metrolist.shared.generated.resources.natune_pause_applemusic
import com.metrolist.shared.generated.resources.natune_play
import com.metrolist.shared.generated.resources.natune_play_applemusic
import com.metrolist.shared.generated.resources.natune_player_pause
import com.metrolist.shared.generated.resources.natune_player_play
import com.metrolist.shared.generated.resources.natune_player_replay
import com.metrolist.shared.generated.resources.natune_spatialflow_ic_pause
import com.metrolist.shared.generated.resources.natune_spatialflow_ic_play
import com.metrolist.shared.playback.LocalPlayerSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import kotlin.math.abs

/** Media3 repeat-mode constants as the shared [com.metrolist.shared.playback.PlayerSession] reports them. */
const val REPEAT_MODE_OFF = 0
const val REPEAT_MODE_ONE = 1
const val REPEAT_MODE_ALL = 2

/** Same duration as the play/pause glyph crossfade, so a spinner and the glyph under it change together. */
object PlayerMotionSpecs {
    const val FADE_MILLIS = 160
    const val RESPONSE_DAMPING = 1f
    const val RESPONSE_STIFFNESS = 900f
    const val SETTLE_DAMPING = .78f
    const val SETTLE_STIFFNESS = 500f
    const val TRAVEL_DAMPING = 1f
    const val TRAVEL_STIFFNESS = Spring.StiffnessMediumLow
    const val BOUNCE_DAMPING = Spring.DampingRatioLowBouncy
    const val BOUNCE_STIFFNESS = Spring.StiffnessLow
    const val PRESS_SCALE = .92f
    const val DRAG_THUMB_SCALE = 1.4f

    fun <T> response(): FiniteAnimationSpec<T> = spring(dampingRatio = RESPONSE_DAMPING, stiffness = RESPONSE_STIFFNESS)

    fun <T> settle(): FiniteAnimationSpec<T> = spring(dampingRatio = SETTLE_DAMPING, stiffness = SETTLE_STIFFNESS)

    fun <T> travel(): FiniteAnimationSpec<T> = spring(dampingRatio = TRAVEL_DAMPING, stiffness = TRAVEL_STIFFNESS)

    fun <T> bounce(): FiniteAnimationSpec<T> = spring(dampingRatio = BOUNCE_DAMPING, stiffness = BOUNCE_STIFFNESS)
}

internal fun playerGlyphPlaying(icon: DrawableResource): Boolean? =
    when (icon) {
        Res.drawable.natune_player_play,
        Res.drawable.natune_play,
        Res.drawable.natune_play_applemusic,
        Res.drawable.natune_spatialflow_ic_play,
        -> false

        Res.drawable.natune_player_pause,
        Res.drawable.natune_pause,
        Res.drawable.natune_pause_applemusic,
        Res.drawable.natune_spatialflow_ic_pause,
        -> true

        else -> null
    }

/** Two halves of a triangle become two pause bars; geometry changes only in the draw phase. */
@Composable
fun PlayerPlayPauseGlyph(
    playing: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    motion: Boolean = true,
    contentDescription: String? = null,
) {
    val morph =
        animateFloatAsState(
            if (playing) 1f else 0f,
            if (motion) PlayerMotionSpecs.response() else snap(),
            label = "playerPlayPauseMorph",
        )
    Canvas(modifier.semantics { if (contentDescription != null) this.contentDescription = contentDescription }) {
        drawPlayerPlayPauseMorph(morph.value, color)
    }
}

internal fun DrawScope.drawPlayerPlayPauseMorph(
    progress: Float,
    color: Color,
) {
    val p = progress.coerceIn(0f, 1f)
    val path = Path()
    for (half in 0..1) {
        for (point in 0..3) {
            val i = (half * 4 + point) * 2
            val x = (PlayPoints[i] + (PausePoints[i] - PlayPoints[i]) * p) * size.width / 24f
            val y = (PlayPoints[i + 1] + (PausePoints[i + 1] - PlayPoints[i + 1]) * p) * size.height / 24f
            if (point == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
    }
    drawPath(path, color)
}

private val PlayPoints = floatArrayOf(7f, 5f, 12f, 8f, 12f, 16f, 7f, 19f, 12f, 8f, 19f, 12f, 19f, 12f, 12f, 16f)
private val PausePoints = floatArrayOf(6f, 5f, 10f, 5f, 10f, 19f, 6f, 19f, 14f, 5f, 18f, 5f, 18f, 19f, 14f, 19f)

/** Draws a transport glyph; play and pause glyphs morph into each other instead of swapping. */
@Composable
fun PlayerTransportIcon(
    iconRes: DrawableResource,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    val playing = playerGlyphPlaying(iconRes)
    if (playing != null) {
        PlayerPlayPauseGlyph(playing, tint, modifier, natuneMotionEnabled(), contentDescription)
    } else {
        Icon(painterResource(iconRes), contentDescription, modifier, tint)
    }
}

/** Keeps the control mounted and reachable while its buffering indicator fades over it. */
@Composable
fun PlayerLoadingCrossfade(
    loading: Boolean,
    spinner: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val motion = natuneMotionEnabled()
    val opacity =
        animateFloatAsState(
            if (loading) 0f else 1f,
            if (motion) tween(PlayerMotionSpecs.FADE_MILLIS) else snap(),
            label = "playerBufferingGlyph",
        )
    Box(contentAlignment = Alignment.Center) {
        Box(Modifier.graphicsLayer { alpha = opacity.value }, contentAlignment = Alignment.Center) { content() }
        if (!motion) {
            if (loading) spinner()
        } else {
            AnimatedVisibility(
                loading,
                enter = fadeIn(tween(PlayerMotionSpecs.FADE_MILLIS)),
                exit = fadeOut(tween(PlayerMotionSpecs.FADE_MILLIS)),
                label = "playerBuffering",
            ) { spinner() }
        }
    }
}

/** Observes the press without consuming it; playback is still dispatched by the original clickable. */
fun Modifier.playerPressFeedback(): Modifier =
    composed {
        val motion = natuneMotionEnabled()
        var pressed by remember { mutableStateOf(false) }
        val scale =
            animateFloatAsState(
                if (pressed && motion) PlayerMotionSpecs.PRESS_SCALE else 1f,
                if (motion) PlayerMotionSpecs.response() else snap(),
                label = "playerButtonPress",
            )
        this
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }.pointerInput(motion) {
                if (!motion) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    pressed = true
                    try {
                        waitForUpOrCancellation(pass = PointerEventPass.Initial)
                    } finally {
                        pressed = false
                    }
                }
            }
    }

/** A thumb that only appears while the track is dragged; zero-size so thumb-free tracks keep their width. */
@Composable
fun PlayerSeekThumb(
    source: MutableInteractionSource,
    color: Color,
) {
    val dragging by source.collectIsDraggedAsState()
    val motion = natuneMotionEnabled()
    val scale =
        animateFloatAsState(
            if (dragging) PlayerMotionSpecs.DRAG_THUMB_SCALE else 0f,
            if (motion) PlayerMotionSpecs.response() else snap(),
            label = "playerSeekThumb",
        )
    Box(Modifier.size(0.dp).drawBehind { drawCircle(color, radius = 8.dp.toPx() * scale.value.coerceAtLeast(0f)) })
}

/**
 * Smooths a playing position between position ticks, snapping while scrubbing, paused, with motion
 * off, or across a jump of more than two seconds.
 */
@Composable
fun rememberSmoothedPlaybackValue(
    value: Float,
    isPlaying: Boolean,
    scrubbing: Boolean,
): Float {
    val motion = natuneMotionEnabled()
    val previous = remember { floatArrayOf(value) }
    val discontinuity = abs(previous[0] - value) > 2_000f
    SideEffect { previous[0] = value }
    val progress by animateFloatAsState(
        value,
        if (scrubbing || !motion || !isPlaying || discontinuity) snap() else tween(100, easing = LinearEasing),
        label = "playerSeekProgress",
    )
    return progress
}

/** Corner interpolation reads animation state during drawing; callers keep their own base shape. */
@Composable
fun rememberPlayerButtonShape(
    playing: Boolean,
    pressed: Boolean,
    base: Shape,
    motion: Boolean,
): Shape {
    val roundness =
        animateFloatAsState(
            if (pressed && motion) {
                .52f
            } else if (playing) {
                .64f
            } else {
                1f
            },
            if (motion) PlayerMotionSpecs.settle() else snap(),
            label = "playerControlShape",
        )
    return remember(base) {
        object : Shape {
            override fun createOutline(
                size: Size,
                layoutDirection: LayoutDirection,
                density: Density,
            ): Outline {
                val outline = base.createOutline(size, layoutDirection, density)
                if (outline !is Outline.Rounded) return outline
                val r = outline.roundRect
                val factor = roundness.value
                return Outline.Rounded(
                    RoundRect(
                        r.left,
                        r.top,
                        r.right,
                        r.bottom,
                        r.topLeftCornerRadius * factor,
                        r.topRightCornerRadius * factor,
                        r.bottomRightCornerRadius * factor,
                        r.bottomLeftCornerRadius * factor,
                    ),
                )
            }
        }
    }
}

@Composable
fun rememberPlayerPlayShape(
    playing: Boolean,
    base: Shape,
): Shape = rememberPlayerButtonShape(playing, false, base, natuneMotionEnabled())

/**
 * Crossfades a title or artist line to the next track's text, sliding in the direction the queue
 * moved: forward for next, backward for previous.
 */
@Composable
fun <T> PlayerTrackTextTransition(
    targetState: T,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    val session = LocalPlayerSession.current
    val index = session?.currentMediaItemIndex?.collectAsState()?.value ?: -1
    val previous = remember { intArrayOf(index, 1) }
    val direction =
        if (index != previous[0]) {
            if (index < previous[0]) -1 else 1
        } else {
            previous[1]
        }
    SideEffect {
        previous[1] = direction
        previous[0] = index
    }
    PlayerMetadataTransition(targetState, natuneMotionEnabled(), direction, modifier, content)
}

/** Track metadata transition: fade plus a short horizontal travel in [direction]. */
@Composable
fun <T> PlayerMetadataTransition(
    target: T,
    motion: Boolean,
    direction: Int,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    if (!motion) {
        Box(modifier, contentAlignment = Alignment.TopStart, propagateMinConstraints = true) { content(target) }
        return
    }
    AnimatedContent(
        targetState = target,
        modifier = modifier,
        contentAlignment = Alignment.TopStart,
        transitionSpec = {
            (
                (
                    fadeIn(
                        tween(PlayerMotionSpecs.FADE_MILLIS),
                    ) + slideInHorizontally(PlayerMotionSpecs.travel()) { direction * it / 8 }
                ) togetherWith
                    (
                        fadeOut(
                            tween(PlayerMotionSpecs.FADE_MILLIS),
                        ) + slideOutHorizontally(PlayerMotionSpecs.travel()) { -direction * it / 8 }
                    )
            ).using(null)
        },
        label = "playerTrack",
    ) { content(it) }
}

/** The player controls that share one motion vocabulary across every player style and the mini player. */
enum class PlayerControlKind { PlayPause, Next, Previous, Shuffle, Repeat, Like }

/** What a control does when its state changes or it is tapped. */
enum class PlayerControlGesture { Spin, Pop, Dip, Swap, NudgeForward, NudgeBackward, Squash }

/**
 * Maps a state transition of [kind] to the gesture it plays, or null when nothing should move.
 * [before] and [after] are a Boolean for play/pause, shuffle and like and a repeat mode Int for repeat.
 */
fun playerControlGesture(
    kind: PlayerControlKind,
    before: Any?,
    after: Any?,
): PlayerControlGesture? {
    if (before == after) return null
    return when (kind) {
        PlayerControlKind.Repeat -> {
            when (after) {
                REPEAT_MODE_ALL -> PlayerControlGesture.Spin
                REPEAT_MODE_ONE -> PlayerControlGesture.Pop
                REPEAT_MODE_OFF -> PlayerControlGesture.Dip
                else -> null
            }
        }

        PlayerControlKind.Shuffle -> {
            if (after == true) PlayerControlGesture.Swap else PlayerControlGesture.Dip
        }

        PlayerControlKind.PlayPause -> {
            PlayerControlGesture.Squash
        }

        PlayerControlKind.Like -> {
            if (after == true) PlayerControlGesture.Pop else PlayerControlGesture.Dip
        }

        PlayerControlKind.Next, PlayerControlKind.Previous -> {
            null
        }
    }
}

/** The gesture a tap plays, for controls whose meaning is the tap itself. */
fun playerControlTapGesture(kind: PlayerControlKind): PlayerControlGesture? =
    when (kind) {
        PlayerControlKind.Next -> PlayerControlGesture.NudgeForward
        PlayerControlKind.Previous -> PlayerControlGesture.NudgeBackward
        else -> null
    }

/**
 * One control's motion. [modifier] goes on the icon, never on the button container, so a rotation
 * turns the glyph and leaves a rounded or tonal container where it is.
 */
@Stable
class PlayerControlMotion internal constructor(
    private val kind: PlayerControlKind,
    private val scope: CoroutineScope,
    private val enabled: () -> Boolean,
    private val springScale: () -> Float,
) {
    internal val rotation = Animatable(0f)
    internal val scale = Animatable(1f)
    internal val shift = Animatable(0f)
    private var job: Job? = null

    val modifier: Modifier =
        Modifier.graphicsLayer {
            rotationZ = if (enabled()) rotation.value else 0f
            scaleX = if (enabled()) scale.value else 1f
            scaleY = if (enabled()) scale.value else 1f
            translationX = if (enabled()) shift.value * size.width else 0f
        }

    /** Plays the tap gesture; call it from the button's onClick before acting. */
    fun tap() {
        playerControlTapGesture(kind)?.let(::play)
    }

    /** Wraps [onClick] so the tap gesture plays with it. */
    fun onClick(onClick: () -> Unit): () -> Unit =
        {
            tap()
            onClick()
        }

    internal fun play(gesture: PlayerControlGesture) {
        if (!enabled()) return
        job?.cancel()
        job = scope.launch { animate(gesture) }
    }

    internal suspend fun reset() {
        job?.cancel()
        rotation.snapTo(0f)
        scale.snapTo(1f)
        shift.snapTo(0f)
    }

    private suspend fun animate(gesture: PlayerControlGesture) {
        coroutineScope {
            val s = springScale()
            val settle = scaleAwareSpring<Float>(s, PlayerMotionSpecs.SETTLE_DAMPING, PlayerMotionSpecs.SETTLE_STIFFNESS)
            val quick = scaleAwareSpring<Float>(s, PlayerMotionSpecs.RESPONSE_DAMPING, PlayerMotionSpecs.RESPONSE_STIFFNESS)
            // A gesture cancelled half way leaves its transform behind; settle whatever this one does not drive.
            if (gesture != PlayerControlGesture.Spin && rotation.value != 0f) {
                launch {
                    rotation.animateTo(if (rotation.value > 180f) 360f else 0f, settle)
                    rotation.snapTo(0f)
                }
            }
            if (gesture !in ShiftGestures && shift.value != 0f) launch { shift.animateTo(0f, settle) }
            if (gesture in ShiftGestures && gesture != PlayerControlGesture.Swap && scale.value != 1f) {
                launch { scale.animateTo(1f, settle) }
            }
            when (gesture) {
                PlayerControlGesture.Spin -> {
                    launch {
                        rotation.snapTo(0f)
                        rotation.animateTo(
                            360f,
                            scaleAwareSpring(s, PlayerMotionSpecs.BOUNCE_DAMPING, PlayerMotionSpecs.BOUNCE_STIFFNESS),
                        )
                        rotation.snapTo(0f)
                    }
                    launch {
                        scale.animateTo(1.12f, quick)
                        scale.animateTo(1f, settle)
                    }
                }

                PlayerControlGesture.Pop -> {
                    scale.animateTo(1.28f, quick)
                    scale.animateTo(1f, settle)
                }

                PlayerControlGesture.Dip -> {
                    scale.animateTo(0.82f, quick)
                    scale.animateTo(1f, settle)
                }

                PlayerControlGesture.Swap -> {
                    launch {
                        scale.animateTo(1.16f, quick)
                        scale.animateTo(1f, settle)
                    }
                    launch {
                        shift.animateTo(0.14f, quick)
                        shift.animateTo(-0.14f, quick)
                        shift.animateTo(0f, settle)
                    }
                }

                PlayerControlGesture.NudgeForward, PlayerControlGesture.NudgeBackward -> {
                    val target = if (gesture == PlayerControlGesture.NudgeForward) 0.2f else -0.2f
                    launch {
                        scale.animateTo(.9f, quick)
                        scale.animateTo(1f, settle)
                    }
                    shift.animateTo(target, quick)
                    shift.animateTo(0f, settle)
                }

                PlayerControlGesture.Squash -> {
                    scale.snapTo(0.78f)
                    scale.animateTo(1f, settle)
                }
            }
        }
    }
}

private val ShiftGestures =
    setOf(PlayerControlGesture.Swap, PlayerControlGesture.NudgeForward, PlayerControlGesture.NudgeBackward)

/**
 * Remembers the motion for one control and plays the matching gesture whenever [state] changes,
 * whichever surface changed it. The first composition never animates.
 */
@Composable
fun rememberPlayerControlMotion(
    kind: PlayerControlKind,
    state: Any? = null,
): PlayerControlMotion {
    val disabled by rememberUpdatedState(LocalAnimationsDisabled.current)
    val animationScale by rememberUpdatedState(LocalAnimationScale.current)
    val scope = rememberCoroutineScope()
    val motion =
        remember(kind, scope) {
            PlayerControlMotion(
                kind = kind,
                scope = scope,
                enabled = { !disabled && animationScale > 0f },
                springScale = { animationScale },
            )
        }
    val last = remember(motion) { arrayOf(state) }
    LaunchedEffect(motion, state, disabled, animationScale) {
        val before = last[0]
        last[0] = state
        if (disabled || animationScale <= 0f) motion.reset() else playerControlGesture(kind, before, state)?.let(motion::play)
    }
    return motion
}

/** Convenience for state-only controls (play/pause, shuffle, repeat, like). */
@Composable
fun Modifier.playerControlMotion(
    kind: PlayerControlKind,
    state: Any?,
): Modifier = this.then(rememberPlayerControlMotion(kind, state).modifier)

private class TransportGlyphMemory<T>(
    initial: T,
) {
    var normal by mutableStateOf(initial)
    var replay by mutableStateOf(initial)
}

/** Keeps play/pause mounted for morphing, with a separate crossfade layer for replay. */
@Composable
private fun <T> PlayerTransportCrossfade(
    glyph: T,
    replay: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    val held = remember { TransportGlyphMemory(glyph) }
    SideEffect { if (replay) held.replay = glyph else held.normal = glyph }
    Crossfade(replay, modifier, animationSpec = tween(PlayerMotionSpecs.FADE_MILLIS), label = "playerTransportGlyph") { showingReplay ->
        Box(contentAlignment = Alignment.Center) {
            content(
                if (showingReplay == replay) {
                    glyph
                } else if (showingReplay) {
                    held.replay
                } else {
                    held.normal
                },
            )
        }
    }
}

/**
 * Crossfades between two glyphs of one control (play and pause, repeat and repeat-one) when motion
 * is on, and swaps them instantly when it is off.
 */
@Composable
fun <T> PlayerControlCrossfade(
    targetState: T,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    val transport = targetState as? DrawableResource
    val replay = transport == Res.drawable.natune_player_replay
    val morph = transport?.let(::playerGlyphPlaying) != null
    val motion = natuneMotionEnabled()
    if ((morph || replay) && motion) {
        PlayerTransportCrossfade(targetState, replay, modifier, content)
        return
    }
    if (morph || !motion) {
        Box(modifier, contentAlignment = Alignment.Center) { content(targetState) }
    } else {
        Crossfade(
            targetState = targetState,
            modifier = modifier,
            animationSpec = tween(durationMillis = PlayerMotionSpecs.FADE_MILLIS),
            label = "playerControlGlyph",
        ) {
            Box(contentAlignment = Alignment.Center) { content(it) }
        }
    }
}

/** The play, pause or replay glyph of a transport row, with the squash of [motion]. */
@Composable
fun PlayerPlayPauseIcon(
    ended: Boolean,
    playing: Boolean,
    motion: PlayerControlMotion,
    iconSize: Dp,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    contentDescription: String? = null,
) {
    val glyph =
        when {
            ended -> Res.drawable.natune_player_replay
            playing -> Res.drawable.natune_player_pause
            else -> Res.drawable.natune_player_play
        }
    PlayerControlCrossfade(glyph, modifier) {
        PlayerTransportIcon(
            iconRes = it,
            contentDescription = contentDescription,
            modifier = Modifier.size(iconSize).then(motion.modifier),
            tint = tint,
        )
    }
}
