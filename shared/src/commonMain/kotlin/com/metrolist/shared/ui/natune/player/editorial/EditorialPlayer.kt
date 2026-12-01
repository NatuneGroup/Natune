/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * V10 "Editorial" player style: a two-tone field and accent taken from the cover's dominant color,
 * a die-cut cover that morphs between Material shapes per track, a serif italic headline, a wide
 * PLAY / PAUSE pill with round skip buttons and a wavy progress line. Kotlin Multiplatform port for
 * Natune.
 */

package com.metrolist.shared.ui.natune.player.editorial

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import com.materialkolor.hct.Hct
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_like
import com.metrolist.shared.generated.resources.add_to_playlist
import com.metrolist.shared.generated.resources.album_art
import com.metrolist.shared.generated.resources.collapse
import com.metrolist.shared.generated.resources.editorial_pause
import com.metrolist.shared.generated.resources.editorial_play
import com.metrolist.shared.generated.resources.explicit
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.natune_bedtime
import com.metrolist.shared.generated.resources.natune_expand_more
import com.metrolist.shared.generated.resources.natune_explicit
import com.metrolist.shared.generated.resources.natune_favorite
import com.metrolist.shared.generated.resources.natune_favorite_border
import com.metrolist.shared.generated.resources.natune_library_add
import com.metrolist.shared.generated.resources.natune_lyrics
import com.metrolist.shared.generated.resources.natune_more_vert
import com.metrolist.shared.generated.resources.natune_music_note
import com.metrolist.shared.generated.resources.natune_repeat
import com.metrolist.shared.generated.resources.natune_repeat_one
import com.metrolist.shared.generated.resources.natune_shuffle
import com.metrolist.shared.generated.resources.natune_skip_next
import com.metrolist.shared.generated.resources.natune_skip_previous
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.previous
import com.metrolist.shared.generated.resources.repeat
import com.metrolist.shared.generated.resources.shuffle
import com.metrolist.shared.generated.resources.sleep_timer
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.natune.kit.LocalPlayerPresentation
import com.metrolist.shared.ui.natune.kit.MarqueeText
import com.metrolist.shared.ui.natune.kit.NatunePlayerScope
import com.metrolist.shared.ui.natune.kit.PlayerControlKind
import com.metrolist.shared.ui.natune.kit.PlayerLoadingCrossfade
import com.metrolist.shared.ui.natune.kit.REPEAT_MODE_OFF
import com.metrolist.shared.ui.natune.kit.REPEAT_MODE_ONE
import com.metrolist.shared.ui.natune.kit.ordinarySleeve
import com.metrolist.shared.ui.natune.kit.playerSeekDoubleTap
import com.metrolist.shared.ui.natune.kit.rememberPlayerControlMotion
import com.metrolist.shared.ui.natune.player.natuneSleepTimeLeft
import com.metrolist.shared.ui.utils.FittedPolygonShape
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

private const val EDITORIAL_COLOR_MS = 800
private const val EDITORIAL_TITLE_SHORT = 12
private const val EDITORIAL_TITLE_MEDIUM = 24

