/*
 * Natune (2026)
 * GPL-3.0 License | Contributors: see git history
 *
 * Turns Metrolist's lyric lines into the karaoke model the Natune renderers draw: word-timed lines
 * with their background vocals, a second-voice alignment, translations and phonetics, and plain
 * time-stamped lines for lyrics that only carry line timing.
 */

package com.metrolist.shared.ui.natune.lyrics

import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.model.WordTimestamp
import com.mocharealm.accompanist.lyrics.core.model.ISyncedLine
import com.mocharealm.accompanist.lyrics.core.model.SyncedLyrics
import com.mocharealm.accompanist.lyrics.core.model.karaoke.KaraokeAlignment
import com.mocharealm.accompanist.lyrics.core.model.karaoke.KaraokeLine
import com.mocharealm.accompanist.lyrics.core.model.karaoke.KaraokeSyllable
import com.mocharealm.accompanist.lyrics.core.model.synced.SyncedLine
import kotlin.math.roundToInt

/** A line-timed line never holds the focus longer than this before the next line takes over. */
private const val LINE_SYNCED_MAX_FOCUS_HOLD_MS = 5_000L

/** How long the last line of a line-timed song stays focused. */
private const val LINE_SYNCED_TRAILING_LINE_DURATION_MS = 4_000L

/** Gap after a held line from which the pause between lines is shown instead of a longer hold. */
private const val LINE_SYNCED_BREAK_MS = 3_000L
private const val MIN_KARAOKE_SYLLABLE_DURATION_MS = 1
private const val SECOND_VOICE_AGENT = "v2"

private data class VoiceSplit(
    val lead: List<WordTimestamp>,
    val background: List<WordTimestamp>,
) {
    val isBackgroundOnly: Boolean get() = lead.isEmpty() && background.isNotEmpty()
    val isMixed: Boolean get() = lead.isNotEmpty() && background.isNotEmpty()
}

private fun splitVoices(words: List<WordTimestamp>?): VoiceSplit {
    val all = words.orEmpty()
    return VoiceSplit(lead = all.filter { !it.isBackground }, background = all.filter { it.isBackground })
}

internal fun alignmentOf(entry: LyricsEntry): KaraokeAlignment =
    if (entry.agent?.lowercase() == SECOND_VOICE_AGENT) KaraokeAlignment.End else KaraokeAlignment.Start

private fun hasTrueWordSync(entry: LyricsEntry): Boolean {
    val words = entry.words ?: return false
    return words.isNotEmpty() && words.any { !it.isLineTimed }
}

private fun Double.toMilliseconds(): Int = (this * 1000.0).roundToInt().coerceAtLeast(0)

private fun List<WordTimestamp>.toSyllables(phonetics: List<String?>): List<KaraokeSyllable> =
    mapIndexed { index, word ->
        val start = word.startTime.toMilliseconds()
        val nextStart = getOrNull(index + 1)?.startTime?.toMilliseconds()
        val rawEnd = word.endTime.toMilliseconds()
        val end = nextStart?.let { minOf(rawEnd, it) } ?: rawEnd
        KaraokeSyllable(
            content = if (word.hasTrailingSpace && index < lastIndex && !word.text.endsWith(' ')) word.text + " " else word.text,
            start = start,
            end = end.coerceAtLeast(start + MIN_KARAOKE_SYLLABLE_DURATION_MS),
            phonetic = phonetics.getOrNull(index),
        )
    }

/** True when at least one line of [entries] has a phonetic caption to show. */
internal fun hasPhonetics(entries: List<LyricsEntry>): Boolean =
    entries.any { !it.romanizedText.isNullOrBlank() || !it.romanizedWords.isNullOrEmpty() }

/** True when at least one line of [entries] has a translation to show. */
internal fun hasTranslations(entries: List<LyricsEntry>): Boolean = entries.any { !it.translatedText.isNullOrBlank() }

internal fun buildNatuneSyncedLyrics(entries: List<LyricsEntry>): SyncedLyrics {
    if (entries.isEmpty()) return SyncedLyrics(emptyList())
    val lines = mutableListOf<ISyncedLine>()
    entries.forEachIndexed { index, entry ->
        if (entry.time < 0L) return@forEachIndexed
        if (entry.text.isBlank() && entry.words.isNullOrEmpty()) return@forEachIndexed
        if (hasTrueWordSync(entry)) {
            val translation = entry.translatedText?.takeIf { it.isNotBlank() }
            val voices = splitVoices(entry.words)
            val alignment = alignmentOf(entry)
            val wordPhonetics = entry.romanizedWords.orEmpty().map { it.text.trim().takeIf { text -> text.isNotEmpty() } }
            val linePhonetic = entry.romanizedText?.takeIf { it.isNotBlank() && wordPhonetics.isEmpty() }
            if (voices.isBackgroundOnly || entry.isBackground || alignment == KaraokeAlignment.End) {
                val syllables = voices.background.ifEmpty { voices.lead }.toSyllables(emptyList())
                if (syllables.isEmpty()) return@forEachIndexed
                val start = syllables.first().start
                val end = syllables.last().end
                if (end > start) {
                    lines +=
                        KaraokeLine.AccompanimentKaraokeLine(
                            syllables = syllables,
                            translation = translation,
                            alignment = alignment,
                            start = start,
                            end = end,
                            phonetic = null,
                        )
                }
                return@forEachIndexed
            }
            val mainSyllables = voices.lead.toSyllables(wordPhonetics)
            if (mainSyllables.isEmpty()) return@forEachIndexed
            val lineStart = mainSyllables.first().start
            val lineEnd = mainSyllables.last().end
            if (lineEnd <= lineStart) return@forEachIndexed
            val accompaniment =
                if (voices.isMixed) {
                    val background = voices.background.toSyllables(emptyList())
                    val backgroundStart = background.first().start
                    val backgroundEnd = background.last().end
                    if (backgroundEnd > backgroundStart) {
                        listOf(
                            KaraokeLine.AccompanimentKaraokeLine(
                                syllables = background,
                                translation = null,
                                alignment = alignment,
                                start = backgroundStart,
                                end = backgroundEnd,
                                phonetic = null,
                            ),
                        )
                    } else {
                        null
                    }
                } else {
                    null
                }
            lines +=
                KaraokeLine.MainKaraokeLine(
                    syllables = mainSyllables,
                    translation = translation,
                    alignment = alignment,
                    start = lineStart,
                    end = lineEnd,
                    phonetic = linePhonetic,
                    accompanimentLines = accompaniment,
                )
        } else {
            val next = entries.getOrNull(index + 1)
            val lineEnd =
                if (next != null && next.time > entry.time) {
                    val handOver = entry.time + LINE_SYNCED_MAX_FOCUS_HOLD_MS
                    if (next.time - handOver >= LINE_SYNCED_BREAK_MS) handOver.toInt() else next.time.toInt()
                } else {
                    (entry.endTime ?: (entry.time + LINE_SYNCED_TRAILING_LINE_DURATION_MS)).toInt()
                }
            val start = entry.time.toInt()
            lines +=
                SyncedLine(
                    content = entry.text,
                    translation = entry.translatedText?.takeIf { it.isNotBlank() },
                    start = start,
                    end = lineEnd.coerceAtLeast(start),
                    phonetic = entry.romanizedText?.takeIf { it.isNotBlank() },
                )
        }
    }
    return SyncedLyrics(lines = lines)
}
