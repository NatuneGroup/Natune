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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.back
import com.metrolist.shared.ui.icons.MetrolistIcons
import org.jetbrains.compose.resources.stringResource

private val HeaderHeight = 64.dp
private val HeaderScrollThreshold = 48.dp

/** Header color progress over the first 48 dp of scroll. */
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
 * A compact settings title that follows scroll using an opaque Material surface.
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
    val headerHeight = HeaderHeight + WindowInsets.systemBars.asPaddingValues().calculateTopPadding()
    val scrolledColor = MaterialTheme.colorScheme.surfaceContainer
    Scaffold(
        modifier = modifier,
        containerColor = containerColor,
        contentWindowInsets = WindowInsets(0),
        floatingActionButton = floatingActionButton,
        snackbarHost = snackbarHost,
        topBar = {
            if (showHeader) {
                TopAppBar(
                    title = title,
                    navigationIcon = navigationIcon,
                    actions = actions,
                    modifier = Modifier.drawBehind { drawRect(lerp(containerColor, scrolledColor, progress())) },
                    colors =
                        TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                            scrolledContainerColor = Color.Transparent,
                        ),
                )
            }
        },
    ) {
        Box(Modifier.fillMaxSize()) {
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
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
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
