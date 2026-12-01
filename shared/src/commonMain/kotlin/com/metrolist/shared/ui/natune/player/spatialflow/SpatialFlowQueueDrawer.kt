/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * SpatialFlow player style — the embedded sliding queue drawer, a port of SpatialFlow's
 * SlidingQueueDrawer, QueueListItem and DragDropState (github.com/MythicalSHUB/SpatialFlow,
 * GPL-3.0): the drawer slides up over the player, carries the "Playing From / QUEUE" header, the
 * segmented queue rows with a drag handle and move menu, and the connected bottom tray holding
 * shuffle, loop and the sleep timer. Kotlin Multiplatform port for Natune.
 */

package com.metrolist.shared.ui.natune.player.spatialflow

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.drag_to_reorder
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.natune_drag_handle
import com.metrolist.shared.generated.resources.natune_more_vert
import com.metrolist.shared.generated.resources.natune_spatialflow_ic_keyboard_arrow_down
import com.metrolist.shared.generated.resources.natune_spatialflow_ic_play
import com.metrolist.shared.generated.resources.natune_spatialflow_ic_repeat
import com.metrolist.shared.generated.resources.natune_spatialflow_ic_repeat_one
import com.metrolist.shared.generated.resources.natune_spatialflow_ic_shuffle
import com.metrolist.shared.generated.resources.natune_spatialflow_ic_timer
import com.metrolist.shared.generated.resources.now_playing
import com.metrolist.shared.generated.resources.shuffle
import com.metrolist.shared.generated.resources.simpmusic_move_down
import com.metrolist.shared.generated.resources.simpmusic_move_up
import com.metrolist.shared.generated.resources.sleep_timer
import com.metrolist.shared.generated.resources.spatialflow_collapse_queue
import com.metrolist.shared.generated.resources.spatialflow_playing_from
import com.metrolist.shared.generated.resources.spatialflow_queue_label
import com.metrolist.shared.generated.resources.spatialflow_repeat_mode
import com.metrolist.shared.generated.resources.spatialflow_tracks_count
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.natune.kit.NatunePlayerScope
import com.metrolist.shared.ui.natune.kit.NatuneQueueExtrasBar
import com.metrolist.shared.ui.natune.kit.REPEAT_MODE_OFF
import com.metrolist.shared.ui.natune.kit.REPEAT_MODE_ONE
import com.metrolist.shared.ui.natune.kit.hslToColor
import com.metrolist.shared.ui.natune.kit.toHsl
import com.metrolist.shared.ui.utils.segmentedGroupShape
import com.metrolist.shared.viewmodels.PlayerViewModel.QueueItemUiModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SlidingQueueDrawer(
    scope: NatunePlayerScope,
    isQueueExpanded: Boolean,
    onQueueExpandedChange: (Boolean) -> Unit,
    sleepTimerMode: SpatialFlowSleepTimerMode,
    onReorderQueue: (Int, Int) -> Unit,
    onPlaySongAtIndex: (Int) -> Unit,
    onShowSleepTimerDialog: () -> Unit,
    playerBackgroundColor: Color,
    dynamicAccentColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val queue = scope.queueItems
    val currentSongIndex = scope.currentQueueIndex
    val isShuffleEnabled = scope.isShuffleOn
    val repeatMode = scope.repeatMode

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val screenHeight = maxHeight
        val slidingOffset by animateDpAsState(
            targetValue = if (isQueueExpanded) 0.dp else screenHeight + 100.dp,
            animationSpec = spring(dampingRatio = 0.85f, stiffness = 300f),
            label = "QueueSlidingOffset",
        )
        val queueCornerRadius by animateDpAsState(
            targetValue = if (isQueueExpanded) 0.dp else 32.dp,
            animationSpec = spring(dampingRatio = 0.85f, stiffness = 300f),
            label = "QueueCornerRadius",
        )
        val safeCornerRadius = queueCornerRadius.coerceAtLeast(0.dp)

        val queueBgColor =
            deriveArtworkSurfaceColor(
                sourceColor = playerBackgroundColor,
                isDark = isDark,
                darkLightness = 0.155f,
                lightLightness = 0.835f,
                darkSaturationRange = 0.32f..0.54f,
                lightSaturationRange = 0.30f..0.48f,
            )
        val queueTrayBackgroundColor =
            remember(playerBackgroundColor, isDark) {
                deriveArtworkSurfaceColor(
                    sourceColor = playerBackgroundColor,
                    isDark = isDark,
                    darkLightness = 0.24f,
                    lightLightness = 0.73f,
                    darkSaturationRange = 0.30f..0.60f,
                    lightSaturationRange = 0.24f..0.50f,
                )
            }
        val queueTrayInactiveButtonColor =
            remember(queueTrayBackgroundColor, isDark) {
                val hsl = queueTrayBackgroundColor.toHsl()
                hsl[1] = if (hsl[1] < 0.08f) 0f else hsl[1].coerceIn(0.24f, 0.55f)
                hsl[2] = if (isDark) 0.33f else 0.64f
                hslToColor(hsl)
            }
        val queueTrayActiveButtonColor =
            remember(dynamicAccentColor, isDark) {
                val hsl = dynamicAccentColor.toHsl()
                if (hsl[1] < 0.08f) {
                    if (isDark) Color(0xFFE8E8EA) else Color(0xFF1F1E23)
                } else {
                    hsl[1] = hsl[1].coerceAtLeast(0.45f)
                    hsl[2] = if (isDark) 0.62f else 0.42f
                    hslToColor(hsl)
                }
            }
        val queueTrayInactiveContentColor = if (queueTrayInactiveButtonColor.luminance() > 0.5f) Color(0xFF1C1B1F) else Color.White
        val queueTrayActiveContentColor = if (queueTrayActiveButtonColor.luminance() > 0.5f) Color(0xFF1C1B1F) else Color.White
        val haptic = LocalHapticFeedback.current

        Surface(
            modifier = Modifier.fillMaxWidth().fillMaxHeight().offset { IntOffset(0, slidingOffset.roundToPx()) },
            shape = RoundedCornerShape(topStart = safeCornerRadius, topEnd = safeCornerRadius),
            color = queueBgColor,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val lazyListState = rememberLazyListState()
                val queueActionScope = rememberCoroutineScope()
                val dragDropState = rememberDragDropState(lazyListState = lazyListState) { from, to -> onReorderQueue(from, to) }

                LaunchedEffect(isQueueExpanded) {
                    if (isQueueExpanded && currentSongIndex in queue.indices) {
                        val distance = abs(lazyListState.firstVisibleItemIndex - currentSongIndex)
                        if (distance >
                            24
                        ) {
                            lazyListState.scrollToItem(currentSongIndex)
                        } else {
                            lazyListState.animateScrollToItem(currentSongIndex)
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 16.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onQueueExpandedChange(false) }) {
                                Icon(
                                    painter = painterResource(Res.drawable.natune_spatialflow_ic_keyboard_arrow_down),
                                    contentDescription = stringResource(Res.string.spatialflow_collapse_queue),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Column {
                                Text(
                                    text = stringResource(Res.string.spatialflow_playing_from),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                                    letterSpacing = 0.5.sp,
                                )
                                Text(
                                    text = stringResource(Res.string.spatialflow_queue_label),
                                    style = MaterialTheme.typography.titleSmallEmphasized,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                                    letterSpacing = 0.5.sp,
                                )
                            }
                        }
                        Text(
                            text = stringResource(Res.string.spatialflow_tracks_count, queue.size),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))

                    NatuneQueueExtrasBar(
                        scope = scope,
                        onJumpToCurrent = {
                            if (currentSongIndex in
                                queue.indices
                            ) {
                                queueActionScope.launch { lazyListState.animateScrollToItem(currentSongIndex) }
                            }
                        },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )

                    LazyColumn(
                        state = lazyListState,
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        itemsIndexed(
                            items = queue,
                            key = { index, _ -> scope.queueEntryKeys.getOrNull(index) ?: index.toLong() },
                            contentType = { _, _ -> "queue-song" },
                        ) { index, song ->
                            val isPlaying = index == currentSongIndex
                            val isDragging = index == dragDropState.currentIndexOfDraggedItem
                            val displacement = if (isDragging) dragDropState.elementDisplacement ?: 0f else 0f
                            Box(
                                modifier =
                                    Modifier
                                        .animateItem()
                                        .zIndex(if (isDragging) 1f else 0f)
                                        .graphicsLayer {
                                            translationY = displacement
                                            if (isDragging) {
                                                scaleX = 1.02f
                                                scaleY = 1.02f
                                            }
                                        },
                            ) {
                                SpatialFlowQueueListItem(
                                    song = song,
                                    isPlaying = isPlaying,
                                    isFirst = index == 0,
                                    isLast = index == queue.lastIndex,
                                    dragDropState = if (isQueueExpanded) dragDropState else null,
                                    index = index,
                                    onMoveUp = { if (index > 0) onReorderQueue(index, index - 1) },
                                    onMoveDown = { if (index < queue.size - 1) onReorderQueue(index, index + 1) },
                                    onClick = { onPlaySongAtIndex(index) },
                                )
                            }
                        }
                    }
                }

                Surface(
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    color = queueTrayBackgroundColor,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(top = 20.dp, bottom = 16.dp)
                                .navigationBarsPadding(),
                        contentAlignment = Alignment.Center,
                    ) {
                        ButtonGroup(modifier = Modifier.fillMaxWidth(), expandedRatio = 0.3f, overflowIndicator = {}) {
                            val groupScope = this
                            val trayButton: @Composable (
                                DrawableResource,
                                String,
                                Boolean,
                                () -> Unit,
                            ) -> Unit = { icon, label, active, onClick ->
                                val interactionSource = remember { MutableInteractionSource() }
                                val isPressed by interactionSource.collectIsPressedAsState()
                                val cornerRadius by animateDpAsState(
                                    targetValue = if (isPressed) 12.dp else 28.dp,
                                    animationSpec =
                                        spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium,
                                        ),
                                    label = "TrayCorner",
                                )
                                Button(
                                    onClick = {
                                        onClick()
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    },
                                    modifier = with(groupScope) { Modifier.animateWidth(interactionSource).weight(1f).height(56.dp) },
                                    interactionSource = interactionSource,
                                    shape = RoundedCornerShape(cornerRadius),
                                    colors =
                                        ButtonDefaults.buttonColors(
                                            containerColor = if (active) queueTrayActiveButtonColor else queueTrayInactiveButtonColor,
                                            contentColor = if (active) queueTrayActiveContentColor else queueTrayInactiveContentColor,
                                        ),
                                    contentPadding = PaddingValues(0.dp),
                                ) {
                                    Icon(painter = painterResource(icon), contentDescription = label, modifier = Modifier.size(24.dp))
                                }
                            }
                            val shuffleLabel = stringResource(Res.string.shuffle)
                            val repeatLabel = stringResource(Res.string.spatialflow_repeat_mode)
                            val timerLabel = stringResource(Res.string.sleep_timer)
                            customItem(
                                buttonGroupContent = {
                                    trayButton(
                                        Res.drawable.natune_spatialflow_ic_shuffle,
                                        shuffleLabel,
                                        isShuffleEnabled,
                                        scope.actions.toggleShuffle,
                                    )
                                },
                                menuContent = {},
                            )
                            customItem(
                                buttonGroupContent = {
                                    trayButton(
                                        if (repeatMode == REPEAT_MODE_ONE) {
                                            Res.drawable.natune_spatialflow_ic_repeat_one
                                        } else {
                                            Res.drawable.natune_spatialflow_ic_repeat
                                        },
                                        repeatLabel,
                                        repeatMode != REPEAT_MODE_OFF,
                                        scope.actions.cycleRepeat,
                                    )
                                },
                                menuContent = {},
                            )
                            customItem(
                                buttonGroupContent = {
                                    trayButton(
                                        Res.drawable.natune_spatialflow_ic_timer,
                                        timerLabel,
                                        sleepTimerMode != SpatialFlowSleepTimerMode.OFF,
                                        onShowSleepTimerDialog,
                                    )
                                },
                                menuContent = {},
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpatialFlowQueueListItem(
    song: QueueItemUiModel,
    isPlaying: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    dragDropState: DragDropState?,
    index: Int,
    onClick: () -> Unit,
) {
    var showMenu by remember { mutableStateOf(false) }
    val shape = segmentedGroupShape(isFirst = isFirst, isLast = isLast, pressed = false)
    val accent = MaterialTheme.colorScheme.primary
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(if (isPlaying) accent.copy(alpha = 0.18f) else Color.Transparent)
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(52.dp), contentAlignment = Alignment.Center) {
            AsyncImage(
                url = song.thumbnail,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
            )
            if (isPlaying) {
                Box(
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.natune_spatialflow_ic_play),
                        contentDescription = stringResource(Res.string.now_playing),
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = song.title,
                fontWeight = if (isPlaying) FontWeight.ExtraBold else FontWeight.SemiBold,
                fontSize = 16.sp,
                color = if (isPlaying) accent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = song.artists,
                fontSize = 13.sp,
                color = if (isPlaying) accent.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(
                        painter = painterResource(Res.drawable.natune_more_vert),
                        contentDescription = stringResource(Res.string.more_options),
                        tint = if (isPlaying) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.simpmusic_move_up)) },
                        onClick = {
                            showMenu = false
                            onMoveUp()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.simpmusic_move_down)) },
                        onClick = {
                            showMenu = false
                            onMoveDown()
                        },
                    )
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                painter = painterResource(Res.drawable.natune_drag_handle),
                contentDescription = stringResource(Res.string.drag_to_reorder),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier =
                    Modifier
                        .size(32.dp)
                        .padding(4.dp)
                        .pointerInput(dragDropState) {
                            if (dragDropState == null || index < 0) return@pointerInput
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val item =
                                        dragDropState.lazyListState.layoutInfo.visibleItemsInfo
                                            .find { it.index == index }
                                    if (item != null) dragDropState.onDragStart(Offset(offset.x, offset.y + item.offset))
                                },
                                onDragEnd = { dragDropState.onDragInterrupted() },
                                onDragCancel = { dragDropState.onDragInterrupted() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragDropState.onDrag(dragAmount)
                                },
                            )
                        },
            )
        }
    }
}

