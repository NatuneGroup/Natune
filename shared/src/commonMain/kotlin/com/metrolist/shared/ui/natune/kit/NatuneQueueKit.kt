/*
 * Natune (2026)
 * Marquee text and the queue summary bar shared by the Natune styles that own a queue page.
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.kit

import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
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
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.n_song
import com.metrolist.shared.generated.resources.natune_location_on
import com.metrolist.shared.generated.resources.queue_jump_current
import com.metrolist.shared.generated.resources.queue_source_title
import com.metrolist.shared.generated.resources.queue_time_remaining
import com.metrolist.shared.generated.resources.unknown
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Single-line text that scrolls when it does not fit, and holds still with motion off. */
@Composable
fun MarqueeText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
) {
    val animate = natuneMotionEnabled()
    Text(
        text = text,
        style = style,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        textAlign = textAlign,
        maxLines = 1,
        overflow = if (animate) TextOverflow.Clip else TextOverflow.Ellipsis,
        modifier = if (animate) modifier.basicMarquee(iterations = Int.MAX_VALUE) else modifier,
    )
}

/** The queue's source, size and time remaining, with a button that jumps the list to the playing song. */
@Composable
fun NatuneQueueExtrasBar(
    scope: NatunePlayerScope,
    onJumpToCurrent: () -> Unit,
    modifier: Modifier = Modifier,
    contentColor: Color = LocalContentColor.current,
) {
    val items = scope.queueItems
    val currentIndex = scope.currentQueueIndex
    val durationKnown = items.isNotEmpty() && items.all { (it.duration ?: 0L) > 0L }
    val totalMs = items.sumOf { it.duration ?: 0L }
    val remainingMs =
        (
            items.drop(currentIndex.coerceAtLeast(0)).sumOf { it.duration ?: 0L } -
                scope.positionProvider()
        ).coerceAtLeast(0L)
    val unknown = stringResource(Res.string.unknown)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            scope.uiState.queueTitle?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = stringResource(Res.string.queue_source_title, it),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = contentColor,
                )
            }
            Text(
                text =
                    pluralStringResource(Res.plurals.n_song, items.size, items.size) + " · " +
                        (if (durationKnown) makeTimeString(totalMs) else unknown) + " · " +
                        stringResource(Res.string.queue_time_remaining, if (durationKnown) makeTimeString(remainingMs) else unknown),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = contentColor.copy(alpha = 0.7f),
            )
        }
        IconButton(onClick = onJumpToCurrent, enabled = currentIndex >= 0) {
            Icon(
                painter = painterResource(Res.drawable.natune_location_on),
                contentDescription = stringResource(Res.string.queue_jump_current),
                tint = contentColor,
            )
        }
    }
}
