package com.metrolist.shared.backup

import com.metrolist.shared.constants.ArtistNameAliasesJsonKey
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

// Replaced together, so one account's cookie is never used with another account's details.
private val youTubeSignInKeys =
    setOf(
        YOUTUBE_COOKIE_KEY,
        "visitorData",
        "dataSyncId",
        "innerTubeAuthUser",
        "accountName",
        "accountEmail",
        "accountChannelHandle",
        "accountThumbnail",
    )

fun PortableSetting.backupCategory(): BackupCategory =
    when (key) {
        // Likes are stored as a setting but belong to the library.
        LIKED_SONGS_SETTING_KEY -> BackupCategory.LIBRARY

        in secureSettingsKeys -> BackupCategory.ACCOUNT

        else -> BackupCategory.SETTINGS
    }

/** The unencrypted settings of a backup. Sign-ins are left out, because they are only saved encrypted. */
fun PortableSettings.withoutAccounts(categories: Set<BackupCategory>): PortableSettings =
    copy(
        entries = entries.filter { it.backupCategory() in categories - BackupCategory.ACCOUNT },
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
    // Restoring account data clears every sign-in and the artist aliases first, so list the ones to keep.
    val kept =
        current.entries.filter { entry ->
            val keepsSignIn =
                entry.backupCategory() == BackupCategory.ACCOUNT && !(replacesYouTube && entry.key in youTubeSignInKeys)
            entry.key !in restoredKeys && (keepsSignIn || entry.key == ArtistNameAliasesJsonKey)
        }
    return PortableSettings(entries = restored + kept)
}