/** The artwork's dominant color re-toned in HCT so field and accent always keep contrast with each other. */
private fun Color.withTone(
    tone: Double,
    chroma: ((Double) -> Double)? = null,
): Color {
    val hct = Hct.fromInt(toArgb())
    return Color(Hct.from(hct.hue, chroma?.invoke(hct.chroma) ?: hct.chroma, tone).toInt())
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EditorialPlayerContent(
    scope: NatunePlayerScope,
    modifier: Modifier = Modifier,
) {
    val actions = scope.actions
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val dominant = scope.gradientColors.firstOrNull() ?: scope.dominantColor
    val field by animateColorAsState(dominant.withTone(if (dark) 30.0 else 90.0), tween(EDITORIAL_COLOR_MS), label = "editorialField")
    val accent by animateColorAsState(dominant.withTone(if (dark) 90.0 else 10.0), tween(EDITORIAL_COLOR_MS), label = "editorialAccent")
    val background by animateColorAsState(
        dominant.withTone(if (dark) 8.0 else 96.0) { it.coerceIn(if (dark) 6.0 else 3.0, if (dark) 24.0 else 10.0) },
        tween(EDITORIAL_COLOR_MS),
        label = "editorialBackground",
    )
    val playPauseMotion = rememberPlayerControlMotion(PlayerControlKind.PlayPause, scope.isPlaying)
    val previousMotion = rememberPlayerControlMotion(PlayerControlKind.Previous)
    val nextMotion = rememberPlayerControlMotion(PlayerControlKind.Next)
    val shuffleMotion = rememberPlayerControlMotion(PlayerControlKind.Shuffle, scope.isShuffleOn)
    val repeatMotion = rememberPlayerControlMotion(PlayerControlKind.Repeat, scope.repeatMode)
    val likeMotion = rememberPlayerControlMotion(PlayerControlKind.Like, scope.isLiked)
    val haptic = LocalHapticFeedback.current
    val sharedBackground = LocalPlayerPresentation.current.sharedBackground

    Column(modifier = modifier.fillMaxSize().then(if (sharedBackground) Modifier else Modifier.background(background))) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EditorialCircleButton(onClick = actions.collapse, accent = accent, field = field, size = 44.dp) {
                Icon(painterResource(Res.drawable.natune_expand_more), stringResource(Res.string.collapse), Modifier.size(26.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (scope.sleepTimerActive) {
                    Surface(
                        onClick = scope.session::cancelSleepTimer,
                        shape = CircleShape,
                        color = accent,
                        contentColor = field,
                        modifier = Modifier.height(44.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            natuneSleepTimeLeft(scope)?.let {
                                Text(it, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            }
                            Icon(painterResource(Res.drawable.natune_bedtime), stringResource(Res.string.sleep_timer), Modifier.size(18.dp))
                        }
                    }
                } else {
                    EditorialCircleButton(onClick = actions.showSleepTimer, accent = field, field = accent, size = 44.dp) {
                        Icon(painterResource(Res.drawable.natune_bedtime), stringResource(Res.string.sleep_timer), Modifier.size(22.dp))
                    }
                }
                EditorialCircleButton(onClick = actions.toggleLyrics, accent = accent, field = field, size = 44.dp) {
                    Icon(painterResource(Res.drawable.natune_lyrics), stringResource(Res.string.lyrics), Modifier.size(22.dp))
                }
                EditorialCircleButton(onClick = actions.showMenu, accent = accent, field = field, size = 44.dp) {
                    Icon(painterResource(Res.drawable.natune_more_vert), stringResource(Res.string.more_options), Modifier.size(22.dp))
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            EditorialDieCutArt(scope = scope, accent = accent, field = field, onTap = actions.togglePlayPause)
        }

        val title = scope.title
        val headline =
            when {
                title.length <= EDITORIAL_TITLE_SHORT -> MaterialTheme.typography.displayLarge
                title.length <= EDITORIAL_TITLE_MEDIUM -> MaterialTheme.typography.displayMedium
                else -> MaterialTheme.typography.displaySmall
            }
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Text(
                text = title,
                style = headline.copy(fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            )
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            scope.song.artists.firstOrNull()?.id?.let {
                                actions.collapse()
                                actions.navigateToArtist(it)
                            }
                        }.padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (scope.song.isExplicit) {
                    Icon(
                        painter = painterResource(Res.drawable.natune_explicit),
                        contentDescription = stringResource(Res.string.explicit),
                        tint = accent.copy(alpha = 0.8f),
                        modifier = Modifier.padding(end = 6.dp).size(16.dp),
                    )
                }
                MarqueeText(
                    text = scope.artistNames.uppercase(),
                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp),
                    color = accent.copy(alpha = 0.8f),
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Row(modifier = Modifier.fillMaxWidth().height(80.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    onClick = actions.togglePlayPause,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    shape = RoundedCornerShape(50),
                    color = accent,
                    contentColor = field,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        PlayerLoadingCrossfade(scope.isLoading && !scope.isPlaying, {
                            LoadingIndicator(
                                modifier = Modifier.size(36.dp),
                                color = field,
                                polygons =
                                    listOf(
                                        MaterialShapes.SoftBurst,
                                        MaterialShapes.Cookie9Sided,
                                        MaterialShapes.Pill,
                                        MaterialShapes.Sunny,
                                    ),
                            )
                        }) {
                            AnimatedContent(targetState = scope.isPlaying, label = "EditorialPlayWord") { playing ->
                                Text(
                                    modifier = playPauseMotion.modifier,
                                    text = stringResource(if (playing) Res.string.editorial_pause else Res.string.editorial_play),
                                    style =
                                        MaterialTheme.typography.headlineSmall.copy(
                                            fontWeight = FontWeight.Medium,
                                            letterSpacing = 3.sp,
                                        ),
                                )
                            }
                        }
                    }
                }
                EditorialCircleButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        nextMotion.tap()
                        actions.skipToNext()
                    },
                    accent = accent,
                    field = field,
                    size = 80.dp,
                ) {
                    Icon(
                        painterResource(Res.drawable.natune_skip_next),
                        stringResource(Res.string.next),
                        Modifier.size(34.dp).then(nextMotion.modifier),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                EditorialCircleButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        previousMotion.tap()
                        actions.skipToPrevious()
                    },
                    accent = accent,
                    field = field,
                    size = 80.dp,
                ) {
                    Icon(
                        painterResource(Res.drawable.natune_skip_previous),
                        stringResource(Res.string.previous),
                        Modifier.size(34.dp).then(previousMotion.modifier),
                    )
                }
                EditorialProgress(scope = scope, accent = accent, modifier = Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(18.dp))

            val swipeUpToOpenQueue = LocalPlayerPresentation.current.swipeUpToOpenQueue
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .pointerInput(swipeUpToOpenQueue) {
                            if (!swipeUpToOpenQueue) return@pointerInput
                            detectVerticalDragGestures { change, dragAmount ->
                                if (dragAmount < -SWIPE_UP_THRESHOLD) {
                                    change.consume()
                                    actions.openQueue()
                                }
                            }
                        },
                horizontalArrangement = Arrangement.SpaceAround,
            ) {
                EditorialChip(checked = scope.isLiked, onClick = actions.toggleLike, accent = accent, field = field) {
                    Icon(
                        painter = painterResource(if (scope.isLiked) Res.drawable.natune_favorite else Res.drawable.natune_favorite_border),
                        contentDescription = stringResource(Res.string.action_like),
                        modifier = Modifier.size(20.dp).then(likeMotion.modifier),
                    )
                }
                EditorialChip(checked = scope.isShuffleOn, onClick = actions.toggleShuffle, accent = accent, field = field) {
                    Icon(
                        painterResource(Res.drawable.natune_shuffle),
                        stringResource(Res.string.shuffle),
                        Modifier.size(20.dp).then(shuffleMotion.modifier),
                    )
                }
                EditorialChip(
                    checked = scope.repeatMode != REPEAT_MODE_OFF,
                    onClick = actions.cycleRepeat,
                    accent = accent,
                    field = field,
                ) {
                    Icon(
                        painter =
                            painterResource(
                                if (scope.repeatMode ==
                                    REPEAT_MODE_ONE
                                ) {
                                    Res.drawable.natune_repeat_one
                                } else {
                                    Res.drawable.natune_repeat
                                },
                            ),
                        contentDescription = stringResource(Res.string.repeat),
                        modifier = Modifier.size(20.dp).then(repeatMotion.modifier),
                    )
                }
                EditorialChip(checked = false, onClick = actions.addToPlaylist, accent = accent, field = field) {
                    Icon(painterResource(Res.drawable.natune_library_add), stringResource(Res.string.add_to_playlist), Modifier.size(20.dp))
                }
            }
        }

        Spacer(modifier = Modifier.navigationBarsPadding().height(6.dp))
    }
}

