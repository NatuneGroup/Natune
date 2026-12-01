/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * SimpMusic player style: SimpMusic's default now-playing screen, its NowPlayingContentSpotify
 * (https://github.com/maxrave-dev/SimpMusic, GPL-3.0). It scrolls: the artwork, info row, scrubber
 * and transport are one screen-height hero, and below the fold sit the lyrics, artist and track
 * info cards; scroll past the hero and a compact toolbar sticks to the top. The hero's rhythm is
 * SimpMusic's measured gap = (screen - top bar - artwork - info - 30dp) / 2, spent above the artwork
 * and again below it where the current lyric line lives. Kotlin Multiplatform port for Natune.
 */

package com.metrolist.shared.ui.natune.player.simpmusic

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.api.ReturnYouTubeDislike
import com.metrolist.shared.api.SongWatchInformation
import com.metrolist.shared.api.VideoVotes
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_like
import com.metrolist.shared.generated.resources.add_to_playlist
import com.metrolist.shared.generated.resources.artists
import com.metrolist.shared.generated.resources.collapse
import com.metrolist.shared.generated.resources.description
import com.metrolist.shared.generated.resources.details
import com.metrolist.shared.generated.resources.like_and_dislike
import com.metrolist.shared.generated.resources.line_synced
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.lyrics_provided_by
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.natune_player_expand_more
import com.metrolist.shared.generated.resources.natune_player_favorite
import com.metrolist.shared.generated.resources.natune_player_favorite_border
import com.metrolist.shared.generated.resources.natune_player_more_vert
import com.metrolist.shared.generated.resources.natune_player_pause
import com.metrolist.shared.generated.resources.natune_player_play
import com.metrolist.shared.generated.resources.natune_simpmusic_add_circle_outline
import com.metrolist.shared.generated.resources.natune_simpmusic_favorite
import com.metrolist.shared.generated.resources.natune_simpmusic_favorite_border
import com.metrolist.shared.generated.resources.natune_simpmusic_info
import com.metrolist.shared.generated.resources.natune_simpmusic_playlist_add
import com.metrolist.shared.generated.resources.natune_simpmusic_queue_music
import com.metrolist.shared.generated.resources.natune_simpmusic_share
import com.metrolist.shared.generated.resources.now_playing
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.play_next
import com.metrolist.shared.generated.resources.published_on
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.generated.resources.rich_synced
import com.metrolist.shared.generated.resources.share
import com.metrolist.shared.generated.resources.show
import com.metrolist.shared.generated.resources.unsynced
import com.metrolist.shared.generated.resources.view_count_value
import com.metrolist.shared.generated.resources.widget_pause
import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.state.GlobalYouTubeRepository
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.natune.kit.INLINE_LYRIC_LINES_PER_PAGE
import com.metrolist.shared.ui.natune.kit.InlineLyricTimedWord
import com.metrolist.shared.ui.natune.kit.LocalPlayerPresentation
import com.metrolist.shared.ui.natune.kit.LosslessOrStats
import com.metrolist.shared.ui.natune.kit.MarqueeText
import com.metrolist.shared.ui.natune.kit.NatuneCustomSlider
import com.metrolist.shared.ui.natune.kit.NatuneLyricsPane
import com.metrolist.shared.ui.natune.kit.NatunePlayerScope
import com.metrolist.shared.ui.natune.kit.PlayerControlKind
import com.metrolist.shared.ui.natune.kit.inlineLyricChunkIndexAt
import com.metrolist.shared.ui.natune.kit.inlineLyricChunkText
import com.metrolist.shared.ui.natune.kit.inlineLyricChunkWordText
import com.metrolist.shared.ui.natune.kit.ordinarySleeve
import com.metrolist.shared.ui.natune.kit.playerControlMotion
import com.metrolist.shared.ui.natune.kit.playerSeekDoubleTap
import com.metrolist.shared.ui.natune.kit.rememberMeasuredInlineLyricPages
import com.metrolist.shared.ui.natune.player.bitchord.SweptLyricLine
import com.metrolist.shared.ui.natune.player.bitchord.UNSUNG_ALPHA_STRIP
import com.metrolist.shared.ui.natune.player.bitchord.rememberLyricClock
import com.metrolist.shared.ui.natune.player.bitchord.toBitChordLyrics
import com.metrolist.shared.ui.navigation.NavigationBackHandler
import com.metrolist.shared.ui.player.LocalPlayerPlatform
import com.metrolist.shared.ui.statistics.StatisticsFormatter
import com.metrolist.shared.ui.theme.currentAppLocaleList
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The dark ground the palette gradient fades into — SimpMusic's own backdrop colour. */
internal val SimpMusicBackdrop = Color(0xFF121212)

/** The artist card's panel, the one card SimpMusic keeps off the palette. */
private val CardPanel = Color(0xFF212121)

/** Ceiling on how light a palette colour may be before it is used under light text. */
private const val MAX_SURFACE_LUMINANCE = 0.10f

/** Pulls a palette colour toward the backdrop until light text reads on it; bounded, so it terminates. */
internal fun Color.asSimpMusicSurface(): Color {
    var c = this
    var steps = 0
    while (c.luminance() > MAX_SURFACE_LUMINANCE && steps++ < 16) c = lerp(c, SimpMusicBackdrop, 0.2f)
    return c
}

/** Lyrics inside the 300dp card: between the renderers' 26sp and fine print. */
private const val CARD_LYRICS_SIZE_SP = 21f

/** Side gutter for everything below the artwork, and for the cards. */
internal val SimpMusicGutter = 20.dp

/** Floor for the gap above and below the artwork, so the controls never slide off a short screen. */
private val MinGap = 30.dp

/** Artwork width as a fraction of the screen: Spotify's clear margin either side. */
private const val ARTWORK_WIDTH_FRACTION = 0.84f

/** The band reserved for the current lyric line, between the artwork and the title row. */
private val LyricBandHeight = 48.dp

@Composable
fun SimpMusicPlayerContent(
    scope: NatunePlayerScope,
    modifier: Modifier = Modifier,
) {
    val mediaMetadata = scope.song
    val actions = scope.actions
    val presentation = LocalPlayerPresentation.current
    val density = LocalDensity.current
    val startColor = remember(scope.dominantColor) { scope.dominantColor.asSimpMusicSurface() }
    val lyricLines = remember(scope.lyrics) { scope.lyrics.filter { it.time > 0L || it.words != null } }
    val scrollState = rememberScrollState()
    var hasScrolled by remember { mutableStateOf(false) }
    LaunchedEffect(scrollState) {
        snapshotFlow { scrollState.value > 0 }.first { it }
        hasScrolled = true
    }

    var queueOpen by rememberSaveable { mutableStateOf(false) }
    var lyricsFullscreenOpen by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(mediaMetadata.id) { lyricsFullscreenOpen = false }
    NavigationBackHandler(enabled = queueOpen || lyricsFullscreenOpen) {
        queueOpen = false
        lyricsFullscreenOpen = false
    }

    var topBarHeight by remember { mutableStateOf(0.dp) }
    var infoHeight by remember { mutableStateOf(0.dp) }

    MaterialTheme(typography = simpMusicTypography()) {
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val screenHeight = maxHeight
            val lyricBand =
                if (lyricLines.isEmpty()) {
                    0.dp
                } else {
                    val twoLineHeight =
                        with(density) {
                            MaterialTheme.typography.labelMedium
                                .resolvedLineHeight()
                                .toDp() *
                                INLINE_LYRIC_LINES_PER_PAGE
                        }
                    maxOf(LyricBandHeight, twoLineHeight)
                }
            val artworkSide =
                (maxWidth * ARTWORK_WIDTH_FRACTION)
                    .coerceAtMost(screenHeight - topBarHeight - infoHeight - lyricBand - MinGap * 2)
                    .coerceAtLeast(0.dp)
            val gap = ((screenHeight - topBarHeight - artworkSide - lyricBand - infoHeight - MinGap) / 2).coerceAtLeast(MinGap)
            val screenHeightPx = with(density) { screenHeight.toPx() }

            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .then(
                            if (presentation.sharedBackground) {
                                Modifier
                            } else {
                                Modifier.background(SimpMusicBackdrop).simpMusicHeroWash(startColor, screenHeightPx)
                            },
                        ).verticalScroll(scrollState),
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(screenHeight)) {
                    SimpMusicArtworkPager(
                        scope = scope,
                        topInset = topBarHeight + gap,
                        side = artworkSide,
                        modifier = Modifier.fillMaxWidth().height(screenHeight),
                    )
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Spacer(Modifier.height(topBarHeight))
                        Spacer(Modifier.height(gap))
                        Spacer(Modifier.fillMaxWidth().height(artworkSide))
                        SimpMusicLyricLine(
                            lines = lyricLines,
                            positionProvider = scope.positionProvider,
                            durationMs = scope.durationMs,
                            active = scope.isPlaying,
                            modifier = Modifier.fillMaxWidth().height(lyricBand),
                        )
                        Spacer(Modifier.height(gap))
                        Column(modifier = Modifier.onGloballyPositioned { infoHeight = with(density) { it.size.height.toDp() } }) {
                            SimpMusicTrackInfoRow(scope = scope, modifier = Modifier.fillMaxWidth().padding(horizontal = SimpMusicGutter))
                            Spacer(Modifier.height(15.dp))
                            SimpMusicProgressRow(scope = scope, modifier = Modifier.fillMaxWidth().padding(horizontal = SimpMusicGutter))
                            Spacer(Modifier.height(6.dp))
                            SimpMusicTransportRow(scope = scope, modifier = Modifier.fillMaxWidth().padding(horizontal = SimpMusicGutter))
                            SimpMusicActionRow(
                                scope = scope,
                                onOpenQueue = { queueOpen = true },
                                modifier = Modifier.fillMaxWidth().padding(horizontal = SimpMusicGutter),
                            )
                        }
                    }
                    SimpMusicTopBar(
                        title = mediaMetadata.title,
                        onCollapse = actions.collapse,
                        onMenu = actions.showMenu,
                        modifier = Modifier.fillMaxWidth().onGloballyPositioned { topBarHeight = with(density) { it.size.height.toDp() } },
                    )
                }

                Column(modifier = Modifier.padding(horizontal = SimpMusicGutter)) {
                    SimpMusicLyricsCard(
                        scope = scope,
                        containerColor = startColor,
                        renderLyrics = hasScrolled,
                        onShowLyrics = { lyricsFullscreenOpen = true },
                        modifier = Modifier.padding(top = 10.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    SimpMusicDetailCards(scope = scope, containerColor = startColor)
                    Spacer(Modifier.height(10.dp))
                    Spacer(Modifier.height(WindowInsets.systemBars.asPaddingValues().calculateBottomPadding()))
                }
            }

            val toolbarVisible by remember(screenHeightPx) { derivedStateOf { scrollState.value > screenHeightPx * 0.6f } }
            AnimatedVisibility(visible = toolbarVisible, enter = fadeIn() + slideInVertically(), exit = fadeOut() + slideOutVertically()) {
                SimpMusicStickyToolbar(scope = scope, containerColor = lerp(startColor, Color.Black, 0.18f))
            }

            if (queueOpen) SimpMusicQueueSheet(scope = scope, onDismiss = { queueOpen = false })
            if (lyricsFullscreenOpen) {
                SimpMusicFullscreenLyricsSheet(scope = scope, color = startColor, onDismiss = {
                    lyricsFullscreenOpen =
                        false
                })
            }
        }
    }
}

