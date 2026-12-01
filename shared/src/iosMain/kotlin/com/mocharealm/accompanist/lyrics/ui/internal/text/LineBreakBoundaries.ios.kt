package com.mocharealm.accompanist.lyrics.ui.internal.text

/** Legal line breaks: after a run of spaces or a hyphen, and between CJK characters. */
internal actual fun platformLineBreakBoundaries(
    text: String,
    localeTag: String?,
): IntArray {
    val boundaries = ArrayList<Int>()
    boundaries.add(0)
    for (index in 1 until text.length) {
        val previous = text[index - 1]
        val current = text[index]
        val breakHere =
            (previous.isWhitespace() && !current.isWhitespace()) ||
                previous == '-' ||
                (previous.isCjk() && !isClosingPunctuation(current)) ||
                (current.isCjk() && !previous.isWhitespace() && !isOpeningPunctuation(previous))
        if (breakHere && boundaries.last() != index) boundaries.add(index)
    }
    if (text.isNotEmpty()) boundaries.add(text.length)
    return boundaries.toIntArray()
}

private fun isClosingPunctuation(char: Char): Boolean = char in "、。，．：；！？）］｝」』】〕〉》”’"

private fun isOpeningPunctuation(char: Char): Boolean = char in "（［｛「『【〔〈《“‘"
