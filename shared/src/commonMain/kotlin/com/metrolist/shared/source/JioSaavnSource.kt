/*
 * Natune (2026)
 * JioSaavn as a playback source, ported from Natune's KtorJioSaavnRepository web-player path: JioSaavn's own
 * song.generateAuthToken issues the stream, tracks JioSaavn marks Pro-only are skipped, and 320kbps is asked for only
 * when JioSaavn says the track has it.
 * ArchiveTune (2026) | © Rukamori — github.com/rukamori | Portions © vossgraves — github.com/vossgraves
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.source

import com.metrolist.shared.network.createHttpClient
import com.metrolist.shared.settings.Settings
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Url
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

class JioSaavnSource(
    private val client: HttpClient = createHttpClient(),
) : PlaybackSourceProvider {
    override val type = AudioSourceType.JIOSAAVN

    private val json = Json { ignoreUnknownKeys = true }

    override fun isReady(): Boolean = true

    override suspend fun search(
        query: String,
        limit: Int,
    ): List<SourceSearchResult> =
        searchTracks(query, limit).map { track ->
            SourceSearchResult(
                source = type,
                trackId = track.id,
                title = track.title,
                artist = track.artists.joinToString(", "),
                album = track.album,
                thumbnailUrl = track.image,
                durationMs = track.durationMs,
                qualityLabel = if (track.has320 && Settings.shared.saavnAudioQuality.endsWith("320")) "320kbps" else "96kbps",
            )
        }

    override suspend fun resolve(request: SourceTrackRequest): DirectStream? {
        val pinned = request.pinnedTrackId
        val track =
            if (pinned != null) {
                details(pinned)
            } else {
                val query = listOf(request.title, request.artists.firstOrNull().orEmpty()).joinToString(" ").trim()
                val hits = searchTracks(query, SEARCH_LIMIT)
                val best =
                    TrackMatching.best(
                        TrackMatching.Target(request.title, request.artists, request.album, request.durationMs),
                        hits.map { TrackMatching.Candidate(it.id, it.title, it.artists, it.album, it.durationMs) },
                    ) ?: return null
                hits.first { it.id == best.id }
            } ?: return null
        if (track.proOnly) return null
        val encrypted = track.encryptedMediaUrl ?: return null
        val bitrate = if (Settings.shared.saavnAudioQuality.endsWith("320") && track.has320) 320 else 96
        val token = call("song.generateAuthToken", mapOf("url" to encrypted, "bitrate" to "$bitrate"))
        val url = token.text("auth_url") ?: return null
        val servedBitrate =
            Regex("_(\\d+)\\.mp4$")
                .find(Url(url).encodedPath)
                ?.groupValues
                ?.get(1)
                ?.toIntOrNull()
        if (token.text("status") != "success" || servedBitrate != bitrate) return null
        return DirectStream(
            uri = url,
            mimeType = "audio/mp4",
            codecs = "mp4a.40.2",
            contentLength = null,
            label = "JioSaavn ${bitrate}kbps",
            source = type,
            matchedTitle = track.title,
            matchedArtist = track.artists.joinToString(", "),
            matchedAlbum = track.album,
            matchedDurationMs = track.durationMs,
            trustedDirectId = pinned != null,
            headers = mapOf("Referer" to REFERER),
            expiresAtEpochMs =
                Url(url)
                    .parameters["Expires"]
                    ?.toLongOrNull()
                    ?.takeIf { it in 1..Long.MAX_VALUE / 1000 }
                    ?.times(1000),
        )
    }

    private suspend fun searchTracks(
        query: String,
        limit: Int,
    ): List<SaavnTrack> {
        if (query.isBlank()) return emptyList()
        val result = call("search.getResults", mapOf("q" to query, "p" to "1", "n" to "$limit"))
        return (result["results"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonObject)?.let(::parse) }
    }

    private suspend fun details(id: String): SaavnTrack? {
        val root = call("song.getDetails", mapOf("pids" to id))
        val song =
            (root["songs"] as? JsonArray)?.firstOrNull { (it as? JsonObject)?.text("id") == id } as? JsonObject
                ?: (root[id] as? JsonObject)?.takeIf { it.text("id") == id }
        return song?.let(::parse)
    }

    private suspend fun call(
        method: String,
        params: Map<String, String>,
    ): JsonObject {
        val body =
            client
                .get(BASE) {
                    (params + COMMON_PARAMS + ("__call" to method)).forEach { (key, value) -> parameter(key, value) }
                    header("Referer", REFERER)
                }.bodyAsText()
        return json.parseToJsonElement(body).jsonObject
    }

    private fun parse(obj: JsonObject): SaavnTrack? {
        val info = obj["more_info"] as? JsonObject
        val artistMap = info?.get("artistMap") as? JsonObject
        val credits =
            (artistMap.array("primary_artists") + artistMap.array("featured_artists"))
                .mapNotNull { (it as? JsonObject)?.text("name") }
                .ifEmpty {
                    artistMap
                        .array("artists")
                        .filter { (it as? JsonObject)?.text("role") == "singer" }
                        .mapNotNull { (it as? JsonObject)?.text("name") }
                }.ifEmpty {
                    obj
                        .text("subtitle")
                        .orEmpty()
                        .substringBefore(" - ")
                        .split(',')
                }.map(::webText)
                .filter { it.isNotBlank() }
                .distinct()
        val rights = info?.get("rights") as? JsonObject
        return SaavnTrack(
            id = obj.text("id") ?: return null,
            title = webText(obj.text("title") ?: return null),
            artists = credits,
            album = info?.text("album")?.let(::webText),
            image = obj.text("image")?.replace("150x150", "500x500"),
            durationMs = info?.text("duration")?.toLongOrNull()?.times(1000),
            encryptedMediaUrl = info?.text("encrypted_media_url")?.takeIf { it.length <= 64 * 1024 },
            has320 = info?.text("320kbps") == "true",
            proOnly = rights?.text("code") == "1" || rights?.text("reason")?.contains("Pro Only", ignoreCase = true) == true,
        )
    }

    private data class SaavnTrack(
        val id: String,
        val title: String,
        val artists: List<String>,
        val album: String?,
        val image: String?,
        val durationMs: Long?,
        val encryptedMediaUrl: String?,
        val has320: Boolean,
        val proOnly: Boolean,
    )

    private companion object {
        const val BASE = "https://www.jiosaavn.com/api.php"
        const val REFERER = "https://www.jiosaavn.com/"
        const val SEARCH_LIMIT = 10
        val COMMON_PARAMS = mapOf("_format" to "json", "_marker" to "0", "api_version" to "4", "ctx" to "web6dot0")
    }
}

private fun JsonObject.text(key: String): String? = (this[key] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content

private fun JsonObject?.array(key: String): List<JsonElement> = (this?.get(key) as? JsonArray).orEmpty()

/** JioSaavn's web API returns HTML entities in titles and names. */
private fun webText(value: String): String =
    value
        .replace("&quot;", "\"")
        .replace("&#039;", "'")
        .replace("&#39;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&amp;", "&")
        .replace(Regex("\\s+"), " ")
        .trim()
