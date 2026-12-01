/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.android.ui.utils

import android.content.ContentResolver
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.MotionDurationScale
import com.metrolist.shared.settings.Settings
import android.provider.Settings as SystemSettings

/**
 * Runs Compose animations at 1x unless the user follows the system speed. A system scale of 0 is
 * the accessibility "remove animations" switch, so it always applies. The app's own switch does the same.
 */
class AppMotionDurationScale(
    private val contentResolver: ContentResolver,
) : MotionDurationScale {
    private var systemScale by mutableFloatStateOf(readSystemScale())

    override val scaleFactor: Float
        get() =
            when {
                Settings.shared.disableAnimations -> 0f
                systemScale <= 0f || Settings.shared.followSystemAnimations -> systemScale
                else -> 1f
            }

    fun refresh() {
        systemScale = readSystemScale()
    }

    private fun readSystemScale(): Float =
        SystemSettings.Global.getFloat(contentResolver, SystemSettings.Global.ANIMATOR_DURATION_SCALE, 1f)
}
