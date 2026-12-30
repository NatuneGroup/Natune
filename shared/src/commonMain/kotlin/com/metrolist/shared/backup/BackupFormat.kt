package com.metrolist.shared.backup

import com.metrolist.shared.db.DATABASE_VERSION
import com.metrolist.shared.db.MIGRATION_44_45_DATA_SQL
import com.metrolist.shared.db.MIGRATION_45_46_SQL
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.backup_invalid_data
import com.metrolist.shared.generated.resources.backup_too_large
import com.metrolist.shared.generated.resources.backup_unsupported_database
import com.metrolist.shared.generated.resources.backup_unsupported_format
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.StringResource

@Serializable
data class BackupManifest(
    val formatVersion: Int = CURRENT_FORMAT_VERSION,
    val platform: BackupPlatform,
    val databaseVersion: Int? = null,
    val format: String? = null,
) {
    companion object {
        const val CURRENT_FORMAT_VERSION = 2
    }
}

@Serializable
enum class BackupPlatform { ANDROID, DESKTOP, IOS }

const val BACKUP_MANIFEST_ENTRY = "backup.json"
const val BACKUP_DATABASE_ENTRY = "song.db"
const val BACKUP_SETTINGS_ENTRY = "settings.json"
const val LEGACY_SETTINGS_ENTRY = "settings.preferences_pb"
const val LEGACY_SPEED_DIAL_MAX_ROWS = 1_000
const val LIKED_SONGS_SETTING_KEY = "likedSongsJson"

private val ROOM_DATA_TABLES =
    setOf(
        "song",
        "artist",
        "album",
        "playlist",
        "song_artist_map",
        "song_album_map",
        "album_artist_map",
        "playlist_song_map",
        "search_history",
        "format",
        "lyrics",
        "event",
        "related_song_map",
        "set_video_id",
        "playCount",
        "recognition_history",
        "speed_dial",
        "podcast",
    )

object BackupArchiveLimits {
    const val DATABASE_BYTES = 512L * 1024L * 1024L
    const val SETTINGS_BYTES = 10L * 1024L * 1024L
    const val MANIFEST_BYTES = 64L * 1024L
    const val UNKNOWN_ENTRY_BYTES = 10L * 1024L * 1024L
    const val FONT_BYTES = 64L * 1024L * 1024L
    const val ENTRY_COUNT = 64
    const val TOTAL_UNCOMPRESSED_BYTES = 600L * 1024L * 1024L
}

/** Backups include custom fonts. A restore that skips one must not stop because it is large. */
fun isBackupFontEntry(name: String): Boolean {
    val file = name.removePrefix(BACKUP_FONT_PREFIX)
    return file != name &&
        (file.endsWith(".ttf", ignoreCase = true) || file.endsWith(".otf", ignoreCase = true)) &&
        file.none { it == '/' || it == '\\' || it == '\u0000' }
}

fun skippedBackupEntryLimit(name: String): Long =
    if (isBackupFontEntry(name)) BackupArchiveLimits.FONT_BYTES else BackupArchiveLimits.UNKNOWN_ENTRY_BYTES

enum class BackupValidationFailure { UNSUPPORTED_FORMAT, UNSUPPORTED_DATABASE, TOO_LARGE, INVALID_DATA }

internal fun BackupValidationFailure.messageResource(): StringResource =
    when (this) {
        BackupValidationFailure.UNSUPPORTED_FORMAT -> Res.string.backup_unsupported_format
        BackupValidationFailure.UNSUPPORTED_DATABASE -> Res.string.backup_unsupported_database
        BackupValidationFailure.TOO_LARGE -> Res.string.backup_too_large
        BackupValidationFailure.INVALID_DATA -> Res.string.backup_invalid_data
    }

class BackupValidationException(
    val reason: BackupValidationFailure,
    cause: Throwable? = null,
    message: String = reason.name,
) : IllegalArgumentException(message, cause)

fun requireBackupSize(
    size: Long,
    limit: Long,
) {
    if (size > limit) throw BackupValidationException(BackupValidationFailure.TOO_LARGE)
}

fun BackupManifest.requireSupportedFormat() {
    val supportedAndroidBackup =
        format == "natune.android.backup" &&
            formatVersion == 1 &&
            platform == BackupPlatform.ANDROID
    if (formatVersion !in 1..BackupManifest.CURRENT_FORMAT_VERSION || (format != null && !supportedAndroidBackup)) {
        throw BackupValidationException(BackupValidationFailure.UNSUPPORTED_FORMAT, message = "Unsupported backup format")
    }
}

fun shouldMigrateDatabaseLikes(settingKeys: Set<String>?): Boolean = LIKED_SONGS_SETTING_KEY !in settingKeys.orEmpty()

