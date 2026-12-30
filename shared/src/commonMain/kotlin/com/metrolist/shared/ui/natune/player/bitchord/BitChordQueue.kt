/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * Bitchord player style — the inline queue, ported from BitChord
 * (https://github.com/kushagrasinghx/BitChord): the InlineQueue / QueueDragState / InlineQueueRow /
 * edgeScrollSpeed sections of NowPlayingScreen.kt. Kotlin Multiplatform port for Natune.
 */

package com.metrolist.shared.ui.natune.player.bitchord

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.clear
import com.metrolist.shared.generated.resources.drag_to_reorder
import com.metrolist.shared.generated.resources.natune_close
import com.metrolist.shared.generated.resources.natune_drag_handle
import com.metrolist.shared.generated.resources.natune_player_graphic_eq
import com.metrolist.shared.generated.resources.now_playing
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.generated.resources.remove_from_queue
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.natune.kit.NatunePlayerScope
import com.metrolist.shared.ui.natune.kit.NatuneQueueExtrasBar
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

/** One row of the inline queue. */
internal data class BitChordQueueSong(
    val key: Long,
    val title: String,
    val artist: String,
    val thumbnailUrl: String?,
)

/** The live queue, in the player itself. */
@Composable
internal fun InlineQueue(
    scope: NatunePlayerScope,
    queue: List<BitChordQueueSong>,
    currentIndex: Int,
    onJumpTo: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val queueActionScope = rememberCoroutineScope()
    val keepScroll = remember(listState) { keepScrollInList(listState) }

    // Nothing moves at or above the track playing right now: only what's still to come is the
    // user's to reorder.
    val firstMovable = currentIndex + 1
    val drag = rememberQueueDragState(listState = listState, lazyRange = firstMovable until queue.size, lazyOffset = 0, onMove = onMove)

    // Open on what's playing, never mid-drag: a jump would pull the list out from under the finger.
    LaunchedEffect(currentIndex) {
        val holding = drag.draggedKey != null
        if (!holding && currentIndex in queue.indices) listState.scrollToItem(currentIndex)
    }

    Column(modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(Res.string.queue),
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(Res.string.clear),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.75f),
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(percent = 50))
                        .clickable(onClick = onClear)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        Spacer(Modifier.height(4.dp))
        NatuneQueueExtrasBar(
            scope = scope,
            onJumpToCurrent = {
                if (currentIndex in queue.indices) queueActionScope.launch { listState.animateScrollToItem(currentIndex) }
            },
            contentColor = Color.White,
        )
        LazyColumn(
            state = listState,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .bleedHorizontally(PLAYER_GUTTER)
                    .nestedScroll(keepScroll)
                    .fadingEdges(),
            contentPadding = PaddingValues(horizontal = PLAYER_GUTTER),
        ) {
            itemsIndexed(items = queue, key = { _, song -> song.key }) { index, song ->
                val dragging = drag.draggedKey == song.key
                InlineQueueRow(
                    song = song,
                    isCurrent = index == currentIndex,
                    onClick = { onJumpTo(index) },
                    onRemove = { onRemove(index) },
                    draggable = index >= firstMovable,
                    dragging = dragging,
                    onDragStart = { drag.onDragStart(song.key) },
                    onDrag = drag::onDrag,
                    onDragEnd = drag::onDragEnd,
                    modifier =
                        Modifier
                            .zIndex(if (dragging) 1f else 0f)
                            .graphicsLayer { translationY = if (dragging) drag.renderOffset else 0f }
                            .then(if (drag.draggedKey != null) Modifier else Modifier.animateItem()),
                )
            }
        }
    }
}

private val QUEUE_EDGE_SCROLL_ZONE = 40.dp
private val QUEUE_EDGE_SCROLL_SPEED = 340.dp

/**
 * The pace, in pixels a second, to scroll a list at while a row spanning [top]..[bottom] is held in
 * a viewport spanning [viewportStart]..[viewportEnd]; zero while the row is clear of both edges.
 */
