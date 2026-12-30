package com.metrolist.shared.spotifyimport

import com.metrolist.shared.network.sharedHttpEngine
import kotlinx.serialization.json.Json
import meow.nyx.spotlib.LogLevel
import meow.nyx.spotlib.SpotifyAuthException
import meow.nyx.spotlib.SpotifyClient
import meow.nyx.spotlib.SpotifyConfig
import meow.nyx.spotlib.SpotifySession

internal actual val spotifyHomeCatalog: SpotifyHomeCatalog? =
    object : SpotifyHomeCatalog {
        private val json = Json { ignoreUnknownKeys = true }

        private fun client() = SpotifyClient.create(SpotifyConfig(engine = sharedHttpEngine, logLevel = LogLevel.NONE))

        override suspend fun signIn(cookie: String): String =
            client().use { json.encodeToString(SpotifySession.serializer(), it.loginWithSession(cookie)) }

        private suspend fun <T> withSession(
            session: String,
            block: suspend (SpotifyClient) -> T,
        ): T {
            val stored = runCatching { json.decodeFromString(SpotifySession.serializer(), session) }.getOrNull()
            if (stored == null || !stored.hasLoginCookie) throw SpotifyAuthException("Missing Spotify session")
            return client().use { block(it.attachSession(stored)) }
        }

        override suspend fun shelves(session: String): List<SpotifyHomeShelf> = withSession(session) { it.homeShelves() }

        override suspend fun tracks(
            session: String,
            uri: String,
            offset: Int,
        ): SpotifyHomeTracks = withSession(session) { it.homePlaylistTracks(uri, offset) }
    }