private const val SWIPE_UP_THRESHOLD = 15

/** The wavy progress line with a transparent slider over it for scrubbing, and the two times beneath. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EditorialProgress(
    scope: NatunePlayerScope,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val duration = scope.durationMs
    var scrubPosition by remember { mutableStateOf<Float?>(null) }
    val displayed = scrubPosition?.toLong() ?: (scope.sliderPosition ?: scope.positionProvider())
    val fraction = if (duration > 0) displayed.toFloat() / duration.toFloat() else 0f
    val animated by animateFloatAsState(
        targetValue = fraction,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "EditorialProgress",
    )
    val stroke = Stroke(width = with(LocalDensity.current) { 4.dp.toPx() }, cap = StrokeCap.Round)
    Column(modifier = modifier) {
        Box(contentAlignment = Alignment.Center) {
            LinearWavyProgressIndicator(
                progress = { animated },
                modifier = Modifier.fillMaxWidth().height(14.dp),
                color = accent,
                trackColor = accent.copy(alpha = 0.35f),
                stroke = stroke,
                trackStroke = stroke,
                amplitude = { if (scope.isPlaying) 1f else 0f },
            )
            Slider(
                value = scrubPosition ?: (scope.sliderPosition ?: scope.positionProvider()).toFloat(),
                onValueChange = { scrubPosition = it },
                onValueChangeFinished = {
                    scrubPosition?.let { scope.actions.seek(it.toLong()) }
                    scope.actions.seekFinished()
                    scrubPosition = null
                },
                valueRange = 0f..duration.toFloat().coerceAtLeast(1f),
                colors =
                    SliderDefaults.colors(
                        thumbColor = Color.Transparent,
                        activeTrackColor = Color.Transparent,
                        inactiveTrackColor = Color.Transparent,
                    ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                formatEditorialTime(displayed.coerceAtLeast(0L)),
                style = MaterialTheme.typography.labelMedium,
                color = accent.copy(alpha = 0.8f),
            )
            Text(
                formatEditorialTime(duration.coerceAtLeast(0L)),
                style = MaterialTheme.typography.labelMedium,
                color = accent.copy(alpha = 0.8f),
            )
        }
    }
}

/** The cover cut to one of five Material shapes picked from the track id, morphing as the track changes. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EditorialDieCutArt(
    scope: NatunePlayerScope,
    accent: Color,
    field: Color,
    onTap: () -> Unit,
) {
    val dieCuts =
        remember {
            listOf(
                MaterialShapes.Flower,
                MaterialShapes.Clover4Leaf,
                MaterialShapes.Puffy,
                MaterialShapes.Cookie12Sided,
                MaterialShapes.SoftBurst,
            )
        }
    val trackId = scope.song.id
    val target = remember(trackId) { dieCuts[abs(trackId.hashCode()) % dieCuts.size] }
    var morphFrom by remember { mutableStateOf(target) }
    var morphTo by remember { mutableStateOf(target) }
    val progress = remember { Animatable(1f) }
    LaunchedEffect(target) {
        if (target !== morphTo) {
            morphFrom = morphTo
            morphTo = target
            progress.snapTo(0f)
            progress.animateTo(1f, spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow))
        }
    }
    val morph = remember(morphFrom, morphTo) { Morph(morphFrom, morphTo) }
    val shape: Shape = remember(morph, progress.value) { FittedPolygonShape(morph.toPath(progress.value)) }
    val scale by animateFloatAsState(
        targetValue = if (scope.isPlaying) 1f else 0.94f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "EditorialArtScale",
    )
    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (maxWidth < MIN_ART_DP.dp || maxHeight < MIN_ART_DP.dp) return@BoxWithConstraints
        val artSize = minOf(maxWidth, maxHeight) * 0.95f
        Box(
            modifier =
                Modifier
                    .size(artSize)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }.ordinarySleeve(LocalPlayerPresentation.current.hideSleeve)
                    .clip(shape)
                    .background(accent)
                    .playerSeekDoubleTap(onTap = onTap),
            contentAlignment = Alignment.Center,
        ) {
            val url = scope.artworkUrl
            if (url != null) {
                AsyncImage(
                    url = url,
                    contentDescription = stringResource(Res.string.album_art),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(painterResource(Res.drawable.natune_music_note), null, Modifier.size(artSize * 0.3f), tint = field)
            }
        }
    }
}

private const val MIN_ART_DP = 50

@Composable
private fun EditorialCircleButton(
    onClick: () -> Unit,
    accent: Color,
    field: Color,
    size: Dp,
    content: @Composable () -> Unit,
) {
    FilledIconButton(
        onClick = onClick,
        shape = CircleShape,
        colors = IconButtonDefaults.filledIconButtonColors(containerColor = accent, contentColor = field),
        modifier = Modifier.size(size),
    ) { content() }
}

@Composable
private fun EditorialChip(
    checked: Boolean,
    onClick: () -> Unit,
    accent: Color,
    field: Color,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (checked) accent else Color.Transparent,
        contentColor = if (checked) field else accent,
        modifier = Modifier.size(48.dp),
    ) { Box(contentAlignment = Alignment.Center) { content() } }
}

private fun formatEditorialTime(durationMs: Long): String {
    val totalSeconds = durationMs / 1000
    return "${totalSeconds / 60}:${(totalSeconds % 60).toString().padStart(2, '0')}"
}
