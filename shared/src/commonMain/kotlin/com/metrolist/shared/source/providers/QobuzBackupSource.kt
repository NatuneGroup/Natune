/*
 * Natune (2026)
 * Qobuz's backup mirror as a playback source, retaining Natune's query variants, stream-candidate order and bounded
 * media-signature probes so only actual full audio is returned.
 * ArchiveTune (2026) | © Rukamori — github.com/rukamori | Portions © vossgraves — github.com/vossgraves
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.source.providers

import com.metrolist.shared.network.createHttpClient
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.source.AudioSourceType
import com.metrolist.shared.source.DirectStream
import com.metrolist.shared.source.PlaybackSourceProvider
import com.metrolist.shared.source.SourceSearchResult
import com.metrolist.shared.source.SourceTrackRequest
import io.ktor.client.HttpClient
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

class QobuzBackupSource(
    client: HttpClient = createHttpClient(),
) : PlaybackSourceProvider {
    override val type = AudioSourceType.QOBUZ_BACKUP

    private val http = ProviderHttp(client)

    override fun isReady(): Boolean = baseUrl() != null

    override suspend fun search(
        query: String,
        limit: Int,
    ): List<SourceSearchResult> = searchHits(query, limit).map { it.toSearchResult(type) }

    override suspend fun resolve(request: SourceTrackRequest): DirectStream? {
        val base = baseUrl() ?: return null
        val pinned = request.pinnedTrackId?.let { id -> id.takeIf { VIDEO_ID.matches(it) } ?: return null }
        val hit = if (pinned == null) searchHits(request.searchQuery(), RESOLVE_LIMIT).bestFor(request) else null
        val id = pinned ?: hit?.id ?: return null
        val root =
            http
                .json(
                    "$base/api/stream",
                    params = mapOf("id" to id),
                    headers = mapOf("x-request-source" to "muzo"),
                ).objOrNull ?: throw ProviderProtocolFailure()
        val candidates = STREAM_KEYS.mapNotNull(root::str).distinct()
        for (url in candidates) {
            val probe = http.probe(url) ?: continue
            val mime = probe.progressiveMime ?: continue
            return DirectStream(
                uri = streamUrl(url),
                mimeType = mime,
                codecs =
                    when (mime) {
                        "audio/flac" -> "flac"
                        "audio/mpeg" -> "mp3"
                        else -> "mp4a.40.2"
                    },
                contentLength = probe.length,
                label = "Qobuz backup",
                source = type,
                matchedTitle = hit?.title,
                matchedArtist = hit?.artists?.joinToString(", ")?.takeIf { it.isNotBlank() },
                matchedAlbum = hit?.album,
                matchedDurationMs = probe.durationMs ?: hit?.durationMs,
                trustedDirectId = pinned != null,
                sampleRate = probe.sampleRate,
                bitDepth = probe.bitDepth,
                expiresAtEpochMs = StreamUrlExpiry.fromUrl(url),
            )
        }
        return null
    }

    private suspend fun searchHits(
        query: String,
        limit: Int,
    ): List<ProviderHit> {
        val base = baseUrl() ?: return emptyList()
        val trimmed = query.trim()
        if (trimmed.length < 2 || limit <= 0) return emptyList()
        val fetchLimit = limit.coerceAtLeast(24).coerceAtMost(60)
        val rows =
            queryVariants(trimmed)
                .firstNotNullOfOrNull { variant ->
                    fetchSearch(base, variant, fetchLimit).takeIf { it.isNotEmpty() }
                }.orEmpty()
        val tokens = trimmed.lowercase().split(WHITESPACE).filter { it.length > 1 }
        return rows
            .sortedByDescending { hit ->
                val text = "${hit.title} ${hit.artists.joinToString(" ")}".lowercase()
                tokens.count { token -> text.contains(token) }
            }.take(limit)
    }

    private suspend fun fetchSearch(
        base: String,
        query: String,
        limit: Int,
    ): List<ProviderHit> {
        val rows =
            http.json(
                "$base/api/search",
                params = mapOf("q" to query, "limit" to "$limit"),
                headers = mapOf("x-request-source" to "muzo"),
            ) as? JsonArray ?: throw ProviderProtocolFailure()
        return rows.mapNotNull { element ->
            val row = element as? JsonObject ?: return@mapNotNull null
            val id = row.str("id")?.takeIf { VIDEO_ID.matches(it) } ?: return@mapNotNull null
            val title = row.str("name") ?: return@mapNotNull null
            ProviderHit(
                id = id,
                title = title,
                artists = listOfNotNull(row.str("artists")),
                album = null,
                durationMs = null,
                thumbnailUrl = "https://i.ytimg.com/vi/$id/hqdefault.jpg",
            )
        }
    }

    private fun queryVariants(query: String): List<String> {
        val words = query.split(WHITESPACE).filter { it.isNotBlank() }
        if (words.size < 2) return listOf(query)
        return buildList {
            add(query)
            var candidate = words
            while (candidate.size > 1 && size < MAX_QUERY_VARIANTS) {
                candidate = candidate.dropLast(1)
                add(candidate.joinToString(" "))
            }
        }.distinct().take(MAX_QUERY_VARIANTS)
    }

    private fun baseUrl(): String? {
        val raw = Settings.shared.qobuzBackupBaseUrl.trim()
        val https = if (raw.startsWith("http://")) "https://" + raw.removePrefix("http://") else raw
        return httpsEndpointOrNull(https.replace("mlc-ytify.kouzu.in", "mls.kouzu.in"))
    }

    private companion object {
        val VIDEO_ID = Regex("^[A-Za-z0-9_-]{11}$")
        val WHITESPACE = Regex("\\s+")
        val STREAM_KEYS = listOf("lossless", "flac", "url", "video_url")
        const val MAX_QUERY_VARIANTS = 6
        const val RESOLVE_LIMIT = 50
    }
}
