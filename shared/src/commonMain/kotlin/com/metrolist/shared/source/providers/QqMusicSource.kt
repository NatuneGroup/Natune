/*
 * Natune (2026)
 * QQ Music's desktop search/detail RPC and entitled plain-resource minting, ported without the QMC decryption route:
 * only unencrypted FLAC/MP3 and checked clear HLS are playable by Metrolist's source pipeline.
 * ArchiveTune (2026) | © Rukamori — github.com/rukamori | Portions © vossgraves — github.com/vossgraves
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.source.providers

import com.metrolist.shared.network.createHttpClient
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.source.AudioSourceType
import com.metrolist.shared.source.DirectStream
import com.metrolist.shared.source.PlaybackSourceProvider
import com.metrolist.shared.source.SourceSearchResult
import com.metrolist.shared.source.SourceTrackRequest
import io.ktor.client.HttpClient
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlin.random.Random

class QqMusicSource(
    client: HttpClient = createHttpClient(),
) : PlaybackSourceProvider {
    override val type = AudioSourceType.QQ

    private val http = ProviderHttp(client)
    private val guid = List(32) { HEX_DIGITS[Random.Default.nextInt(HEX_DIGITS.length)] }.joinToString("")

    private data class QqAccount(
        val uin: String,
        val musicKey: String,
        val loginType: Int,
    ) {
        fun gtk(): Int = musicKey.fold(5381) { hash, char -> ((hash shl 5) + hash + char.code) and Int.MAX_VALUE }

        fun cookie(): String = "uin=$uin; qqmusic_uin=$uin; qm_keyst=$musicKey; qqmusic_key=$musicKey"
    }

    override fun isReady(): Boolean = account() != null

    override suspend fun search(
        query: String,
        limit: Int,
    ): List<SourceSearchResult> {
        if (query.isBlank() || limit <= 0) return emptyList()
        return searchHits(query, limit.coerceAtMost(50)).map { it.toSearchResult(type) }
    }

    override suspend fun resolve(request: SourceTrackRequest): DirectStream? {
        val account = account() ?: return null
        val pinned = request.pinnedTrackId
        val hit =
            if (pinned != null) {
                track(pinned).takeIf { it.id == pinned } ?: return null
            } else {
                searchHits(request.searchQuery(), SEARCH_LIMIT).bestFor(request) ?: return null
            }
        val raw = hit.rawJson?.let { runCatching { Json.parseToJsonElement(it).objOrNull }.getOrNull() }
        val mediaMid = raw?.obj("file")?.str("media_mid") ?: raw?.str("media_mid") ?: (hit.id + hit.id)
        val (prefix, extension) =
            when (
                Settings.shared.qqMusicAudioQuality
                    .trim()
                    .uppercase()
            ) {
                "HIGH" -> "M800" to ".mp3"
                "STANDARD" -> "M500" to ".mp3"
                else -> "F000" to ".flac"
            }
        for ((module, method) in VKEY_MODULES) {
            val data =
                rpc(
                    module,
                    method,
                    buildJsonObject {
                        put("uin", account.uin)
                        put("guid", guid)
                        put("ctx", 0)
                        put("loginflag", 1)
                        put("platform", "20")
                        putJsonArray("songmid") { add(hit.id) }
                        putJsonArray("filename") { add("$prefix$mediaMid$extension") }
                        putJsonArray("songtype") { add(raw?.long("type") ?: 0L) }
                    },
                    account = account,
                    auth = true,
                    allowRefusal = true,
                ) ?: continue
            val entry = data.arr("midurlinfo")?.firstOrNull() as? JsonObject ?: continue
            val path = entry.str("purl") ?: continue
            val pathWithoutQuery = path.substringBefore('?').lowercase()
            if (ENCRYPTED_CONTAINER.containsMatchIn(pathWithoutQuery)) continue
            val cdn =
                data.arr("sip").orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.firstOrNull {
                    it.startsWith("https://") && !it.startsWith("https://ws")
                } ?: DEFAULT_CDN
            val url =
                runCatching {
                    streamUrl(if (path.startsWith("http", ignoreCase = true)) path else cdn.trimEnd('/') + "/" + path.trimStart('/'))
                }.getOrNull() ?: continue
            if (pathWithoutQuery.endsWith(".m3u8")) {
                val playlist = http.text(url, headers = mapOf("Accept" to "application/vnd.apple.mpegurl"))
                if (!playlist.isClearRecordingPlaylist()) continue
                return directStream(hit, url, "application/x-mpegURL", "", pinned != null)
            }
            val probe = http.probe(url) ?: continue
            val stream =
                when {
                    probe.isFlac -> directStream(hit, url, "audio/flac", "flac", pinned != null)
                    probe.isMp3 -> directStream(hit, url, "audio/mpeg", "mp3", pinned != null)
                    else -> continue
                }
            return stream.copy(
                contentLength = probe.length,
                sampleRate = probe.sampleRate,
                bitDepth = probe.bitDepth,
                matchedDurationMs = probe.durationMs ?: stream.matchedDurationMs,
            )
        }
        return null
    }

    private suspend fun searchHits(
        query: String,
        limit: Int,
    ): List<ProviderHit> {
        val data =
            rpc(
                "music.search.SearchCgiService",
                "DoSearchForQQMusicDesktop",
                buildJsonObject {
                    put("grp", 1)
                    put("num_per_page", limit)
                    put("page_num", 1)
                    put("query", query)
                    put("search_type", 0)
                },
            ) ?: return emptyList()
        return data.obj("body")?.obj("song")?.arr("list").orEmpty().mapNotNull {
            (it as? JsonObject)?.let(::parseHit)
        }
    }

    private suspend fun track(id: String): ProviderHit {
        val data =
            rpc(
                "music.pf_song_detail_svr",
                "get_song_detail_yqq",
                buildJsonObject { put("song_mid", pathId(id)) },
            ) ?: throw ProviderProtocolFailure()
        return parseHit(data.obj("track_info") ?: throw ProviderProtocolFailure()) ?: throw ProviderProtocolFailure()
    }

    private suspend fun rpc(
        module: String,
        method: String,
        param: JsonObject,
        account: QqAccount? = account(),
        auth: Boolean = false,
        allowRefusal: Boolean = false,
    ): JsonObject? {
        val body =
            buildJsonObject {
                put(
                    "comm",
                    buildJsonObject {
                        put("ct", if (auth) 24 else 19)
                        put("cv", if (auth) 0 else 2201)
                        if (auth) {
                            val authorizedAccount = requireNotNull(account)
                            put("format", "json")
                            put("uin", authorizedAccount.uin)
                            put("authst", authorizedAccount.musicKey)
                            put("tmeLoginType", authorizedAccount.loginType)
                        } else {
                            put("chid", "0")
                            account?.let {
                                put("uin", it.uin)
                                put("g_tk", it.gtk())
                                put("guid", guid.uppercase())
                            }
                        }
                    },
                )
                put(
                    "req_0",
                    buildJsonObject {
                        put("module", module)
                        put("method", method)
                        put("param", param)
                    },
                )
            }
        val root =
            http
                .json(
                    RPC_URL,
                    headers =
                        buildMap {
                            put("Referer", "https://y.qq.com/")
                            account?.let { put("Cookie", it.cookie()) }
                        },
                    body = body,
                ).objOrNull ?: throw ProviderProtocolFailure()
        val globalCode = root.long("code")
        if (globalCode != null && globalCode in AUTH_REFUSAL_CODES) throw ProviderHttpFailure(401)
        val sub = root.obj("req_0") ?: root.obj("req") ?: throw ProviderProtocolFailure()
        val code = sub.long("code") ?: globalCode ?: throw ProviderProtocolFailure()
        if (code in AUTH_REFUSAL_CODES) throw ProviderHttpFailure(401)
        if (code != 0L) {
            if (allowRefusal) return null
            throw ProviderProtocolFailure()
        }
        return sub.obj("data") ?: throw ProviderProtocolFailure()
    }

    private fun parseHit(row: JsonObject): ProviderHit? {
        val id = row.str("mid") ?: row.str("songmid") ?: return null
        val title = row.str("title") ?: row.str("name") ?: row.str("songname") ?: return null
        val artists = row.arr("singer").orEmpty().mapNotNull { (it as? JsonObject)?.str("name") }
        val album = row.obj("album")
        val albumMid = album?.str("mid") ?: row.str("albummid")
        return ProviderHit(
            id = id,
            title = title,
            artists = artists,
            album = album?.str("name") ?: row.str("albumname"),
            durationMs = row.long("interval")?.takeIf { it > 0 && it <= Long.MAX_VALUE / 1000 }?.times(1000),
            isrc = row.str("isrc"),
            thumbnailUrl = albumMid?.let { "https://y.gtimg.cn/music/photo_new/T002R300x300M000$it.jpg" },
            rawJson = row.toString(),
        )
    }

    private fun directStream(
        hit: ProviderHit,
        url: String,
        mime: String,
        codecs: String,
        trustedDirectId: Boolean,
    ): DirectStream =
        DirectStream(
            uri = url,
            mimeType = mime,
            codecs = codecs,
            contentLength = null,
            label = "QQ Music",
            source = type,
            matchedTitle = hit.title,
            matchedArtist = hit.artists.joinToString(", ").takeIf { it.isNotBlank() },
            matchedAlbum = hit.album,
            matchedDurationMs = hit.durationMs,
            trustedDirectId = trustedDirectId,
            expiresAtEpochMs = StreamUrlExpiry.fromUrl(url),
        )

    private fun String.isClearRecordingPlaylist(): Boolean {
        val lines = lineSequence().map(String::trim).filter(String::isNotEmpty).toList()
        return lines.firstOrNull() == "#EXTM3U" &&
            lines.any { it == "#EXT-X-ENDLIST" } && lines.any { it.startsWith("#EXTINF:") } &&
            lines.none { line ->
                line.startsWith("#EXT-X-STREAM-INF:") || line.startsWith("#EXT-X-SESSION-KEY:") ||
                    (line.startsWith("#EXT-X-KEY:") && line.substringAfter(':').trim() != "METHOD=NONE")
            }
    }

    private fun account(): QqAccount? {
        val settings = Settings.shared
        val uin = settings.qqMusicUin.trim()
        val key = settings.qqMusicKey.trim()
        if (uin.isEmpty() || !uin.all(Char::isDigit) || key.isEmpty() || key.any { it in "\r\n;" }) return null
        return QqAccount(uin, key, settings.qqMusicLoginType.coerceIn(1, 2))
    }

    private companion object {
        const val RPC_URL = "https://u.y.qq.com/cgi-bin/musicu.fcg"
        const val DEFAULT_CDN = "https://isure.stream.qqmusic.qq.com/"
        const val SEARCH_LIMIT = 25
        const val HEX_DIGITS = "0123456789abcdef"
        val AUTH_REFUSAL_CODES = setOf(1000L, 104400L, 104401L)
        val ENCRYPTED_CONTAINER = Regex("\\.(mflac\\w*|mgg\\w*|mmp4|mnac)$")
        val VKEY_MODULES =
            listOf(
                "music.vkey.GetVkey" to "UrlGetVkey",
                "music.vkey.GetEVkey" to "CgiGetEVkey",
                "vkey.GetVkeyServer" to "CgiGetVkey",
            )
    }
}
