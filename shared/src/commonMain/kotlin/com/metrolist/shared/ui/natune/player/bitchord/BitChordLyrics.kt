/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * Bitchord player style — lyrics model and the collapsed-player lyric strip, ported from BitChord
 * (https://github.com/kushagrasinghx/BitChord): the LyricLine model and the lyric composables of
 * NowPlayingScreen.kt (rememberLyricClock, SweptLyricLine, glowAt, sweepTo, CurrentLyricLine,
 * LyricsUnavailableLine, LyricsLoadingLine). The full lyrics window opens the app's own lyrics view.
 * Kotlin Multiplatform port for Natune: the model is mapped from the shared [LyricsEntry].
 */

package com.metrolist.shared.ui.natune.player.bitchord

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.bitchord_instrumental
import com.metrolist.shared.generated.resources.bitchord_lyrics_not_available
import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.ui.natune.kit.INLINE_LYRIC_LINES_PER_PAGE
import com.metrolist.shared.ui.natune.kit.InlineLyricTimedWord
import com.metrolist.shared.ui.natune.kit.inlineLyricChunkIndexAt
import com.metrolist.shared.ui.natune.kit.inlineLyricChunkText
import com.metrolist.shared.ui.natune.kit.inlineLyricChunkWordText
import com.metrolist.shared.ui.natune.kit.rememberMeasuredInlineLyricPages
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.exp

/**
 * One word of a line, with the stretch of the song it is sung over. Syllables are merged back into
 * whole words: a highlight that ran across "e" and "nough" separately reads as a stutter.
 */
data class LyricWord(
    val startMs: Long,
    val endMs: Long,
    val text: String,
)

/** One synced line. A blank [text] is an instrumental stretch. */
data class LyricLine(
    val timeMs: Long,
    val text: String,
    val words: List<LyricWord> = emptyList(),
    val sungUntilMs: Long? = null,
    val background: LyricLine? = null,
    val translation: String? = null,
    val providerRomanizedText: String? = null,
) {
    val isGap: Boolean get() = text.isEmpty()

    val isWordSynced: Boolean get() = words.isNotEmpty()

    /** Whether anything told us when the singing stops, rather than only when it starts. */
    val hasKnownEnd: Boolean get() = words.isNotEmpty() || sungUntilMs != null

    /** When the last word finishes, counting the answering vocal, which often holds past the lead. */
    val endMs: Long
        get() {
            val lead = words.lastOrNull()?.endMs ?: sungUntilMs ?: timeMs
            return maxOf(lead, background?.endMs ?: lead)
        }

    /** How far through the line the singing has got, as a fractional index into [text]. */
    fun revealedChars(positionMs: Long): Float {
        if (words.isEmpty()) return if (positionMs >= timeMs) text.length.toFloat() else 0f
        var offset = 0
        words.forEachIndexed { index, word ->
            // Built by walking rather than searching, so a word repeated in the line still lines up.
            val start = text.indexOf(word.text, offset).takeIf { it >= 0 } ?: offset
            val end = start + word.text.length
            if (positionMs < word.startMs) return start.toFloat()
            if (positionMs < word.endMs) {
                val span = (word.endMs - word.startMs).coerceAtLeast(1L)
                val through = (positionMs - word.startMs).toFloat() / span
                return start + through * word.text.length
            }
            // Past this word: the trailing space fills over the pause before the next one.
            val next = words.getOrNull(index + 1)
            if (next != null && positionMs < next.startMs) {
                val gapStart = text.indexOf(next.text, end).takeIf { it >= 0 } ?: end
                val pause = (next.startMs - word.endMs).coerceAtLeast(1L)
                val through = (positionMs - word.endMs).toFloat() / pause
                return end + through * (gapStart - end)
            }
            offset = end
        }
        return text.length.toFloat()
    }

    /** How much bloom the word being sung has earned, 0..1. */
    fun glowIntensity(positionMs: Long): Float {
        val word = words.firstOrNull { positionMs < it.endMs } ?: return 0f
        if (positionMs < word.startMs) return 0f
        val held = (word.endMs - word.startMs).coerceAtLeast(1L)
        val through = ((positionMs - word.startMs).toFloat() / held).coerceIn(0f, 1f)
        val envelope =
            when {
                through < GLOW_ATTACK -> through / GLOW_ATTACK
                through > 1f - GLOW_RELEASE -> (1f - through) / GLOW_RELEASE
                else -> 1f
            }
        val pace = ((held - GLOW_FAST_MS).toFloat() / (GLOW_SLOW_MS - GLOW_FAST_MS)).coerceIn(0f, 1f)
        return (GLOW_FLOOR + (1f - GLOW_FLOOR) * pace) * envelope.coerceIn(0f, 1f)
    }
}

private const val GLOW_FAST_MS = 130L
private const val GLOW_SLOW_MS = 800L
private const val GLOW_FLOOR = 0.22f
private const val GLOW_ATTACK = 0.18f
private const val GLOW_RELEASE = 0.38f
private const val STRIP_LINES = INLINE_LYRIC_LINES_PER_PAGE

/**
 * Converts the shared [LyricsEntry] list (word timings in seconds) into BitChord's [LyricLine]
 * list (everything in ms), splitting the background-vocal words into their own answering line.
 */
internal fun List<LyricsEntry>.toBitChordLyrics(): List<LyricLine> =
    map { entry ->
        val lead = mutableListOf<LyricWord>()
        val backing = mutableListOf<LyricWord>()
        entry.words.orEmpty().forEach { word ->
            val w =
                LyricWord(
                    startMs = (word.startTime * 1000.0).toLong(),
                    endMs = (word.endTime * 1000.0).toLong(),
                    text = word.text.trim(),
                )
            if (word.isBackground) backing += w else lead += w
        }
        LyricLine(
            timeMs = entry.time,
            text = entry.text,
            words = lead,
            sungUntilMs = entry.endTime?.takeIf { it > entry.time },
            background =
                backing.takeIf { it.isNotEmpty() }?.let { words ->
                    LyricLine(timeMs = words.first().startMs, text = words.joinToString(" ") { it.text }, words = words)
                },
            translation = entry.translatedText,
            providerRomanizedText = entry.romanizedText,
        )
    }

/** The song position, ticking every frame while [isPlaying]. */
@Composable
internal fun rememberLyricClock(
    positionMs: Long,
    isPlaying: Boolean,
): MutableLongState {
    val clock = remember { mutableLongStateOf(positionMs) }
    LaunchedEffect(positionMs, isPlaying) {
        clock.longValue = positionMs
        if (!isPlaying) return@LaunchedEffect
        var previousFrame = withFrameMillis { it }
        while (true) {
            withFrameMillis { frame ->
                clock.longValue += frame - previousFrame
                previousFrame = frame
            }
        }
    }
    return clock
}

private const val BITCHORD_LYRIC_RISE_RESPONSE_SEC = 1.4f
private const val BITCHORD_LYRIC_LIFT_EM = 0.055f

/** A lyric line with the sung part lit, the rest dimmed, and the boundary travelling with the vocal. */
@Composable
internal fun SweptLyricLine(
    line: LyricLine,
    clock: MutableLongState,
    style: TextStyle,
    dimAlpha: Float,
    modifier: Modifier = Modifier,
    minLines: Int = 1,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    glowAlpha: Float = 0f,
    glowRadius: Dp = GLOW_RADIUS,
    glowRoom: Dp = 0.dp,
) {
    var layout by remember(line) { mutableStateOf<TextLayoutResult?>(null) }
    val room = if (glowRoom > 0.dp) Modifier.padding(glowRoom) else Modifier
    val sweep =
        Modifier.drawWithContent {
            val position = clock.longValue
            when {
                position >= line.endMs -> drawContent()
                position <= line.timeMs -> Unit
                else -> layout?.let { sweepTo(it, line.revealedChars(position)) }
            }
        }

    Box(
        modifier.graphicsLayer {
            val pos = clock.longValue
            translationY =
                if (pos <= line.timeMs || pos >= line.endMs || !style.fontSize.isSp) {
                    0f
                } else {
                    val sinceStart = (pos - line.timeMs) / 1000f
                    val phase = 2f * PI.toFloat() * sinceStart / BITCHORD_LYRIC_RISE_RESPONSE_SEC
                    val rise = (1f - (1f + phase) * exp(-phase)).coerceIn(0f, 1f)
                    -BITCHORD_LYRIC_LIFT_EM * style.fontSize.toPx() * rise
                }
        },
    ) {
        Text(
            text = line.text,
            style = style,
            color = Color.White.copy(alpha = dimAlpha),
            minLines = minLines,
            maxLines = maxLines,
            overflow = overflow,
            onTextLayout = { layout = it },
            modifier = room,
        )
        if (glowAlpha > 0.01f) {
            Text(
                text = line.text,
                style = style,
                color = Color.White,
                minLines = minLines,
                maxLines = maxLines,
                overflow = overflow,
                modifier =
                    Modifier
                        .graphicsLayer { alpha = glowAlpha * line.glowIntensity(clock.longValue) }
                        .blur(glowRadius, BlurredEdgeTreatment.Unbounded)
                        .then(room)
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            val measured = layout ?: return@drawWithContent
                            val position = clock.longValue
                            glowAt(measured, line.revealedChars(position), line.glowIntensity(position))
                        },
            )
        }
        Text(
            text = line.text,
            style = style,
            color = Color.White,
            minLines = minLines,
            maxLines = maxLines,
            overflow = overflow,
            modifier = room.then(sweep),
        )
    }
}

