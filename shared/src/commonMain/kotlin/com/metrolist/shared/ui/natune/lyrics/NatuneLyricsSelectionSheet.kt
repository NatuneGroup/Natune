/*
 * Natune (2026)
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.lyrics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.cancel
import com.metrolist.shared.generated.resources.close
import com.metrolist.shared.generated.resources.lyrics_share_limit
import com.metrolist.shared.generated.resources.lyrics_share_selected_count
import com.metrolist.shared.generated.resources.natune_player_share
import com.metrolist.shared.generated.resources.share_selected
import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.ui.components.lyrics.LYRICS_SHARE_LINE_LIMIT
import com.metrolist.shared.ui.components.lyrics.LyricsSelectionState
import com.metrolist.shared.ui.components.lyrics.selectedLyricsText
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Natune's line picker: long-pressing a line opens it, and the chosen lines go to the share dialog. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NatuneLyricsSelectionSheet(
    lyrics: List<LyricsEntry>,
    selection: LyricsSelectionState,
    onShare: (String) -> Unit,
) {
    val lines = remember(lyrics) { lyrics.withIndex().filter { it.value.text.isNotBlank() } }
    val selected = selection.selectedIndices
    val listState =
        rememberLazyListState(
            initialFirstVisibleItemIndex = remember(lines) { lines.indexOfFirst { it.index in selected }.coerceAtLeast(0) },
        )
    ModalBottomSheet(
        onDismissRequest = selection::clear,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        Column(Modifier.fillMaxWidth().heightIn(max = 560.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.share_selected),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = stringResource(Res.string.lyrics_share_selected_count, selected.size, LYRICS_SHARE_LINE_LIMIT),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (selection.limitReached) {
                        Text(
                            text = stringResource(Res.string.lyrics_share_limit, LYRICS_SHARE_LINE_LIMIT),
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
                        )
                    }
                }
                TextButton(onClick = selection::clear) { Text(stringResource(Res.string.close)) }
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(lines, key = { it.index }) { line ->
                    SelectionLine(line.value.text.trim(), line.index in selected) { selection.toggle(line.index) }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = selection::clear) { Text(stringResource(Res.string.cancel)) }
                Button(
                    onClick = {
                        val text = selectedLyricsText(lyrics, selected)
                        selection.clear()
                        if (text.isNotBlank()) onShare(text)
                    },
                    enabled = selected.isNotEmpty(),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                ) {
                    Icon(painterResource(Res.drawable.natune_player_share), null, Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(Res.string.share_selected))
                }
            }
        }
    }
}

@Composable
private fun SelectionLine(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = if (selected) colors.primaryContainer else colors.surfaceVariant),
        modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 18.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.headlineSmall,
                color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
        }
    }
}
