package com.metrolist.desktop.state.playback

import com.metrolist.shared.model.RepeatMode
import com.metrolist.shared.model.SongItem
import java.util.Collections

fun finiteQueueNext(
    current: Int,
    size: Int,
    mode: Int,
    ended: Boolean,
): Int {
    if (current !in 0 until size) return -1
    val song = SongItem(id = "test", title = "test", thumbnail = null, artists = emptyList(), album = null)
    val queue = Collections.nCopies(size, song)
    val repeat = RepeatMode.entries.getOrElse(mode) { RepeatMode.OFF }
    return when (decidePlaybackQueueTransition(repeat, ended, song, queue, current, autoLoadMore = false).action) {
        PlaybackQueueAction.REPLAY_CURRENT -> current
        PlaybackQueueAction.PLAY_NEXT -> current + 1
        PlaybackQueueAction.RESTART_QUEUE -> 0
        PlaybackQueueAction.AUTOPLAY, PlaybackQueueAction.STOP -> -1
    }
}

fun finiteQueuePrevious(
    current: Int,
    size: Int,
    mode: Int,
    positionMs: Long,
): Int {
    if (current !in 0 until size || positionMs > 3_000L) return -1
    val repeat = RepeatMode.entries.getOrElse(mode) { RepeatMode.OFF }
    return desktopPreviousQueueIndex(current, size - 1, repeat, isLive = false) ?: -1
}