/** Draws this text clipped to a band trailing the sweep's leading edge — the word being sung. */
private fun ContentDrawScope.glowAt(
    layout: TextLayoutResult,
    revealedChars: Float,
    intensity: Float,
) {
    val length = layout.layoutInput.text.length
    if (length == 0 || revealedChars <= 0f || intensity <= 0f) return
    val edge = revealedChars.coerceIn(0f, length.toFloat())
    val visualLine = layout.getLineForOffset(edge.toInt().coerceIn(0, length - 1))
    val lineStart = layout.getLineStart(visualLine)
    val lineEnd = layout.getLineEnd(visualLine, visibleEnd = true)
    val right = horizontalAt(layout, edge.coerceIn(lineStart.toFloat(), lineEnd.toFloat()), lineStart, lineEnd)
    val trail = GLOW_TRAIL.toPx() * (GLOW_TRAIL_FLOOR + (1f - GLOW_TRAIL_FLOOR) * intensity)
    val left = (right - trail).coerceAtLeast(layout.getLineLeft(visualLine))
    if (right <= left) return
    clipRect(left = left, top = layout.getLineTop(visualLine), right = right, bottom = layout.getLineBottom(visualLine)) {
        this@glowAt.drawContent()
    }
    // Full strength at the leading edge, ebbing away behind it, so the band has no hard back edge.
    drawRect(
        brush =
            Brush.horizontalGradient(
                0f to Color.Transparent,
                0.45f to Color.White.copy(alpha = 0.22f),
                1f to Color.White,
                startX = left,
                endX = right,
            ),
        blendMode = BlendMode.DstIn,
    )
}

