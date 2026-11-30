/*
 * Natune Spotify Home, adapted from YumaPlayer (MuwMx/YumaPlayer at 6eb6438), GPL-3.0.
 * This catalog supplies metadata, never audio URLs or playback IDs.
 */
package com.metrolist.shared.spotifyimport

import meow.nyx.spotlib.TrackItem

internal enum class SpotifyHomeKind { ALBUM, ARTIST, PLAYLIST }

internal data class SpotifyHomeTile(
    val uri: String,
    val name: String,
    val subtitle: String?,
    val image: String?,
    val kind: SpotifyHomeKind,
)

internal data class SpotifyHomeShelf(
    val title: String,
    val tiles: List<SpotifyHomeTile>,
)

internal data class SpotifyHomeTracks(
    val items: List<TrackItem>,
    val nextOffset: Int?,
)

internal interface SpotifyHomeCatalog {
    suspend fun signIn(cookie: String): String

    suspend fun shelves(session: String): List<SpotifyHomeShelf>

    suspend fun tracks(
        session: String,
        uri: String,
        offset: Int,
    ): SpotifyHomeTracks
}

internal expect val spotifyHomeCatalog: SpotifyHomeCatalog?
