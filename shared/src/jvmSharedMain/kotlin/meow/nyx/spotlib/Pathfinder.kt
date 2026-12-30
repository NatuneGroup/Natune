package meow.nyx.spotlib

import com.metrolist.shared.playlistimport.ImportErrorKey
import com.metrolist.shared.playlistimport.ImportException
import com.metrolist.shared.spotifyimport.SpotifyHomeKind
import com.metrolist.shared.spotifyimport.SpotifyHomeShelf
import com.metrolist.shared.spotifyimport.SpotifyHomeTile
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

internal object Queries {
    const val HOME_HASH = "23e37f2e58d82d567f27080101d36609009d8c3676457b1086cb0acc55b72a5d"
    const val PATHFINDER_URL = "https://api-partner.spotify.com/pathfinder/v2/query"
    const val LIBRARY_V3_HASH = "390c78e5b951029bad359785e69b07b536a509c581cbcd0aded5e5067f187455"
    const val PLAYLIST_CONTENTS_HASH = "e4b2953f160e58e38ac025d79b5a9b3aceee5c4c716598e9830bfceb69faff5f"
    const val LIBRARY_TRACKS_HASH = "087278b20b743578a6262c2b0b4bcd20d879c503cc359a2285baf083ef944240"
    const val PROFILE_ATTRIBUTES_HASH = "08ffb4730af3746e04a8301396f20875dbbce10c75243803091a9274eacc8ac0"

    val LIBRARY_FEATURES =
        listOf(
            "LIKED_SONGS",
            "YOUR_EPISODES_V2",
            "PRERELEASES",
            "PRERELEASES_V2",
            "CLIPS",
            "EVENTS",
        )
}

private fun JsonObject?.string(key: String): String? = (this?.get(key) as? JsonPrimitive)?.contentOrNull

private fun JsonObject?.obj(key: String): JsonObject? = this?.get(key) as? JsonObject

private fun JsonObject?.array(key: String): JsonArray = this?.get(key) as? JsonArray ?: JsonArray(emptyList())

private fun JsonObject?.objects(key: String): List<JsonObject> =
    (this?.get(key) as? JsonArray)?.filterIsInstance<JsonObject>() ?: emptyList()

internal data class LibraryPage(
    val playlists: List<PlaylistMeta> = emptyList(),
    val folders: List<Pair<String, String>> = emptyList(),
    val likedSongs: PlaylistMeta? = null,
    val totalCount: Int = 0,
)

// Natune's home operation returns mixed shelves; keep the service's order, not just the dominant tile type.
internal fun parseHomeShelves(page: JsonObject): List<SpotifyHomeShelf> {
    val home = page.obj("data")?.obj("home") ?: throw SpotifyException("Missing Spotify home response")
    return home.obj("sectionContainer").obj("sections").objects("items").mapNotNull { section ->
        val labels = section.obj("data").obj("title")
        val title =
            (labels.string("transformedLabel") ?: labels.string("translatedBaseText") ?: labels.string("text"))
                ?.takeIf(String::isNotBlank) ?: return@mapNotNull null
        val tiles =
            section
                .obj("sectionItems")
                .objects("items")
                .mapNotNull(::parseHomeTile)
                .distinctBy { it.uri }
        tiles.takeIf { it.isNotEmpty() }?.let { SpotifyHomeShelf(title, it) }
    }
}

private fun parseHomeTile(item: JsonObject): SpotifyHomeTile? {
    val wrapper = item.obj("content")
    val data = wrapper.obj("data") ?: return null
    val uri = data.string("uri") ?: return null
    val kind =
        when (wrapper.string("__typename")) {
            "PlaylistResponseWrapper", "PseudoPlaylistResponseWrapper" -> SpotifyHomeKind.PLAYLIST
            "AlbumResponseWrapper" -> SpotifyHomeKind.ALBUM
            "ArtistResponseWrapper" -> SpotifyHomeKind.ARTIST
            else -> return null
        }
    val name =
        (if (kind == SpotifyHomeKind.ARTIST) data.obj("profile").string("name") else data.string("name"))
            ?.takeIf(String::isNotBlank) ?: return null
    val artwork =
        when (kind) {
            SpotifyHomeKind.PLAYLIST -> data.obj("images").objects("items").firstOrNull()
            SpotifyHomeKind.ALBUM -> data.obj("coverArt")
            SpotifyHomeKind.ARTIST -> data.obj("visuals").obj("avatarImage")
        }
    val image =
        artwork
            .objects("sources")
            .filter { it.string("url")?.startsWith("https://") == true }
            .maxByOrNull { it.string("width")?.toIntOrNull() ?: 0 }
            .string("url")
    val subtitle =
        when (kind) {
            SpotifyHomeKind.PLAYLIST -> {
                data.obj("ownerV2").obj("data").string("name")
            }

            SpotifyHomeKind.ALBUM -> {
                data
                    .obj("artists")
                    .objects("items")
                    .mapNotNull { it.obj("profile").string("name") }
                    .joinToString(", ")
            }

            SpotifyHomeKind.ARTIST -> {
                null
            }
        }
    return SpotifyHomeTile(uri, name, subtitle?.takeIf(String::isNotBlank), image, kind)
}

