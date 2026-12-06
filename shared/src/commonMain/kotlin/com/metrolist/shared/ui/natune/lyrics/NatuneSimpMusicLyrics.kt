/*
 * Adapted from SimpMusic (maxrave-dev/SimpMusic, 0b90d7b), GPL-3.0.
 * Sources: ui/component/LyricsView.kt, ui/component/LyricText.kt and extension/UIExt.kt.
 */

package com.metrolist.shared.ui.natune.lyrics

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.api.lyrics.LyricsUtils
import com.metrolist.shared.api.lyrics.lyricsTimingKind
import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.model.LyricsTimingKind
import com.metrolist.shared.model.WordTimestamp
import com.metrolist.shared.playback.PlaybackSeekSource
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.focusOutline
import com.metrolist.shared.ui.natune.kit.natuneLyricsViewportFade
import com.metrolist.shared.ui.natune.kit.natuneMotionEnabled
import com.metrolist.shared.ui.natune.lyrics.engine.LyricsSweepGeometry
import com.metrolist.shared.ui.natune.lyrics.engine.UnicodeBidi
import com.metrolist.shared.ui.theme.natunePoppinsFontFamily
import com.metrolist.shared.ui.utils.nativeBlurCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.abs

private const val FOLLOW_DELAY_MS = 4_000L
private const val INTERLUDE_GAP_MS = 3_000L
private const val INTERLUDE_DOTS = 3
private const val INTERLUDE_DOT = "\u2022"
private val SEEK_SOURCE = PlaybackSeekSource("lyrics")

private data class SimpMusicLyric(
    val entry: LyricsEntry,
    val originalIndex: Int?,
)

private fun buildSimpMusicLyrics(
    entries: List<LyricsEntry>,
    wordSynced: Boolean,
): List<SimpMusicLyric> =
    buildList {
        entries.forEachIndexed { index, entry ->
            if (entry.text.isNotBlank() || !entry.backgroundText.isNullOrBlank()) add(SimpMusicLyric(entry, index))
            if (!wordSynced) return@forEachIndexed
            val nextStart = entries.getOrNull(index + 1)?.time ?: return@forEachIndexed
            val lastWord = entry.words.orEmpty().lastOrNull { !it.isBackground && !it.isLineTimed } ?: return@forEachIndexed
            val dotsStart = maxOf((lastWord.startTime * 1000).toLong() + INTERLUDE_GAP_MS, (lastWord.endTime * 1000).toLong())
            if (nextStart <= dotsStart || entry.time < 0) return@forEachIndexed
            val dotLength = (nextStart - dotsStart).toDouble() / INTERLUDE_DOTS
            val dots =
                List(INTERLUDE_DOTS) { dot ->
                    WordTimestamp(
                        text = INTERLUDE_DOT,
                        startTime = (dotsStart + dot * dotLength) / 1000,
                        endTime = (dotsStart + (dot + 1) * dotLength) / 1000,
                    )
                }
            add(SimpMusicLyric(LyricsEntry(dotsStart, dots.joinToString(" ") { it.text }, dots, endTime = nextStart), null))
        }
    }

private fun List<IndexedValue<SimpMusicLyric>>.activeIndexAt(positionMs: Int): Int {
    var first = 0
    var end = size
    while (first < end) {
        val middle = (first + end) ushr 1
        if (this[middle].value.entry.time <= positionMs) first = middle + 1 else end = middle
    }
    return getOrNull(first - 1)?.index ?: -1
}

