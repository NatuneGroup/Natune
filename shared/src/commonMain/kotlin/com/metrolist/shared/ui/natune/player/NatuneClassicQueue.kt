/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * The queue the numbered styles open: the playing song's card, which gives way to a compact header
 * once the list scrolls, and the whole queue beneath with reorder, swipe to remove, multi-select and
 * undo. Kotlin Multiplatform port for Natune.
 */

package com.metrolist.shared.ui.natune.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_like
import com.metrolist.shared.generated.resources.add_to_playlist
import com.metrolist.shared.generated.resources.clear
import com.metrolist.shared.generated.resources.close
import com.metrolist.shared.generated.resources.delete
import com.metrolist.shared.generated.resources.drag_to_reorder
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.n_song
import com.metrolist.shared.generated.resources.natune_all_inclusive
import com.metrolist.shared.generated.resources.natune_close
import com.metrolist.shared.generated.resources.natune_drag_handle
import com.metrolist.shared.generated.resources.natune_location_on
import com.metrolist.shared.generated.resources.natune_lock
import com.metrolist.shared.generated.resources.natune_lock_open
import com.metrolist.shared.generated.resources.natune_more_vert
import com.metrolist.shared.generated.resources.natune_player_favorite
import com.metrolist.shared.generated.resources.natune_player_favorite_border
import com.metrolist.shared.generated.resources.natune_player_shuffle
import com.metrolist.shared.generated.resources.natune_queue_delete
import com.metrolist.shared.generated.resources.natune_queue_deselect
import com.metrolist.shared.generated.resources.natune_queue_playlist_add
import com.metrolist.shared.generated.resources.natune_queue_repeat_on
import com.metrolist.shared.generated.resources.natune_queue_repeat_one_on
import com.metrolist.shared.generated.resources.natune_queue_select_all
import com.metrolist.shared.generated.resources.natune_repeat
import com.metrolist.shared.generated.resources.queue_actions
import com.metrolist.shared.generated.resources.queue_autoplay_off
import com.metrolist.shared.generated.resources.queue_autoplaying_similar
import com.metrolist.shared.generated.resources.queue_continue_playing
import com.metrolist.shared.generated.resources.queue_infinite
import com.metrolist.shared.generated.resources.queue_jump_current
import com.metrolist.shared.generated.resources.queue_lock_edits
import com.metrolist.shared.generated.resources.queue_save_playlist
import com.metrolist.shared.generated.resources.queue_source_title
import com.metrolist.shared.generated.resources.queue_time_remaining
import com.metrolist.shared.generated.resources.queue_unlock_edits
import com.metrolist.shared.generated.resources.removed_from_queue
import com.metrolist.shared.generated.resources.repeat
import com.metrolist.shared.generated.resources.select_all
import com.metrolist.shared.generated.resources.shuffle
import com.metrolist.shared.generated.resources.undo
import com.metrolist.shared.generated.resources.unknown
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.NatunePlayingOverlay
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.natune.kit.NatunePlayerScope
import com.metrolist.shared.ui.natune.kit.NatuneQueueItemMenu
import com.metrolist.shared.ui.natune.kit.PlayerControlKind
import com.metrolist.shared.ui.natune.kit.REPEAT_MODE_ALL
import com.metrolist.shared.ui.natune.kit.REPEAT_MODE_OFF
import com.metrolist.shared.ui.natune.kit.REPEAT_MODE_ONE
import com.metrolist.shared.ui.natune.kit.makeTimeString
import com.metrolist.shared.ui.natune.kit.playerControlMotion
import com.metrolist.shared.ui.navigation.NavigationBackHandler
import com.metrolist.shared.ui.player.LocalPlayerPlatform
import com.metrolist.shared.viewmodels.PlayerViewModel.QueueItemUiModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

private val CompactHeaderHeight = 56.dp
private val DragStripHeight = 12.dp
private val CloseDragDistance = 80.dp
private val RowHeight = 64.dp
private val RowCoverSize = 48.dp

/** The now-playing card and the selection spacer come before the rows. */
private const val HEADER_ITEMS = 2

private data class QueueRow(
    val key: Long,
    val item: QueueItemUiModel,
)

/** Where a dragged row landed: after [afterKey], or at the start when it is null. */
private data class QueueDrag(
    val draggedKey: Long,
    val afterKey: Long?,
)

