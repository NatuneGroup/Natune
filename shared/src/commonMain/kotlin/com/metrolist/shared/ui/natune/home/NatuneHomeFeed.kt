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

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalCenteredHeroCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.natune_solar_pause_linear
import com.metrolist.shared.generated.resources.natune_solar_play_linear
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.widget_pause
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.settings.displayName
import com.metrolist.shared.ui.components.DesktopHorizontalScrollControls
import com.metrolist.shared.ui.components.currentSongArtworkShape
import com.metrolist.shared.ui.components.focusOutline
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.utils.carouselScroll
import com.metrolist.shared.utils.highResolutionArtworkUrl
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun NatuneQuickPicksHero(
    songs: List<SongItem>,
    activeSongId: String?,
    isPlaying: Boolean,
    isItemEnabled: (SongItem) -> Boolean,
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
        DesktopHorizontalScrollControls(state) {
            HorizontalCenteredHeroCarousel(
                state = state,
                preferredItemWidth = heroMaxWidth,
                itemSpacing = 10.dp,
                contentPadding = PaddingValues(horizontal = 16.dp),
                modifier = Modifier.fillMaxWidth().height(heroHeight).carouselScroll(state),
            ) { index ->
                val song = songs.getOrNull(index) ?: return@HorizontalCenteredHeroCarousel
                val isActive = song.id == activeSongId
                val playing = isActive && isPlaying
                val enabled = isItemEnabled(song)
                val playLabel = stringResource(if (playing) Res.string.widget_pause else Res.string.play)
                val shape = MaterialTheme.shapes.extraLarge
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .maskClip(shape)
                            .focusOutline(shape)
                            .combinedClickable(
                                enabled = enabled,
                                onClickLabel = playLabel,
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
                                        0.42f to Color.Black.copy(alpha = 0.12f),
                                        0.66f to Color.Black.copy(alpha = 0.68f),
                                        1f to Color.Black.copy(alpha = 0.88f),
                                    ),
                                ),
                    )
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier =
                            Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 16.dp, bottom = 16.dp)
                                .graphicsLayer {
                                    val info = carouselItemDrawInfo
                                    if (info.maxSize > 0f) {
                                        alpha = ((info.size / info.maxSize - 0.6f) / 0.4f).coerceIn(0f, 1f)
                                    }
                                },
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f).padding(bottom = 4.dp),
                        ) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.headlineSmallEmphasized,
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
                        val buttonShape = if (playing) currentSongArtworkShape() else CircleShape
                        val colors = MaterialTheme.colorScheme
                        FilledIconButton(
                            onClick = { onClick(song) },
                            enabled = enabled,
                            shape = buttonShape,
                            colors =
                                IconButtonDefaults.filledIconButtonColors(
                                    containerColor = if (isActive) colors.tertiaryContainer else colors.primary,
                                    contentColor = if (isActive) colors.onTertiaryContainer else colors.onPrimary,
                                ),
                            modifier = Modifier.size(64.dp).focusOutline(buttonShape),
                        ) {
                            Icon(
                                painter =
                                    painterResource(
                                        if (playing) Res.drawable.natune_solar_pause_linear else Res.drawable.natune_solar_play_linear,
                                    ),
                                contentDescription = playLabel,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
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
