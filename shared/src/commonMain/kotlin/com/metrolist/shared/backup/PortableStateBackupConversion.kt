/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.backup

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.execSQL
import com.metrolist.shared.db.DATABASE_VERSION
import com.metrolist.shared.deviceconnect.DeviceCrypto
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlin.time.Clock

const val NATUNE_PORTABLE_DATABASE_ENTRY = "portable-state.db"

private const val PORTABLE_EPOCH_FLOOR_MS = 946_684_800_000L
private const val LOCAL_ARTIST_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"

private data class PortableImportedCredit(
    val name: String,
    val id: String?,
)

private data class PortableImportedMedia(
    val provider: String,
    val kind: String,
    val id: String,
    val title: String,
    val artworkUri: String?,
    val durationSeconds: Int,
    val explicit: Boolean,
    val albumId: String?,
    val albumTitle: String?,
    val artists: List<PortableImportedCredit>,
    val isVideo: Boolean,
)

private data class PortableImportedSongRow(
    val media: PortableImportedMedia,
    var liked: Boolean = false,
    var likedDateMs: Long? = null,
    var inLibraryMs: Long? = null,
    var totalPlayTimeMs: Long = 0L,
    var playbackPositionMs: Long? = null,
    var lyricsOffsetMs: Int = 0,
    var customTitle: String? = null,
    var customArtist: String? = null,
)

private data class PortableImportedArtistRow(
    val id: String,
    var name: String,
    var thumbnailUrl: String? = null,
    var bookmarkedAtMs: Long? = null,
    val isLocal: Boolean = false,
)

private data class PortableImportedAlbumRow(
    val id: String,
    val title: String,
    val thumbnailUrl: String? = null,
    val explicit: Boolean = false,
    val bookmarkedAtMs: Long,
    val isLocal: Boolean = false,
)

private data class PortableImportedPlaylistRow(
    val id: String,
    val name: String,
    val browseId: String?,
    val createdAtMs: Long,
    val remoteSongCount: Int?,
)

private data class PortableImportedPlaylistEntry(
    val playlistId: String,
    val songId: String,
    val position: Int,
    val setVideoId: String?,
)

private data class PortableImportedListenEvent(
    val songId: String,
    val timestampMs: Long,
    val playTimeMs: Long,
    val title: String,
    val artistsText: String,
    val artistNamesJson: String?,
    val albumTitle: String?,
    val albumId: String?,
    val durationSeconds: Int?,
    val thumbnailUrl: String?,
)

fun isPortableStateBackupDatabase(connection: SQLiteConnection): Boolean =
    connection.portableTableExists("library_item") &&
        connection.portableTableExists("portable_playlist") &&
        !connection.portableTableExists("song")

