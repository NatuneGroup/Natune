package com.metrolist.shared.ui.natune.lyrics.engine

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.lyrics_auto_created
import com.metrolist.shared.generated.resources.lyrics_written_by
import com.metrolist.shared.ui.natune.kit.LocalAnimationsDisabled
import com.mocharealm.accompanist.lyrics.core.model.ISyncedLine
import com.mocharealm.accompanist.lyrics.core.model.SyncedLyrics
import com.mocharealm.accompanist.lyrics.core.model.karaoke.KaraokeAlignment
import com.mocharealm.accompanist.lyrics.core.model.karaoke.KaraokeLine
import com.mocharealm.accompanist.lyrics.core.model.synced.SyncedLine
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.stringResource
import kotlin.time.TimeSource

/**
 * Index of the last line whose start time has been reached, or -1 before the first line.
 * [starts] must be sorted ascending, which synced lyrics always are.
 */
internal fun activeSyncedLineIndex(
    starts: IntArray,
    position: Int,
): Int {
    var low = 0
    var high = starts.lastIndex
    var result = -1
    while (low <= high) {
        val mid = (low + high) ushr 1
        if (starts[mid] <= position) {
            result = mid
            low = mid + 1
        } else {
            high = mid - 1
        }
    }
    return result
}

/** How long auto-scroll must still hold off so it resumes [resumeAfterMs] after the last user drag. */
internal fun syncedLyricsAutoScrollDelayMs(
    nowMs: Long,
    lastUserDragMs: Long,
    resumeAfterMs: Long,
): Long {
    if (lastUserDragMs <= 0L) return 0L
    return (resumeAfterMs - (nowMs - lastUserDragMs)).coerceAtLeast(0L)
}

/**
 * The synced Enhanced lyrics list. It owns its auto-scroll and draws every row itself, because the library's
 * KaraokeLyricsView cannot draw the feathered sweep, the line-change glide, the distance depth or the interlude dots.
 * List indices match [SyncedLyrics.lines] one to one.
 *
 * [useBlurEffect] is the user's line-blur choice. The distance blur also needs the platform render effect, and it is
 * lifted while [manualScrolling] is true, so the lines being read stay sharp.
 */
