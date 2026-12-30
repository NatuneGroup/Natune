package com.metrolist.desktop.state.playback

import com.metrolist.shared.playback.automix.AutomixAnalyzer
import com.metrolist.shared.playback.automix.AutomixCache
import com.metrolist.shared.playback.automix.AutomixPcm
import com.metrolist.shared.playback.automix.AutomixPerformanceMode
import com.metrolist.shared.playback.automix.TrackAnalysis
import com.metrolist.shared.playback.ffmpeg.AudioDecoder
import com.metrolist.shared.playback.ffmpeg.DirectPlaybackCache
import com.metrolist.shared.utils.XdgUtils
import com.metrolist.shared.youtube.playback.PlaybackResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path.Companion.toPath
import java.io.File
import java.net.URI

internal class DesktopAutomixAnalyzer {
    private val directory = File(XdgUtils.getXdgCacheHome(), "metrolist/automix")
    private val analyzer = AutomixAnalyzer(FileSystem.SYSTEM, directory.absolutePath.toPath())

    suspend fun analyze(
        resource: PlaybackResource,
        durationMs: Long,
        mode: AutomixPerformanceMode,
    ): TrackAnalysis? =
        withContext(Dispatchers.IO) {
            if (resource.isLive || resource.hasVideo) return@withContext null
            val local =
                if (resource.networkUrl == null && !resource.isSabr) {
                    runCatching { if (resource.url.startsWith("file:")) File(URI(resource.url)) else File(resource.url) }
                        .getOrNull()
                        ?.takeIf(File::isFile)
                } else {
                    null
                }
            val revision =
                when {
                    local != null -> {
                        "${local.length()}:${local.lastModified()}"
                    }

                    (resource.isDirectFile || resource.isSabr) &&
                        resource.contentLengthBytes?.let { it <= MAX_CAPTURE_BYTES } != false -> {
                        val length = resource.contentLengthBytes ?: resource.sabrBootstrap?.contentLengthBytes
                        "${resource.itag}:$length:${resource.mimeType}:${resource.sourceStream?.source}:" +
                            "${resource.sabrBootstrap?.audioFormat?.lastModified}"
                    }

                    else -> {
                        return@withContext null
                    }
                }
            val source = if (resource.sourceStream != null) AutomixCache.sourceId(resource) else local?.absolutePath ?: resource.profileId
            analyzer.analyze(resource.videoId, source, revision, durationMs, mode) { pcm ->
                withContext(Dispatchers.IO) {
                    if (local != null) return@withContext decode(local, pcm)
                    if (!directory.isDirectory && !directory.mkdirs()) return@withContext false
                    val temporary = File.createTempFile("decode-", ".media", directory)
                    try {
                        DirectPlaybackCache.materializeForAnalysis(resource, temporary, MAX_CAPTURE_BYTES) && decode(temporary, pcm)
                    } finally {
                        temporary.delete()
                    }
                }
            }
        }

    private companion object {
        const val MAX_CAPTURE_BYTES = 64L * 1024 * 1024
    }

    private suspend fun decode(
        file: File,
        pcm: AutomixPcm,
    ): Boolean {
        val decoder = AudioDecoder(file.absolutePath)
        try {
            while (true) {
                currentCoroutineContext().ensureActive()
                val block = decoder.readPCMFrame() ?: return decoder.streamFailure == null
                if (!pcm.appendPcm16(block, block.size, decoder.audioChannels, decoder.sampleRate)) return false
            }
        } finally {
            decoder.close()
        }
    }
}
