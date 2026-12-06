/*
 * Natune (2026)
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.player.v9

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.natune_bedtime
import com.metrolist.shared.generated.resources.natune_player_more_horiz
import com.metrolist.shared.generated.resources.natune_player_repeat
import com.metrolist.shared.generated.resources.natune_player_repeat_one
import com.metrolist.shared.generated.resources.natune_player_shuffle
import com.metrolist.shared.generated.resources.repeat_mode_all
import com.metrolist.shared.generated.resources.repeat_mode_off
import com.metrolist.shared.generated.resources.repeat_mode_one
import com.metrolist.shared.generated.resources.shuffle
import com.metrolist.shared.generated.resources.sleep_timer
import com.metrolist.shared.generated.resources.stream_details
import com.metrolist.shared.ui.natune.kit.LocalPlayerPresentation
import com.metrolist.shared.ui.natune.kit.NatunePlayerScope
import com.metrolist.shared.ui.natune.kit.PlayerControlKind
import com.metrolist.shared.ui.natune.kit.REPEAT_MODE_ALL
import com.metrolist.shared.ui.natune.kit.REPEAT_MODE_OFF
import com.metrolist.shared.ui.natune.kit.REPEAT_MODE_ONE
import com.metrolist.shared.ui.natune.kit.StreamInfoDialog
import com.metrolist.shared.ui.natune.kit.playerControlMotion
import com.metrolist.shared.ui.natune.kit.rememberStreamDetails
import com.metrolist.shared.ui.natune.player.natuneSleepTimeLeft
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val RailHeight = 72.dp
private val RailBottomSpace = 8.dp
private val TimerHeight = 34.dp
private val TimerBottomSpace = 8.dp
private val CodecHeight = 24.dp

/** The space [V9Dock] takes at the bottom of the player. */
@Composable
internal fun v9DockHeight(scope: NatunePlayerScope): Dp {
    val inset = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding()
    val timer = if (scope.sleepTimerActive) TimerHeight + TimerBottomSpace else 0.dp
    val codec = if (LocalPlayerPresentation.current.showCodec) CodecHeight else 0.dp
    return RailHeight + RailBottomSpace + timer + codec + inset
}

/** V9's shuffle, repeat and menu rail, below the codec details and a running sleep timer. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun V9Dock(
    scope: NatunePlayerScope,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    val buttonColor = contentColor.copy(alpha = 0.08f)
    val colors =
        ToggleButtonDefaults.colors(
            containerColor = buttonColor,
            contentColor = contentColor.copy(alpha = 0.76f),
            checkedContainerColor = contentColor.copy(alpha = 0.18f),
            checkedContentColor = contentColor,
        )
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                .padding(bottom = RailBottomSpace),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (LocalPlayerPresentation.current.showCodec) {
            val streamSummary = rememberStreamDetails()
            var showDetails by remember { mutableStateOf(false) }
            // Keeps its height until the stream resolves, so the player does not jump.
            Box(Modifier.height(CodecHeight).padding(horizontal = 30.dp), contentAlignment = Alignment.Center) {
                if (streamSummary != null) {
                    Text(
                        text = streamSummary,
                        modifier =
                            Modifier.clickable(role = Role.Button, onClickLabel = stringResource(Res.string.stream_details)) {
                                showDetails = true
                            },
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = contentColor.copy(alpha = 0.6f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (showDetails) StreamInfoDialog(onDismiss = { showDetails = false })
        }
        if (scope.sleepTimerActive) {
            Surface(
                onClick = scope.session::cancelSleepTimer,
                shape = RoundedCornerShape(18.dp),
                color = buttonColor,
                modifier = Modifier.padding(bottom = TimerBottomSpace).height(TimerHeight),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.natune_bedtime),
                        contentDescription = stringResource(Res.string.sleep_timer),
                        tint = contentColor,
                        modifier = Modifier.size(18.dp),
                    )
                    natuneSleepTimeLeft(scope)?.let {
                        Text(it, style = MaterialTheme.typography.labelMedium, color = contentColor, maxLines = 1)
                    }
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(42.dp),
            color = contentColor.copy(alpha = 0.14f),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 52.dp).height(RailHeight),
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            ) {
                ToggleButton(
                    checked = scope.isShuffleOn,
                    onCheckedChange = { scope.actions.toggleShuffle() },
                    modifier = Modifier.weight(1f).height(56.dp),
                    shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                    colors = colors,
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.natune_player_shuffle),
                        contentDescription = stringResource(Res.string.shuffle),
                        modifier = Modifier.size(26.dp).playerControlMotion(PlayerControlKind.Shuffle, scope.isShuffleOn),
                    )
                }
                val repeatMode = scope.repeatMode
                ToggleButton(
                    checked = repeatMode != REPEAT_MODE_OFF,
                    onCheckedChange = { scope.actions.cycleRepeat() },
                    modifier = Modifier.weight(1f).height(56.dp),
                    shapes = ButtonGroupDefaults.connectedMiddleButtonShapes(),
                    colors = colors,
                ) {
                    Icon(
                        painter =
                            painterResource(
                                if (repeatMode == REPEAT_MODE_ONE) {
                                    Res.drawable.natune_player_repeat_one
                                } else {
                                    Res.drawable.natune_player_repeat
                                },
                            ),
                        contentDescription =
                            stringResource(
                                when (repeatMode) {
                                    REPEAT_MODE_ONE -> Res.string.repeat_mode_one
                                    REPEAT_MODE_ALL -> Res.string.repeat_mode_all
                                    else -> Res.string.repeat_mode_off
                                },
                            ),
                        modifier = Modifier.size(26.dp).playerControlMotion(PlayerControlKind.Repeat, repeatMode),
                    )
                }
                Surface(
                    onClick = scope.actions.showMenu,
                    shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp, topEnd = 34.dp, bottomEnd = 34.dp),
                    color = buttonColor,
                    modifier = Modifier.weight(1f).height(56.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(Res.drawable.natune_player_more_horiz),
                            contentDescription = stringResource(Res.string.more_options),
                            tint = contentColor,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }
        }
    }
}
