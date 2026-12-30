/*
 * Natune (2026)
 * The playback source registry and resolver every platform's playback calls before YouTube, following Natune's
 * multi-source chain: the user's order, per-song "Play from" pins, the match gate and YouTube as the last fallback.
 * ArchiveTune (2026) | © Rukamori — github.com/rukamori | Portions © vossgraves — github.com/vossgraves
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.source

import com.metrolist.innertubex.extraction.StreamResolveException
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.isLive
import com.metrolist.shared.model.isPodcast
import com.metrolist.shared.model.isVideoSong
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.source.providers.AmazonSource
import com.metrolist.shared.source.providers.AppleMusicSource
import com.metrolist.shared.source.providers.DeezerSource
import com.metrolist.shared.source.providers.QobuzBackupSource
import com.metrolist.shared.source.providers.QobuzSource
import com.metrolist.shared.source.providers.QqMusicSource
import com.metrolist.shared.source.providers.TidalSource
import com.metrolist.shared.utils.Logger
import com.metrolist.shared.youtube.playback.PlaybackNetworkStateStore
import com.metrolist.shared.youtube.playback.PlaybackResource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Clock
import kotlin.time.Instant

private const val TAG = "PlaybackSources"

/** Whether a song can be served by another source at all: local, uploaded, live, podcast and video items cannot. */
val SongItem.canUseExternalSources: Boolean
    get() = !isLocal && !id.startsWith("local_") && !isUploaded && !isLive && !isPodcast && !isVideoSong

fun SongItem.toSourceTrackRequest(pinnedTrackId: String? = null): SourceTrackRequest =
    SourceTrackRequest(
        songId = id,
        title = canonicalTitle ?: title,
        artists = (canonicalArtists ?: artists).map { it.name },
        album = album?.name,
        durationMs = duration?.takeIf { it > 0 }?.times(1000),
        pinnedTrackId = pinnedTrackId,
    )

object PlaybackSources {
    private const val RESOLUTION_BUDGET_MS = 16_000L
    private const val AUTOMATIC_SOURCE_BUDGET_MS = 8_000L
    private const val SEARCH_BUDGET_MS = 10_000L
    private val providers = MutableStateFlow<Map<AudioSourceType, PlaybackSourceProvider>>(emptyMap())

    /** Sources a stream failed to load from, per song, for this run of the app. They are skipped until restart. */
    private val rejected = MutableStateFlow<Map<String, Set<AudioSourceType>>>(emptyMap())

    val registered: StateFlow<Map<AudioSourceType, PlaybackSourceProvider>> = providers.asStateFlow()

    init {
        register(TidalSource())
        register(QobuzSource())
        register(QobuzBackupSource())
        register(DeezerSource())
        register(AppleMusicSource())
        register(AmazonSource())
        register(JioSaavnSource())
        register(QqMusicSource())
        register(MonochromeSource())
    }

    fun register(provider: PlaybackSourceProvider) {
        providers.update { it + (provider.type to provider) }
    }

    fun provider(type: AudioSourceType): PlaybackSourceProvider? = providers.value[type]

    /** The per-source switches, under Natune's setting names. */
    fun enabledFlag(
        type: AudioSourceType,
        settings: Settings = Settings.shared,
    ): Boolean =
        when (type) {
            AudioSourceType.TIDAL -> settings.tidalEnabled
            AudioSourceType.QOBUZ -> settings.qobuzEnabled
            AudioSourceType.QOBUZ_BACKUP -> settings.qobuzBackupEnabled
            AudioSourceType.DEEZER -> settings.deezerEnabled
            AudioSourceType.APPLE -> settings.appleMusicSourceEnabled
            AudioSourceType.AMAZON -> settings.amazonEnabled
            AudioSourceType.JIOSAAVN -> settings.enableSaavnStreaming
            AudioSourceType.QQ -> settings.qqMusicEnabled
            AudioSourceType.SPOTIFY -> settings.spotifyLibrespotEnabled
            AudioSourceType.MONOCHROME -> settings.monochromeEnabled
            AudioSourceType.MODULES -> settings.modulesEnabled
            AudioSourceType.YOUTUBE -> settings.youtubeSourceEnabled
        }

