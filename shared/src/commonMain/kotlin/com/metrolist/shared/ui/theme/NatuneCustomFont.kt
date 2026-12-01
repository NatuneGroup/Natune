/*
 * Natune (2026)
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontFamily
import com.metrolist.shared.settings.Settings
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/** The largest font file the app keeps, so the setting stays small. */
const val NATUNE_CUSTOM_FONT_MAX_BYTES = 6 * 1024 * 1024

/** Opens the platform's file chooser; [onPicked] receives the chosen font file's bytes. Does nothing where there is no chooser. */
@Composable
expect fun rememberNatuneFontFilePicker(onPicked: (ByteArray) -> Unit): () -> Unit

/** A font family built from the bytes of a font file, or null when they are not a usable font. */
@Composable
expect fun rememberNatuneFontFamily(bytes: ByteArray?): FontFamily?

/** Stores [bytes] as the custom app font, or ignores them when they are too large. */
@OptIn(ExperimentalEncodingApi::class)
fun saveNatuneCustomFont(bytes: ByteArray): Boolean {
    if (bytes.isEmpty() || bytes.size > NATUNE_CUSTOM_FONT_MAX_BYTES) return false
    Settings.shared.natuneCustomFontData = Base64.encode(bytes)
    return true
}

/** The custom app font family the reader chose, or null when none is stored. */
@OptIn(ExperimentalEncodingApi::class)
@Composable
fun rememberNatuneCustomFontFamily(): FontFamily? {
    val data = Settings.shared.natuneCustomFontData
    val bytes = remember(data) { data.takeIf { it.isNotBlank() }?.let { runCatching { Base64.decode(it) }.getOrNull() } }
    return rememberNatuneFontFamily(bytes)
}
