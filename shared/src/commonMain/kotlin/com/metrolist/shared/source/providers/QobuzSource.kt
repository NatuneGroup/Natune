/*
 * Natune (2026)
 * Qobuz playback through signed Playback Pool accounts and squid-compatible proxy instances, preserving Natune's
 * request signatures, catalog matching, quality ids, preview rejection and progressive FLAC/MP3 streams.
 * ArchiveTune (2026) | © Rukamori — github.com/rukamori | Portions © vossgraves — github.com/vossgraves
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.source.providers

import com.metrolist.shared.archivepool.ArchivePoolRefresh
import com.metrolist.shared.archivepool.PoolAccount
import com.metrolist.shared.archivepool.PoolService
import com.metrolist.shared.network.createHttpClient
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.source.AudioSourceType
import com.metrolist.shared.source.DirectStream
import com.metrolist.shared.source.PlaybackSourceProvider
import com.metrolist.shared.source.SourceSearchResult
import com.metrolist.shared.source.SourceTrackRequest
import com.metrolist.shared.utils.md5Hex
import io.ktor.client.HttpClient
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.doubleOrNull
import kotlin.time.Clock

@Serializable
internal class QobuzPersonalAccount(
    val token: String,
    val appId: String,
    val appSecret: String,
    val label: String = "",
    val userId: String = "",
    val subscription: String = "",
    val poolId: Long? = null,
)

private val qobuzAccountJson = Json { ignoreUnknownKeys = true }

internal fun decodeQobuzAccounts(raw: String): List<QobuzPersonalAccount> {
    if (raw.isBlank()) return emptyList()
    val entries = runCatching { qobuzAccountJson.parseToJsonElement(raw) as? JsonArray }.getOrNull().orEmpty()
    return entries
        .mapNotNull { runCatching { qobuzAccountJson.decodeFromJsonElement<QobuzPersonalAccount>(it) }.getOrNull() }
        .filter { it.token.isNotBlank() && it.appId.isNotBlank() && it.appSecret.isNotBlank() }
        .distinctBy { it.token }
}

internal fun saveQobuzAccounts(accounts: List<QobuzPersonalAccount>) {
    Settings.shared.qobuzTokens = qobuzAccountJson.encodeToString(accounts)
}

class QobuzSource(
    client: HttpClient = createHttpClient(),
) : PlaybackSourceProvider {
    override val type = AudioSourceType.QOBUZ

    private val http = ProviderHttp(client)
    private val cooldownLock = Mutex()
    private val cooldownUntilMs = mutableMapOf<String, Long>()

    override fun isReady(): Boolean = accounts().isNotEmpty() || instances().isNotEmpty()

    override suspend fun search(
        query: String,
        limit: Int,
    ): List<SourceSearchResult> {
        if (query.isBlank() || limit <= 0) return emptyList()
        return firstAnswer(
            { firstAnswer(accounts(), { account -> searchAccount(account, query, limit).takeIf { it.isNotEmpty() } }) },
            { firstAnswer(orderedInstances(), { base -> searchInstance(base, query).take(limit).takeIf { it.isNotEmpty() } }) },
        ).orEmpty().map { it.toSearchResult(type) }
    }

    override suspend fun resolve(request: SourceTrackRequest): DirectStream? =
        firstAnswer(
            { withPoolAccounts(PoolService.QOBUZ, accounts()) { account -> resolveAccount(account, request) } },
            {
                firstAnswer(orderedInstances(), { base -> resolveInstance(base, request) }) { base, _ -> markInstanceFailed(base) }
            },
        )

    private fun accounts(): List<PoolAccount> {
        val personal =
            decodeQobuzAccounts(Settings.shared.qobuzTokens).map {
                PoolAccount(service = PoolService.QOBUZ.id, token = it.token, appId = it.appId, appSecret = it.appSecret)
            }
        val pooled =
            ArchivePoolRefresh.accountsFor(PoolService.QOBUZ).filter { account ->
                !account.appId.isNullOrBlank() && !account.token.isNullOrBlank() && !account.appSecret.isNullOrBlank()
            }
        return (personal + pooled).distinctBy { Triple(it.token, it.appId, it.appSecret) }
    }

    private fun instances(): List<String> = mergedInstances(Settings.shared.qobuzCustomInstances, PoolService.QOBUZ)

    private suspend fun searchAccount(
        account: PoolAccount,
        query: String,
        limit: Int,
    ): List<ProviderHit> {
        val root = api(account, "track/search", mapOf("query" to query, "limit" to "$limit", "offset" to "0"))
        return hitsFrom(root)
    }

    private suspend fun resolveAccount(
        account: PoolAccount,
        request: SourceTrackRequest,
    ): DirectStream? {
        val pinned = request.pinnedTrackId
        val hit =
            if (pinned != null) {
                val root = api(account, "track/get", mapOf("track_id" to pathId(pinned)))
                parseHit(root.obj("data") ?: root)?.takeIf { it.id == pinned }
            } else {
                searchAccount(account, request.searchQuery(), SEARCH_LIMIT).bestFor(request)
            }
        if (hit == null) return null
        val requested = requestedFormat()
        for (format in FORMATS.filter { it <= requested }) {
            val timestamp = Clock.System.now().toEpochMilliseconds() / 1000
            val signature =
                md5Hex(
                    "trackgetFileUrlformat_id${format}intentstreamtrack_id${hit.id}$timestamp${account.appSecret}",
                )
            val root =
                try {
                    api(
                        account,
                        "track/getFileUrl",
                        mapOf(
                            "request_ts" to "$timestamp",
                            "request_sig" to signature,
                            "track_id" to hit.id,
                            "format_id" to "$format",
                            "intent" to "stream",
                        ),
                    )
                } catch (error: ProviderHttpFailure) {
                    if (error.isUnavailable) continue
                    throw error
                }
            if (root.preview()) continue
            val data = root.obj("data") ?: root
            val url = data.streamUrl() ?: continue
            val probe = http.probe(url) ?: continue
            val mime = probe.progressiveMime ?: continue
            val samplingRate = (data["sampling_rate"] as? JsonPrimitive)?.doubleOrNull?.times(1000)?.toInt()
            return DirectStream(
                uri = streamUrl(url),
                mimeType = mime,
                codecs = codecsFor(mime),
                contentLength = probe.length ?: data.long("content_length"),
                label = "Qobuz $format",
                source = type,
                matchedTitle = hit.title,
                matchedArtist = hit.artists.joinToString(", ").takeIf { it.isNotBlank() },
                matchedAlbum = hit.album,
                matchedDurationMs = probe.durationMs ?: hit.durationMs,
                trustedDirectId = request.pinnedTrackId == hit.id,
                sampleRate = probe.sampleRate ?: samplingRate,
                bitDepth = probe.bitDepth ?: data.long("bit_depth")?.toInt(),
                expiresAtEpochMs = StreamUrlExpiry.fromUrl(url),
            )
        }
        return null
    }

    private suspend fun api(
        account: PoolAccount,
        path: String,
        params: Map<String, String>,
    ): JsonObject {
        val appId = requireNotNull(account.appId)
        val token = requireNotNull(account.token)
        return http
            .json(
                "$API_BASE/$path",
                params + mapOf("app_id" to appId, "user_auth_token" to token),
                headers = mapOf("X-App-Id" to appId, "X-User-Auth-Token" to token),
            ).objOrNull ?: throw ProviderProtocolFailure()
    }

    private suspend fun searchInstance(
        base: String,
        query: String,
    ): List<ProviderHit> {
        val root =
            http.json("$base/api/get-music", mapOf("q" to query, "offset" to "0")).objOrNull
                ?: throw ProviderProtocolFailure()
        return hitsFrom(root)
    }

    private suspend fun resolveInstance(
        base: String,
        request: SourceTrackRequest,
    ): DirectStream? {
        val pinned = request.pinnedTrackId?.let(::pathId)
        val hit = if (pinned == null) searchInstance(base, request.searchQuery()).bestFor(request) else null
        val id = pinned ?: hit?.id ?: return null
        val root =
            http
                .json(
                    "$base/api/download-music",
                    mapOf("track_id" to id, "quality" to "${requestedFormat()}"),
                ).objOrNull ?: throw ProviderProtocolFailure()
        if (root.preview()) return null
        val data = root.obj("data") ?: root
        val url = data.streamUrl() ?: return null
        val probe = http.probe(url) ?: return null
        val mime = probe.progressiveMime ?: return null
        return DirectStream(
            uri = streamUrl(url),
            mimeType = mime,
            codecs = codecsFor(mime),
            contentLength = probe.length ?: data.long("content_length"),
            label = "Qobuz (instance)",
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

    private fun hitsFrom(root: JsonObject): List<ProviderHit> {
        val data = root.obj("data") ?: root
        val tracks = data.obj("tracks") ?: data
        val rows = tracks.arr("items") ?: data.arr("tracks") ?: data.arr("items") ?: return emptyList()
        return rows.mapNotNull { (it as? JsonObject)?.let(::parseHit) }
    }

    private fun parseHit(row: JsonObject): ProviderHit? {
        val id = row.str("id") ?: row.str("track_id") ?: return null
        val title = row.str("title") ?: return null
        val album = row.obj("album")
        val artist =
            row.obj("performer")?.str("name") ?: row.obj("artist")?.str("name")
                ?: row.str("artist") ?: album?.obj("artist")?.str("name")
        val image =
            album?.obj("image")?.let { it.str("large") ?: it.str("small") }
                ?: (album?.get("image") as? JsonPrimitive)?.contentOrNull
        return ProviderHit(
            id = id,
            title = title,
            artists = listOfNotNull(artist),
            album = album?.str("title"),
            durationMs = row.long("duration")?.takeIf { it in 1..Long.MAX_VALUE / 1_000L }?.times(1_000L),
            isrc = row.str("isrc"),
            thumbnailUrl = image,
        )
    }

    private fun JsonObject.streamUrl(): String? {
        for (key in URL_KEYS) str(key)?.takeIf { it.startsWith("https://") }?.let { return it }
        obj("data")?.streamUrl()?.let { return it }
        for ((_, value) in this) {
            when (value) {
                is JsonObject -> {
                    value.streamUrl()?.let { return it }
                }

                is JsonPrimitive -> {
                    value.content
                        .takeIf {
                            it.startsWith("https://") && (".flac" in it || ".mp3" in it)
                        }?.let { return it }
                }

                else -> {
                    Unit
                }
            }
        }
        return null
    }

    private suspend fun orderedInstances(): List<String> {
        val now = Clock.System.now().toEpochMilliseconds()
        return cooldownLock.withLock { instances().sortedBy { (cooldownUntilMs[it] ?: 0L) > now } }
    }

    private suspend fun markInstanceFailed(base: String) {
        val until = Clock.System.now().toEpochMilliseconds() + INSTANCE_COOLDOWN_MS
        cooldownLock.withLock { cooldownUntilMs[base] = until }
    }

    private fun requestedFormat(): Int =
        when (
            Settings.shared.qobuzAudioQuality
                .trim()
                .uppercase()
        ) {
            "MP3", "5" -> 5
            "HI_RES", "7" -> 7
            "MAX", "27" -> 27
            else -> 6
        }

    private companion object {
        const val API_BASE = "https://www.qobuz.com/api.json/0.2"
        const val SEARCH_LIMIT = 25
        const val INSTANCE_COOLDOWN_MS = 60_000L
        val FORMATS = listOf(27, 7, 6, 5)
        val URL_KEYS = listOf("url", "downloadUrl", "download_url", "stream_url", "streamUrl", "link")
    }
}

private fun codecsFor(mime: String): String =
    when (mime) {
        "audio/flac" -> "flac"
        "audio/mpeg" -> "mp3"
        else -> "mp4a.40.2"
    }
