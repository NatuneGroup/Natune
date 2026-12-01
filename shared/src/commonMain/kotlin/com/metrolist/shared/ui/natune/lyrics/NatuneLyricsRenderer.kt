/*
 * Natune (2026)
 * GPL-3.0 License | Contributors: see git history
 *
 * The Natune lyric renderers behind Metrolist's lyrics view. Each mode is its own renderer; the
 * karaoke ones draw with the vendored Accompanist Lyrics view.
 */

package com.metrolist.shared.ui.natune.lyrics

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextMotion
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.api.lyrics.LyricsUtils
import com.metrolist.shared.api.lyrics.lyricsTimingKind
import com.metrolist.shared.model.AgentInfo
import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.model.LyricsTimingKind
import com.metrolist.shared.playback.PlaybackSeekSource
import com.metrolist.shared.settings.NatuneLyricsRendererStyle
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.lyrics.LyricsSelectionState
import com.metrolist.shared.ui.components.lyrics.rememberSmoothLyricsPositionState
import com.metrolist.shared.ui.natune.lyrics.engine.LyricsCredits
import com.metrolist.shared.ui.theme.natuneLyricsFontFamily
import com.mocharealm.accompanist.lyrics.ui.composable.list.rememberLyricsLazyListState
import com.mocharealm.accompanist.lyrics.ui.composable.lyrics.KaraokeBreathingDotsDefaults
import com.mocharealm.accompanist.lyrics.ui.composable.lyrics.KaraokeLyricsView
import com.mocharealm.accompanist.lyrics.ui.composable.lyrics.LyricsAnchor
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.abs

/** The leading time, in milliseconds, line-timed lyrics get so a line lights up as it is sung rather than after. */
private const val LRC_LEAD_MS = 300L
private val LyricsFocusAnchor = 64.dp
private const val LYRICS_FOCUS_ANCHOR_MAX_FRACTION = 0.25f
private val EnhancedLyricsItemSpacing = 16.dp
private val LyricsScrollAnimationSpec = tween<Float>(durationMillis = 700, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f))
private val SEEK_SOURCE = PlaybackSeekSource("lyrics")

/** What every renderer is given: the lines, the clock and where a tap on a line should seek to. */
internal class NatuneLyricsInput(
    val lyrics: List<LyricsEntry>,
    val noLyricsText: String,
    val isLoading: Boolean,
    val isPlaying: Boolean,
    val currentPosition: Long,
    val currentPositionFlow: StateFlow<Long>?,
    val positionReader: (() -> Long)?,
    val playbackSpeed: Float,
    val timingOffsetMs: Int,
    val textColor: Color,
    val onSeek: (Long, PlaybackSeekSource) -> Unit,
    val agents: Map<String, AgentInfo>,
    val onSelectLine: ((Int) -> Unit)?,
    val credits: LyricsCredits,
) {
    /** Starts selecting from the entry that a rendered line starting at [startMs] came from. */
    fun selectLineAt(startMs: Int) {
        val index =
            lyrics.indices.filter { lyrics[it].time >= 0L && lyrics[it].text.isNotBlank() }.minByOrNull {
                abs(lyrics[it].time - startMs)
            }
        if (index != null) onSelectLine?.invoke(index)
    }

    fun selectEntry(entry: LyricsEntry) {
        val index = lyrics.indexOf(entry)
        if (index >= 0 && entry.text.isNotBlank()) onSelectLine?.invoke(index)
    }
}

