/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * Player design ported from Flamingo (yos.music.player) by shouryadixit — GPLv3,
 * https://github.com/shouryadixitisverycool/Flamingo
 * Flamingo's queue page: history, the playing row and a reorderable, swipeable up-next list.
 * Kotlin Multiplatform port for Natune.
 */

package com.metrolist.shared.ui.natune.player.flamingo

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseOutQuart
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.flamingo_queue_empty_desc
import com.metrolist.shared.generated.resources.flamingo_queue_empty_title
import com.metrolist.shared.generated.resources.flamingo_queue_header_count
import com.metrolist.shared.generated.resources.flamingo_queue_header_title
import com.metrolist.shared.generated.resources.flamingo_queue_up_next
import com.metrolist.shared.generated.resources.natune_flamingo_np_repeat
import com.metrolist.shared.generated.resources.natune_flamingo_np_repeatone
import com.metrolist.shared.generated.resources.natune_flamingo_np_shuffle
import com.metrolist.shared.generated.resources.natune_flamingo_queue_empty
import com.metrolist.shared.generated.resources.natune_flamingo_queue_reorder
import com.metrolist.shared.generated.resources.natune_flamingo_swipe_delete
import com.metrolist.shared.generated.resources.natune_flamingo_swipe_queue
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.haptics.rememberMetrolistHaptics
import com.metrolist.shared.ui.natune.kit.FlamingoHaptics
import com.metrolist.shared.ui.natune.kit.FlamingoSmoothCornerShape
import com.metrolist.shared.ui.natune.kit.NatunePlayerScope
import com.metrolist.shared.ui.natune.kit.NatuneQueueExtrasBar
import com.metrolist.shared.ui.natune.kit.PlayerControlKind
import com.metrolist.shared.ui.natune.kit.REPEAT_MODE_ALL
import com.metrolist.shared.ui.natune.kit.REPEAT_MODE_ONE
import com.metrolist.shared.ui.natune.kit.ShadowImageWithCache
import com.metrolist.shared.ui.natune.kit.overlayEffect
import com.metrolist.shared.ui.natune.kit.playerControlMotion
import com.metrolist.shared.viewmodels.PlayerViewModel.QueueItemUiModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import kotlin.math.abs

private val QueueRowHeight = 64.dp
private val QueueDraggingItemShape = RoundedCornerShape(0.dp)

// Alpha-mask stops for the queue list's vertical edge fade (cached, never rebuilt per draw).
private val FlamingoQueueEdgeFadeStops = listOf(Color.Transparent) + List(14) { Color.Black } + listOf(Color.Transparent)

/** One queue row: its stable entry key and what it shows. */
private data class FlamingoQueueRow(
    val key: Long,
    val item: QueueItemUiModel,
)

private data class FlamingoQueueDragInfo(
    val draggedKey: Long,
    val destinationKey: Long?,
)

@Composable
internal fun FlamingoQueueHeading(
    count: Int,
    modifier: Modifier,
    subtitleModifier: Modifier,
) {
    Column(modifier) {
        Text(
            text = stringResource(Res.string.flamingo_queue_header_title),
            fontSize = 16.5.sp,
            fontWeight = FontWeight.Medium,
        )
        Text(
            text = stringResource(Res.string.flamingo_queue_header_count, count),
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = subtitleModifier,
        )
    }
}