/** The queue-level actions, shared by the now-playing card and the compact header. */
private class QueueHeaderActions(
    val toggleLock: () -> Unit,
    val toggleInfinite: () -> Unit,
    val save: () -> Unit,
    val jumpToCurrent: () -> Unit,
    val clear: () -> Unit,
)

@Composable
internal fun NatuneClassicQueueOverlay(
    scope: NatunePlayerScope,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = Settings.shared
    val locked = settings.isQueueLocked
    val infinite = settings.autoLoadMore
    val background = MaterialTheme.colorScheme.surface
    val content = MaterialTheme.colorScheme.onSurface
    val addToPlaylist = LocalPlayerPlatform.current.rememberPlaylistAdder()
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val headerOffsetPx = with(LocalDensity.current) { CompactHeaderHeight.roundToPx() }

    val queueRows =
        remember(scope.queueItems, scope.queueEntryKeys) {
            scope.queueItems.zip(scope.queueEntryKeys) { item, key -> QueueRow(key, item) }
        }
    val currentKey = queueRows.getOrNull(scope.currentQueueIndex)?.key
    val rows = remember { mutableStateListOf<QueueRow>().apply { addAll(queueRows) } }
    var drag by remember { mutableStateOf<QueueDrag?>(null) }
    var selectedKeys by remember { mutableStateOf(emptySet<Long>()) }
    var menuKey by remember { mutableStateOf<Long?>(null) }
    val selecting = selectedKeys.isNotEmpty()
    val listScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0 }
    }

    NavigationBackHandler(enabled = true, onBack = { if (selecting) selectedKeys = emptySet() else onClose() })

    val reorderableState =
        rememberReorderableLazyListState(lazyListState = listState) onMove@{ from, to ->
            val fromIndex = from.index - HEADER_ITEMS
            val toIndex = to.index - HEADER_ITEMS
            if (fromIndex !in rows.indices || toIndex !in rows.indices) return@onMove
            val draggedKey = drag?.draggedKey ?: rows[fromIndex].key
            val actualFrom = rows.indexOfFirst { it.key == draggedKey }
            if (actualFrom == -1) return@onMove
            rows.add(toIndex, rows.removeAt(actualFrom))
            drag = QueueDrag(draggedKey, rows.getOrNull(toIndex - 1)?.key)
        }

    LaunchedEffect(queueRows, reorderableState.isAnyItemDragging) {
        if (reorderableState.isAnyItemDragging) return@LaunchedEffect
        val completed = drag
        if (completed != null) {
            drag = null
            val source = queueRows.indexOfFirst { it.key == completed.draggedKey }
            val anchor = queueRows.indexOfFirst { it.key == completed.afterKey }
            val destination =
                when {
                    completed.afterKey == null -> 0
                    anchor == -1 -> source
                    source < anchor -> anchor
                    else -> (anchor + 1).coerceAtMost(queueRows.lastIndex)
                }
            if (source != -1 && source != destination &&
                scope.viewModel.moveQueueEntry(queueRows[source].key, queueRows[destination].key)
            ) {
                return@LaunchedEffect
            }
        }
        Snapshot.withMutableSnapshot {
            rows.clear()
            rows.addAll(queueRows)
        }
        val keys = queueRows.mapTo(mutableSetOf()) { it.key }
        selectedKeys = selectedKeys.filterTo(mutableSetOf()) { it in keys }
    }

    suspend fun scrollToCurrent() {
        val index = rows.indexOfFirst { it.key == currentKey }
        // The compact header covers the top of the list once it has moved.
        if (index >= 0) listState.scrollToItem(index + HEADER_ITEMS, -headerOffsetPx)
    }
    LaunchedEffect(Unit) { scrollToCurrent() }

    fun remove(keys: Set<Long>) {
        if (keys.isEmpty() || Settings.shared.isQueueLocked) return
        val removal = scope.viewModel.removeQueueEntries(keys) ?: return
        coroutineScope.launch {
            val result =
                snackbarHostState.showSnackbar(
                    message = getPluralString(Res.plurals.removed_from_queue, keys.size, keys.size),
                    actionLabel = getString(Res.string.undo),
                    duration = SnackbarDuration.Short,
                )
            if (result == SnackbarResult.ActionPerformed) {
                scope.viewModel.restoreQueueItems(listOf(removal))
            } else {
                scope.viewModel.discardQueueUndo(listOf(removal))
            }
        }
    }

    val headerActions =
        QueueHeaderActions(
            toggleLock = { settings.isQueueLocked = !settings.isQueueLocked },
            toggleInfinite = { settings.autoLoadMore = !settings.autoLoadMore },
            save = {
                val songs = scope.viewModel.getQueueSongs(scope.queueEntryKeys.toSet())
                if (songs.isNotEmpty()) addToPlaylist(songs)
            },
            jumpToCurrent = { coroutineScope.launch { scrollToCurrent() } },
            clear = {
                // As in Natune, clearing keeps the playing song and stops the queue refilling itself.
                if (!settings.isQueueLocked) {
                    settings.autoLoadMore = false
                    remove(scope.queueEntryKeys.filterTo(mutableSetOf()) { it != currentKey })
                    selectedKeys = emptySet()
                }
            },
        )

    val systemBars = WindowInsets.systemBars.asPaddingValues()
    val topInset = systemBars.calculateTopPadding()
    val bottomInset = systemBars.calculateBottomPadding()
    Box(modifier = modifier.fillMaxSize().background(background)) {
        Column(Modifier.fillMaxSize().padding(top = topInset)) {
            QueueDragStrip(content, onClose)
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = bottomInset + if (selecting) 104.dp else 16.dp),
                modifier = Modifier.weight(1f),
            ) {
                item(key = "queue_header", contentType = "queue_header") {
                    QueueSongHeader(scope, locked, infinite, content, headerActions)
                }
                item(key = "queue_selection_spacer", contentType = "queue_selection_spacer") {
                    Spacer(Modifier.animateContentSize().height(if (selecting) 48.dp else 0.dp))
                }
                items(items = rows, key = { it.key }, contentType = { "queue_item" }) { row ->
                    ReorderableItem(state = reorderableState, key = row.key) {
                        val isActive = row.key == currentKey
                        val rowContent: @Composable () -> Unit = {
                            QueueRowContent(
                                item = row.item,
                                isActive = isActive,
                                isPlaying = isActive && scope.isPlaying,
                                isSelected = row.key in selectedKeys,
                                modifier =
                                    Modifier
                                        .background(background)
                                        .combinedClickable(
                                            onClick = {
                                                when {
                                                    selecting -> {
                                                        selectedKeys =
                                                            if (row.key in selectedKeys) selectedKeys - row.key else selectedKeys + row.key
                                                    }

                                                    isActive -> {
                                                        scope.actions.togglePlayPause()
                                                    }

                                                    else -> {
                                                        scope.actions.playQueueEntry(row.key)
                                                    }
                                                }
                                            },
                                            onLongClick = { selectedKeys = setOf(row.key) },
                                        ),
                            ) {
                                IconButton(onClick = { menuKey = row.key }) {
                                    Icon(painterResource(Res.drawable.natune_more_vert), stringResource(Res.string.more_options))
                                }
                                if (!locked) {
                                    IconButton(onClick = {}, modifier = Modifier.draggableHandle()) {
                                        Icon(painterResource(Res.drawable.natune_drag_handle), stringResource(Res.string.drag_to_reorder))
                                    }
                                }
                            }
                        }
                        if (locked) {
                            rowContent()
                        } else {
                            val dismissState = rememberSwipeToDismissBoxState(positionalThreshold = { it })
                            LaunchedEffect(dismissState.currentValue) {
                                if (dismissState.currentValue != SwipeToDismissBoxValue.Settled) {
                                    remove(setOf(row.key))
                                    dismissState.reset()
                                }
                            }
                            SwipeToDismissBox(state = dismissState, backgroundContent = {}) { rowContent() }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = listScrolled,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = topInset + DragStripHeight),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            QueueCompactHeader(scope, locked, infinite, background, content, headerActions)
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = bottomInset + if (selecting) 96.dp else 16.dp),
        )

        AnimatedVisibility(
            visible = selecting,
            enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
            exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = bottomInset),
        ) {
            QueueSelectionToolbar(
                allSelected = selectedKeys.size == rows.size,
                onClose = { selectedKeys = emptySet() },
                onToggleSelectAll = {
                    selectedKeys = if (selectedKeys.size == rows.size) emptySet() else rows.mapTo(mutableSetOf()) { it.key }
                },
                onAddToPlaylist = { addToPlaylist(scope.viewModel.getQueueSongs(selectedKeys)) },
                onDelete = {
                    remove(selectedKeys)
                    selectedKeys = emptySet()
                },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }

    menuKey?.let { key -> NatuneQueueItemMenu(scope = scope, entryKey = key, onDismiss = { menuKey = null }) }
}

