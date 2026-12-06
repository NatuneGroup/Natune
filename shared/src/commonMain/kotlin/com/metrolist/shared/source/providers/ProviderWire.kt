/*
 * Natune (2026)
 * The HTTP wire and helpers every ported Natune provider shares, after Natune's shared-data ProviderWire: bounded
 * reads, a per-request wall timeout, no redirects for credential-bearing requests, and the instance and Playback Pool
 * account lists each source walks.
 * ArchiveTune (2026) | © Rukamori — github.com/rukamori | Portions © vossgraves — github.com/vossgraves
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.source.providers

import com.metrolist.shared.archivepool.ArchivePoolRefresh
import com.metrolist.shared.archivepool.PoolAccount
import com.metrolist.shared.archivepool.PoolService
import com.metrolist.shared.network.QuietHttpFailures
import com.metrolist.shared.network.bodyAsTextLimited
import com.metrolist.shared.source.AudioSourceType
import com.metrolist.shared.source.SourceSearchResult
import com.metrolist.shared.source.SourceTrackRequest
import com.metrolist.shared.source.TrackMatching
import com.metrolist.shared.utils.Logger
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.prepareGet
import io.ktor.client.request.prepareRequest
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.URLProtocol
import io.ktor.http.Url
import io.ktor.http.contentType
import io.ktor.utils.io.readBuffer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.io.readByteArray
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import kotlin.time.Instant

private const val TAG = "ProviderWire"

class ProviderHttpFailure(
    val status: Int,
) : IllegalStateException("Provider HTTP $status") {
    /** The account or token behind the request was refused, as opposed to a transient or catalog failure. */
    val isAuthRejection: Boolean get() = status == 401 || status == 403
    internal val isUnavailable: Boolean get() = status == 400 || status == 404 || status == 422
}

class ProviderProtocolFailure : IllegalStateException("Invalid or unavailable provider response")

class ProviderRequestTimeout : IllegalStateException("Provider request timed out")

internal class ProviderReply(
    val status: Int,
    val body: String,
)

