/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * Apple Music player style — the in-place queue: the infinite / repeat / sleep pills, the
 * lockable, reorderable and swipe-to-remove list of what is playing and what comes next. The
 * TikTok style reuses it as its queue. Kotlin Multiplatform port for Natune.
 */

package com.metrolist.shared.ui.natune.player.applemusic

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.close_dialog
import com.metrolist.shared.generated.resources.drag_to_reorder
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.natune_all_inclusive
import com.metrolist.shared.generated.resources.natune_bedtime
import com.metrolist.shared.generated.resources.natune_drag_handle
import com.metrolist.shared.generated.resources.natune_lock
import com.metrolist.shared.generated.resources.natune_lock_open
import com.metrolist.shared.generated.resources.natune_more_vert
import com.metrolist.shared.generated.resources.natune_player_close
import com.metrolist.shared.generated.resources.natune_player_graphic_eq
import com.metrolist.shared.generated.resources.natune_repeat
import com.metrolist.shared.generated.resources.natune_repeat_one
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.generated.resources.queue_infinite
import com.metrolist.shared.generated.resources.queue_lock_edits
import com.metrolist.shared.generated.resources.queue_unlock_edits
import com.metrolist.shared.generated.resources.remove_from_queue
import com.metrolist.shared.generated.resources.repeat_mode_all
import com.metrolist.shared.generated.resources.sleep_timer
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.natune.kit.NatunePlayerScope
import com.metrolist.shared.ui.natune.kit.NatuneQueueExtrasBar
import com.metrolist.shared.ui.natune.kit.NatuneQueueItemMenu
import com.metrolist.shared.ui.natune.kit.PlayerControlKind
import com.metrolist.shared.ui.natune.kit.REPEAT_MODE_OFF
import com.metrolist.shared.ui.natune.kit.REPEAT_MODE_ONE
import com.metrolist.shared.ui.natune.kit.makeTimeString
import com.metrolist.shared.ui.natune.kit.playerControlMotion
import com.metrolist.shared.viewmodels.PlayerViewModel.QueueItemUiModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

private val QueuePillHeight = 40.dp
private val QueuePillCornerRadius = 16.dp

private data class AmQueueRow(
    val key: Long,
    val item: QueueItemUiModel,
)

private data class AmQueueDragInfo(
    val draggedKey: Long,
    val destinationKey: Long?,
)