internal fun edgeScrollSpeed(
    top: Float,
    bottom: Float,
    viewportStart: Int,
    viewportEnd: Int,
    zone: Float,
    speed: Float,
): Float {
    if (zone <= 0f) return 0f
    val intoStart = (viewportStart + zone) - top
    val intoEnd = bottom - (viewportEnd - zone)
    val reach =
        when {
            intoStart > 0f && intoEnd <= 0f -> -intoStart
            intoEnd > 0f && intoStart <= 0f -> intoEnd
            else -> return 0f
        }
    val ramp = speed * (0.2f + 0.8f * (abs(reach) / zone).coerceAtMost(1f))
    return if (reach < 0f) -ramp else ramp
}

@Composable
internal fun rememberQueueDragState(
    listState: LazyListState,
    lazyRange: IntRange,
    lazyOffset: Int,
    onMove: (Int, Int) -> Unit,
): QueueDragState {
    val state = remember(listState) { QueueDragState(listState) }
    state.lazyRange = lazyRange
    state.lazyOffset = lazyOffset
    state.onMove = onMove
    with(LocalDensity.current) {
        state.edgeZone = QUEUE_EDGE_SCROLL_ZONE.toPx()
        state.edgeSpeed = QUEUE_EDGE_SCROLL_SPEED.toPx()
    }
    // Held near either end of the list, the row scrolls it.
    val direction = state.autoScrollDir
    LaunchedEffect(state, direction) {
        if (direction == 0) return@LaunchedEffect
        listState.scroll {
            var previous = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                // A frame the system dropped, paid back in full, lands as a lurch — so it isn't.
                val seconds = ((now - previous) / 1_000_000_000f).coerceAtMost(1f / 30f)
                previous = now
                val scrolled = scrollBy(state.autoScrollSpeed * seconds)
                if (scrolled == 0f) break
                state.onScrolled()
            }
        }
    }
    return state
}

/** Where a held row is being held, what it may do from there, and the moves it has sent. */
internal class QueueDragState(
    private val listState: LazyListState,
) {
    var lazyRange: IntRange = IntRange.EMPTY
    var lazyOffset: Int = 0
    var onMove: (Int, Int) -> Unit = { _, _ -> }
    var edgeZone: Float = 0f
    var edgeSpeed: Float = 0f

    var draggedKey by mutableStateOf<Any?>(null)
        private set

    var renderOffset by mutableFloatStateOf(0f)
        private set

    var autoScrollDir by mutableIntStateOf(0)
        private set

    /** Signed pixels a second; deliberately not state, since only the scroll loop reads it. */
    var autoScrollSpeed: Float = 0f
        private set

    private var heldCenter: Float = Float.NaN
    private var awaiting: Int? = null

    fun onDragStart(key: Any) {
        draggedKey = key
        heldCenter = Float.NaN
        renderOffset = 0f
        awaiting = null
        setAutoScroll(0f)
    }

    fun onDrag(deltaY: Float) = settle(deltaY)

    fun onScrolled() = settle(0f)

    fun onDragEnd() {
        draggedKey = null
        heldCenter = Float.NaN
        renderOffset = 0f
        awaiting = null
        setAutoScroll(0f)
    }

    private fun settle(deltaY: Float) {
        val key = draggedKey ?: return
        val items = listState.layoutInfo.visibleItemsInfo
        val dragged =
            items.find { it.key == key } ?: run {
                setAutoScroll(0f)
                return
            }
        val half = dragged.size / 2f
        if (heldCenter.isNaN()) heldCenter = dragged.offset + half
        heldCenter += deltaY
        holdToSection(items, dragged)
        val top = heldCenter - half
        aimAutoScroll(top, dragged)
        renderOffset = insideViewport(top, dragged.size) - dragged.offset
        // A swap already sent but not yet laid out: deciding the next one off a stale position
        // would send a second move for a swap that has already happened.
        awaiting?.let {
            if (dragged.index != it) return
            awaiting = null
        }
        val target = swapTarget(items, dragged) ?: return
        onMove(dragged.index - lazyOffset, target.index - lazyOffset)
        awaiting = target.index
    }

    private fun swapTarget(
        items: List<LazyListItemInfo>,
        dragged: LazyListItemInfo,
    ): LazyListItemInfo? {
        val target =
            items
                .filter { it.index in lazyRange && it.index != dragged.index }
                .minByOrNull { abs((it.offset + it.size / 2f) - heldCenter) }
                ?: return null
        if (abs(heldCenter - (target.offset + target.size / 2f)) > target.size / 2f) return null
        // Never with the row the list keeps its own place by, while there is list above it to scroll.
        if (target.index == listState.firstVisibleItemIndex && listState.canScrollBackward) return null
        return target
    }

    private fun aimAutoScroll(
        top: Float,
        dragged: LazyListItemInfo,
    ) {
        val info = listState.layoutInfo
        val speed =
            edgeScrollSpeed(
                top = top,
                bottom = top + dragged.size,
                viewportStart = info.viewportStartOffset,
                viewportEnd = info.visibleEnd,
                zone = edgeZone,
                speed = edgeSpeed,
            )
        val blocked =
            when {
                speed < 0f -> dragged.index <= lazyRange.first || !listState.canScrollBackward
                speed > 0f -> dragged.index >= lazyRange.last || !listState.canScrollForward
                else -> true
            }
        setAutoScroll(if (blocked) 0f else speed)
    }

    private fun holdToSection(
        items: List<LazyListItemInfo>,
        dragged: LazyListItemInfo,
    ) {
        val half = dragged.size / 2f
        items.firstOrNull { it.index == lazyRange.first }?.let { heldCenter = heldCenter.coerceAtLeast(it.offset + half) }
        items.firstOrNull { it.index == lazyRange.last }?.let { heldCenter = heldCenter.coerceAtMost(it.offset + it.size - half) }
    }

    private fun insideViewport(
        top: Float,
        size: Int,
    ): Float {
        val info = listState.layoutInfo
        val minTop = info.viewportStartOffset.toFloat()
        val maxTop = (info.visibleEnd - size).toFloat().coerceAtLeast(minTop)
        return top.coerceIn(minTop, maxTop)
    }

    /** The list's bottom padding keeps rows clear of whatever covers it, so a held row stops there. */
    private val LazyListLayoutInfo.visibleEnd: Int
        get() = viewportEndOffset - afterContentPadding

    private fun setAutoScroll(speed: Float) {
        autoScrollSpeed = speed
        val direction =
            when {
                speed > 0f -> 1
                speed < 0f -> -1
                else -> 0
            }
        if (autoScrollDir != direction) autoScrollDir = direction
    }
}