/** Per-request wall timeout, bounded reads, and no redirect that could carry account headers to another host. */
internal class ProviderHttp(
    client: HttpClient,
    private val timeoutMs: Long = DEFAULT_TIMEOUT_MS,
) {
    private val http =
        client.config {
            followRedirects = false
            expectSuccess = false
        }

    suspend fun json(
        url: String,
        params: Map<String, String> = emptyMap(),
        headers: Map<String, String> = emptyMap(),
        body: JsonObject? = null,
        method: HttpMethod? = null,
    ): JsonElement {
        val raw = text(url, params, headers, body, method)
        return try {
            Json.parseToJsonElement(raw)
        } catch (_: Exception) {
            throw ProviderProtocolFailure()
        }
    }

    suspend fun text(
        url: String,
        params: Map<String, String> = emptyMap(),
        headers: Map<String, String> = emptyMap(),
        body: JsonObject? = null,
        method: HttpMethod? = null,
    ): String {
        val reply = exchange(url, params, headers, body, method)
        if (reply.status !in 200..299) throw ProviderHttpFailure(reply.status)
        return reply.body
    }

    suspend fun exchange(
        url: String,
        params: Map<String, String> = emptyMap(),
        headers: Map<String, String> = emptyMap(),
        body: JsonObject? = null,
        method: HttpMethod? = null,
    ): ProviderReply =
        withContext(QuietHttpFailures) {
            withTimeoutOrNull(timeoutMs) { request(url, params, headers, body, method) }
                ?: throw ProviderRequestTimeout()
        }

    private suspend fun request(
        url: String,
        params: Map<String, String>,
        headers: Map<String, String>,
        body: JsonObject?,
        method: HttpMethod?,
    ): ProviderReply =
        try {
            val requestMethod = method ?: if (body == null) HttpMethod.Get else HttpMethod.Post
            http
                .prepareRequest(url) {
                    this.method = requestMethod
                    if (headers.keys.none { it.equals(HttpHeaders.Accept, ignoreCase = true) }) {
                        header(HttpHeaders.Accept, "application/json")
                    }
                    header(HttpHeaders.UserAgent, USER_AGENT)
                    params.forEach { (key, value) -> parameter(key, value) }
                    headers.forEach { (key, value) -> header(key, value) }
                    if (body != null) {
                        contentType(ContentType.Application.Json)
                        setBody(body.toString())
                    }
                }.execute { response ->
                    val text = response.bodyAsTextLimited(MAX_BODY_BYTES) ?: throw ProviderProtocolFailure()
                    ProviderReply(
                        status = response.status.value,
                        body = text,
                    )
                }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (failure: ProviderHttpFailure) {
            throw failure
        } catch (failure: ProviderProtocolFailure) {
            throw failure
        } catch (_: Exception) {
            // Never propagate the original exception: its message can carry a credential-bearing URL or body.
            throw ProviderProtocolFailure()
        }

    /** Reads only the media signature and FLAC stream info; a CDN ignoring Range cannot buffer the whole file. */
    suspend fun probe(
        url: String,
        requestHeaders: Map<String, String> = emptyMap(),
    ): AudioProbe? =
        withTimeoutOrNull(timeoutMs) {
            try {
                http
                    .prepareGet(streamUrl(url)) {
                        header(HttpHeaders.Range, "bytes=0-41")
                        header(HttpHeaders.Accept, "audio/*,*/*;q=0.8")
                        requestHeaders.forEach { (key, value) -> header(key, value) }
                    }.execute { response ->
                        if (response.status.value !in 200..299) return@execute null
                        val type =
                            response.headers[HttpHeaders.ContentType]
                                ?.substringBefore(';')
                                ?.lowercase()
                                .orEmpty()
                        if ("json" in type || "html" in type) return@execute null
                        val channel = response.bodyAsChannel()
                        val prefix =
                            try {
                                channel.readBuffer(42L).readByteArray()
                            } finally {
                                channel.cancel(null)
                            }
                        val flac =
                            prefix.size == 42 && prefix.decodeToString(endIndex = 4) == "fLaC" &&
                                prefix[4].toInt() and 0x7f == 0 && prefix[5] == 0.toByte() &&
                                prefix[6] == 0.toByte() && prefix[7] == 34.toByte()
                        if (prefix.isEmpty()) return@execute null
                        var packed = 0L
                        if (flac) for (index in 18..25) packed = (packed shl 8) or (prefix[index].toLong() and 255)
                        val rate = if (flac) (packed ushr 44).toInt().takeIf { it in 1..655_350 } else null
                        val depth = if (flac) (((packed ushr 36) and 31).toInt() + 1).takeIf { it in 4..32 } else null
                        val samples = packed and ((1L shl 36) - 1)
                        val total =
                            response.headers[HttpHeaders.ContentRange]?.substringAfter('/')?.toLongOrNull()
                                ?: response.headers[HttpHeaders.ContentLength]?.toLongOrNull()?.takeIf { response.status.value != 206 }
                        AudioProbe(
                            mime = type,
                            length = total?.takeIf { it > 0 },
                            sampleRate = rate,
                            bitDepth = depth,
                            durationMs = rate?.let { (samples * 1000L / it).takeIf { duration -> duration > 0 } },
                            headers = response.headers,
                            signature = prefix,
                        )
                    }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                null
            }
        }

    companion object {
        const val DEFAULT_TIMEOUT_MS = 4_000L
        const val MAX_BODY_BYTES = 2 * 1024 * 1024
        const val USER_AGENT = "Natune"
    }
}

internal fun JsonObject.str(key: String): String? = (get(key) as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() && it != "null" }

internal fun JsonObject.obj(key: String): JsonObject? = get(key) as? JsonObject

internal fun JsonObject.arr(key: String): JsonArray? = get(key) as? JsonArray

internal fun JsonObject.long(key: String): Long? =
    (get(key) as? JsonPrimitive)?.let { it.longOrNull ?: it.contentOrNull?.toDoubleOrNull()?.toLong() }

internal fun JsonObject.flag(key: String): Boolean = (get(key) as? JsonPrimitive)?.booleanOrNull == true

internal fun JsonObject.preview(): Boolean =
    flag("sample") || flag("preview") ||
        str("type")?.lowercase() in setOf("preview", "sample") ||
        str("assetPresentation").equals("PREVIEW", ignoreCase = true) ||
        str("trackPresentation").equals("PREVIEW", ignoreCase = true) ||
        obj("data")?.preview() == true

internal class AudioProbe(
    val mime: String,
    val length: Long?,
    val sampleRate: Int?,
    val bitDepth: Int?,
    val durationMs: Long?,
    val headers: Headers,
    private val signature: ByteArray,
) {
    val isFlac: Boolean get() = sampleRate != null && bitDepth != null

    val progressiveMime: String?
        get() =
            when {
                isFlac -> "audio/flac"

                isMp3 -> "audio/mpeg"

                signature.size >= 12 && signature.decodeToString(4, 8) == "ftyp" &&
                    mime in setOf("audio/mp4", "audio/x-m4a", "video/mp4", "application/octet-stream", "") -> "audio/mp4"

                signature.size >= 7 && signature[0].toInt() and 0xff == 0xff &&
                    signature[1].toInt() and 0xf6 == 0xf0 && mime == "audio/aac" -> "audio/aac"

                else -> null
            }
    val isMp3: Boolean
        get() {
            if (signature.size < 4) return false
            if (signature.decodeToString(endIndex = 3) == "ID3") return true
            val second = signature[1].toInt() and 0xff
            val third = signature[2].toInt() and 0xff
            val layer = (second ushr 1) and 3
            return signature[0].toInt() and 0xff == 0xff && second and 0xe0 == 0xe0 &&
                (second ushr 3) and 3 != 1 && layer == 1 && third ushr 4 in 1..14 && (third ushr 2) and 3 != 3
        }
}

internal val JsonElement.objOrNull: JsonObject? get() = this as? JsonObject

/** An HTTPS base URL without credentials, query or fragment, trailing slashes removed; null when it is anything else. */
internal fun httpsEndpointOrNull(value: String): String? {
    val trimmed = value.trim()
    if (!trimmed.startsWith("https://", ignoreCase = true) || '?' in trimmed || '#' in trimmed) return null
    val url = runCatching { Url(trimmed) }.getOrNull() ?: return null
    val valid =
        url.protocol == URLProtocol.HTTPS &&
            url.host.isNotBlank() &&
            url.user.isNullOrEmpty() &&
            url.password.isNullOrEmpty() &&
            url.parameters.isEmpty() &&
            url.fragment.isEmpty()
    return trimmed.trimEnd('/').takeIf { valid }
}

/** A stream URL must be HTTPS and carry no user info. */
internal fun streamUrl(value: String): String {
    val url = Url(value)
    require(
        value.startsWith("https://", ignoreCase = true) && url.protocol == URLProtocol.HTTPS &&
            url.host.isNotBlank() && url.user.isNullOrEmpty() && url.password.isNullOrEmpty(),
    ) {
        "Provider stream requires HTTPS"
    }
    return value
}

/** Provider ids travel in paths and queries, so only plain identifier characters are accepted. */
internal fun pathId(id: String): String {
    require(id.isNotBlank() && id.length <= 256 && id != "." && id != ".." && id.all { it.isLetterOrDigit() || it in "_-." }) {
        "Invalid provider id"
    }
    return id
}

/** A user's instance list: one URL per line or comma separated, invalid entries dropped. */
internal fun parseInstanceList(raw: String): List<String> =
    raw
        .split('\n', ',', ';')
        .mapNotNull(::httpsEndpointOrNull)
        .distinct()

/** ArchivePool's instances first while it is on, then the user's own instances as the fallback, deduplicated. */
internal fun mergedInstances(
    custom: String,
    service: PoolService,
): List<String> = (ArchivePoolRefresh.instancesFor(service).mapNotNull(::httpsEndpointOrNull) + parseInstanceList(custom)).distinct()

/** One catalog hit, the shape every ported provider reduces its search rows to. */
internal data class ProviderHit(
    val id: String,
    val title: String,
    val artists: List<String>,
    val album: String?,
    val durationMs: Long?,
    val isrc: String? = null,
    val thumbnailUrl: String? = null,
    val qualityLabel: String? = null,
    val rawJson: String? = null,
) {
    fun candidate() = TrackMatching.Candidate(id, title, artists, album, durationMs)

    fun toSearchResult(source: AudioSourceType) =
        SourceSearchResult(
            source = source,
            trackId = id,
            title = title,
            artist = artists.joinToString(", "),
            album = album,
            thumbnailUrl = thumbnailUrl,
            durationMs = durationMs,
            qualityLabel = qualityLabel,
        )
}

internal fun SourceTrackRequest.target() = TrackMatching.Target(title, artists, album, durationMs)

/** The query every provider searches with: the title and the lead artist. */
internal fun SourceTrackRequest.searchQuery(): String = listOf(title, artists.firstOrNull().orEmpty()).joinToString(" ").trim()

internal fun List<ProviderHit>.bestFor(request: SourceTrackRequest): ProviderHit? {
    val best = TrackMatching.best(request.target(), map { it.candidate() }) ?: return null
    return first { it.id == best.id }
}

/**
 * Walks [attempts] in order and returns the first non-null answer. A failure moves on to the next attempt; when every
 * attempt failed and none answered "no match", the last failure is rethrown so the caller logs why the source gave up.
 */
internal suspend fun <A, R : Any> firstAnswer(
    attempts: List<A>,
    resolve: suspend (A) -> R?,
    onFailure: suspend (A, Exception) -> Unit = { _, _ -> },
): R? {
    var failure: Exception? = null
    var answered = false
    for (attempt in attempts) {
        try {
            val answer = resolve(attempt)
            answered = true
            if (answer != null) return answer
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Exception) {
            failure = error
            onFailure(attempt, error)
        }
    }
    if (!answered) failure?.let { throw it }
    return null
}

internal suspend fun <R : Any> firstAnswer(vararg routes: suspend () -> R?): R? =
    firstAnswer(routes.asList(), resolve = { route -> route() })

/**
 * Tries each Playback Pool account for [service] in turn. An account the provider refuses (401/403) is reported dead to
 * the pool once, so the next refresh stops handing it out.
 */
internal suspend fun <R : Any> withPoolAccounts(
    service: PoolService,
    accounts: List<PoolAccount> = ArchivePoolRefresh.accountsFor(service),
    resolve: suspend (PoolAccount) -> R?,
): R? =
    firstAnswer(accounts, resolve) { account, error ->
        if ((error as? ProviderHttpFailure)?.isAuthRejection == true) {
            Logger.w(TAG, "${service.id} pool account ${account.id} was refused; reporting it")
            ArchivePoolRefresh.reportDeadAccount(account, service, reason = "auth_${error.status}")
        }
    }

/** Only absolute authorization windows are understood here; a URL with an unknown lifetime stays unknown. */
internal object StreamUrlExpiry {
    fun fromUrl(url: String): Long? {
        val parameters =
            url
                .substringBefore('#')
                .substringAfter('?', "")
                .split('&')
                .filter { it.isNotEmpty() }
                .groupBy({ it.substringBefore('=').lowercase() }, { decode(it.substringAfter('=', "")) })
        if ("x-amz-date" in parameters || "x-amz-expires" in parameters) {
            val date = parameters["x-amz-date"]?.singleOrNull() ?: return null
            val seconds = parameters["x-amz-expires"]?.singleOrNull()?.toLongOrNull() ?: return null
            if (seconds !in 0L..7L * 24 * 60 * 60) return null
            val issuedAt = amzDate(date) ?: return null
            return issuedAt + seconds * 1_000L
        }
        // Qobuz's signed CDN URLs use an absolute Unix `etsp`, not a relative cache lifetime.
        parameters["etsp"]?.let { return epochSeconds(it.singleOrNull()) }
        // Deezer/Akamai CDN tokens embed an absolute exp in their signed token.
        for (name in listOf("hdnts", "hdntl", "__token__")) {
            val tokens = parameters[name] ?: continue
            val token = tokens.singleOrNull() ?: return null
            val expires = token.split('~').filter { it.substringBefore('=') == "exp" }
            return epochSeconds(expires.singleOrNull()?.substringAfter('='))
        }
        if ("signature" in parameters && "key-pair-id" in parameters) {
            return epochSeconds(parameters["expires"]?.singleOrNull())
        }
        return null
    }

    private fun epochSeconds(value: String?): Long? = value?.toLongOrNull()?.takeIf { it in 0L..Long.MAX_VALUE / 1_000L }?.times(1_000L)

    private fun amzDate(value: String): Long? {
        if (value.length != 16 || value[8] != 'T' || value[15] != 'Z') return null
        val iso =
            "${value.substring(0, 4)}-${value.substring(4, 6)}-${value.substring(6, 8)}" +
                "T${value.substring(9, 11)}:${value.substring(11, 13)}:${value.substring(13, 15)}Z"
        return runCatching { Instant.parse(iso).toEpochMilliseconds() }.getOrNull()
    }

    /** Signature timestamps and tokens are ASCII; unsupported escapes stay unreadable rather than guessed. */
    private fun decode(value: String): String =
        buildString {
            var index = 0
            while (index < value.length) {
                if (value[index] == '%' && index + 2 < value.length) {
                    val byte = value.substring(index + 1, index + 3).toIntOrNull(16)
                    if (byte != null && byte in 0..127) {
                        append(byte.toChar())
                        index += 3
                        continue
                    }
                }
                append(value[index++])
            }
        }
}
