/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.backup

data class BackupArchiveInspection(
    val availableCategories: Set<BackupCategory>,
    val hasEncryptedAccounts: Boolean = false,
    val hasFonts: Boolean = false,
    val errorMessage: String? = null,
) {
    val isValid: Boolean get() = errorMessage == null && availableCategories.isNotEmpty()
}

enum class BackupFolderProvider {
    DRIVE,
    DROPBOX,
    NEXTCLOUD,
    ONEDRIVE,
    LOCAL,
    UNKNOWN,
}

private const val LOCAL_STORAGE_AUTHORITY = "com.android.externalstorage.documents"

private val FOLDER_PROVIDER_AUTHORITIES: Map<String, BackupFolderProvider> =
    mapOf(
        "com.google.android.apps.docs.storage" to BackupFolderProvider.DRIVE,
        "com.google.android.apps.docs.storage.legacy" to BackupFolderProvider.DRIVE,
        "com.dropbox.android.providers.DocumentsProvider" to BackupFolderProvider.DROPBOX,
        "org.nextcloud.documents" to BackupFolderProvider.NEXTCLOUD,
        "org.nextcloud.android.files.documentsStorageAccess" to BackupFolderProvider.NEXTCLOUD,
        "com.microsoft.skydrive.content.SkyDriveProvider" to BackupFolderProvider.ONEDRIVE,
        "com.onedrive.android.content.OneDriveDocumentsProvider" to BackupFolderProvider.ONEDRIVE,
        LOCAL_STORAGE_AUTHORITY to BackupFolderProvider.LOCAL,
        "localfs" to BackupFolderProvider.LOCAL,
    )

fun backupFolderAuthority(uri: String): String? {
    if (!uri.contains("://")) return null
    return uri.substringAfter("://").substringBefore('/').takeIf { it.isNotEmpty() }
}

fun backupFolderProvider(uri: String): BackupFolderProvider {
    val authority = backupFolderAuthority(uri) ?: return BackupFolderProvider.UNKNOWN
    return FOLDER_PROVIDER_AUTHORITIES[authority] ?: BackupFolderProvider.UNKNOWN
}

fun isLocalStorageFolderUri(uri: String): Boolean = backupFolderAuthority(uri) == LOCAL_STORAGE_AUTHORITY
