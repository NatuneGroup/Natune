/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * Immersive player style: the artwork (or canvas) fills the top of the screen and dissolves into a
 * blurred copy of itself behind a title row, a thin progress line, transport and volume. Portrait
 * stacks the controls under the stage; landscape puts the stage on the left and the controls on the
 * right. Kotlin Multiplatform port for Natune.
 */

package com.metrolist.shared.ui.natune.player.immersive

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_like
import com.metrolist.shared.generated.resources.action_remove_like
import com.metrolist.shared.generated.resources.more_label
import com.metrolist.shared.generated.resources.music_player
import com.metrolist.shared.generated.resources.natune_favorite
import com.metrolist.shared.generated.resources.natune_favorite_border
import com.metrolist.shared.generated.resources.natune_more_horiz
import com.metrolist.shared.generated.resources.natune_pause
import com.metrolist.shared.generated.resources.natune_play
import com.metrolist.shared.generated.resources.natune_skip_next
import com.metrolist.shared.generated.resources.natune_skip_previous
import com.metrolist.shared.generated.resources.natune_volume_off
import com.metrolist.shared.generated.resources.natune_volume_up
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.now_playing
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.playing_from
import com.metrolist.shared.generated.resources.remaining_time
import com.metrolist.shared.generated.resources.volume
import com.metrolist.shared.generated.resources.widget_pause
import com.metrolist.shared.generated.resources.widget_previous
import com.metrolist.shared.ui.components.BlurredArtworkBackground
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.natune.kit.CodecBadge
import com.metrolist.shared.ui.natune.kit.LocalPlayerPresentation
import com.metrolist.shared.ui.natune.kit.MarqueeText
import com.metrolist.shared.ui.natune.kit.NatuneCanvasArtwork
import com.metrolist.shared.ui.natune.kit.NatunePlayerScope
import com.metrolist.shared.ui.natune.kit.PlayerControlKind
import com.metrolist.shared.ui.natune.kit.PlayerLoadingCrossfade
import com.metrolist.shared.ui.natune.kit.PlayerTransportIcon
import com.metrolist.shared.ui.natune.kit.makeTimeString
import com.metrolist.shared.ui.natune.kit.playerSeekDoubleTap
import com.metrolist.shared.ui.natune.kit.rememberPlayerControlMotion
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val ImmersiveContentColor = Color.White
private val ImmersiveSecondaryContentColor = Color.White.copy(alpha = 0.7f)
private val ImmersiveBackdropBlur = 48.dp
private const val IMMERSIVE_SLIDER_RESOLUTION = 1000L

@Composable
fun ImmersivePlayerContent(
    scope: NatunePlayerScope,
    modifier: Modifier = Modifier,
    contentBottomPadding: Dp = 0.dp,
) {
    var showArtistDialog by remember { mutableStateOf(false) }
    val artists =
        remember(scope.song.artists) {
            scope.song.artists
                .filter { !it.id.isNullOrBlank() }
                .distinctBy { it.id }
        }
    if (showArtistDialog) {
        AlertDialog(
            onDismissRequest = { showArtistDialog = false },
            confirmButton = {},
            text = {
                Column {
                    artists.forEach { artist ->
                        Text(
                            text = artist.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showArtistDialog = false
                                        artist.id?.let {
                                            scope.actions.collapse()
                                            scope.actions.navigateToArtist(it)
                                        }
                                    }.padding(vertical = 12.dp),
                        )
                    }
                }
            },
        )
    }
    val openArtists: () -> Unit = {
        when (artists.size) {
            0 -> {
                Unit
            }

            1 -> {
                artists.first().id?.let {
                    scope.actions.collapse()
                    scope.actions.navigateToArtist(it)
                }
            }

            else -> {
                showArtistDialog = true
            }
        }
    }
    val sharedBackground = LocalPlayerPresentation.current.sharedBackground
    BoxWithConstraints(modifier = if (sharedBackground) modifier else modifier.background(Color.Black)) {
        if (maxWidth > maxHeight) {
            ImmersiveLandscape(scope, contentBottomPadding, openArtists)
        } else {
            ImmersivePortrait(scope, contentBottomPadding, openArtists)
        }
    }
}