/** Drag-to-reorder for the drawer's list, with auto-scroll near either edge. */
internal class DragDropState(
    val lazyListState: LazyListState,
    private val scope: CoroutineScope,
    private val onMove: (Int, Int) -> Unit,
) {
    var draggedDistance by mutableFloatStateOf(0f)
    var initiallyDraggedElement by mutableStateOf<LazyListItemInfo?>(null)
    var currentIndexOfDraggedItem by mutableStateOf<Int?>(null)
    private var autoScrollJob: Job? = null
    private var autoScrollDeltaPx: Float = 0f
    private var lastTargetIndex: Int? = null

    val elementDisplacement: Float?
        get() =
            currentIndexOfDraggedItem?.let { currentIndex ->
                lazyListState.layoutInfo.visibleItemsInfo
                    .firstOrNull { it.index == currentIndex }
                    ?.let { item -> (initiallyDraggedElement?.offset ?: 0).toFloat() + draggedDistance - item.offset }
            }

    fun onDragStart(offset: Offset) {
        stopAutoScroll()
        lastTargetIndex = null
        lazyListState.layoutInfo.visibleItemsInfo
            .firstOrNull { item -> offset.y.toInt() in item.offset..(item.offset + item.size) }
            ?.also {
                initiallyDraggedElement = it
                currentIndexOfDraggedItem = it.index
            }
    }

    fun onDragInterrupted() {
        initiallyDraggedElement = null
        currentIndexOfDraggedItem = null
        draggedDistance = 0f
        lastTargetIndex = null
        stopAutoScroll()
    }

    fun onDrag(dragAmount: Offset) {
        draggedDistance += dragAmount.y
        val initialOffset = initiallyDraggedElement?.offset ?: return
        val currentOffset = initialOffset + draggedDistance
        val size = initiallyDraggedElement?.size ?: return
        val currentCenter = currentOffset + size / 2f
        val currentIndex = currentIndexOfDraggedItem ?: return
        val visibleItems = lazyListState.layoutInfo.visibleItemsInfo
        val targetItem = visibleItems.minByOrNull { item -> abs((item.offset + item.size / 2f) - currentCenter) }
        if (targetItem != null && targetItem.index != currentIndex && targetItem.index != lastTargetIndex) {
            lastTargetIndex = targetItem.index
            onMove(currentIndex, targetItem.index)
            currentIndexOfDraggedItem = targetItem.index
            initiallyDraggedElement = lazyListState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetItem.index }
            draggedDistance = 0f
        }
        val viewportStart = lazyListState.layoutInfo.viewportStartOffset.toFloat()
        val viewportEnd = lazyListState.layoutInfo.viewportEndOffset.toFloat()
        val overscrollThreshold = 80f
        val scrollDelta =
            when {
                currentOffset < viewportStart + overscrollThreshold -> -20f
                currentOffset + size > viewportEnd - overscrollThreshold -> 20f
                else -> 0f
            }
        updateAutoScroll(scrollDelta)
    }

    private fun updateAutoScroll(scrollDeltaPx: Float) {
        if (scrollDeltaPx == 0f) {
            stopAutoScroll()
            return
        }
        autoScrollDeltaPx = scrollDeltaPx
        if (autoScrollJob?.isActive == true) return
        autoScrollJob =
            scope.launch {
                while (currentIndexOfDraggedItem != null) {
                    val delta = autoScrollDeltaPx
                    if (delta == 0f) break
                    lazyListState.scrollBy(delta)
                    delay(16L)
                }
            }
    }

    private fun stopAutoScroll() {
        autoScrollDeltaPx = 0f
        autoScrollJob?.cancel()
        autoScrollJob = null
    }
}

@Composable
internal fun rememberDragDropState(
    lazyListState: LazyListState,
    onMove: (Int, Int) -> Unit,
): DragDropState {
    val scope = rememberCoroutineScope()
    return remember(lazyListState) { DragDropState(lazyListState, scope, onMove) }
}
