package com.mocharealm.accompanist.lyrics.ui.internal.text

/** Word boundaries: each CJK character is its own word; other runs split where letters and digits give way to anything else. */
internal actual fun platformWordBreakBoundaries(
    text: String,
    localeTag: String?,
): IntArray {
    val boundaries = ArrayList<Int>()
    boundaries.add(0)
    for (index in 1 until text.length) {
        val previous = text[index - 1]
        val current = text[index]
        val previousWord = previous.isLetterOrDigit() || previous == '\'' || previous == '’'
        val currentWord = current.isLetterOrDigit() || current == '\'' || current == '’'
        val breakHere = previous.isCjk() || current.isCjk() || previousWord != currentWord || (!previousWord && previous != current)
        if (breakHere && boundaries.last() != index) boundaries.add(index)
    }
    if (text.isNotEmpty()) boundaries.add(text.length)
    return boundaries.toIntArray()
}