fun requireSupportedBackupDatabaseVersion(
    version: Int,
    currentVersion: Int,
    roomIdentity: String? = null,
) {
    if (version != 1 && version !in 36..currentVersion && !isLegacyNatuneDatabase(version, roomIdentity)) {
        throw BackupValidationException(
            BackupValidationFailure.UNSUPPORTED_DATABASE,
            message = "Backup database version $version is not supported",
        )
    }
}

// history_stat_exclusion holds per-query scratch rows only; the Mixing tables arrived after the versioned table lists below were
// fixed. Their presence says nothing about the backup's version.
private val TRANSIENT_TABLES = setOf("history_stat_exclusion", "song_analysis", "mixing_transition")

// From app/schemas/app.natune.db.InternalDatabase in the pre-KMP Android app.
private val natuneRoomIdentities =
    mapOf(
        1 to "38686a738e9e794eca8e1f635cf072b0",
        2 to "3a7db15c3d60f94f6a7acc75fad88d79",
        3 to "b0a90e3281fad7803ea9fadbc6aac04f",
        4 to "fe70b678dc51b8cad5fd1cb4eadbb95d",
        5 to "2ab124580a16b74c86883a1a06edae27",
        6 to "e099eec2e21e2def3fd2dc8b29798a02",
        7 to "8badff35bb8509366509650a5b15634a",
        8 to "8de04c586d6be08319c8fab4240706ff",
        9 to "ccad10efd9b5c5ee1dc9b42c6e3715fd",
        10 to "465b6d837bb0b1291e375df6f08219cb",
        11 to "de2e37d1206f721ad51de3a08f66f99c",
        12 to "8db3d5731dbcc716a90427d4dde63c66",
        13 to "8db3d5731dbcc716a90427d4dde63c66",
        14 to "8d828b8d2d5ddc5730c653d29c853ff0",
        15 to "b2aefbaf97375d551a710d2cbc5e3393",
        16 to "b78ea238955043c3308d49775d7267a8",
        17 to "59f80ce4b59b0c31db6e5895871ae26d",
        18 to "a92d7d81fc8b49d3b1e9f92f6a1c4b7e",
        19 to "c8f37a94d4c749f6a6c07a53f7b2e1fc",
        20 to "d9f47b95e5d749f7b7c08a64f8c3f2fd",
        21 to "e0f58c96f6e849f8c8d09b75f9d4f3fe",
        22 to "e0f58c96f6e849f8c8d09b75f9d4f3fe",
        25 to "8c313bbe74554f85ff9bfb1e3c435c92",
        27 to "a710122992e4ef53d01bfebf9c28e06f",
        29 to "772edecd05bfe416759b288b67803110",
        32 to "daf0d041ea5cf135417580ee796bc8dd",
        33 to "742f2985647ef4a39516e543e0d5ad09",
        34 to "92ba879b4210216ecb5c7aa4a427c69a",
        35 to "1f5d17cf2c97c4b3bd1decaf230c3296",
        36 to "7f6fc454b3f0d77468bc4ae9d5a71c3f",
        37 to "ea9228eb769d7cdde2b6a9a6a4532182",
        38 to "db2d6e2258ab375d62fdf5e543be2b09",
        39 to "5d24a191640ead2be1499cd924f7155d",
    )

fun isLegacyNatuneDatabase(
    version: Int,
    identity: String?,
): Boolean =
    identity != null &&
        (
            natuneRoomIdentities[version] == identity ||
                // The shipped v39 database also wrote this identity for the same tables.
                (version == 39 && identity == "8b4834dc4307c64ed4cb59e05b1296c4")
        )

