/*
 * Natune (2026)
 * Ported from Natune Android UI lyrics renderers (Enhanced, V2, Apple Music,
 * Alternate Spotify, Alternate TikTok) to KMP, wired to the shared LyricsRepository model.
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.lyrics

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.playback.PlaybackSeekSource
import com.metrolist.shared.settings.NatuneLyricsRendererStyle
import com.metrolist.shared.settings.Settings
import kotlinx.coroutines.flow.StateFlow

private const val NATUNE_ACTIVE_ANCHOR = 4

@Composable
private fun rememberNatuneLivePosition(
    base: Long,
    flow: StateFlow<Long>?,
    reader: (() -> Long)?,
): Long {
    if (flow != null) {
        val state = flow.collectAsState()
        return state.value
    }
    return reader?.invoke() ?: base
}

/**
 * Renders Natune styled synced lyrics. All styles share the same timing, seek and
 * auto-scroll behavior; they differ in typography, alignment and karaoke treatment.
 */
@Composable
fun NatuneLyricsSurface(
    lyrics: List<LyricsEntry>,
    noLyricsText: String,
    isLoading: Boolean,
    isPlaying: Boolean,
    currentPosition: Long,
    currentPositionFlow: StateFlow<Long>?,
    positionReader: (() -> Long)?,
    timingOffsetMs: Int,
    textColor: Color,
    onSeek: (Long, PlaybackSeekSource) -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = Settings.shared.natuneLyricsRendererStyle
    val fontSize = Settings.shared.natuneLyricsFontSize
    val lineSpacing = Settings.shared.natuneLyricsLineSpacing
    val centerAligned = Settings.shared.natuneLyricsCenterAligned
    val blurInactive = Settings.shared.natuneLyricsBlurInactive
    val glowActive = Settings.shared.natuneLyricsGlowActive
    val showRomanization = Settings.shared.natuneLyricsShowRomanization
    val showTranslation = Settings.shared.natuneLyricsShowTranslation
    val wordByWord = Settings.shared.natuneLyricsWordByWordEnabled

    val livePosition = rememberNatuneLivePosition(currentPosition, currentPositionFlow, positionReader)
    val adjusted = livePosition + timingOffsetMs
    val activeIndex = remember(lyrics, adjusted) { lyrics.indexOfLast { it.time <= adjusted } }
    val listState = rememberLazyListState()

    LaunchedEffect(activeIndex, isPlaying) {
        if (activeIndex >= 0 && isPlaying) {
            listState.animateScrollToItem(
                index = (activeIndex - NATUNE_ACTIVE_ANCHOR / 2).coerceAtLeast(0),
                scrollOffset = -120,
            )
        }
    }

    if (isLoading && lyrics.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = textColor.copy(alpha = 0.7f))
        }
        return
    }
    if (lyrics.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = noLyricsText,
                style = MaterialTheme.typography.bodyLarge,
                color = textColor.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp),
            )
        }
        return
    }

    val alignment =
        if (centerAligned || style == NatuneLyricsRendererStyle.ENHANCED ||
            style == NatuneLyricsRendererStyle.APPLE_MUSIC ||
            style == NatuneLyricsRendererStyle.ALTERNATE_TIKTOK
        ) {
            TextAlign.Center
        } else {
            TextAlign.Start
        }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 160.dp),
        verticalArrangement = Arrangement.spacedBy((fontSize * (lineSpacing - 1f)).dp.coerceAtLeast(8.dp)),
    ) {
        itemsIndexed(lyrics) { index, entry ->
            val isActive = index == activeIndex
            val distance = if (activeIndex >= 0) (index - activeIndex).coerceAtLeast(0) else 0
            val targetAlpha =
                when {
                    isActive -> 1f
                    !blurInactive -> 0.72f
                    distance <= 1 -> 0.55f
                    distance <= 3 -> 0.32f
                    else -> 0.18f
                }
            val animatedAlpha by animateFloatAsState(
                targetValue = targetAlpha,
                animationSpec = tween(durationMillis = 280),
                label = "natuneLyricAlpha",
            )
            val activeColor =
                when (style) {
                    NatuneLyricsRendererStyle.ALTERNATE_SPOTIFY -> Color(0xFF1DB954)
                    NatuneLyricsRendererStyle.ALTERNATE_TIKTOK -> Color(0xFF25F4EE)
                    NatuneLyricsRendererStyle.APPLE_MUSIC -> Color.White
                    NatuneLyricsRendererStyle.V2 -> MaterialTheme.colorScheme.primary
                    else -> textColor
                }
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSeek(entry.time, PlaybackSeekSource("lyrics")) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalAlignment =
                    when (alignment) {
                        TextAlign.Center -> Alignment.CenterHorizontally
                        else -> Alignment.Start
                    },
            ) {
                Text(
                    text =
                        if (isActive && wordByWord && entry.words != null) {
                            natuneKaraokeLine(entry, adjusted, activeColor, textColor)
                        } else {
                            buildAnnotatedString {
                                withStyle(SpanStyle(color = if (isActive) activeColor else textColor)) {
                                    append(entry.text.ifBlank { "♪" })
                                }
                            }
                        },
                    style =
                        MaterialTheme.typography.titleLarge.copy(
                            fontSize = (if (isActive) fontSize else fontSize * 0.92f).sp,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                            shadow =
                                if (isActive && glowActive) {
                                    Shadow(
                                        color = activeColor.copy(alpha = 0.5f),
                                        blurRadius = 18f,
                                    )
                                } else {
                                    null
                                },
                        ),
                    color = textColor,
                    textAlign = alignment,
                    modifier = Modifier.alpha(animatedAlpha),
                )
                if (showRomanization) {
                    entry.romanizedText?.takeIf { it.isNotBlank() }?.let { romanized ->
                        Text(
                            text = romanized,
                            style = MaterialTheme.typography.bodyMedium,
                            color = textColor.copy(alpha = 0.5f),
                            textAlign = alignment,
                            modifier = Modifier.alpha(animatedAlpha),
                        )
                    }
                }
                if (showTranslation) {
                    entry.translatedText?.takeIf { it.isNotBlank() }?.let { translated ->
                        Text(
                            text = translated,
                            style = MaterialTheme.typography.bodyMedium,
                            color = textColor.copy(alpha = 0.65f),
                            textAlign = alignment,
                            modifier = Modifier.alpha(animatedAlpha),
                        )
                    }
                }
                if (style == NatuneLyricsRendererStyle.ALTERNATE_SPOTIFY && isActive) {
                    Spacer(Modifier.height(6.dp))
                    Box(
                        Modifier
                            .height(3.dp)
                            .fillMaxWidth(0.16f)
                            .clip(RoundedCornerShape(2.dp))
                            .background(activeColor),
                    )
                }
            }
        }
    }
}

private fun natuneKaraokeLine(
    entry: LyricsEntry,
    positionMs: Long,
    activeColor: Color,
    baseColor: Color,
) = buildAnnotatedString {
    val words = entry.words.orEmpty()
    words.forEachIndexed { index, word ->
        val startMs = (word.startTime * 1000.0).toLong()
        val sung = positionMs >= startMs
        withStyle(SpanStyle(color = if (sung) activeColor else baseColor.copy(alpha = 0.55f))) {
            append(word.text)
        }
        if (word.hasTrailingSpace && index < words.lastIndex) append(" ")
    }
}
