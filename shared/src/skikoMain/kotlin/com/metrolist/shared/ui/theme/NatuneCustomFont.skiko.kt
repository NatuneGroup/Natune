/*
 * Natune (2026)
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font

@Composable
actual fun rememberNatuneFontFamily(bytes: ByteArray?): FontFamily? =
    remember(bytes) { bytes?.let { data -> runCatching { FontFamily(Font("natune-custom-font", data)) }.getOrNull() } }
