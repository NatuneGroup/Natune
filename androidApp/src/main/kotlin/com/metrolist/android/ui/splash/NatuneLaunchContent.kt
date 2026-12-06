package com.metrolist.android.ui.splash

import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.metrolist.android.R
import com.metrolist.shared.ui.natune.kit.ProvideNatuneAnimationPolicy
import com.metrolist.shared.ui.natune.kit.natuneMotionEnabled
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun NatuneLaunchContent(
    animateLaunch: Boolean,
    systemSplashReleased: Boolean,
    content: @Composable () -> Unit,
) {
    if (!animateLaunch) {
        content()
        return
    }

    ProvideNatuneAnimationPolicy {
        val motionEnabled = natuneMotionEnabled()
        var revealed by remember { mutableStateOf(false) }
        var finished by remember { mutableStateOf(false) }
        val showContent = revealed || !motionEnabled
        val contentAlpha by animateFloatAsState(
            targetValue = if (showContent) 1f else 0f,
            animationSpec = tween(durationMillis = SplashConfig.Reveal.DURATION_MS, easing = EaseOut),
            label = "natuneLaunchReveal",
        )
        val background = colorResource(R.color.startup_background)
        val dark = background.luminance() < 0.5f
        val context = LocalContext.current
        LaunchedEffect(motionEnabled, context) {
            if (!motionEnabled) {
                revealed = true
                finished = true
            } else if (!finished) {
                val outline = withContext(Dispatchers.Default) { SplashVectorLoader.loadPath(context, R.drawable.natune_launch_outline) }
                if (outline != null) {
                    SplashSlots.customVectorPath = outline
                    SplashSlots.vectorVersion++
                }
            }
        }
        Box(Modifier.fillMaxSize().background(background)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = contentAlpha
                        translationY = (1f - contentAlpha) *
                            SplashConfig.Reveal.RISE_DP.dp
                                .toPx()
                    }.semantics {
                        if (!showContent) hideFromAccessibility()
                    },
            ) {
                content()
            }
            if (systemSplashReleased && motionEnabled && !finished) {
                val accent = if (dark) Color.White else colorResource(R.color.ic_launcher_background)
                SplashOverlay(
                    isDark = dark,
                    primaryColor = accent,
                    onReveal = { revealed = true },
                    onFinished = { finished = true },
                )
            }
        }
    }
}