@Composable
fun AppleMusicQueueSheet(
    scope: NatunePlayerScope,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null,
) {
    val actions = scope.actions
    val repeatMode = scope.repeatMode
    var locked by remember { mutableStateOf(Settings.shared.isQueueLocked) }
    var infiniteQueueEnabled by remember { mutableStateOf(Settings.shared.autoLoadMore) }
    val sleepTimerState by scope.session.sleepTimerState.collectAsState()
    val queueActionScope = rememberCoroutineScope()
    val infiniteQueueLabel = stringResource(Res.string.queue_infinite)
    var menuEntryKey by remember { mutableStateOf<Long?>(null) }

    val adaptivePrimary = Color.White
    val adaptiveSecondary = Color.White.copy(alpha = 0.7f)
    val adaptiveSurface = Color.White.copy(alpha = 0.2f)

    val queueRows =
        remember(
            scope.queueItems,
            scope.queueEntryKeys,
        ) { scope.queueItems.zip(scope.queueEntryKeys) { item, key -> AmQueueRow(key, item) } }
    val currentIndex = scope.currentQueueIndex
    val currentPlayingKey = queueRows.getOrNull(currentIndex)?.key
    val lazyListState = rememberLazyListState()
    val mutableQueueRows = remember { mutableStateListOf<AmQueueRow>() }
    var dragInfo by remember { mutableStateOf<AmQueueDragInfo?>(null) }
    var justCommittedDragKey by remember { mutableStateOf<Long?>(null) }

    val reorderableState =
        rememberReorderableLazyListState(lazyListState = lazyListState) onMove@{ from, to ->
            val fromIndex = from.index
            val toIndex = to.index
            if (fromIndex !in mutableQueueRows.indices || toIndex !in mutableQueueRows.indices) return@onMove
            val draggedKey = dragInfo?.draggedKey ?: mutableQueueRows[fromIndex].key
            val actualFrom = mutableQueueRows.indexOfFirst { it.key == draggedKey }
            if (actualFrom == -1) return@onMove
            mutableQueueRows.add(toIndex, mutableQueueRows.removeAt(actualFrom))
            val destinationKey = if (toIndex == 0) currentPlayingKey else mutableQueueRows.getOrNull(toIndex - 1)?.key
            dragInfo = AmQueueDragInfo(draggedKey, destinationKey)
        }

    LaunchedEffect(queueRows, currentIndex, reorderableState.isAnyItemDragging) {
        if (reorderableState.isAnyItemDragging) return@LaunchedEffect
        val completedDrag = dragInfo
        if (completedDrag != null) {
            val sourceIndex = queueRows.indexOfFirst { it.key == completedDrag.draggedKey }
            val destinationAnchorIndex = queueRows.indexOfFirst { it.key == completedDrag.destinationKey }
            dragInfo = null
            if (sourceIndex != -1) {
                val destinationIndex =
                    when {
                        destinationAnchorIndex == -1 -> 0
                        sourceIndex < destinationAnchorIndex -> destinationAnchorIndex
                        else -> (destinationAnchorIndex + 1).coerceAtMost(queueRows.lastIndex)
                    }
                if (sourceIndex != destinationIndex) {
                    actions.moveQueueEntry(queueRows[sourceIndex].key, queueRows[destinationIndex].key)
                    justCommittedDragKey = completedDrag.draggedKey
                    return@LaunchedEffect
                }
            }
        }
        if (justCommittedDragKey != null) {
            justCommittedDragKey = null
            return@LaunchedEffect
        }
        Snapshot.withMutableSnapshot {
            mutableQueueRows.clear()
            mutableQueueRows.addAll(queueRows.drop(currentIndex.coerceAtLeast(0)))
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val pillShape = RoundedCornerShape(QueuePillCornerRadius)
            val activeColor = adaptivePrimary.copy(alpha = 0.25f)
            val inactiveColor = adaptivePrimary.copy(alpha = 0.1f)
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .height(QueuePillHeight)
                        .background(if (infiniteQueueEnabled) activeColor else inactiveColor, pillShape)
                        .clip(pillShape)
                        .semantics { contentDescription = infiniteQueueLabel }
                        .toggleable(value = infiniteQueueEnabled, role = Role.Switch) { enabled ->
                            infiniteQueueEnabled = enabled
                            Settings.shared.autoLoadMore = enabled
                        },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(Res.drawable.natune_all_inclusive),
                    contentDescription = null,
                    tint = adaptivePrimary,
                    modifier = Modifier.size(24.dp),
                )
            }
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .height(QueuePillHeight)
                        .background(if (repeatMode != REPEAT_MODE_OFF) activeColor else inactiveColor, pillShape)
                        .clip(pillShape)
                        .clickable(onClick = actions.cycleRepeat),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter =
                        painterResource(
                            if (repeatMode ==
                                REPEAT_MODE_ONE
                            ) {
                                Res.drawable.natune_repeat_one
                            } else {
                                Res.drawable.natune_repeat
                            },
                        ),
                    contentDescription = stringResource(Res.string.repeat_mode_all),
                    tint = adaptivePrimary,
                    modifier = Modifier.size(24.dp).playerControlMotion(PlayerControlKind.Repeat, repeatMode),
                )
            }
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .height(QueuePillHeight)
                        .background(if (sleepTimerState.isActive) activeColor else inactiveColor, pillShape)
                        .clip(pillShape)
                        .clickable { if (sleepTimerState.isActive) scope.session.cancelSleepTimer() else actions.showSleepTimer() },
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(Res.drawable.natune_bedtime),
                        contentDescription = stringResource(Res.string.sleep_timer),
                        tint = adaptivePrimary,
                        modifier = Modifier.size(24.dp),
                    )
                    val remaining = sleepTimerState.remainingMs
                    if (sleepTimerState.isActive && remaining != null) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = makeTimeString(remaining.coerceAtLeast(0L)),
                            style = MaterialTheme.typography.labelSmall,
                            color = adaptivePrimary,
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.queue),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = adaptivePrimary,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onClose != null) {
                    IconButton(onClick = onClose) {
                        Icon(
                            painter = painterResource(Res.drawable.natune_player_close),
                            contentDescription = stringResource(Res.string.close_dialog),
                            tint = adaptiveSecondary,
                        )
                    }
                }
                IconButton(
                    onClick = {
                        locked = !locked
                        Settings.shared.isQueueLocked = locked
                    },
                ) {
                    Icon(
                        painter = painterResource(if (locked) Res.drawable.natune_lock else Res.drawable.natune_lock_open),
                        contentDescription = stringResource(if (locked) Res.string.queue_unlock_edits else Res.string.queue_lock_edits),
                        tint = adaptiveSecondary,
                    )
                }
            }
        }

        NatuneQueueExtrasBar(
            scope = scope,
            onJumpToCurrent = { queueActionScope.launch { lazyListState.animateScrollToItem(0) } },
            contentColor = adaptivePrimary,
            modifier = Modifier.padding(horizontal = 24.dp),
        )

        LazyColumn(state = lazyListState, contentPadding = PaddingValues(bottom = 16.dp, top = 4.dp), modifier = Modifier.weight(1f)) {
            itemsIndexed(items = mutableQueueRows, key = { _, row -> row.key }) { _, row ->
                ReorderableItem(state = reorderableState, key = row.key) {
                    val isActive = row.key == currentPlayingKey
                    val dismissBoxState = rememberSwipeToDismissBoxState(positionalThreshold = { totalDistance -> totalDistance })
                    var processedDismiss by remember { mutableStateOf(false) }
                    LaunchedEffect(dismissBoxState.currentValue) {
                        val dv = dismissBoxState.currentValue
                        if (!processedDismiss && (dv == SwipeToDismissBoxValue.StartToEnd || dv == SwipeToDismissBoxValue.EndToStart)) {
                            processedDismiss = true
                            if (isActive) dismissBoxState.reset() else actions.removeQueueEntry(row.key)
                        }
                        if (dv == SwipeToDismissBoxValue.Settled) processedDismiss = false
                    }
                    val content: @Composable () -> Unit = {
                        val rowBg = if (isActive) adaptiveSurface.copy(alpha = 0.22f) else adaptiveSurface.copy(alpha = 0.10f)
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 2.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(rowBg)
                                    .clickable { actions.playQueueEntry(row.key) },
                        ) {
                            AmQueueRowContent(
                                item = row.item,
                                isActive = isActive,
                                isPlaying = scope.isPlaying && isActive,
                                trailing = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { menuEntryKey = row.key }) {
                                            Icon(
                                                painter = painterResource(Res.drawable.natune_more_vert),
                                                contentDescription = stringResource(Res.string.more_options),
                                                tint = adaptivePrimary,
                                            )
                                        }
                                        if (!locked) {
                                            IconButton(onClick = { }, modifier = Modifier.draggableHandle()) {
                                                Icon(
                                                    painter = painterResource(Res.drawable.natune_drag_handle),
                                                    contentDescription = stringResource(Res.string.drag_to_reorder),
                                                    tint = adaptivePrimary,
                                                )
                                            }
                                        }
                                    }
                                },
                            )
                        }
                    }
                    if (locked) {
                        content()
                    } else {
                        SwipeToDismissBox(
                            state = dismissBoxState,
                            backgroundContent = {
                                val color by animateColorAsState(
                                    targetValue =
                                        if (dismissBoxState.targetValue ==
                                            SwipeToDismissBoxValue.Settled
                                        ) {
                                            Color.Transparent
                                        } else {
                                            MaterialTheme.colorScheme.error
                                        },
                                    label = "swipeDismissBg",
                                )
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxSize()
                                            .padding(
                                                vertical = 4.dp,
                                                horizontal = 16.dp,
                                            ).clip(RoundedCornerShape(12.dp))
                                            .background(color),
                                    contentAlignment = Alignment.CenterEnd,
                                ) {
                                    val iconAlpha by animateFloatAsState(
                                        targetValue = if (dismissBoxState.targetValue != SwipeToDismissBoxValue.Settled) 1f else 0f,
                                        label = "iconAlpha",
                                    )
                                    Text(
                                        text = stringResource(Res.string.remove_from_queue),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onError,
                                        modifier = Modifier.padding(end = 16.dp).alpha(iconAlpha),
                                    )
                                }
                            },
                            content = { content() },
                            enableDismissFromStartToEnd = false,
                        )
                    }
                }
            }
        }
    }

    menuEntryKey?.let { key -> NatuneQueueItemMenu(scope = scope, entryKey = key, onDismiss = { menuEntryKey = null }) }
}

/** One queue row: artwork (an equaliser over it while playing), title, artists and the trailing actions. */
@Composable
private fun AmQueueRowContent(
    item: QueueItemUiModel,
    isActive: Boolean,
    isPlaying: Boolean,
    trailing: @Composable () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)), contentAlignment = Alignment.Center) {
            AsyncImage(url = item.thumbnail, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            if (isActive) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)), contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(Res.drawable.natune_player_graphic_eq),
                        contentDescription = null,
                        tint = Color.White.copy(alpha = if (isPlaying) 1f else 0.6f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.artists,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        trailing()
    }
}