@Composable
private fun InlineQueueRow(
    song: BitChordQueueSong,
    isCurrent: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    draggable: Boolean = false,
    dragging: Boolean = false,
    onDragStart: () -> Unit = {},
    onDrag: (Float) -> Unit = {},
    onDragEnd: () -> Unit = {},
) {
    // A row disposed mid-drag cancels its gesture without telling anyone; end the drag here.
    val heldOnDispose by rememberUpdatedState(dragging)
    val endDrag by rememberUpdatedState(onDragEnd)
    DisposableEffect(Unit) { onDispose { if (heldOnDispose) endDrag() } }
    val thumbShape = RoundedCornerShape(6.dp)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(if (dragging) Color.White.copy(alpha = 0.06f) else Color.Transparent)
                .clickable(onClick = onClick)
                .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (draggable) {
            Icon(
                painter = painterResource(Res.drawable.natune_drag_handle),
                contentDescription = stringResource(Res.string.drag_to_reorder),
                tint = Color.White.copy(alpha = 0.4f),
                modifier =
                    Modifier
                        .size(20.dp)
                        .offset(x = (-4).dp)
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { onDragStart() },
                                onDragEnd = { onDragEnd() },
                                onDragCancel = { onDragEnd() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    onDrag(dragAmount.y)
                                },
                            )
                        },
            )
            Spacer(Modifier.width(4.dp))
        }
        AsyncImage(
            url = song.thumbnailUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier =
                Modifier
                    .size(44.dp)
                    .clip(thumbShape)
                    .border(width = 1.dp, color = Color.White.copy(alpha = 0.15f), shape = thumbShape)
                    .background(Color.White.copy(alpha = 0.08f)),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) Color.White else Color.White.copy(alpha = 0.92f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.55f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (isCurrent) {
            Icon(
                painter = painterResource(Res.drawable.natune_player_graphic_eq),
                contentDescription = stringResource(Res.string.now_playing),
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
        }
        Box(modifier = Modifier.size(32.dp).clip(CircleShape).clickable(onClick = onRemove), contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(Res.drawable.natune_close),
                contentDescription = stringResource(Res.string.remove_from_queue),
                tint = Color.White.copy(alpha = 0.55f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
