/*
 * Natune (2026)
 * Deezer playback through Natune's decrypted-audio instance protocol: public catalog/ISRC metadata, ISRC-first stream
 * lookup, instance cooldowns and a bounded FLAC/MP3 signature check. Blowfish account chunks are never returned.
 * ArchiveTune (2026) | © Rukamori — github.com/rukamori | Portions © vossgraves — github.com/vossgraves
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.source.providers

import com.metrolist.shared.archivepool.PoolService
import com.metrolist.shared.network.createHttpClient
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.source.AudioSourceType
import com.metrolist.shared.source.DirectStream
import com.metrolist.shared.source.PlaybackSourceProvider
import com.metrolist.shared.source.SourceSearchResult
import com.metrolist.shared.source.SourceTrackRequest
import io.ktor.client.HttpClient
import io.ktor.http.encodeURLParameter
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonObject
import kotlin.time.Clock

class DeezerSource(
    client: HttpClient = createHttpClient(),
) : PlaybackSourceProvider {
    override val type = AudioSourceType.DEEZER

    private val http = ProviderHttp(client)
    private val cooldownLock = Mutex()
    private val cooldownUntilMs = mutableMapOf<String, Long>()
    private val isrcFirst = mutableMapOf<String, Boolean>()

    override fun isReady(): Boolean = instances().isNotEmpty()

    override suspend fun search(
        query: String,
        limit: Int,
    ): List<SourceSearchResult> {
        if (query.isBlank() || limit <= 0) return emptyList()
        return searchHits(query, limit).map { it.toSearchResult(type) }
    }

    override suspend fun resolve(request: SourceTrackRequest): DirectStream? {
        val pinned = request.pinnedTrackId
        val hit =
            if (pinned != null) {
                track(pathId(pinned))?.takeIf { it.id == pinned }
            } else {
                searchHits(request.searchQuery(), SEARCH_LIMIT).bestFor(request)
            } ?: return null
        for (base in orderedInstances()) {
            val byIsrc = hit.isrc?.takeIf { it.isNotBlank() }
            val shapes = cooldownLock.withLock { if (isrcFirst[base] == false) listOf(false, true) else listOf(true, false) }
            for (isrcShape in shapes) {
                if (isrcShape && byIsrc == null) continue
                val url =
                    if (isrcShape) {
                        "$base/stream/?isrc=${byIsrc?.encodeURLParameter()}"
                    } else {
                        "$base/stream/${pathId(hit.id)}"
                    }
                val probe = http.probe(url) ?: continue
                val flac = probe.isFlac
                if (!flac && !probe.isMp3) continue
                cooldownLock.withLock {
                    isrcFirst[base] = isrcShape
                    cooldownUntilMs.remove(base)
                }
                return DirectStream(
                    uri = streamUrl(url),
                    mimeType = if (flac) "audio/flac" else "audio/mpeg",
                    codecs = if (flac) "flac" else "mp3",
                    contentLength = probe.length,
                    label = if (flac) "Deezer FLAC (API)" else "Deezer MP3 (API)",
                    source = type,
                    matchedTitle = hit.title,
                    matchedArtist = hit.artists.joinToString(", ").takeIf { it.isNotBlank() },
                    matchedAlbum = hit.album,
                    matchedDurationMs = probe.durationMs ?: hit.durationMs,
                    trustedDirectId = request.pinnedTrackId == hit.id,
                    sampleRate = probe.sampleRate,
                    bitDepth = probe.bitDepth,
                    expiresAtEpochMs = StreamUrlExpiry.fromUrl(url),
                )
            }
            markInstanceFailed(base)
        }
        return null
    }

    private suspend fun searchHits(
        query: String,
        limit: Int,
    ): List<ProviderHit> {
        val root =
            http.json("$API_BASE/search", mapOf("q" to query, "limit" to "$limit", "index" to "0")).objOrNull
                ?: throw ProviderProtocolFailure()
        if (root.obj("error") != null) throw ProviderProtocolFailure()
        return root.arr("data").orEmpty().mapNotNull { (it as? JsonObject)?.let(::parseHit) }
    }

    private suspend fun track(id: String): ProviderHit? {
        val root = http.json("$API_BASE/track/$id").objOrNull ?: throw ProviderProtocolFailure()
        if (root.obj("error") != null) return null
        return parseHit(root)
    }

    private fun parseHit(row: JsonObject): ProviderHit? {
        val id = row.str("id") ?: return null
        val title = row.str("title") ?: return null
        val artists =
            row
                .arr("contributors")
                .orEmpty()
                .mapNotNull { (it as? JsonObject)?.str("name") }
                .ifEmpty { listOfNotNull(row.obj("artist")?.str("name")) }
        val album = row.obj("album")
        return ProviderHit(
            id = id,
            title = title,
            artists = artists,
            album = album?.str("title"),
            durationMs = row.long("duration")?.takeIf { it in 1..Long.MAX_VALUE / 1_000L }?.times(1_000L),
            isrc = row.str("isrc"),
            thumbnailUrl = album?.str("cover_big") ?: row.str("picture_big"),
        )
    }

    private fun instances(): List<String> = mergedInstances(Settings.shared.deezerCustomInstances, PoolService.DEEZER)

    private suspend fun orderedInstances(): List<String> {
        val now = Clock.System.now().toEpochMilliseconds()
        return cooldownLock.withLock { instances().sortedBy { (cooldownUntilMs[it] ?: 0L) > now } }
    }

    private suspend fun markInstanceFailed(base: String) {
        val until = Clock.System.now().toEpochMilliseconds() + INSTANCE_COOLDOWN_MS
        cooldownLock.withLock { cooldownUntilMs[base] = until }
    }

    private companion object {
        const val API_BASE = "https://api.deezer.com"
        const val SEARCH_LIMIT = 25
        const val INSTANCE_COOLDOWN_MS = 10 * 60 * 1000L
    }
}
