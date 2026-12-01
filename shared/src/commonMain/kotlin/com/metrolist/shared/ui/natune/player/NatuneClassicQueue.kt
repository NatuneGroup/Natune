/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * The queue sheet the classic and numbered styles open: a drag strip, the playing song with its like
 * and close buttons, and the in-place queue (infinite, repeat and sleep pills, lockable reorder,
 * swipe to remove) beneath. Styles with a queue of their own keep it. Kotlin Multiplatform port for
 * Natune.
 */

package com.metrolist.shared.ui.natune.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_like
import com.metrolist.shared.generated.resources.close
import com.metrolist.shared.generated.resources.natune_close
import com.metrolist.shared.generated.resources.natune_player_favorite
import com.metrolist.shared.generated.resources.natune_player_favorite_border
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.natune.kit.MarqueeText
import com.metrolist.shared.ui.natune.kit.NatunePlayerScope
import com.metrolist.shared.ui.natune.kit.PlayerControlKind
import com.metrolist.shared.ui.natune.kit.playerControlMotion
import com.metrolist.shared.ui.natune.player.applemusic.AppleMusicQueueSheet
import com.metrolist.shared.ui.navigation.NavigationBackHandler
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
private val SheetColor = Color(0xFF101012)

@Composable
internal fun NatuneClassicQueueOverlay(
    scope: NatunePlayerScope,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationBackHandler(enabled = true, onBack = onClose)
    Box(modifier = modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f))) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(top = 8.dp)
                    .clip(SheetShape)
                    .background(SheetColor),
        ) {
            Box(
                Modifier.fillMaxWidth().clickable(onClick = onClose).padding(top = 8.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .width(48.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(2.5.dp))
                        .background(Color.White.copy(alpha = 0.4f)),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AsyncImage(
                    url = scope.artworkUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.06f)),
                )
                Column(modifier = Modifier.weight(1f)) {
                    MarqueeText(
                        text = scope.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = scope.artistNames,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.6f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = scope.actions.toggleLike, modifier = Modifier.size(40.dp)) {
                    Icon(
                        painter =
                            painterResource(
                                if (scope.isLiked) Res.drawable.natune_player_favorite else Res.drawable.natune_player_favorite_border,
                            ),
                        contentDescription = stringResource(Res.string.action_like),
                        tint = if (scope.isLiked) MaterialTheme.colorScheme.primary else Color.White,
                        modifier = Modifier.size(24.dp).playerControlMotion(PlayerControlKind.Like, scope.isLiked),
                    )
                }
                IconButton(onClick = onClose, modifier = Modifier.size(40.dp)) {
                    Icon(
                        painterResource(Res.drawable.natune_close),
                        stringResource(Res.string.close),
                        Modifier.size(20.dp),
                        tint = Color.White.copy(alpha = 0.7f),
                    )
                }
            }
            AppleMusicQueueSheet(scope = scope, onClose = onClose, modifier = Modifier.weight(1f).fillMaxWidth())
        }
    }
}
