/*
 * Natune (2026)
 * Monochrome lossless playback from discovered tracks servers and user-configured relays.
 * ArchiveTune (2026) | © Rukamori — github.com/rukamori | Portions © vossgraves — github.com/vossgraves
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.source

import com.metrolist.shared.network.createHttpClient
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.source.providers.ProviderHttp
import com.metrolist.shared.source.providers.arr
import com.metrolist.shared.source.providers.firstAnswer
import com.metrolist.shared.source.providers.long
import com.metrolist.shared.source.providers.obj
import com.metrolist.shared.source.providers.parseInstanceList
import com.metrolist.shared.source.providers.pathId
import com.metrolist.shared.source.providers.str
import com.metrolist.shared.source.providers.streamUrl
import io.ktor.client.HttpClient
import io.ktor.http.Url
import io.ktor.http.decodeURLPart
import io.ktor.http.encodeURLParameter
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlin.math.abs
import kotlin.math.roundToLong

class MonochromeSource(
    client: HttpClient = createHttpClient(),
) : PlaybackSourceProvider {
    override val type = AudioSourceType.MONOCHROME

    private val http = ProviderHttp(client)

    override fun isReady(): Boolean = Settings.shared.monochromeEnabled && servers().isNotEmpty()

    private fun servers(): List<Server> =
        parseInstanceList(Settings.shared.monochromeRelayUrls).map { Server(it, isRelay = true) } +
            MonochromeScrape.apiBases().map { Server(it, isRelay = false) }

    override suspend fun resolve(request: SourceTrackRequest): DirectStream? {
        val servers = servers()
        request.pinnedTrackId?.let { id ->
            return firstAnswer(servers, resolve = { server ->
                val pinned = server.readPin(id) ?: return@firstAnswer null
                verify(server, stream(server, pinned, track = null))
            })
        }
        val query = listOf(request.artists.firstOrNull().orEmpty(), request.title).joinToString(" ").trim()
        if (query.isBlank()) return null
        return firstAnswer(servers, resolve = { server ->
            val matches =
                searchTracks(server, query, RESOLVE_LIMIT)
                    .map { it to score(it, request) }
                    .filter { (_, score) -> score >= MIN_SCORE }
                    .sortedByDescending { (_, score) -> score }
            for ((track, _) in matches) {
                val candidate = stream(server, track.trackId, track)
                val match = TitleMatch.evaluate(request.title, request.artists, request.album, request.durationMs, candidate)
                if (!match.accepted) continue
                val verified = verify(server, candidate) ?: continue
                if (TitleMatch.evaluate(request.title, request.artists, request.album, request.durationMs, verified).accepted) {
                    return@firstAnswer verified
                }
            }
            null
        })
    }

    override suspend fun search(
        query: String,
        limit: Int,
    ): List<SourceSearchResult> {
        if (query.isBlank() || limit <= 0) return emptyList()
        return firstAnswer(servers(), resolve = { server ->
            searchTracks(server, query, limit)
                .take(limit)
                .map { track ->
                    SourceSearchResult(
                        source = type,
                        trackId = server.pin(track.trackId),
                        title = track.title,
                        artist = track.artists.joinToString(", "),
                        album = track.album,
                        thumbnailUrl = track.artwork,
                        durationMs = track.durationMs,
                        qualityLabel = QUALITY_LABEL,
                    )
                }.takeIf { it.isNotEmpty() }
        }).orEmpty()
    }

    private suspend fun searchTracks(
        server: Server,
        query: String,
        limit: Int,
    ): List<MonochromeTrack> {
        val response =
            if (server.isRelay) {
                http.json("${server.baseUrl}/search", params = mapOf("q" to query, "n" to "$limit"), headers = RELAY_HEADERS)
            } else {
                http.json("${server.baseUrl}/search/tracks", params = mapOf("q" to query, "limit" to "$limit"))
            }
        return (response as? JsonObject)
            ?.arr(if (server.isRelay) "data" else "tracks")
            .orEmpty()
            .mapNotNull { (it as? JsonObject)?.let { row -> parse(row, server.isRelay) } }
    }

    private fun parse(
        obj: JsonObject,
        isRelay: Boolean,
    ): MonochromeTrack? {
        if ((obj["playable"] as? JsonPrimitive)?.booleanOrNull == false) return null
        val id = obj.str("trackId") ?: obj.str("id") ?: return null
        val trackId = parseTrackId(id, isRelay) ?: return null
        val artists =
            if (isRelay) {
                obj
                    .str("artist")
                    .orEmpty()
                    .split(RELAY_ARTIST_SEPARATOR)
                    .map(String::trim)
                    .filter(String::isNotEmpty)
            } else {
                obj
                    .arr("artistNames")
                    .orEmpty()
                    .mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.takeIf(String::isNotBlank) }
                    .ifEmpty {
                        obj.arr("artists").orEmpty().mapNotNull { (it as? JsonObject)?.str("name") }.ifEmpty {
                            listOfNotNull(obj.obj("artist")?.str("name") ?: obj.str("artist"))
                        }
                    }
            }
        // The tracks API reports `duration` in seconds on some servers and milliseconds on others.
        val durationMs = obj.long("durationMs") ?: obj.long("duration")?.let { if (it > 10_000) it else it * 1_000 }
        return MonochromeTrack(
            trackId = trackId,
            title = obj.str("title") ?: return null,
            artists = artists,
            album = obj.str("albumTitle") ?: obj.str("releaseTitle") ?: obj.obj("release")?.str("title") ?: obj.str("album"),
            artwork = (obj.str("artwork") ?: obj.str("cover"))?.takeIf { it.startsWith("https://") },
            durationMs = durationMs?.takeIf { it > 0L },
        )
    }

    /** Monochrome's web player score: exact title 100 or partial 65, a lead-artist hit 50, runtime within 3s 25 or 7s 10. */
    private fun score(
        track: MonochromeTrack,
        request: SourceTrackRequest,
    ): Int {
        var score = 0
        val wantedTitle = TrackMatching.normalizeTitle(request.title)
        val title = TrackMatching.normalizeTitle(track.title)
        if (wantedTitle.isNotBlank() && title.isNotBlank()) {
            score +=
                when {
                    wantedTitle == title -> 100
                    wantedTitle in title || title in wantedTitle -> 65
                    else -> 0
                }
        }
        val wantedArtist = TrackMatching.normalize(request.artists.firstOrNull())
        if (wantedArtist.isNotBlank()) {
            val hit =
                track.artists.map(TrackMatching::normalize).any { artist ->
                    artist.isNotBlank() && (artist == wantedArtist || wantedArtist in artist || artist in wantedArtist)
                }
            if (hit) score += 50
        }
        val wantedSeconds = request.durationMs?.let { (it / 1_000.0).roundToLong() }
        val seconds = track.durationMs?.let { (it / 1_000.0).roundToLong() }
        if (wantedSeconds != null && seconds != null && wantedSeconds > 0 && seconds > 0) {
            val delta = abs(wantedSeconds - seconds)
            score +=
                when {
                    delta <= 3 -> 25
                    delta <= 7 -> 10
                    else -> 0
                }
        }
        return score
    }

    private fun stream(
        server: Server,
        trackId: String,
        track: MonochromeTrack?,
    ): DirectStream =
        DirectStream(
            uri =
                if (server.isRelay) {
                    "${server.baseUrl}/s/${trackId.encodeURLParameter()}?q=flac"
                } else {
                    "${server.baseUrl}/track/$trackId"
                },
            mimeType = "audio/flac",
            codecs = "flac",
            contentLength = null,
            label = LABEL,
            source = type,
            matchedTitle = track?.title,
            matchedArtist = track?.artists?.joinToString(", ")?.takeIf(String::isNotBlank),
            matchedAlbum = track?.album,
            matchedDurationMs = track?.durationMs,
            trustedDirectId = track == null,
        )

    private suspend fun verify(
        server: Server,
        stream: DirectStream,
    ): DirectStream? {
        val probe = http.probe(stream.uri, if (server.isRelay) RELAY_HEADERS else emptyMap())?.takeIf { it.isFlac } ?: return null
        val playbackUrl =
            if (server.isRelay) {
                // Mochy Music's relay handshake returns a same-origin playback URL that requires no relay header.
                relayPlaybackUrl(server.baseUrl, probe.headers["X-Relay-Stream"]) ?: return null
            } else {
                stream.uri
            }
        return stream.copy(
            uri = playbackUrl,
            contentLength = probe.length,
            sampleRate = probe.sampleRate,
            bitDepth = probe.bitDepth,
            matchedDurationMs = probe.durationMs ?: stream.matchedDurationMs,
        )
    }

    private fun relayPlaybackUrl(
        baseUrl: String,
        location: String?,
    ): String? {
        if (location == null || location.any { it == '\\' || it.isISOControl() }) return null
        return runCatching {
            val value = streamUrl(location)
            val relay = Url(baseUrl)
            val target = Url(value)
            value.takeIf { target.host.equals(relay.host, ignoreCase = true) && target.port == relay.port }
        }.getOrNull()
    }

    private class Server(
        val baseUrl: String,
        val isRelay: Boolean,
    ) {
        // A relay's IDs are local to that server. The encoded fields also keep ';' out of SongSourceTrackId.
        private val pinPrefix = if (isRelay) "${baseUrl.encodeURLParameter()}|" else ""

        fun pin(id: String): String = if (isRelay) pinPrefix + id.encodeURLParameter() else id

        fun readPin(value: String): String? {
            if (!value.startsWith(pinPrefix)) return null
            val id = if (isRelay) runCatching { value.removePrefix(pinPrefix).decodeURLPart() }.getOrNull() else value
            return id?.let { parseTrackId(it, isRelay) }
        }
    }

    private data class MonochromeTrack(
        val trackId: String,
        val title: String,
        val artists: List<String>,
        val album: String?,
        val artwork: String?,
        val durationMs: Long?,
    )

    private companion object {
        const val LABEL = "Monochrome FLAC"
        const val QUALITY_LABEL = "FLAC"
        const val RESOLVE_LIMIT = 8
        const val MIN_SCORE = 85
        val RELAY_HEADERS = mapOf("X-Relay-Client" to "relay/2")
        val RELAY_ARTIST_SEPARATOR = Regex("""(?<!\s)&(?!\s)""")

        fun parseTrackId(
            id: String,
            isRelay: Boolean,
        ): String? =
            if (isRelay) {
                id.takeIf { it.isNotBlank() && it.length <= 256 && it != "." && it != ".." && it.none(Char::isISOControl) }
            } else {
                runCatching { pathId(id) }.getOrNull()
            }
    }
}