/** The diagonal palette gradient over the first screen height only, fading into the backdrop. */
private fun Modifier.simpMusicHeroWash(
    start: Color,
    screenHeightPx: Float,
): Modifier =
    this.drawBehind {
        val area = Size(size.width, screenHeightPx)
        drawRect(
            brush =
                Brush.linearGradient(
                    colors = listOf(start, SimpMusicBackdrop),
                    start = Offset.Zero,
                    end = Offset(size.width, screenHeightPx),
                ),
            size = area,
        )
        drawRect(
            brush =
                Brush.verticalGradient(
                    0.0f to SimpMusicBackdrop.copy(alpha = 0f),
                    0.55f to SimpMusicBackdrop.copy(alpha = 0.45f),
                    0.95f to SimpMusicBackdrop,
                    startY = 0f,
                    endY = screenHeightPx,
                ),
            size = area,
        )
    }

/** Collapse chevron, "NOW PLAYING" over the track title, and the overflow menu. */
@Composable
private fun SimpMusicTopBar(
    title: String,
    onCollapse: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(WindowInsets.statusBars.asPaddingValues()).padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onCollapse) {
            Icon(
                painter = painterResource(Res.drawable.natune_player_expand_more),
                contentDescription = stringResource(Res.string.collapse),
                tint = Color.White,
            )
        }
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(Res.string.now_playing).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.7f),
                maxLines = 1,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onMenu) {
            Icon(
                painter = painterResource(Res.drawable.natune_player_more_vert),
                contentDescription = stringResource(Res.string.more_options),
                tint = Color.White,
            )
        }
    }
}

