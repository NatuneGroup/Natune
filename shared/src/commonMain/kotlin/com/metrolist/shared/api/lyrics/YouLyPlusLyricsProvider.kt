/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * YouLyPlus lyrics (Natune's lyrics submodule): word-timed lines from the KPoE v2 API, whose
 * syllable fragments are merged back into words, with the gaps between words taken from the line's
 * own text where it lines up.
 */

package com.metrolist.shared.api.lyrics

import com.metrolist.shared.model.AgentType
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.prepareGet
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.TimeMark
import kotlin.time.TimeSource

@Serializable
private data class YouLyPlusResponse(
    val type: String? = null,
    val lyrics: List<YouLyPlusLine> = emptyList(),
)

@Serializable
private data class YouLyPlusLine(
    val time: Long? = null,
    val duration: Long? = null,
    val text: String? = null,
    val syllabus: List<YouLyPlusSyllable>? = null,
)

@Serializable
private data class YouLyPlusSyllable(
    val time: Long? = null,
    val duration: Long? = null,
    val text: String? = null,
    val isBackground: Boolean = false,
)

private data class YouLyPlusPiece(
    val trimmed: String,
    val hasTrailingSpace: Boolean,
    val startMs: Long,
    val durationMs: Long,
    val index: Int,
)

class YouLyPlusLyricsProvider(
    private val httpClient: HttpClient,
) {
    private val json =
        Json {
            isLenient = true
            ignoreUnknownKeys = true
            coerceInputValues = true
        }
    private var rateLimitedSince: TimeMark? = null

    suspend fun getLyrics(
        title: String,
        artist: String,
        duration: Long?,
        album: String? = null,
    ): String? {
        val cleanTitle = title.trim()
        val cleanArtist = artist.trim()
        if (cleanTitle.isBlank() || cleanArtist.isBlank()) return null
        if (rateLimitedSince?.let { it.elapsedNow().inWholeMilliseconds < RATE_LIMIT_COOLDOWN_MS } == true) return null
        val durationSeconds = duration?.let { (it / 1000).toInt() } ?: -1
        for (baseUrl in MIRRORS) {
            val body =
                try {
                    httpClient
                        .prepareGet(baseUrl + LYRICS_PATH) {
                            expectMissingLyrics()
                            header("Accept", "application/json")
                            parameter("title", cleanTitle)
                            parameter("artist", cleanArtist)
                            album?.trim()?.takeIf { it.isNotBlank() }?.let { parameter("album", it) }
                            if (durationSeconds > 0) parameter("duration", durationSeconds)
                        }.readLyricsText()
                } catch (error: LyricsHttpStatusException) {
                    if (error.statusCode == HttpStatusCode.TooManyRequests.value) {
                        rateLimitedSince = TimeSource.Monotonic.markNow()
                        return null
                    }
                    continue
                }
            if (body.isNullOrBlank()) continue
            val response = runCatching { json.decodeFromString<YouLyPlusResponse>(body) }.getOrNull() ?: continue
            toMlx(response, cleanTitle, cleanArtist)?.let { return it }
        }
        return null
    }

    private fun toMlx(
        response: YouLyPlusResponse,
        title: String,
        artist: String,
    ): String? {
        val timed = response.lyrics.filter { it.time != null }
        if (timed.isEmpty()) return null
        val builder =
            MlxBuilder()
                .meta("YouLyPlus")
                .song(title = title, artist = artist)
                .agent("v1", AgentType.PERSON)
        var any = false
        timed.forEach { line ->
            val start = line.time ?: return@forEach
            val lineEnd = start + (line.duration ?: 0L).coerceAtLeast(0L)
            val syllables = line.syllabus.orEmpty().filter { !it.text.isNullOrBlank() && it.time != null }
            if (response.type.equals("Word", ignoreCase = true) && syllables.isNotEmpty()) {
                val words = buildWords(syllables, alignedGaps(line.text.orEmpty(), syllables), lineEnd)
                if (words.isNotEmpty()) {
                    builder.line(start, maxOf(lineEnd, words.last().endMs), "v1", words)
                    any = true
                    return@forEach
                }
            }
            val text = line.text.orEmpty().trim()
            if (text.isNotBlank()) {
                if (lineEnd > start) builder.line(start, lineEnd, text, "v1") else builder.line(start, text)
                any = true
            }
        }
        return builder.build().takeIf { any }
    }

    /** Words for one line, merging syllable fragments of the same word ("e" + "nough" is "enough"). */
    private fun buildWords(
        syllables: List<YouLyPlusSyllable>,
        gaps: List<String>?,
        lineEndMs: Long,
    ): List<MlxWord> {
        val pieces =
            syllables.mapIndexedNotNull { index, syllable ->
                val time = syllable.time ?: return@mapIndexedNotNull null
                val text = syllable.text.orEmpty()
                YouLyPlusPiece(
                    trimmed = text.trim(),
                    hasTrailingSpace = text.lastOrNull()?.isWhitespace() == true,
                    startMs = time,
                    durationMs = syllable.duration ?: 0L,
                    index = index,
                )
            }
        if (pieces.isEmpty()) return emptyList()
        val groups = mutableListOf<MutableList<YouLyPlusPiece>>()
        pieces.forEach { piece ->
            val last = groups.lastOrNull()?.lastOrNull()
            if (last == null || boundaryAfter(last, gaps)) groups.add(mutableListOf(piece)) else groups.last().add(piece)
        }
        return groups.mapIndexed { groupIndex, group ->
            val first = group.first()
            val last = group.last()
            val lastEnd =
                if (last.durationMs > 0L) {
                    last.startMs + last.durationMs
                } else {
                    pieces.firstOrNull { it.index > last.index }?.startMs?.takeIf { it > last.startMs }
                        ?: lineEndMs.takeIf { it > last.startMs }
                        ?: (last.startMs + DEFAULT_WORD_DURATION_MS)
                }
            val end = maxOf(lastEnd, first.startMs + MIN_WORD_DURATION_MS)
            MlxWord(
                text = group.joinToString("") { it.trimmed },
                startMs = first.startMs,
                endMs = end,
                hasTrailingSpace = groupIndex < groups.lastIndex && boundaryAfter(last, gaps),
            )
        }
    }

    /** A word ends after [piece] where the line's own text has whitespace; without alignment, where the fragment itself ends in a space. */
    private fun boundaryAfter(
        piece: YouLyPlusPiece,
        gaps: List<String>?,
    ): Boolean {
        val gap = gaps?.getOrNull(piece.index)
        return if (gap != null) gap.isNotEmpty() else piece.hasTrailingSpace
    }

    /**
     * The separator after each syllable, taken by aligning the syllables' text against the line's own
     * text; null when they do not reconstruct it (punctuation drift, missing entries).
     */
    private fun alignedGaps(
        lineText: String,
        syllables: List<YouLyPlusSyllable>,
    ): List<String>? {
        if (lineText.isBlank()) return null
        val gapsBefore = ArrayList<String>(lineText.length)
        val squashed = StringBuilder(lineText.length)
        var pendingGap = ""
        for (char in lineText) {
            if (char.isWhitespace()) {
                pendingGap += char
            } else {
                gapsBefore.add(pendingGap)
                squashed.append(char)
                pendingGap = ""
            }
        }
        val tokens = syllables.map { it.text.orEmpty().filterNot(Char::isWhitespace) }
        val joined = tokens.joinToString("")
        if (joined.isEmpty() || joined.length != squashed.length || !squashed.toString().equals(joined, ignoreCase = true)) return null
        val separators = ArrayList<String>(syllables.size)
        var consumed = 0
        for (index in tokens.indices) {
            consumed += tokens[index].length
            if (index == tokens.lastIndex) {
                separators.add("")
                continue
            }
            val gap = if (consumed < gapsBefore.size) gapsBefore[consumed] else ""
            separators.add(if (gap.isEmpty()) "" else " ")
        }
        return separators
    }

    private companion object {
        const val LYRICS_PATH = "v2/lyrics/get"
        const val MIN_WORD_DURATION_MS = 40L
        const val DEFAULT_WORD_DURATION_MS = 600L
        const val RATE_LIMIT_COOLDOWN_MS = 60_000L

        // Ordered by observed reliability, as the Natune lyrics submodule lists them.
        val MIRRORS =
            listOf(
                "https://lyricsplus.binimum.org/",
                "https://lyricsplus.prjktla.my.id/",
                "https://lyricsplus.prjktla.workers.dev/",
            )
    }
}
