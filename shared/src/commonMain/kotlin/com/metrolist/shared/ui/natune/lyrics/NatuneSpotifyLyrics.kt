/*
 * Natune (2026)
 * GPL-3.0 License | Contributors: see git history
 *
 * Natune's Spotify lyrics mode: lines in a narrower column, the sung line ahead of its neighbours,
 * glowing and sweeping word by word, with the lines around it scaled, dimmed and softly blurred by
 * their distance and settling into place on a spring when the next line takes over.
 */

package com.metrolist.shared.ui.natune.lyrics

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextMotion
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.api.lyrics.LyricsUtils
import com.metrolist.shared.api.lyrics.lyricsTimingKind
import com.metrolist.shared.model.LyricsTimingKind
import com.metrolist.shared.playback.PlaybackSeekSource
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.natune.lyrics.engine.EnhancedKaraokePane

private const val LRC_LEAD_MS = 300L
private val SpotifyContentWidth = 760.dp
private val SEEK_SOURCE = PlaybackSeekSource("lyrics")

@Composable
internal fun NatuneSpotifyLyrics(
    input: NatuneLyricsInput,
    modifier: Modifier = Modifier,
) {
    if (NatuneLyricsMessage(input, modifier)) return
    val settings = Settings.shared
    val textSize = settings.natuneLyricsFontSize
    val normal =
        MaterialTheme.typography.headlineMedium.copy(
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
    val listState = key(songKey) { rememberLazyListState() }
    EnhancedKaraokePane(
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
        phoneticTextStyle =
            normal.copy(fontSize = (textSize * 0.55f).sp, fontWeight = FontWeight.SemiBold, textMotion = TextMotion.Static),
        useBlurEffect = settings.natuneLyricsBlurInactive,
        credits = input.credits,
        showTranslation = settings.natuneLyricsShowTranslation && remember(input.lyrics) { hasTranslations(input.lyrics) },
        showPhonetic = settings.natuneLyricsShowRomanization && remember(input.lyrics) { hasPhonetics(input.lyrics) },
        maxContentWidth = SpotifyContentWidth,
        modifier = modifier,
    )
}
