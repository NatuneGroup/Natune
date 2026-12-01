/*
 * Natune (2026)
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.theme

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import java.io.File

@Composable
actual fun rememberNatuneFontFilePicker(onPicked: (ByteArray) -> Unit): () -> Unit {
    val context = LocalContext.current
    val current = rememberUpdatedState(onPicked)
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            val bytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            if (bytes != null) current.value(bytes)
        }
    return remember(launcher) { { launcher.launch("*/*") } }
}

@Composable
actual fun rememberNatuneFontFamily(bytes: ByteArray?): FontFamily? {
    val context = LocalContext.current
    return remember(bytes) {
        bytes?.let { data ->
            runCatching {
                val file = File(context.cacheDirFor("natune-fonts"), "custom-${data.contentHashCode()}.ttf")
                if (!file.exists()) file.writeBytes(data)
                FontFamily(Font(file))
            }.getOrNull()
        }
    }
}

private fun Context.cacheDirFor(name: String): File = File(cacheDir, name).also { it.mkdirs() }