/**
 * The artwork, one page per queue entry, sitting at [topInset] down a full-screen-tall pager. A
 * settled page takes over playback; a page abandoned mid-drag does not.
 */
@Composable
private fun SimpMusicArtworkPager(
    scope: NatunePlayerScope,
    topInset: Dp,
    side: Dp,
    modifier: Modifier = Modifier,
) {
    val queue = scope.queueItems
    val currentIndex = scope.currentQueueIndex
    if (queue.isEmpty()) {
        SimpMusicArtwork(scope.artworkUrl, topInset, side, modifier)
        return
    }
    val pagerState = rememberPagerState(initialPage = currentIndex.coerceAtLeast(0)) { queue.size }
    var pendingSeek by remember { mutableStateOf<Int?>(null) }
    val liveIndex = rememberUpdatedState(currentIndex)
    val liveKeys = rememberUpdatedState(scope.queueEntryKeys)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.distinctUntilChanged().collect { settled ->
            val index = liveIndex.value
            val key = liveKeys.value.getOrNull(settled)
            if (settled != index && key != null) {
                pendingSeek = settled
                when (settled) {
                    index + 1 -> scope.actions.skipToNext()
                    index - 1 -> scope.actions.skipToPrevious()
                    else -> scope.actions.playQueueEntry(key)
                }
            }
        }
    }
    LaunchedEffect(currentIndex, queue.size) {
        val pending = pendingSeek
        if (pending != null) {
            if (currentIndex == pending) pendingSeek = null
            return@LaunchedEffect
        }
        if (currentIndex !in queue.indices || pagerState.currentPage == currentIndex) return@LaunchedEffect
        if (kotlin.math.abs(currentIndex - pagerState.currentPage) ==
            1
        ) {
            pagerState.animateScrollToPage(currentIndex)
        } else {
            pagerState.scrollToPage(currentIndex)
        }
    }
    HorizontalPager(
        state = pagerState,
        beyondViewportPageCount = 1,
        userScrollEnabled = LocalPlayerPresentation.current.swipeArtwork,
        modifier = modifier,
    ) { page ->
        val url = if (page == currentIndex) scope.artworkUrl else queue.getOrNull(page)?.thumbnail
        SimpMusicArtwork(url, topInset, side, Modifier.fillMaxSize())
    }
}

