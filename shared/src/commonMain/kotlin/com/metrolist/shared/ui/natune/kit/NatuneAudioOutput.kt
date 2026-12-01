/*
 * Natune (2026)
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.kit

import androidx.compose.runtime.Composable

/**
 * The name of the headphones or speaker the audio is routed to when it is not the device's own
 * speaker, or null; Flamingo's output button shows it under the earphone glyph.
 */
@Composable
internal expect fun rememberAudioOutputName(): String?

/** Opens the system's audio output switcher where the platform has one, else null. */
@Composable
internal expect fun rememberSystemOutputSwitcher(): (() -> Unit)?