fun copyPortableStateBackupTables(
    database: SQLiteConnection,
    portableConnection: SQLiteConnection,
    nowMs: Long = Clock.System.now().toEpochMilliseconds(),
) {
    require(isPortableStateBackupDatabase(portableConnection)) {
        "Portable state backup is missing required tables"
    }

    val songs = linkedMapOf<String, PortableImportedSongRow>()
    val artists = linkedMapOf<String, PortableImportedArtistRow>()
    val albums = linkedMapOf<String, PortableImportedAlbumRow>()
    val playlists = mutableListOf<PortableImportedPlaylistRow>()
    val playlistEntries = mutableListOf<PortableImportedPlaylistEntry>()
    val listenEvents = mutableListOf<PortableImportedListenEvent>()
    val searches = linkedSetOf<String>()
    val setVideoIds = linkedMapOf<String, String?>()

    fun registerArtist(
        credit: PortableImportedCredit,
        isLocal: Boolean,
    ): String {
        val id = credit.id?.takeIf(String::isNotBlank) ?: portableLocalArtistId(credit.name)
        val existing = artists[id]
        if (existing == null) {
            artists[id] = PortableImportedArtistRow(id = id, name = credit.name, isLocal = isLocal || id.startsWith("LA"))
        } else if (existing.name.isBlank()) {
            existing.name = credit.name
        }
        return id
    }

    fun ensureSong(media: PortableImportedMedia): PortableImportedSongRow =
        songs.getOrPut(media.id) {
            val isLocal = media.provider == "local"
            media.artists.filter { it.name.isNotBlank() }.forEach { registerArtist(it, isLocal) }
            PortableImportedSongRow(media = media)
        }

    data class PendingLibraryRow(
        val provider: String,
        val kind: String,
        val liked: Boolean,
        val addedSeq: Long,
        val likedSeq: Long,
        val media: PortableImportedMedia,
    )

    val pendingLibrary = mutableListOf<PendingLibraryRow>()
    portableConnection
        .prepare(
            "SELECT provider, kind, json, liked, addedSeq, likedSeq FROM library_item ORDER BY addedSeq, provider, mediaId",
        ).use { statement ->
            while (statement.step()) {
                val media = decodePortableMedia(statement.getText(2)) ?: continue
                pendingLibrary +=
                    PendingLibraryRow(
                        provider = statement.getText(0),
                        kind = statement.getText(1),
                        liked = statement.getLong(3) != 0L,
                        addedSeq = statement.getLong(4),
                        likedSeq = statement.getLong(5),
                        media = media,
                    )
            }
        }

    val addedSequence = PortableSequenceClock(pendingLibrary.map { it.addedSeq }, nowMs)
    val likedSequence = PortableSequenceClock(pendingLibrary.filter { it.liked }.map { it.likedSeq }, nowMs)
    for (row in pendingLibrary) {
        val isLocal = row.provider == "local"
        when (row.kind) {
            "SONG" -> {
                val song = ensureSong(row.media)
                song.liked = row.liked
                song.likedDateMs = if (row.liked) likedSequence.at(row.likedSeq) else null
                song.inLibraryMs = addedSequence.at(row.addedSeq) ?: if (row.liked) null else nowMs
            }

            "ALBUM" -> {
                val bookmarkedAt = likedSequence.at(row.likedSeq) ?: addedSequence.at(row.addedSeq) ?: nowMs
                albums[row.media.id] =
                    PortableImportedAlbumRow(
                        id = row.media.id,
                        title = row.media.title,
                        thumbnailUrl = row.media.artworkUri,
                        explicit = row.media.explicit,
                        bookmarkedAtMs = bookmarkedAt,
                        isLocal = isLocal,
                    )
            }

            "ARTIST" -> {
                val artist =
                    artists.getOrPut(row.media.id) {
                        PortableImportedArtistRow(
                            id = row.media.id,
                            name = row.media.title,
                            thumbnailUrl = row.media.artworkUri,
                            isLocal = isLocal,
                        )
                    }
                if (row.media.title.isNotBlank()) artist.name = row.media.title
                if (row.media.artworkUri != null) artist.thumbnailUrl = row.media.artworkUri
                artist.bookmarkedAtMs = likedSequence.at(row.likedSeq) ?: addedSequence.at(row.addedSeq) ?: nowMs
            }
        }
    }

    if (portableConnection.portableTableExists("portable_playlist")) {
        val hasBrowseId = portableConnection.portableColumnExists("portable_playlist", "browseId")
        val hasRemoteSongCount = portableConnection.portableColumnExists("portable_playlist", "remoteSongCount")
        val query =
            buildString {
                append("SELECT id, title, createdSeq")
                append(if (hasBrowseId) ", browseId" else ", NULL")
                append(if (hasRemoteSongCount) ", remoteSongCount" else ", NULL")
                append(" FROM portable_playlist ORDER BY COALESCE(createdSeq, 0), id")
            }
        val rawPlaylists = mutableListOf<Tuple4<String, String, Long?, String?, Int?>>()
        portableConnection.prepare(query).use { statement ->
            while (statement.step()) {
                rawPlaylists +=
                    Tuple4(
                        first = statement.getText(0),
                        second = statement.getText(1),
                        third = if (statement.isNull(2)) null else statement.getLong(2),
                        fourth = statement.portableTextOrNull(3),
                        fifth = if (statement.isNull(4)) null else statement.getLong(4).toInt(),
                    )
            }
        }
        val playlistClock = PortableSequenceClock(rawPlaylists.mapNotNull { it.third }, nowMs)
        rawPlaylists.forEach { (id, title, seq, browseId, remoteSongCount) ->
            playlists +=
                PortableImportedPlaylistRow(
                    id = id,
                    name = title,
                    browseId = browseId,
                    createdAtMs = seq?.let(playlistClock::at) ?: nowMs,
                    remoteSongCount = remoteSongCount,
                )
        }
    }

    if (portableConnection.portableTableExists("portable_playlist_entry")) {
        val perPlaylistPos = mutableMapOf<String, Int>()
        portableConnection
            .prepare("SELECT playlistId, json FROM portable_playlist_entry ORDER BY playlistId, position, addedSeq")
            .use { statement ->
                while (statement.step()) {
                    val occurrence = decodePortableOccurrence(statement.getText(1)) ?: continue
                    val media = occurrence.first
                    ensureSong(media)
                    val playlistId = statement.getText(0)
                    val pos = perPlaylistPos.getOrElse(playlistId) { 0 }
                    perPlaylistPos[playlistId] = pos + 1
                    playlistEntries +=
                        PortableImportedPlaylistEntry(
                            playlistId = playlistId,
                            songId = media.id,
                            position = pos,
                            setVideoId = occurrence.second,
                        )
                }
            }
    }

    if (portableConnection.portableTableExists("portable_listen_event")) {
        portableConnection
            .prepare(
                "SELECT occurrenceJson, artistName, albumName, timestampMs, playTimeMs FROM portable_listen_event ORDER BY timestampMs, id",
            ).use { statement ->
                while (statement.step()) {
                    val occurrence = decodePortableOccurrence(statement.getText(0)) ?: continue
                    val media = occurrence.first
                    val song = ensureSong(media)
                    val playTimeMs = statement.getLong(4)
                    song.totalPlayTimeMs += playTimeMs.coerceAtLeast(0L)
                    val artistNames = media.artists.map { it.name }.filter { it.isNotBlank() }
                    listenEvents +=
                        PortableImportedListenEvent(
                            songId = media.id,
                            timestampMs = statement.getLong(3),
                            playTimeMs = playTimeMs,
                            title = media.title,
                            artistsText = statement.portableTextOrNull(1)?.takeIf(String::isNotBlank) ?: artistNames.joinToString(", "),
                            artistNamesJson = artistNames.takeIf { it.isNotEmpty() }?.let { JsonArray(it.map(::JsonPrimitive)).toString() },
                            albumTitle = statement.portableTextOrNull(2) ?: media.albumTitle,
                            albumId = media.albumId,
                            durationSeconds = media.durationSeconds.takeIf { it >= 0 },
                            thumbnailUrl = media.artworkUri,
                        )
                }
            }
    }

    if (portableConnection.portableTableExists("portable_song_metadata_override")) {
        portableConnection
            .prepare("SELECT songId, title, artistNamesJson FROM portable_song_metadata_override")
            .use { statement ->
                while (statement.step()) {
                    val song = songs[statement.getText(0)] ?: continue
                    song.customTitle = statement.portableTextOrNull(1)?.takeIf(String::isNotBlank)
                    val artistNamesJson = statement.portableTextOrNull(2)
                    if (!artistNamesJson.isNullOrBlank()) {
                        val parsed =
                            runCatching {
                                Json.parseToJsonElement(artistNamesJson).jsonArray.mapNotNull {
                                    it.jsonPrimitive.contentOrNull?.takeIf(String::isNotBlank)
                                }
                            }.getOrNull()
                        if (!parsed.isNullOrEmpty()) {
                            song.customArtist = parsed.joinToString(", ")
                        }
                    }
                }
            }
    }

    if (portableConnection.portableTableExists("portable_song_lyrics_offset")) {
        portableConnection
            .prepare("SELECT songId, offsetMs FROM portable_song_lyrics_offset WHERE offsetMs != 0")
            .use { statement ->
                while (statement.step()) {
                    val song = songs[statement.getText(0)] ?: continue
                    song.lyricsOffsetMs = statement.getLong(1).toInt()
                }
            }
    }

    if (portableConnection.portableTableExists("portable_podcast_progress")) {
        portableConnection
            .prepare("SELECT episodeId, positionMs FROM portable_podcast_progress")
            .use { statement ->
                while (statement.step()) {
                    val song = songs[statement.getText(0)] ?: continue
                    song.playbackPositionMs = statement.getLong(1)
                }
            }
    }

    if (portableConnection.portableTableExists("portable_search_history")) {
        portableConnection.prepare("SELECT query FROM portable_search_history ORDER BY id").use { statement ->
            while (statement.step()) {
                statement.portableTextOrNull(0)?.takeIf(String::isNotBlank)?.let { searches += it }
            }
        }
    }

    if (portableConnection.portableTableExists("portable_set_video_id")) {
        portableConnection.prepare("SELECT videoId, setVideoId FROM portable_set_video_id").use { statement ->
            while (statement.step()) {
                setVideoIds[statement.getText(0)] = statement.portableTextOrNull(1)
            }
        }
    }

    database.execSQL("BEGIN TRANSACTION")
    try {
        database.portableEach(
            "INSERT OR IGNORE INTO artist (id, name, thumbnailUrl, channelId, lastUpdateTime, bookmarkedAt, isLocal, isPodcastChannel) VALUES (?, ?, ?, NULL, ?, ?, ?, 0)",
            artists.values,
        ) { artist ->
            bindAllPortable(
                artist.id,
                artist.name,
                artist.thumbnailUrl,
                nowMs,
                artist.bookmarkedAtMs,
                if (artist.isLocal) 1L else 0L,
            )
        }

        database.portableEach(
            "INSERT OR IGNORE INTO album (id, playlistId, title, year, thumbnailUrl, themeColor, songCount, duration, explicit, lastUpdateTime, bookmarkedAt, likedDate, inLibrary, isLocal, isUploaded) VALUES (?, NULL, ?, NULL, ?, NULL, 0, 0, ?, ?, ?, NULL, ?, ?, 0)",
            albums.values,
        ) { album ->
            bindAllPortable(
                album.id,
                album.title,
                album.thumbnailUrl,
                if (album.explicit) 1L else 0L,
                nowMs,
                album.bookmarkedAtMs,
                album.bookmarkedAtMs,
                if (album.isLocal) 1L else 0L,
            )
        }

        database.portableEach(
            "INSERT OR IGNORE INTO song (id, title, customTitle, customArtist, duration, thumbnailUrl, albumId, albumName, explicit, liked, likedDate, totalPlayTime, inLibrary, isLocal, lyricsOffset, isVideo, playbackPosition) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
            songs.values,
        ) { song ->
            val media = song.media
            bindAllPortable(
                media.id,
                media.title,
                song.customTitle,
                song.customArtist,
                media.durationSeconds.toLong(),
                media.artworkUri,
                media.albumId,
                media.albumTitle,
                if (media.explicit) 1L else 0L,
                if (song.liked) 1L else 0L,
                song.likedDateMs,
                song.totalPlayTimeMs,
                song.inLibraryMs,
                if (media.provider == "local") 1L else 0L,
                song.lyricsOffsetMs.toLong(),
                if (media.isVideo) 1L else 0L,
                song.playbackPositionMs,
            )
        }

        val songArtistRows =
            songs.values.flatMap { song ->
                val isLocal = song.media.provider == "local"
                song.media.artists
                    .filter { it.name.isNotBlank() }
                    .mapIndexed { index, credit ->
                        Triple(song.media.id, registerArtist(credit, isLocal), index)
                    }.distinctBy { it.first to it.second }
            }
        database.portableEach(
            "INSERT OR IGNORE INTO song_artist_map (songId, artistId, position) VALUES (?, ?, ?)",
            songArtistRows,
        ) { (songId, artistId, pos) ->
            bindAllPortable(songId, artistId, pos.toLong())
        }

        database.portableEach(
            "INSERT OR IGNORE INTO playlist (id, name, browseId, createdAt, lastUpdateTime, isEditable, bookmarkedAt, remoteSongCount, isLocal, isAutoSync) VALUES (?, ?, ?, ?, ?, 1, ?, ?, ?, 0)",
            playlists,
        ) { playlist ->
            bindAllPortable(
                playlist.id,
                playlist.name,
                playlist.browseId,
                playlist.createdAtMs,
                playlist.createdAtMs,
                playlist.createdAtMs,
                playlist.remoteSongCount?.toLong(),
                if (playlist.browseId == null) 1L else 0L,
            )
        }

        val playlistIdSet = playlists.mapTo(HashSet()) { it.id }
        database.portableEach(
            "INSERT OR IGNORE INTO playlist_song_map (playlistId, songId, position, setVideoId) VALUES (?, ?, ?, ?)",
            playlistEntries.filter { it.playlistId in playlistIdSet },
        ) { entry ->
            bindAllPortable(entry.playlistId, entry.songId, entry.position.toLong(), entry.setVideoId)
        }

        database
            .prepare(
                "INSERT INTO event (songId, timestamp, playTime, playTimeKnown, source) VALUES (?, ?, ?, 1, 'LOCAL')",
            ).use { insertEvent ->
                database
                    .prepare(
                        "INSERT OR IGNORE INTO history_snapshot (eventId, title, artists, album, duration, thumbnailUrl, artistNamesJson, albumId) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                    ).use { insertSnapshot ->
                        for (event in listenEvents) {
                            insertEvent.reset()
                            insertEvent.clearBindings()
                            insertEvent.bindAllPortable(event.songId, event.timestampMs, event.playTimeMs)
                            insertEvent.step()
                            val eventId =
                                database.prepare("SELECT last_insert_rowid()").use { rowIdStmt ->
                                    check(rowIdStmt.step())
                                    rowIdStmt.getLong(0)
                                }
                            insertSnapshot.reset()
                            insertSnapshot.clearBindings()
                            insertSnapshot.bindAllPortable(
                                eventId,
                                event.title,
                                event.artistsText,
                                event.albumTitle,
                                event.durationSeconds?.toLong(),
                                event.thumbnailUrl,
                                event.artistNamesJson,
                                event.albumId,
                            )
                            insertSnapshot.step()
                        }
                    }
            }
        database.execSQL("INSERT OR REPLACE INTO history_import_policy (id, enabled) VALUES (1, 0)")

        database.portableEach("INSERT OR IGNORE INTO search_history (query) VALUES (?)", searches) { query ->
            bindAllPortable(query)
        }
        database.portableEach(
            "INSERT OR REPLACE INTO set_video_id (videoId, setVideoId) VALUES (?, ?)",
            setVideoIds.entries,
        ) { (videoId, setVideoId) ->
            bindAllPortable(videoId, setVideoId)
        }

        database.execSQL("PRAGMA user_version = $DATABASE_VERSION")
        database.execSQL("COMMIT")
    } catch (error: Throwable) {
        runCatching { database.execSQL("ROLLBACK") }
        throw error
    }
}

