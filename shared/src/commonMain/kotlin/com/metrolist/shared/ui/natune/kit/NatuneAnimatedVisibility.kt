/*
 * Natune (2026)
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.kit

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * [AnimatedVisibility] without a layout scope in sight. Called from inside a `BoxWithConstraints` that
 * sits in a `Column`, the bare call resolves to the `ColumnScope` overload and fails to compile.
 */
@Composable
fun NatuneAnimatedVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    enter: EnterTransition = fadeIn(),
    exit: ExitTransition = fadeOut(),
    content: @Composable AnimatedVisibilityScope.() -> Unit,
) {
    AnimatedVisibility(visible = visible, modifier = modifier, enter = enter, exit = exit, content = content)
}
