/*
 * Natune (2026)
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.theme

import androidx.compose.runtime.Composable

/** iOS offers no font chooser here; a font stored from another device still loads. */
@Composable
actual fun rememberNatuneFontFilePicker(onPicked: (ByteArray) -> Unit): () -> Unit = {}
