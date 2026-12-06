package com.metrolist.shared.playback.automix

import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.isLive
import com.metrolist.shared.model.isPodcast
import com.metrolist.shared.playback.playbackCrossfadeGains
import com.metrolist.shared.playback.songsShareAlbum
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.Path
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.time.Clock

enum class AutomixPerformanceMode { EFFICIENT, BALANCED, PERFORMANCE }

const val AUTOMIX_PREPARATION_LEAD_MS = 40_000L
const val AUTOMIX_MAX_TRACK_DURATION_MS = 600_000L

data class NatuneAutomixTransition(
    val startMs: Long,
    val endMs: Long,
    val incomingCueMs: Long,
) {
    val durationMs: Long get() = endMs - startMs
}

fun canAutomix(
    current: SongItem?,
    next: SongItem,
    preserveSameAlbumGapless: Boolean,
): Boolean =
    current != null && !current.isPodcast && !next.isPodcast && !current.isLive && !next.isLive &&
        !(preserveSameAlbumGapless && songsShareAlbum(current, next))

fun automixTransition(
    outgoing: TrackAnalysis?,
    incoming: TrackAnalysis?,
    fallbackDurationMs: Long,
    currentPositionMs: Long,
    outgoingDurationMs: Long,
    incomingDurationMs: Long,
): NatuneAutomixTransition {
    val fallback = NatuneAutomixTransition(outgoingDurationMs - fallbackDurationMs, outgoingDurationMs, 0L)
    if (fallbackDurationMs <= 0L || (outgoing == null && incoming == null)) return fallback
    val plan =
        planTransition(
            analysis = outgoing ?: TrackAnalysis(status = "unavailable"),
            nextAnalysis = incoming ?: TrackAnalysis(status = "unavailable"),
            currentTime = currentPositionMs / 1000.0,
            duration = outgoingDurationMs / 1000.0,
            fadeSeconds = fallbackDurationMs / 1000.0,
            minFadeSeconds = 0.5,
            mode = CrossfadeMode.SMART,
        )
    if (plan.blocked || !plan.transitionStart.isFinite() || !plan.transitionEnd.isFinite()) return fallback
    val end = (plan.transitionEnd * 1000.0).roundToLong().coerceIn(0L, outgoingDurationMs)
    val start = (plan.transitionStart * 1000.0).roundToLong().coerceIn(0L, end)
    if (end - maxOf(start, currentPositionMs) < 500L) return fallback
    // The two-deck players use an unfiltered blend. Keep enough incoming audio for the entire overlap.
    val lastCue = (incomingDurationMs - (end - start) - 1_000L).coerceAtLeast(0L)
    val cue = plan.incomingCueTime.takeIf(Double::isFinite)?.let { (it * 1000.0).roundToLong().coerceIn(0L, lastCue) } ?: 0L
    return NatuneAutomixTransition(start, end, cue)
}

fun transitionGains(
    progress: Float,
    automix: Boolean,
): Pair<Float, Float> {
    if (!automix || progress !in 0f..1f || progress == 0f || progress == 1f) return playbackCrossfadeGains(progress)
    val phase = progress * PI / 2.0
    return cos(phase).toFloat() to sin(phase).toFloat()
}

