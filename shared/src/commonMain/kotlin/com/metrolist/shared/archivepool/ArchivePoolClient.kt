/*
 * Natune (2026)
 * ArchivePool HTTP client: status, accounts, sources, instances, discovery and report endpoints, with enc:1 field
 * decryption, primary-then-fallback failover, refusal backoff and ETag revalidation.
 * ArchiveTune (2026) | © Rukamori — github.com/rukamori | Portions © vossgraves — github.com/vossgraves
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.archivepool

import com.metrolist.shared.BuildConfig
import com.metrolist.shared.deviceconnect.DeviceCrypto
import com.metrolist.shared.network.ExpectedHttpFailureStatusCodes
import com.metrolist.shared.network.bodyAsTextLimited
import com.metrolist.shared.network.createHttpClient
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.source.providers.httpsEndpointOrNull
import com.metrolist.shared.utils.Logger
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.prepareRequest
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.time.Clock

/**
 * Client for the ArchivePool backend. Authenticated endpoints send `Authorization: Bearer <readKey>` plus
 * `X-Pool-Client: v2`; sensitive fields come back as `enc:1:<b64 iv>:<b64 ciphertext+tag>` and are decrypted
 * with an AES-256-GCM key derived from the read key. The primary host is tried first; 402 or a 5xx (except
 * 503) falls over to the fallback host, while 401/403/429/503 are refusals that back off per `Retry-After`.
 */