@Composable
private fun ImmersivePortrait(
    scope: NatunePlayerScope,
    contentBottomPadding: Dp,
    openArtists: () -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val contentStartFraction =
            when {
                maxHeight < 700.dp -> 0.40f
                maxHeight < 900.dp -> 0.44f
                else -> 0.46f
            }
        val contentStart = maxHeight * contentStartFraction + 16.dp
        ImmersiveBackdrop(scope = scope, artWidth = maxWidth, artHeight = maxHeight * 0.64f)
        SourceLabel(
            sourceTitle = scope.uiState.queueTitle.orEmpty(),
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 26.dp, start = 24.dp, end = 24.dp),
        )
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(top = contentStart - 18.dp, start = 28.dp, end = 28.dp, bottom = contentBottomPadding + 10.dp),
        ) {
            Spacer(modifier = Modifier.height(52.dp))
            MetadataRow(scope, openArtists)
            Spacer(modifier = Modifier.height(20.dp))
            ProgressSection(scope)
            Spacer(modifier = Modifier.weight(1f))
            TransportControls(scope)
            Spacer(modifier = Modifier.weight(1f))
            if (LocalPlayerPresentation.current.showVolume) VolumeControls(scope)
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun ImmersiveLandscape(
    scope: NatunePlayerScope,
    contentBottomPadding: Dp,
    openArtists: () -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        ImmersiveBackdrop(scope = scope, artWidth = maxWidth * 0.48f, artHeight = maxHeight)
        SourceLabel(
            sourceTitle = scope.uiState.queueTitle.orEmpty(),
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Start))
                    .padding(start = 24.dp)
                    .statusBarsPadding()
                    .padding(top = 18.dp),
        )
        Column(
            modifier =
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.52f)
                    .align(Alignment.CenterEnd)
                    .windowInsetsPadding(
                        WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.End + WindowInsetsSides.Top),
                    ).padding(start = 30.dp, top = 18.dp, end = 30.dp, bottom = contentBottomPadding + 18.dp),
        ) {
            Spacer(modifier = Modifier.height(22.dp))
            MetadataRow(scope, openArtists)
            Spacer(modifier = Modifier.weight(1f))
            ProgressSection(scope)
            Spacer(modifier = Modifier.height(18.dp))
            TransportControls(scope)
            if (LocalPlayerPresentation.current.showVolume) {
                Spacer(modifier = Modifier.height(20.dp))
                VolumeControls(scope)
            }
        }
    }
}

/** The stage: the artwork or canvas at the top, dissolving into a blurred copy of itself that fills the screen. */
@Composable
private fun ImmersiveBackdrop(
    scope: NatunePlayerScope,
    artWidth: Dp,
    artHeight: Dp,
) {
    val blurPx = with(LocalDensity.current) { ImmersiveBackdropBlur.toPx() }
    val lowerScrim =
        remember {
            Brush.verticalGradient(
                0f to Color.Transparent,
                0.38f to Color.Black.copy(alpha = 0.03f),
                0.68f to Color.Black.copy(alpha = 0.14f),
                1f to Color.Black.copy(alpha = 0.40f),
            )
        }
    val stageScrim = remember { Brush.verticalGradient(0.58f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.12f)) }
    val stageFadeMask =
        remember {
            Brush.verticalGradient(
                0f to Color.Black,
                0.44f to Color.Black,
                0.58f to Color.Black.copy(alpha = 0.96f),
                0.70f to Color.Black.copy(alpha = 0.70f),
                0.82f to Color.Black.copy(alpha = 0.28f),
                1f to Color.Transparent,
            )
        }
    Box(modifier = Modifier.fillMaxSize()) {
        if (!LocalPlayerPresentation.current.sharedBackground) {
            BlurredArtworkBackground(url = scope.artworkUrl, blurRadiusPx = blurPx, modifier = Modifier.fillMaxSize())
        }
        Box(modifier = Modifier.fillMaxSize().background(lowerScrim))
        Box(
            modifier =
                Modifier
                    .size(width = artWidth, height = artHeight)
                    .align(Alignment.TopStart)
                    .playerSeekDoubleTap()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(brush = stageFadeMask, blendMode = BlendMode.DstIn)
                    },
        ) {
            AsyncImage(
                url = scope.artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            NatuneCanvasArtwork(
                song = scope.song,
                isPlaying = scope.isPlaying,
                visible = true,
                preferTall = true,
                modifier = Modifier.fillMaxSize(),
            )
            Box(modifier = Modifier.fillMaxSize().background(stageScrim))
        }
    }
}

