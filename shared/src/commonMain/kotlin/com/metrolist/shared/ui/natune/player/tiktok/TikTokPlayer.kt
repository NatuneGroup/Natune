/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * TikTok player style — the queue as a vertical feed. Each page is one queued track; swiping
 * settles on a page and plays it, and the feed follows the player when the track changes on its
 * own. Over the feed sit the top navigation (full screen, Home and Library tabs, search), the
 * progress row, and the in-place queue that blurs the feed behind it. Kotlin Multiplatform port
 * for Natune.
 */

package com.metrolist.shared.ui.natune.player.tiktok

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.filter_library
import com.metrolist.shared.generated.resources.home
import com.metrolist.shared.generated.resources.natune_solar_fullscreen_exit_linear
import com.metrolist.shared.generated.resources.natune_solar_fullscreen_linear
import com.metrolist.shared.generated.resources.natune_solar_magnifer_linear
import com.metrolist.shared.generated.resources.search
import com.metrolist.shared.generated.resources.tiktok_feed_exit_fullscreen
import com.metrolist.shared.generated.resources.tiktok_feed_fullscreen
import com.metrolist.shared.ui.natune.kit.LocalPlayerPresentation
import com.metrolist.shared.ui.natune.kit.NatunePlayerScope
import com.metrolist.shared.ui.natune.kit.NatuneSection
import com.metrolist.shared.ui.natune.player.applemusic.AppleMusicQueueSheet
import com.metrolist.shared.ui.navigation.NavigationBackHandler
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val TIKTOK_TOP_NAV_HEIGHT = 44.dp
private val TIKTOK_QUEUE_FEED_BLUR = 72.dp

/** How long a swipe waits for the player to land on the page it asked for before the feed snaps back. */
private const val PENDING_SEEK_TIMEOUT_MS = 1_500L

private val TIKTOK_FEED_TABS =
    listOf(
        NatuneSection.HOME to Res.string.home,
        NatuneSection.LIBRARY to Res.string.filter_library,
    )