@Composable
internal fun NatuneSimpMusicLyrics(
    input: NatuneLyricsInput,
    modifier: Modifier = Modifier,
) {
    val settings = Settings.shared
    val timing = remember(input.lyrics) { lyricsTimingKind(input.lyrics) }
    val lines = remember(input.lyrics, timing) { buildSimpMusicLyrics(input.lyrics, timing == LyricsTimingKind.WORD_SYNCED) }
    if (NatuneLyricsMessage(input, modifier, isEmpty = lines.isEmpty())) return
    val songKey = input.songId ?: remember(input.lyrics) { input.lyrics.hashCode() }
    val timedLines =
        remember(lines, timing) {
            if (timing == LyricsTimingKind.UNSYNCED) {
                emptyList()
            } else {
                lines.withIndex().filter { it.value.entry.time >= 0 }.sortedBy { it.value.entry.time }
            }
        }
    val clock = rememberNatuneLyricsClock(input, leadMs = 0L, songKey = songKey)
    val activeIndex by remember(timedLines, clock) { derivedStateOf { timedLines.activeIndexAt(clock()) } }
    val listState = key(songKey) { rememberLazyListState() }
    val dragged by listState.interactionSource.collectIsDraggedAsState()
    var readingManually by remember(listState) { mutableStateOf(false) }
    var manualScrollInput by remember(listState) { mutableIntStateOf(0) }
    val manualScroll =
        remember(listState) {
            object : NestedScrollConnection {
                override fun onPreScroll(
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    if (source == NestedScrollSource.UserInput && available.y != 0f) {
                        readingManually = true
                        manualScrollInput++
                    }
                    return Offset.Zero
                }
            }
        }
    LaunchedEffect(listState, dragged, manualScrollInput) {
        if (!dragged && readingManually) {
            snapshotFlow { listState.isScrollInProgress }.first { !it }
            delay(FOLLOW_DELAY_MS)
            readingManually = false
        }
    }

    val motion = natuneMotionEnabled()
    val follow = timedLines.isNotEmpty() && settings.lyricsAutoScroll && !dragged && !readingManually
    val lineStyle =
        MaterialTheme.typography.headlineMedium.copy(
            fontFamily = natunePoppinsFontFamily(),
            fontSize = settings.natuneLyricsFontSize.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = TextUnit.Unspecified,
            letterSpacing = 0.sp,
        )
    val subtitleStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = lineStyle.fontFamily, fontSize = 13.sp)
    val rowPadding = (12 * (settings.natuneLyricsLineSpacing / 1.35f)).dp
    val centerText = settings.natuneLyricsCenterAligned
    val showRomanization = settings.natuneLyricsShowRomanization
    val showTranslation = settings.natuneLyricsShowTranslation
    val wordHighlight = settings.natuneLyricsWordByWordEnabled
    val showGlow = settings.natuneLyricsGlowActive
    val useBlur = settings.natuneLyricsBlurInactive && !dragged && !readingManually
    BoxWithConstraints(modifier.fillMaxSize()) {
        val anchorPadding = if (timedLines.isNotEmpty()) maxHeight / 2 else 0.dp
        LaunchedEffect(listState, lines, activeIndex, maxHeight, follow, motion) {
            if (follow) listState.centerLyric(activeIndex.coerceAtLeast(0), motion)
        }
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(vertical = anchorPadding),
            modifier = Modifier.fillMaxSize().nestedScroll(manualScroll).natuneLyricsViewportFade(),
        ) {
            itemsIndexed(lines) { index, line ->
                val entry = line.entry
                val current = timedLines.isEmpty() || index == activeIndex
                val seekTo =
                    entry.time.takeIf {
                        line.originalIndex != null && it >= 0 && timedLines.isNotEmpty() && settings.lyricsClickToSeek
                    }
                val select =
                    line.originalIndex?.takeIf { entry.text.isNotBlank() }?.let { originalIndex ->
                        input.onSelectLine?.let { selectLine -> { selectLine(originalIndex) } }
                    }
                val interaction =
                    if (seekTo != null || select != null) {
                        Modifier.focusOutline(MaterialTheme.shapes.medium).combinedClickable(
                            onLongClick = select,
                            onClick = {
                                if (seekTo == null) {
                                    select?.invoke()
                                } else {
                                    readingManually = false
                                    input.onSeek(LyricsUtils.lyricsSeekPositionForOffset(seekTo, input.timingOffsetMs), SEEK_SOURCE)
                                }
                            },
                        )
                    } else if (line.originalIndex == null) {
                        Modifier.clearAndSetSemantics {}
                    } else {
                        Modifier
                    }
                val distance = if (activeIndex >= 0 && !current) abs(index - activeIndex) else 0
                val blur = with(LocalDensity.current) { minOf(distance * 1.5f, 6f).dp.toPx() }
                SimpMusicLine(
                    entry = entry,
                    current = current,
                    bold = current || activeIndex >= index,
                    clock = clock,
                    textColor = input.textColor,
                    style = lineStyle,
                    subtitleStyle = subtitleStyle,
                    centerText = centerText,
                    showRomanization = showRomanization,
                    showTranslation = showTranslation,
                    wordHighlight = wordHighlight,
                    showGlow = showGlow,
                    motion = motion,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .then(interaction)
                            .heightIn(min = 48.dp)
                            .nativeBlurCompat(blur, enabled = useBlur)
                            .padding(horizontal = 20.dp, vertical = rowPadding),
                )
            }
        }
    }
}

