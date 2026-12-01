/*
 * Natune (2026)
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

@Composable
actual fun rememberNatuneFontFilePicker(onPicked: (ByteArray) -> Unit): () -> Unit {
    val current = rememberUpdatedState(onPicked)
    val scope = rememberCoroutineScope()
    return remember(scope) {
        {
            scope.launch {
                val bytes =
                    withContext(Dispatchers.IO) {
                        val dialog = FileDialog(null as Frame?, "Font", FileDialog.LOAD)
                        dialog.isVisible = true
                        val name = dialog.file
                        val dir = dialog.directory
                        if (name == null || dir == null) null else runCatching { File(dir, name).readBytes() }.getOrNull()
                    }
                if (bytes != null) current.value(bytes)
            }
        }
    }
}