internal fun parseLibraryPage(
    page: JsonObject,
    folderPath: List<String>,
): LibraryPage {
    val library = page.obj("data")?.obj("me")?.obj("libraryV3") ?: return LibraryPage()
    val playlists = ArrayList<PlaylistMeta>()
    val folders = ArrayList<Pair<String, String>>()
    var likedSongs: PlaylistMeta? = null

    for (entry in library.array("items")) {
        val wrapper = (entry as? JsonObject)?.obj("item") ?: continue
        val data = wrapper.obj("data")
        val type = wrapper.string("__typename").orEmpty()
        val uri = data?.string("uri") ?: wrapper.string("_uri") ?: continue
        val name = data?.string("name") ?: uri
        when (type) {
            "LibraryFolderResponseWrapper" -> {
                folders.add(uri to name)
            }

            "PlaylistResponseWrapper" -> {
                val image =
                    data
                        ?.obj("images")
                        ?.objects("items")
                        ?.firstOrNull()
                        ?.objects("sources")
                        ?.firstOrNull()
                        ?.string("url")
                playlists.add(
                    PlaylistMeta(
                        uri = uri,
                        name = name,
                        owner = data?.obj("ownerV2")?.obj("data")?.string("name"),
                        description = data?.string("description").orEmpty(),
                        image = image,
                        folderPath = folderPath,
                    ),
                )
            }

            "LibraryPseudoPlaylistResponseWrapper" -> {
                if (uri == "spotify:collection:tracks") {
                    likedSongs =
                        PlaylistMeta(
                            uri = uri,
                            name = name,
                            folderPath = folderPath,
                            source = PlaylistSource.LIKED_SONGS,
                            trackCount =
                                data
                                    ?.get("count")
                                    ?.jsonPrimitive
                                    ?.content
                                    ?.toIntOrNull() ?: 0,
                        )
                }
            }
        }
    }
    return LibraryPage(
        playlists,
        folders,
        likedSongs,
        library["totalCount"]?.jsonPrimitive?.content?.toIntOrNull() ?: playlists.size,
    )
}

internal fun parseTrackItem(
    entry: JsonObject,
    position: Int,
): TrackItem {
    val wrapper = entry.obj("itemV2") ?: entry.obj("track") ?: entry
    val node = wrapper.obj("data") ?: wrapper
    val albumNode = node.obj("albumOfTrack")
    val playable =
        node
            .obj("playability")
            ?.get("playable")
            ?.jsonPrimitive
            ?.content
            ?.toBooleanStrictOrNull()
            ?: node["isPlayable"]?.jsonPrimitive?.content?.toBooleanStrictOrNull()
    val uri = node.string("uri") ?: wrapper.string("_uri") ?: wrapper.string("uri").orEmpty()
    return TrackItem(
        uri = uri,
        name = node.string("name").orEmpty(),
        type = node.string("__typename") ?: "Track",
        artists =
            node
                .obj("artists")
                ?.objects("items")
                ?.mapNotNull { it.obj("profile")?.string("name") }
                .orEmpty(),
        album = (albumNode?.get("name") as? JsonPrimitive)?.takeIf { it.isString }?.content,
        albumUri = albumNode?.string("uri"),
        albumArtists =
            albumNode
                ?.obj("artists")
                ?.objects("items")
                ?.mapNotNull { it.obj("profile")?.string("name") }
                .orEmpty(),
        releaseDate = albumNode?.obj("date")?.string("isoString"),
        durationMs = node.spotifyDurationMs(),
        trackNumber = node["trackNumber"]?.jsonPrimitive?.content?.toIntOrNull(),
        discNumber = node["discNumber"]?.jsonPrimitive?.content?.toIntOrNull(),
        explicit = node.obj("contentRating")?.string("label") == "EXPLICIT",
        isLocal = uri.startsWith("spotify:local:"),
        isPlayable = playable,
        addedAt = entry.obj("addedAt")?.string("isoString"),
        addedBy = entry.obj("addedBy")?.obj("data")?.string("name") ?: entry.obj("addedBy")?.obj("data")?.string("username"),
        position = position,
    )
}

/** [received] also counts entries that hold no track, so that paging does not lose its place. */
internal data class TrackPage(
    val tracks: List<TrackItem>,
    val received: Int,
    val total: Int,
)

internal fun parseLikedSongsPage(page: JsonObject): TrackPage =
    parseTrackPage(
        page
            .obj("data")
            ?.obj("me")
            ?.obj("library")
            ?.obj("tracks"),
    )

internal fun parsePlaylistContentsPage(page: JsonObject): TrackPage = parseTrackPage(page.obj("data")?.obj("playlistV2")?.obj("content"))

private fun parseTrackPage(content: JsonObject?): TrackPage {
    val items = content?.get("items") as? JsonArray ?: throw ImportException(ImportErrorKey.IncompleteSource)
    return TrackPage(
        tracks = items.mapIndexedNotNull { index, item -> (item as? JsonObject)?.let { parseTrackItem(it, index + 1) } },
        received = items.size,
        total = (content["totalCount"] as? JsonPrimitive)?.intOrNull ?: throw ImportException(ImportErrorKey.IncompleteSource),
    )
}

internal fun parseProfile(page: JsonObject): AccountProfile {
    val profile = page.obj("data")?.obj("me")?.obj("profile") ?: return AccountProfile()
    return AccountProfile(
        name = profile.string("name"),
        username = profile.string("username"),
        uri = profile.string("uri"),
        avatar = profile.string("avatar"),
    )
}