@Composable
internal fun ColumnScope.FlamingoPlayingList(
    scope: NatunePlayerScope,
    bottomOverlayPx: () -> Float = { 0f },
    onControlsPoke: () -> Unit = {},
) {
    val haptics = rememberMetrolistHaptics()
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val actions = scope.actions
    val shuffleModeEnabled = scope.isShuffleOn
    val repeatMode = scope.repeatMode
    val queueRows =
        remember(scope.queueItems, scope.queueEntryKeys) {
            scope.queueItems.zip(scope.queueEntryKeys) { item, key -> FlamingoQueueRow(key, item) }
        }
    val currentWindowIndex = scope.currentQueueIndex
    val queueListState = rememberLazyListState(initialFirstVisibleItemIndex = (currentWindowIndex + 1).coerceAtLeast(0))

    Spacer(modifier = Modifier.height(12.dp))

    val upNextCount = (queueRows.size - currentWindowIndex - 1).coerceAtLeast(0)

    // Tracks the controls block, so the list ends above the controls while they are shown and
    // reaches the bottom of the screen once they collapse.
    val bottomContentPadding = with(density) { bottomOverlayPx().toDp() }

    Column(modifier = Modifier.fillMaxWidth().weight(1f)) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 30.dp)
                .padding(top = 10.dp)
                .height(65.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FlamingoQueueHeading(
                upNextCount,
                Modifier.fillMaxWidth().weight(1f),
                Modifier.padding(top = 2.dp).overlayEffect().alpha(0.35f),
            )

            Row(modifier = Modifier.overlayEffect().alpha(0.6f)) {
                val dp = 36.dp
                val shuffleBackgroundAlpha by animateFloatAsState(targetValue = if (shuffleModeEnabled) 0.9f else 0f)
                Box(
                    modifier =
                        Modifier
                            .clickable(
                                onClick = {
                                    FlamingoHaptics.click(haptics)
                                    actions.toggleShuffle()
                                },
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() },
                            ).size(36.dp)
                            .background(Color.White.copy(alpha = shuffleBackgroundAlpha), shape = FlamingoSmoothCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    val shuffleIconTint by animateColorAsState(targetValue = if (shuffleModeEnabled) Color.Black else Color.White)
                    Icon(
                        painterResource(Res.drawable.natune_flamingo_np_shuffle),
                        contentDescription = null,
                        modifier = Modifier.size(dp).playerControlMotion(PlayerControlKind.Shuffle, shuffleModeEnabled),
                        tint = shuffleIconTint,
                    )
                }
                val repeatHighlight = repeatMode == REPEAT_MODE_ALL || repeatMode == REPEAT_MODE_ONE
                val repeatBackgroundAlpha by animateFloatAsState(targetValue = if (repeatHighlight) 0.9f else 0f)
                val repeatTint by animateColorAsState(targetValue = if (repeatHighlight) Color.Black else Color.White)
                Box(
                    modifier =
                        Modifier
                            .clickable(
                                onClick = {
                                    FlamingoHaptics.click(haptics)
                                    actions.cycleRepeat()
                                },
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() },
                            ).padding(start = 10.dp)
                            .size(36.dp)
                            .background(Color.White.copy(alpha = repeatBackgroundAlpha), shape = FlamingoSmoothCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = repeatMode,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        modifier = Modifier.playerControlMotion(PlayerControlKind.Repeat, repeatMode),
                    ) { mode ->
                        Icon(
                            painterResource(
                                if (mode ==
                                    REPEAT_MODE_ONE
                                ) {
                                    Res.drawable.natune_flamingo_np_repeatone
                                } else {
                                    Res.drawable.natune_flamingo_np_repeat
                                },
                            ),
                            contentDescription = null,
                            modifier = Modifier.size(dp),
                            tint = repeatTint,
                        )
                    }
                }
            }
        }

        NatuneQueueExtrasBar(
            scope = scope,
            onJumpToCurrent = {
                if (currentWindowIndex in queueRows.indices) {
                    coroutineScope.launch { queueListState.animateScrollToItem(currentWindowIndex + 1) }
                }
            },
            contentColor = Color.White,
            modifier = Modifier.padding(horizontal = 30.dp),
        )

        if (queueRows.isEmpty()) {
            Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    painter = painterResource(Res.drawable.natune_flamingo_queue_empty),
                    contentDescription = null,
                    modifier = Modifier.overlayEffect().size(70.dp).alpha(0.6f),
                )
                Text(
                    text = stringResource(Res.string.flamingo_queue_empty_title),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(top = 18.dp, bottom = 12.dp),
                )
                Text(
                    text = stringResource(Res.string.flamingo_queue_empty_desc),
                    fontSize = 16.sp,
                    color = Color.White,
                    modifier = Modifier.overlayEffect().alpha(0.4f),
                )
            }
            return@Column
        }

        val historyRows =
            remember(currentWindowIndex, queueRows) {
                if (currentWindowIndex in 1..queueRows.lastIndex) queueRows.subList(0, currentWindowIndex).asReversed() else emptyList()
            }
        val currentRow = queueRows.getOrNull(currentWindowIndex)
        val currentDisplayIndex = 1 + historyRows.size
        val state = queueListState

        // Seeded from the queue at composition so the up-next rows exist on the first frame; the
        // effect below re-syncs it while the page stays composed.
        val mutableQueueRows = remember { mutableStateListOf<FlamingoQueueRow>().apply { addAll(queueRows.drop(currentWindowIndex + 1)) } }
        val currentPlayingKey = currentRow?.key

        var dragInfo by remember { mutableStateOf<FlamingoQueueDragInfo?>(null) }
        var justCommittedDragKey by remember { mutableStateOf<Long?>(null) }
        val historySizeState = rememberUpdatedState(historyRows.size)

        val reorderableState =
            rememberReorderableLazyListState(lazyListState = state) onMove@{ from, to ->
                val upNextBase = 3 + historySizeState.value
                val fromMirror = from.index - upNextBase
                val toMirror = to.index - upNextBase
                if (fromMirror !in mutableQueueRows.indices || toMirror !in mutableQueueRows.indices) return@onMove
                val draggedKey = dragInfo?.draggedKey ?: mutableQueueRows[fromMirror].key
                val actualFrom = mutableQueueRows.indexOfFirst { it.key == draggedKey }
                if (actualFrom == -1) return@onMove
                mutableQueueRows.add(toMirror, mutableQueueRows.removeAt(actualFrom))
                val destinationKey = if (toMirror == 0) currentPlayingKey else mutableQueueRows.getOrNull(toMirror - 1)?.key
                dragInfo = FlamingoQueueDragInfo(draggedKey, destinationKey)
            }

        LaunchedEffect(reorderableState) {
            snapshotFlow { reorderableState.isAnyItemDragging }.collect { dragging ->
                if (dragging) FlamingoHaptics.longClick(haptics) else FlamingoHaptics.click(haptics)
            }
        }

        LaunchedEffect(currentWindowIndex, queueRows) {
            if (!state.isScrollInProgress && !reorderableState.isAnyItemDragging) {
                // Snap, not animate: the recenter rides on top of the controls' expand/collapse.
                runCatching { state.scrollToItem(currentDisplayIndex) }
            }
        }

        LaunchedEffect(queueRows, currentWindowIndex, reorderableState.isAnyItemDragging) {
            if (reorderableState.isAnyItemDragging) return@LaunchedEffect
            val completedDrag = dragInfo
            if (completedDrag != null) {
                val sourceIndex = queueRows.indexOfFirst { it.key == completedDrag.draggedKey }
                val destinationAnchorIndex = queueRows.indexOfFirst { it.key == completedDrag.destinationKey }
                dragInfo = null
                if (sourceIndex != -1) {
                    val destinationIndex =
                        when {
                            destinationAnchorIndex == -1 -> currentWindowIndex + 1
                            sourceIndex < destinationAnchorIndex -> destinationAnchorIndex
                            else -> (destinationAnchorIndex + 1).coerceAtMost(queueRows.lastIndex)
                        }
                    if (sourceIndex != destinationIndex && destinationIndex in queueRows.indices) {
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
                mutableQueueRows.addAll(queueRows.drop(currentWindowIndex + 1))
            }
        }

        val controlsPokeConnection =
            remember(onControlsPoke) {
                object : NestedScrollConnection {
                    override fun onPreScroll(
                        available: Offset,
                        source: NestedScrollSource,
                    ): Offset {
                        // Any user scroll restores the controls.
                        if (source == NestedScrollSource.UserInput && abs(available.y) > 4f) onControlsPoke()
                        return Offset.Zero
                    }
                }
            }

        LazyColumn(
            state = state,
            // The viewport stops at the controls' top edge instead of running underneath them.
            modifier =
                Modifier
                    .padding(bottom = bottomContentPadding)
                    .fillMaxSize()
                    .nestedScroll(controlsPokeConnection)
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithCache {
                        val fadeBrush = Brush.verticalGradient(FlamingoQueueEdgeFadeStops)
                        onDrawWithContent {
                            drawContent()
                            drawRect(brush = fadeBrush, blendMode = BlendMode.DstIn)
                        }
                    },
        ) {
            item("blank_before") { Spacer(modifier = Modifier.height(12.dp)) }

            items(items = historyRows, key = { row -> "history_${row.key}" }) { row ->
                Box(Modifier.graphicsLayer { alpha = 0.55f }) {
                    FlamingoQueueMusicListItem(
                        row = row,
                        reorderEnabled = false,
                        isDragging = false,
                        reorderHandleModifier = Modifier,
                        onMoveToNextQueue = null,
                        onRemove = null,
                    ) { actions.playQueueEntry(row.key) }
                }
            }

            if (currentRow != null) {
                item(key = "current_${currentRow.key}") {
                    FlamingoQueueMusicListItem(
                        row = currentRow,
                        reorderEnabled = false,
                        isDragging = false,
                        reorderHandleModifier = Modifier,
                        onMoveToNextQueue = null,
                        onRemove = null,
                    ) { actions.playQueueEntry(currentRow.key) }
                }
            }

            item("up_next_header") { QueueSectionHeader(title = stringResource(Res.string.flamingo_queue_up_next)) }

            itemsIndexed(items = mutableQueueRows, key = { _, row -> row.key }) { _, row ->
                ReorderableItem(reorderableState, key = row.key) { isDragging ->
                    FlamingoQueueMusicListItem(
                        row = row,
                        reorderEnabled = mutableQueueRows.size > 1,
                        isDragging = isDragging,
                        reorderHandleModifier = Modifier.draggableHandle(),
                        onMoveToNextQueue = {
                            val next = scope.queueEntryKeys.getOrNull(scope.currentQueueIndex + 1)
                            if (next != null && next != row.key) {
                                actions.moveQueueEntry(row.key, next)
                                true
                            } else {
                                false
                            }
                        },
                        onRemove = {
                            actions.removeQueueEntry(row.key)
                            true
                        },
                    ) { actions.playQueueEntry(row.key) }
                }
            }

            item("blank_after") { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun QueueSectionHeader(title: String) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 30.dp)
                .padding(top = 12.dp, bottom = 6.dp)
                .overlayEffect(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = title, fontSize = 18.sp, fontWeight = FontWeight.Medium, color = Color.White, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun FlamingoQueueMusicListItem(
    row: FlamingoQueueRow,
    reorderEnabled: Boolean,
    isDragging: Boolean,
    reorderHandleModifier: Modifier,
    onMoveToNextQueue: (() -> Boolean)?,
    onRemove: (() -> Boolean)?,
    itemClick: () -> Unit,
) {
    val haptics = rememberMetrolistHaptics()
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val queueLocked = Settings.shared.isQueueLocked
    var rowWidthPx by remember(row.key) { mutableFloatStateOf(0f) }
    var rowHeightPx by remember(row.key) { mutableFloatStateOf(0f) }
    var swipeOffsetPx by remember(row.key) { mutableFloatStateOf(0f) }
    var deleteHeightPx by remember(row.key) { mutableFloatStateOf(0f) }
    var resetAnimationJob by remember(row.key) { mutableStateOf<Job?>(null) }
    var deleteAnimating by remember(row.key) { mutableStateOf(false) }
    var deleteCollapsing by remember(row.key) { mutableStateOf(false) }

    val swipeRightEnabled = onMoveToNextQueue != null
    val swipeLeftEnabled = onRemove != null
    val triggerOffsetPx = rowWidthPx * 0.20f
    val minSwipeOffsetPx = if (swipeLeftEnabled) -rowWidthPx else 0f
    val maxSwipeOffsetPx = if (swipeRightEnabled) rowWidthPx else 0f
    val absoluteSwipeOffsetPx = abs(swipeOffsetPx)
    val swipeProgress = if (rowWidthPx > 0f) (absoluteSwipeOffsetPx / rowWidthPx).coerceIn(0f, 1f) else 0f
    val rowHeight = with(density) { rowHeightPx.toDp() }
    val swipeRevealWidth = with(density) { absoluteSwipeOffsetPx.toDp() }
    val deleteHeight = with(density) { deleteHeightPx.coerceAtLeast(0f).toDp() }

    val swipeModifier =
        if ((swipeRightEnabled || swipeLeftEnabled) && !deleteAnimating) {
            Modifier.draggable(
                orientation = Orientation.Horizontal,
                state =
                    rememberDraggableState { delta ->
                        if (rowWidthPx <= 0f || deleteAnimating) return@rememberDraggableState
                        resetAnimationJob?.cancel()
                        val wasPastAddThreshold = swipeOffsetPx >= triggerOffsetPx
                        val wasPastDeleteThreshold = swipeOffsetPx <= -triggerOffsetPx
                        swipeOffsetPx = (swipeOffsetPx + delta).coerceIn(minSwipeOffsetPx, maxSwipeOffsetPx)
                        val isPastAddThreshold = swipeOffsetPx >= triggerOffsetPx
                        val isPastDeleteThreshold = swipeOffsetPx <= -triggerOffsetPx
                        if (wasPastAddThreshold != isPastAddThreshold || wasPastDeleteThreshold != isPastDeleteThreshold) {
                            if (isPastAddThreshold ||
                                isPastDeleteThreshold
                            ) {
                                FlamingoHaptics.longClick(haptics)
                            } else {
                                FlamingoHaptics.click(haptics)
                            }
                        }
                    },
                onDragStopped = {
                    val shouldMoveToNextQueue = triggerOffsetPx > 0f && swipeOffsetPx >= triggerOffsetPx
                    val shouldRemove = triggerOffsetPx > 0f && swipeOffsetPx <= -triggerOffsetPx
                    resetAnimationJob?.cancel()
                    resetAnimationJob =
                        coroutineScope.launch {
                            if (shouldRemove && onRemove != null && !queueLocked) {
                                deleteAnimating = true
                                deleteHeightPx = if (rowHeightPx > 0f) rowHeightPx else with(density) { QueueRowHeight.toPx() }
                                animate(swipeOffsetPx, -rowWidthPx, animationSpec = tween(110, easing = EaseOutQuart)) { value, _ ->
                                    swipeOffsetPx = value
                                }
                                swipeOffsetPx = 0f
                                deleteCollapsing = true
                                animate(deleteHeightPx, 0f, animationSpec = tween(170, easing = EaseOutQuart)) { value, _ ->
                                    deleteHeightPx = value
                                }
                                onRemove.invoke()
                                return@launch
                            }
                            if (shouldMoveToNextQueue) onMoveToNextQueue?.invoke()
                            animate(
                                swipeOffsetPx,
                                0f,
                                animationSpec = SpringSpec(dampingRatio = 0.72f, stiffness = 420f, visibilityThreshold = 0.5f),
                            ) { value, _ -> swipeOffsetPx = value }
                        }
                },
            )
        } else {
            Modifier
        }

    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .zIndex(if (isDragging || deleteAnimating) 1f else 0f)
                .then(if (deleteCollapsing) Modifier.height(deleteHeight) else Modifier)
                .onSizeChanged {
                    rowWidthPx = it.width.toFloat()
                    if (!deleteCollapsing) rowHeightPx = it.height.toFloat()
                },
    ) {
        if (deleteCollapsing) {
            Box(
                modifier = Modifier.fillMaxWidth().height(deleteHeight).background(Color(0xFFD32F2F)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(Res.drawable.natune_flamingo_swipe_delete),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp),
                )
            }
        } else if (swipeRightEnabled && swipeOffsetPx > 0f) {
            Box(
                modifier = Modifier.width(swipeRevealWidth).height(rowHeight).background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(Res.drawable.natune_flamingo_swipe_queue),
                    contentDescription = null,
                    tint = Color.Black,
                    modifier =
                        Modifier.size(28.dp).graphicsLayer {
                            val iconScale = 0.82f + (swipeProgress * 0.18f)
                            scaleX = iconScale
                            scaleY = iconScale
                        },
                )
            }
        }

        if (!deleteCollapsing && swipeLeftEnabled && swipeOffsetPx < 0f) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.CenterEnd)
                        .width(swipeRevealWidth)
                        .height(rowHeight)
                        .background(Color(0xFFD32F2F)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(Res.drawable.natune_flamingo_swipe_delete),
                    contentDescription = null,
                    tint = Color.White,
                    modifier =
                        Modifier.size(28.dp).graphicsLayer {
                            val iconScale = 0.82f + (swipeProgress * 0.18f)
                            scaleX = iconScale
                            scaleY = iconScale
                        },
                )
            }
        }

        if (!deleteCollapsing) {
            FlamingoSmallMusicListItem(
                music = row.item,
                reorderEnabled = reorderEnabled,
                isDragging = isDragging,
                modifier = Modifier.graphicsLayer { translationX = swipeOffsetPx }.then(swipeModifier),
                reorderHandleModifier = reorderHandleModifier,
                itemClick = itemClick,
            )
        }
    }
}

