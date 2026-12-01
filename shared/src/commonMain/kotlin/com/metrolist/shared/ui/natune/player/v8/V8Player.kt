/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * V8 player style: a darkened blurred backdrop, a centred "Now playing" header over the queue or
 * album name, the cover as a rounded square (or its canvas or video), the title and artists with a
 * like button, a flat progress line, flat transport and a flat volume line. Portrait and landscape.
 * Kotlin Multiplatform port for Natune.
 */

package com.metrolist.shared.ui.natune.player.v8

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_like
import com.metrolist.shared.generated.resources.maximum_volume
import com.metrolist.shared.generated.resources.minimum_volume
import com.metrolist.shared.generated.resources.natune_player_favorite
import com.metrolist.shared.generated.resources.natune_player_favorite_border
import com.metrolist.shared.generated.resources.natune_player_skip_next
import com.metrolist.shared.generated.resources.natune_player_skip_previous
import com.metrolist.shared.generated.resources.natune_player_volume_off
import com.metrolist.shared.generated.resources.natune_player_volume_up
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.now_playing
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.previous
import com.metrolist.shared.ui.components.BlurredArtworkBackground
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.natune.kit.CodecBadge
import com.metrolist.shared.ui.natune.kit.LocalPlayerPresentation
import com.metrolist.shared.ui.natune.kit.MarqueeText
import com.metrolist.shared.ui.natune.kit.NatuneCanvasArtwork
import com.metrolist.shared.ui.natune.kit.NatunePlayerScope
import com.metrolist.shared.ui.natune.kit.PlayerControlKind
import com.metrolist.shared.ui.natune.kit.PlayerLoadingCrossfade
import com.metrolist.shared.ui.natune.kit.PlayerPlayPauseIcon
import com.metrolist.shared.ui.natune.kit.makeTimeString
import com.metrolist.shared.ui.natune.kit.ordinarySleeve
import com.metrolist.shared.ui.natune.kit.playerControlMotion
import com.metrolist.shared.ui.natune.kit.rememberPlayerControlMotion
import com.metrolist.shared.ui.natune.player.applemusic.AppleMusicFlatSlider
import com.metrolist.shared.ui.player.LocalPlayerPlatform
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val V8Foreground = Color.White
private val V8SecondaryForeground = Color.White.copy(alpha = 0.72f)
private val V8BackdropBlur = 44.dp

@Composable
fun V8PlayerContent(
    scope: NatunePlayerScope,
    modifier: Modifier = Modifier,
    contentBottomPadding: Dp = 0.dp,
) {
    val sharedBackground = LocalPlayerPresentation.current.sharedBackground
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        if (!sharedBackground) V8Backdrop(scope.artworkUrl)
        val subtitle = scope.uiState.queueTitle ?: scope.song.album.orEmpty()
        val landscape = maxWidth > maxHeight
        Box(modifier = Modifier.fillMaxSize().padding(bottom = contentBottomPadding)) {
            if (landscape) V8Landscape(scope, subtitle) else V8Portrait(scope, subtitle)
        }
    }
}

@Composable
private fun V8Backdrop(artworkUrl: String?) {
    val blurPx = with(LocalDensity.current) { V8BackdropBlur.toPx() }
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        BlurredArtworkBackground(
            url = artworkUrl,
            blurRadiusPx = blurPx,
            modifier =
                Modifier.fillMaxSize().graphicsLayer {
                    scaleX = 1.16f
                    scaleY = 1.16f
                    alpha = 0.66f
                },
        )
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.52f)))
    }
}

