/*
 * Natune (2026)
 * The once-per-day Monochrome scrape: it reads the operator's Monochrome site, finds the tracks API servers its web
 * player is built against, checks that each one answers, and caches the working list for every platform.
 * ArchiveTune (2026) | © Rukamori — github.com/rukamori | Portions © vossgraves — github.com/vossgraves
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.source

import androidx.compose.runtime.snapshotFlow
import com.metrolist.shared.BuildConfig
import com.metrolist.shared.network.createHttpClient
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.source.providers.ProviderHttp
import com.metrolist.shared.source.providers.arr
import com.metrolist.shared.source.providers.httpsEndpointOrNull
import com.metrolist.shared.source.providers.str
import com.metrolist.shared.utils.Logger
import io.ktor.http.URLBuilder
import io.ktor.http.URLProtocol
import io.ktor.http.Url
import io.ktor.http.encodedPath
import io.ktor.http.takeFrom
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlin.time.Clock

private const val TAG = "MonochromeScrape"

/**
 * Discovers the web player's tracks servers in the background. Only a usable list advances the daily refresh window.
 */
object MonochromeScrape {
    private const val INTERVAL_MS = 24L * 60L * 60L * 1000L
    private const val RETRY_MS = 30L * 60L * 1000L
    private const val DEFAULT_SITE = "https://monochrome.st"
    private const val DEFAULT_TRACKS_API = "https://tracks.monochrome.st"
    private val lock = Mutex()
    private val http by lazy { ProviderHttp(createHttpClient(), timeoutMs = 4_000L) }
    private val site = httpsEndpointOrNull(BuildConfig.MONOCHROME_BASE_URL)

    fun apiBases(): List<String> {
        if (site == null) return emptyList()
        val cached =
            Settings.shared.monochromeApiBases
                .lineSequence()
                .mapNotNull(::httpsEndpointOrNull)
                .toList()
        return (cached + listOfNotNull(DEFAULT_TRACKS_API.takeIf { site == DEFAULT_SITE })).distinct()
    }

    suspend fun refreshIfDue(): Boolean =
        lock.withLock {
            val lastScrape = Settings.shared.monochromeLastScrapeMs
            val age = now() - lastScrape
            if (lastScrape > 0L && age in 0 until INTERVAL_MS && apiBases().isNotEmpty()) true else refresh()
        }

    suspend fun refreshNow(): Boolean = lock.withLock { refresh() }

    suspend fun maintain() {
        snapshotFlow { Settings.shared.monochromeEnabled }.collectLatest { enabled ->
            if (!enabled) return@collectLatest
            while (true) {
                val refreshed = refreshIfDue()
                val next = Settings.shared.monochromeLastScrapeMs + INTERVAL_MS - now()
                delay(if (refreshed) next.coerceIn(1_000L, INTERVAL_MS) else RETRY_MS)
            }
        }
    }

    private suspend fun refresh(): Boolean {
        val configuredSite = site ?: return false
        val scraped =
            try {
                scrape(configuredSite)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                Logger.w(TAG, "Monochrome server discovery failed")
                return false
            }
        if (scraped.isEmpty() || !Settings.shared.monochromeEnabled) return false
        val settings = Settings.shared
        settings.monochromeApiBases = scraped.joinToString("\n")
        settings.monochromeLastScrapeMs = now()
        settings.flush()
        return true
    }

    private suspend fun scrape(site: String): List<String> {
        val page = http.text("$site/", headers = mapOf("Accept" to "text/html"))
        val origin = Url(site)
        val candidates = LinkedHashSet<String>()
        val feeds = LinkedHashSet<String>()
        val scripts =
            SCRIPT_SRC
                .findAll(page)
                .mapNotNull { resolveScript(site, origin, it.groupValues[2]) }
                .distinct()
                .take(4)
        for (bundleUrl in scripts) {
            val bundle =
                runCatching { http.text(bundleUrl, headers = mapOf("Accept" to "*/*")) }
                    .onFailure { if (it is CancellationException) throw it }
                    .getOrNull() ?: continue
            DEFAULT_API.findAll(bundle).take(8).forEach { found -> httpsEndpointOrNull(found.groupValues[1])?.let(candidates::add) }
            API_CONSTANT.findAll(bundle).take(8).forEach { found -> httpsEndpointOrNull(found.value)?.let(candidates::add) }
            feeds += uptimeFeeds(bundle)
        }
        for (feed in feeds.take(3)) candidates += serversFromFeed(feed)
        return candidates.take(8).filter { answers(it) }
    }

    /** The uptime feeds the web player reads more servers from, when the bundle lists any. */
    private fun uptimeFeeds(bundle: String): List<String> {
        val list = INSTANCES_URLS.find(bundle)?.groupValues?.get(1) ?: return emptyList()
        return QUOTED_URL
            .findAll(list)
            .mapNotNull { httpsEndpointOrNull(it.groupValues[1]) }
            .take(3)
            .toList()
    }

    private suspend fun serversFromFeed(feed: String): List<String> {
        val root =
            runCatching { http.json(feed) }
                .onFailure { if (it is CancellationException) throw it }
                .getOrNull() as? JsonObject ?: return emptyList()
        return root
            .arr("api")
            .orEmpty()
            .asSequence()
            .mapNotNull { entry ->
                when (entry) {
                    is JsonObject -> entry.str("url")
                    is JsonPrimitive -> entry.contentOrNull
                    else -> null
                }?.let(::httpsEndpointOrNull)
            }.take(8)
            .toList()
    }

    /** A server counts only when its track search answers with the shape the source reads. */
    private suspend fun answers(base: String): Boolean =
        try {
            val root = http.json("$base/search/tracks", params = mapOf("q" to PROBE_QUERY, "limit" to "1")) as? JsonObject
            root?.get("tracks") is JsonArray
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            false
        }

    private fun resolveScript(
        site: String,
        origin: Url,
        path: String,
    ): String? =
        runCatching { URLBuilder("$site/").takeFrom(path).build() }
            .getOrNull()
            ?.takeIf {
                it.protocol == URLProtocol.HTTPS && it.host.equals(origin.host, ignoreCase = true) && it.port == origin.port &&
                    it.user.isNullOrEmpty() && it.password.isNullOrEmpty() && it.encodedPath.endsWith(".js")
            }?.toString()

    private fun now(): Long = Clock.System.now().toEpochMilliseconds()

    private val SCRIPT_SRC = Regex("""<script\b[^>]*\ssrc\s*=\s*(["'])([^"']+)\1""", RegexOption.IGNORE_CASE)
    private val DEFAULT_API = Regex("""api\s*:\s*\[\s*\{\s*url\s*:\s*["'](https://[^"']+)["']""")
    private val API_CONSTANT = Regex("""https://tracks\.[a-z0-9.-]+[a-z0-9]""")
    private val INSTANCES_URLS = Regex("""INSTANCES_URLS\s*:\s*\[([^\]]*)\]""")
    private val QUOTED_URL = Regex("""["'](https://[^"']+)["']""")

    /** Any short query works; the probe only checks the response shape. */
    private const val PROBE_QUERY = "a"
}