@Composable
fun NatuneLyricsRenderer(
    lyrics: List<LyricsEntry>,
    noLyricsText: String,
    isLoading: Boolean,
    isPlaying: Boolean,
    currentPosition: Long,
    currentPositionFlow: StateFlow<Long>?,
    positionReader: (() -> Long)?,
    playbackSpeed: Float,
    timingOffsetMs: Int,
    textColor: Color,
    onSeek: (Long, PlaybackSeekSource) -> Unit,
    modifier: Modifier = Modifier,
    agents: Map<String, AgentInfo> = emptyMap(),
    selection: LyricsSelectionState = remember(lyrics) { LyricsSelectionState() },
    onShareSelection: ((String) -> Unit)? = null,
    songwriters: List<String> = emptyList(),
) {
    val credits = remember(songwriters) { LyricsCredits(songwriters.filter { it.isNotBlank() }.distinct()) }
    val input =
        NatuneLyricsInput(
            lyrics,
            noLyricsText,
            isLoading,
            isPlaying,
            currentPosition,
            currentPositionFlow,
            positionReader,
            playbackSpeed,
            timingOffsetMs,
            textColor,
            onSeek,
            agents,
            if (onShareSelection != null) selection::select else null,
            credits,
        )
    LyricsFontTheme {
        when (Settings.shared.natuneLyricsRendererStyle) {
            NatuneLyricsRendererStyle.SIMPMUSIC -> NatuneSimpMusicLyrics(input, modifier)

            NatuneLyricsRendererStyle.SPOTIFY -> NatuneSpotifyLyrics(input, modifier)

            NatuneLyricsRendererStyle.V2 -> NatuneV2Lyrics(input, modifier)

            NatuneLyricsRendererStyle.ENHANCED,
            NatuneLyricsRendererStyle.METROLIST,
            -> NatuneEnhancedLyrics(input, modifier)
        }
    }
    if (onShareSelection != null && selection.isActive) {
        NatuneLyricsSelectionSheet(lyrics, selection, onShareSelection)
    }
}

/** A clock in milliseconds that follows playback frame by frame, shifted by the user's timing offset and the line lead. */
@Composable
internal fun rememberNatuneLyricsClock(
    input: NatuneLyricsInput,
    leadMs: Long,
    songKey: Any?,
): () -> Int {
    val flow = input.currentPositionFlow
    val smooth: State<Long> =
        if (flow != null) {
            val state =
                rememberSmoothLyricsPositionState(
                    positionFlow = flow,
                    isPlaying = input.isPlaying,
                    songId = songKey?.toString(),
                    playbackSpeed = input.playbackSpeed,
                    positionReader = input.positionReader,
                )
            derivedStateOf { state.longValue }
        } else {
            remember(input.currentPosition) { mutableLongStateOf(input.currentPosition) }
        }
    val offset = rememberUpdatedState(input.timingOffsetMs)
    val lead = rememberUpdatedState(leadMs)
    return remember(smooth) { { (smooth.value + offset.value + lead.value).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt() } }
}

@Composable
internal fun NatuneLyricsMessage(
    input: NatuneLyricsInput,
    modifier: Modifier = Modifier,
): Boolean {
    if (input.isLoading && input.lyrics.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = input.textColor.copy(alpha = 0.7f))
        }
        return true
    }
    if (input.lyrics.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = input.noLyricsText,
                style = MaterialTheme.typography.bodyLarge,
                color = input.textColor.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp),
            )
        }
        return true
    }
    return false
}

