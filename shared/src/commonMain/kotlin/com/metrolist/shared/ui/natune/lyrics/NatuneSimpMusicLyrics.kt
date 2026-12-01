/*
 * Natune (2026)
 * GPL-3.0 License | Contributors: see git history
 *
 * Natune's SimpMusic lyrics mode: a plain list in which the sung line grows and brightens, words
 * of a word-timed line take the bright colour as they are reached, and the list follows playback
 * until the reader drags it, then waits a few seconds before it follows again.
 */

package com.metrolist.shared.ui.natune.lyrics

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.api.lyrics.lyricsTimingKind
import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.model.LyricsTimingKind
import com.metrolist.shared.playback.PlaybackSeekSource
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.natune.kit.natuneLyricsViewportFade
import kotlin.math.abs
import kotlin.time.TimeMark
import kotlin.time.TimeSource

private val DimLine = Color.LightGray.copy(alpha = 0.35f)
private const val MANUAL_SCROLL_HOLD_SECONDS = 4
private const val DEFAULT_LINE_SPACING = 1.3f
private const val LRC_LEAD_MS = 300L
private const val CURRENT_FRACTION = 1f
private const val INACTIVE_FRACTION = 0.82f
private const val INACTIVE_ALPHA = 0.45f
private const val RTL_FIRST = 0x0590
private const val RTL_LAST = 0x08FF
private val SEEK_SOURCE = PlaybackSeekSource("lyrics")

private fun pendingWordColor(inactive: Color): Color = inactive.copy(alpha = (inactive.alpha * 2f).coerceAtMost(1f))

private fun isRtlText(text: String): Boolean = text.firstOrNull { it.isLetter() }?.code?.let { it in RTL_FIRST..RTL_LAST } == true

private fun TextStyle.forLyricsText(text: String): TextStyle =
    copy(
        textDirection = if (isRtlText(text)) TextDirection.Rtl else TextDirection.Ltr,
        textAlign = if (isRtlText(text)) TextAlign.Right else TextAlign.Left,
    )

@Composable
internal fun NatuneSimpMusicLyrics(
    input: NatuneLyricsInput,
    modifier: Modifier = Modifier,
) {
    if (NatuneLyricsMessage(input, modifier)) return
    val settings = Settings.shared
    val entries = input.lyrics
    val isSynced = remember(entries) { entries.any { it.time >= 0L } && lyricsTimingKind(entries) != LyricsTimingKind.UNSYNCED }
    val wordSynced = remember(entries) { lyricsTimingKind(entries) == LyricsTimingKind.WORD_SYNCED }
    val currentColor = input.textColor
    val inactiveColor = currentColor.copy(alpha = INACTIVE_ALPHA).takeIf { currentColor != Color.Unspecified } ?: DimLine
    val songKey = remember(entries) { entries.firstOrNull()?.time to entries.size }
    val clock = rememberNatuneLyricsClock(input, if (wordSynced) 0L else LRC_LEAD_MS, songKey)
    val position = clock()
    val currentIndex = if (isSynced) entries.indexOfLast { it.time in 0..position } else -1

    val listState = rememberLazyListState()
    val dragged by listState.interactionSource.collectIsDraggedAsState()
    var holdMark by remember { mutableStateOf<TimeMark?>(null) }
    var holding by remember { mutableStateOf(false) }
    LaunchedEffect(dragged) {
        if (dragged) {
            holding = true
            holdMark = null
        } else if (holding) {
            holdMark = TimeSource.Monotonic.markNow()
        }
    }

    fun manualHoldActive(): Boolean {
        if (dragged) return true
        val mark = holdMark ?: return false
        val active = mark.elapsedNow().inWholeSeconds < MANUAL_SCROLL_HOLD_SECONDS
        if (!active) holding = false
        return active
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val topPad = maxHeight * 0.32f
        val bottomPad = maxHeight * 0.5f
        val density = LocalDensity.current
        var placed by remember(entries) { mutableStateOf(false) }
        LaunchedEffect(entries) {
            snapshotFlow { currentIndex }.collect { target ->
                if (target !in entries.indices || manualHoldActive()) return@collect
                if (!placed) {
                    listState.scrollToItem(target)
                    placed = true
                    return@collect
                }
                val visible = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == target }
                if (visible == null) {
                    listState.scrollToItem(target)
                } else {
                    val delta = visible.offset - with(density) { topPad.roundToPx() }
                    if (delta !=
                        0
                    ) {
                        listState.animateScrollBy(
                            delta.toFloat(),
                            tween((120 + abs(delta)).coerceAtMost(350), easing = FastOutSlowInEasing),
                        )
                    }
                }
            }
        }
        val spacing = (settings.natuneLyricsLineSpacing / DEFAULT_LINE_SPACING * 12f).dp
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = topPad, bottom = bottomPad, start = 24.dp, end = 24.dp),
            modifier = Modifier.fillMaxSize().natuneLyricsViewportFade(),
        ) {
            itemsIndexed(entries) { index, entry ->
                SimpMusicLine(
                    entry = entry,
                    isCurrent = index == currentIndex,
                    baseSizeSp = settings.natuneLyricsFontSize,
                    currentColor = currentColor,
                    inactiveColor = inactiveColor,
                    position = clock,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { if (entry.time >= 0L) input.onSeek(entry.time, SEEK_SOURCE) },
                                onLongClick = { input.selectEntry(entry) },
                            ).padding(vertical = spacing),
                )
            }
        }
    }
}

