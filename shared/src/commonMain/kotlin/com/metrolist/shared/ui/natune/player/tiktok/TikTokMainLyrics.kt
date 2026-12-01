/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * TikTok player style — the karaoke caption strip on the main screen. Only the active line is
 * composed, bigger and bolder than a scrolling strip, with its romanisation and translation under
 * it and its words lighting up as they are sung. The page reserves the strip's height whenever the
 * option is on, so the artwork above never resizes as lyrics load or change. Kotlin Multiplatform
 * port for Natune.
 */

package com.metrolist.shared.ui.natune.player.tiktok

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.api.lyrics.lyricsTimingKind
import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.model.LyricsTimingKind
import com.metrolist.shared.model.WordTimestamp
import com.metrolist.shared.ui.natune.kit.NatunePlayerScope

internal val TIKTOK_MAIN_LYRICS_HEIGHT = 168.dp
private const val TIKTOK_MAIN_LYRICS_TEXT_SIZE_SP = 24
private const val TIKTOK_UNSUNG_ALPHA = 0.45f

/** The active synced line of the playing song, or nothing when its lyrics are unsynced or between lines. */
@Composable
internal fun TikTokMainLyrics(
    scope: NatunePlayerScope,
    modifier: Modifier = Modifier,
) {
    val lines = remember(scope.lyrics) { scope.lyrics.filterNot { it.isBackground } }
    val synced = remember(scope.lyrics) { scope.lyrics.isNotEmpty() && lyricsTimingKind(scope.lyrics) != LyricsTimingKind.UNSYNCED }
    if (!synced) return
    val position = scope.sliderPosition ?: scope.positionProvider()
    val activeIndex = lines.indexOfLast { it.time <= position }
    val active = lines.getOrNull(activeIndex)?.takeIf { line -> line.endTime?.let { position < it } ?: true }
    Box(modifier = modifier, contentAlignment = Alignment.BottomStart) {
        AnimatedContent(
            targetState = active?.let { activeIndex to it },
            transitionSpec = {
                (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 6 }) togetherWith
                    (fadeOut(tween(160)) + slideOutVertically(tween(160)) { -it / 6 })
            },
            contentAlignment = Alignment.BottomStart,
            label = "tiktokMainLyricLine",
        ) { target ->
            if (target != null) TikTokActiveLine(line = target.second, position = position)
        }
    }
}

@Composable
private fun TikTokActiveLine(
    line: LyricsEntry,
    position: Long,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = sungText(line.text, line.words, position),
            color = Color.White,
            fontSize = TIKTOK_MAIN_LYRICS_TEXT_SIZE_SP.sp,
            lineHeight = (TIKTOK_MAIN_LYRICS_TEXT_SIZE_SP + 6).sp,
            fontWeight = FontWeight.Bold,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        line.romanizedText?.takeIf { it.isNotBlank() && it != line.text }?.let { romanized ->
            Spacer(Modifier.height(2.dp))
            Text(
                text = sungText(romanized, line.romanizedWords, position),
                color = Color.White,
                fontSize = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        line.translatedText?.takeIf { it.isNotBlank() && it != line.text }?.let { translation ->
            Spacer(Modifier.height(2.dp))
            Text(
                text = translation,
                color = TIKTOK_INACTIVE_GRAY,
                fontSize = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The line with every word already reached at full white and the rest dimmed; plain white when it has no word timing. */
private fun sungText(
    text: String,
    words: List<WordTimestamp>?,
    position: Long,
): AnnotatedString {
    if (words.isNullOrEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        words.forEachIndexed { index, word ->
            val sung = word.startTime * 1000.0 <= position
            withStyle(SpanStyle(color = if (sung) Color.White else Color.White.copy(alpha = TIKTOK_UNSUNG_ALPHA))) {
                append(word.text)
            }
            if (index < words.lastIndex && word.hasTrailingSpace) append(' ')
        }
    }
}
