/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * V9 "Material Extended" player style: the background, accent, text and button colors all come from
 * the cover's dominant color and animate between songs, with no blur behind the controls. A header
 * with collapse, lyrics and queue, a large rounded cover, a centred title, a squiggly progress line
 * and three tall rounded transport buttons whose play button changes corner radius with playback.
 * Kotlin Multiplatform port for Natune.
 */

package com.metrolist.shared.ui.natune.player.v9

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.natune_player_expand_more
import com.metrolist.shared.generated.resources.natune_player_lyrics
import com.metrolist.shared.generated.resources.natune_player_queue_music
import com.metrolist.shared.generated.resources.natune_player_skip_next
import com.metrolist.shared.generated.resources.natune_player_skip_previous
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.now_playing
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.previous
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.settings.SliderStyle
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.components.sliders.PlaybackProgressSlider
import com.metrolist.shared.ui.natune.kit.LocalPlayerPresentation
import com.metrolist.shared.ui.natune.kit.MarqueeText
import com.metrolist.shared.ui.natune.kit.NatuneCanvasArtwork
import com.metrolist.shared.ui.natune.kit.NatunePlayerScope
import com.metrolist.shared.ui.natune.kit.PlayerControlKind
import com.metrolist.shared.ui.natune.kit.PlayerLoadingCrossfade
import com.metrolist.shared.ui.natune.kit.PlayerPlayPauseIcon
import com.metrolist.shared.ui.natune.kit.hsvToColor
import com.metrolist.shared.ui.natune.kit.makeTimeString
import com.metrolist.shared.ui.natune.kit.ordinarySleeve
import com.metrolist.shared.ui.natune.kit.rememberPlayerControlMotion
import com.metrolist.shared.ui.natune.kit.toHsv
import com.metrolist.shared.ui.player.LocalPlayerPlatform
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private const val V9_COLOR_MS = 800
private const val V9_LIGHT_ICON_LUMINANCE = 0.5f

/** The colors V9 derives from the cover's dominant color. */
private class V9Palette(
    val background: Color,
    val accent: Color,
    val text: Color,
    val onAccent: Color,
)

@Composable
private fun rememberV9Palette(
    dominant: Color,
    dark: Boolean,
): V9Palette {
    val targetBackground =
        remember(dominant, dark) {
            val hsv = dominant.toHsv()
            if (dark) {
                hsv[1] = hsv[1].coerceIn(0.12f, 0.35f)
                hsv[2] = 0.08f
            } else {
                hsv[1] = hsv[1].coerceIn(0.04f, 0.12f)
                hsv[2] = 0.96f
            }
            hsvToColor(hsv)
        }
    val targetText =
        remember(dominant, dark) {
            val hsv = dominant.toHsv()
            if (dark) {
                hsv[1] = hsv[1].coerceAtMost(0.12f)
                hsv[2] = 0.96f
            } else {
                hsv[1] = hsv[1].coerceIn(0.12f, 0.35f)
                hsv[2] = 0.08f
            }
            hsvToColor(hsv)
        }
    val targetOnAccent =
        remember(dominant) {
            val luminance = 0.299f * dominant.red + 0.587f * dominant.green + 0.114f * dominant.blue
            if (luminance > V9_LIGHT_ICON_LUMINANCE) Color.Black else Color.White
        }
    val background by animateColorAsState(targetBackground, tween(V9_COLOR_MS), label = "v9Background")
    val accent by animateColorAsState(dominant, tween(V9_COLOR_MS), label = "v9Accent")
    val text by animateColorAsState(targetText, tween(V9_COLOR_MS), label = "v9Text")
    val onAccent by animateColorAsState(targetOnAccent, tween(V9_COLOR_MS), label = "v9OnAccent")
    return V9Palette(background, accent, text, onAccent)
}

@Composable
fun V9PlayerContent(
    scope: NatunePlayerScope,
    modifier: Modifier = Modifier,
    contentBottomPadding: Dp = 0.dp,
) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val palette = rememberV9Palette(scope.gradientColors.firstOrNull() ?: scope.dominantColor, dark)
    val sharedBackground = LocalPlayerPresentation.current.sharedBackground
    BoxWithConstraints(
        modifier = modifier.fillMaxSize().then(if (sharedBackground) Modifier else Modifier.background(palette.background)),
    ) {
        val landscape = maxWidth > maxHeight
        Box(modifier = Modifier.fillMaxSize().padding(bottom = contentBottomPadding + v9DockHeight(scope))) {
            if (landscape) V9Landscape(scope, palette) else V9Portrait(scope, palette)
        }
        V9Dock(
            scope = scope,
            contentColor = palette.text,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = contentBottomPadding),
        )
    }
}