@Composable
private fun FlamingoSmallMusicListItem(
    music: QueueItemUiModel,
    reorderEnabled: Boolean,
    isDragging: Boolean,
    modifier: Modifier = Modifier,
    reorderHandleModifier: Modifier,
    itemClick: () -> Unit,
) {
    val draggedItemBackground by animateColorAsState(
        targetValue = if (isDragging) Color.White.copy(alpha = 0.08f) else Color.Transparent,
        label = "FlamingoQueueDraggedItemBackground",
    )
    Surface(
        modifier = modifier.height(QueueRowHeight).fillMaxWidth(),
        color = draggedItemBackground,
        contentColor = Color.White,
        shape = QueueDraggingItemShape,
    ) {
        Row(
            modifier = Modifier.fillMaxSize().clickable { itemClick() }.padding(horizontal = 30.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ShadowImageWithCache(
                dataLambda = { music.thumbnail },
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                cornerRadius = 4.dp,
                shadowAlpha = 0f,
            )
            Column(Modifier.weight(1f).padding(start = 14.dp, end = 12.dp)) {
                Text(
                    text = music.title,
                    modifier = Modifier.padding(bottom = 1.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 16.sp,
                    lineHeight = 16.sp,
                )
                Text(
                    text = music.artists,
                    modifier = Modifier.alpha(0.5f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 11.5.sp,
                    lineHeight = 11.5.sp,
                )
            }
            if (reorderEnabled) {
                Box(modifier = Modifier.size(42.dp).then(reorderHandleModifier), contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(Res.drawable.natune_flamingo_queue_reorder),
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.34f),
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}
