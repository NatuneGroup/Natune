/*
 * Natune (2026)
 * Apple Music catalog search through personal and Playback Pool developer/media-user tokens. Natune's playback route
 * yields FairPlay HLS, which Metrolist's direct-source pipeline cannot admit, so this source never claims readiness.
 * ArchiveTune (2026) | © Rukamori — github.com/rukamori | Portions © vossgraves — github.com/vossgraves
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.source.providers

import com.metrolist.shared.archivepool.ArchivePoolRefresh
import com.metrolist.shared.archivepool.PoolService
import com.metrolist.shared.network.createHttpClient
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.source.AudioSourceType
import com.metrolist.shared.source.DirectStream
import com.metrolist.shared.source.PlaybackSourceProvider
import com.metrolist.shared.source.SourceSearchResult
import com.metrolist.shared.source.SourceTrackRequest
import com.metrolist.shared.utils.systemCountryCode
import com.metrolist.shared.youtube.GlobalYouTube
import io.ktor.client.HttpClient
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonObject
import kotlin.time.Clock

class AppleMusicSource(
    client: HttpClient = createHttpClient(),
) : PlaybackSourceProvider {
    override val type = AudioSourceType.APPLE

    private val http = ProviderHttp(client)
    private val storefrontLock = Mutex()
    private val storefrontCache = mutableMapOf<String, Pair<String, Long>>()

    private data class AppleAccount(
        val developerToken: String,
        val mediaUserToken: String?,
    )

    override fun isReady(): Boolean = false

    override suspend fun search(
        query: String,
        limit: Int,
    ): List<SourceSearchResult> {
        if (query.isBlank() || limit <= 0) return emptyList()
        val hits =
            firstAnswer(accounts(), { account -> searchAccount(account, query, limit).takeIf { it.isNotEmpty() } })
                .orEmpty()
        return hits.map { it.toSearchResult(type) }
    }

    override suspend fun resolve(request: SourceTrackRequest): DirectStream? = null

    private fun accounts(): List<AppleAccount> {
        val settings = Settings.shared
        val personal =
            settings.appleMusicDevToken.trim().takeIf { it.isNotEmpty() }?.let { developer ->
                AppleAccount(developer, settings.appleMusicMediaUserToken.trim().takeIf { it.isNotEmpty() })
            }
        val pooled =
            ArchivePoolRefresh.accountsFor(PoolService.APPLE_MUSIC).mapNotNull { account ->
                account.token?.trim()?.takeIf { it.isNotEmpty() }?.let { developer ->
                    AppleAccount(developer, account.session?.trim()?.takeIf { it.isNotEmpty() })
                }
            }
        return listOfNotNull(personal) + pooled
    }

    private suspend fun searchAccount(
        account: AppleAccount,
        query: String,
        limit: Int,
    ): List<ProviderHit> {
        val storefront = storefront(account) ?: return emptyList()
        val root =
            http
                .json(
                    "$API_BASE/v1/catalog/$storefront/search",
                    params = mapOf("term" to query, "types" to "songs", "limit" to "${limit.coerceAtMost(25)}"),
                    headers = headers(account),
                ).objOrNull ?: throw ProviderProtocolFailure()
        val rows =
            root
                .obj("results")
                ?.obj("songs")
                ?.arr("data")
                .orEmpty()
        return rows.mapNotNull { (it as? JsonObject)?.let(::parseHit) }
    }

    private suspend fun storefront(account: AppleAccount): String? {
        val mediaToken = account.mediaUserToken
        if (mediaToken == null) return configuredStorefront()
        val now = Clock.System.now().toEpochMilliseconds()
        storefrontLock.withLock {
            storefrontCache[mediaToken]?.let { (storefront, fetchedAt) ->
                if (now - fetchedAt < STOREFRONT_CACHE_MS) return storefront
            }
        }
        val resolved =
            http
                .json("$API_BASE/v1/me/storefront", headers = headers(account))
                .objOrNull
                ?.arr("data")
                ?.firstOrNull()
                ?.let { it as? JsonObject }
                ?.str("id")
                ?: configuredStorefront()
        if (resolved != null) {
            storefrontLock.withLock { storefrontCache[mediaToken] = resolved to now }
        }
        return resolved
    }

    private fun configuredStorefront(): String? {
        val configured =
            Settings.shared.contentCountry
                .takeUnless { it == GlobalYouTube.SYSTEM }
                .orEmpty()
        return (configured.ifBlank { systemCountryCode() }).lowercase().takeIf { it.length == 2 && it.all(Char::isLetter) }
    }

    private fun headers(account: AppleAccount): Map<String, String> =
        buildMap {
            put("Authorization", "Bearer ${account.developerToken}")
            account.mediaUserToken?.let { put("Media-User-Token", it) }
            put("Origin", "https://music.apple.com")
            put("Referer", "https://music.apple.com/")
        }

    private fun parseHit(row: JsonObject): ProviderHit? {
        val id = row.str("id") ?: return null
        val attributes = row.obj("attributes") ?: return null
        val title = attributes.str("name") ?: return null
        val artist = attributes.str("artistName")
        return ProviderHit(
            id = id,
            title = title,
            artists = listOfNotNull(artist),
            album = attributes.str("albumName"),
            durationMs = attributes.long("durationInMillis"),
            isrc = attributes.str("isrc"),
            thumbnailUrl =
                attributes
                    .obj("artwork")
                    ?.str("url")
                    ?.replace("{w}", "600")
                    ?.replace("{h}", "600"),
            qualityLabel = Settings.shared.appleMusicAudioQuality,
        )
    }

    private companion object {
        const val API_BASE = "https://amp-api.music.apple.com"
        const val STOREFRONT_CACHE_MS = 24L * 60L * 60L * 1000L
    }
}
