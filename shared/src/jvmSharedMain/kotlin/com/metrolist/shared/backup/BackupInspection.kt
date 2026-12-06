package com.metrolist.shared.backup

import com.metrolist.shared.settings.ArtistNameAliases
import com.metrolist.shared.settings.PortableSettings
import com.metrolist.shared.settings.Settings
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipInputStream

private val inspectionJson = Json { ignoreUnknownKeys = true }

private val inspectedEntries =
    setOf(
        BACKUP_MANIFEST_ENTRY,
        BACKUP_SETTINGS_ENTRY,
        LEGACY_SETTINGS_ENTRY,
        NATUNE_SETTINGS_XML_ENTRY,
        ArtistNameAliases.BACKUP_FILENAME,
        BackupAccountVault.ENTRY_NAME,
    )

/**
 * What the backup archive in [input] holds, without changing anything. It makes the same checks as a restore, so
 * anything offered can be restored. [readLegacySettings] reads Metrolist's older settings file.
 */
suspend fun Settings.inspectBackup(
    input: InputStream,
    readLegacySettings: suspend (ByteArray) -> PortableSettings,
): BackupContents {
    val files = mutableMapOf<String, ByteArray>()
    var manifest: BackupManifest? = null
    var hasDatabase = false
    var hasWal = false
    var entryCount = 0
    var readBytes = 0L
    ZipInputStream(input.buffered()).use { zip ->
        var entry = zip.nextEntry
        while (entry != null) {
            check(++entryCount <= BackupArchiveLimits.ENTRY_COUNT) { "Backup contains too many entries" }
            val name = entry.name
            readBytes +=
                when (name) {
                    BACKUP_DATABASE_ENTRY -> {
                        check(!hasDatabase) { "Backup contains duplicate database entries" }
                        hasDatabase = true
                        zip.readInto(NullOutput, BackupArchiveLimits.DATABASE_BYTES)
                    }

                    "$BACKUP_DATABASE_ENTRY-wal" -> {
                        check(!hasWal) { "Backup contains duplicate WAL entries" }
                        hasWal = true
                        zip.readInto(NullOutput, BackupArchiveLimits.DATABASE_BYTES)
                    }

                    "$BACKUP_DATABASE_ENTRY-shm" -> {
                        zip.readInto(NullOutput, BackupArchiveLimits.DATABASE_BYTES)
                    }

                    in inspectedEntries -> {
                        check(name !in files) { "Backup contains duplicate $name entries" }
                        val limit =
                            if (name ==
                                BACKUP_MANIFEST_ENTRY
                            ) {
                                BackupArchiveLimits.MANIFEST_BYTES
                            } else {
                                BackupArchiveLimits.SETTINGS_BYTES
                            }
                        val bytes = ByteArrayOutputStream()
                        zip.readInto(bytes, limit).also {
                            val content = bytes.toByteArray()
                            files[name] = content
                            if (name == BACKUP_MANIFEST_ENTRY) {
                                manifest =
                                    inspectionJson
                                        .decodeFromString(BackupManifest.serializer(), content.decodeToString())
                                        .also { it.requireSupportedFormat() }
                            }
                        }
                    }

                    else -> {
                        zip.readInto(NullOutput, skippedBackupEntryLimit(name))
                    }
                }
            check(readBytes <= BackupArchiveLimits.TOTAL_UNCOMPRESSED_BYTES) { "Backup is too large" }
            zip.closeEntry()
            entry = zip.nextEntry
        }
    }
    check(!hasWal || hasDatabase) { "Backup WAL has no database" }
    val found =
        files[BACKUP_SETTINGS_ENTRY]?.let { readBackupSettings(inspectionJson, it.decodeToString(), manifest) }
            ?: files[NATUNE_SETTINGS_XML_ENTRY]?.let { readNatuneSettingsXml(it.decodeToString()) }
            ?: files[LEGACY_SETTINGS_ENTRY]?.let { readLegacySettings(it) }
    val accountsEncrypted = BackupAccountVault.ENTRY_NAME in files
    val categories =
        buildSet {
            if (hasDatabase) add(BackupCategory.LIBRARY)
            if (accountsEncrypted) add(BackupCategory.ACCOUNT)
            if (ArtistNameAliases.BACKUP_FILENAME in files) add(BackupCategory.SETTINGS)
            found?.entries.orEmpty().mapTo(this) { it.backupCategory() }
            // Library settings, such as likes, need the library they belong to.
            if (!hasDatabase) remove(BackupCategory.LIBRARY)
        }
    check(categories.isNotEmpty()) { "Backup does not contain Metrolist data" }
    return BackupContents(categories, accountsEncrypted)
}

private object NullOutput : OutputStream() {
    override fun write(value: Int) = Unit

    override fun write(
        bytes: ByteArray,
        offset: Int,
        length: Int,
    ) = Unit
}

private fun InputStream.readInto(
    output: OutputStream,
    maxBytes: Long,
): Long {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var total = 0L
    while (true) {
        val read = read(buffer)
        if (read < 0) return total
        total += read
        check(total <= maxBytes) { "Backup entry is too large" }
        output.write(buffer, 0, read)
    }
}
