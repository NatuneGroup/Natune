package com.mocharealm.accompanist.lyrics.ui.internal.diagnostics

internal actual fun lyricsTraceEnabled(): Boolean = false

internal actual fun setLyricsTraceCounter(
    name: String,
    value: Long,
) = Unit

internal actual fun beginLyricsTrace(name: String) = Unit

internal actual fun endLyricsTrace() = Unit
