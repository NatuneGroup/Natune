/*
 * Natune (2026)
 * Tidal playback through the user's or Playback Pool's bearer account and public HiFi instances, with full-track
 * matching, preview rejection, instance cooldowns and progressive-only manifests for Metrolist's players.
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
import com.metrolist.shared.utils.systemCountryCode
import io.ktor.client.HttpClient
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.time.Clock

class TidalSource(
    client: HttpClient = createHttpClient(),
) : PlaybackSourceProvider {
    override val type = AudioSourceType.TIDAL

    private val http = ProviderHttp(client)
    private val json = Json { ignoreUnknownKeys = true }
    private val cooldownLock = Mutex()
    private val cooldownUntilMs = mutableMapOf<String, Long>()

    private data class AccountRoute(
        val token: String,
        val countryCode: String?,
        val poolAccount: PoolAccount? = null,
    )

    override fun isReady(): Boolean =
        accountRoutes().isNotEmpty() || mergedInstances(Settings.shared.tidalCustomInstances, PoolService.TIDAL).isNotEmpty()

    override suspend fun search(
        query: String,
        limit: Int,
    ): List<SourceSearchResult> {
        if (query.isBlank() || limit <= 0) return emptyList()
        return firstAnswer(
            { firstAnswer(accountRoutes(), { route -> searchAccount(route, query, limit).takeIf { it.isNotEmpty() } }) },
            { firstAnswer(orderedInstances(), { base -> searchInstance(base, query, limit).takeIf { it.isNotEmpty() } }) },
        ).orEmpty().map { it.toSearchResult(type) }
    }

    override suspend fun resolve(request: SourceTrackRequest): DirectStream? =
        firstAnswer(
            {
                firstAnswer(accountRoutes(), { route -> resolveAccount(route, request) }) { route, error ->
                    val account = route.poolAccount
                    if (account != null && (error as? ProviderHttpFailure)?.isAuthRejection == true) {
                        ArchivePoolRefresh.reportDeadAccount(account, PoolService.TIDAL, "auth_${error.status}")
                    }
                }
            },
            {
                firstAnswer(orderedInstances(), { base -> resolveInstance(base, request) }) { base, _ ->
                    markInstanceFailed(base)
                }
            },
        )

    private fun accountRoutes(): List<AccountRoute> {
        val settings = Settings.shared
        val configuredCountry =
            settings.tidalCountryCode
                .trim()
                .uppercase()
                .takeIf { it.length == 2 && it.all(Char::isLetter) }
        val personal =
            settings.tidalAccessToken
                .trim()
                .takeIf { it.isNotEmpty() && it.none(Char::isWhitespace) }
                ?.let { AccountRoute(it, configuredCountry) }
        val pooled =
            ArchivePoolRefresh.accountsFor(PoolService.TIDAL).mapNotNull { account ->
                account.token?.trim()?.takeIf { it.isNotEmpty() && it.none(Char::isWhitespace) }?.let { token ->
                    AccountRoute(
                        token,
                        configuredCountry ?: account.countryCode
                            ?.trim()
                            ?.uppercase()
                            ?.takeIf { it.length == 2 },
                        account,
                    )
                }
            }
        return listOfNotNull(personal) + pooled
    }

    private fun countryParams(route: AccountRoute): Map<String, String> {
        val country = route.countryCode ?: systemCountryCode().uppercase().takeIf { it.length == 2 && it.all(Char::isLetter) }
        return buildMap {
            country?.let { put("countryCode", it) }
            put("deviceType", "BROWSER")
        }
    }

    private suspend fun searchAccount(
        route: AccountRoute,
        query: String,
        limit: Int,
    ): List<ProviderHit> {
        val root =
            http
                .json(
                    "$API_BASE/search/tracks",
                    countryParams(route) + mapOf("query" to query, "limit" to "$limit", "offset" to "0"),
                    headers = mapOf("Authorization" to "Bearer ${route.token}"),
                ).objOrNull ?: throw ProviderProtocolFailure()
        return hitsFrom(root)
    }

    private suspend fun accountTrack(
        route: AccountRoute,
        id: String,
    ): ProviderHit {
        val root =
            http
                .json(
                    "$API_BASE/tracks/${pathId(id)}",
                    countryParams(route),
                    headers = mapOf("Authorization" to "Bearer ${route.token}"),
                ).objOrNull ?: throw ProviderProtocolFailure()
        return parseHit(root.obj("data") ?: root) ?: throw ProviderProtocolFailure()
    }

    private suspend fun resolveAccount(
        route: AccountRoute,
        request: SourceTrackRequest,
    ): DirectStream? {
        val hit =
            request.pinnedTrackId?.let { accountTrack(route, it) }
                ?: searchAccount(route, request.searchQuery(), SEARCH_LIMIT).bestFor(request)
                ?: return null
        return progressiveForQualities(hit, request.pinnedTrackId == hit.id) { quality ->
            http
                .json(
                    "$API_BASE/tracks/${pathId(hit.id)}/playbackinfopostpaywall",
                    mapOf("audioquality" to quality, "playbackmode" to "STREAM", "assetpresentation" to "FULL"),
                    headers = mapOf("Authorization" to "Bearer ${route.token}"),
                ).objOrNull ?: throw ProviderProtocolFailure()
        }
    }

    private suspend fun searchInstance(
        base: String,
        query: String,
        limit: Int,
    ): List<ProviderHit> {
        val root =
            http
                .json(
                    "$base/search",
                    mapOf("s" to query, "limit" to "$limit", "offset" to "0"),
                ).objOrNull ?: throw ProviderProtocolFailure()
        return hitsFrom(root)
    }

    private suspend fun resolveInstance(
        base: String,
        request: SourceTrackRequest,
    ): DirectStream? {
        val pinned = request.pinnedTrackId?.let(::pathId)
        val hit = if (pinned == null) searchInstance(base, request.searchQuery(), SEARCH_LIMIT).bestFor(request) else null
        val trackId = pinned ?: hit?.id ?: return null
        return progressiveForQualities(hit, pinned != null) { quality ->
            http.json("$base/track/", mapOf("id" to trackId, "quality" to quality)).objOrNull ?: throw ProviderProtocolFailure()
        }
    }

    private suspend fun progressiveForQualities(
        hit: ProviderHit?,
        trustedDirectId: Boolean,
        fetch: suspend (String) -> JsonObject,
    ): DirectStream? {
        val requested = requestedQuality()
        val tiers = if (requested in DASH_ONLY_TIERS) listOf(requested, "LOSSLESS") else listOf(requested)
        for (quality in tiers) {
            val root =
                try {
                    fetch(quality)
                } catch (error: ProviderHttpFailure) {
                    if (error.isUnavailable) continue
                    throw error
                }
            progressiveManifest(root, hit, quality, trustedDirectId)?.let { return it }
        }
        return null
    }

    private fun hitsFrom(root: JsonObject): List<ProviderHit> {
        val data = root.obj("data") ?: root
        val rows = data.arr("items") ?: root.arr("items") ?: data.arr("tracks") ?: return emptyList()
        return rows.mapNotNull { element -> (element as? JsonObject)?.let { row -> parseHit(row.obj("item") ?: row) } }
    }

    private fun parseHit(row: JsonObject): ProviderHit? {
        val id = row.str("id") ?: return null
        val title = row.str("title") ?: row.str("name") ?: return null
        val artists =
            row
                .arr("artists")
                .orEmpty()
                .mapNotNull { (it as? JsonObject)?.str("name") }
                .ifEmpty { listOfNotNull(row.obj("artist")?.str("name")) }
        val album = row.obj("album")
        val cover = album?.str("cover")?.replace('-', '/')
        return ProviderHit(
            id = id,
            title = title,
            artists = artists,
            album = album?.str("title") ?: album?.str("name"),
            durationMs = row.long("duration")?.takeIf { it in 1..Long.MAX_VALUE / 1_000L }?.times(1_000L),
            isrc = row.str("isrc"),
            thumbnailUrl = cover?.let { "https://resources.tidal.com/images/$it/640x640.jpg" },
            qualityLabel = row.str("audioQuality"),
        )
    }

    @OptIn(ExperimentalEncodingApi::class)
    private suspend fun progressiveManifest(
        envelope: JsonObject,
        hit: ProviderHit?,
        quality: String,
        trustedDirectId: Boolean,
    ): DirectStream? {
        val data = envelope.obj("data") ?: envelope
        if (envelope.preview() || data.preview()) return null
        val encoded = data.str("manifest") ?: return null
        val text =
            try {
                Base64.decode(encoded.trim()).decodeToString(throwOnInvalidSequence = true).trim()
            } catch (_: Exception) {
                throw ProviderProtocolFailure()
            }
        // Metrolist's source players accept progressive audio, not the DASH manifest used by HI_RES.
        if (text.startsWith("<")) return null
        val manifest = runCatching { json.parseToJsonElement(text).objOrNull }.getOrNull() ?: throw ProviderProtocolFailure()
        if (manifest.preview() || manifest.str("keyId") != null ||
            manifest.str("encryptionType")?.equals("NONE", ignoreCase = true) == false
        ) {
            return null
        }
        val mime =
            manifest
                .str("mimeType")
                ?.substringBefore(';')
                ?.lowercase()
                ?.replace("audio/x-flac", "audio/flac")
                ?.takeIf { it in PROGRESSIVE_MIME_TYPES } ?: return null
        val url =
            manifest.arr("urls").orEmpty().firstNotNullOfOrNull { value ->
                val candidate = (value as? JsonPrimitive)?.contentOrNull ?: return@firstNotNullOfOrNull null
                runCatching { streamUrl(candidate) }.getOrNull()
            } ?: return null
        val probe = http.probe(url)?.takeIf { it.progressiveMime == mime } ?: return null
        val codecs =
            manifest.str("codecs") ?: when (mime) {
                "audio/flac" -> "flac"
                "audio/mpeg" -> "mp3"
                else -> "mp4a.40.2"
            }
        return DirectStream(
            uri = url,
            mimeType = mime,
            codecs = codecs,
            contentLength = probe.length,
            label = "Tidal $quality",
            source = type,
            matchedTitle = hit?.title,
            matchedArtist = hit?.artists?.joinToString(", ")?.takeIf { it.isNotBlank() },
            matchedAlbum = hit?.album,
            matchedDurationMs = probe.durationMs ?: hit?.durationMs,
            trustedDirectId = trustedDirectId,
            sampleRate = probe.sampleRate ?: manifest.long("sampleRate")?.toInt(),
            bitDepth = probe.bitDepth ?: manifest.long("bitDepth")?.toInt(),
            expiresAtEpochMs = StreamUrlExpiry.fromUrl(url),
        )
    }

    private suspend fun orderedInstances(): List<String> {
        val instances = mergedInstances(Settings.shared.tidalCustomInstances, PoolService.TIDAL)
        val now = Clock.System.now().toEpochMilliseconds()
        return cooldownLock.withLock { instances.sortedBy { (cooldownUntilMs[it] ?: 0L) > now } }
    }

    private suspend fun markInstanceFailed(base: String) {
        val until = Clock.System.now().toEpochMilliseconds() + INSTANCE_COOLDOWN_MS
        cooldownLock.withLock { cooldownUntilMs[base] = until }
    }

    private fun requestedQuality(): String =
        when (
            Settings.shared.tidalAudioQuality
                .trim()
                .uppercase()
        ) {
            "FLAC" -> {
                "LOSSLESS"
            }

            "AAC_320" -> {
                "HIGH"
            }

            else -> {
                Settings.shared.tidalAudioQuality
                    .trim()
                    .uppercase()
                    .takeIf { it in QUALITIES } ?: "LOSSLESS"
            }
        }

    private companion object {
        const val API_BASE = "https://api.tidal.com/v1"
        const val SEARCH_LIMIT = 25
        const val INSTANCE_COOLDOWN_MS = 60_000L
        val QUALITIES = setOf("HIGH", "LOW", "LOSSLESS", "HI_RES_LOSSLESS", "HI_RES")
        val DASH_ONLY_TIERS = setOf("HI_RES_LOSSLESS", "HI_RES")
        val PROGRESSIVE_MIME_TYPES = setOf("audio/flac", "audio/mp4", "audio/aac", "audio/mpeg")
    }
}
