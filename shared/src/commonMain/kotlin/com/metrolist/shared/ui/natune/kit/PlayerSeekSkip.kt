/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 * Kotlin Multiplatform port for Natune.
 */

package com.metrolist.shared.ui.natune.kit

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.metrolist.shared.playback.LocalPlayerSession
import com.metrolist.shared.playback.PlaybackSeekSource
import com.metrolist.shared.playback.PlayerSession
import com.metrolist.shared.settings.Settings
import kotlin.time.TimeSource

internal const val SEEK_SKIP_STEP_MS = 5_000L

private const val SEEK_SKIP_REPEAT_WINDOW_MS = 1_000L

/** Double-tap seeking: 5 s per tap, growing with each quick repeat when progressive seeking is on. */
@Stable
internal class SeekSkip(
    private val session: PlayerSession,
    private val progressive: () -> Boolean,
) {
    private val clock = TimeSource.Monotonic.markNow()
    private var lastSkipAt = Long.MIN_VALUE / 2
    private var multiplier = 1

    fun skip(forward: Boolean): Long {
        val now = clock.elapsedNow().inWholeMilliseconds
        multiplier = if (progressive() && now - lastSkipAt < SEEK_SKIP_REPEAT_WINDOW_MS) multiplier + 1 else 1
        lastSkipAt = now
        val step = SEEK_SKIP_STEP_MS * multiplier
        val current = session.currentPositionMs()
        val duration = session.duration.value
        val target =
            (current + if (forward) step else -step).let { position ->
                if (duration > 0L) position.coerceIn(0L, duration) else position.coerceAtLeast(0L)
            }
        session.seekTo(target, PlaybackSeekSource.Other)
        return step
    }
}

@Composable
internal fun rememberSeekSkip(session: PlayerSession): SeekSkip {
    val progressive = rememberUpdatedState(Settings.shared.seekExtraSeconds)
    return remember(session) { SeekSkip(session = session, progressive = { progressive.value }) }
}

/**
 * Double-tapping the artwork seeks: the trailing half forward, the leading half back. [onTap]
 * keeps the single-tap action the style gives its artwork.
 */
@Composable
fun Modifier.playerSeekDoubleTap(
    enabled: Boolean = true,
    onTap: (() -> Unit)? = null,
): Modifier {
    val session = LocalPlayerSession.current ?: return this
    val seekSkip = rememberSeekSkip(session)
    val haptics = LocalHapticFeedback.current
    val layoutDirection = LocalLayoutDirection.current
    val currentOnTap = rememberUpdatedState(onTap)
    return pointerInput(seekSkip, enabled, layoutDirection) {
        if (!enabled) return@pointerInput
        detectTapGestures(
            onTap = { currentOnTap.value?.invoke() },
            onDoubleTap = { offset ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val forward =
                    if (layoutDirection == LayoutDirection.Ltr) {
                        offset.x >= size.width / 2f
                    } else {
                        offset.x < size.width / 2f
                    }
                seekSkip.skip(forward)
            },
        )
    }
}
