/*
 * Natune (2026)
 * The playback source registry and resolver every platform's playback calls before YouTube, following Natune's
 * multi-source chain: the user's order, per-song "Play from" pins, the match gate and YouTube as the last fallback.
 * ArchiveTune (2026) | © Rukamori — github.com/rukamori | Portions © vossgraves — github.com/vossgraves
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.source

import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.isLive
import com.metrolist.shared.model.isPodcast
import com.metrolist.shared.model.isVideoSong
import com.metrolist.shared.settings.Settings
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
    private val providers = MutableStateFlow<Map<AudioSourceType, PlaybackSourceProvider>>(emptyMap())

    /** Sources a stream failed to load from, per song, for this run of the app. They are skipped until restart. */
    private val rejected = MutableStateFlow<Map<String, Set<AudioSourceType>>>(emptyMap())

    val registered: StateFlow<Map<AudioSourceType, PlaybackSourceProvider>> = providers.asStateFlow()

    init {
        register(JioSaavnSource())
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
            AudioSourceType.DEEZER -> settings.deezerEnabled
            AudioSourceType.APPLE -> settings.appleMusicSourceEnabled
            AudioSourceType.JIOSAAVN -> settings.enableSaavnStreaming
            AudioSourceType.QQ -> settings.qqMusicEnabled
            AudioSourceType.SPOTIFY -> settings.spotifyLibrespotEnabled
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
            AudioSourceType.DEEZER -> settings.deezerEnabled = enabled
            AudioSourceType.APPLE -> settings.appleMusicSourceEnabled = enabled
            AudioSourceType.JIOSAAVN -> settings.enableSaavnStreaming = enabled
            AudioSourceType.QQ -> settings.qqMusicEnabled = enabled
            AudioSourceType.SPOTIFY -> settings.spotifyLibrespotEnabled = enabled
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

    fun override(
        songId: String,
        settings: Settings = Settings.shared,
    ): AudioSourceType? = SongSourceOverride.get(settings.songSourceOverride, songId)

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
     * Returns null when none does, so the caller plays it from YouTube.
     */
    suspend fun resolve(
        song: SongItem,
        supportsDash: Boolean = true,
    ): PlaybackResource? {
        if (!song.canUseExternalSources || !PlaybackNetworkStateStore.current.connected) return null
        val snapshot = snapshot()
        val rejectedForSong = rejected.value[song.id].orEmpty()
        val pinned = override(song.id)?.takeUnless { it in rejectedForSong }
        val chain = PlaybackSourceChain.configuredChain(snapshot, pinned, rejectedForSong).filter { it !in rejectedForSong }
        val pinnedTrackId = SongSourceTrackId.get(Settings.shared.songSourceTrackId, song.id)
        for (type in chain) {
            val provider = providers.value[type] ?: continue
            val request = song.toSourceTrackRequest(pinnedTrackId.takeIf { pinned == type })
            val stream =
                try {
                    provider.resolve(request)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (error: Exception) {
                    Logger.w(TAG, "${type.name} failed to resolve ${song.id}", error)
                    null
                } ?: continue
            if (!supportsDash && stream.mimeType == "application/dash+xml") continue
            val match = TitleMatch.evaluate(request.title, request.artists, request.album, request.durationMs, stream)
            if (!match.accepted) {
                Logger.w(TAG, "${type.name} match rejected for ${song.id}: ${match.reason}")
                continue
            }
            return stream.toPlaybackResource(song)
        }
        return null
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
                .mapNotNull { providers.value[it] }
                .map { provider ->
                    async {
                        try {
                            provider.search(query, limit)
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
        expiresAt = null,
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
