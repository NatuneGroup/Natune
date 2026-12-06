package com.metrolist.shared.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.metrolist.shared.discord.DiscordRpcManager
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.devtools_discord_diagnostics
import com.metrolist.shared.generated.resources.devtools_discord_diagnostics_description
import com.metrolist.shared.generated.resources.devtools_stream_diagnostics_description
import com.metrolist.shared.generated.resources.discord_disconnected
import com.metrolist.shared.generated.resources.discord_status_authorized
import com.metrolist.shared.generated.resources.discord_status_authorizing
import com.metrolist.shared.generated.resources.display_codec_on_player
import com.metrolist.shared.generated.resources.stats_for_nerds
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.playback.LocalPlayerSession
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.natune.kit.StreamInfoContent
import com.metrolist.shared.youtube.playback.PlaybackResource
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.compose.resources.stringResource

@Composable
fun DevtoolsPlaybackDiagnostics(
    currentSong: StateFlow<SongItem?>? = LocalPlayerSession.current?.currentSong,
    playbackResource: StateFlow<PlaybackResource?>? = LocalPlayerSession.current?.currentPlaybackResource,
    playbackLoading: StateFlow<Boolean>? = LocalPlayerSession.current?.isPlaybackLoading,
) {
    val settings = Settings.shared
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(NatuneRowGap),
    ) {
        NatuneSwitchRow(
            title = stringResource(Res.string.display_codec_on_player),
            checked = settings.showCodecOnPlayer,
            first = true,
            onCheckedChange = { settings.showCodecOnPlayer = it },
        )
        NatuneSwitchRow(
            title = stringResource(Res.string.stats_for_nerds),
            description = stringResource(Res.string.devtools_stream_diagnostics_description),
            checked = settings.devtoolsShowNerdStats,
            last = !settings.devtoolsShowNerdStats,
            onCheckedChange = { settings.devtoolsShowNerdStats = it },
        )
        if (settings.devtoolsShowNerdStats) {
            val song = currentSong?.collectAsState()?.value
            val resource = playbackResource?.collectAsState()?.value?.takeIf { it.videoId == song?.id }
            val loading = playbackLoading?.collectAsState()?.value == true
            DiagnosticsPanel { StreamInfoContent(resource, loading) }
        }
        NatuneSwitchRow(
            title = stringResource(Res.string.devtools_discord_diagnostics),
            description = stringResource(Res.string.devtools_discord_diagnostics_description),
            checked = settings.devtoolsShowDiscordDebug,
            first = true,
            last = !settings.devtoolsShowDiscordDebug,
            onCheckedChange = { settings.devtoolsShowDiscordDebug = it },
        )
        if (settings.devtoolsShowDiscordDebug) {
            val connection = DiscordRpcManager.connectionStatus.collectAsState().value
            val errorType =
                DiscordRpcManager.lastError
                    .collectAsState()
                    .value
                    ?.type
            DiagnosticsPanel {
                val status =
                    when (connection) {
                        DiscordRpcManager.Status.Connected -> Res.string.discord_status_authorized
                        DiscordRpcManager.Status.Authorizing -> Res.string.discord_status_authorizing
                        DiscordRpcManager.Status.Disconnected -> Res.string.discord_disconnected
                    }
                Text(stringResource(status))
                errorType?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }
    }
}

@Composable
private fun DiagnosticsPanel(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            content()
        }
    }
}
