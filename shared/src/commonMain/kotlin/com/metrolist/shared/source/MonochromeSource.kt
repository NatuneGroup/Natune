/*
 * Natune (2026)
 * Monochrome as a playback source: lossless FLAC from the tracks API servers the daily [MonochromeScrape] found,
 * matched the way Monochrome's own web player matches a track before the shared title gate checks it again.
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
import com.metrolist.shared.source.providers.pathId
import com.metrolist.shared.source.providers.str
import io.ktor.client.HttpClient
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

    override fun isReady(): Boolean = Settings.shared.monochromeEnabled && MonochromeScrape.apiBases().isNotEmpty()

    override suspend fun resolve(request: SourceTrackRequest): DirectStream? {
        val bases = MonochromeScrape.apiBases()
        request.pinnedTrackId?.let { id ->
            val pinned = runCatching { pathId(id) }.getOrNull() ?: return null
            return firstAnswer(bases, resolve = { base -> verify(stream(base, pinned, track = null)) })
        }
        val query = listOf(request.artists.firstOrNull().orEmpty(), request.title).joinToString(" ").trim()
        if (query.isBlank()) return null
        return firstAnswer(bases, resolve = { base ->
            val matches =
                searchTracks(base, query, RESOLVE_LIMIT)
                    .filter { it.playable }
                    .map { it to score(it, request) }
                    .filter { (_, score) -> score >= MIN_SCORE }
                    .sortedByDescending { (_, score) -> score }
            for ((track, _) in matches) {
                val candidate = stream(base, track.trackId, track)
                val match = TitleMatch.evaluate(request.title, request.artists, request.album, request.durationMs, candidate)
                if (!match.accepted) continue
                val verified = verify(candidate) ?: continue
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
        val bases = MonochromeScrape.apiBases()
        return firstAnswer(bases, resolve = { base ->
            searchTracks(base, query, limit)
                .filter { it.playable }
                .map { track ->
                    SourceSearchResult(
                        source = type,
                        trackId = track.trackId,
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
        base: String,
        query: String,
        limit: Int,
    ): List<MonochromeTrack> {
        val root = http.json("$base/search/tracks", params = mapOf("q" to query, "limit" to "$limit")) as? JsonObject
        return root
            ?.arr("tracks")
            .orEmpty()
            .mapNotNull { (it as? JsonObject)?.let(::parse) }
    }

    private fun parse(obj: JsonObject): MonochromeTrack? {
        val trackId = (obj.str("trackId") ?: obj.str("id"))?.let { runCatching { pathId(it) }.getOrNull() } ?: return null
        val artistNames =
            obj.arr("artistNames").orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.takeIf(String::isNotBlank) }
        val artists =
            artistNames.ifEmpty {
                obj.arr("artists").orEmpty().mapNotNull { (it as? JsonObject)?.str("name") }.ifEmpty {
                    listOfNotNull(obj.obj("artist")?.str("name") ?: obj.str("artist"))
                }
            }
        // The tracks API reports `duration` in seconds on some servers and milliseconds on others.
        val durationMs = obj.long("durationMs") ?: obj.long("duration")?.let { if (it > 10_000) it else it * 1_000 }
        return MonochromeTrack(
            trackId = trackId,
            title = obj.str("title") ?: return null,
            artists = artists,
            album = obj.str("albumTitle") ?: obj.str("releaseTitle") ?: obj.obj("release")?.str("title"),
            artwork = (obj.str("artwork") ?: obj.str("cover"))?.takeIf { it.startsWith("https://") },
            durationMs = durationMs?.takeIf { it > 0L },
            playable = (obj["playable"] as? JsonPrimitive)?.booleanOrNull != false,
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

    /** The tracks API serves the whole FLAC from `/track/{id}`, with range support, under a long-lived URL. */
    private fun stream(
        base: String,
        trackId: String,
        track: MonochromeTrack?,
    ): DirectStream =
        DirectStream(
            uri = "$base/track/$trackId",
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

    private suspend fun verify(stream: DirectStream): DirectStream? {
        val probe = http.probe(stream.uri)?.takeIf { it.isFlac } ?: return null
        return stream.copy(
            contentLength = probe.length,
            sampleRate = probe.sampleRate,
            bitDepth = probe.bitDepth,
            matchedDurationMs = probe.durationMs ?: stream.matchedDurationMs,
        )
    }

    private data class MonochromeTrack(
        val trackId: String,
        val title: String,
        val artists: List<String>,
        val album: String?,
        val artwork: String?,
        val durationMs: Long?,
        val playable: Boolean,
    )

    private companion object {
        const val LABEL = "Monochrome FLAC"
        const val QUALITY_LABEL = "FLAC"
        const val RESOLVE_LIMIT = 8
        const val MIN_SCORE = 85
    }
}
