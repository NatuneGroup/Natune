package com.mocharealm.accompanist.lyrics.ui.internal.text

private const val ZERO_WIDTH_JOINER = '‍'
private const val VARIATION_SELECTOR_START = '︀'
private const val VARIATION_SELECTOR_END = '️'

/** Marks every index where a user-perceived character may begin: surrogate pairs, combining marks, joiners and variation selectors stay attached. */
internal actual fun graphemeBoundaries(text: String): BooleanArray {
    val result = BooleanArray(text.length + 1)
    result[0] = true
    var index = 0
    while (index < text.length) {
        var end = index + 1
        if (text[index].isHighSurrogate() && end < text.length && text[end].isLowSurrogate()) end++
        while (end < text.length) {
            val next = text[end]
            val attaches =
                next.isLowSurrogate() ||
                    next == ZERO_WIDTH_JOINER ||
                    next in VARIATION_SELECTOR_START..VARIATION_SELECTOR_END ||
                    next.category == CharCategory.NON_SPACING_MARK ||
                    next.category == CharCategory.ENCLOSING_MARK ||
                    next.category == CharCategory.COMBINING_SPACING_MARK
            if (attaches) {
                end++
            } else if (text[end - 1] == ZERO_WIDTH_JOINER) {
                end++
                if (next.isHighSurrogate() && end < text.length && text[end].isLowSurrogate()) end++
            } else {
                break
            }
        }
        result[end] = true
        index = end
    }
    return result
}