@Composable
private fun SimpMusicLine(
    entry: LyricsEntry,
    isCurrent: Boolean,
    baseSizeSp: Float,
    currentColor: Color,
    inactiveColor: Color,
    position: () -> Int,
    modifier: Modifier = Modifier,
) {
    val settings = Settings.shared
    val original = entry.text.ifBlank { "♪" }
    val romanized = entry.romanizedText?.takeIf { settings.natuneLyricsShowRomanization && it.isNotBlank() }
    val displayText = romanized ?: original
    val sizeFraction by animateFloatAsState(
        targetValue = if (isCurrent) CURRENT_FRACTION else INACTIVE_FRACTION,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "simpMusicLineSize",
    )
    val lineColor by animateColorAsState(
        targetValue = if (isCurrent) currentColor else inactiveColor,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "simpMusicLineColor",
    )
    val style =
        MaterialTheme.typography.headlineMedium.copy(
            fontSize = (baseSizeSp * sizeFraction).sp,
            lineHeight = (baseSizeSp * sizeFraction).sp * 1.25f,
            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
        )
    val translation = entry.translatedText?.takeIf { isCurrent && settings.natuneLyricsShowTranslation && it.isNotBlank() }
    val words = remember(entry) { entry.words.orEmpty().filter { !it.isBackground } }
    val wordTimed = settings.natuneLyricsWordByWordEnabled && isCurrent && words.any { !it.isLineTimed }
    Column(modifier = modifier) {
        if (!wordTimed) {
            Text(text = displayText, style = style.forLyricsText(displayText), color = lineColor)
        } else {
            val sungThrough = words.indexOfLast { (it.startTime * 1000.0).toLong() <= position() }
            val shown =
                remember(words, entry.romanizedWords, romanized) {
                    val roman = entry.romanizedWords.orEmpty().takeIf { romanized != null && it.size == words.size }
                    words.mapIndexed { index, word ->
                        (roman?.get(index)?.text ?: word.text) + if (word.hasTrailingSpace && index < words.lastIndex) " " else ""
                    }
                }
            val annotated =
                remember(shown, sungThrough, currentColor, inactiveColor) {
                    buildAnnotatedString {
                        shown.forEachIndexed { index, piece ->
                            val start = length
                            append(piece)
                            addStyle(
                                SpanStyle(color = if (index <= sungThrough) currentColor else pendingWordColor(inactiveColor)),
                                start,
                                length,
                            )
                        }
                    }
                }
            Text(text = annotated, style = style.forLyricsText(annotated.text), color = currentColor, modifier = Modifier.fillMaxWidth())
        }
        if (translation != null) {
            Text(
                text = translation,
                style = MaterialTheme.typography.bodyMedium.forLyricsText(translation),
                color = lineColor.copy(alpha = 0.72f),
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}
