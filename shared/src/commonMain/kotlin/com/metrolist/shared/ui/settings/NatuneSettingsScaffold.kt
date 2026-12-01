/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * Shared port of YumaPlayer's YumaSettingsScaffold and HeaderHazeBackdrop.
 */

package com.metrolist.shared.ui.settings

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.back
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.natune.navigation.NavigationBarBackdrop
import com.metrolist.shared.ui.natune.navigation.recordNavigationBarBackdrop
import com.metrolist.shared.ui.natune.navigation.rememberNavigationBarBackdrop
import com.metrolist.shared.ui.theme.rememberReducedMotion
import org.jetbrains.compose.resources.stringResource

private val HeaderHeight = 64.dp
private val HeaderFadeFeather = 14.dp
private val HeaderScrollThreshold = 48.dp
private val HeaderBlurRadius = 24.dp
private const val HEADER_TINT_ALPHA = 0.55f
private const val HEADER_PURE_BLACK_TINT_ALPHA = 0.65f

/** How far the header has faded in: none at the top of the list, fully after 48dp. */
@Composable
fun rememberSettingsHeaderProgress(listState: LazyListState): () -> Float {
    val threshold = with(LocalDensity.current) { HeaderScrollThreshold.toPx() }
    return remember(listState, threshold) {
        {
            if (listState.firstVisibleItemIndex > 0) {
                1f
            } else {
                (listState.firstVisibleItemScrollOffset / threshold).coerceIn(0f, 1f)
            }
        }
    }
}

@Composable
fun rememberSettingsHeaderProgress(scrollState: ScrollState): () -> Float {
    val threshold = with(LocalDensity.current) { HeaderScrollThreshold.toPx() }
    return remember(scrollState, threshold) { { (scrollState.value / threshold).coerceIn(0f, 1f) } }
}

/**
 * YumaPlayer's settings page: a compact title over the content, which scrolls behind it and frosts.
 * The content must use the given top padding inside its scroll container.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NatuneSettingsScaffold(
    title: @Composable () -> Unit,
    progress: () -> Float,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.settingsPageColor(),
    floatingActionButton: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val backdrop = rememberNavigationBarBackdrop(active = showHeader && !rememberReducedMotion())
    val headerHeight = HeaderHeight + WindowInsets.systemBars.asPaddingValues().calculateTopPadding()
    Scaffold(
        modifier = modifier,
        containerColor = containerColor,
        contentWindowInsets = WindowInsets(0),
        floatingActionButton = floatingActionButton,
        snackbarHost = snackbarHost,
        topBar = {
            if (showHeader) {
                Box {
                    SettingsHeaderBackdrop(
                        progress = progress,
                        backdrop = backdrop,
                        surface = containerColor,
                        height = headerHeight + HeaderFadeFeather,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                    TopAppBar(
                        title = title,
                        navigationIcon = navigationIcon,
                        actions = actions,
                        colors =
                            TopAppBarDefaults.topAppBarColors(
                                containerColor = Color.Transparent,
                                scrolledContainerColor = Color.Transparent,
                            ),
                    )
                }
            }
        },
    ) {
        // The backdrop is measured from the header, so the page is recorded with its background.
        Box(Modifier.fillMaxSize().recordNavigationBarBackdrop(backdrop).background(containerColor)) {
            content(PaddingValues(top = if (showHeader) headerHeight else 0.dp))
        }
    }
}

/** YumaPlayer's 36dp round back button. */
@Composable
fun NatuneSettingsBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .padding(start = 16.dp)
                .size(36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = natuneRowIndication(),
                    role = Role.Button,
                    onClick = onClick,
                ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = MetrolistIcons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(Res.string.back),
            modifier = Modifier.size(22.dp),
            tint = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun SettingsHeaderBackdrop(
    progress: () -> Float,
    backdrop: NavigationBarBackdrop?,
    surface: Color,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val area = modifier.fillMaxWidth().height(height)
    if (backdrop == null) {
        Box(
            area.background(
                Brush.verticalGradient(
                    listOf(
                        surface.copy(alpha = 0.95f),
                        surface.copy(alpha = 0.85f),
                        surface.copy(alpha = 0.6f),
                        Color.Transparent,
                    ),
                ),
            ),
        )
        return
    }
    var positionInRoot by remember { mutableStateOf(Offset.Zero) }
    val blurRadius = with(LocalDensity.current) { HeaderBlurRadius.toPx() }
    val tintAlpha = if (surface == Color.Black) HEADER_PURE_BLACK_TINT_ALPHA else HEADER_TINT_ALPHA
    Box(area.graphicsLayer { alpha = progress() }) {
        Box(
            Modifier
                .matchParentSize()
                .onGloballyPositioned { positionInRoot = it.positionInRoot() }
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush =
                            Brush.verticalGradient(
                                0f to Color.Black,
                                0.65f to Color.Black.copy(alpha = 0.8f),
                                1f to Color.Transparent,
                            ),
                        blendMode = BlendMode.DstIn,
                    )
                },
        ) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        renderEffect = BlurEffect(blurRadius, blurRadius, TileMode.Clamp)
                        clip = true
                    }.drawBehind {
                        val offset = backdrop.contentOffsetInRoot - positionInRoot
                        translate(offset.x, offset.y) { drawLayer(backdrop.layer) }
                    },
            )
            Box(Modifier.matchParentSize().background(surface.copy(alpha = tintAlpha)))
        }
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            surface.copy(alpha = 0.75f),
                            surface.copy(alpha = 0.50f),
                            surface.copy(alpha = 0.20f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )
    }
}
