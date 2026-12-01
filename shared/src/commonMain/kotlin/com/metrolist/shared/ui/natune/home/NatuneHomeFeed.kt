/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * The Natune Home style: Metrolist's home with ArchiveTune's quick picks hero carousel on top, a
 * large centred card the reader swipes through to change songs. Kotlin Multiplatform port for
 * Natune.
 */

@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.shared.ui.natune.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalCenteredHeroCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.natune_volume_up
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.settings.displayName
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.utils.carouselScroll
import com.metrolist.shared.utils.highResolutionArtworkUrl
import org.jetbrains.compose.resources.painterResource

@Composable
fun NatuneQuickPicksHero(
    songs: List<SongItem>,
    activeSongId: String?,
    isPlaying: Boolean,
    onClick: (SongItem) -> Unit,
    onLongClick: ((SongItem) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    if (songs.isEmpty()) return
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val heroHeight =
            when {
                maxWidth >= 840.dp -> 380.dp
                maxWidth >= 600.dp -> 356.dp
                else -> 332.dp
            }
        val heroMaxWidth = (maxWidth - 48.dp).coerceAtLeast(232.dp).coerceAtMost(440.dp)
        val state = rememberCarouselState { songs.size }
        HorizontalCenteredHeroCarousel(
            state = state,
            preferredItemWidth = heroMaxWidth,
            itemSpacing = 10.dp,
            contentPadding = PaddingValues(horizontal = 16.dp),
            modifier = Modifier.fillMaxWidth().height(heroHeight).carouselScroll(state),
        ) { index ->
            val song = songs.getOrNull(index) ?: return@HorizontalCenteredHeroCarousel
            val isActive = song.id == activeSongId
            val shape = MaterialTheme.shapes.extraLarge
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .maskClip(shape)
                        .maskBorder(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)), shape)
                        .combinedClickable(
                            onClick = { onClick(song) },
                            onLongClick = onLongClick?.let { callback -> { callback(song) } },
                        ),
            ) {
                AsyncImage(
                    url = song.thumbnail?.let(::highResolutionArtworkUrl),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    0.48f to Color.Black.copy(alpha = 0.08f),
                                    1f to Color.Black.copy(alpha = 0.84f),
                                ),
                            ),
                )
                if (isActive && isPlaying) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = CircleShape,
                        tonalElevation = 2.dp,
                        modifier = Modifier.align(Alignment.TopEnd).padding(14.dp).size(36.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(painterResource(Res.drawable.natune_volume_up), contentDescription = null, modifier = Modifier.size(19.dp))
                        }
                    }
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.align(Alignment.BottomStart).padding(20.dp),
                ) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = song.artists.joinToString { it.displayName },
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun NatuneSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    )
}
