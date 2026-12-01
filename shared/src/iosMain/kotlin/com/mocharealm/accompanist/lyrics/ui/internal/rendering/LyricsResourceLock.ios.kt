package com.mocharealm.accompanist.lyrics.ui.internal.rendering

import kotlin.concurrent.AtomicInt

/** A spin lock: the sections it guards are short cache bookkeeping, never rasterization. */
internal actual class LyricsResourceLock actual constructor() {
    private val state = AtomicInt(0)

    actual fun <T> withLock(block: () -> T): T {
        while (!state.compareAndSet(0, 1)) Unit
        try {
            return block()
        } finally {
            state.value = 0
        }
    }
}