/** One [side]-square sleeve, placed at [topInset] so it lands on the space the hero reserved. */
@Composable
private fun SimpMusicArtwork(
    url: String?,
    topInset: Dp,
    side: Dp,
    modifier: Modifier = Modifier,
) {
    val presentation = LocalPlayerPresentation.current
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(topInset))
        AsyncImage(
            url = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier =
                Modifier
                    .size(side)
                    .ordinarySleeve(presentation.hideSleeve)
                    .clip(RoundedCornerShape(presentation.radius(8.dp)))
                    .playerSeekDoubleTap(),
        )
    }
}

/** The line being sung, centred in the gap under the sleeve; swept word by word where the words are timed. */
@Composable
private fun SimpMusicLyricLine(
    lines: List<LyricsEntry>,
    positionProvider: () -> Long,
    durationMs: Long,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val sweptLines = remember(lines) { lines.toBitChordLyrics() }
    val clock = rememberLyricClock(positionProvider(), active)
    val index by remember(sweptLines) { derivedStateOf { sweptLines.indexOfLast { it.timeMs <= clock.longValue } } }
    val current = sweptLines.getOrNull(index)
    val style = MaterialTheme.typography.labelMedium.copy(textAlign = TextAlign.Center)

    BoxWithConstraints(modifier = modifier.padding(horizontal = SimpMusicGutter), contentAlignment = Alignment.Center) {
        if (current == null) return@BoxWithConstraints
        val words =
            remember(current.words) { current.words.map { InlineLyricTimedWord(text = it.text, startMs = it.startMs, endMs = it.endMs) } }
        val cueEndMs =
            sweptLines.getOrNull(index + 1)?.timeMs
                ?: current.sungUntilMs?.takeIf { it > current.timeMs }
                ?: current.words
                    .lastOrNull()
                    ?.endMs
                    ?.takeIf { it > current.timeMs }
                ?: durationMs.takeIf { it > current.timeMs }
                ?: (current.timeMs + 4_000L)
        val pages =
            rememberMeasuredInlineLyricPages(
                text = current.text,
                words = words,
                linesPerPage = INLINE_LYRIC_LINES_PER_PAGE,
                cueStartMs = current.timeMs,
                cueEndMs = cueEndMs,
                style = style,
                maxWidth = maxWidth,
            )
        val chunk = pages.chunks.getOrNull(inlineLyricChunkIndexAt(pages.chunks, clock.longValue)) ?: return@BoxWithConstraints
        val pageLine =
            remember(current, pages, chunk) {
                val pageWords =
                    pages.wordRanges.mapNotNull { wordRange ->
                        val word = current.words.getOrNull(wordRange.wordIndex) ?: return@mapNotNull null
                        val pageWordText = inlineLyricChunkWordText(current.text, chunk, wordRange) ?: return@mapNotNull null
                        word.copy(text = pageWordText)
                    }
                current.copy(timeMs = chunk.startMs, text = inlineLyricChunkText(current.text, chunk), words = pageWords)
            }
        if (current.isWordSynced) {
            SweptLyricLine(
                line = pageLine,
                clock = clock,
                style = style,
                dimAlpha = UNSUNG_ALPHA_STRIP,
                minLines = INLINE_LYRIC_LINES_PER_PAGE,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Crossfade(targetState = pageLine.text, animationSpec = tween(300), label = "simpMusicLyricLine") { text ->
                Text(
                    text = text,
                    style = style,
                    color = Color.White,
                    minLines = INLINE_LYRIC_LINES_PER_PAGE,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** Title and artist on the left; add-to-playlist and like on the right, button for button. */
@Composable
private fun SimpMusicTrackInfoRow(
    scope: NatunePlayerScope,
    modifier: Modifier = Modifier,
) {
    val liked = scope.isLiked
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            MarqueeText(text = scope.title, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(Modifier.height(3.dp))
            MarqueeText(text = scope.artistNames, fontSize = 15.sp, fontWeight = FontWeight.Normal, color = Color.White.copy(alpha = 0.66f))
        }
        IconButton(onClick = scope.actions.addToPlaylist, modifier = Modifier.size(36.dp)) {
            Icon(
                painter = painterResource(Res.drawable.natune_simpmusic_add_circle_outline),
                contentDescription = stringResource(Res.string.add_to_playlist),
                tint = Color.White,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.size(12.dp))
        IconButton(onClick = scope.actions.toggleLike, modifier = Modifier.size(40.dp)) {
            Icon(
                painter =
                    painterResource(
                        if (liked) Res.drawable.natune_simpmusic_favorite else Res.drawable.natune_simpmusic_favorite_border,
                    ),
                contentDescription = stringResource(Res.string.action_like),
                tint = if (liked) MaterialTheme.colorScheme.error else Color.White,
                modifier = Modifier.size(32.dp).playerControlMotion(PlayerControlKind.Like, liked),
            )
        }
    }
}

/** SimpMusic's slider: a 5dp track and an 8dp square thumb, with elapsed and total either side. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SimpMusicProgressRow(
    scope: NatunePlayerScope,
    modifier: Modifier = Modifier,
) {
    val duration = scope.durationMs
    val hasDuration = duration > 0L
    val safeDuration = if (hasDuration) duration else 1L
    val shown = (scope.sliderPosition ?: scope.positionProvider()).coerceIn(0L, safeDuration)
    val trackColor = Color.White
    Column(modifier = modifier) {
        NatuneCustomSlider(
            value = shown.toFloat() / safeDuration.toFloat(),
            valueRange = 0f..1f,
            onValueChange = { scope.actions.seek((it * safeDuration).toLong()) },
            onValueChangeFinished = scope.actions.seekFinished,
            track = { sliderState ->
                SliderDefaults.Track(
                    modifier = Modifier.height(5.dp),
                    enabled = true,
                    sliderState = sliderState,
                    colors =
                        SliderDefaults.colors().copy(
                            thumbColor = trackColor,
                            activeTrackColor = trackColor,
                            inactiveTrackColor = Color.White.copy(alpha = 0.3f),
                        ),
                    thumbTrackGapSize = 0.dp,
                    drawTick = { _, _ -> },
                    drawStopIndicator = null,
                )
            },
            thumb = {
                SliderDefaults.Thumb(
                    modifier = Modifier.height(18.dp).width(8.dp).padding(vertical = 4.dp),
                    thumbSize = DpSize(8.dp, 8.dp),
                    interactionSource = remember { MutableInteractionSource() },
                    colors = SliderDefaults.colors().copy(thumbColor = trackColor),
                    enabled = true,
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Text(text = simpMusicClockTime(shown), style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.55f))
            }
            if (LocalPlayerPresentation.current.showCodec) LosslessOrStats(quality = scope.quality, onClick = scope.actions.showSongDetails)
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (hasDuration) simpMusicClockTime(duration) else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.55f),
                )
            }
        }
    }
}

/** `mm:ss`, zero-padded, the way SimpMusic's formatDuration writes it. */
internal fun simpMusicClockTime(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0L)
    return "${(total / 60).toString().padStart(2, '0')}:${(total % 60).toString().padStart(2, '0')}"
}

/** Track details on the left, play-next and the queue on the right. */
@Composable
internal fun SimpMusicActionRow(
    scope: NatunePlayerScope,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.height(32.dp), verticalAlignment = Alignment.CenterVertically) {
        SimpMusicActionIcon(Res.drawable.natune_simpmusic_info, stringResource(Res.string.details), scope.actions.showSongDetails)
        Spacer(Modifier.weight(1f))
        SimpMusicActionIcon(Res.drawable.natune_simpmusic_playlist_add, stringResource(Res.string.play_next)) {
            scope.session.addToQueue(scope.song.toSongItem(), playNext = true)
        }
        Spacer(Modifier.size(12.dp))
        SimpMusicActionIcon(Res.drawable.natune_simpmusic_queue_music, stringResource(Res.string.queue), onOpenQueue)
    }
}

@Composable
internal fun SimpMusicActionIcon(
    icon: DrawableResource,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(modifier = Modifier.size(24.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(painter = painterResource(icon), contentDescription = contentDescription, tint = Color.White)
    }
}

/** Rich (word-timed), line-synced or unsynced, by what the parsed lyrics actually carry. */
@Composable
private fun lyricsSyncLabel(lyrics: List<LyricsEntry>): String =
    stringResource(
        when {
            lyrics.any { !it.words.isNullOrEmpty() } -> Res.string.rich_synced
            lyrics.any { it.time > 0L } -> Res.string.line_synced
            else -> Res.string.unsynced
        },
    )

/** The lyrics card: a header (label, share, "Show"), the lyrics, and the sync type and provider. */
@Composable
private fun SimpMusicLyricsCard(
    scope: NatunePlayerScope,
    containerColor: Color,
    renderLyrics: Boolean,
    onShowLyrics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lyrics = scope.lyrics
    if (lyrics.isEmpty()) return
    val shareLyrics = LocalPlayerPlatform.current.lyricsShareAction(scope.viewModel)
    val provider = scope.uiState.lyricsProvider?.takeIf { it.isNotBlank() }
    ElevatedCard(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.elevatedCardColors().copy(containerColor = containerColor),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(15.dp)) {
            Spacer(Modifier.height(5.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = stringResource(Res.string.lyrics), style = MaterialTheme.typography.labelLarge, color = Color.White)
                Spacer(Modifier.weight(1f))
                if (shareLyrics != null) {
                    SimpMusicActionIcon(Res.drawable.natune_simpmusic_share, stringResource(Res.string.share)) {
                        shareLyrics(lyrics.joinToString("\n") { it.text })
                    }
                    Spacer(Modifier.size(8.dp))
                }
                TextButton(onClick = onShowLyrics, contentPadding = PaddingValues(0.dp), modifier = Modifier.height(20.dp)) {
                    Text(text = stringResource(Res.string.show), color = Color.White)
                }
            }
            Spacer(Modifier.height(18.dp))
            // The card's lyrics compose once the page has been scrolled, not under the hero.
            Box(modifier = Modifier.fillMaxWidth().height(300.dp)) {
                if (renderLyrics) NatuneLyricsPane(scope = scope, modifier = Modifier.fillMaxSize(), textColor = Color.White)
            }
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                Text(
                    text = lyricsSyncLabel(lyrics),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.45f),
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                )
                if (provider != null) {
                    Text(
                        text = stringResource(Res.string.lyrics_provided_by, provider),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.45f),
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/** The artist card and the track info card, from the video's watch page and its vote counts. */
@Composable
private fun SimpMusicDetailCards(
    scope: NatunePlayerScope,
    containerColor: Color,
) {
    val song = scope.song
    var watchInformation by remember(song.id) { mutableStateOf<SongWatchInformation?>(null) }
    var votes by remember(song.id) { mutableStateOf<VideoVotes?>(null) }
    val languageTag = currentAppLocaleList()[0].toLanguageTag()
    LaunchedEffect(song.id, languageTag) {
        if (!song.isLocal) {
            watchInformation =
                runCatching { GlobalYouTubeRepository.instance.getSongWatchInformation(song.id, languageTag) }.getOrNull()
        }
    }
    LaunchedEffect(song.id) { if (!song.isLocal) votes = runCatching { ReturnYouTubeDislike.votes(song.id) }.getOrNull() }
    val numbers = remember(languageTag) { StatisticsFormatter(languageTag) }
    val info = watchInformation
    val artistId = song.artists.firstOrNull { !it.id.isNullOrBlank() }?.id
    val author = info?.artist ?: song.artists.firstOrNull()?.name

    AnimatedVisibility(visible = author != null) {
        ElevatedCard(
            onClick = {
                if (artistId != null) {
                    scope.actions.collapse()
                    scope.actions.navigateToArtist(artistId)
                }
            },
            enabled = artistId != null,
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.elevatedCardColors().copy(containerColor = CardPanel),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(15.dp)) {
                Text(text = stringResource(Res.string.artists), style = MaterialTheme.typography.labelLarge, color = Color.White)
                Spacer(Modifier.height(12.dp))
                Text(text = author.orEmpty(), style = MaterialTheme.typography.titleMedium, color = Color.White)
                info?.subscriberCount?.takeIf { it.isNotBlank() }?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(text = it, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
                }
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    val viewCount = info?.viewCount ?: votes?.viewCount?.takeIf { it > 0 }
    val likeCount = info?.likeCount ?: votes?.likes
    AnimatedVisibility(visible = viewCount != null || info?.description != null) {
        ElevatedCard(
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.elevatedCardColors().copy(containerColor = containerColor),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(15.dp).fillMaxWidth()) {
                info?.uploadDate?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = stringResource(Res.string.published_on, it),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                    )
                    Spacer(Modifier.height(10.dp))
                }
                viewCount?.let {
                    Text(
                        text = stringResource(Res.string.view_count_value, numbers.number(it)),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                    Spacer(Modifier.height(10.dp))
                }
                if (likeCount != null || votes != null) {
                    Text(
                        text =
                            stringResource(
                                Res.string.like_and_dislike,
                                numbers.number(likeCount ?: 0L),
                                numbers.number(votes?.dislikes ?: 0L),
                            ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.8f),
                    )
                    Spacer(Modifier.height(10.dp))
                }
                info?.description?.takeIf { it.isNotBlank() }?.let {
                    Text(text = stringResource(Res.string.description), style = MaterialTheme.typography.labelMedium, color = Color.White)
                    Spacer(Modifier.height(10.dp))
                    Text(text = it, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
                }
            }
        }
    }
}

/** Compact header that sticks to the top once the hero's controls have scrolled away. */
@Composable
private fun SimpMusicStickyToolbar(
    scope: NatunePlayerScope,
    containerColor: Color,
) {
    val liked = scope.isLiked
    val isPlaying = scope.isPlaying
    ElevatedCard(
        shape = RoundedCornerShape(0.dp),
        colors = CardDefaults.elevatedCardColors().copy(containerColor = containerColor),
        elevation = CardDefaults.elevatedCardElevation(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(WindowInsets.statusBars.asPaddingValues()).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = scope.actions.collapse) {
                Icon(
                    painter = painterResource(Res.drawable.natune_player_expand_more),
                    contentDescription = stringResource(Res.string.collapse),
                    tint = Color.White,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = scope.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = scope.artistNames,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.66f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = scope.actions.toggleLike) {
                Icon(
                    painter =
                        painterResource(
                            if (liked) Res.drawable.natune_player_favorite else Res.drawable.natune_player_favorite_border,
                        ),
                    contentDescription = stringResource(Res.string.action_like),
                    tint = if (liked) MaterialTheme.colorScheme.error else Color.White,
                    modifier = Modifier.playerControlMotion(PlayerControlKind.Like, liked),
                )
            }
            IconButton(onClick = scope.actions.togglePlayPause) {
                Icon(
                    painter = painterResource(if (isPlaying) Res.drawable.natune_player_pause else Res.drawable.natune_player_play),
                    contentDescription = stringResource(if (isPlaying) Res.string.widget_pause else Res.string.play),
                    tint = Color.White,
                    modifier = Modifier.playerControlMotion(PlayerControlKind.PlayPause, isPlaying),
                )
            }
        }
    }
}

/** One transport control: a circular ripple [cell] wide holding an [icon]-wide glyph, in its own weighted slot. */
@Composable
internal fun RowScope.SimpMusicControl(
    cell: Dp,
    icon: Dp,
    drawable: DrawableResource,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    enabled: Boolean = true,
    iconModifier: Modifier = Modifier,
) {
    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier.size(cell).clip(CircleShape).clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(drawable),
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(icon).then(iconModifier),
            )
        }
    }
}
