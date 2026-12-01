/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * Natune's mini player row: a round cover inside a wavy progress ring, the title and artist, and
 * previous, play / pause and next. Kotlin Multiplatform port for Natune; the container, swipe and
 * background around it belong to the host mini player.
 */

package com.metrolist.shared.ui.natune.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.natune_player_pause
import com.metrolist.shared.generated.resources.natune_player_play
import com.metrolist.shared.generated.resources.natune_player_skip_next
import com.metrolist.shared.generated.resources.natune_player_skip_previous
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.previous
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.natune.kit.MarqueeText
import com.metrolist.shared.ui.natune.kit.PlayerControlKind
import com.metrolist.shared.ui.natune.kit.playerPressFeedback
import com.metrolist.shared.ui.natune.kit.rememberPlayerControlMotion
import com.metrolist.shared.ui.natune.navigation.LocalCompactBottomBar
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The colors the mini player row draws with. */
@Immutable
class NatuneMiniPlayerColors(
    val title: Color,
    val secondary: Color,
    val progress: Color,
    val progressTrack: Color,
    val artworkContainer: Color,
    val artworkBorder: Color,
    val primaryButtonContainer: Color,
    val primaryButtonIcon: Color,
    val secondaryButtonContainer: Color,
    val buttonIcon: Color,
    val disabledButtonIcon: Color,
)