@Composable
internal fun BasicSyncedLyricsList(
    listState: LazyListState,
    lyrics: SyncedLyrics,
    currentPosition: () -> Int,
    onLineClicked: (ISyncedLine) -> Unit,
    onLinePressed: (ISyncedLine) -> Unit,
    textColor: Color,
    normalLineTextStyle: TextStyle,
    accompanimentLineTextStyle: TextStyle,
    phoneticTextStyle: TextStyle,
    showTranslation: Boolean,
    showPhonetic: Boolean,
    anchorOffset: Dp,
    viewportHeight: Dp,
    modifier: Modifier = Modifier,
    useBlurEffect: Boolean = false,
    manualScrolling: Boolean = false,
    /** The document's credits, for the writer footer at the end of the list. */
    credits: LyricsCredits? = null,
) {
    val lines = lyrics.lines
    val starts = remember(lines) { IntArray(lines.size) { lines[it].start } }
    val ends = remember(lines) { IntArray(lines.size) { lines[it].end } }
    val interludes = remember(starts, ends) { enhancedInterludes(starts, ends) }
    val wordSynced = remember(lines) { BooleanArray(lines.size) { lines[it].hasWordTiming() } }
    // The lit line opens its activation-lead early; the word sweep still follows the real starts, and
    // a line-synced row activates at its own start — no lead on top of the LRC lead.
    val activationStarts = remember(starts, ends, wordSynced) { enhancedActivationStarts(starts, ends, wordSynced) }
    val activeIndex by remember(activationStarts) {
        derivedStateOf { activeSyncedLineIndex(activationStarts, currentPosition()) }
    }
    // Animations disabled is the one reduced-motion switch: the glide, the depth springs and the scroll animation
    // all turn off together.
    val animationsDisabled = LocalAnimationsDisabled.current
    val blurAllowed =
        EnhancedLyricsMotion.blurAllowed(
            blurPreference = useBlurEffect,
            blurRenderAllowed = true,
            animationsDisabled = animationsDisabled,
            lowEnd = false,
            manualScrolling = manualScrolling,
        )
    val lifecycleOwner = LocalLifecycleOwner.current
    val settle = remember(listState) { EnhancedLineSettle(listState) }
    val dragged by listState.interactionSource.collectIsDraggedAsState()
    var lastUserDragMs by remember(listState) { mutableLongStateOf(0L) }
    // The line the list last followed. Only a single step forward from it is a line change; a seek or a tap is not.
    var followedLine by remember(listState) { mutableIntStateOf(-1) }

    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction) lastUserDragMs = uptimeMillis()
        }
    }

    // The glide's frame loop runs only while the screen is resumed, so a backgrounded lyrics screen draws no frames.
    LaunchedEffect(settle, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { settle.runEachSettle() }
    }
    // A hand on the list ends a glide at once, so nothing moves under a finger.
    LaunchedEffect(dragged) {
        if (dragged) settle.clear()
    }

    LaunchedEffect(listState, activeIndex, lastUserDragMs) {
        val target = activeIndex
        if (target !in lines.indices) return@LaunchedEffect
        val stepped = followedLine >= 0 && target == followedLine + 1
        followedLine = target
        // The hold runs from the last touch. A finger or a fling still moving the list keeps follow waiting, so the list
        // is pulled back only once it has been idle for the whole hold.
        var wait = syncedLyricsAutoScrollDelayMs(uptimeMillis(), lastUserDragMs, AUTO_SCROLL_RESUME_MS)
        while (wait > 0L || dragged || listState.isScrollInProgress) {
            if (wait > 0L) {
                delay(wait)
            } else {
                snapshotFlow { dragged || listState.isScrollInProgress }.first { !it }
            }
            wait = syncedLyricsAutoScrollDelayMs(uptimeMillis(), lastUserDragMs, AUTO_SCROLL_RESUME_MS)
        }
        if (listState.isScrollInProgress) return@LaunchedEffect
        val alreadyAnchored = listState.firstVisibleItemIndex == target && listState.firstVisibleItemScrollOffset == 0
        if (alreadyAnchored) return@LaunchedEffect
        val firstFocus = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
        // A line change moves the list at once and lets the rows glide from where they were, so the change ripples
        // outward from the sung line. Every other move keeps the single animated scroll, and a seek never ripples.
        val glideFrom = if (stepped && !animationsDisabled && !dragged) listState.itemTopOrNull(target) else null
        if (glideFrom != null) {
            settle.start(target, glideFrom)
            listState.scrollToItem(target)
        } else {
            settle.clear()
            if (animationsDisabled || firstFocus) {
                listState.scrollToItem(target)
            } else {
                // A line at hand eases to the anchor on the fixed 350ms scroll; a far one keeps the
                // distance-covering animation.
                val top = listState.itemTopOrNull(target)
                if (top != null) {
                    val delta = top - listState.layoutInfo.beforeContentPadding
                    if (delta != 0) {
                        listState.animateScrollBy(
                            value = delta.toFloat(),
                            animationSpec = tween(AUTO_SCROLL_MS, easing = AUTO_SCROLL_EASE),
                        )
                        if (listState.itemTopOrNull(target) != listState.layoutInfo.beforeContentPadding) {
                            listState.scrollToItem(target)
                        }
                    }
                } else {
                    listState.animateScrollToItem(target)
                }
            }
        }
    }

    val bottomPadding = (viewportHeight - anchorOffset).coerceAtLeast(0.dp)
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(top = anchorOffset, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(LINE_SPACING),
        modifier = modifier,
    ) {
        itemsIndexed(lines) { index, line ->
            val distance = EnhancedLyricsMotion.distance(index, activeIndex)
            BasicSyncedLyricLine(
                line = line,
                index = index,
                isActive = index == activeIndex,
                depth = EnhancedLyricsMotion.depthOf(distance, reduceMotion = animationsDisabled),
                settle = settle,
                settleDelayMs = EnhancedLyricsMotion.staggerDelayMs(distance),
                interlude = interludes[index],
                currentPosition = currentPosition,
                blurAllowed = blurAllowed,
                onClick = {
                    // A tap is a seek, and it also resumes following at once, even inside the drag hold. Forgetting the
                    // followed line makes the next follow start fresh, so the jump does not glide.
                    followedLine = -1
                    lastUserDragMs = 0L
                    onLineClicked(line)
                },
                onLongClick = { onLinePressed(line) },
                textColor = textColor,
                normalLineTextStyle = normalLineTextStyle,
                accompanimentLineTextStyle = accompanimentLineTextStyle,
                phoneticTextStyle = phoneticTextStyle,
                showTranslation = showTranslation,
                showPhonetic = showPhonetic,
                animationsDisabled = animationsDisabled,
            )
        }
        if (credits != null && !credits.isEmpty) {
            item {
                EnhancedCreditsFooter(
                    credits = credits,
                    textColor = textColor,
                    style = phoneticTextStyle,
                )
            }
        }
    }
}