@Composable
private fun V8Portrait(
    scope: NatunePlayerScope,
    subtitle: String,
) {
    val showVolume = LocalPlayerPresentation.current.showVolume
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val contentPadding = if (maxWidth < 380.dp) 22.dp else 24.dp
        val compactHeight = maxHeight < 760.dp
        val veryCompactHeight = maxHeight < 680.dp
        val headerTop = if (compactHeight) 6.dp else 14.dp
        val headerToArtwork =
            when {
                veryCompactHeight -> 10.dp
                compactHeight -> 14.dp
                else -> 28.dp
            }
        val artworkToMetadata =
            when {
                veryCompactHeight -> 12.dp
                compactHeight -> 16.dp
                else -> 28.dp
            }
        val controlsGap = if (compactHeight) 10.dp else 18.dp
        val progressToTransportGap = if (compactHeight) 8.dp else 18.dp
        val transportToVolumeGap = if (compactHeight) 8.dp else 18.dp
        val bottomGap = if (compactHeight) 8.dp else 16.dp
        val volumeControlsHeight = if (showVolume) transportToVolumeGap + 30.dp else 0.dp
        val reservedControlsHeight =
            headerTop + 56.dp + headerToArtwork + artworkToMetadata + 58.dp + controlsGap + 62.dp + progressToTransportGap + 72.dp +
                volumeControlsHeight +
                bottomGap
        val artworkSize =
            (maxWidth - contentPadding * 2)
                .coerceAtMost(if (compactHeight) 360.dp else 420.dp)
                .coerceAtMost(maxHeight - reservedControlsHeight)
                .coerceAtLeast(96.dp)
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = contentPadding), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(headerTop))
            V8Header(subtitle)
            Spacer(Modifier.height(headerToArtwork))
            Spacer(Modifier.weight(1f))
            V8Artwork(scope, artworkSize)
            Spacer(Modifier.height(artworkToMetadata))
            V8MetadataActions(scope)
            Spacer(Modifier.height(controlsGap))
            V8PlaybackProgress(scope)
            Spacer(Modifier.height(progressToTransportGap))
            V8TransportControls(scope)
            if (showVolume) {
                Spacer(Modifier.height(transportToVolumeGap))
                V8VolumeControls(scope)
            }
            Spacer(Modifier.height(bottomGap))
        }
    }
}

@Composable
private fun V8Landscape(
    scope: NatunePlayerScope,
    subtitle: String,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val horizontalPadding = 36.dp
        val contentGap = 36.dp
        val artworkSize = (maxHeight - 48.dp).coerceAtMost((maxWidth - horizontalPadding * 2 - contentGap) * 0.44f).coerceAtLeast(0.dp)
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = horizontalPadding, vertical = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(contentGap),
        ) {
            V8Artwork(scope, artworkSize)
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 320.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                V8Header(subtitle)
                Spacer(Modifier.height(22.dp))
                V8MetadataActions(scope)
                Spacer(Modifier.height(18.dp))
                V8PlaybackProgress(scope)
                Spacer(Modifier.height(18.dp))
                V8TransportControls(scope)
                if (LocalPlayerPresentation.current.showVolume) {
                    Spacer(Modifier.height(18.dp))
                    V8VolumeControls(scope)
                }
            }
        }
    }
}

@Composable
private fun V8Header(subtitle: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(Res.string.now_playing),
            style = MaterialTheme.typography.titleLarge,
            color = V8Foreground,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
        MarqueeText(
            text = subtitle,
            style = MaterialTheme.typography.titleMedium,
            color = V8SecondaryForeground,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun V8Artwork(
    scope: NatunePlayerScope,
    size: Dp,
) {
    val showVideo = scope.uiState.isVideoModeActive
    val presentation = LocalPlayerPresentation.current
    Box(
        modifier =
            Modifier
                .aspectRatio(1f)
                .size(size)
                .ordinarySleeve(!showVideo && presentation.hideSleeve)
                .let {
                    it.then(
                        Modifier.background(
                            if (showVideo) Color.Black else Color.White.copy(alpha = 0.08f),
                            RoundedCornerShape(presentation.radius(8.dp)),
                        ),
                    )
                }.graphicsLayer {
                    clip = true
                    shape = RoundedCornerShape(presentation.radius(8.dp))
                },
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
private fun V8MetadataActions(scope: NatunePlayerScope) {
    val actions = scope.actions
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
            MarqueeText(
                text = scope.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = V8Foreground,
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
                style = MaterialTheme.typography.titleMedium,
                color = V8Foreground,
                modifier =
                    Modifier.fillMaxWidth().clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {
                        scope.song.artists.firstOrNull()?.id?.let {
                            actions.collapse()
                            actions.navigateToArtist(it)
                        }
                    },
            )
        }
        V8ActionButton(
            icon = if (scope.isLiked) Res.drawable.natune_player_favorite else Res.drawable.natune_player_favorite_border,
            contentDescription = stringResource(Res.string.action_like),
            onClick = actions.toggleLike,
            iconModifier = Modifier.playerControlMotion(PlayerControlKind.Like, scope.isLiked),
        )
    }
}

@Composable
private fun V8ActionButton(
    icon: DrawableResource,
    contentDescription: String,
    onClick: () -> Unit,
    iconModifier: Modifier = Modifier,
) {
    Surface(onClick = onClick, shape = CircleShape, color = V8Foreground.copy(alpha = 0.16f), modifier = Modifier.size(48.dp)) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), contentDescription, Modifier.size(26.dp).then(iconModifier), tint = V8Foreground)
        }
    }
}