/** One decoder at a time, with a bounded cache keyed to the audio file revision and analysis budget. */
class AutomixAnalyzer(
    private val fileSystem: FileSystem,
    private val directory: Path,
) {
    private val worker = Mutex()

    suspend fun analyze(
        trackId: String,
        source: String,
        revision: String,
        durationMs: Long,
        mode: AutomixPerformanceMode,
        decode: suspend (AutomixPcm) -> Boolean,
    ): TrackAnalysis? =
        withContext(Dispatchers.Default) {
            if (durationMs !in 1L..AUTOMIX_MAX_TRACK_DURATION_MS) return@withContext null
            worker.withLock {
                val fingerprint = AnalysisCachePolicy.sourceFingerprint(trackId, source, "$revision:${mode.name}")
                val id = AnalysisCachePolicy.trackIdentity(trackId)
                val path = directory / AnalysisCachePolicy.fileNameFor(id, fingerprint)
                val durationSeconds = durationMs / 1000.0
                val now = Clock.System.now().toEpochMilliseconds()
                read(path)?.takeIf { AnalysisCachePolicy.isReusable(it.identity, id, fingerprint, durationSeconds, now) }?.let {
                    return@withLock it.analysis
                }
                val analysis =
                    try {
                        withTimeoutOrNull(25_000L) {
                            val pcm = AutomixPcm(durationMs)
                            if (!decode(pcm)) return@withTimeoutOrNull null
                            val context = currentCoroutineContext()
                            pcm.features(mode) { context.ensureActive() }?.toTrackAnalysis()
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        null
                    } ?: return@withLock null
                val identity =
                    AnalysisCacheEntryIdentity(AnalysisCachePolicy.SCHEMA_VERSION, id, fingerprint, analysis.duration, now)
                if (!AnalysisCachePolicy.isReusable(identity, id, fingerprint, durationSeconds, now)) return@withLock null
                write(path, CachedAnalysis(identity, analysis))
                analysis
            }
        }

    private fun read(path: Path): CachedAnalysis? =
        runCatching {
            val size = fileSystem.metadataOrNull(path)?.size ?: return null
            if (size !in 1..MAX_FEATURE_BYTES) return null
            fileSystem.read(path) { Json.decodeFromString<CachedAnalysis>(readUtf8(size)) }
        }.getOrNull()

    private fun write(
        path: Path,
        cached: CachedAnalysis,
    ) {
        runCatching {
            fileSystem.createDirectories(directory)
            val temporary = directory / "${path.name}.tmp"
            fileSystem.write(temporary) { writeUtf8(Json.encodeToString(cached)) }
            fileSystem.atomicMove(temporary, path)
            val files =
                fileSystem.list(directory).mapNotNull { entry ->
                    if (!entry.name.endsWith(".json")) return@mapNotNull null
                    val info = fileSystem.metadataOrNull(entry)?.takeIf { it.isRegularFile } ?: return@mapNotNull null
                    AnalysisCacheFileMetadata(entry.name, info.lastModifiedAtMillis ?: 0L, info.size ?: 0L)
                }
            AnalysisCachePolicy.filesToEvict(files, Clock.System.now().toEpochMilliseconds()).forEach {
                fileSystem.delete(directory / it)
            }
        }
    }

    @Serializable
    private data class CachedAnalysis(
        val identity: AnalysisCacheEntryIdentity,
        val analysis: TrackAnalysis,
    )

    private companion object {
        const val MAX_FEATURE_BYTES = 512L * 1024
    }
}

class AutomixPcm internal constructor(
    expectedDurationMs: Long,
) {
    private val rate = TrackFeatures.sampleRate.toInt()
    private val limit = (AUTOMIX_MAX_TRACK_DURATION_MS * rate / 1_000L).toInt()
    private var mono = FloatArray(((expectedDurationMs + 1_000L) * rate / 1_000L).toInt().coerceAtMost(limit))
    private var count = 0
    private var phase = 0
    private var sum = 0f
    private var frames = 0

    /** Downmix and average input frames into the analysis rate without keeping the full-rate PCM. */
    fun appendPcm16(
        bytes: ByteArray,
        size: Int,
        channels: Int,
        sampleRate: Int,
    ): Boolean {
        if (channels <= 0 || sampleRate <= 0) return false
        val frameBytes = channels * Short.SIZE_BYTES
        var index = 0
        while (index + frameBytes <= size) {
            var sample = 0
            repeat(channels) {
                sample += ((bytes[index].toInt() and 0xff) or (bytes[index + 1].toInt() shl 8)).toShort()
                index += Short.SIZE_BYTES
            }
            sum += sample / (channels * 32768f)
            frames++
            phase += rate
            if (phase < sampleRate) continue
            val value = sum / frames
            while (phase >= sampleRate) {
                if (count == limit) return false
                if (count == mono.size) mono = mono.copyOf((mono.size * 2).coerceAtMost(limit))
                mono[count++] = value
                phase -= sampleRate
            }
            sum = 0f
            frames = 0
        }
        return true
    }

    internal fun features(
        mode: AutomixPerformanceMode,
        checkActive: () -> Unit,
    ): TrackFeatures.Features? = TrackFeatures.analyze(mono, count.toDouble() / rate, mode, checkActive)
}

private fun TrackFeatures.Features.toTrackAnalysis(): TrackAnalysis =
    TrackAnalysis(
        status = TrackAnalysis.STATUS_READY,
        duration = duration,
        bpm = bpm,
        beatInterval = beatInterval,
        firstBeat = firstBeat,
        beatConfidence = beatConfidence,
        downbeats = downbeats,
        phraseBoundaries = phraseBoundaries,
        key = key,
        keyConfidence = keyConfidence,
        audibleStartTime = audibleStartTime,
        pickupTime = pickupTime,
        introEndTime = introEndTime,
        outroStartTime = outroStartTime,
        contentEndTime = contentEndTime,
        finalFadeOnsetTime = finalFadeOnsetTime,
        mixInTime = mixInTime,
        mixOutTime = mixOutTime,
        mixInCandidates = mixInCandidates,
        mixOutCandidates = mixOutCandidates,
        energyCurve = energyCurve,
        lowEnergyCurve = lowEnergyCurve,
        vocalProbability = vocalProbability,
        vocalActivityMask = vocalActivityMask,
    )