private suspend fun LazyListState.centerLyric(
    index: Int,
    motion: Boolean,
) {
    if (layoutInfo.visibleItemsInfo.none { it.index == index }) scrollToItem(index)
    withFrameNanos { }
    val layout = layoutInfo
    val item = layout.visibleItemsInfo.firstOrNull { it.index == index } ?: return
    val viewportCenter = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
    val delta = item.offset + item.size / 2 - viewportCenter
    if (delta != 0) {
        animateScrollBy(delta.toFloat(), if (motion) tween(300, easing = LinearOutSlowInEasing) else snap())
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SimpMusicLine(
    entry: LyricsEntry,
    current: Boolean,
    bold: Boolean,
    clock: () -> Int,
    textColor: Color,
    style: TextStyle,
    subtitleStyle: TextStyle,
    centerText: Boolean,
    showRomanization: Boolean,
    showTranslation: Boolean,
    wordHighlight: Boolean,
    showGlow: Boolean,
    motion: Boolean,
    modifier: Modifier,
) {
    val rtl = remember(entry.text) { UnicodeBidi.isRtlText(entry.text) }
    val alignment =
        when {
            centerText -> TextAlign.Center
            rtl -> TextAlign.Right
            else -> TextAlign.Left
        }
    val wordTimings = remember(entry) { entry.words.orEmpty().filter { !it.isBackground && it.text.isNotBlank() } }
    val rich = wordHighlight && wordTimings.any { !it.isLineTimed && it.endTime > it.startTime }
    val color = if (current) textColor else textColor.copy(alpha = 0.52f)
    val glow =
        if (current && showGlow && motion) {
            Shadow(textColor.copy(alpha = 0.6f), blurRadius = with(LocalDensity.current) { style.fontSize.toPx() * 0.26f })
        } else {
            null
        }

    Column(modifier) {
        if (rich) {
            CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth().clearAndSetSemantics { text = AnnotatedString(entry.text) },
                    horizontalArrangement = if (centerText) Arrangement.Center else Arrangement.Start,
                ) {
                    wordTimings.forEach { word ->
                        SimpMusicWord(word, style, color, clock.takeIf { current }, glow, motion)
                    }
                }
            }
        } else if (entry.text.isNotBlank()) {
            Crossfade(targetState = bold, animationSpec = if (motion) tween() else snap()) { large ->
                val size = if (large) style.fontSize else style.fontSize * (20f / 23f)
                SimpMusicText(entry.text, style.copy(fontSize = size, shadow = glow), alignment, color)
            }
        }
        if (showRomanization) {
            entry.romanizedText?.takeIf(String::isNotBlank)?.let {
                SimpMusicText(it, subtitleStyle, alignment, color.copy(alpha = color.alpha * 0.7f))
            }
        }
        if (showTranslation) {
            val translationColor = if (textColor.luminance() > 0.5f) Color.Yellow else textColor
            entry.translatedText?.takeIf(String::isNotBlank)?.let {
                SimpMusicText(it, subtitleStyle, alignment, translationColor.copy(alpha = color.alpha * 0.85f))
            }
        }
        entry.backgroundText?.takeIf(String::isNotBlank)?.let {
            SimpMusicText(it, subtitleStyle, alignment, color.copy(alpha = color.alpha * 0.7f))
        }
    }
}

@Composable
private fun SimpMusicText(
    text: String,
    style: TextStyle,
    alignment: TextAlign,
    color: Color,
) {
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth(),
        style = style.copy(textDirection = TextDirection.ContentOrLtr, textAlign = alignment),
        color = color,
    )
}

@Composable
private fun SimpMusicWord(
    word: WordTimestamp,
    style: TextStyle,
    color: Color,
    clock: (() -> Int)?,
    glow: Shadow?,
    motion: Boolean,
) {
    val rtl = remember(word.text) { UnicodeBidi.isRtlText(word.text) }
    val wordStyle = style.copy(textDirection = if (rtl) TextDirection.ContentOrRtl else TextDirection.ContentOrLtr)
    val startMs = (word.startTime * 1000).toLong()
    val endMs = (word.endTime * 1000).toLong()
    Box(Modifier.padding(end = if (word.hasTrailingSpace) 4.dp else 0.dp)) {
        if (clock == null) {
            Text(word.text, style = wordStyle, color = color)
            return@Box
        }
        Text(word.text, style = wordStyle, color = color.copy(alpha = 0.6f))
        Text(
            text = word.text,
            style = wordStyle.copy(shadow = glow),
            color = color,
            modifier =
                Modifier.drawWithContent {
                    // Read the playback clock in drawing so a seek, pause or rate change corrects the wipe immediately.
                    val fraction =
                        LyricsSweepGeometry.progressAt(startMs, endMs, clock().toLong(), reduceMotion = !motion, minSweepMs = 1L)
                    if (fraction > 0f) {
                        clipRect(
                            left = if (rtl) size.width * (1f - fraction) else 0f,
                            right = if (rtl) size.width else size.width * fraction,
                        ) { this@drawWithContent.drawContent() }
                    }
                },
        )
    }
}
