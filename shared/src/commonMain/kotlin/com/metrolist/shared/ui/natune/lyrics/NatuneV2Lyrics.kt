/*
 * Natune (2026)
 * GPL-3.0 License | Contributors: see git history
 *
 * Natune's V2 lyrics mode: every word of the sung line takes the light as its own sweep reaches it,
 * with a small bounce and a glow while it is sung; line-timed lyrics bounce word by word as the line
 * becomes current. The lines around the current one are scaled, dimmed and blurred by distance, and
 * the voices of a duet sit at opposite edges.
 */

package com.metrolist.shared.ui.natune.lyrics

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.api.lyrics.lyricsTimingKind
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.lyrics_auto_scroll_btn
import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.model.LyricsTimingKind
import com.metrolist.shared.model.WordTimestamp
import com.metrolist.shared.playback.PlaybackSeekSource
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.natune.kit.LocalAnimationsDisabled
import com.metrolist.shared.ui.natune.kit.natuneLyricsViewportFade
import com.metrolist.shared.ui.natune.kit.scaledDelay
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private const val LRC_LEAD_MS = 300L
private const val MIN_SWEEP_MS = 180L
private const val INACTIVE_ALPHA = 0.35f
private val GlowPadding = 10.dp
private val SEEK_SOURCE = PlaybackSeekSource("lyrics")
private const val CJK_FIRST = 0x2E80
private const val CJK_LAST = 0x9FFF
private const val HANGUL_FIRST = 0xAC00
private const val HANGUL_LAST = 0xD7AF
private const val KANA_FIRST = 0x3040
private const val KANA_LAST = 0x30FF

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun NatuneV2Lyrics(
    input: NatuneLyricsInput,
    modifier: Modifier = Modifier,
) {
    if (NatuneLyricsMessage(input, modifier)) return
    val settings = Settings.shared
    val animationsDisabled = LocalAnimationsDisabled.current
    val entries = input.lyrics
    val kind = remember(entries) { lyricsTimingKind(entries) }
    val isSynced = kind != LyricsTimingKind.UNSYNCED
    val songKey = remember(entries) { entries.firstOrNull()?.time to entries.size }
    val clock = rememberNatuneLyricsClock(input, if (kind == LyricsTimingKind.WORD_SYNCED) 0L else LRC_LEAD_MS, songKey)
    val position = clock()
    val currentIndex = if (isSynced) entries.indexOfLast { it.time in 0..position } else -1
    val textSize = settings.natuneLyricsFontSize
    val lineSpacing = settings.natuneLyricsLineSpacing
    val bounce = if (animationsDisabled) 0f else settings.natuneLyricsV2BounceFactor
    val glow = if (animationsDisabled) 0f else settings.natuneLyricsV2GlowFactor
    val blurLines = settings.natuneLyricsBlurInactive && !animationsDisabled
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val dragged by listState.interactionSource.collectIsDraggedAsState()
    var manualScrolling by remember { mutableStateOf(false) }
    LaunchedEffect(dragged) {
        if (dragged) manualScrolling = true
    }
    LaunchedEffect(currentIndex, manualScrolling) {
        if (!isSynced || manualScrolling || currentIndex !in entries.indices) return@LaunchedEffect
        val visible = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == currentIndex }
        val anchor = (listState.layoutInfo.viewportSize.height * ANCHOR_FRACTION).toInt()
        if (visible == null) {
            listState.scrollToItem(currentIndex, -anchor)
        } else {
            val delta = visible.offset - anchor
            if (delta != 0) listState.animateScrollBy(delta.toFloat(), tween(SCROLL_MS, easing = FastOutSlowInEasing))
        }
    }
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = maxHeight * 0.3f, bottom = maxHeight * 0.5f),
            modifier = Modifier.fillMaxSize().natuneLyricsViewportFade(),
        ) {
            itemsIndexed(entries) { index, entry ->
                if (entry.text.isBlank() && entry.words.isNullOrEmpty()) {
                    Spacer(Modifier.height(24.dp))
                    return@itemsIndexed
                }
                V2Line(
                    entry = entry,
                    index = index,
                    currentIndex = currentIndex,
                    isSynced = isSynced,
                    manualScrolling = manualScrolling,
                    textColor = input.textColor,
                    textSize = textSize,
                    lineSpacing = lineSpacing,
                    bounce = bounce,
                    glow = glow,
                    blurLines = blurLines,
                    position = { clock().toLong() },
                    onClick = { if (isSynced && entry.time > 0) input.onSeek(entry.time, SEEK_SOURCE) },
                    onLongClick = { input.selectEntry(entry) },
                )
            }
        }
        if (manualScrolling && isSynced) {
            FilledTonalButton(
                onClick = {
                    manualScrolling = false
                    scope.launch {
                        val height = listState.layoutInfo.viewportSize.height
                        listState.animateScrollToItem(currentIndex.coerceAtLeast(0), -(height * ANCHOR_FRACTION).toInt())
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
            ) {
                Text(text = stringResource(Res.string.lyrics_auto_scroll_btn), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

private const val ANCHOR_FRACTION = 0.3f
private const val SCROLL_MS = 450

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun V2Line(
    entry: LyricsEntry,
    index: Int,
    currentIndex: Int,
    isSynced: Boolean,
    manualScrolling: Boolean,
    textColor: Color,
    textSize: Float,
    lineSpacing: Float,
    bounce: Float,
    glow: Float,
    blurLines: Boolean,
    position: () -> Long,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val settings = Settings.shared
    val isActive = isSynced && index == currentIndex
    val isPast = isSynced && index < currentIndex
    val distance = if (isSynced) abs(index - currentIndex) else 0
    val textAlign =
        when (entry.agent?.lowercase()) {
            "v2" -> TextAlign.End
            else -> TextAlign.Start
        }
    val horizontal = if (textAlign == TextAlign.End) Alignment.End else Alignment.Start
    val lineAlpha =
        when {
            !isSynced -> {
                0.92f
            }

            isActive -> {
                1f
            }

            manualScrolling -> {
                when (distance) {
                    1 -> 0.72f
                    2 -> 0.56f
                    3 -> 0.40f
                    else -> 0.28f
                }
            }

            distance == 1 -> {
                0.52f
            }

            distance == 2 -> {
                0.30f
            }

            distance == 3 -> {
                0.18f
            }

            else -> {
                0.10f
            }
        }
    val targetBlur =
        when {
            !isSynced || isActive || manualScrolling -> 0f
            distance == 1 -> 2f
            distance == 2 -> 5f
            else -> 12f
        }
    val animatedBlur by animateFloatAsState(targetBlur, tween(300, easing = FastOutSlowInEasing), label = "v2LyricBlur")
    val animatedScale by animateFloatAsState(if (isActive) 1f else 0.95f, tween(166, easing = FastOutSlowInEasing), label = "v2LineScale")
    val animatedAlpha by animateFloatAsState(
        lineAlpha,
        tween(if (isActive) 330 else 500, easing = FastOutSlowInEasing),
        label = "v2LineAlpha",
    )
    val origin = if (textAlign == TextAlign.End) TransformOrigin(1f, 0.5f) else TransformOrigin(0f, 0.5f)
    val words = entry.words.orEmpty()
    val allBackground = words.isNotEmpty() && words.all { it.isBackground || it.text.isBlank() }
    val wordTimed = isSynced && words.any { !it.isLineTimed }
    val supplementary =
        MaterialTheme.typography.bodyMedium.copy(
            fontSize = (textSize * 0.55f).sp,
            lineHeight = (textSize * 0.75f).sp,
            fontWeight = FontWeight.Normal,
            fontStyle = if (allBackground) FontStyle.Italic else FontStyle.Normal,
        )
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(
                    start = if (allBackground) 24.dp else 12.dp,
                    end = 12.dp,
                    top =
                        if (index ==
                            0
                        ) {
                            0.dp
                        } else {
                            (lineSpacing * 8).dp
                        },
                    bottom = (lineSpacing * 8).dp,
                ).then(if (blurLines) Modifier.blur(animatedBlur.dp, animatedBlur.dp, BlurredEdgeTreatment.Unbounded) else Modifier)
                .graphicsLayer {
                    scaleX = animatedScale
                    scaleY = animatedScale
                    alpha = animatedAlpha
                    transformOrigin = origin
                }.combinedClickable(onClick = onClick, onLongClick = onLongClick),
        horizontalAlignment = horizontal,
    ) {
        if (settings.natuneLyricsShowRomanization) {
            entry.romanizedText?.takeIf { it.isNotBlank() }?.let { romanized ->
                Text(
                    text = romanized,
                    style = supplementary,
                    color = textColor.copy(alpha = if (isActive) 0.76f else 0.42f),
                    textAlign = textAlign,
                    modifier = Modifier.fillMaxWidth().padding(bottom = (textSize * 0.18f).dp),
                )
            }
        }
        when {
            wordTimed -> {
                V2WordLine(
                    words = words,
                    isActive = isActive,
                    isPast = isPast,
                    distance = distance,
                    position = position,
                    textColor = textColor,
                    baseFontSize = textSize,
                    allBackground = allBackground,
                    textAlign = textAlign,
                    bounce = bounce,
                    glow = glow,
                    fillTransitionWidth = settings.natuneLyricsV2FillTransitionWidth,
                    softReveal = settings.natuneLyricsV2SoftWordReveal,
                )
            }

            isSynced -> {
                V2BounceLine(
                    text = entry.text,
                    isActive = isActive,
                    textColor = textColor.copy(alpha = if (isActive) 1f else 0.52f),
                    fontSize = textSize,
                    lineSpacing = lineSpacing,
                    allBackground = allBackground,
                    textAlign = textAlign,
                    bounce = if (settings.natuneLyricsV2LrcBounce) bounce else 0f,
                )
            }

            else -> {
                Text(
                    text = entry.text,
                    style =
                        MaterialTheme.typography.headlineMedium.copy(
                            fontSize = if (allBackground) (textSize * 0.82f).sp else textSize.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontStyle = if (allBackground) FontStyle.Italic else FontStyle.Normal,
                            lineHeight = (textSize * lineSpacing).sp,
                        ),
                    color = textColor.copy(alpha = 0.92f),
                    textAlign = textAlign,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        entry.translatedText?.takeIf { settings.natuneLyricsShowTranslation && it.isNotBlank() }?.let { translation ->
            Text(
                text = translation,
                style = supplementary,
                color = textColor.copy(alpha = if (isActive) 0.76f else 0.42f),
                textAlign = textAlign,
                modifier = Modifier.fillMaxWidth().padding(top = (textSize * 0.3f).dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun V2WordLine(
    words: List<WordTimestamp>,
    isActive: Boolean,
    isPast: Boolean,
    distance: Int,
    position: () -> Long,
    textColor: Color,
    baseFontSize: Float,
    allBackground: Boolean,
    textAlign: TextAlign,
    bounce: Float,
    glow: Float,
    fillTransitionWidth: Float,
    softReveal: Boolean,
) {
    val arrangement =
        when (textAlign) {
            TextAlign.Center -> Arrangement.Center
            TextAlign.End -> Arrangement.End
            else -> Arrangement.Start
        }
    val main = words.filter { !it.isBackground && it.text.isNotBlank() }
    val background = words.filter { it.isBackground && it.text.isNotBlank() }
    val isNearActive = isActive || distance <= 1
    val effectivePosition =
        if (isNearActive) {
            position()
        } else if (isPast) {
            Long.MAX_VALUE
        } else {
            0L
        }
    if (main.isNotEmpty()) {
        FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = arrangement) {
            main.forEachIndexed { wordIndex, word ->
                V2Word(
                    word = word,
                    wordIndex = wordIndex,
                    isLineActive = isActive,
                    isLinePast = isPast,
                    positionMs = effectivePosition,
                    textColor = textColor,
                    fontSize = if (allBackground) baseFontSize * 0.82f else baseFontSize,
                    isBackground = allBackground,
                    bounce = bounce,
                    glow = glow,
                    fillTransitionWidth = fillTransitionWidth,
                    softReveal = softReveal,
                )
            }
        }
    }
    if (background.isNotEmpty()) {
        if (main.isNotEmpty()) Spacer(modifier = Modifier.height(4.dp))
        FlowRow(modifier = Modifier.fillMaxWidth().alpha(0.85f), horizontalArrangement = arrangement) {
            background.forEachIndexed { wordIndex, word ->
                V2Word(
                    word = word,
                    wordIndex = wordIndex + main.size,
                    isLineActive = isActive,
                    isLinePast = isPast,
                    positionMs = effectivePosition,
                    textColor = textColor,
                    fontSize = baseFontSize * 0.65f,
                    isBackground = true,
                    bounce = bounce,
                    glow = glow,
                    fillTransitionWidth = fillTransitionWidth,
                    softReveal = softReveal,
                )
            }
        }
    }
}

@Composable
private fun V2Word(
    word: WordTimestamp,
    wordIndex: Int,
    isLineActive: Boolean,
    isLinePast: Boolean,
    positionMs: Long,
    textColor: Color,
    fontSize: Float,
    isBackground: Boolean,
    bounce: Float,
    glow: Float,
    fillTransitionWidth: Float,
    softReveal: Boolean,
) {
    val density = LocalDensity.current
    val wordStartMs = (word.startTime * 1000).toLong()
    val wordEndMs = (word.endTime * 1000).toLong()
    val isComplete = positionMs >= wordEndMs
    val isWordActive = positionMs in wordStartMs until wordEndMs
    val sweep = remember(word) { Animatable(0f) }
    LaunchedEffect(isWordActive, isComplete, wordStartMs, wordEndMs) {
        when {
            isComplete && sweep.value < 1f -> {
                sweep.animateTo(1f, tween(durationMillis = 80, easing = LinearEasing))
            }

            isWordActive -> {
                val remaining = (wordEndMs - positionMs).coerceAtLeast(1L)
                sweep.animateTo(1f, tween(durationMillis = maxOf(remaining, MIN_SWEEP_MS).toInt().coerceAtLeast(1), easing = LinearEasing))
            }

            else -> {
                sweep.snapTo(0f)
            }
        }
    }
    val progress = if (isComplete) 1f else sweep.value
    val sinProgress = sin(progress * PI).toFloat()
    val wordScale = 1f + (0.015f * bounce * sinProgress)
    val floatTarget = if (isWordActive) -4f * bounce * sinProgress else 0f
    val floatOffset by animateFloatAsState(
        targetValue = floatTarget,
        animationSpec = tween(durationMillis = if (isWordActive) 50 else 350, easing = FastOutSlowInEasing),
        label = "v2FloatOffset",
    )
    val glowProgress = (progress * 2f).coerceAtMost(1f)
    val glowAlpha = if (isWordActive) glowProgress * 0.45f * glow else 0f
    val glowRadius = if (isWordActive) glowProgress * 12f * glow else 0f
    val actualSize = if (isBackground) fontSize * 0.85f else fontSize
    val weight = if (isLineActive || isLinePast) FontWeight.ExtraBold else FontWeight.SemiBold
    val baseStyle =
        MaterialTheme.typography.headlineMedium.copy(
            fontSize = actualSize.sp,
            fontWeight = weight,
            fontStyle = FontStyle.Normal,
            lineHeight = (actualSize * 1.35f).sp,
        )
    val shown = word.text + if (word.hasTrailingSpace) " " else ""
    Box(
        modifier =
            Modifier
                .layout { measurable, constraints ->
                    val pad = GlowPadding.roundToPx()
                    val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0, maxHeight = Constraints.Infinity))
                    layout((placeable.width - pad * 2).coerceAtLeast(0), (placeable.height - pad * 2).coerceAtLeast(0)) {
                        placeable.place(-pad, -pad)
                    }
                }.graphicsLayer {
                    clip = false
                    translationY = floatOffset * density.density
                    scaleX = wordScale
                    scaleY = wordScale
                },
    ) {
        Text(
            text = shown,
            style = baseStyle,
            color = textColor.copy(alpha = if (isBackground) INACTIVE_ALPHA * 0.7f else INACTIVE_ALPHA),
            modifier = Modifier.padding(GlowPadding),
        )
        if (isComplete || isWordActive || isLinePast) {
            val overlayStyle =
                if (glowAlpha > 0f) {
                    baseStyle.copy(
                        shadow =
                            Shadow(
                                color = textColor.copy(alpha = glowAlpha),
                                offset = Offset.Zero,
                                blurRadius = glowRadius.coerceAtLeast(1f),
                            ),
                    )
                } else {
                    baseStyle
                }
            val sweeping = isWordActive && !isComplete
            Text(
                text = shown,
                style = overlayStyle,
                color = textColor.copy(alpha = if (isBackground) 0.75f else 1f),
                modifier =
                    if (sweeping) {
                        Modifier
                            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                            .then(
                                if (softReveal) {
                                    Modifier.softReveal(
                                        { progress },
                                        fillTransitionWidth.dp,
                                    )
                                } else {
                                    Modifier.hardEdgeSweep(progress, fillTransitionWidth)
                                },
                            ).padding(GlowPadding)
                    } else {
                        Modifier.padding(GlowPadding)
                    },
            )
        }
    }
}

/** A sweep whose lit part ends in a soft edge [edgeWidth] wide, moving left to right with [progressProvider]. */
private fun Modifier.softReveal(
    progressProvider: () -> Float,
    edgeWidth: Dp,
): Modifier =
    drawWithContent {
        drawContent()
        val width = size.width
        val height = size.height
        if (width <= 0f || height <= 0f) return@drawWithContent
        val edgePx = edgeWidth.toPx().coerceAtLeast(0f)
        val center = width * progressProvider().coerceIn(0f, 1f)
        if (edgePx <= 0f) {
            if (center < width) drawRect(Color.Transparent, Offset(center, 0f), Size(width - center, height), blendMode = BlendMode.DstIn)
            return@drawWithContent
        }
        val litRight = center - edgePx
        if (litRight > 0f) drawRect(Color.Black, Offset.Zero, Size(litRight.coerceAtMost(width), height), blendMode = BlendMode.DstIn)
        withTransform({
            translate(left = center - edgePx, top = 0f)
            scale(scaleX = edgePx * 2f, scaleY = 1f, pivot = Offset.Zero)
        }) {
            drawRect(
                brush = Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = 0f, endX = 1f),
                topLeft = Offset.Zero,
                size = Size(1f, height),
                blendMode = BlendMode.DstIn,
            )
        }
        val clearLeft = (center + edgePx).coerceAtLeast(0f)
        if (clearLeft <
            width
        ) {
            drawRect(Color.Transparent, Offset(clearLeft, 0f), Size(width - clearLeft, height), blendMode = BlendMode.DstIn)
        }
    }

private fun Modifier.hardEdgeSweep(
    progress: Float,
    fillTransitionWidth: Float,
): Modifier =
    drawWithContent {
        drawContent()
        val edge = fillTransitionWidth.dp.toPx()
        val center = (size.width + edge * 2) * progress - edge
        drawRect(
            brush = Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = center - edge, endX = center + edge),
            blendMode = BlendMode.DstIn,
        )
    }

/** A line-timed line: its words rise and settle one after another as the line becomes current. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun V2BounceLine(
    text: String,
    isActive: Boolean,
    textColor: Color,
    fontSize: Float,
    lineSpacing: Float,
    allBackground: Boolean,
    textAlign: TextAlign,
    bounce: Float,
) {
    val units = remember(text) { wrappingUnits(text) }
    val effectiveSize = if (allBackground) fontSize * 0.82f else fontSize
    val weight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold
    val fontStyle = if (allBackground) FontStyle.Italic else FontStyle.Normal
    val scales = remember(units.size) { List(units.size) { Animatable(1f) } }
    val floats = remember(units.size) { List(units.size) { Animatable(0f) } }
    LaunchedEffect(isActive) {
        if (!isActive || bounce == 0f) return@LaunchedEffect
        units.indices.forEach { i ->
            launch {
                scaledDelay(i * 40L)
                try {
                    scales[i].animateTo(1f + 0.045f * bounce, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessHigh))
                    scales[i].animateTo(1f, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMediumLow))
                } finally {
                    withContext(NonCancellable) { scales[i].snapTo(1f) }
                }
            }
            launch {
                scaledDelay(i * 40L)
                try {
                    floats[i].animateTo(-5f * bounce, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessHigh))
                    floats[i].animateTo(0f, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessMediumLow))
                } finally {
                    withContext(NonCancellable) { floats[i].snapTo(0f) }
                }
            }
        }
    }
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement =
            when (textAlign) {
                TextAlign.Center -> Arrangement.Center
                TextAlign.End -> Arrangement.End
                else -> Arrangement.Start
            },
    ) {
        units.forEachIndexed { i, unit ->
            Text(
                text = unit,
                style =
                    MaterialTheme.typography.headlineMedium.copy(
                        fontSize = effectiveSize.sp,
                        fontWeight = weight,
                        fontStyle = fontStyle,
                        lineHeight = (effectiveSize * lineSpacing).sp,
                    ),
                color = textColor,
                modifier =
                    Modifier.graphicsLayer {
                        scaleX = scales[i].value
                        scaleY = scales[i].value
                        translationY = floats[i].value
                    },
            )
        }
    }
}

private fun isCjkChar(char: Char): Boolean =
    char.code in CJK_FIRST..CJK_LAST || char.code in HANGUL_FIRST..HANGUL_LAST || char.code in KANA_FIRST..KANA_LAST

/** Words with the space that follows each, and every character of a script written without spaces on its own. */
private fun wrappingUnits(text: String): List<String> {
    val units = mutableListOf<String>()
    val current = StringBuilder()

    fun flush() {
        if (current.isNotEmpty()) {
            units += current.toString()
            current.clear()
        }
    }
    text.forEach { char ->
        when {
            char.isWhitespace() -> {
                current.append(char)
                flush()
            }

            isCjkChar(char) -> {
                flush()
                units += char.toString()
            }

            else -> {
                current.append(char)
            }
        }
    }
    flush()
    return units
}
