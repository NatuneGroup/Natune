/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * SpatialFlow player style — the artwork pager backed by the real queue: swiping a page plays that
 * track, and a track change from anywhere else scrolls the pager to it.
 * Kotlin Multiplatform port for Natune.
 */

package com.metrolist.shared.ui.natune.player.spatialflow

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.natune_spatialflow_ic_music_note
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.natune.kit.LocalAnimationsDisabled
import com.metrolist.shared.ui.natune.kit.LocalPlayerPresentation
import com.metrolist.shared.ui.natune.kit.ordinarySleeve
import com.metrolist.shared.ui.natune.kit.playerSeekDoubleTap
import com.metrolist.shared.viewmodels.PlayerViewModel.QueueItemUiModel
import org.jetbrains.compose.resources.painterResource

@Composable
internal fun SpatialFlowArtworkPager(
    currentArtUrl: String?,
    queue: List<QueueItemUiModel>,
    currentIndex: Int,
    userScrollEnabled: Boolean,
    cornerRadius: Dp,
    shadowElevation: Dp,
    onPlaySongAtIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val animationsDisabled = LocalAnimationsDisabled.current
    val pagerState = rememberPagerState(initialPage = currentIndex.coerceAtLeast(0)) { queue.size.coerceAtLeast(1) }

    LaunchedEffect(currentIndex) {
        if (currentIndex >= 0 && currentIndex < pagerState.pageCount && pagerState.currentPage != currentIndex) {
            if (animationsDisabled) pagerState.scrollToPage(currentIndex) else pagerState.animateScrollToPage(currentIndex)
        }
    }

    LaunchedEffect(pagerState.currentPage, pagerState.isScrollInProgress) {
        if (!pagerState.isScrollInProgress && currentIndex >= 0 && pagerState.currentPage != currentIndex) {
            onPlaySongAtIndex(pagerState.currentPage)
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        HorizontalPager(state = pagerState, userScrollEnabled = userScrollEnabled, modifier = Modifier.fillMaxSize()) { page ->
            val pageArtUrl = if (page == currentIndex) currentArtUrl else queue.getOrNull(page)?.thumbnail ?: currentArtUrl
            val shape = RoundedCornerShape(cornerRadius)
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .ordinarySleeve(LocalPlayerPresentation.current.hideSleeve)
                        .shadow(shadowElevation, shape)
                        .clip(shape)
                        .background(
                            Brush.verticalGradient(
                                listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surfaceContainerHighest),
                            ),
                        ),
                contentAlignment = Alignment.Center,
            ) {
                if (pageArtUrl.isNullOrBlank()) {
                    Icon(
                        painter = painterResource(Res.drawable.natune_spatialflow_ic_music_note),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(96.dp),
                    )
                } else {
                    AsyncImage(
                        url = pageArtUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().playerSeekDoubleTap(),
                    )
                }
            }
        }
    }
}