@Composable
private fun V9Portrait(
    scope: NatunePlayerScope,
    palette: V9Palette,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val horizontalPadding = if (maxWidth < 380.dp) 16.dp else 20.dp
        val compactHeight = maxHeight < 760.dp
        val veryCompactHeight = maxHeight < 700.dp
        val artworkMinSize =
            when {
                veryCompactHeight -> 200.dp
                compactHeight -> 216.dp
                else -> 236.dp
            }
        val artworkHeightLimit =
            maxHeight *
                when {
                    veryCompactHeight -> 0.32f
                    compactHeight -> 0.35f
                    else -> 0.40f
                }
        val artworkSize = (maxWidth - horizontalPadding * 2).coerceAtMost(artworkHeightLimit).coerceAtLeast(artworkMinSize)
        val headerGap =
            when {
                veryCompactHeight -> 14.dp
                compactHeight -> 18.dp
                else -> 26.dp
            }
        val metadataGap =
            when {
                veryCompactHeight -> 16.dp
                compactHeight -> 20.dp
                else -> 26.dp
            }
        val controlsGap =
            when {
                veryCompactHeight -> 12.dp
                compactHeight -> 16.dp
                else -> 22.dp
            }
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = horizontalPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(if (compactHeight) 8.dp else 14.dp))
            V9Header(scope, palette)
            Spacer(Modifier.height(headerGap))
            V9Artwork(scope, artworkSize, palette.accent.copy(alpha = 0.12f))
            Spacer(Modifier.height(metadataGap))
            V9Metadata(scope, palette.text)
            Spacer(Modifier.height(controlsGap))
            V9PlaybackProgress(scope, palette)
            Spacer(Modifier.height(if (compactHeight) 24.dp else 32.dp))
            V9TransportControls(scope, palette)
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun V9Landscape(
    scope: NatunePlayerScope,
    palette: V9Palette,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val artworkSize = (maxHeight * 0.74f).coerceAtMost(maxWidth * 0.4f).coerceAtLeast(236.dp)
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(26.dp),
        ) {
            V9Artwork(scope, artworkSize, palette.accent.copy(alpha = 0.12f))
            Column(modifier = Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                V9Header(scope, palette)
                Spacer(Modifier.height(22.dp))
                V9Metadata(scope, palette.text)
                Spacer(Modifier.height(20.dp))
                V9PlaybackProgress(scope, palette)
                Spacer(Modifier.height(24.dp))
                V9TransportControls(scope, palette)
            }
        }
    }
}

@Composable
private fun V9Header(
    scope: NatunePlayerScope,
    palette: V9Palette,
) {
    val container = palette.accent.copy(alpha = 0.16f)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        V9HeaderButton(Res.drawable.natune_player_expand_more, null, container, palette.text, CircleShape, scope.actions.collapse)
        Text(
            text = stringResource(Res.string.now_playing),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = palette.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).basicMarquee(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            V9HeaderButton(
                Res.drawable.natune_player_lyrics,
                stringResource(Res.string.lyrics),
                container,
                palette.text,
                RoundedCornerShape(22.dp),
                scope.actions.toggleLyrics,
            )
            V9HeaderButton(
                Res.drawable.natune_player_queue_music,
                stringResource(Res.string.queue),
                container,
                palette.text,
                RoundedCornerShape(22.dp),
                scope.actions.openQueue,
            )
        }
    }
}

@Composable
private fun V9HeaderButton(
    icon: DrawableResource,
    contentDescription: String?,
    container: Color,
    iconColor: Color,
    shape: Shape,
    onClick: () -> Unit,
) {
    Surface(onClick = onClick, shape = shape, color = container, modifier = Modifier.size(56.dp)) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), contentDescription, Modifier.size(26.dp), tint = iconColor)
        }
    }
}