fun requireSupportedBackupDatabaseTables(
    version: Int,
    allTables: Set<String>,
    roomIdentity: String? = null,
) {
    requireSupportedBackupDatabaseVersion(version, DATABASE_VERSION, roomIdentity)
    val tables = allTables - TRANSIENT_TABLES
    if (isLegacyNatuneDatabase(version, roomIdentity)) {
        val expected =
            buildSet {
                addAll(listOf("song", "artist", "playlist"))
                if (version < 10) add("download")
                if (version == 1) {
                    add("playlist_song")
                } else {
                    addAll(listOf("album", "album_artist_map", "playlist_song_map", "search_history", "song_album_map", "song_artist_map"))
                }
                if (version >= 3) add("format")
                if (version >= 4) add("lyrics")
                if (version >= 8) add("event")
                if (version >= 9) add("related_song_map")
                if (version >= 16) add("set_video_id")
                if (version >= 18) add("playCount")
                if (version >= 25) addAll(listOf("tag", "playlist_tag_map"))
                if (version >= 32) addAll(listOf("library_top_mix", "library_top_mix_song_map"))
                if (version >= 37) add("podcast_progress")
                if (version >= 38) add("song_metadata_override")
            }
        require(tables == expected) { "Natune backup tables do not match the Room schema" }
        return
    }
    val required =
        when {
            version == 1 -> setOf("song", "artist", "playlist", "playlist_song")
            version < 40 -> ROOM_DATA_TABLES - "speed_dial"
            version < 50 -> ROOM_DATA_TABLES
            version < 51 -> ROOM_DATA_TABLES + "import_track_match"
            else -> ROOM_DATA_TABLES + setOf("import_track_match", "history_snapshot", "history_provenance", "history_import_policy")
        } + (if (version >= 58) setOf("pending_scrobble") else emptySet())
    val supported =
        when {
            version == 1 -> {
                ROOM_DATA_TABLES + setOf("cached_audio", "playlist_song", "speed_dial_item", "download")
            }

            version < 40 -> {
                ROOM_DATA_TABLES + "speed_dial_item"
            }

            else -> {
                ROOM_DATA_TABLES + "cached_audio" +
                    (if (version >= 50) setOf("import_track_match") else emptySet()) +
                    (if (version >= 51) setOf("history_snapshot", "history_provenance", "history_import_policy") else emptySet()) +
                    (if (version >= 58) setOf("pending_scrobble") else emptySet())
            }
        }
    val speedDialTables = tables.intersect(setOf("speed_dial", "speed_dial_item"))
    require(
        tables.containsAll(required) &&
            tables.all { it in supported } &&
            speedDialTables.size <= 1 &&
            (version !in 36..39 || speedDialTables.isNotEmpty()),
    ) {
        "Backup database schema does not match its declared version"
    }
}

// v13's Edit song replaced a YouTube song's artists with new local artists. Keep that edit as the custom artist,
// since library sync maps the YouTube artists back onto the song.
private val LEGACY_EDITED_ARTISTS_SQL =
    """
    UPDATE song SET customArtist = (
        SELECT group_concat(name, ', ') FROM (
            SELECT artist.name FROM song_artist_map JOIN artist ON artist.id = song_artist_map.artistId
            WHERE song_artist_map.songId = song.id ORDER BY song_artist_map.position
        )
    )
    WHERE customArtist IS NULL AND isLocal NOT IN (1, 'true')
        AND EXISTS (SELECT 1 FROM song_artist_map WHERE song_artist_map.songId = song.id)
        AND NOT EXISTS (
            SELECT 1 FROM song_artist_map JOIN artist ON artist.id = song_artist_map.artistId
            WHERE song_artist_map.songId = song.id AND NOT (artist.isLocal IN (1, 'true') AND artist.id LIKE 'LA%')
        )
    """.trimIndent()

fun legacyBackupDataMigrations(version: Int): List<String> {
    requireSupportedBackupDatabaseVersion(version, DATABASE_VERSION)
    return buildList {
        if (version < 45) {
            addAll(MIGRATION_44_45_DATA_SQL)
            add(LEGACY_EDITED_ARTISTS_SQL)
        }
        if (version < 46) addAll(MIGRATION_45_46_SQL)
        if (version < 51) {
            add("UPDATE event SET playTimeKnown = 0 WHERE source = 'YOUTUBE'")
            add("INSERT INTO history_import_policy (id, enabled) VALUES (1, 0)")
        }
    }
}

fun shouldConvertRestoredDatabase(
    backupVersion: Int,
    backupIdentityHash: String?,
    currentVersion: Int,
    currentIdentityHash: String?,
): Boolean {
    require(backupVersion <= currentVersion) {
        "Backup database version $backupVersion is newer than supported version $currentVersion"
    }
    return backupVersion < currentVersion ||
        backupIdentityHash == null ||
        currentIdentityHash == null ||
        backupIdentityHash != currentIdentityHash
}

fun legacySpeedDialIndexExpression(sourceTable: String): String =
    """
    (SELECT COUNT(*) - 1
    FROM legacy.${sourceTable.sqlIdentifier()} AS earlier_speed_dial
    WHERE earlier_speed_dial.createDate < legacy_speed_dial.createDate
        OR (earlier_speed_dial.createDate = legacy_speed_dial.createDate
            AND earlier_speed_dial.id <= legacy_speed_dial.id))
    """.trimIndent()

fun legacyTableSourceExpression(
    sourceTable: String,
    needsSpeedDialIndex: Boolean,
): String =
    buildString {
        append("legacy.")
        append(sourceTable.sqlIdentifier())
        if (needsSpeedDialIndex) append(" AS legacy_speed_dial")
    }

internal fun String.sqlIdentifier(): String = "\"${replace("\"", "\"\"")}\""