/** Tapping the strip or dragging it down closes the queue. */
@Composable
private fun QueueDragStrip(
    color: Color,
    onClose: () -> Unit,
) {
    val closeDistancePx = with(LocalDensity.current) { CloseDragDistance.toPx() }
    var dragged by remember { mutableFloatStateOf(0f) }
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .draggable(
                    state = rememberDraggableState { delta -> dragged += delta },
                    orientation = Orientation.Vertical,
                    onDragStarted = { dragged = 0f },
                    onDragStopped = { if (dragged > closeDistancePx) onClose() },
                ).clickable(onClick = onClose)
                .padding(top = 4.dp, bottom = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .width(48.dp)
                .height(5.dp)
                .clip(RoundedCornerShape(2.5.dp))
                .background(color.copy(alpha = 0.4f)),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun QueueSongHeader(
    scope: NatunePlayerScope,
    locked: Boolean,
    infinite: Boolean,
    color: Color,
    actions: QueueHeaderActions,
) {
    val items = scope.queueItems
    val durationsKnown = items.isNotEmpty() && items.all { (it.duration ?: 0L) > 0L }
    val unknown = stringResource(Res.string.unknown)
    val remainingMs =
        (items.drop(scope.currentQueueIndex.coerceAtLeast(0)).sumOf { it.duration ?: 0L } - scope.positionProvider()).coerceAtLeast(0L)
    val details =
        pluralStringResource(Res.plurals.n_song, items.size, items.size) + "  •  " +
            (if (durationsKnown) makeTimeString(items.sumOf { it.duration ?: 0L }) else unknown) + "  •  " +
            stringResource(Res.string.queue_time_remaining, if (durationsKnown) makeTimeString(remainingMs) else unknown)

    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            QueueHeaderSong(scope, color, compact = false, modifier = Modifier.weight(1f))
            IconButton(onClick = scope.actions.toggleLike, modifier = Modifier.size(40.dp)) {
                Icon(
                    painter =
                        painterResource(
                            if (scope.isLiked) Res.drawable.natune_player_favorite else Res.drawable.natune_player_favorite_border,
                        ),
                    contentDescription = stringResource(Res.string.action_like),
                    tint = if (scope.isLiked) MaterialTheme.colorScheme.primary else color,
                    modifier = Modifier.size(24.dp).playerControlMotion(PlayerControlKind.Like, scope.isLiked),
                )
            }
            QueueIcon(
                Res.drawable.natune_more_vert,
                stringResource(Res.string.more_options),
                color.copy(alpha = 0.7f),
                scope.actions.showMenu,
            )
        }
        Spacer(Modifier.height(2.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                scope.uiState.queueTitle?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = stringResource(Res.string.queue_source_title, it),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium,
                        color = color,
                    )
                }
                Text(
                    text = details,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelSmall,
                    color = color.copy(alpha = 0.6f),
                )
            }
            QueueIcon(
                icon = if (locked) Res.drawable.natune_lock else Res.drawable.natune_lock_open,
                description = stringResource(if (locked) Res.string.queue_unlock_edits else Res.string.queue_lock_edits),
                tint = color.copy(alpha = 0.7f),
                onClick = actions.toggleLock,
            )
            QueueIcon(Res.drawable.natune_queue_playlist_add, stringResource(Res.string.queue_save_playlist), color, actions.save)
            QueueIcon(Res.drawable.natune_location_on, stringResource(Res.string.queue_jump_current), color, actions.jumpToCurrent)
            QueueIcon(
                icon = Res.drawable.natune_queue_delete,
                description = stringResource(Res.string.clear),
                tint = MaterialTheme.colorScheme.error,
                onClick = actions.clear,
            )
        }
        Spacer(Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val colors =
                ToggleButtonDefaults.colors(
                    containerColor = color.copy(alpha = 0.12f),
                    contentColor = color,
                    checkedContainerColor = color.copy(alpha = 0.22f),
                    checkedContentColor = color,
                )
            val infiniteColors =
                ToggleButtonDefaults.colors(
                    containerColor = color.copy(alpha = 0.12f),
                    contentColor = color.copy(alpha = 0.5f),
                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                    checkedContentColor = MaterialTheme.colorScheme.onPrimary,
                )
            ToggleButton(
                checked = scope.isShuffleOn,
                onCheckedChange = { scope.actions.toggleShuffle() },
                modifier = Modifier.weight(1f).height(40.dp),
                shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                colors = colors,
            ) {
                Icon(
                    painter = painterResource(Res.drawable.natune_player_shuffle),
                    contentDescription = stringResource(Res.string.shuffle),
                    modifier = Modifier.size(22.dp).playerControlMotion(PlayerControlKind.Shuffle, scope.isShuffleOn),
                )
            }
            ToggleButton(
                checked = scope.repeatMode != REPEAT_MODE_OFF,
                onCheckedChange = { scope.actions.cycleRepeat() },
                modifier = Modifier.weight(1f).height(40.dp),
                shapes = ButtonGroupDefaults.connectedMiddleButtonShapes(),
                colors = colors,
            ) {
                Icon(
                    painter = painterResource(repeatIcon(scope.repeatMode)),
                    contentDescription = stringResource(Res.string.repeat),
                    modifier = Modifier.size(22.dp).playerControlMotion(PlayerControlKind.Repeat, scope.repeatMode),
                )
            }
            ToggleButton(
                checked = infinite,
                onCheckedChange = { actions.toggleInfinite() },
                modifier = Modifier.weight(1f).height(40.dp),
                shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                colors = infiniteColors,
            ) {
                Icon(
                    painter = painterResource(Res.drawable.natune_all_inclusive),
                    contentDescription = stringResource(Res.string.queue_infinite),
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(Res.string.queue_continue_playing),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = color,
            )
            Text(
                text = stringResource(if (infinite) Res.string.queue_autoplaying_similar else Res.string.queue_autoplay_off),
                style = MaterialTheme.typography.labelMedium,
                color = color.copy(alpha = 0.5f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        HorizontalDivider(color = color.copy(alpha = 0.08f), thickness = 1.dp)
    }
}

@Composable
private fun QueueCompactHeader(
    scope: NatunePlayerScope,
    locked: Boolean,
    infinite: Boolean,
    background: Color,
    color: Color,
    actions: QueueHeaderActions,
) {
    var menuOpen by remember { mutableStateOf(false) }

    fun run(action: () -> Unit) {
        menuOpen = false
        action()
    }
    val primary = MaterialTheme.colorScheme.primary
    val inactive = color.copy(alpha = 0.7f)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(CompactHeaderHeight)
                .background(background)
                .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        QueueHeaderSong(scope, color, compact = true, modifier = Modifier.weight(1f))
        QueueIcon(
            icon = Res.drawable.natune_player_shuffle,
            description = stringResource(Res.string.shuffle),
            tint = if (scope.isShuffleOn) primary else inactive,
            onClick = scope.actions.toggleShuffle,
        )
        QueueIcon(
            icon = repeatIcon(scope.repeatMode),
            description = stringResource(Res.string.repeat),
            tint = if (scope.repeatMode != REPEAT_MODE_OFF) primary else inactive,
            onClick = scope.actions.cycleRepeat,
        )
        Box {
            QueueIcon(Res.drawable.natune_more_vert, stringResource(Res.string.queue_actions), inactive) { menuOpen = true }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(if (locked) Res.string.queue_unlock_edits else Res.string.queue_lock_edits)) },
                    leadingIcon = {
                        Icon(painterResource(if (locked) Res.drawable.natune_lock_open else Res.drawable.natune_lock), null)
                    },
                    onClick = { run(actions.toggleLock) },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.queue_save_playlist)) },
                    leadingIcon = { Icon(painterResource(Res.drawable.natune_queue_playlist_add), null) },
                    onClick = { run(actions.save) },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.queue_jump_current)) },
                    leadingIcon = { Icon(painterResource(Res.drawable.natune_location_on), null) },
                    onClick = { run(actions.jumpToCurrent) },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.queue_infinite)) },
                    leadingIcon = { Icon(painterResource(Res.drawable.natune_all_inclusive), null) },
                    trailingIcon = { Checkbox(checked = infinite, onCheckedChange = null) },
                    onClick = { run(actions.toggleInfinite) },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.clear)) },
                    leadingIcon = {
                        Icon(painterResource(Res.drawable.natune_queue_delete), null, tint = MaterialTheme.colorScheme.error)
                    },
                    onClick = { run(actions.clear) },
                )
            }
        }
    }
}