/** Lyrics with no timing at all: the lines in a plain list. */
@Composable
internal fun NatunePlainLyrics(
    input: NatuneLyricsInput,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 4.dp, top = 16.dp, end = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        itemsIndexed(input.lyrics.filter { it.text.isNotBlank() }) { _, entry ->
            Text(
                text = entry.text.trim(),
                style = textStyle,
                color = input.textColor,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }
}

/** Natune's Enhanced mode: bold lines on the karaoke view, word-timed where the lyrics are, with background vocals, translations and phonetics. */
@Composable
internal fun NatuneEnhancedLyrics(
    input: NatuneLyricsInput,
    modifier: Modifier = Modifier,
) {
    if (NatuneLyricsMessage(input, modifier)) return
    val settings = Settings.shared
    val textSize = settings.natuneLyricsFontSize
    val base = MaterialTheme.typography.headlineMedium
    val normal =
        base.copy(
            fontSize = textSize.sp,
            lineHeight = TextUnit.Unspecified,
            letterSpacing = 0.sp,
            fontWeight = FontWeight.Bold,
            textMotion = TextMotion.Animated,
        )
    val isSynced = remember(input.lyrics) { LyricsUtils.hasPlaybackTiming(input.lyrics) }
    if (!isSynced) {
        NatunePlainLyrics(input, normal, modifier)
        return
    }
    val wordSynced = remember(input.lyrics) { lyricsTimingKind(input.lyrics) == LyricsTimingKind.WORD_SYNCED }
    val leadMs = if (wordSynced) 0L else LRC_LEAD_MS
    val synced = remember(input.lyrics) { buildNatuneSyncedLyrics(input.lyrics) }
    val songKey = remember(input.lyrics) { input.lyrics.firstOrNull()?.time to input.lyrics.size }
    val clock = rememberNatuneLyricsClock(input, leadMs, songKey)
    val listState = key(songKey) { rememberLyricsLazyListState() }
    val showTranslation = settings.natuneLyricsShowTranslation && remember(input.lyrics) { hasTranslations(input.lyrics) }
    val showPhonetic = settings.natuneLyricsShowRomanization && remember(input.lyrics) { hasPhonetics(input.lyrics) }
    val breathingDots = remember(input.textColor) { KaraokeBreathingDotsDefaults(breathingDotsColor = input.textColor) }
    val singerLaneHeight = remember(input.lyrics, input.agents) { natuneSingerLaneHeight(input.lyrics, input.agents) }
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val anchorOffset: Dp = minOf(LyricsFocusAnchor, maxHeight * LYRICS_FOCUS_ANCHOR_MAX_FRACTION)
        key(songKey, synced) {
            KaraokeLyricsView(
                listState = listState,
                lyrics = synced,
                currentPosition = clock,
                onLineClicked = { line ->
                    if (line.start > 0) input.onSeek((line.start.toLong() - input.timingOffsetMs - leadMs).coerceAtLeast(0L), SEEK_SOURCE)
                },
                onLinePressed = { line -> input.selectLineAt(line.start) },
                textColor = input.textColor,
                normalLineTextStyle = normal,
                accompanimentLineTextStyle = normal.copy(fontSize = (textSize * 0.6f).sp),
                translationTextStyle = normal.copy(fontSize = (textSize * 0.55f).sp),
                phoneticTextStyle =
                    normal.copy(fontSize = (textSize * 0.55f).sp, fontWeight = FontWeight.SemiBold, textMotion = TextMotion.Static),
                breathingDotsDefaults = breathingDots,
                blendMode = if (input.textColor.luminance() > 0.5f) BlendMode.Plus else BlendMode.SrcOver,
                useBlurEffect = settings.natuneLyricsBlurInactive,
                showTranslation = showTranslation,
                showPhonetic = showPhonetic,
                anchor = LyricsAnchor.Fixed(anchorOffset),
                itemSpacing = EnhancedLyricsItemSpacing + singerLaneHeight,
                keepAliveZone = 72.dp,
                scrollAnimationSpec = LyricsScrollAnimationSpec,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (singerLaneHeight > 0.dp) {
            NatuneSingerBubbleOverlay(input.lyrics, input.agents, wordSynced, input.isPlaying, clock, anchorOffset, input.textColor)
        }
    }
}

/** Draws [content] in the lyrics font: SF Pro Display Bold on the Natune default app font, else the app font. */
@Composable
private fun LyricsFontTheme(content: @Composable () -> Unit) {
    val family = natuneLyricsFontFamily()
    val typography = MaterialTheme.typography
    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme,
        shapes = MaterialTheme.shapes,
        typography =
            typography.copy(
                headlineMedium = typography.headlineMedium.copy(fontFamily = family),
                bodyMedium = typography.bodyMedium.copy(fontFamily = family),
                bodyLarge = typography.bodyLarge.copy(fontFamily = family),
            ),
        content = content,
    )
}
