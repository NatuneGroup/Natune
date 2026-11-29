package com.metrolist.shared.ui.utils

import androidx.compose.runtime.Composable

/**
 * Asks the display for its top refresh rate while [active] holds. Android 15+ Adaptive Refresh Rate can drop
 * decaying flings, spring settles, and continuous animations down to 60–90 Hz unless a view votes for the panel's top rate.
 */
@Composable
expect fun HighRefreshWhile(active: () -> Boolean)