@Composable
private fun BasicSyncedLyricLine(
    line: ISyncedLine,
    index: Int,
    isActive: Boolean,
    depth: EnhancedDepth,
    settle: EnhancedLineSettle,
    settleDelayMs: Long,
    interlude: EnhancedInterlude?,
    currentPosition: () -> Int,
    blurAllowed: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    textColor: Color,
    normalLineTextStyle: TextStyle,
    accompanimentLineTextStyle: TextStyle,
    phoneticTextStyle: TextStyle,
    showTranslation: Boolean,
    showPhonetic: Boolean,
    animationsDisabled: Boolean,
) {
    val depthSpec =
        if (animationsDisabled) {
            snap<Float>()
        } else {
            spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
        }
    val lineAlpha by animateFloatAsState(
        targetValue = if (isActive) 1f else EnhancedLyricsMotion.INACTIVE_ALPHA,
        animationSpec = tween(durationMillis = if (animationsDisabled) 0 else ACTIVE_FADE_MS),
        label = "enhanced-line-alpha",
    )
    val depthAlpha by animateFloatAsState(depth.alpha, depthSpec, label = "enhanced-depth-alpha")
    val depthScale by animateFloatAsState(depth.scale, depthSpec, label = "enhanced-depth-scale")
    // The distance veil is a whole-row soften, not a motion: it is read straight from the row's
    // depth instead of being animated. `Modifier.blur` builds a RenderEffect for the radius it is
    // given, so an animated radius rebuilt one effect per row per frame for the whole length of a
    // line change — the construct that made ArchiveTune's sweep read as 30 fps on a 60 Hz panel.
    // The veil still arrives with the line change (depth is part of the row's state) and still
    // lifts while the user scrolls or reads the sung line.
    val depthBlur = if (blurAllowed) depth.blurDp else 0f
    // The quick pop the sung line takes on activation; reduced motion keeps the line's size.
    val activePop by animateFloatAsState(
        targetValue = if (isActive && !animationsDisabled) ACTIVE_POP_SCALE else 1f,
        animationSpec = if (animationsDisabled) snap() else tween(ACTIVE_POP_MS),
        label = "enhanced-active-pop",
    )
    val karaoke = line as? KaraokeLine
    val endAligned = karaoke?.alignment == KaraokeAlignment.End
    val horizontal = if (endAligned) Alignment.End else Alignment.Start
    val textAlign = if (endAligned) TextAlign.End else TextAlign.Start
    // A line that answers the lead voice — a line of background vocals, or the document's second
    // voice — draws as the smaller secondary line with its own timing, not as another lead line.
    val secondary = line is KaraokeLine.AccompanimentKaraokeLine
    val lineStyle = if (secondary) accompanimentLineTextStyle else normalLineTextStyle
    // A word sweep needs real per-word spans. A line-synced row carries a KaraokeLine only to hang its
    // reading on, and every syllable in it is a peg at the line's own start (see buildAlternateLineSyncedLrcLine):
    // sweeping those lights the whole row at one instant and drags it through a completion lift it never
    // earned. Those rows keep the line highlight alone — the row's own fade and pop — which is all their
    // timing supports.
    val swept = line.hasWordTiming()
    val lineColor = if (secondary) textColor.copy(alpha = textColor.alpha * SECONDARY_LINE_ALPHA) else textColor
    Column(
        horizontalAlignment = horizontal,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(horizontal = LYRIC_ROW_SIDE_PADDING, vertical = LYRIC_ROW_VERTICAL_PADDING)
                // The scale grows from the aligned edge so a start-aligned line does not drift sideways. Scale, fade and
                // the glide are read in the draw phase, so a frame of them does not recompose the row.
                .graphicsLayer {
                    scaleX = depthScale * activePop
                    scaleY = depthScale * activePop
                    alpha = lineAlpha * depthAlpha
                    transformOrigin = TransformOrigin(if (endAligned) 1f else 0f, 0.5f)
                    translationY = settle.offsetPx(index, settleDelayMs)
                }.then(
                    if (depthBlur > EnhancedLyricsMotion.BLUR_VISIBLE_DP) {
                        Modifier.blur(depthBlur.dp, BlurredEdgeTreatment.Unbounded)
                    } else {
                        Modifier
                    },
                ),
    ) {
        interlude?.let {
            EnhancedInterludeDots(
                interlude = it,
                currentPosition = currentPosition,
                color = textColor,
                reduceMotion = animationsDisabled,
            )
        }
        if (showPhonetic && karaoke != null) {
            val phonetic =
                (karaoke as? KaraokeLine.MainKaraokeLine)?.phonetic?.takeIf { it.isNotBlank() }
                    ?: karaoke.syllables
                        .mapNotNull { it.phonetic?.trim() }
                        .filter { it.isNotEmpty() }
                        .joinToString(" ")
            if (phonetic.isNotEmpty()) {
                Text(text = phonetic, style = phoneticTextStyle, color = textColor.copy(alpha = 0.75f), textAlign = textAlign)
            }
        }
        when {
            swept && isActive -> {
                EnhancedSweptLine(
                    syllables = karaoke!!.syllables,
                    style = lineStyle.copy(textAlign = textAlign),
                    textColor = lineColor,
                    reduceMotion = animationsDisabled,
                    currentPosition = currentPosition,
                )
            }

            karaoke != null -> {
                Text(
                    text = karaoke.syllables.joinSyllableContents(),
                    style = lineStyle,
                    color = lineColor,
                    textAlign = textAlign,
                )
            }

            line is SyncedLine -> {
                Text(text = line.content, style = lineStyle, color = lineColor, textAlign = textAlign)
            }
        }
        (karaoke as? KaraokeLine.MainKaraokeLine)?.accompanimentLines?.forEach { accompaniment ->
            val accompanimentLine = accompaniment as? KaraokeLine
            val accompanimentSyllables = accompanimentLine?.syllables.orEmpty()
            val accompanimentText = accompanimentSyllables.joinSyllableContents()
            when {
                accompanimentText.isBlank() -> {
                    Unit
                }

                // Background vocals carry their own word times, so on the sung row they sweep and lift over
                // their own spans like the main voice instead of sitting as plain text.
                isActive && accompanimentLine?.hasWordTiming() == true -> {
                    EnhancedSweptLine(
                        syllables = accompanimentSyllables,
                        style = accompanimentLineTextStyle.copy(textAlign = textAlign),
                        textColor = textColor.copy(alpha = textColor.alpha * SECONDARY_LINE_ALPHA),
                        reduceMotion = animationsDisabled,
                        currentPosition = currentPosition,
                    )
                }

                else -> {
                    Text(
                        text = accompanimentText,
                        style = accompanimentLineTextStyle,
                        color = textColor.copy(alpha = textColor.alpha * SECONDARY_LINE_ALPHA),
                        textAlign = textAlign,
                    )
                }
            }
        }
        if (showTranslation) {
            TranslationStack(
                translation = karaoke?.translation ?: (line as? SyncedLine)?.translation,
                textColor = textColor,
                phoneticTextStyle = phoneticTextStyle,
                isActive = isActive,
                reduceMotion = animationsDisabled,
            )
        }
    }
}