private data class Tuple4<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E,
)

private class PortableSequenceClock(
    values: Collection<Long>,
    private val nowMs: Long,
) {
    private val counters: List<Long> = values.filter { it in 1 until PORTABLE_EPOCH_FLOOR_MS }.distinct().sorted()

    fun at(sequence: Long): Long? =
        when {
            sequence == Long.MAX_VALUE || sequence < 1 -> {
                null
            }

            sequence >= PORTABLE_EPOCH_FLOOR_MS -> {
                sequence
            }

            else -> {
                val rank = counters.binarySearch(sequence).let { if (it < 0) -(it + 1) else it }
                nowMs - (counters.size - rank).toLong() * 1000L
            }
        }
}

private fun decodePortableOccurrence(rawJson: String): Pair<PortableImportedMedia, String?>? =
    runCatching {
        val obj = Json.parseToJsonElement(rawJson).jsonObject
        val id = obj["id"]?.jsonPrimitive?.contentOrNull?.takeIf(String::isNotBlank) ?: return@runCatching null
        val provider = obj["provider"]?.jsonPrimitive?.contentOrNull ?: "youtube"
        val kind = obj["kind"]?.jsonPrimitive?.contentOrNull ?: "SONG"
        val title = obj["title"]?.jsonPrimitive?.contentOrNull ?: ""
        val artworkUri = obj["artwork"]?.takeUnless { it is JsonNull }?.jsonPrimitive?.contentOrNull
        val durationMs = obj["durationMs"]?.takeUnless { it is JsonNull }?.jsonPrimitive?.longOrNull
        val explicit = obj["explicit"]?.jsonPrimitive?.booleanOrNull ?: false
        val albumTitle = obj["album"]?.takeUnless { it is JsonNull }?.jsonPrimitive?.contentOrNull
        val albumId = obj["albumId"]?.takeUnless { it is JsonNull }?.jsonPrimitive?.contentOrNull
        val setVideoId = obj["setVideoId"]?.takeUnless { it is JsonNull }?.jsonPrimitive?.contentOrNull
        val artists =
            (obj["artists"] as? JsonArray)
                ?.mapNotNull { element ->
                    val credit = element as? JsonObject ?: return@mapNotNull null
                    val artistName = credit["name"]?.jsonPrimitive?.contentOrNull?.takeIf(String::isNotBlank) ?: return@mapNotNull null
                    val artistId = credit["id"]?.takeUnless { it is JsonNull }?.jsonPrimitive?.contentOrNull
                    PortableImportedCredit(artistName, artistId)
                }.orEmpty()
        PortableImportedMedia(
            provider = provider,
            kind = kind,
            id = id,
            title = title,
            artworkUri = artworkUri,
            durationSeconds = durationMs?.let { (it / 1000L).toInt().coerceAtLeast(0) } ?: -1,
            explicit = explicit,
            albumId = albumId,
            albumTitle = albumTitle,
            artists = artists,
            isVideo = obj["isVideo"]?.jsonPrimitive?.booleanOrNull ?: false,
        ) to setVideoId
    }.getOrNull()