@Composable
private fun SourceLabel(
    sourceTitle: String,
    modifier: Modifier = Modifier,
) {
    val resolved = sourceTitle.ifBlank { stringResource(Res.string.now_playing) }
    Text(
        text = stringResource(Res.string.playing_from, resolved),
        color = ImmersiveContentColor,
        fontSize = 16.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
private fun MetadataRow(
    scope: NatunePlayerScope,
    onOpenArtists: () -> Unit,
) {
    val albumId = scope.song.albumId
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            MarqueeText(
                text = scope.title,
                color = ImmersiveContentColor,
                fontSize = 27.sp,
                style = LocalTextStyle.current.copy(lineHeight = 31.sp),
                fontWeight = FontWeight.Bold,
                modifier =
                    Modifier.fillMaxWidth().clickable(enabled = albumId != null) {
                        albumId?.let {
                            scope.actions.collapse()
                            scope.actions.navigateToAlbum(it)
                        }
                    },
            )
            val artistText = remember(scope.song.artists) { scope.song.artists.joinToString(separator = " • ") { it.name } }
            MarqueeText(
                text = artistText,
                color = ImmersiveSecondaryContentColor,
                fontSize = 19.sp,
                modifier =
                    Modifier.fillMaxWidth().clickable(
                        enabled = scope.song.artists.any { !it.id.isNullOrBlank() },
                        onClick = onOpenArtists,
                    ),
            )
        }
        IconButton(onClick = scope.actions.toggleLike) {
            Icon(
                painter = painterResource(if (scope.isLiked) Res.drawable.natune_favorite else Res.drawable.natune_favorite_border),
                contentDescription = stringResource(if (scope.isLiked) Res.string.action_remove_like else Res.string.action_like),
                tint = ImmersiveContentColor,
                modifier = Modifier.size(28.dp),
            )
        }
        IconButton(onClick = scope.actions.showMenu) {
            Icon(
                painter = painterResource(Res.drawable.natune_more_horiz),
                contentDescription = stringResource(Res.string.more_label),
                tint = ImmersiveContentColor,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

@Composable
private fun ProgressSection(scope: NatunePlayerScope) {
    val displayPosition = scope.sliderPosition ?: scope.positionProvider()
    val quality = scope.quality
    val range = remember(scope.durationMs) { 0L..scope.durationMs.coerceAtLeast(1L) }
    ThinProgressSlider(
        value = displayPosition,
        valueRange = range,
        accessibilityLabel = stringResource(Res.string.music_player),
        onValueChange = scope.actions.seek,
        onValueChangeFinished = scope.actions.seekFinished,
    )
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(text = makeTimeString(displayPosition), color = ImmersiveSecondaryContentColor, style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.weight(1f))
        if (quality != null && LocalPlayerPresentation.current.showCodec) {
            CodecBadge(quality = quality, contentColor = ImmersiveContentColor, onClick = scope.actions.showSongDetails)
            Spacer(modifier = Modifier.weight(1f))
        }
        Text(
            text = stringResource(Res.string.remaining_time, makeTimeString((scope.durationMs - displayPosition).coerceAtLeast(0L))),
            color = ImmersiveSecondaryContentColor,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun TransportControls(scope: NatunePlayerScope) {
    val playPauseMotion = rememberPlayerControlMotion(PlayerControlKind.PlayPause, scope.isPlaying)
    val previousMotion = rememberPlayerControlMotion(PlayerControlKind.Previous)
    val nextMotion = rememberPlayerControlMotion(PlayerControlKind.Next)
    Row(
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        IconButton(
            onClick = previousMotion.onClick(scope.actions.skipToPrevious),
            enabled = scope.canSkipPrevious,
            modifier = Modifier.size(72.dp),
        ) {
            Icon(
                painter = painterResource(Res.drawable.natune_skip_previous),
                contentDescription = stringResource(Res.string.widget_previous),
                tint = ImmersiveContentColor.copy(alpha = if (scope.canSkipPrevious) 1f else 0.35f),
                modifier = Modifier.size(56.dp).then(previousMotion.modifier),
            )
        }
        IconButton(onClick = scope.actions.togglePlayPause, modifier = Modifier.size(88.dp)) {
            PlayerLoadingCrossfade(scope.isLoading, {
                CircularProgressIndicator(color = ImmersiveContentColor, strokeWidth = 3.dp, modifier = Modifier.size(52.dp))
            }) {
                PlayerTransportIcon(
                    iconRes = if (scope.isPlaying) Res.drawable.natune_pause else Res.drawable.natune_play,
                    contentDescription = stringResource(if (scope.isPlaying) Res.string.widget_pause else Res.string.play),
                    tint = ImmersiveContentColor,
                    modifier = Modifier.size(68.dp).then(playPauseMotion.modifier),
                )
            }
        }
        IconButton(onClick = nextMotion.onClick(scope.actions.skipToNext), enabled = scope.canSkipNext, modifier = Modifier.size(72.dp)) {
            Icon(
                painter = painterResource(Res.drawable.natune_skip_next),
                contentDescription = stringResource(Res.string.next),
                tint = ImmersiveContentColor.copy(alpha = if (scope.canSkipNext) 1f else 0.35f),
                modifier = Modifier.size(56.dp).then(nextMotion.modifier),
            )
        }
    }
}

@Composable
private fun VolumeControls(scope: NatunePlayerScope) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painter = painterResource(Res.drawable.natune_volume_off),
            contentDescription = null,
            tint = ImmersiveSecondaryContentColor,
            modifier = Modifier.size(20.dp),
        )
        ThinProgressSlider(
            value = (scope.volume.coerceIn(0f, 1f) * IMMERSIVE_SLIDER_RESOLUTION).toLong(),
            valueRange = 0L..IMMERSIVE_SLIDER_RESOLUTION,
            accessibilityLabel = stringResource(Res.string.volume),
            onValueChange = { scope.onVolumeChange(it / IMMERSIVE_SLIDER_RESOLUTION.toFloat()) },
            onValueChangeFinished = {},
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
        )
        Icon(
            painter = painterResource(Res.drawable.natune_volume_up),
            contentDescription = stringResource(Res.string.volume),
            tint = ImmersiveSecondaryContentColor,
            modifier = Modifier.size(23.dp),
        )
    }
}

/** The line-and-fill slider this style uses for both progress and volume: tap or drag anywhere on it. */
@Composable
private fun ThinProgressSlider(
    value: Long,
    valueRange: LongRange,
    accessibilityLabel: String,
    onValueChange: (Long) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val span = (valueRange.last - valueRange.first).coerceAtLeast(1L)
    val fraction = ((value - valueRange.first).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnValueChangeFinished by rememberUpdatedState(onValueChangeFinished)
    val interaction =
        Modifier
            .pointerInput(valueRange) {
                detectTapGestures(
                    onTap = { offset ->
                        currentOnValueChange(valueRange.first + (span * (offset.x / size.width).coerceIn(0f, 1f)).toLong())
                        currentOnValueChangeFinished()
                    },
                )
            }.pointerInput(valueRange) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { change, _ ->
                        currentOnValueChange(valueRange.first + (span * (change.position.x / size.width).coerceIn(0f, 1f)).toLong())
                    },
                    onDragEnd = { currentOnValueChangeFinished() },
                    onDragCancel = { currentOnValueChangeFinished() },
                )
            }
    Canvas(
        modifier =
            modifier
                .fillMaxWidth()
                .height(24.dp)
                .semantics {
                    contentDescription = accessibilityLabel
                    progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                    setProgress { target ->
                        currentOnValueChange(valueRange.first + (span * target.coerceIn(0f, 1f)).toLong())
                        currentOnValueChangeFinished()
                        true
                    }
                }.then(interaction),
    ) {
        val centerY = size.height / 2f
        drawLine(Color.White.copy(alpha = 0.28f), Offset(0f, centerY), Offset(size.width, centerY), 6.dp.toPx(), StrokeCap.Round)
        drawLine(ImmersiveContentColor, Offset(0f, centerY), Offset(size.width * fraction, centerY), 6.dp.toPx(), StrokeCap.Round)
    }
}
