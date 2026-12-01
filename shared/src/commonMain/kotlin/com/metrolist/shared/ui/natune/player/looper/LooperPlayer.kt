/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * The Looper player (4nx3b/ArchiveTune dev): typography-forward layout, its own slider and
 * seek-step gesture, sleeve artwork that drags to change track. Kotlin Multiplatform port.
 */

package com.metrolist.shared.ui.natune.player.looper

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.android_auto_action_repeat
import com.metrolist.shared.generated.resources.looper_collapse_player
import com.metrolist.shared.generated.resources.looper_favourite
import com.metrolist.shared.generated.resources.looper_next_up
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.natune_close
import com.metrolist.shared.generated.resources.natune_lyrics
import com.metrolist.shared.generated.resources.natune_more_vert
import com.metrolist.shared.generated.resources.natune_player_fast_forward
import com.metrolist.shared.generated.resources.natune_player_favorite
import com.metrolist.shared.generated.resources.natune_player_favorite_border
import com.metrolist.shared.generated.resources.natune_player_pause
import com.metrolist.shared.generated.resources.natune_player_play
import com.metrolist.shared.generated.resources.natune_player_repeat
import com.metrolist.shared.generated.resources.natune_player_repeat_one
import com.metrolist.shared.generated.resources.natune_player_shuffle
import com.metrolist.shared.generated.resources.natune_queue_music
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.shuffle
import com.metrolist.shared.generated.resources.widget_pause
import com.metrolist.shared.generated.resources.widget_previous
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.natune.kit.CodecBadge
import com.metrolist.shared.ui.natune.kit.LocalAnimationsDisabled
import com.metrolist.shared.ui.natune.kit.LocalPlayerPresentation
import com.metrolist.shared.ui.natune.kit.NatuneCanvasArtwork
import com.metrolist.shared.ui.natune.kit.NatunePlayerScope
import com.metrolist.shared.ui.natune.kit.PlayerControlCrossfade
import com.metrolist.shared.ui.natune.kit.PlayerControlKind
import com.metrolist.shared.ui.natune.kit.PlayerLoadingCrossfade
import com.metrolist.shared.ui.natune.kit.PlayerTransportIcon
import com.metrolist.shared.ui.natune.kit.PlayerWindowLayout
import com.metrolist.shared.ui.natune.kit.REPEAT_MODE_ALL
import com.metrolist.shared.ui.natune.kit.REPEAT_MODE_ONE
import com.metrolist.shared.ui.natune.kit.ordinarySleeve
import com.metrolist.shared.ui.natune.kit.playerControlMotion
import com.metrolist.shared.ui.natune.kit.playerSeekDoubleTap
import com.metrolist.shared.ui.natune.kit.rememberPlayerControlMotion
import com.metrolist.shared.ui.natune.kit.scaledDelay
import com.metrolist.shared.ui.player.LocalPlayerPlatform
import com.metrolist.shared.viewmodels.PlayerViewModel.SongUiModel
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LooperPlayerContent(
    scope: NatunePlayerScope,
    onLyricsClick: () -> Unit,
    onQueueClick: () -> Unit,
    lyricsVisible: Boolean,
    modifier: Modifier = Modifier,
) {
    val mediaMetadata = scope.song
    val isPlaying = scope.isPlaying
    val actions = scope.actions
    val animationsDisabled = LocalAnimationsDisabled.current
    val haptic = LocalHapticFeedback.current
    val currentSongLiked = scope.isLiked
    val shuffleModeEnabled = scope.isShuffleOn
    val repeatMode = scope.repeatMode
    val accentColor = MaterialTheme.colorScheme.primary
    val typography = looperTypography()

    var canvasPlayingForLyrics by remember { mutableStateOf(true) }
    var canvasSurfacesForLyrics by remember { mutableStateOf(true) }
    LaunchedEffect(lyricsVisible, animationsDisabled) {
        if (lyricsVisible) {
            canvasPlayingForLyrics = false
            canvasSurfacesForLyrics = true
            if (!animationsDisabled) scaledDelay(650)
            canvasSurfacesForLyrics = false
        } else {
            canvasPlayingForLyrics = true
            canvasSurfacesForLyrics = true
        }
    }
    val videoShowing = scope.uiState.isVideoModeActive && !lyricsVisible

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .then(if (LocalPlayerPresentation.current.sharedBackground) Modifier else Modifier.background(Color(0xFF141414))),
    ) {
        MaterialTheme(typography = typography) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LooperHeaderButton(
                        icon = Res.drawable.natune_close,
                        contentDescription = stringResource(Res.string.looper_collapse_player),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            actions.collapse()
                        },
                    )

                    if (scope.quality != null && LocalPlayerPresentation.current.showCodec) {
                        CodecBadge(quality = scope.quality, contentColor = Color.White)
                    }

                    LooperHeaderButton(
                        icon = Res.drawable.natune_more_vert,
                        contentDescription = stringResource(Res.string.more_options),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            actions.showMenu()
                        },
                    )
                }

                Spacer(Modifier.height(16.dp))

                BoxWithConstraints(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    // The square that fits the stage it is given, not the screen's width: in a
                    // short window the latter overflowed the controls below it.
                    val artSize = PlayerWindowLayout.fittedArtwork(maxWidth, maxHeight)
                    if (videoShowing) {
                        LocalPlayerPlatform.current.MusicVideoSurface(
                            modifier = Modifier.size(artSize).clip(RoundedCornerShape(12.dp)),
                            cornerRadius = 12.dp,
                            fillContainer = true,
                            showControls = false,
                            useSurfaceView = false,
                            onFullscreenClick = null,
                            onPiPClick = null,
                        )
                    } else {
                        LooperArtwork(
                            mediaMetadata = mediaMetadata,
                            isPlaying = isPlaying,
                            canvasPlaying = isPlaying && canvasPlayingForLyrics,
                            canvasVisible = canvasSurfacesForLyrics,
                            onLyricsClick = onLyricsClick,
                            onSkipNext = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                actions.skipToNext()
                            },
                            onSkipPrevious = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                actions.skipToPrevious()
                            },
                            modifier = Modifier.size(artSize),
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = mediaMetadata.title,
                            style = typography.titleLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = scope.artistNames,
                            style = typography.titleMedium,
                            color = Color.White.copy(alpha = 0.6f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(Modifier.width(12.dp))

                    Box(
                        modifier =
                            Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(if (currentSongLiked) accentColor.copy(alpha = 0.05f) else Color.Transparent)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    actions.toggleLike()
                                },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter =
                                painterResource(
                                    if (currentSongLiked) {
                                        Res.drawable.natune_player_favorite
                                    } else {
                                        Res.drawable.natune_player_favorite_border
                                    },
                                ),
                            contentDescription = stringResource(Res.string.looper_favourite),
                            tint = if (currentSongLiked) accentColor else Color.White.copy(alpha = 0.2f),
                            modifier = Modifier.size(28.dp).playerControlMotion(PlayerControlKind.Like, currentSongLiked),
                        )
                    }
                }

                Spacer(Modifier.height(32.dp))

                LooperExpressiveSlider(
                    positionProvider = scope.positionProvider,
                    duration = scope.durationMs,
                    isPlaying = isPlaying,
                    scrubPosition = scope.sliderPosition,
                    accentColor = accentColor,
                    onSeek = actions.seek,
                    onSeekFinished = { actions.seekFinished() },
                    modifier = Modifier.padding(horizontal = 12.dp),
                )

                Spacer(Modifier.height(24.dp))

                val playPauseMotion = rememberPlayerControlMotion(PlayerControlKind.PlayPause, isPlaying)
                val previousMotion = rememberPlayerControlMotion(PlayerControlKind.Previous)
                val nextMotion = rememberPlayerControlMotion(PlayerControlKind.Next)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        LooperTransportPill(
                            endCornerRadius = 40.dp,
                            innerCornerRadius = 12.dp,
                            enabled = scope.canSkipPrevious,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                previousMotion.tap()
                                actions.skipToPrevious()
                            },
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.natune_player_fast_forward),
                                contentDescription = stringResource(Res.string.widget_previous),
                                tint = Color.White,
                                // Motion sits outside the mirror so its nudge reads in screen direction.
                                modifier = Modifier.size(28.dp).then(previousMotion.modifier).graphicsLayer { scaleX = -1f },
                            )
                        }
                    }

                    Box(
                        modifier =
                            Modifier
                                .size(width = 96.dp, height = 80.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isPlaying) Color.White.copy(alpha = 0.04f) else accentColor)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    actions.togglePlayPause()
                                },
                        contentAlignment = Alignment.Center,
                    ) {
                        PlayerLoadingCrossfade(scope.isLoading, {
                            CircularWavyProgressIndicator(
                                color = if (isPlaying) Color.White else Color.Black,
                                modifier = Modifier.size(32.dp),
                            )
                        }) {
                            PlayerControlCrossfade(
                                if (isPlaying) Res.drawable.natune_player_pause else Res.drawable.natune_player_play,
                            ) { playGlyph ->
                                PlayerTransportIcon(
                                    iconRes = playGlyph,
                                    contentDescription = stringResource(if (isPlaying) Res.string.widget_pause else Res.string.play),
                                    tint = if (isPlaying) Color.White else Color.Black,
                                    modifier = Modifier.size(28.dp).then(playPauseMotion.modifier),
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        LooperTransportPill(
                            endCornerRadius = 12.dp,
                            innerCornerRadius = 40.dp,
                            enabled = scope.canSkipNext,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                nextMotion.tap()
                                actions.skipToNext()
                            },
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.natune_player_fast_forward),
                                contentDescription = stringResource(Res.string.next),
                                tint = Color.White,
                                modifier = Modifier.size(28.dp).then(nextMotion.modifier),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier =
                            Modifier
                                .clip(RoundedCornerShape(32.dp))
                                .background(Color.White.copy(alpha = 0.04f))
                                .padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LooperUtilityPill(
                            iconRes = Res.drawable.natune_player_shuffle,
                            contentDescription = stringResource(Res.string.shuffle),
                            active = shuffleModeEnabled,
                            horizontalPadding = 20.dp,
                            iconSize = 16.dp,
                            iconModifier = Modifier.playerControlMotion(PlayerControlKind.Shuffle, shuffleModeEnabled),
                            onClick = actions.toggleShuffle,
                        )
                        LooperUtilityPill(
                            iconRes =
                                if (repeatMode ==
                                    REPEAT_MODE_ONE
                                ) {
                                    Res.drawable.natune_player_repeat_one
                                } else {
                                    Res.drawable.natune_player_repeat
                                },
                            contentDescription = stringResource(Res.string.android_auto_action_repeat),
                            active = repeatMode == REPEAT_MODE_ONE || repeatMode == REPEAT_MODE_ALL,
                            horizontalPadding = 18.dp,
                            iconSize = 20.dp,
                            iconModifier = Modifier.playerControlMotion(PlayerControlKind.Repeat, repeatMode),
                            onClick = actions.cycleRepeat,
                        )
                    }

                    Row(
                        modifier =
                            Modifier
                                .clip(RoundedCornerShape(32.dp))
                                .background(Color.White.copy(alpha = 0.04f))
                                .padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LooperLabeledPill(
                            iconRes = Res.drawable.natune_queue_music,
                            label = stringResource(Res.string.looper_next_up),
                            onClick = onQueueClick,
                        )
                        LooperLabeledPill(
                            iconRes = Res.drawable.natune_lyrics,
                            label = stringResource(Res.string.lyrics),
                            onClick = onLyricsClick,
                        )
                    }
                }

                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun LooperHeaderButton(
    icon: DrawableResource,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick,
                ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun LooperArtwork(
    mediaMetadata: SongUiModel,
    isPlaying: Boolean,
    canvasPlaying: Boolean,
    canvasVisible: Boolean,
    onLyricsClick: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val presentation = LocalPlayerPresentation.current
    val animationsDisabled = LocalAnimationsDisabled.current
    val currentNext by rememberUpdatedState(onSkipNext)
    val currentPrevious by rememberUpdatedState(onSkipPrevious)
    var dragOffset by remember { mutableFloatStateOf(0f) }

    Box(
        modifier =
            modifier
                .aspectRatio(1f)
                .graphicsLayer { translationX = dragOffset }
                .pointerInput(presentation.swipeArtwork) {
                    if (!presentation.swipeArtwork) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val threshold = size.width * 0.25f
                            when {
                                dragOffset < -threshold -> currentNext()
                                dragOffset > threshold -> currentPrevious()
                            }
                            dragOffset = 0f
                        },
                        onDragCancel = { dragOffset = 0f },
                    ) { change, dragAmount ->
                        change.consume()
                        dragOffset += dragAmount
                    }
                }.playerSeekDoubleTap(onTap = { onLyricsClick() }),
    ) {
        var canvasShowing by remember(mediaMetadata.id) { mutableStateOf(false) }
        NatuneCanvasArtwork(
            song = mediaMetadata,
            isPlaying = canvasPlaying,
            visible = canvasVisible,
            onShowingChange = { canvasShowing = it },
            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
        )

        val staticArtworkAlpha by animateFloatAsState(
            targetValue = if (canvasShowing) 0f else 1f,
            animationSpec = if (animationsDisabled) snap() else tween(300),
            label = "looperStaticArtworkAlpha",
        )
        if (staticArtworkAlpha > 0f) {
            val shape = RoundedCornerShape(presentation.radius(12.dp))
            AsyncImage(
                url = mediaMetadata.displayThumbnail,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .ordinarySleeve(presentation.hideSleeve)
                        .graphicsLayer { alpha = staticArtworkAlpha }
                        .let { base -> if (isPlaying) base else base.padding(2.dp) }
                        .clip(shape)
                        .border(width = 0.8.dp, color = Color.White.copy(alpha = 0.04f), shape = shape),
            )
        }
    }
}

