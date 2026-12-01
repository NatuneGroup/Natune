/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * The action row under the hero of Natune's artist and playlist screens: a round shuffle button,
 * the wide Play pill, a round add or added toggle, and any extra round actions. Kotlin
 * Multiplatform port for Natune.
 */

package com.metrolist.shared.ui.natune.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_download
import com.metrolist.shared.generated.resources.cancel
import com.metrolist.shared.generated.resources.natune_add
import com.metrolist.shared.generated.resources.natune_done
import com.metrolist.shared.generated.resources.natune_download
import com.metrolist.shared.generated.resources.natune_offline
import com.metrolist.shared.generated.resources.natune_play
import com.metrolist.shared.generated.resources.natune_shuffle
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.remove_download
import com.metrolist.shared.generated.resources.shuffle
import com.metrolist.shared.ui.menu.MediaDownloadState
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val ContentMaxWidth = 720.dp
private val ActionSpacing = 12.dp
private val SecondaryActionSize = 52.dp
private val ExtraActionSize = 48.dp
private val MinPlayWidth = 112.dp

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NatuneMediaDetailPrimaryActions(
    isAdded: Boolean,
    contentColor: Color,
    contrastingColor: Color,
    addDescription: String,
    removeDescription: String,
    onShuffle: (() -> Unit)?,
    onPlay: (() -> Unit)?,
    onToggleAdd: (() -> Unit)?,
    modifier: Modifier = Modifier,
    additionalActions: (@Composable RowScope.(Color) -> Unit)? = null,
) {
    val secondaryColors =
        IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = contentColor.copy(alpha = 0.16f),
            contentColor = contentColor,
            disabledContainerColor = contentColor.copy(alpha = 0.08f),
            disabledContentColor = contentColor.copy(alpha = 0.38f),
        )
    val scrollState = rememberScrollState()
    val overflow = scrollState.maxValue
    val density = LocalDensity.current
    // Start with Play in view when the buttons do not all fit.
    LaunchedEffect(overflow) {
        if (overflow in 1 until Int.MAX_VALUE && scrollState.value == 0) {
            val small = with(density) { overflow.toDp() } < 80.dp
            scrollState.scrollTo(if (small) overflow else overflow / 2)
        }
    }
    BoxWithConstraints(modifier.fillMaxWidth().widthIn(max = ContentMaxWidth)) {
        val viewportWidth = maxWidth
        Row(Modifier.fillMaxWidth().horizontalScroll(scrollState)) {
            BalancedActions(rowScope = this, modifier = Modifier.widthIn(min = viewportWidth)) {
                onShuffle?.let { shuffle ->
                    RoundAction(
                        Res.drawable.natune_shuffle,
                        stringResource(Res.string.shuffle),
                        shuffle,
                        secondaryColors,
                        Modifier.layoutId(ActionSlot.Shuffle),
                    )
                }
                onPlay?.let { play ->
                    val height = ButtonDefaults.MediumContainerHeight
                    Button(
                        onClick = play,
                        shape = RoundedCornerShape(percent = 50),
                        colors = ButtonDefaults.buttonColors(containerColor = contentColor, contentColor = contrastingColor),
                        contentPadding = ButtonDefaults.contentPaddingFor(height, hasStartIcon = true),
                        modifier = Modifier.layoutId(ActionSlot.Play).heightIn(min = height),
                    ) {
                        Icon(painterResource(Res.drawable.natune_play), null, Modifier.size(ButtonDefaults.iconSizeFor(height)))
                        Spacer(Modifier.width(ButtonDefaults.iconSpacingFor(height)))
                        Text(
                            text = stringResource(Res.string.play),
                            style = ButtonDefaults.textStyleFor(height),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                        )
                    }
                }
                onToggleAdd?.let { toggle ->
                    RoundAction(
                        icon = if (isAdded) Res.drawable.natune_done else Res.drawable.natune_add,
                        description = if (isAdded) removeDescription else addDescription,
                        onClick = toggle,
                        colors = secondaryColors,
                        modifier = Modifier.layoutId(ActionSlot.ToggleAdd),
                    )
                }
                additionalActions?.invoke(this, contentColor)
            }
        }
    }
}

