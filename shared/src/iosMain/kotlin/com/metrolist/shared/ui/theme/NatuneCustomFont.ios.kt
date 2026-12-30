/*
 * Natune (2026)
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.uikit.LocalUIViewController
import com.metrolist.shared.settings.isValidFontImport
import com.metrolist.shared.ui.settings.IosNativeFiles
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun rememberNatuneFontFilePicker(onPicked: (ByteArray) -> Unit): () -> Unit {
    val controller = LocalUIViewController.current
    val current = rememberUpdatedState(onPicked)
    val scope = rememberCoroutineScope()
    return remember(controller, scope) {
        {
            IosNativeFiles.pickFontDocument(controller) { url ->
                if (url != null) {
                    scope.launch {
                        val bytes =
                            withContext(Dispatchers.Default) {
                                runCatching {
                                    val name = requireNotNull(url.lastPathComponent)
                                    val data = IosNativeFiles.readPickedFile(url, NATUNE_CUSTOM_FONT_MAX_BYTES.toLong())
                                    data.takeIf { isValidFontImport(name, it.size.toLong(), it.take(4).toByteArray()) }
                                }.getOrNull()
                            }
                        if (bytes != null) current.value(bytes)
                    }
                }
            }
        }
    }
}