/** Where the row starts in the viewport now, or null while it is not laid out. */
private fun LazyListState.itemTopOrNull(index: Int): Int? = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }?.offset

private const val AUTO_SCROLL_RESUME_MS = 4_500L
private const val AUTO_SCROLL_MS = 280
private const val ACTIVE_POP_MS = 100
private const val ACTIVE_POP_SCALE = 1.05f

/** How long the lit row takes to reach full strength when the line changes. */
private const val ACTIVE_FADE_MS = 180

/** How much a secondary line — background vocals or the second voice — gives up to the lead line. */
private const val SECONDARY_LINE_ALPHA = 0.6f

/** The one animated scroll speed of a line change: a fixed ease-in-out over [AUTO_SCROLL_MS]. */
private val AUTO_SCROLL_EASE = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)

/**
 * The gap between two lyric lines. It is the spacing *plus* twice the row's vertical padding, because a
 * row's padding is what actually separates its text from the next line's: 2 + 4 + 4 = 10 dp, against the
 * 16 dp the maintainer called too airy. The list's own side inset (the pane's) is not repeated here, so
 * the rows are 12 dp in from a 16 dp pane rather than 24 dp inside a 24 dp pane.
 */
private val LINE_SPACING = 2.dp
private val LYRIC_ROW_VERTICAL_PADDING = 4.dp
private val LYRIC_ROW_SIDE_PADDING = 12.dp

/** The mark a machine-made translation carries. */
private const val AUTO_CREATED_MARK = "✦ "

/**
 * The credits block at the end of the list: the songwriters the document names, and the badge a
 * machine-made translation or transliteration earns, both dim and small under the last line.
 */
@Composable
private fun EnhancedCreditsFooter(
    credits: LyricsCredits,
    textColor: Color,
    style: TextStyle,
) {
    if (credits.isEmpty) return
    val autoCreated = credits.translationAutoCreated || credits.transliterationAutoCreated
    Column(
        Modifier.fillMaxWidth().padding(horizontal = LYRIC_ROW_SIDE_PADDING, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (credits.songwriters.isNotEmpty()) {
            Text(
                text = stringResource(Res.string.lyrics_written_by, credits.songwriters.joinToString(", ")),
                style = style,
                color = textColor.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
            )
        }
        if (autoCreated) {
            Text(
                text = AUTO_CREATED_MARK + stringResource(Res.string.lyrics_auto_created),
                style = style,
                color = textColor.copy(alpha = 0.5f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

private val uptimeOrigin = TimeSource.Monotonic.markNow()

/** Milliseconds since this renderer was first used; only differences between two readings are meaningful. */
private fun uptimeMillis(): Long = uptimeOrigin.elapsedNow().inWholeMilliseconds