@Composable
private fun LooperUtilityPill(
    iconRes: DrawableResource,
    contentDescription: String,
    active: Boolean,
    horizontalPadding: Dp,
    iconSize: Dp,
    onClick: () -> Unit,
    iconModifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier =
            Modifier
                .height(40.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(if (active) Color.White.copy(alpha = 0.06f) else Color.Transparent)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }.padding(horizontal = horizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = if (active) Color.White else Color.White.copy(alpha = 0.5f),
            modifier = Modifier.size(iconSize).then(iconModifier),
        )
    }
}

@Composable
private fun LooperLabeledPill(
    iconRes: DrawableResource,
    label: String,
    onClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier =
            Modifier
                .height(40.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White.copy(alpha = 0.06f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                }.padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(painter = painterResource(iconRes), contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
        Text(text = label, style = looperTypography().labelLarge, color = Color.White)
    }
}

@Composable
private fun LooperTransportPill(
    endCornerRadius: Dp,
    innerCornerRadius: Dp,
    enabled: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val shape =
        RoundedCornerShape(
            topStart = innerCornerRadius,
            bottomStart = innerCornerRadius,
            topEnd = endCornerRadius,
            bottomEnd = endCornerRadius,
        )
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(80.dp)
                .let { if (enabled) it.clip(shape) else it }
                .background(Color.White.copy(alpha = 0.04f), shape = shape)
                .let {
                    if (enabled) {
                        it.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onClick,
                        )
                    } else {
                        it
                    }
                },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