/**
 * Keeps the buttons centered as one group: half of the extra actions and shuffle sit left of Play,
 * add and the rest sit right of it. Play takes the space the round buttons leave; when that is too
 * narrow for its icon and label it keeps its own width, and the row scrolls.
 */
@Composable
private fun BalancedActions(
    rowScope: RowScope,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Layout(content = { rowScope.content() }, modifier = modifier) { measurables, constraints ->
        val spacing = ActionSpacing.roundToPx()
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val playMeasurable = measurables.firstOrNull { it.layoutId == ActionSlot.Play }
        val round = measurables.filter { it !== playMeasurable }.map { it.layoutId to it.measure(loose) }
        val extras = round.filter { (slot, _) -> slot != ActionSlot.Shuffle && slot != ActionSlot.ToggleAdd }.map { it.second }
        val shuffle = round.filter { (slot, _) -> slot == ActionSlot.Shuffle }.map { it.second }
        val toggleAdd = round.filter { (slot, _) -> slot == ActionSlot.ToggleAdd }.map { it.second }
        val left = extras.take(extras.size / 2) + shuffle
        val right = toggleAdd + extras.drop(extras.size / 2)
        val roundWidth = round.sumOf { (_, placeable) -> placeable.width + spacing }
        val playSpace = constraints.minWidth - roundWidth
        val play =
            playMeasurable?.measure(if (playSpace >= MinPlayWidth.roundToPx()) loose.copy(maxWidth = playSpace) else loose)
        val ordered = left + listOfNotNull(play) + right
        val contentWidth = ordered.sumOf { it.width } + spacing * (ordered.size - 1).coerceAtLeast(0)
        val width = contentWidth.coerceAtLeast(constraints.minWidth)
        val height = ordered.maxOfOrNull { it.height } ?: 0
        layout(width, height) {
            var x = (width - contentWidth) / 2
            ordered.forEach { placeable ->
                placeable.placeRelative(x, (height - placeable.height) / 2)
                x += placeable.width + spacing
            }
        }
    }
}

private enum class ActionSlot { Shuffle, Play, ToggleAdd }

@Composable
private fun RoundAction(
    icon: DrawableResource,
    description: String,
    onClick: () -> Unit,
    colors: IconButtonColors,
    modifier: Modifier = Modifier,
    size: Dp = SecondaryActionSize,
) {
    FilledTonalIconButton(onClick = onClick, shape = CircleShape, colors = colors, modifier = modifier.size(size)) {
        Icon(painterResource(icon), description, Modifier.size(22.dp))
    }
}

/** A round extra action in the colors the primary actions pass to their extras. */
@Composable
fun NatuneMediaDetailIconAction(
    icon: DrawableResource,
    description: String,
    contentColor: Color,
    onClick: () -> Unit,
) {
    RoundAction(
        icon = icon,
        description = description,
        onClick = onClick,
        colors =
            IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = contentColor.copy(alpha = 0.16f),
                contentColor = contentColor,
            ),
        size = ExtraActionSize,
    )
}

/** What the header's download button shows and does. */
class NatuneMediaDetailDownload(
    val state: MediaDownloadState,
    val progress: Float = 0f,
    val onClick: () -> Unit,
)

@Composable
fun NatuneMediaDetailDownloadAction(
    download: NatuneMediaDetailDownload,
    contentColor: Color,
) {
    if (download.state != MediaDownloadState.DOWNLOADING) {
        val downloaded = download.state == MediaDownloadState.DOWNLOADED
        NatuneMediaDetailIconAction(
            icon = if (downloaded) Res.drawable.natune_offline else Res.drawable.natune_download,
            description = stringResource(if (downloaded) Res.string.remove_download else Res.string.action_download),
            contentColor = contentColor,
            onClick = download.onClick,
        )
        return
    }
    FilledTonalIconButton(
        onClick = download.onClick,
        shape = CircleShape,
        colors =
            IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = contentColor.copy(alpha = 0.16f),
                contentColor = contentColor,
            ),
        modifier = Modifier.size(ExtraActionSize),
    ) {
        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { download.progress },
                modifier = Modifier.size(36.dp),
                color = contentColor,
                trackColor = contentColor.copy(alpha = 0.24f),
                strokeWidth = 3.dp,
            )
            Icon(painterResource(Res.drawable.natune_download), stringResource(Res.string.cancel), Modifier.size(18.dp))
        }
    }
}