internal class ArchivePoolClient(
    private val primaryBaseUrl: String,
    private val readKey: String,
    httpClient: HttpClient? = null,
    private val fallbackBaseUrl: String =
        ArchivePoolConfig.DEFAULT_FALLBACK
            .takeIf {
                primaryBaseUrl == ArchivePoolConfig.DEFAULT_PRIMARY
            }.orEmpty(),
) {
    private val http = httpClient?.withoutRedirects() ?: sharedHttp
    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }

    private val etagCache = mutableMapOf<String, EtaggedBody>()
    private val backoffDeadlines = mutableMapOf<Pair<String, Boolean>, Long>()
    private val requestLock = Mutex()

    private val aesKey: ByteArray by lazy {
        DeviceCrypto.sha256((KEY_SALT_PREFIX + readKey.trim()).encodeToByteArray())
    }

    suspend fun status(): PoolStatus? {
        val body = fetch(STATUS_PATH) ?: return null
        val root = parseElement(body) as? JsonObject ?: return null
        val payload = (root["status"] as? JsonObject) ?: root
        return runCatching { json.decodeFromString(PoolStatus.serializer(), payload.toString()) }.getOrNull()
    }

    suspend fun accounts(services: List<PoolService> = PoolService.entries): List<PoolAccount> = accountsOrNull(services).orEmpty()

    suspend fun sources(): Map<String, List<PoolAccount>> = sourcesOrNull().orEmpty()

    suspend fun instances(service: PoolService): List<PoolInstance> = instancesOrNull(service).orEmpty()

    private suspend fun instancesOrNull(service: PoolService): List<PoolInstance>? =
        fetchInstancesFromPath("/api/instances/${service.id}", service, auth = readKey.isNotBlank())
            ?: fetchInstancesFromPath("/api/discovery/${service.discoverySlug}", service, auth = false)

    private suspend fun fetchInstancesFromPath(
        path: String,
        service: PoolService,
        auth: Boolean,
    ): List<PoolInstance>? {
        val body = fetch(path, auth = auth) ?: return null
        val root = parseElement(body) ?: return null
        return extractInstances(root, service.id)
    }

    private fun extractInstances(
        root: JsonElement,
        serviceId: String,
    ): List<PoolInstance>? {
        val out = mutableListOf<PoolInstance>()
        val seen = mutableSetOf<String>()

        fun addElement(el: JsonElement) {
            val instance =
                when (el) {
                    is JsonPrimitive -> {
                        val url = el.contentOrNull?.let(::httpsEndpointOrNull) ?: return
                        PoolInstance(service = serviceId, baseUrl = url)
                    }

                    is JsonObject -> {
                        parseInstance(el, serviceId)
                    }

                    else -> {
                        null
                    }
                } ?: return
            if (seen.add(instance.baseUrl)) out += instance
        }

        when (root) {
            is JsonArray -> {
                root.forEach(::addElement)
            }

            is JsonObject -> {
                val prioritizedKeys = listOf("streaming", "instances", "api", "urls", "hosts", "data")
                val arrays = prioritizedKeys.mapNotNull { root[it] as? JsonArray }
                val entries = arrays.ifEmpty { root.values.filterIsInstance<JsonArray>() }
                if (entries.isEmpty()) return null
                entries.forEach { it.forEach(::addElement) }
            }

            else -> {
                return null
            }
        }
        return out
    }

    suspend fun report(
        id: Long,
        service: PoolService,
        reason: String? = null,
    ): Boolean {
        val payload =
            buildJsonObject {
                put("id", id)
                put("service", service.id)
                put("kind", "account")
                put("report", reason ?: "auth_refused")
            }.toString()
        return fetch(
            path = REPORT_PATH,
            auth = true,
            encrypted = true,
            method = HttpMethod.Post,
            payload = payload,
        ) != null
    }

    suspend fun refresh(previous: PoolSnapshot?): PoolSnapshot? {
        val accounts = if (readKey.isNotBlank()) accountsOrNull(PoolService.entries) else null
        val sources = if (readKey.isNotBlank()) sourcesOrNull() else null
        val instances = PoolService.entries.associateWith { service -> instancesOrNull(service) }
        if (accounts == null && sources == null && instances.values.all { it == null }) return null
        return PoolSnapshot(
            accounts = accounts ?: previous?.accounts.orEmpty(),
            instances =
                instances.flatMap { (service, found) ->
                    found ?: previous?.instances.orEmpty().filter { service.matches(it.service) }
                },
            sources = sources ?: previous?.sources.orEmpty(),
            fetchedAtEpochMs = nowEpochMs(),
        )
    }

    private suspend fun accountsOrNull(services: List<PoolService>): List<PoolAccount>? {
        val body = fetch(ACCOUNTS_PATH, auth = true, encrypted = true) ?: return null
        val root = parseElement(body) ?: return null
        val accounts = mutableListOf<PoolAccount>()
        if (root is JsonArray) {
            root.forEach { element -> (element as? JsonObject)?.let { accounts += parseAccount(it, "") } }
            return accounts.filter { account -> services.isEmpty() || services.any { it.matches(account.service) } }
        }
        val rootObject = root as? JsonObject ?: return null
        val targets =
            if (services.isEmpty()) {
                rootObject.keys.toList()
            } else {
                services.flatMap { listOf(it.id, it.discoverySlug) }.distinct()
            }
        if (targets.none(rootObject::containsKey)) return null
        for (serviceId in targets) {
            when (val node = rootObject[serviceId]) {
                is JsonArray -> {
                    node.forEach { element ->
                        (element as? JsonObject)?.let { accounts += parseAccount(it, serviceId) }
                    }
                }

                is JsonObject -> {
                    val nested = node["accounts"] as? JsonArray
                    if (nested != null) {
                        nested.forEach { element ->
                            (element as? JsonObject)?.let { accounts += parseAccount(it, serviceId) }
                        }
                    } else {
                        accounts += parseAccount(node, serviceId)
                    }
                }

                else -> {
                    Unit
                }
            }
        }
        return accounts
    }

    private suspend fun sourcesOrNull(): Map<String, List<PoolAccount>>? {
        val body = fetch(SOURCES_PATH, auth = true, encrypted = true) ?: return null
        val root = parseElement(body) as? JsonObject ?: return null
        val pool = (root["pool"] as? JsonObject) ?: root
        val result = linkedMapOf<String, List<PoolAccount>>()
        for ((serviceId, node) in pool) {
            val array =
                when (node) {
                    is JsonArray -> node
                    is JsonObject -> node["accounts"] as? JsonArray
                    else -> null
                } ?: continue
            val accounts = array.mapNotNull { it as? JsonObject }.map { parseAccount(it, serviceId) }
            if (accounts.isNotEmpty()) result[serviceId] = accounts
        }
        return result.takeIf { it.isNotEmpty() || root["pool"] is JsonObject }
    }

    private suspend fun fetch(
        path: String,
        auth: Boolean = false,
        encrypted: Boolean = false,
        method: HttpMethod = HttpMethod.Get,
        payload: String? = null,
    ): String? =
        requestLock.withLock {
            val primary = httpsEndpointOrNull(primaryBaseUrl) ?: return@withLock null
            if (auth && readKey.isBlank()) return@withLock null
            val fallback = httpsEndpointOrNull(fallbackBaseUrl).takeIf { !auth && method == HttpMethod.Get }
            if (isBackingOff(primary, auth)) return@withLock null
            for (baseUrl in listOfNotNull(primary, fallback).distinct()) {
                if (isBackingOff(baseUrl, auth)) continue
                val url = baseUrl.trimEnd('/') + path
                val cached = if (method == HttpMethod.Get) etagCache[url] else null
                val reply =
                    try {
                        withTimeoutOrNull(REQUEST_TIMEOUT_MS) {
                            http
                                .prepareRequest(url) {
                                    this.method = method
                                    attributes.put(ExpectedHttpFailureStatusCodes, EXPECTED_FAILURE_CODES)
                                    if (auth) header(HttpHeaders.Authorization, "Bearer $readKey")
                                    if (encrypted) header(POOL_CLIENT_HEADER, POOL_CLIENT_VERSION)
                                    if (cached != null) header(HttpHeaders.IfNoneMatch, cached.etag)
                                    if (payload != null) setBody(TextContent(payload, ContentType.Application.Json))
                                }.execute { response ->
                                    PoolReply(
                                        status = response.status,
                                        body = if (response.status.isSuccess()) response.bodyAsTextLimited(MAX_RESPONSE_BYTES) else null,
                                        etag = response.headers[HttpHeaders.ETag],
                                        retryAfter = response.headers[HttpHeaders.RetryAfter],
                                    )
                                }
                        }
                    } catch (cancel: CancellationException) {
                        throw cancel
                    } catch (_: Exception) {
                        null
                    }
                if (reply == null) {
                    if (method == HttpMethod.Get) continue
                    return@withLock null
                }
                val status = reply.status
                when {
                    status == HttpStatusCode.NotModified -> {
                        return@withLock cached?.body
                    }

                    status.isSuccess() -> {
                        val body = reply.body ?: return@withLock null
                        if (method == HttpMethod.Get) {
                            if (reply.etag != null) etagCache[url] = EtaggedBody(reply.etag, body) else etagCache.remove(url)
                        }
                        backoffDeadlines.remove(baseUrl to auth)
                        return@withLock body
                    }

                    method == HttpMethod.Get && isFailoverStatus(status) -> {
                        continue
                    }

                    isRefusalStatus(status) -> {
                        noteBackoff(baseUrl, auth, status, reply.retryAfter)
                        return@withLock null
                    }

                    else -> {
                        Logger.w(TAG, "ArchivePool HTTP ${status.value} for $path")
                        return@withLock null
                    }
                }
            }
            null
        }

    private fun isFailoverStatus(status: HttpStatusCode): Boolean =
        status.value == 402 || (status.value >= 500 && status != HttpStatusCode.ServiceUnavailable)

    private fun isRefusalStatus(status: HttpStatusCode): Boolean =
        status.value == 401 || status.value == 403 || status.value == 429 || status.value == 503

    private fun isBackingOff(
        baseUrl: String,
        authenticated: Boolean,
    ): Boolean = (backoffDeadlines[baseUrl to authenticated] ?: 0L) > nowEpochMs()

    private fun noteBackoff(
        baseUrl: String,
        authenticated: Boolean,
        status: HttpStatusCode,
        retryAfterHeader: String?,
    ) {
        val seconds = retryAfterHeader?.trim()?.toLongOrNull()?.coerceIn(0L, MAX_RETRY_AFTER_SECONDS) ?: 60L
        if (seconds <= 0L) return
        val deadline = nowEpochMs() + seconds * 1000L
        if (status == HttpStatusCode.Unauthorized || status == HttpStatusCode.Forbidden) {
            if (authenticated) backoffDeadlines[baseUrl to true] = deadline
        } else {
            backoffDeadlines[baseUrl to true] = deadline
            backoffDeadlines[baseUrl to false] = deadline
        }
    }

    private fun parseElement(text: String): JsonElement? = runCatching { json.parseToJsonElement(text) }.getOrNull()

    private fun parseAccount(
        element: JsonObject,
        fallbackService: String,
    ): PoolAccount =
        PoolAccount(
            id = element.longValue("id"),
            service = element.text("service") ?: fallbackService,
            token = element.text("token") ?: element.text("accessToken"),
            refreshToken = element.text("refreshToken"),
            countryCode = element.text("countryCode"),
            appId = element.text("appId"),
            appSecret = element.text("appSecret"),
            arl = element.text("arl"),
            session = element.text("session") ?: element.text("mediaUserToken"),
            baseUrl = element.text("baseUrl"),
            bypassToken = element.text("bypassToken"),
            turnstileJwt = element.text("turnstileJwt"),
            turnstileJwtExpiresAtMs = element.longValue("turnstileJwtExpiresAtMs"),
            premium = element.boolValue("premium"),
            expiresAtEpochMs = element.longValue("expiresAt") ?: element.longValue("expiresAtEpochMs"),
        )

    private fun parseInstance(
        element: JsonObject,
        fallbackService: String,
    ): PoolInstance? {
        val baseUrl =
            (element.text("baseUrl") ?: element.text("url") ?: element.text("host"))
                ?.let(::httpsEndpointOrNull) ?: return null
        return PoolInstance(
            service = element.text("service") ?: fallbackService,
            baseUrl = baseUrl,
            latencyMs = element.longValue("latencyMs"),
            premium = element.boolValue("premium"),
            status = element.text("status").orEmpty(),
        )
    }

    private fun JsonObject.text(name: String): String? {
        val raw = (this[name] as? JsonPrimitive)?.contentOrNull?.trim() ?: return null
        if (raw.isEmpty()) return null
        return decryptEncrypted(raw)
    }

    private fun JsonObject.longValue(name: String): Long? = (this[name] as? JsonPrimitive)?.longOrNull

    private fun JsonObject.boolValue(name: String): Boolean = (this[name] as? JsonPrimitive)?.booleanOrNull ?: false

    @OptIn(ExperimentalEncodingApi::class)
    private fun decryptEncrypted(value: String): String? {
        if (!value.startsWith(ENCRYPTED_PREFIX)) return value
        if (readKey.isBlank()) return null
        return runCatching {
            val separator = value.indexOf(':', ENCRYPTED_PREFIX.length)
            if (separator < 0) return null
            val iv = Base64.Default.decode(value.substring(ENCRYPTED_PREFIX.length, separator))
            val ciphertext = Base64.Default.decode(value.substring(separator + 1))
            if (iv.size != 12 || ciphertext.size < 16) return null
            DeviceCrypto.aesGcmDecrypt(aesKey, iv + ciphertext, ByteArray(0)).decodeToString()
        }.getOrNull()
    }

    private fun nowEpochMs(): Long = Clock.System.now().toEpochMilliseconds()

    private class EtaggedBody(
        val etag: String,
        val body: String,
    )

    private class PoolReply(
        val status: HttpStatusCode,
        val body: String?,
        val etag: String?,
        val retryAfter: String?,
    )

    companion object {
        private const val TAG = "ArchivePool"
        private const val STATUS_PATH = "/api/status"
        private const val ACCOUNTS_PATH = "/api/accounts"
        private const val SOURCES_PATH = "/api/sources"
        private const val REPORT_PATH = "/api/report"
        private const val POOL_CLIENT_HEADER = "X-Pool-Client"
        private const val POOL_CLIENT_VERSION = "v2"
        private const val ENCRYPTED_PREFIX = "enc:1:"
        private const val KEY_SALT_PREFIX = "archivepool-client:"
        private const val REQUEST_TIMEOUT_MS = 12_000L
        private const val MAX_RESPONSE_BYTES = 2 * 1024 * 1024
        private const val MAX_RETRY_AFTER_SECONDS = 6L * 60L * 60L
        private val EXPECTED_FAILURE_CODES = setOf(401, 402, 403, 404, 429, 500, 502, 503, 504)
        private val sharedHttp by lazy { createHttpClient().withoutRedirects() }

        private fun HttpClient.withoutRedirects(): HttpClient =
            config {
                followRedirects = false
                expectSuccess = false
            }

        fun resolveConfiguredBaseUrl(): String {
            val value = Settings.shared.archivePoolCustomBaseUrl.ifBlank { BuildConfig.ARCHIVEPOOL_BASE_URL }
            return httpsEndpointOrNull(value.ifBlank { ArchivePoolConfig.DEFAULT_PRIMARY }).orEmpty()
        }

        fun resolveConfiguredReadKey(): String {
            val settings = Settings.shared
            val key =
                settings.archivePoolCustomReadKey.trim().ifBlank {
                    BuildConfig.ARCHIVEPOOL_READ_KEY
                        .trim()
                        .takeIf { settings.archivePoolCustomBaseUrl.isBlank() }
                        .orEmpty()
                }
            return key.takeUnless { it.any(Char::isWhitespace) }.orEmpty()
        }
    }
}
