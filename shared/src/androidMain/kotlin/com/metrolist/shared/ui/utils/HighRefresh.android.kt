package com.metrolist.shared.ui.utils

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.Display
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.combine

internal fun resolvePreferredRefreshMode(display: Display?): Display.Mode? {
    val active = display ?: return null
    val current = active.mode
    val modes = active.supportedModes
    return modes
        .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
        .maxByOrNull { it.refreshRate }
        ?: modes.maxByOrNull { it.refreshRate }
        ?: current
}

fun applyHighestRefreshRate(
    activity: Activity,
    enabled: Boolean = true,
) {
    val window = activity.window ?: return
    val display =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { window.decorView.display ?: activity.display }.getOrNull()
        } else {
            @Suppress("DEPRECATION")
            runCatching { window.windowManager.defaultDisplay }.getOrNull()
        }
    val fastest = if (enabled) resolvePreferredRefreshMode(display) else null
    val attrs = window.attributes
    val targetModeId = fastest?.modeId ?: 0
    val targetRefreshRate = fastest?.refreshRate?.takeIf { it > 0f } ?: 0f
    if (attrs.preferredDisplayModeId != targetModeId || attrs.preferredRefreshRate != targetRefreshRate) {
        attrs.preferredDisplayModeId = targetModeId
        attrs.preferredRefreshRate = targetRefreshRate
        window.attributes = attrs
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
        window.decorView.requestedFrameRate =
            if (enabled) {
                targetRefreshRate.takeIf { it > 0f } ?: View.REQUESTED_FRAME_RATE_CATEGORY_HIGH
            } else {
                0f
            }
    }
}

@Composable
actual fun HighRefreshWhile(active: () -> Boolean) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
    val view = LocalView.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val currentActive by rememberUpdatedState(active)
    LaunchedEffect(view, lifecycle) {
        val voter = HighRateVoter.of(view) ?: return@LaunchedEffect
        var holding = false
        try {
            // Only hold the high-rate vote while foregrounded so an idle background window does not spin.
            combine(snapshotFlow { currentActive() }, lifecycle.currentStateFlow) { wanted, state ->
                wanted && state.isAtLeast(Lifecycle.State.STARTED)
            }.collect { on ->
                if (on == holding) return@collect
                holding = on
                if (on) voter.acquire() else voter.release()
            }
        } finally {
            if (holding) voter.release()
        }
    }
}

// An invisible pixel that votes for the panel's top rate on active frames.
@RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
private class HighRateVoter(
    private val root: ViewGroup,
) {
    private val pixel =
        VoterPixel(root.context, this).apply {
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
    private var requests = 0
    private var ticking = false

    private val tick =
        object : Runnable {
            override fun run() {
                if (requests == 0) {
                    ticking = false
                    return
                }
                pixel.invalidate()
                pixel.postOnAnimation(this)
            }
        }

    init {
        root.addView(pixel, ViewGroup.LayoutParams(1, 1))
        refreshTargetFrameRate()
    }

    private fun refreshTargetFrameRate() {
        pixel.requestedFrameRate =
            resolvePreferredRefreshMode(pixel.display ?: root.display)
                ?.refreshRate
                ?.takeIf { it > 0f } ?: View.REQUESTED_FRAME_RATE_CATEGORY_HIGH
    }

    fun acquire() {
        refreshTargetFrameRate()
        requests++
        if (!ticking) {
            ticking = true
            pixel.postOnAnimation(tick)
        }
    }

    fun release() {
        requests = (requests - 1).coerceAtLeast(0)
    }

    companion object {
        fun of(view: View): HighRateVoter? {
            // A Compose popup can put this ID on its own root, which cannot accept Android child views.
            val content =
                (view.rootView.findViewById<View>(android.R.id.content) as? FrameLayout)
                    ?: generateSequence(
                        view.context,
                    ) { context -> (context as? ContextWrapper)?.baseContext?.takeUnless { it === context } }
                        .filterIsInstance<Activity>()
                        .firstOrNull()
                        ?.findViewById<View>(android.R.id.content) as? FrameLayout
                    ?: return null
            for (i in 0 until content.childCount) {
                (content.getChildAt(i) as? VoterPixel)?.let { return it.voter }
            }
            return HighRateVoter(content)
        }
    }
}

@RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
private class VoterPixel(
    context: Context,
    val voter: HighRateVoter,
) : View(context)
