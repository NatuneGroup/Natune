package com.metrolist.android.playback

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import com.metrolist.shared.playback.automix.AutomixAnalyzer
import com.metrolist.shared.playback.automix.AutomixCache
import com.metrolist.shared.playback.automix.AutomixPcm
import com.metrolist.shared.playback.automix.AutomixPerformanceMode
import com.metrolist.shared.playback.automix.TrackAnalysis
import com.metrolist.shared.playback.ffmpeg.DirectPlaybackCache
import com.metrolist.shared.youtube.playback.PlaybackResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path.Companion.toPath
import java.io.File

internal class AndroidAutomixAnalyzer(
    private val context: Context,
) {
    private val directory = File(context.cacheDir, "automix")
    private val analyzer = AutomixAnalyzer(FileSystem.SYSTEM, directory.absolutePath.toPath())

    suspend fun analyze(
        resource: PlaybackResource,
        durationMs: Long,
        mode: AutomixPerformanceMode,
    ): TrackAnalysis? =
        withContext(Dispatchers.IO) {
            if (resource.isLive || resource.hasVideo) return@withContext null
            val uri = Uri.parse(resource.url)
            val local = uri.takeIf { it.scheme == "file" || it.scheme == "content" }
            val file = local?.takeIf { it.scheme == "file" }?.path?.let(::File)
            val revision =
                when {
                    file != null -> {
                        "${file.length()}:${file.lastModified()}"
                    }

                    local != null -> {
                        return@withContext null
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
            val source = if (resource.sourceStream != null) AutomixCache.sourceId(resource) else local?.toString() ?: uri.host.orEmpty()
            analyzer.analyze(resource.videoId, source, revision, durationMs, mode) { pcm ->
                withContext(Dispatchers.IO) {
                    if (local != null) return@withContext decode(local, pcm)
                    if (!directory.isDirectory && !directory.mkdirs()) return@withContext false
                    val temporary = File.createTempFile("decode-", ".media", directory)
                    try {
                        DirectPlaybackCache.materializeForAnalysis(resource, temporary, MAX_CAPTURE_BYTES) &&
                            decode(Uri.fromFile(temporary), pcm)
                    } finally {
                        temporary.delete()
                    }
                }
            }
        }

    private suspend fun decode(
        uri: Uri,
        pcm: AutomixPcm,
    ): Boolean {
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, uri, null)
            val track =
                (0 until extractor.trackCount).firstOrNull { index ->
                    extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
                } ?: return false
            val format = extractor.getTrackFormat(track)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return false
            extractor.selectTrack(track)
            val codec = MediaCodec.createDecoderByType(mime)
            try {
                codec.configure(format, null, null, 0)
                codec.start()
                return readPcm(extractor, codec, pcm)
            } finally {
                codec.release()
            }
        } finally {
            extractor.release()
        }
    }

    private suspend fun readPcm(
        extractor: MediaExtractor,
        codec: MediaCodec,
        pcm: AutomixPcm,
    ): Boolean {
        val info = MediaCodec.BufferInfo()
        var pendingInput = true
        var buffer = ByteArray(0)
        while (true) {
            currentCoroutineContext().ensureActive()
            if (pendingInput) {
                val inputIndex = codec.dequeueInputBuffer(DECODE_WAIT_US)
                if (inputIndex >= 0) {
                    val input = codec.getInputBuffer(inputIndex) ?: return false
                    input.clear()
                    val size = extractor.readSampleData(input, 0)
                    if (size < 0) {
                        pendingInput = false
                        codec.queueInputBuffer(inputIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    } else {
                        codec.queueInputBuffer(inputIndex, 0, size, extractor.sampleTime.coerceAtLeast(0L), 0)
                        extractor.advance()
                    }
                }
            }
            val outputIndex = codec.dequeueOutputBuffer(info, DECODE_WAIT_US)
            if (outputIndex < 0) continue
            try {
                if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                    val output = codec.getOutputBuffer(outputIndex) ?: return false
                    val format = codec.getOutputFormat(outputIndex)
                    if (format.containsKey(MediaFormat.KEY_PCM_ENCODING) &&
                        format.getInteger(MediaFormat.KEY_PCM_ENCODING) != AudioFormat.ENCODING_PCM_16BIT
                    ) {
                        return false
                    }
                    if (buffer.size < info.size) buffer = ByteArray(info.size)
                    output.position(info.offset)
                    output.get(buffer, 0, info.size)
                    if (!pcm.appendPcm16(
                            buffer,
                            info.size,
                            format.getInteger(MediaFormat.KEY_CHANNEL_COUNT),
                            format.getInteger(MediaFormat.KEY_SAMPLE_RATE),
                        )
                    ) {
                        return false
                    }
                }
            } finally {
                codec.releaseOutputBuffer(outputIndex, false)
            }
            if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return true
        }
    }

    private companion object {
        const val MAX_CAPTURE_BYTES = 64L * 1024 * 1024
        const val DECODE_WAIT_US = 10_000L
    }
}