@Composable
fun TikTokPlayerContent(
    scope: NatunePlayerScope,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val actions = scope.actions
    val queueItems = scope.queueItems
    val queueKeys = scope.queueEntryKeys
    val currentIndex = scope.currentQueueIndex
    val pagerState = rememberPagerState(initialPage = currentIndex.coerceAtLeast(0)) { queueItems.size }

    // The page a swipe asked the player for, until the player reports it is there.
    var pendingSeekTarget by remember { mutableStateOf<Int?>(null) }
    // True while the feed animates itself onto a track the player advanced to, so the pause overlay stays hidden.
    var autoAdvancing by remember { mutableStateOf(false) }

    val skipTo =
        remember(actions) {
            { target: Int, from: Int, keys: List<Long> ->
                when (target) {
                    from -> Unit
                    from + 1 -> actions.skipToNext()
                    from - 1 -> actions.skipToPrevious()
                    else -> keys.getOrNull(target)?.let(actions.playQueueEntry)
                }
                Unit
            }
        }
    val currentIndexState = rememberUpdatedState(currentIndex)
    val queueKeysState = rememberUpdatedState(queueKeys)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { settled ->
                val liveIndex = currentIndexState.value
                val liveKeys = queueKeysState.value
                if (liveKeys.isNotEmpty() && settled != liveIndex && settled in liveKeys.indices) {
                    pendingSeekTarget = settled
                    skipTo(settled, liveIndex, liveKeys)
                }
            }
    }
    LaunchedEffect(currentIndex, queueItems.size) {
        if (queueItems.isEmpty()) return@LaunchedEffect
        val pending = pendingSeekTarget
        if (pending != null) {
            if (currentIndex == pending) pendingSeekTarget = null
            return@LaunchedEffect
        }
        if (currentIndex !in queueItems.indices || pagerState.currentPage == currentIndex) return@LaunchedEffect
        if (pagerState.isScrollInProgress) {
            snapshotFlow { pagerState.isScrollInProgress }.first { !it }
            if (pagerState.currentPage == currentIndex) return@LaunchedEffect
        }
        val delta = currentIndex - pagerState.currentPage
        if (delta == 1 || delta == -1) {
            autoAdvancing = true
            try {
                pagerState.animateScrollToPage(currentIndex)
            } finally {
                autoAdvancing = false
            }
        } else {
            pagerState.scrollToPage(currentIndex)
        }
    }
    LaunchedEffect(pendingSeekTarget) {
        val pending = pendingSeekTarget ?: return@LaunchedEffect
        delay(PENDING_SEEK_TIMEOUT_MS)
        if (pendingSeekTarget == pending) {
            pendingSeekTarget = null
            val index = currentIndexState.value
            if (index in queueItems.indices && pagerState.currentPage != index && !pagerState.isScrollInProgress) {
                pagerState.scrollToPage(index)
            }
        }
    }

    var lastHapticIndex by remember { mutableIntStateOf(currentIndex) }
    LaunchedEffect(currentIndex) {
        if (currentIndex != lastHapticIndex) {
            lastHapticIndex = currentIndex
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    var lyricsOpen by rememberSaveable { mutableStateOf(false) }
    var queueOpen by rememberSaveable { mutableStateOf(false) }
    var immersive by rememberSaveable { mutableStateOf(false) }
    NavigationBackHandler(enabled = lyricsOpen) { lyricsOpen = false }
    NavigationBackHandler(enabled = immersive) { immersive = false }
    NavigationBackHandler(enabled = queueOpen) { queueOpen = false }
    val toggleImmersive = {
        immersive = !immersive
        if (immersive) {
            lyricsOpen = false
            queueOpen = false
        }
    }

    val stableTopInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navigationBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val topChromeHeight = stableTopInset + TIKTOK_TOP_NAV_HEIGHT + 4.dp
    val bottomChromeHeight = TIKTOK_PROGRESS_ROW_HEIGHT + navigationBarInset
    val feedBlur by animateDpAsState(
        targetValue = if (queueOpen) TIKTOK_QUEUE_FEED_BLUR else 0.dp,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "tiktokQueueFeedBlur",
    )

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .then(if (LocalPlayerPresentation.current.sharedBackground) Modifier else Modifier.background(TIKTOK_EMPTY_BACKDROP)),
    ) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize().then(if (feedBlur > 0.dp) Modifier.blur(feedBlur) else Modifier),
            beyondViewportPageCount = 1,
            pageSpacing = 0.dp,
            key = { page -> queueKeys.getOrNull(page) ?: page.toLong() },
        ) { page ->
            val item = queueItems.getOrNull(page)
            val key = queueKeys.getOrNull(page)
            if (item == null || key == null) {
                Box(Modifier.fillMaxSize().tiktokScrim())
                return@VerticalPager
            }
            TikTokSongPage(
                scope = scope,
                page = item,
                pageKey = key,
                isCurrentPage = page == currentIndex,
                suppressPauseOverlay = scope.isLoading || autoAdvancing,
                immersive = immersive,
                lyricsOpen = lyricsOpen,
                topChromeHeight = if (immersive) stableTopInset else topChromeHeight,
                bottomChromeHeight = bottomChromeHeight,
                onToggleLyrics = { lyricsOpen = !lyricsOpen },
                onQueueClick = {
                    lyricsOpen = false
                    queueOpen = true
                },
            )
        }

        AnimatedVisibility(
            visible = queueOpen,
            enter = slideInVertically(tween(600, easing = FastOutSlowInEasing)) { it / 4 } + fadeIn(tween(600)),
            exit = fadeOut(tween(400)) + slideOutVertically(tween(400, easing = FastOutSlowInEasing)) { it / 4 },
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f))
                        .padding(top = topChromeHeight, bottom = bottomChromeHeight),
            ) {
                AppleMusicQueueSheet(scope = scope, onClose = { queueOpen = false })
            }
        }

        AnimatedVisibility(visible = !immersive, enter = fadeIn(tween(200)), exit = fadeOut(tween(200))) {
            TikTokTopNavigation(
                scope = scope,
                topInset = stableTopInset,
                onFullscreen = toggleImmersive,
            )
        }

        AnimatedVisibility(
            visible = !immersive,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(200)),
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0f), Color.Black.copy(alpha = 0.45f), Color.Black))),
        ) {
            TikTokProgressRow(scope = scope)
        }

        if (immersive) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = stableTopInset + 6.dp, end = 12.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .tiktokNoRippleClickable(onClick = { immersive = false }),
            ) {
                Icon(
                    painter = painterResource(Res.drawable.natune_solar_fullscreen_exit_linear),
                    contentDescription = stringResource(Res.string.tiktok_feed_exit_fullscreen),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

/** Full screen on the left, the Home and Library tabs in the middle, search on the right. */
@Composable
private fun TikTokTopNavigation(
    scope: NatunePlayerScope,
    topInset: Dp,
    onFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navigateToSection = scope.actions.navigateToSection
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                .padding(top = topInset)
                .height(TIKTOK_TOP_NAV_HEIGHT)
                .padding(horizontal = 6.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(40.dp).clip(CircleShape).tiktokNoRippleClickable(onClick = onFullscreen),
        ) {
            Icon(
                painter = painterResource(Res.drawable.natune_solar_fullscreen_linear),
                contentDescription = stringResource(Res.string.tiktok_feed_fullscreen),
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.weight(1f))
        if (navigateToSection != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TIKTOK_FEED_TABS.forEach { (section, label) ->
                    TikTokFeedTab(label = label, selected = scope.currentSection == section, onClick = { navigateToSection(section) })
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .tiktokNoRippleClickable(enabled = navigateToSection != null) { navigateToSection?.invoke(NatuneSection.SEARCH) },
        ) {
            AnimatedContent(
                targetState = scope.isLoading,
                transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(160)) },
                contentAlignment = Alignment.Center,
                label = "tiktokSearchLoadingSlot",
            ) { loading ->
                if (loading) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.2.dp, modifier = Modifier.size(20.dp))
                } else if (navigateToSection != null) {
                    Icon(
                        painter = painterResource(Res.drawable.natune_solar_magnifer_linear),
                        contentDescription = stringResource(Res.string.search),
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TikTokFeedTab(
    label: StringResource,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
            Modifier
                .clip(
                    RoundedCornerShape(8.dp),
                ).tiktokNoRippleClickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Text(
            text = stringResource(label),
            color = if (selected) Color.White else TIKTOK_INACTIVE_GRAY,
            fontSize = 16.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Box(
            modifier =
                Modifier
                    .width(22.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(if (selected) Color.White else Color.Transparent),
        )
    }
}
