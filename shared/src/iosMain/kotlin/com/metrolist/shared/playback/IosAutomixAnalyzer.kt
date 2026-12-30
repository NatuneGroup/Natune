package com.metrolist.shared.playback

import com.metrolist.shared.playback.automix.AutomixAnalyzer
import com.metrolist.shared.playback.automix.AutomixPerformanceMode
import com.metrolist.shared.playback.automix.TrackAnalysis
import com.metrolist.shared.state.GlobalYouTube
import com.metrolist.shared.storage.IosPlaybackCapture
import com.metrolist.shared.storage.downloadAudioWithRanges
import com.metrolist.shared.youtube.playback.PlaybackResource
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path.Companion.toPath
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSData
import platform.Foundation.NSFileHandle
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.Foundation.NSUserDomainMask
import platform.Foundation.closeFile
import platform.Foundation.create
import platform.Foundation.fileHandleForUpdatingAtPath
import platform.Foundation.seekToFileOffset
import platform.Foundation.writeData

@OptIn(ExperimentalForeignApi::class)
internal class IosAutomixAnalyzer {
    private val fs = FileSystem.SYSTEM
    private val directory by lazy {
        val caches = NSSearchPathForDirectoriesInDomains(NSCachesDirectory, NSUserDomainMask, true).first() as String
        "$caches/metrolist/automix".toPath()
    }
    private val analyzer by lazy { AutomixAnalyzer(fs, directory) }

    suspend fun analyze(
        resource: PlaybackResource,
        capture: IosPlaybackCapture?,
        durationMs: Long,
        mode: AutomixPerformanceMode,
    ): TrackAnalysis? =
        withContext(Dispatchers.IO) {
            if (resource.isLive || resource.hasVideo || resource.sourceStream != null) return@withContext null
            val url = NSURL.URLWithString(resource.url)
            val local = url?.takeIf { it.isFileURL() }?.path?.toPath()
            val revision =
                if (local != null) {
                    val info = fs.metadataOrNull(local)?.takeIf { it.isRegularFile } ?: return@withContext null
                    "${info.size}:${info.lastModifiedAtMillis}"
                } else {
                    if (!resource.isDirectFile && !resource.isSabr) return@withContext null
                    val length = resource.contentLengthBytes ?: resource.sabrBootstrap?.contentLengthBytes
                    if (length != null && length !in 1L..MAX_CAPTURE_BYTES) return@withContext null
                    "${resource.itag ?: resource.videoId}:$length:${resource.mimeType}:" +
                        "${resource.sabrBootstrap?.audioFormat?.lastModified ?: 0L}"
                }
            analyzer.analyze(resource.videoId, local?.toString() ?: resource.profileId, revision, durationMs, mode) { pcm ->
                withContext(Dispatchers.IO) {
                    val decode: suspend (String) -> Boolean = { fileUrl ->
                        readIosLocalPcm16(fileUrl, 11_025) { bytes, length -> pcm.appendPcm16(bytes, length, 1, 11_025) }
                    }
                    if (local != null) return@withContext decode(resource.url)
                    if (capture == null && resource.isWebmOpus()) return@withContext false
                    fs.createDirectories(directory)
                    val extension = if (capture?.isRemuxed == true) "m4a" else localAudioExtension(resource.mimeType)
                    val temporary = directory / "${NSUUID.UUID().UUIDString}.$extension"
                    try {
                        if (capture != null) {
                            capture.copyForAnalysis(temporary.toString(), MAX_CAPTURE_BYTES)
                        } else {
                            download(resource, temporary.toString())
                        }
                        NSURL.fileURLWithPath(temporary.toString()).absoluteString?.let { decode(it) } == true
                    } finally {
                        fs.delete(temporary)
                    }
                }
            }
        }

    private suspend fun download(
        resource: PlaybackResource,
        path: String,
    ) {
        val files = NSFileManager.defaultManager
        check(files.createFileAtPath(path, contents = null, attributes = null))
        val output = checkNotNull(NSFileHandle.fileHandleForUpdatingAtPath(path))
        try {
            val write: (Long, ByteArray, Int) -> Unit = { offset, bytes, length ->
                output.seekToFileOffset(offset.toULong())
                val data = bytes.usePinned { NSData.create(it.addressOf(0), length.toULong()) }
                check(output.writeData(data, error = null))
            }
            if (resource.isSabr) {
                fetchSabrAudio(GlobalYouTube.client, resource, MAX_CAPTURE_BYTES) { offset, bytes, length ->
                    write(offset, bytes, length)
                }
            } else {
                downloadAudioWithRanges(GlobalYouTube.client, resource, MAX_CAPTURE_BYTES, write)
            }
        } finally {
            output.closeFile()
        }
    }

    private fun localAudioExtension(mimeType: String?): String =
        when (mimeType?.substringBefore(';')) {
            "audio/mpeg" -> "mp3"
            "audio/flac" -> "flac"
            "audio/wav" -> "wav"
            else -> "m4a"
        }

    private companion object {
        const val MAX_CAPTURE_BYTES = 64L * 1024 * 1024
    }
}
