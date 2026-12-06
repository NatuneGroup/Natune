/*
 * Natune (2026)
 * Amazon Music through the original authorized instance protocol: local operator tokens, pool-scoped instance
 * credentials, v2 then v1 lookup, and only unencrypted progressive results (never Amazon CENC media).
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
import io.ktor.client.HttpClient
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlin.time.Clock

class AmazonSource(
    client: HttpClient = createHttpClient(),
) : PlaybackSourceProvider {
    override val type = AudioSourceType.AMAZON
    override val supportsSearch = false

    private val http = ProviderHttp(client)

    private data class InstanceRoute(
        val base: String,
        val operatorToken: String?,
        val turnstileJwt: String?,
        val turnstileJwtExpiresAtMs: Long?,
        val poolAccount: PoolAccount? = null,
    )

    override fun isReady(): Boolean = routes().isNotEmpty()

    /** Amazon's instance API resolves by title/artist and has no standalone catalog-search endpoint. */
    override suspend fun search(
        query: String,
        limit: Int,
    ): List<SourceSearchResult> = emptyList()

    override suspend fun resolve(request: SourceTrackRequest): DirectStream? {
        val artist =
            request.artists
                .firstOrNull()
                ?.trim()
                .orEmpty()
        if (request.title.isBlank() || artist.isBlank()) return null
        return firstAnswer(routes(), { route -> resolveInstance(route, request, artist) }, { route, error ->
            val account = route.poolAccount
            if (account != null && (error as? ProviderHttpFailure)?.isAuthRejection == true) {
                ArchivePoolRefresh.reportDeadAccount(account, PoolService.AMAZON_MUSIC, "auth_${error.status}")
            }
        })
    }

    private fun routes(): List<InstanceRoute> {
        val settings = Settings.shared
        val localOperator = settings.amazonOperatorToken.trim().takeIf { it.isNotEmpty() }
        val local =
            if (localOperator == null) {
                emptyList()
            } else {
                parseInstanceList(settings.amazonCustomInstances).map { base ->
                    InstanceRoute(base, localOperator, turnstileJwt = null, turnstileJwtExpiresAtMs = null)
                }
            }
        val now = Clock.System.now().toEpochMilliseconds()
        val pooled =
            ArchivePoolRefresh.accountsFor(PoolService.AMAZON_MUSIC).mapNotNull { account ->
                val base = account.baseUrl?.let(::httpsEndpointOrNull) ?: return@mapNotNull null
                val operator = account.bypassToken?.trim()?.takeIf { it.isNotEmpty() }
                val jwt =
                    account.turnstileJwt?.trim()?.takeIf {
                        it.isNotEmpty() && account.turnstileJwtExpiresAtMs?.let { expiry -> expiry - JWT_GUARD_MS > now } != false
                    }
                if (operator == null && jwt == null) return@mapNotNull null
                InstanceRoute(base, operator, jwt, account.turnstileJwtExpiresAtMs, account)
            }
        return (local + pooled).distinctBy { it.base }
    }

    private suspend fun resolveInstance(
        route: InstanceRoute,
        request: SourceTrackRequest,
        artist: String,
    ): DirectStream? {
        val params =
            buildMap {
                put("track", request.title)
                put("artist", artist)
                request.album?.takeIf { it.isNotBlank() }?.let { put("album", it) }
                request.durationMs?.takeIf { it > 0 }?.let { put("duration", "${(it + 500) / 1000}") }
            }
        val headers = route.turnstileJwt?.let { mapOf("X-Turnstile-JWT" to it) }.orEmpty()
        var root: JsonObject? = null
        var generation2 = false
        if (!route.operatorToken.isNullOrBlank()) {
            val reply =
                http.exchange(
                    "${route.base}/api/v2/track/",
                    params + mapOf("quality" to quality2(), "intent" to "stream"),
                    headers + ("Authorization" to "Bearer ${route.operatorToken}"),
                )
            val parsed = runCatching { Json.parseToJsonElement(reply.body).objOrNull }.getOrNull()
            val envelope = parsed?.containsKey("playback") == true || parsed?.containsKey("schema_version") == true
            when {
                reply.status in 200..299 -> {
                    root = parsed ?: throw ProviderProtocolFailure()
                    generation2 = true
                }

                reply.status == 404 && !envelope -> {
                    Unit
                }

                else -> {
                    throw ProviderHttpFailure(reply.status)
                }
            }
        }
        if (root == null) {
            if (route.turnstileJwt == null) return null
            val oldParams =
                params +
                    mapOf(
                        "album" to request.album.orEmpty(),
                        "duration" to params["duration"].orEmpty(),
                        "quality" to quality1(),
                    )
            root = http.json("${route.base}/api/track/", oldParams, headers).objOrNull
                ?: throw ProviderProtocolFailure()
        }
        val response = requireNotNull(root)
        if (response.preview()) return null
        val payload: JsonObject
        val metadata: JsonObject
        if (generation2) {
            val major = response.str("schema_version")?.substringBefore('.')
            if (major != null && major !in setOf("1", "2")) throw ProviderProtocolFailure()
            payload = response.arr("playback").orEmpty().mapNotNull { it as? JsonObject }.firstOrNull { candidate ->
                candidate.str("kind").equals("audio", ignoreCase = true) &&
                    candidate.str("delivery").equals("direct", ignoreCase = true) &&
                    (candidate.str("source") ?: response.str("selected_source"))?.equals("amazon", ignoreCase = true) != false &&
                    !candidate.preview() && !candidate.isProtected()
            } ?: return null
            metadata = response.obj("track") ?: return null
        } else {
            payload = sequenceOf(response, response.obj("data"), response.obj("track"), response.obj("result"))
                .filterNotNull()
                .firstOrNull { it.str("stream_url") != null } ?: return null
            metadata = payload
        }
        if (payload.preview() || payload.isProtected() || response.isProtected()) return null
        val url = payload.str(if (generation2) "url" else "stream_url") ?: return null
        val probe = http.probe(url)?.takeIf { it.progressiveMime == "audio/mp4" } ?: return null
        val title = metadata.str("title") ?: metadata.str("name") ?: return null
        val artists =
            metadata.arr("artists").orEmpty().mapNotNull(::creditName).ifEmpty {
                listOfNotNull(creditName(metadata["artist"]))
            }
        val seconds = (metadata["duration"] as? JsonPrimitive)?.doubleOrNull
        val duration =
            metadata.long("duration_ms") ?: seconds?.takeIf { it.isFinite() && it > 0 }?.let {
                if (it > 10_000) it.toLong() else (it * 1000).toLong()
            }
        return DirectStream(
            uri = streamUrl(url),
            mimeType = "audio/mp4",
            codecs = payload.str("codec").orEmpty(),
            contentLength = probe.length ?: payload.long("content_length"),
            label = "Amazon Music",
            source = type,
            matchedTitle = title,
            matchedArtist = artists.joinToString(", ").takeIf { it.isNotBlank() },
            matchedAlbum = creditName(metadata["album"]),
            matchedDurationMs = duration,
            sampleRate = payload.positive("sample_rate_hz", "sampleRateHz", "sample_rate", "sampleRate"),
            bitDepth = payload.positive("bit_depth", "bitDepth"),
            expiresAtEpochMs = StreamUrlExpiry.fromUrl(url),
        )
    }

    private fun JsonObject.isProtected(): Boolean =
        listOf("drm", "encryption", "decryption", "decryption_key", "decryptionKey")
            .any { key ->
                obj(key)?.isNotEmpty() == true || str(key)?.lowercase()?.let { it !in setOf("false", "none", "clear") } == true
            }

    private fun creditName(element: JsonElement?): String? =
        ((element as? JsonPrimitive)?.contentOrNull ?: (element as? JsonObject)?.let { it.str("name") ?: it.str("title") })
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

    private fun JsonObject.positive(vararg keys: String): Int? =
        keys.firstNotNullOfOrNull { key -> long(key)?.takeIf { it in 1..Int.MAX_VALUE.toLong() }?.toInt() }

    private fun quality2(): String =
        when (
            Settings.shared.amazonAudioQuality
                .trim()
                .uppercase()
        ) {
            "ULTRA_HD", "HI_RES_LOSSLESS" -> "HI_RES_LOSSLESS"
            "STANDARD", "HIGH" -> "HIGH"
            "LOW" -> "LOW"
            else -> "LOSSLESS"
        }

    private fun quality1(): String =
        when (quality2()) {
            "HI_RES_LOSSLESS" -> "UHD"
            "LOSSLESS" -> "HD"
            "HIGH" -> "SD_HIGH"
            "LOW" -> "SD_LOW"
            else -> "SD_MEDIUM"
        }

    private companion object {
        const val JWT_GUARD_MS = 5 * 60 * 1000L
    }
}