private fun decodePortableMedia(rawJson: String): PortableImportedMedia? = decodePortableOccurrence(rawJson)?.first

private fun portableLocalArtistId(name: String): String {
    val digest = DeviceCrypto.sha256(name.trim().lowercase().encodeToByteArray())
    return "LA" +
        digest.take(8).joinToString("") { byte ->
            LOCAL_ARTIST_ALPHABET[(byte.toInt() and 0xFF) % LOCAL_ARTIST_ALPHABET.length].toString()
        }
}

private fun SQLiteConnection.portableTableExists(name: String): Boolean =
    prepare("SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?").use {
        it.bindText(1, name)
        it.step()
    }

private fun SQLiteConnection.portableColumnExists(
    table: String,
    column: String,
): Boolean =
    prepare("PRAGMA table_info(`$table`)").use {
        while (it.step()) if (it.getText(1) == column) return true
        false
    }

private fun SQLiteStatement.portableTextOrNull(index: Int): String? = if (isNull(index)) null else getText(index)

private inline fun <T> SQLiteConnection.portableEach(
    sql: String,
    rows: Iterable<T>,
    bind: SQLiteStatement.(T) -> Unit,
) {
    prepare(sql).use { statement ->
        for (row in rows) {
            statement.reset()
            statement.clearBindings()
            statement.bind(row)
            statement.step()
        }
    }
}

private fun SQLiteStatement.bindAllPortable(vararg values: Any?) {
    values.forEachIndexed { index, value ->
        val arg = index + 1
        when (value) {
            null -> bindNull(arg)
            is String -> bindText(arg, value)
            is Long -> bindLong(arg, value)
            is Int -> bindLong(arg, value.toLong())
            else -> throw IllegalArgumentException("Unsupported column value")
        }
    }
}