@Composable
private fun QueueHeaderSong(
    scope: NatunePlayerScope,
    color: Color,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
    ) {
        AsyncImage(
            url = scope.artworkUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier =
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(if (compact) 8.dp else 10.dp))
                    .background(color.copy(alpha = 0.06f)),
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = scope.title,
                style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = color,
            )
            Text(
                text = scope.artistNames,
                style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = color.copy(alpha = 0.6f),
            )
        }
    }
}

@Composable
private fun QueueRowContent(
    item: QueueItemUiModel,
    isActive: Boolean,
    isPlaying: Boolean,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val container =
        when {
            isSelected -> scheme.primaryContainer
            isActive -> scheme.secondaryContainer
            else -> Color.Transparent
        }
    val titleColor =
        when {
            isSelected -> scheme.onPrimaryContainer
            isActive -> scheme.onSecondaryContainer
            else -> scheme.onSurface
        }
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = RowHeight)
                .padding(horizontal = 8.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(container),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.padding(8.dp).size(RowCoverSize).clip(RoundedCornerShape(10.dp))) {
            AsyncImage(
                url = item.thumbnail,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            NatunePlayingOverlay(isActive, isPlaying)
        }
        Column(Modifier.weight(1f).padding(horizontal = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = titleColor,
            )
            val duration = item.duration?.takeIf { it > 0L }?.let(::makeTimeString)
            Text(
                text = listOfNotNull(item.artists.takeIf { it.isNotBlank() }, duration).joinToString(" • "),
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (isActive || isSelected) titleColor.copy(alpha = 0.7f) else scheme.onSurfaceVariant,
            )
        }
        trailing()
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun QueueSelectionToolbar(
    allSelected: Boolean,
    onClose: () -> Unit,
    onToggleSelectAll: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    HorizontalFloatingToolbar(
        expanded = true,
        floatingActionButton = {
            FloatingToolbarDefaults.VibrantFloatingActionButton(
                onClick = onClose,
                containerColor = scheme.surfaceContainerHighest,
                contentColor = scheme.onSurface,
            ) {
                Icon(painterResource(Res.drawable.natune_close), stringResource(Res.string.close), Modifier.size(22.dp))
            }
        },
        modifier = modifier.widthIn(max = 420.dp),
        colors = FloatingToolbarDefaults.standardFloatingToolbarColors(toolbarContainerColor = scheme.surfaceContainerHigh),
    ) {
        QueueIcon(
            icon = if (allSelected) Res.drawable.natune_queue_deselect else Res.drawable.natune_queue_select_all,
            description = stringResource(Res.string.select_all),
            tint = scheme.onSurface,
            onClick = onToggleSelectAll,
        )
        QueueIcon(Res.drawable.natune_queue_playlist_add, stringResource(Res.string.add_to_playlist), scheme.primary, onAddToPlaylist)
        QueueIcon(Res.drawable.natune_queue_delete, stringResource(Res.string.delete), scheme.error, onDelete)
    }
}

@Composable
private fun QueueIcon(
    icon: DrawableResource,
    description: String,
    tint: Color,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick, modifier = Modifier.size(40.dp)) {
        Icon(painterResource(icon), description, Modifier.size(22.dp), tint = tint)
    }
}

private fun repeatIcon(repeatMode: Int): DrawableResource =
    when (repeatMode) {
        REPEAT_MODE_ONE -> Res.drawable.natune_queue_repeat_one_on
        REPEAT_MODE_ALL -> Res.drawable.natune_queue_repeat_on
        else -> Res.drawable.natune_repeat
    }
