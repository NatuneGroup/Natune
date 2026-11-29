/*
 * Natune (2026)
 * Ported from Natune Android UI (ArchiveTune) to KMP.
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.previous
import com.metrolist.shared.generated.resources.repeat
import com.metrolist.shared.generated.resources.shuffle
import com.metrolist.shared.ui.icons.MetrolistIcons
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun NatuneTransportRow(
    state: NatunePlayerRenderState,
    actions: NatunePlayerActions,
    tint: Color,
    modifier: Modifier = Modifier,
    showShuffleRepeat: Boolean = false,
    playDiameter: Dp = 64.dp,
    glyphSize: Dp = 26.dp,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showShuffleRepeat) {
            IconButton(onClick = actions.onToggleShuffle, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = MetrolistIcons.Filled.Shuffle,
                    contentDescription = stringResource(Res.string.shuffle),
                    tint = if (state.isShuffleOn) tint else tint.copy(alpha = 0.55f),
                    modifier = Modifier.size(glyphSize * 0.8f),
                )
            }
        }
        IconButton(onClick = actions.onPrevious, modifier = Modifier.size(56.dp)) {
            Icon(
                imageVector = MetrolistIcons.Rounded.SkipPrevious,
                contentDescription = stringResource(Res.string.previous),
                tint = tint.copy(alpha = 0.88f),
                modifier = Modifier.size(glyphSize),
            )
        }
        FilledIconButton(
            onClick = actions.onTogglePlayPause,
            shape = CircleShape,
            colors =
                IconButtonDefaults.filledIconButtonColors(
                    containerColor = tint.copy(alpha = 0.16f),
                    contentColor = tint,
                ),
            modifier = Modifier.size(playDiameter),
        ) {
            Icon(
                imageVector = if (state.isPlaying) MetrolistIcons.Filled.Pause else MetrolistIcons.Filled.PlayArrow,
                contentDescription = stringResource(if (state.isPlaying) Res.string.pause else Res.string.play),
                modifier = Modifier.size(playDiameter * 0.52f),
            )
        }
        IconButton(onClick = actions.onNext, modifier = Modifier.size(56.dp)) {
            Icon(
                imageVector = MetrolistIcons.Filled.SkipNext,
                contentDescription = stringResource(Res.string.next),
                tint = tint.copy(alpha = 0.88f),
                modifier = Modifier.size(glyphSize),
            )
        }
        if (showShuffleRepeat) {
            IconButton(onClick = actions.onToggleRepeat, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector =
                        if (state.repeatMode == 2) MetrolistIcons.Filled.RepeatOne else MetrolistIcons.Filled.Repeat,
                    contentDescription = stringResource(Res.string.repeat),
                    tint = if (state.repeatMode != 0) tint else tint.copy(alpha = 0.55f),
                    modifier = Modifier.size(glyphSize * 0.8f),
                )
            }
        }
    }
}

@Composable
internal fun NatuneTitleBlock(
    state: NatunePlayerRenderState,
    actions: NatunePlayerActions,
    titleColor: Color,
    subtitleColor: Color,
    modifier: Modifier = Modifier,
    titleStyle: TextStyle = MaterialTheme.typography.titleLarge,
    align: TextAlign = TextAlign.Start,
    maxLines: Int = 1,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment =
            when (align) {
                TextAlign.Center -> Alignment.CenterHorizontally
                TextAlign.End -> Alignment.End
                else -> Alignment.Start
            },
    ) {
        Text(
            text = state.title,
            style = titleStyle.copy(fontWeight = FontWeight.Bold),
            color = titleColor,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            textAlign = align,
        )
        if (state.artist.isNotBlank()) {
            Text(
                text = state.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = subtitleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = align,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
internal fun NatuneSeekRow(
    state: NatunePlayerRenderState,
    actions: NatunePlayerActions,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier,
    showTimes: Boolean = true,
    monospace: Boolean = false,
    useRemaining: Boolean = false,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        NatunePlayerSeekBar(
            style = state.sliderStyle,
            progress = state.progress,
            isPlaying = state.isPlaying,
            enabled = state.durationMs > 0L && !state.isLive,
            activeColor = activeColor,
            inactiveColor = inactiveColor,
            onSeekFraction = actions.onSeekFraction,
            onSeekFinished = actions.onSeekFinished,
            modifier = Modifier.fillMaxWidth(),
        )
        if (showTimes) {
            NatuneTimeRow(
                state = state,
                monospace = monospace,
                useRemaining = useRemaining,
                color = inactiveColor.copy(alpha = 0.95f),
            )
        }
    }
}
