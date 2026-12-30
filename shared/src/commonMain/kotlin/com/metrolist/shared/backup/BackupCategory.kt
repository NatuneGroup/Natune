package com.metrolist.shared.backup

import com.metrolist.shared.constants.ArchivePoolCustomBaseUrlKey
import com.metrolist.shared.constants.ArchivePoolCustomReadKeyKey
import com.metrolist.shared.constants.ArtistNameAliasesJsonKey
import com.metrolist.shared.constants.DatabaseLikesRecoveryVersionKey
import com.metrolist.shared.constants.DelegatedSessionDataSyncIdKey
import com.metrolist.shared.constants.DelegatedSessionIdKey
import com.metrolist.shared.constants.DeletedPlaylistIdsJsonKey
import com.metrolist.shared.constants.LastLibraryRefreshAccountKey
import com.metrolist.shared.constants.LastLibraryRefreshEpochKey
import com.metrolist.shared.constants.LastRemoteLibraryItemKeysJsonKey
import com.metrolist.shared.constants.LikedSongsCustomOrdersJsonKey
import com.metrolist.shared.constants.LikedSongsOrderAccountKey
import com.metrolist.shared.constants.LikedSongsOrderCustomizedKey
import com.metrolist.shared.constants.LikedSongsRecencyJsonKey
import com.metrolist.shared.constants.PendingRemoteLibraryRemovalKeysJsonKey
import com.metrolist.shared.constants.PendingSongVotesJsonKey
import com.metrolist.shared.settings.PortableSetting
import com.metrolist.shared.settings.PortableSettings
import com.metrolist.shared.settings.secureSettingsKeys

enum class BackupCategory {
    LIBRARY,
    ACCOUNT,
    SETTINGS,
}

/** What a backup file holds. [accountsEncrypted] means its sign-ins need the password it was made with. */
data class BackupContents(
    val categories: Set<BackupCategory>,
    val accountsEncrypted: Boolean,
)

private const val YOUTUBE_COOKIE_KEY = "innerTubeCookie"

private val poolConnectionKeys = setOf(ArchivePoolCustomBaseUrlKey, ArchivePoolCustomReadKeyKey)

// Replaced together, so one account's cookie is never used with another account's details.
private val youTubeSignInKeys =
    setOf(
        YOUTUBE_COOKIE_KEY,
        "visitorData",
        "dataSyncId",
        DelegatedSessionIdKey,
        DelegatedSessionDataSyncIdKey,
        "innerTubeAuthUser",
        "accountName",
        "accountEmail",
        "accountChannelHandle",
        "accountThumbnail",
    )

/**
 * Settings that describe the library: likes and their order, votes not yet sent, blocked songs and artists, and what
 * the last library sync saw. They are restored with the library they describe.
 */
val libraryBackupSettingKeys: Set<String> =
    setOf(
        LIKED_SONGS_SETTING_KEY,
        "likedSongIds",
        "dislikedSongIds",
        LikedSongsRecencyJsonKey,
        LikedSongsOrderCustomizedKey,
        LikedSongsOrderAccountKey,
        LikedSongsCustomOrdersJsonKey,
        PendingSongVotesJsonKey,
        DatabaseLikesRecoveryVersionKey,
        "blockedSongIds",
        "blockedSongsJson",
        "blockedArtistIds",
        "blockedArtistsJson",
        LastLibraryRefreshEpochKey,
        LastLibraryRefreshAccountKey,
        LastRemoteLibraryItemKeysJsonKey,
        PendingRemoteLibraryRemovalKeysJsonKey,
        DeletedPlaylistIdsJsonKey,
    )

fun PortableSetting.backupCategory(): BackupCategory =
    when (key) {
        in libraryBackupSettingKeys -> BackupCategory.LIBRARY
        in secureSettingsKeys -> BackupCategory.ACCOUNT
        else -> BackupCategory.SETTINGS
    }

/** The unencrypted settings of a backup. Sign-ins are left out, because they are only saved encrypted. */
fun PortableSettings.withoutAccounts(categories: Set<BackupCategory>? = null): PortableSettings =
    copy(
        entries =
            entries.filter { entry ->
                val category = entry.backupCategory()
                category != BackupCategory.ACCOUNT && (categories == null || category in categories)
            },
        includesAccountData = false,
    )

/**
 * Keeps the parts of [backup] chosen in [categories]. [accounts] holds its decrypted sign-ins, or null when none are
 * encrypted. A sign-in that the backup does not have is kept from [current].
 */
fun selectRestoredSettings(
    backup: PortableSettings?,
    accounts: List<PortableSetting>?,
    current: PortableSettings,
    categories: Set<BackupCategory>,
): PortableSettings {
    val entries = backup?.entries.orEmpty()
    val selected = entries.filter { it.backupCategory() in categories - BackupCategory.ACCOUNT }
    val found =
        if (BackupCategory.ACCOUNT in categories) {
            (accounts ?: entries).filter { it.backupCategory() == BackupCategory.ACCOUNT }
        } else {
            emptyList()
        }
    val replacesYouTube = found.any { it.key == YOUTUBE_COOKIE_KEY && it.value.isNotBlank() }
    val signIns = if (replacesYouTube) found else found.filterNot { it.key in youTubeSignInKeys }
    if (signIns.isEmpty()) return PortableSettings(entries = selected, includesAccountData = false)
    val restored = selected + signIns
    val restoredKeys = restored.mapTo(mutableSetOf(), PortableSetting::key)
    val replacesPoolConnection = signIns.any { it.key in poolConnectionKeys }
    // Restoring account data clears every sign-in and the artist aliases first, so list the ones to keep.
    val kept =
        current.entries.filter { entry ->
            val keepsSignIn =
                entry.backupCategory() == BackupCategory.ACCOUNT &&
                    !(replacesYouTube && entry.key in youTubeSignInKeys) &&
                    !(replacesPoolConnection && entry.key in poolConnectionKeys)
            entry.key !in restoredKeys && (keepsSignIn || entry.key == ArtistNameAliasesJsonKey)
        }
    return PortableSettings(entries = restored + kept)
}