@Composable
private fun V9Artwork(
    scope: NatunePlayerScope,
    size: Dp,
    placeholder: Color,
) {
    val showVideo = scope.uiState.isVideoModeActive
    val presentation = LocalPlayerPresentation.current
    Box(
        modifier =
            Modifier
                .aspectRatio(1f)
                .size(size)
                .ordinarySleeve(!showVideo && presentation.hideSleeve)
                .clip(RoundedCornerShape(presentation.radius(30.dp)))
                .background(if (showVideo) Color.Black else placeholder),
    ) {
        if (showVideo) {
            LocalPlayerPlatform.current.MusicVideoSurface(
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 0.dp,
                fillContainer = true,
                showControls = false,
                useSurfaceView = false,
                onFullscreenClick = null,
                onPiPClick = null,
            )
        } else {
            AsyncImage(
                url = scope.artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            NatuneCanvasArtwork(song = scope.song, isPlaying = scope.isPlaying, visible = true, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun V9Metadata(
    scope: NatunePlayerScope,
    textColor: Color,
) {
    val actions = scope.actions
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        MarqueeText(
            text = scope.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = textColor,
            textAlign = TextAlign.Center,
            modifier =
                Modifier.fillMaxWidth().clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
                    scope.song.albumId?.let {
                        actions.collapse()
                        actions.navigateToAlbum(it)
                    }
                },
        )
        MarqueeText(
            text = scope.artistNames,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            color = textColor.copy(alpha = 0.72f),
            textAlign = TextAlign.Center,
            modifier =
                Modifier.fillMaxWidth().clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
                    scope.song.artists.firstOrNull()?.id?.let {
                        actions.collapse()
                        actions.navigateToArtist(it)
                    }
                },
        )
    }
}

@Composable
private fun V9PlaybackProgress(
    scope: NatunePlayerScope,
    palette: V9Palette,
) {
    val duration = scope.durationMs.coerceAtLeast(0L)
    val position = scope.sliderPosition ?: scope.positionProvider()
    val fraction = if (duration > 0L) (position.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f
    Column(modifier = Modifier.fillMaxWidth()) {
        PlaybackProgressSlider(
            value = fraction,
            onValueChange = { scope.actions.seek((it * duration).toLong()) },
            onValueChangeFinished = scope.actions.seekFinished,
            isPlaying = scope.isPlaying,
            enabled = duration > 0L,
            style = SliderStyle.SQUIGGLY,
            colors =
                SliderDefaults.colors(
                    thumbColor = palette.accent,
                    activeTrackColor = palette.accent,
                    activeTickColor = palette.accent,
                    inactiveTrackColor = palette.accent.copy(alpha = 0.24f),
                ),
            modifier = Modifier.fillMaxWidth().height(36.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                makeTimeString(position),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = palette.text.copy(alpha = 0.78f),
                maxLines = 1,
            )
            Text(
                if (duration >
                    0L
                ) {
                    makeTimeString(duration)
                } else {
                    ""
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = palette.text.copy(alpha = 0.78f),
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun V9TransportControls(
    scope: NatunePlayerScope,
    palette: V9Palette,
) {
    val haptic = LocalHapticFeedback.current
    val actions = scope.actions
    val playPauseCorner by animateDpAsState(
        targetValue = if (scope.isPlaying) 34.dp else 52.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "v9PlayPauseCorner",
    )
    val playPauseMotion = rememberPlayerControlMotion(PlayerControlKind.PlayPause, scope.isPlaying)
    val previousMotion = rememberPlayerControlMotion(PlayerControlKind.Previous)
    val nextMotion = rememberPlayerControlMotion(PlayerControlKind.Next)
    val container = palette.accent.copy(alpha = 0.14f)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        V9TransportButton(
            icon = Res.drawable.natune_player_skip_previous,
            contentDescription = stringResource(Res.string.previous),
            enabled = scope.canSkipPrevious,
            container = container,
            iconColor = palette.text,
            iconModifier = previousMotion.modifier,
            modifier = Modifier.weight(1f),
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                previousMotion.tap()
                actions.skipToPrevious()
            },
        )
        Surface(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                actions.togglePlayPause()
            },
            shape = RoundedCornerShape(playPauseCorner),
            color = palette.accent,
            modifier = Modifier.weight(1f).height(110.dp),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                PlayerLoadingCrossfade(
                    scope.isLoading,
                    { CircularWavyProgressIndicator(modifier = Modifier.size(46.dp), color = palette.onAccent) },
                ) {
                    PlayerPlayPauseIcon(
                        ended = false,
                        playing = scope.isPlaying,
                        motion = playPauseMotion,
                        iconSize = 42.dp,
                        tint = palette.onAccent,
                        contentDescription = stringResource(if (scope.isPlaying) Res.string.pause else Res.string.play),
                    )
                }
            }
        }
        V9TransportButton(
            icon = Res.drawable.natune_player_skip_next,
            contentDescription = stringResource(Res.string.next),
            enabled = scope.canSkipNext,
            container = container,
            iconColor = palette.text,
            iconModifier = nextMotion.modifier,
            modifier = Modifier.weight(1f),
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                nextMotion.tap()
                actions.skipToNext()
            },
        )
    }
}

@Composable
private fun V9TransportButton(
    icon: DrawableResource,
    contentDescription: String,
    enabled: Boolean,
    container: Color,
    iconColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(56.dp),
        color = container,
        modifier = modifier.height(110.dp),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(icon),
                contentDescription = contentDescription,
                tint = iconColor.copy(alpha = if (enabled) 0.88f else 0.36f),
                modifier = Modifier.size(34.dp).then(iconModifier),
            )
        }
    }
}
