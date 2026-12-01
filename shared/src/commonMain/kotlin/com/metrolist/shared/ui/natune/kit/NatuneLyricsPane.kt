/*
 * Natune (2026)
 * The synced lyrics a Natune player style shows in its own lyrics page, drawn by the shared lyrics
 * view so every provider, translation, romanization and renderer setting applies.
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.kit

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.metrolist.shared.ui.player.LyricsViewWithPosition

@Composable
fun NatuneLyricsPane(
    scope: NatunePlayerScope,
    modifier: Modifier = Modifier,
    textColor: Color = Color.White,
) {
    val uiState = scope.uiState
    LyricsViewWithPosition(
        viewModel = scope.viewModel,
        lyrics = uiState.lyrics,
        songwriters = uiState.lyricsSongwriters,
        agents = uiState.lyricsAgents,
        provider = uiState.lyricsProvider,
        timingOffsetMs = uiState.lyricsOffsetMs,
        onSeek = { position, source -> scope.session.seekTo(position, source) },
        isLoading = uiState.isLyricsLoading,
        textColor = textColor,
        isCasting = scope.isCasting,
        isBuffering = scope.isLoading,
        modifier = modifier,
    )
}
