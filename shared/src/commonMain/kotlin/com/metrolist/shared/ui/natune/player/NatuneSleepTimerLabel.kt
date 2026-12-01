/*
 * Natune (2026)
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.metrolist.shared.ui.natune.kit.NatunePlayerScope
import com.metrolist.shared.ui.natune.kit.makeTimeString

/** The time left on the sleep timer, or null when it is off or ends with the song. */
@Composable
internal fun natuneSleepTimeLeft(scope: NatunePlayerScope): String? {
    val state by scope.session.sleepTimerState.collectAsState()
    return state.remainingMs?.takeIf { state.isActive }?.let { makeTimeString(it.coerceAtLeast(0L)) }
}
