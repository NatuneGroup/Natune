/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * The hero of Natune's playlist screen: the artwork fills a tall block and fades into the page, with
 * the title, the author, the song count and the action row centered at its foot. Kotlin Multiplatform
 * port for Natune.
 */

package com.metrolist.shared.ui.natune.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.cancel
import com.metrolist.shared.generated.resources.remove_from_library_confirm
import com.metrolist.shared.ui.components.AlertDialog
import com.metrolist.shared.ui.components.images.AsyncImage
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val HeroMinHeight = 560.dp
private val HorizontalPadding = 24.dp
private val ContentMaxWidth = 720.dp
private val AppBarHeight = 64.dp

@Composable
fun NatuneMediaDetailHero(
    title: String,
    thumbnailUrl: String?,
    cover: DrawableResource?,
    isAdded: Boolean,
    addDescription: String,
    removeDescription: String,
    onShuffle: (() -> Unit)?,
    onPlay: (() -> Unit)?,
    onToggleAdd: (() -> Unit)?,
    modifier: Modifier = Modifier,
    fallbackIcon: @Composable (() -> Unit)? = null,
    subtitle: AnnotatedString? = null,
    metadata: String? = null,
    description: String? = null,
    additionalPrimaryActions: (@Composable RowScope.(Color) -> Unit)? = null,
) {
    val surface = MaterialTheme.colorScheme.surface
    val heroContentColor = if (surface.luminance() > 0.5f) MaterialTheme.colorScheme.onSurface else Color.White
    var confirmRemoval by remember { mutableStateOf(false) }
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = HeroMinHeight)
                .background(surface)
                .clipToBounds(),
    ) {
        when {
            cover != null -> {
                Image(painterResource(cover), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            }

            thumbnailUrl != null -> {
                AsyncImage(
                    url = thumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }

            else -> {
                Box(
                    Modifier.matchParentSize().background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    fallbackIcon?.invoke()
                }
            }
        }
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.42f),
                        0.18f to Color.Transparent,
                        0.42f to Color.Transparent,
                        0.72f to surface.copy(alpha = 0.78f),
                        1f to surface,
                    ),
                ),
        )
        Column(
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .widthIn(max = ContentMaxWidth)
                    .padding(start = HorizontalPadding, top = topInset + AppBarHeight + 96.dp, end = HorizontalPadding, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge.copy(lineHeight = 36.sp),
                color = heroContentColor,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.titleMedium.copy(lineHeight = 22.sp),
                    color = heroContentColor.copy(alpha = 0.82f),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            description?.takeIf(String::isNotBlank)?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                    color = heroContentColor.copy(alpha = 0.76f),
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            metadata?.takeIf(String::isNotBlank)?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelMedium,
                    color = heroContentColor.copy(alpha = 0.62f),
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                )
            }
            NatuneMediaDetailPrimaryActions(
                isAdded = isAdded,
                contentColor = heroContentColor,
                contrastingColor = surface,
                addDescription = addDescription,
                removeDescription = removeDescription,
                onShuffle = onShuffle,
                onPlay = onPlay,
                onToggleAdd =
                    onToggleAdd?.let { toggle ->
                        {
                            if (isAdded) {
                                confirmRemoval = true
                            } else {
                                toggle()
                            }
                        }
                    },
                additionalActions = additionalPrimaryActions,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
    if (confirmRemoval && onToggleAdd != null) {
        AlertDialog(
            onDismissRequest = { confirmRemoval = false },
            title = { Text(removeDescription) },
            text = { Text(stringResource(Res.string.remove_from_library_confirm, title)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmRemoval = false
                        onToggleAdd()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(removeDescription) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemoval = false }) { Text(stringResource(Res.string.cancel)) }
            },
        )
    }
}
