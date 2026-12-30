package com.mocharealm.accompanist.lyrics.ui.internal.text

private const val DIRECTION_LTR = 0
private const val DIRECTION_RTL = 1
private const val DIRECTION_ARABIC = 13
private const val DIRECTION_NEUTRAL = -1

internal actual fun platformCodePointDirectionality(codePoint: Int): Int =
    when {
        codePoint in 0x0590..0x05FF || codePoint in 0x07C0..0x085F || codePoint in 0xFB1D..0xFB4F -> DIRECTION_RTL
        codePoint in 0x0600..0x07BF || codePoint in 0x0860..0x08FF || codePoint in 0xFB50..0xFDFF || codePoint in 0xFE70..0xFEFF -> DIRECTION_ARABIC
        isLetterCodePoint(codePoint) -> DIRECTION_LTR
        else -> DIRECTION_NEUTRAL
    }

private fun isLetterCodePoint(codePoint: Int): Boolean {
    if (codePoint > 0xFFFF) return true
    return codePoint.toChar().isLetter()
}

internal actual fun Char.isCjk(): Boolean {
    val c = code
    return c in 0x4E00..0x9FFF ||
        c in 0x3400..0x4DBF ||
        c in 0xF900..0xFAFF ||
        c in 0x3000..0x303F ||
        c in 0x3040..0x309F ||
        c in 0x30A0..0x30FF ||
        c in 0xAC00..0xD7AF ||
        c in 0x1100..0x11FF ||
        c in 0x3130..0x318F
}

internal actual fun Char.isArabic(): Boolean {
    val c = code
    return c in 0x0600..0x06FF || c in 0x0750..0x077F || c in 0x08A0..0x08FF || c in 0xFB50..0xFDFF || c in 0xFE70..0xFEFF
}

internal actual fun Char.isDevanagari(): Boolean {
    val c = code
    return c in 0x0900..0x097F || c in 0xA8E0..0xA8FF
}