/** Where a fractional character index sits across a visual line, in pixels. */
private fun horizontalAt(
    layout: TextLayoutResult,
    chars: Float,
    lineStart: Int,
    lineEnd: Int,
): Float {
    val index = chars.toInt().coerceIn(lineStart, lineEnd)
    val here = layout.getHorizontalPosition(index, usePrimaryDirection = true)
    val next = layout.getHorizontalPosition((index + 1).coerceAtMost(lineEnd), usePrimaryDirection = true)
    return here + (next - here) * (chars - index)
}

/** Draws this text clipped to its first [revealedChars] characters. */
private fun ContentDrawScope.sweepTo(
    layout: TextLayoutResult,
    revealedChars: Float,
) {
    if (revealedChars <= 0f) return
    if (revealedChars >= layout.layoutInput.text.length) {
        drawContent()
        return
    }
    for (visualLine in 0 until layout.lineCount) {
        val start = layout.getLineStart(visualLine)
        if (revealedChars <= start) return
        val end = layout.getLineEnd(visualLine, visibleEnd = true)
        val isRtl = layout.getParagraphDirection(start) == ResolvedTextDirection.Rtl
        val edge =
            if (revealedChars >= end) {
                if (isRtl) layout.getLineLeft(visualLine) else layout.getLineRight(visualLine)
            } else {
                horizontalAt(layout, revealedChars, start, end)
            }
        clipRect(
            left = if (isRtl) edge else layout.getLineLeft(visualLine),
            top = layout.getLineTop(visualLine),
            right = if (isRtl) layout.getLineRight(visualLine) else edge,
            bottom = layout.getLineBottom(visualLine),
        ) {
            this@sweepTo.drawContent()
        }
    }
}