    fun setEnabled(
        type: AudioSourceType,
        enabled: Boolean,
        settings: Settings = Settings.shared,
    ) {
        when (type) {
            AudioSourceType.TIDAL -> settings.tidalEnabled = enabled
            AudioSourceType.QOBUZ -> settings.qobuzEnabled = enabled
            AudioSourceType.QOBUZ_BACKUP -> settings.qobuzBackupEnabled = enabled
            AudioSourceType.DEEZER -> settings.deezerEnabled = enabled
            AudioSourceType.APPLE -> settings.appleMusicSourceEnabled = enabled
            AudioSourceType.AMAZON -> settings.amazonEnabled = enabled
            AudioSourceType.JIOSAAVN -> settings.enableSaavnStreaming = enabled
            AudioSourceType.QQ -> settings.qqMusicEnabled = enabled
            AudioSourceType.SPOTIFY -> settings.spotifyLibrespotEnabled = enabled
            AudioSourceType.MONOCHROME -> settings.monochromeEnabled = enabled
            AudioSourceType.MODULES -> settings.modulesEnabled = enabled
            AudioSourceType.YOUTUBE -> settings.youtubeSourceEnabled = enabled
        }
    }

    fun order(settings: Settings = Settings.shared): List<AudioSourceType> = AudioSourceConfig.parseOrder(settings.audioSourceOrder)

    fun setOrder(
        order: List<AudioSourceType>,
        settings: Settings = Settings.shared,
    ) {
        settings.audioSourceOrder = AudioSourceConfig.serializeOrder(order)
    }

    /** A source counts as enabled only when its switch is on and it can serve; YouTube needs only its switch. */
    fun snapshot(settings: Settings = Settings.shared): PlaybackSourceSnapshot {
        val ready = providers.value
        val enabled =
            AudioSourceType.entries
                .filter { type ->
                    enabledFlag(type, settings) && (type == AudioSourceType.YOUTUBE || ready[type]?.isReady() == true)
                }.toSet()
        return PlaybackSourceSnapshot(order(settings), enabled)
    }

    /** The sources "Play from" offers for a song: every enabled source in the user's order, YouTube included. */
    fun availableSources(settings: Settings = Settings.shared): List<AudioSourceType> {
        val snapshot = snapshot(settings)
        return snapshot.order.filter { it in snapshot.enabled }
    }

    fun searchableSources(sources: List<AudioSourceType>): List<AudioSourceType> =
        sources.filter { it == AudioSourceType.YOUTUBE || providers.value[it]?.supportsSearch == true }

    fun override(
        songId: String,
        settings: Settings = Settings.shared,
    ): AudioSourceType? = SongSourceOverride.get(settings.songSourceOverride, songId)

    fun hasActiveExternalPin(song: SongItem): Boolean {
        if (!song.canUseExternalSources || !PlaybackNetworkStateStore.current.connected) return false
        val source = override(song.id) ?: return false
        return source != AudioSourceType.YOUTUBE && source !in rejected.value[song.id].orEmpty() &&
            enabledFlag(source) && providers.value[source]?.isReady() == true
    }

    fun youTubeFallbackAllowed(songId: String): Boolean =
        PlaybackSourceChain.youTubeTerminalAllowed(enabledFlag(AudioSourceType.YOUTUBE), rejected.value[songId].orEmpty())

    fun youTubeFallbackFailure(songId: String): StreamResolveException? =
        if (youTubeFallbackAllowed(songId)) {
            null
        } else {
            StreamResolveException(StreamResolveException.Reason.NO_PLAYABLE_STREAM, "No enabled source could play this song")
        }

    // A speculative YouTube capture would outrank the user's preferred source on the next play.
    fun canPreCacheYouTube(song: SongItem): Boolean {
        if (!song.canUseExternalSources) return true
        if (!youTubeFallbackAllowed(song.id)) return false
        return sourceChain(song.id, override(song.id)).isEmpty()
    }

    private fun sourceChain(
        songId: String,
        pin: AudioSourceType?,
    ): List<AudioSourceType> {
        val skipped = rejected.value[songId].orEmpty()
        val pinned = pin?.takeUnless { it in skipped }
        return PlaybackSourceChain.configuredChain(snapshot(), pinned, skipped).filterNot { it in skipped }
    }

