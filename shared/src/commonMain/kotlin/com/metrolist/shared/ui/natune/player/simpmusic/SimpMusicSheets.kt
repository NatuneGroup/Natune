/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * SimpMusic player style — the transport row (its PlayerControlLayout), the queue page (its
 * QueueBottomSheet) and the fullscreen lyrics page (its FullscreenLyricsSheet), from
 * https://github.com/maxrave-dev/SimpMusic (GPL-3.0). Kotlin Multiplatform port for Natune.
 */

package com.metrolist.shared.ui.natune.player.simpmusic

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.MarqueeAnimationMode
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_like
import com.metrolist.shared.generated.resources.collapse
import com.metrolist.shared.generated.resources.lyrics_menu
import com.metrolist.shared.generated.resources.lyrics_not_available
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.natune_simpmusic_delete
import com.metrolist.shared.generated.resources.natune_simpmusic_favorite
import com.metrolist.shared.generated.resources.natune_simpmusic_favorite_border
import com.metrolist.shared.generated.resources.natune_simpmusic_keyboard_arrow_down
import com.metrolist.shared.generated.resources.natune_simpmusic_keyboard_double_arrow_down
import com.metrolist.shared.generated.resources.natune_simpmusic_keyboard_double_arrow_up
import com.metrolist.shared.generated.resources.natune_simpmusic_more_vert
import com.metrolist.shared.generated.resources.natune_simpmusic_pause_circle
import com.metrolist.shared.generated.resources.natune_simpmusic_play_circle
import com.metrolist.shared.generated.resources.natune_simpmusic_repeat
import com.metrolist.shared.generated.resources.natune_simpmusic_repeat_one
import com.metrolist.shared.generated.resources.natune_simpmusic_share
import com.metrolist.shared.generated.resources.natune_simpmusic_shuffle
import com.metrolist.shared.generated.resources.natune_simpmusic_skip_next
import com.metrolist.shared.generated.resources.natune_simpmusic_skip_previous
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.now_playing
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.generated.resources.remove_from_queue
import com.metrolist.shared.generated.resources.repeat_mode_all
import com.metrolist.shared.generated.resources.repeat_mode_off
import com.metrolist.shared.generated.resources.repeat_mode_one
import com.metrolist.shared.generated.resources.share
import com.metrolist.shared.generated.resources.shuffle
import com.metrolist.shared.generated.resources.simpmusic_move_down
import com.metrolist.shared.generated.resources.simpmusic_move_up
import com.metrolist.shared.generated.resources.widget_pause
import com.metrolist.shared.generated.resources.widget_previous
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.natune.kit.NatuneLyricsPane
import com.metrolist.shared.ui.natune.kit.NatunePlayerScope
import com.metrolist.shared.ui.natune.kit.NatuneQueueExtrasBar
import com.metrolist.shared.ui.natune.kit.PlayerControlKind
import com.metrolist.shared.ui.natune.kit.REPEAT_MODE_ALL
import com.metrolist.shared.ui.natune.kit.REPEAT_MODE_OFF
import com.metrolist.shared.ui.natune.kit.REPEAT_MODE_ONE
import com.metrolist.shared.ui.natune.kit.playerControlMotion
import com.metrolist.shared.ui.natune.kit.rememberPlayerControlMotion
import com.metrolist.shared.ui.player.LocalPlayerPlatform
import com.metrolist.shared.viewmodels.PlayerViewModel.QueueItemUiModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** SimpMusic's seed blue, the active tint of shuffle and repeat. */
private val Seed = Color(0xFF8ECAE6)

/**
 * Shuffle, previous, play/pause, next, repeat — SimpMusic's PlayerControlLayout: a 96dp row, each
 * control centred in its own weighted cell, 32dp for shuffle and repeat, 42dp for the skips and 72dp
 * for the filled play disc.
 */