/** The single lyric line above the scrubber. */
@Composable
internal fun CurrentLyricLine(
    lines: List<LyricLine>,
    trackKey: Any,
    positionMs: Long,
    isPlaying: Boolean,
    durationMs: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    synced: Boolean = true,
) {
    val clock = rememberLyricClock(positionMs, isPlaying)
    val index by remember(lines, synced) {
        derivedStateOf { if (!synced) 0 else lines.indexOfLast { it.timeMs <= clock.longValue } }
    }
    val current = lines.getOrNull(index)
    // Before the first line, and through instrumental breaks, show the note.
    val instrumental = synced && (current == null || current.isGap)
    val firstSung = remember(lines) { lines.indexOfFirst { !it.isGap } }
    val intro = instrumental && firstSung >= 0 && index < firstSung
    val introLine = stringResource(remember(trackKey) { INTRO_LINES.random() })
    val instrumentalMark = stringResource(Res.string.bitchord_instrumental)
    val text =
        when {
            intro -> introLine
            instrumental -> instrumentalMark
            else -> current?.text.orEmpty()
        }
    val lyricStyle = MaterialTheme.typography.titleMedium
    val swept = current?.takeIf { !instrumental && it.isWordSynced }
    val timedWords =
        remember(swept?.words) {
            swept?.words.orEmpty().map { word -> InlineLyricTimedWord(text = word.text, startMs = word.startMs, endMs = word.endMs) }
        }
    val cueStartMs = current?.timeMs ?: 0L
    val cueEndMs =
        lines.getOrNull(index + 1)?.timeMs
            ?: current?.sungUntilMs?.takeIf { it > cueStartMs }
            ?: current
                ?.words
                ?.lastOrNull()
                ?.endMs
                ?.takeIf { it > cueStartMs }
            ?: durationMs.takeIf { it > cueStartMs }
            ?: (cueStartMs + 4_000L)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onClick)
                .padding(vertical = 4.dp)
                .graphicsLayer {
                    if (!synced || instrumental) {
                        // Nothing is being sung; hold it steady rather than fading.
                        alpha = 0.5f
                        return@graphicsLayer
                    }
                    val start = lines.getOrNull(index)?.timeMs ?: 0L
                    val end = lines.getOrNull(index + 1)?.timeMs ?: durationMs.takeIf { it > start } ?: (start + 4_000L)
                    val fade = ((end - start) * LYRIC_FADE_FRACTION).coerceIn(LYRIC_FADE_MIN_MS, LYRIC_FADE_MAX_MS)
                    val remaining = (end - clock.longValue).toFloat()
                    alpha = 0.78f * (remaining / fade).coerceIn(0f, 1f)
                },
    ) {
        if (instrumental) {
            Icon(imageVector = BitChordIcons.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            val pages =
                rememberMeasuredInlineLyricPages(
                    text = text,
                    words = timedWords,
                    linesPerPage = INLINE_LYRIC_LINES_PER_PAGE,
                    cueStartMs = cueStartMs,
                    cueEndMs = cueEndMs,
                    style = lyricStyle,
                    maxWidth = maxWidth,
                )
            val chunk = pages.chunks.getOrNull(inlineLyricChunkIndexAt(pages.chunks, clock.longValue))
            if (chunk != null) {
                val chunkText = inlineLyricChunkText(text, chunk)
                if (swept != null) {
                    val pageWords =
                        pages.wordRanges.mapNotNull { wordRange ->
                            val word = swept.words.getOrNull(wordRange.wordIndex) ?: return@mapNotNull null
                            val pageWordText = inlineLyricChunkWordText(text, chunk, wordRange) ?: return@mapNotNull null
                            word.copy(text = pageWordText)
                        }
                    SweptLyricLine(
                        line = swept.copy(timeMs = chunk.startMs, text = chunkText, words = pageWords),
                        clock = clock,
                        style = lyricStyle,
                        dimAlpha = UNSUNG_ALPHA_STRIP,
                        minLines = STRIP_LINES,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Text(
                        text = chunkText,
                        style = lyricStyle,
                        color = Color.White,
                        minLines = STRIP_LINES,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        Spacer(Modifier.width(6.dp))
        // Disclosure hint: this strip opens the full lyrics page.
        Icon(
            imageVector = BitChordIcons.ChevronRight,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.5f),
            modifier = Modifier.size(14.dp),
        )
    }
}

/** Stands in for [CurrentLyricLine] once a lookup came back empty: shown a few seconds, then faded. */
@Composable
internal fun LyricsUnavailableLine(
    trackKey: Any,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    var visible by remember(trackKey) { mutableStateOf(true) }
    LaunchedEffect(trackKey) {
        delay(LYRICS_UNAVAILABLE_HOLD_MS)
        visible = false
    }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 0.55f else 0f,
        animationSpec = tween(durationMillis = LYRICS_UNAVAILABLE_FADE_MS),
        label = "lyricsUnavailableAlpha",
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .clip(RoundedCornerShape(8.dp))
                .let { if (onClick != null) it.clickable(onClick = onClick) else it }
                .padding(vertical = 4.dp),
    ) {
        Text(
            text = stringResource(Res.string.bitchord_lyrics_not_available),
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            minLines = STRIP_LINES,
            maxLines = STRIP_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false).graphicsLayer { this.alpha = alpha },
        )
        if (onClick != null) {
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = BitChordIcons.ChevronRight,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.5f),
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

/** Stands in for [CurrentLyricLine] while a lookup is still in flight. */
@Composable
internal fun LyricsLoadingLine(
    trackKey: Any,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val text = stringResource(remember(trackKey) { LYRICS_LOADING_LINES.random() })
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .clip(RoundedCornerShape(8.dp))
                .let { if (onClick != null) it.clickable(onClick = onClick) else it }
                .padding(vertical = 4.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White.copy(alpha = 0.55f),
            minLines = STRIP_LINES,
            maxLines = STRIP_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (onClick != null) {
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = BitChordIcons.ChevronRight,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.5f),
                modifier = Modifier.size(14.dp),
            )
        }
    }
}