    /** Pins [source] for this song (null clears the pin), and the source's own track id when the user picked a row. */
    fun setOverride(
        songId: String,
        source: AudioSourceType?,
        trackId: String? = null,
        settings: Settings = Settings.shared,
    ) {
        settings.songSourceOverride = SongSourceOverride.withOverride(settings.songSourceOverride, songId, source)
        settings.songSourceTrackId =
            SongSourceTrackId.withOverride(settings.songSourceTrackId, songId, trackId.takeIf { source != null })
        rejected.update { it - songId }
    }

    fun reject(
        songId: String,
        source: AudioSourceType,
    ) {
        rejected.update { it + (songId to (it[songId].orEmpty() + source)) }
    }

    /**
     * Resolves [song] from the first enabled source that has a confident match, in the user's order or from its pin.
     * Returns null when none does, so the caller can try a saved file or its allowed YouTube fallback.
     */
    suspend fun resolve(
        song: SongItem,
        supportsDash: Boolean = true,
    ): PlaybackResource? {
        if (!song.canUseExternalSources || !PlaybackNetworkStateStore.current.connected) return null
        val pinned = override(song.id)
        val chain = sourceChain(song.id, pinned)
        val pinnedTrackId = SongSourceTrackId.get(Settings.shared.songSourceTrackId, song.id)
        return withTimeoutOrNull(RESOLUTION_BUDGET_MS) {
            for (type in chain) {
                val provider = providers.value[type] ?: continue
                val request = song.toSourceTrackRequest(pinnedTrackId.takeIf { pinned == type })
                val budget = if (pinned == type) RESOLUTION_BUDGET_MS else AUTOMATIC_SOURCE_BUDGET_MS
                val stream =
                    try {
                        withTimeoutOrNull(budget) { provider.resolve(request) }
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (error: Exception) {
                        Logger.w(TAG, "${type.name} failed to resolve ${song.id}", error)
                        null
                    } ?: continue
                if (!supportsDash && stream.mimeType == "application/dash+xml") continue
                if (stream.expiresAtEpochMs?.let { it <= Clock.System.now().toEpochMilliseconds() } == true) continue
                val match = TitleMatch.evaluate(request.title, request.artists, request.album, request.durationMs, stream)
                if (!match.accepted) {
                    Logger.w(TAG, "${type.name} match rejected for ${song.id}: ${match.reason}")
                    continue
                }
                return@withTimeoutOrNull stream.toPlaybackResource(song)
            }
            null
        }
    }

    /** Searches every enabled source except YouTube at once, for "Play from". A failing source contributes nothing. */
    suspend fun search(
        query: String,
        sources: List<AudioSourceType> = availableSources(),
        limit: Int = 20,
    ): List<SourceSearchResult> =
        coroutineScope {
            sources
                .filter { it != AudioSourceType.YOUTUBE }
                .mapNotNull { providers.value[it]?.takeIf(PlaybackSourceProvider::supportsSearch) }
                .map { provider ->
                    async {
                        try {
                            withTimeoutOrNull(SEARCH_BUDGET_MS) { provider.search(query, limit) }.orEmpty()
                        } catch (cancellation: CancellationException) {
                            throw cancellation
                        } catch (error: Exception) {
                            Logger.w(TAG, "${provider.type.name} search failed", error)
                            emptyList()
                        }
                    }
                }.flatMap { it.await() }
        }
}

private fun DirectStream.toPlaybackResource(song: SongItem): PlaybackResource =
    PlaybackResource(
        videoId = song.id,
        url = uri,
        headers = headers,
        loudnessDb = null,
        expiresAt = expiresAtEpochMs?.let { Instant.fromEpochMilliseconds(it) },
        contentLengthBytes = contentLength,
        // Progressive files leave the type to the player, as the stream itself says what it is.
        mimeType = mimeType.takeIf { it == "application/dash+xml" || it == "application/x-mpegURL" },
        codecs = codecs,
        sampleRate = sampleRate,
        durationSeconds = matchedDurationMs?.takeIf { it > 0L }?.div(1000L) ?: song.duration,
        clientName = label,
        profileId = "source-${source.name.lowercase()}",
        requireBoundedRange = false,
        sourceStream = this,
    )
