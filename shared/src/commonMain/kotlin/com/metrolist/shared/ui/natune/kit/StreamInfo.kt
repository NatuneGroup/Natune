package com.metrolist.shared.ui.natune.kit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.bitrate
import com.metrolist.shared.generated.resources.bitrate_value
import com.metrolist.shared.generated.resources.cached_audio
import com.metrolist.shared.generated.resources.client
import com.metrolist.shared.generated.resources.close
import com.metrolist.shared.generated.resources.codecs
import com.metrolist.shared.generated.resources.file_size
import com.metrolist.shared.generated.resources.local_file
import com.metrolist.shared.generated.resources.mime_type
import com.metrolist.shared.generated.resources.sample_rate
import com.metrolist.shared.generated.resources.sample_rate_value
import com.metrolist.shared.generated.resources.source
import com.metrolist.shared.generated.resources.stream_bit_depth
import com.metrolist.shared.generated.resources.stream_bit_depth_value
import com.metrolist.shared.generated.resources.stream_details
import com.metrolist.shared.generated.resources.stream_details_loading
import com.metrolist.shared.generated.resources.stream_details_unavailable
import com.metrolist.shared.generated.resources.youtube_music
import com.metrolist.shared.playback.LocalPlayerSession
import com.metrolist.shared.ui.components.AlertDialog
import com.metrolist.shared.ui.natune.menu.labelRes
import com.metrolist.shared.ui.utils.rememberFileSizeFormatter
import com.metrolist.shared.youtube.playback.PlaybackResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PlaybackResource.streamSourceName(): String =
    when {
        sourceStream != null -> stringResource(sourceStream.source.labelRes())
        profileId == "cached-audio" -> stringResource(Res.string.cached_audio)
        url.startsWith("file:") -> stringResource(Res.string.local_file)
        else -> stringResource(Res.string.youtube_music)
    }

@Composable
internal fun StreamInfoDialog(onDismiss: () -> Unit) {
    val session = LocalPlayerSession.current
    val song = session?.currentSong?.collectAsState()?.value
    val resource =
        session
            ?.currentPlaybackResource
            ?.collectAsState()
            ?.value
            ?.takeIf { it.videoId == song?.id }
    val loading = session?.isPlaybackLoading?.collectAsState()?.value == true
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.stream_details)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                StreamInfoContent(resource, loading)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.close)) }
        },
    )
}

@Composable
internal fun StreamInfoContent(
    resource: PlaybackResource?,
    loading: Boolean,
) {
    if (resource == null) {
        Text(stringResource(if (loading) Res.string.stream_details_loading else Res.string.stream_details_unavailable))
        return
    }
    val formatSize = rememberFileSizeFormatter()
    val direct = resource.sourceStream
    val rows =
        buildList {
            add(stringResource(Res.string.source) to resource.streamSourceName())
            resource.clientName.takeIf { it.isNotBlank() && it != "unknown" }?.let {
                add(stringResource(Res.string.client) to it)
            }
            resource.streamQuality()?.codec?.let {
                add(stringResource(Res.string.codecs) to it)
            }
            (direct?.mimeType ?: resource.mimeType)?.takeIf { it.isNotBlank() }?.let {
                add(stringResource(Res.string.mime_type) to it)
            }
            resource.bitrate?.takeIf { it > 0 }?.let {
                add(stringResource(Res.string.bitrate) to stringResource(Res.string.bitrate_value, it / 1000))
            }
            (resource.sampleRate ?: direct?.sampleRate)?.takeIf { it > 0 }?.let {
                add(stringResource(Res.string.sample_rate) to stringResource(Res.string.sample_rate_value, it))
            }
            direct?.bitDepth?.takeIf { it > 0 }?.let {
                add(stringResource(Res.string.stream_bit_depth) to stringResource(Res.string.stream_bit_depth_value, it))
            }
            resource.contentLengthBytes?.takeIf { it > 0L }?.let {
                add(stringResource(Res.string.file_size) to formatSize(it))
            }
        }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { (label, value) ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(label, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
            }
        }
    }
}