@Composable
private fun V8PlaybackProgress(scope: NatunePlayerScope) {
    val duration = scope.durationMs.coerceAtLeast(0L)
    val position = scope.sliderPosition ?: scope.positionProvider()
    val fraction = if (duration > 0L) (position.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f
    Column(modifier = Modifier.fillMaxWidth()) {
        AppleMusicFlatSlider(
            fraction = fraction,
            onFractionChange = { scope.actions.seek((it * duration).toLong()) },
            onFractionChangeFinished = scope.actions.seekFinished,
            enabled = duration > 0L,
            idleTrackHeight = 9.dp,
            pressedTrackHeight = 9.dp,
            trackColor = V8Foreground.copy(alpha = 0.32f),
            fillColor = V8Foreground.copy(alpha = 0.88f),
            modifier = Modifier.fillMaxWidth().height(30.dp),
        )
        Box(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Text(
                text = makeTimeString(position),
                style = MaterialTheme.typography.labelMedium,
                color = V8Foreground,
                maxLines = 1,
                modifier = Modifier.align(Alignment.CenterStart),
            )
            if (scope.quality != null && LocalPlayerPresentation.current.showCodec) {
                CodecBadge(
                    quality = scope.quality,
                    contentColor = V8Foreground,
                    onClick = scope.actions.showSongDetails,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            Text(
                text = if (duration > 0L) makeTimeString(duration) else "",
                style = MaterialTheme.typography.labelMedium,
                color = V8Foreground,
                maxLines = 1,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun V8TransportControls(scope: NatunePlayerScope) {
    val haptic = LocalHapticFeedback.current
    val actions = scope.actions
    val playPauseMotion = rememberPlayerControlMotion(PlayerControlKind.PlayPause, scope.isPlaying)
    val previousMotion = rememberPlayerControlMotion(PlayerControlKind.Previous)
    val nextMotion = rememberPlayerControlMotion(PlayerControlKind.Next)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        V8TransportButton(
            icon = Res.drawable.natune_player_skip_previous,
            contentDescription = stringResource(Res.string.previous),
            enabled = scope.canSkipPrevious,
            iconModifier = previousMotion.modifier,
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
            shape = CircleShape,
            color = Color.Transparent,
            modifier = Modifier.size(72.dp),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                PlayerLoadingCrossfade(
                    scope.isLoading,
                    { CircularWavyProgressIndicator(modifier = Modifier.size(44.dp), color = V8Foreground) },
                ) {
                    PlayerPlayPauseIcon(
                        ended = false,
                        playing = scope.isPlaying,
                        motion = playPauseMotion,
                        iconSize = 52.dp,
                        tint = V8Foreground,
                        contentDescription = stringResource(if (scope.isPlaying) Res.string.pause else Res.string.play),
                    )
                }
            }
        }
        V8TransportButton(
            icon = Res.drawable.natune_player_skip_next,
            contentDescription = stringResource(Res.string.next),
            enabled = scope.canSkipNext,
            iconModifier = nextMotion.modifier,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                nextMotion.tap()
                actions.skipToNext()
            },
        )
    }
}

@Composable
private fun V8TransportButton(
    icon: DrawableResource,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    iconModifier: Modifier = Modifier,
) {
    Surface(onClick = onClick, enabled = enabled, shape = CircleShape, color = Color.Transparent, modifier = Modifier.size(64.dp)) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(icon),
                contentDescription = contentDescription,
                tint = V8Foreground.copy(alpha = if (enabled) 1f else 0.4f),
                modifier = Modifier.size(44.dp).then(iconModifier),
            )
        }
    }
}

@Composable
private fun V8VolumeControls(scope: NatunePlayerScope) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painterResource(Res.drawable.natune_player_volume_off),
            stringResource(Res.string.minimum_volume),
            Modifier.size(22.dp),
            tint = V8SecondaryForeground,
        )
        AppleMusicFlatSlider(
            fraction = scope.volume.coerceIn(0f, 1f),
            onFractionChange = { scope.onVolumeChange(it.coerceIn(0f, 1f)) },
            idleTrackHeight = 8.dp,
            pressedTrackHeight = 8.dp,
            trackColor = V8Foreground.copy(alpha = 0.24f),
            fillColor = V8Foreground.copy(alpha = 0.86f),
            modifier = Modifier.weight(1f).padding(horizontal = 18.dp).height(30.dp),
        )
        Icon(
            painterResource(Res.drawable.natune_player_volume_up),
            stringResource(Res.string.maximum_volume),
            Modifier.size(24.dp),
            tint = V8SecondaryForeground,
        )
    }
}