/** Colors for a mini player drawn over the theme surface, or over artwork when [onArtwork] is set. */
@Composable
fun rememberNatuneMiniPlayerColors(onArtwork: Boolean): NatuneMiniPlayerColors {
    val scheme = MaterialTheme.colorScheme
    return remember(onArtwork, scheme) {
        if (onArtwork) {
            NatuneMiniPlayerColors(
                title = Color.White,
                secondary = Color.White.copy(alpha = 0.72f),
                progress = Color.White,
                progressTrack = Color.White.copy(alpha = 0.24f),
                artworkContainer = Color.White.copy(alpha = 0.14f),
                artworkBorder = Color.White.copy(alpha = 0.22f),
                primaryButtonContainer = Color.White.copy(alpha = 0.92f),
                primaryButtonIcon = Color.Black,
                secondaryButtonContainer = Color.Black.copy(alpha = 0.22f),
                buttonIcon = Color.White,
                disabledButtonIcon = Color.White.copy(alpha = 0.38f),
            )
        } else {
            NatuneMiniPlayerColors(
                title = scheme.onSurface,
                secondary = scheme.onSurfaceVariant,
                progress = scheme.primary,
                progressTrack = scheme.outline.copy(alpha = 0.18f),
                artworkContainer = scheme.surfaceVariant,
                artworkBorder = scheme.outline.copy(alpha = 0.2f),
                primaryButtonContainer = scheme.primary,
                primaryButtonIcon = scheme.onPrimary,
                secondaryButtonContainer = scheme.surfaceContainerHighest,
                buttonIcon = scheme.onSurface,
                disabledButtonIcon = scheme.onSurface.copy(alpha = 0.38f),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NatuneMiniPlayerContent(
    title: String,
    artists: String,
    artworkUrl: String?,
    isPlaying: Boolean,
    isLoading: Boolean,
    progress: () -> Float,
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    colors: NatuneMiniPlayerColors,
    modifier: Modifier = Modifier,
    compact: Boolean = LocalCompactBottomBar.current?.compact == true,
    showSkipButtons: Boolean = !compact || LocalCompactBottomBar.current?.hasEndButton != true,
) {
    Row(
        modifier =
            modifier.fillMaxSize().then(
                if (compact) {
                    Modifier.padding(start = 8.dp, end = 4.dp, top = 10.dp, bottom = 10.dp)
                } else {
                    Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                },
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MiniArtwork(artworkUrl, progress, isLoading, colors, compact)
        Column(
            modifier = Modifier.weight(1f).padding(horizontal = if (compact) 6.dp else 10.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            MarqueeText(
                text = title,
                style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.title,
                modifier = Modifier.fillMaxWidth(),
            )
            if (artists.isNotBlank()) {
                MarqueeText(
                    text = artists,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondary,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        val playMotion = rememberPlayerControlMotion(PlayerControlKind.PlayPause, isPlaying)
        val previousMotion = rememberPlayerControlMotion(PlayerControlKind.Previous)
        val nextMotion = rememberPlayerControlMotion(PlayerControlKind.Next)
        Row(horizontalArrangement = Arrangement.spacedBy(if (compact) 1.dp else 4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (showSkipButtons) {
                TransportButton(
                    icon = Res.drawable.natune_player_skip_previous,
                    description = stringResource(Res.string.previous),
                    enabled = canSkipPrevious,
                    primary = false,
                    compact = compact,
                    colors = colors,
                    onClick = {
                        previousMotion.tap()
                        onPrevious()
                    },
                    iconModifier = previousMotion.modifier,
                )
            }
            TransportButton(
                icon = if (isPlaying) Res.drawable.natune_player_pause else Res.drawable.natune_player_play,
                description = stringResource(if (isPlaying) Res.string.pause else Res.string.play),
                enabled = true,
                primary = true,
                compact = compact,
                colors = colors,
                onClick = {
                    playMotion.tap()
                    onPlayPause()
                },
                iconModifier = playMotion.modifier,
            )
            if (showSkipButtons) {
                TransportButton(
                    icon = Res.drawable.natune_player_skip_next,
                    description = stringResource(Res.string.next),
                    enabled = canSkipNext,
                    primary = false,
                    compact = compact,
                    colors = colors,
                    onClick = {
                        nextMotion.tap()
                        onNext()
                    },
                    iconModifier = nextMotion.modifier,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MiniArtwork(
    artworkUrl: String?,
    progress: () -> Float,
    isLoading: Boolean,
    colors: NatuneMiniPlayerColors,
    compact: Boolean,
) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(if (compact) 44.dp else 52.dp)) {
        if (isLoading) {
            CircularWavyProgressIndicator(modifier = Modifier.fillMaxSize(), color = colors.progress, trackColor = colors.progressTrack)
        } else {
            CircularWavyProgressIndicator(
                progress = progress,
                modifier = Modifier.fillMaxSize(),
                color = colors.progress,
                trackColor = colors.progressTrack,
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .size(if (compact) 34.dp else 42.dp)
                    .clip(CircleShape)
                    .background(colors.artworkContainer)
                    .border(width = 1.dp, color = colors.artworkBorder, shape = CircleShape),
        ) {
            AsyncImage(url = artworkUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TransportButton(
    icon: DrawableResource,
    description: String,
    enabled: Boolean,
    primary: Boolean,
    compact: Boolean,
    colors: NatuneMiniPlayerColors,
    onClick: () -> Unit,
    iconModifier: Modifier,
) {
    val buttonColors =
        IconButtonDefaults.iconButtonColors(
            containerColor = if (primary) colors.primaryButtonContainer else colors.secondaryButtonContainer,
            contentColor = if (primary) colors.primaryButtonIcon else colors.buttonIcon,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = colors.disabledButtonIcon,
        )
    val iconSize =
        when {
            primary && compact -> 20.dp
            primary -> 24.dp
            compact -> 17.dp
            else -> 20.dp
        }
    val size = if (compact) 40.dp else 48.dp
    val content: @Composable () -> Unit = {
        Icon(painterResource(icon), description, Modifier.size(iconSize).then(iconModifier))
    }
    if (primary) {
        FilledIconButton(
            onClick = onClick,
            shapes = IconButtonDefaults.shapes(),
            modifier =
                Modifier
                    .size(
                        size,
                    ).playerPressFeedback(),
            enabled = enabled,
            colors = buttonColors,
            content = {
                content()
            },
        )
    } else {
        IconButton(
            onClick = onClick,
            shapes = IconButtonDefaults.shapes(),
            modifier =
                Modifier
                    .size(
                        size,
                    ).playerPressFeedback(),
            enabled = enabled,
            colors = buttonColors,
            content = {
                content()
            },
        )
    }
}
