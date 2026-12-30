/*
 * Natune (2026)
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.cast
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.natune_bedtime
import com.metrolist.shared.generated.resources.natune_cast
import com.metrolist.shared.generated.resources.natune_player_lyrics
import com.metrolist.shared.generated.resources.natune_player_queue_music
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.generated.resources.sleep_timer
import com.metrolist.shared.ui.natune.kit.NatunePlayerScope
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val DockHeight = 58.dp
private val DockButtonSize = 42.dp
private val DockColor = Color.White

/**
 * Lays out V7 and V8 above Natune's bottom bar, which holds their queue, lyrics, sleep timer and
 * output buttons. [content] receives the space the bar takes.
 */
@Composable
internal fun NatuneV7DockLayout(
    scope: NatunePlayerScope,
    content: @Composable (bottomPadding: Dp) -> Unit,
) {
    val bottomInset = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding()
    Box(Modifier.fillMaxSize()) {
        content(DockHeight + bottomInset)
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                    .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                DockButton(Res.drawable.natune_player_queue_music, stringResource(Res.string.queue), scope.actions.openQueue)
                DockButton(Res.drawable.natune_player_lyrics, stringResource(Res.string.lyrics), scope.actions.toggleLyrics)
                DockButton(
                    icon = Res.drawable.natune_bedtime,
                    description = stringResource(Res.string.sleep_timer),
                    onClick = if (scope.sleepTimerActive) scope.session::cancelSleepTimer else scope.actions.showSleepTimer,
                    active = scope.sleepTimerActive,
                    label = natuneSleepTimeLeft(scope),
                )
            }
            if (scope.supportsCasting) {
                Surface(
                    onClick = scope.actions.openCast,
                    shape = RoundedCornerShape(20.dp),
                    color = DockColor.copy(alpha = if (scope.isCasting) 0.16f else 0.08f),
                    modifier = Modifier.height(36.dp).width(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(Res.drawable.natune_cast),
                            contentDescription = stringResource(Res.string.cast),
                            modifier = Modifier.size(16.dp),
                            tint = DockColor,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DockButton(
    icon: DrawableResource,
    description: String,
    onClick: () -> Unit,
    active: Boolean = false,
    label: String? = null,
) {
    Surface(
        onClick = onClick,
        shape = if (label != null) RoundedCornerShape(20.dp) else CircleShape,
        color = DockColor.copy(alpha = if (active) 0.16f else 0.08f),
        modifier = if (label != null) Modifier.height(DockButtonSize) else Modifier.size(DockButtonSize),
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = if (label != null) 12.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        ) {
            Icon(painterResource(icon), description, Modifier.size(22.dp), tint = DockColor)
            if (label != null) Text(label, style = MaterialTheme.typography.labelMedium, color = DockColor, maxLines = 1)
        }
    }
}
