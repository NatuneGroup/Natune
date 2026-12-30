/*
 * Natune (2026)
 * ArchivePool client models: pool accounts, instances, status categories and the cached combined snapshot.
 * ArchiveTune (2026) | © Rukamori — github.com/rukamori | Portions © vossgraves — github.com/vossgraves
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.archivepool

import kotlinx.serialization.Serializable

/** Every streaming service the pool tracks. [id] is the wire name used in paths and query parameters. */
enum class PoolService(
    val id: String,
    val discoverySlug: String = id,
) {
    TIDAL("tidal"),
    QOBUZ("qobuz"),
    DEEZER("deezer"),
    AMAZON_MUSIC("amazon-music", "amazon"),
    APPLE_MUSIC("apple-music", "apple"),
    ;

    internal fun matches(value: String): Boolean =
        value.equals(id, ignoreCase = true) || value.equals(discoverySlug, ignoreCase = true) || value.equals(name, ignoreCase = true)
}

/**
 * One pool account. Sensitive fields (token, refreshToken, arl, appId, appSecret, session) arrive as
 * `enc:1:` payloads and are decrypted by the client; [expiresAtEpochMs] is read from `expiresAt`.
 */
@Serializable
data class PoolAccount(
    val id: Long? = null,
    val service: String = "",
    val token: String? = null,
    val refreshToken: String? = null,
    val countryCode: String? = null,
    val appId: String? = null,
    val appSecret: String? = null,
    val arl: String? = null,
    val session: String? = null,
    val baseUrl: String? = null,
    val bypassToken: String? = null,
    val turnstileJwt: String? = null,
    val turnstileJwtExpiresAtMs: Long? = null,
    val premium: Boolean = false,
    val expiresAtEpochMs: Long? = null,
)

/** One public backend instance advertised for a service. */
@Serializable
data class PoolInstance(
    val service: String = "",
    val baseUrl: String = "",
    val latencyMs: Long? = null,
    val premium: Boolean = false,
    val status: String = "",
)

/** One health category from `/api/status`. */
@Serializable
data class PoolCategory(
    val service: String = "",
    val kind: String = "",
    val label: String = "",
    val total: Int = 0,
    val alive: Int = 0,
    val premium: Int = 0,
    val dead: Int = 0,
    val pending: Int = 0,
    val uptimePct: Double? = null,
    val lastCheckedAt: String? = null,
    val health: String = "",
)

/** Payload of `GET /api/status`. */
@Serializable
data class PoolStatus(
    val generatedAt: String? = null,
    val categories: List<PoolCategory> = emptyList(),
)

/** Combined result of one full refresh, persisted as JSON between refreshes. */
@Serializable
data class PoolSnapshot(
    val accounts: List<PoolAccount> = emptyList(),
    val instances: List<PoolInstance> = emptyList(),
    val sources: Map<String, List<PoolAccount>> = emptyMap(),
    val fetchedAtEpochMs: Long = 0L,
    val configurationId: String? = null,
)

object ArchivePoolConfig {
    const val DEFAULT_PRIMARY = "https://archivepool.vercel.app"
    const val DEFAULT_FALLBACK = "https://archivepool.natune.workers.dev"
}