@Composable
internal fun SimpMusicTransportRow(
    scope: NatunePlayerScope,
    modifier: Modifier = Modifier,
) {
    val actions = scope.actions
    val shuffleEnabled = scope.isShuffleOn
    val repeatMode = scope.repeatMode
    val isPlaying = scope.isPlaying
    val previousMotion = rememberPlayerControlMotion(PlayerControlKind.Previous)
    val nextMotion = rememberPlayerControlMotion(PlayerControlKind.Next)
    Row(
        modifier = modifier.height(96.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SimpMusicControl(
            cell = 42.dp,
            icon = 32.dp,
            drawable = Res.drawable.natune_simpmusic_shuffle,
            contentDescription = stringResource(Res.string.shuffle),
            tint = if (shuffleEnabled) Seed else Color.White,
            onClick = actions.toggleShuffle,
            iconModifier = Modifier.playerControlMotion(PlayerControlKind.Shuffle, shuffleEnabled),
        )
        SimpMusicControl(
            cell = 52.dp,
            icon = 42.dp,
            drawable = Res.drawable.natune_simpmusic_skip_previous,
            contentDescription = stringResource(Res.string.widget_previous),
            tint = Color.White.copy(alpha = if (scope.canSkipPrevious) 1f else 0.4f),
            enabled = scope.canSkipPrevious,
            onClick = previousMotion.onClick(actions.skipToPrevious),
            iconModifier = previousMotion.modifier,
        )
        SimpMusicControl(
            cell = 96.dp,
            icon = 72.dp,
            drawable = if (isPlaying) Res.drawable.natune_simpmusic_pause_circle else Res.drawable.natune_simpmusic_play_circle,
            contentDescription = stringResource(if (isPlaying) Res.string.widget_pause else Res.string.play),
            tint = Color.White,
            onClick = actions.togglePlayPause,
            iconModifier = Modifier.playerControlMotion(PlayerControlKind.PlayPause, isPlaying),
        )
        SimpMusicControl(
            cell = 52.dp,
            icon = 42.dp,
            drawable = Res.drawable.natune_simpmusic_skip_next,
            contentDescription = stringResource(Res.string.next),
            tint = Color.White.copy(alpha = if (scope.canSkipNext) 1f else 0.4f),
            enabled = scope.canSkipNext,
            onClick = nextMotion.onClick(actions.skipToNext),
            iconModifier = nextMotion.modifier,
        )
        SimpMusicControl(
            cell = 42.dp,
            icon = 32.dp,
            drawable =
                if (repeatMode ==
                    REPEAT_MODE_ONE
                ) {
                    Res.drawable.natune_simpmusic_repeat_one
                } else {
                    Res.drawable.natune_simpmusic_repeat
                },
            contentDescription =
                stringResource(
                    when (repeatMode) {
                        REPEAT_MODE_ONE -> Res.string.repeat_mode_one
                        REPEAT_MODE_ALL -> Res.string.repeat_mode_all
                        else -> Res.string.repeat_mode_off
                    },
                ),
            tint = if (repeatMode == REPEAT_MODE_OFF) Color.White else Seed,
            iconModifier = Modifier.playerControlMotion(PlayerControlKind.Repeat, repeatMode),
            onClick = actions.cycleRepeat,
        )
    }
}

private val SheetSurface = Color(0xFF202020)
private val SheetSubtitle = Color(0xFFA8A8A8)

/** The now-playing section is the list's first item, so queue rows start one index later. */
private const val SIMPMUSIC_QUEUE_HEADER_ITEMS = 1

/** SimpMusic's queue page: a full-height dark sheet with the playing song, then every queue entry. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SimpMusicQueueSheet(
    scope: NatunePlayerScope,
    onDismiss: () -> Unit,
) {
    val entries = scope.queueItems
    val keys = scope.queueEntryKeys
    val currentIndex = scope.currentQueueIndex
    val currentEntry = entries.getOrNull(currentIndex)
    var menuIndex by remember { mutableStateOf<Int?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()
    val queueActionScope = rememberCoroutineScope()
    LaunchedEffect(currentIndex, entries.size) {
        if (currentIndex in entries.indices) runCatching { listState.scrollToItem(currentIndex + SIMPMUSIC_QUEUE_HEADER_ITEMS) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SheetSurface,
        scrimColor = Color.Black.copy(alpha = 0.5f),
        dragHandle = null,
        shape = RectangleShape,
        modifier = Modifier.fillMaxHeight(),
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(),
            shape = RectangleShape,
            colors = CardDefaults.cardColors().copy(containerColor = SheetSurface),
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding())) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            painter = painterResource(Res.drawable.natune_simpmusic_keyboard_arrow_down),
                            contentDescription = stringResource(Res.string.collapse),
                            tint = Color.White,
                        )
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(Res.string.now_playing).uppercase(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            maxLines = 1,
                        )
                        Text(
                            text = scope.uiState.queueTitle.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth().basicMarquee(iterations = Int.MAX_VALUE),
                        )
                    }
                    Spacer(Modifier.size(48.dp))
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(Res.string.queue),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                Spacer(Modifier.height(6.dp))
                NatuneQueueExtrasBar(
                    scope = scope,
                    onJumpToCurrent = {
                        if (currentIndex in entries.indices) {
                            queueActionScope.launch { listState.animateScrollToItem(currentIndex + SIMPMUSIC_QUEUE_HEADER_ITEMS) }
                        }
                    },
                    contentColor = Color.White,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                LazyColumn(state = listState, modifier = Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                    item(key = "simp_now_playing") {
                        Column {
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = stringResource(Res.string.now_playing),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                            Spacer(Modifier.height(6.dp))
                            currentEntry?.let { SimpMusicQueueRow(it, isPlaying = true, onClick = null, onMore = null) }
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                    itemsIndexed(entries, key = { index, _ -> keys.getOrNull(index) ?: index.toLong() }) { index, entry ->
                        SimpMusicQueueRow(
                            entry,
                            isPlaying = index == currentIndex,
                            onClick = { keys.getOrNull(index)?.let(scope.actions.playQueueEntry) },
                            onMore = { menuIndex = index },
                        )
                    }
                    item { Spacer(Modifier.height(40.dp)) }
                }
            }
        }
    }

    menuIndex?.let { index ->
        SimpMusicQueueItemMenu(
            canMoveUp = index > 0,
            canMoveDown = index < entries.size - 1,
            onMoveUp = { scope.actions.moveQueueEntry(keys[index], keys[index - 1]) },
            onMoveDown = { scope.actions.moveQueueEntry(keys[index], keys[index + 1]) },
            onRemove = { scope.actions.removeQueueEntry(keys[index]) },
            onDismiss = { menuIndex = null },
        )
    }
}

@Composable
private fun SimpMusicQueueRow(
    item: QueueItemUiModel,
    isPlaying: Boolean,
    onClick: (() -> Unit)?,
    onMore: (() -> Unit)?,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp, horizontal = 15.dp)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(8.dp))
        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            if (isPlaying) {
                // SimpMusic marks the playing row with a small white dot in place of its artwork.
                Box(modifier = Modifier.size(10.dp).clip(RoundedCornerShape(5.dp)).background(Color.White))
            } else {
                AsyncImage(
                    url = item.thumbnail,
                    contentDescription = null,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp)),
                )
            }
        }
        Column(modifier = Modifier.weight(1f).padding(start = 12.dp, end = 10.dp), verticalArrangement = Arrangement.SpaceEvenly) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().basicMarquee(iterations = Int.MAX_VALUE),
            )
            Text(
                text = item.artists,
                style = MaterialTheme.typography.bodySmall,
                color = SheetSubtitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().basicMarquee(iterations = Int.MAX_VALUE),
            )
        }
        if (onMore != null) {
            IconButton(onClick = onMore, modifier = Modifier.size(32.dp)) {
                Icon(
                    painter = painterResource(Res.drawable.natune_simpmusic_more_vert),
                    contentDescription = stringResource(Res.string.more_options),
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SimpMusicQueueItemMenu(
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SheetSurface,
        scrimColor = Color.Black.copy(alpha = 0.5f),
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        Column {
            if (canMoveUp) {
                SimpMusicQueueMenuRow(
                    Res.drawable.natune_simpmusic_keyboard_double_arrow_up,
                    stringResource(Res.string.simpmusic_move_up),
                ) {
                    onMoveUp()
                    onDismiss()
                }
            }
            if (canMoveDown) {
                SimpMusicQueueMenuRow(
                    Res.drawable.natune_simpmusic_keyboard_double_arrow_down,
                    stringResource(Res.string.simpmusic_move_down),
                ) {
                    onMoveDown()
                    onDismiss()
                }
            }
            SimpMusicQueueMenuRow(Res.drawable.natune_simpmusic_delete, stringResource(Res.string.remove_from_queue)) {
                onRemove()
                onDismiss()
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SimpMusicQueueMenuRow(
    icon: DrawableResource,
    label: String,
    onClick: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(painter = painterResource(icon), contentDescription = label, tint = Color.White)
        Spacer(Modifier.width(10.dp))
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = Color.White)
    }
}

private val LyricsGutter = 50.dp
private const val CONTROLS_AUTO_HIDE_MS = 4_000L

/**
 * SimpMusic's fullscreen lyrics page: a black sheet whose background is the artwork colour bleeding
 * into black through a slowly wandering five-stop gradient, a compact header, the lyrics, and a
 * control block that hides after four seconds and comes back on any tap.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SimpMusicFullscreenLyricsSheet(
    scope: NatunePlayerScope,
    color: Color,
    onDismiss: () -> Unit,
) {
    val liked = scope.isLiked
    val hasLyrics = scope.lyrics.isNotEmpty()
    val shareLyrics = LocalPlayerPlatform.current.lyricsShareAction(scope.viewModel)
    var showControlButtons by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(showControlButtons) {
        if (showControlButtons) {
            delay(CONTROLS_AUTO_HIDE_MS)
            showControlButtons = false
        }
    }

    val startColor by animateColorAsState(color, tween(1200, easing = FastOutSlowInEasing))
    val midColor1 by animateColorAsState(color.copy(alpha = 0.95f), tween(1200, easing = FastOutSlowInEasing))
    val midColor2 by animateColorAsState(color.copy(alpha = 0.85f), tween(1200, easing = FastOutSlowInEasing))
    val endColor = Color.Black
    // 4x slower than upstream, whose 6 s / 8 s sweeps read as a strobe on a phone.
    val gradientTransition = rememberInfiniteTransition(label = "lyricsGradient")
    val animatedAngle by gradientTransition.animateFloat(
        initialValue = -45f,
        targetValue = 45f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 24_000, easing = LinearEasing), RepeatMode.Reverse),
        label = "lyricsGradientAngle",
    )
    val animatedOffsetX by gradientTransition.animateFloat(
        initialValue = -1500f,
        targetValue = 1500f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 32_000, easing = LinearEasing), RepeatMode.Reverse),
        label = "lyricsGradientOffsetX",
    )
    val animatedOffsetY by gradientTransition.animateFloat(
        initialValue = -1000f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 32_000, easing = LinearEasing), RepeatMode.Reverse),
        label = "lyricsGradientOffsetY",
    )
    var queueOpen by rememberSaveable { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Black,
        contentColor = Color.Transparent,
        dragHandle = null,
        scrimColor = Color.Black.copy(alpha = 0.5f),
        shape = RectangleShape,
        modifier =
            Modifier
                .fillMaxHeight()
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
                    showControlButtons = !showControlButtons
                },
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier =
                    Modifier.fillMaxSize().drawBehind {
                        val radians = animatedAngle * PI.toFloat() / 180f
                        val opposite = (animatedAngle + 180f) * PI.toFloat() / 180f
                        drawRect(
                            Brush.linearGradient(
                                colors = listOf(startColor, midColor1, midColor2, endColor.copy(alpha = 0.9f), endColor),
                                start = Offset(animatedOffsetX + cos(radians) * 800f, animatedOffsetY + sin(radians) * 800f),
                                end =
                                    Offset(
                                        animatedOffsetX + 2500f + cos(opposite) * 800f,
                                        animatedOffsetY + 2500f + sin(opposite) * 800f,
                                    ),
                            ),
                        )
                    },
            )
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(
                            top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
                            bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                        ),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 36.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        url = scope.artworkUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(45.dp).clip(RoundedCornerShape(8.dp)),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = scope.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, animationMode = MarqueeAnimationMode.Immediately),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = scope.artistNames,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier =
                                Modifier
                                    .clickable {
                                        scope.song.artists.firstOrNull { !it.id.isNullOrBlank() }?.id?.let { id ->
                                            onDismiss()
                                            scope.actions.collapse()
                                            scope.actions.navigateToArtist(id)
                                        }
                                    }.basicMarquee(iterations = Int.MAX_VALUE, animationMode = MarqueeAnimationMode.Immediately),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    IconButton(onClick = scope.actions.toggleLike, modifier = Modifier.size(28.dp)) {
                        Icon(
                            painter =
                                painterResource(
                                    if (liked) Res.drawable.natune_simpmusic_favorite else Res.drawable.natune_simpmusic_favorite_border,
                                ),
                            contentDescription = stringResource(Res.string.action_like),
                            tint = if (liked) MaterialTheme.colorScheme.error else Color.White,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    if (hasLyrics && shareLyrics != null) {
                        IconButton(onClick = { shareLyrics(scope.lyrics.joinToString("\n") { it.text }) }) {
                            Icon(
                                painter = painterResource(Res.drawable.natune_simpmusic_share),
                                contentDescription = stringResource(Res.string.share),
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    IconButton(onClick = scope.actions.showLyricsMenu) {
                        Icon(
                            painter = painterResource(Res.drawable.natune_simpmusic_more_vert),
                            contentDescription = stringResource(Res.string.lyrics_menu),
                            tint = Color.White,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = LyricsGutter)) {
                    if (hasLyrics) {
                        NatuneLyricsPane(scope = scope, modifier = Modifier.fillMaxSize(), textColor = Color.White)
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(Res.string.lyrics_not_available),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
                AnimatedVisibility(visible = showControlButtons, enter = fadeIn(), exit = fadeOut()) {
                    Column {
                        SimpMusicProgressRow(scope = scope, modifier = Modifier.fillMaxWidth().padding(horizontal = SimpMusicGutter))
                        SimpMusicTransportRow(scope = scope, modifier = Modifier.fillMaxWidth().padding(horizontal = SimpMusicGutter))
                        SimpMusicActionRow(scope = scope, onOpenQueue = {
                            queueOpen = true
                        }, modifier = Modifier.fillMaxWidth().padding(horizontal = SimpMusicGutter))
                    }
                }
            }
        }
    }
    if (queueOpen) SimpMusicQueueSheet(scope = scope, onDismiss = { queueOpen = false })
}
