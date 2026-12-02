/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.android.backup

import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.os.Build
import android.os.Process
import android.system.Os
import androidx.core.database.sqlite.transaction
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room3.Room
import androidx.room3.exclusiveTransaction
import androidx.room3.useReaderConnection
import androidx.room3.useWriterConnection
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.metrolist.android.utils.AppFontManager
import com.metrolist.android.utils.QuickFontManager
import com.metrolist.shared.backup.BACKUP_DATABASE_ENTRY
import com.metrolist.shared.backup.BACKUP_FONT_PREFIX
import com.metrolist.shared.backup.BACKUP_MANIFEST_ENTRY
import com.metrolist.shared.backup.BACKUP_SETTINGS_ENTRY
import com.metrolist.shared.backup.BackupAccountVault
import com.metrolist.shared.backup.BackupArchiveLimits
import com.metrolist.shared.backup.BackupCategory
import com.metrolist.shared.backup.BackupContents
import com.metrolist.shared.backup.BackupFont
import com.metrolist.shared.backup.BackupManifest
import com.metrolist.shared.backup.BackupPasswordException
import com.metrolist.shared.backup.BackupPlatform
import com.metrolist.shared.backup.LEGACY_SETTINGS_ENTRY
import com.metrolist.shared.backup.NATUNE_SETTINGS_XML_ENTRY
import com.metrolist.shared.backup.backupCategory
import com.metrolist.shared.backup.checkpointBackupDatabase
import com.metrolist.shared.backup.copyLegacyBackupTables
import com.metrolist.shared.backup.invalidateRestoredDataRepairs
import com.metrolist.shared.backup.isAppTrigger
import com.metrolist.shared.backup.requireBackupSize
import com.metrolist.shared.backup.requireSupportedFormat
import com.metrolist.shared.backup.selectRestoredSettings
import com.metrolist.shared.backup.shouldConvertRestoredDatabase
import com.metrolist.shared.backup.validateAndMigrateBackupDatabase
import com.metrolist.shared.backup.withLegacyArtistNameAliases
import com.metrolist.shared.backup.withoutAccounts
import com.metrolist.shared.db.DATABASE_VERSION
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.entities.toSongItem
import com.metrolist.shared.db.getDatabaseBuilder
import com.metrolist.shared.discord.DiscordTokenStore
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.settings.ArtistNameAliases
import com.metrolist.shared.settings.PortableSetting
import com.metrolist.shared.settings.PortableSettings
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.state.restoreDatabaseLikes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.InputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

internal fun createFrameworkDatabaseSnapshot(
    database: SQLiteDatabase,
    source: File,
    destination: File,
) {
    check(File(database.path).canonicalFile == source.canonicalFile) { "Unexpected database snapshot source" }
    check(source.canonicalFile != destination.canonicalFile) { "Database snapshot must not replace its source" }
    check(destination.parentFile?.let { it.mkdirs() || it.isDirectory } != false) { "Could not create snapshot directory" }
    destination.delete()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        database.execSQL("VACUUM main INTO '${destination.canonicalPath.sqliteLiteral()}'")
        return
    }

    // Android 9 compatibility WAL is not reflected by isWriteAheadLoggingEnabled.
    val wasWriteAheadLoggingEnabled =
        database.rawQuery("PRAGMA journal_mode", null).use { cursor ->
            check(cursor.moveToFirst()) { "Could not read database journal mode" }
            cursor.getString(0).equals("wal", ignoreCase = true)
        }
    database.disableWriteAheadLogging()
    try {
        database.rawQuery("PRAGMA journal_mode", null).use { cursor ->
            check(cursor.moveToFirst() && !cursor.getString(0).equals("wal", ignoreCase = true)) {
                "Could not disable write-ahead logging for snapshot"
            }
        }
        database.transaction {
            source.copyTo(destination, overwrite = true)
        }
    } finally {
        if (wasWriteAheadLoggingEnabled) {
            check(database.enableWriteAheadLogging()) { "Could not restore write-ahead logging" }
        }
    }
}

internal suspend fun MusicDatabase.createRoomDatabaseSnapshot(
    source: File,
    destination: File,
) {
    check(source.canonicalFile != destination.canonicalFile) { "Database snapshot must not replace its source" }
    check(destination.parentFile?.let { it.mkdirs() || it.isDirectory } != false) { "Could not create snapshot directory" }
    useReaderConnection { connection ->
        connection.usePrepared("PRAGMA database_list") { statement ->
            check(statement.step() && File(statement.getText(2)).canonicalFile == source.canonicalFile) {
                "Unexpected database snapshot source"
            }
        }
    }
    val destinationWal = File("${destination.path}-wal")
    destination.delete()
    destinationWal.delete()
    File("${destination.path}-shm").delete()
    try {
        useWriterConnection<Unit> { connection ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                connection.usePrepared("VACUUM main INTO '${destination.canonicalPath.sqliteLiteral()}'") { it.step() }
            } else {
                connection.exclusiveTransaction {
                    source.copyTo(destination, overwrite = true)
                    val sourceWal = File("${source.path}-wal")
                    if (sourceWal.isFile) sourceWal.copyTo(destinationWal, overwrite = true)
                }
            }
        }
        AndroidSQLiteDriver().open(destination.path).use(::checkpointBackupDatabase)
    } catch (error: Throwable) {
        destination.delete()
        throw error
    } finally {
        destinationWal.delete()
        File("${destination.path}-shm").delete()
    }
}

private fun String.sqliteLiteral(): String = replace("'", "''")

class BackupRestoreManager(
    private val context: Context,
    private val database: MusicDatabase,
) {
    /** Saves only [categories]. Sign-ins are saved only in a file encrypted with [accountPassword]. */
    suspend fun backup(
        uri: Uri,
        categories: Set<BackupCategory>,
        accountPassword: String?,
    ): Result<Unit> =
        backup(BackupSelection(categories, accountPassword)) { archive ->
            context.contentResolver.openOutputStream(uri, "wt")?.use { output ->
                archive.inputStream().buffered().use { it.copyTo(output) }
                output.flush()
            } ?: error("Could not open backup destination")
        }

    /** Writes a v13 recovery database as a backup archive that Restore converts like any v13 backup. */
    suspend fun exportRecoveryCopy(
        database: File,
        uri: Uri,
    ): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openOutputStream(uri, "wt")?.use { output ->
                    ZipOutputStream(output.buffered()).use { zip ->
                        listOf(database, File("${database.path}-wal")).filter(File::isFile).forEach { file ->
                            zip.putNextEntry(ZipEntry(file.name))
                            file.inputStream().buffered().use { it.copyTo(zip) }
                            zip.closeEntry()
                        }
                    }
                } ?: error("Could not open backup destination")
            }
        }

    /** Saves a backup to [destination]. Without [categories], it holds everything, as automatic backups do. */
    suspend fun backup(
        destination: File,
        categories: Set<BackupCategory>? = null,
    ): Result<Unit> =
        backup(categories?.let { BackupSelection(it, accountPassword = null) }) { archive ->
            val liveDatabase = context.getDatabasePath(BACKUP_DATABASE_ENTRY)
            val protectedPaths =
                listOf(
                    liveDatabase,
                    File(liveDatabase.path + "-wal"),
                    File(liveDatabase.path + "-shm"),
                    File(liveDatabase.path + "-journal"),
                ).map { it.canonicalFile }
            check(destination.canonicalFile !in protectedPaths) { "Backup destination cannot replace the live database or its sidecars" }
            check(destination.parentFile?.let { it.mkdirs() || it.isDirectory } != false) { "Could not create backup directory" }
            val temporary = File(destination.parentFile, ".${destination.name}.tmp")
            try {
                archive.inputStream().buffered().use { input -> temporary.outputStream().buffered().use(input::copyTo) }
                Os.rename(temporary.absolutePath, destination.absolutePath)
            } finally {
                temporary.delete()
            }
        }

    private suspend fun backup(
        selection: BackupSelection?,
        writeArchive: (File) -> Unit,
    ): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                DiscordTokenStore.migrateLegacyCredentials(context)
                Settings.shared.flush()
                database.useReaderConnection { }
                val databasePath = context.getDatabasePath(BACKUP_DATABASE_ENTRY).path
                val staging = File(context.cacheDir, "metrolist-backup-${UUID.randomUUID()}")
                check(staging.mkdir()) { "Could not create backup directory" }
                try {
                    val snapshot = File(staging, BACKUP_DATABASE_ENTRY).takeIf { selection.includes(BackupCategory.LIBRARY) }
                    val archive = File(staging, "backup.zip")
                    snapshot?.let { createDatabaseSnapshot(File(databasePath), it) }
                    val exported = Settings.shared.exportBackupSettings()
                    val settings = if (selection == null) exported else exported.withoutAccounts(selection.categories)
                    ZipOutputStream(archive.outputStream().buffered()).use { zip ->
                        zip.putNextEntry(ZipEntry(BACKUP_MANIFEST_ENTRY))
                        zip.write(
                            json
                                .encodeToString(
                                    BackupManifest.serializer(),
                                    BackupManifest(
                                        BackupManifest.CURRENT_FORMAT_VERSION,
                                        BackupPlatform.ANDROID,
                                        snapshot?.let(::readDatabaseVersion),
                                    ),
                                ).toByteArray(),
                        )
                        zip.closeEntry()
                        zip.putNextEntry(ZipEntry(BACKUP_SETTINGS_ENTRY))
                        zip.write(
                            json.encodeToString(PortableSettings.serializer(), settings).toByteArray().also {
                                check(it.size <= BackupArchiveLimits.SETTINGS_BYTES) { "Backup settings are too large" }
                            },
                        )
                        zip.closeEntry()
                        val font =
                            Settings.shared.androidCustomFontFile
                                .takeIf { selection.includes(BackupCategory.SETTINGS) }
                                ?.let { AppFontManager.importedFontFile(context, it) }
                        if (font != null) {
                            zip.putNextEntry(ZipEntry(BACKUP_FONT_PREFIX + font.name))
                            font.inputStream().buffered().use { it.copyTo(zip, BackupArchiveLimits.FONT_BYTES) }
                            zip.closeEntry()
                        }
                        if (selection != null && BackupCategory.ACCOUNT in selection.categories) {
                            val accounts = exported.entries.filter { it.backupCategory() == BackupCategory.ACCOUNT }
                            zip.putNextEntry(ZipEntry(BackupAccountVault.ENTRY_NAME))
                            zip.write(BackupAccountVault.seal(accounts, selection.accountPassword.orEmpty()))
                            zip.closeEntry()
                        }
                        if (snapshot != null) {
                            zip.putNextEntry(ZipEntry(BACKUP_DATABASE_ENTRY))
                            snapshot.inputStream().buffered().use { it.copyTo(zip, BackupArchiveLimits.DATABASE_BYTES) }
                            zip.closeEntry()
                        }
                    }
                    writeArchive(archive)
                } finally {
                    staging.deleteRecursively()
                }
            }
        }

    /** Finds what can be restored from [uri] without changing anything. */
    suspend fun inspect(uri: Uri): Result<BackupContents> =
        withContext(Dispatchers.IO) {
            runCatching {
                val files = mutableMapOf<String, ByteArray>()
                var hasDatabase = false
                var hasWal = false
                var entryCount = 0
                var readBytes = 0L
                context.contentResolver.openInputStream(uri)?.use { rawInput ->
                    ZipInputStream(rawInput.buffered()).use { zip ->
                        var entry = zip.nextEntry
                        while (entry != null) {
                            check(++entryCount <= BackupArchiveLimits.ENTRY_COUNT) { "Backup contains too many entries" }
                            when (entry.name) {
                                // The same checks as a restore, so a backup offered here can be restored.
                                BACKUP_DATABASE_ENTRY -> {
                                    check(!hasDatabase) { "Backup contains duplicate database entries" }
                                    hasDatabase = true
                                    readBytes += zip.discard(BackupArchiveLimits.DATABASE_BYTES)
                                }

                                "$BACKUP_DATABASE_ENTRY-wal" -> {
                                    check(!hasWal) { "Backup contains duplicate WAL entries" }
                                    hasWal = true
                                    readBytes += zip.discard(BackupArchiveLimits.DATABASE_BYTES)
                                }

                                "$BACKUP_DATABASE_ENTRY-shm" -> {
                                    readBytes += zip.discard(BackupArchiveLimits.DATABASE_BYTES)
                                }

                                in inspectedEntries -> {
                                    check(entry.name !in files) { "Backup contains duplicate ${entry.name} entries" }
                                    val limit =
                                        if (entry.name == BACKUP_MANIFEST_ENTRY) {
                                            BackupArchiveLimits.MANIFEST_BYTES
                                        } else {
                                            BackupArchiveLimits.SETTINGS_BYTES
                                        }
                                    val bytes = zip.readLimited(limit)
                                    readBytes += bytes.size
                                    files[entry.name] = bytes
                                }

                                else -> {
                                    readBytes += zip.discard(skippedBackupEntryLimit(entry.name))
                                }
                            }
                            check(readBytes <= BackupArchiveLimits.TOTAL_UNCOMPRESSED_BYTES) { "Backup is too large" }
                            zip.closeEntry()
                            entry = zip.nextEntry
                        }
                    }
                } ?: error("Could not open backup")
                check(!hasWal || hasDatabase) { "Backup WAL has no database" }
                val manifest =
                    files[BACKUP_MANIFEST_ENTRY]?.let { json.decodeFromString(BackupManifest.serializer(), it.decodeToString()) }
                manifest?.requireSupportedFormat()
                val found =
                    files[BACKUP_SETTINGS_ENTRY]?.let { Settings.shared.readBackupSettings(json, it.decodeToString(), manifest) }
                        ?: files[NATUNE_SETTINGS_XML_ENTRY]?.let { Settings.shared.readNatuneSettingsXml(it.decodeToString()) }
                        ?: files[LEGACY_SETTINGS_ENTRY]?.let { readLegacySettings(it) }
                val accountsEncrypted = BackupAccountVault.ENTRY_NAME in files
                val categories =
                    buildSet {
                        if (hasDatabase) add(BackupCategory.LIBRARY)
                        if (accountsEncrypted) add(BackupCategory.ACCOUNT)
                        if (ArtistNameAliases.BACKUP_FILENAME in files) add(BackupCategory.SETTINGS)
                        // Likes are stored in the settings, but need the library they belong to.
                        found?.entries.orEmpty().mapTo(this) { it.backupCategory() }
                        if (!hasDatabase) remove(BackupCategory.LIBRARY)
                    }
                check(categories.isNotEmpty()) { "Backup does not contain Metrolist data" }
                BackupContents(categories, accountsEncrypted)
            }.onFailure { if (it is CancellationException) throw it }
        }

    /** Restores only [categories], and leaves the rest of the app's data as it is. */
    suspend fun restore(
        uri: Uri,
        categories: Set<BackupCategory>,
        accountPassword: String?,
    ): Result<Unit> = restoreInput(BackupSelection(categories, accountPassword)) { context.contentResolver.openInputStream(uri) }

    suspend fun restore(file: File): Result<Unit> = restoreInput(selection = null) { file.inputStream() }

    private suspend fun restoreInput(
        selection: BackupSelection?,
        openInput: () -> InputStream?,
    ): Result<Unit> =
        withContext(Dispatchers.IO) {
            var restoreStage = RestoreStage.READING_BACKUP
            val stagedDb = File(context.cacheDir, "restore-$BACKUP_DATABASE_ENTRY")
            val stagedWal = File("${stagedDb.path}-wal")
            val stagedSettings = File(context.cacheDir, "restore-$BACKUP_SETTINGS_ENTRY")
            val stagedLegacySettings = File(context.cacheDir, "restore-$LEGACY_SETTINGS_ENTRY")
            val stagedFonts = File(context.cacheDir, "restore-fonts")

            runCatching {
                try {
                    database.useReaderConnection { }
                    val currentDbPath = context.getDatabasePath(BACKUP_DATABASE_ENTRY).path
                    val currentDbVersion = DATABASE_VERSION

                    stagedDb.delete()
                    stagedWal.delete()
                    File("${stagedDb.path}-shm").delete()
                    stagedSettings.delete()
                    stagedLegacySettings.delete()
                    stagedFonts.deleteRecursively()

                    var aliasJson: String? = null
                    var foundDb = false
                    var foundSettings = false
                    var foundLegacySettings = false
                    var foundWal = false
                    var natuneSettings: PortableSettings? = null
                    var accountVault: ByteArray? = null
                    val fonts = mutableMapOf<String, File>()
                    var backupFont: BackupFont? = null
                    var manifest: BackupManifest? = null
                    var entryCount = 0
                    var extractedBytes = 0L
                    openInput()?.use { rawInput ->
                        ZipInputStream(rawInput.buffered()).use { zip ->
                            var entry = zip.nextEntry
                            while (entry != null) {
                                check(++entryCount <= BackupArchiveLimits.ENTRY_COUNT) { "Backup contains too many entries" }
                                when (entry.name) {
                                    BACKUP_DATABASE_ENTRY -> {
                                        check(!foundDb) { "Backup contains duplicate database entries" }
                                        foundDb = true
                                        // A restore without the library only checks the database's size.
                                        extractedBytes +=
                                            if (selection.includes(BackupCategory.LIBRARY)) {
                                                stagedDb.outputStream().buffered().use {
                                                    zip.copyTo(it, BackupArchiveLimits.DATABASE_BYTES)
                                                }
                                            } else {
                                                zip.discard(BackupArchiveLimits.DATABASE_BYTES)
                                            }
                                    }

                                    BACKUP_SETTINGS_ENTRY -> {
                                        check(!foundSettings) { "Backup contains duplicate settings entries" }
                                        foundSettings = true
                                        extractedBytes +=
                                            stagedSettings.outputStream().buffered().use {
                                                zip.copyTo(it, BackupArchiveLimits.SETTINGS_BYTES)
                                            }
                                    }

                                    LEGACY_SETTINGS_ENTRY -> {
                                        check(!foundLegacySettings) { "Backup contains duplicate legacy settings entries" }
                                        foundLegacySettings = true
                                        extractedBytes +=
                                            stagedLegacySettings.outputStream().buffered().use {
                                                zip.copyTo(it, BackupArchiveLimits.SETTINGS_BYTES)
                                            }
                                    }

                                    NATUNE_SETTINGS_XML_ENTRY -> {
                                        check(natuneSettings == null) { "Duplicate Natune settings" }
                                        val bytes = zip.readLimited(BackupArchiveLimits.SETTINGS_BYTES)
                                        extractedBytes += bytes.size
                                        natuneSettings = Settings.shared.readNatuneSettingsXml(bytes.decodeToString())
                                        backupFont = readNatuneXmlBackupFont(bytes.decodeToString())
                                    }

                                    BackupAccountVault.ENTRY_NAME -> {
                                        check(accountVault == null) { "Backup contains duplicate sign-ins" }
                                        val bytes = zip.readLimited(BackupArchiveLimits.SETTINGS_BYTES)
                                        extractedBytes += bytes.size
                                        accountVault = bytes
                                    }

                                    ArtistNameAliases.BACKUP_FILENAME -> {
                                        check(aliasJson == null) { "Backup contains duplicate artist aliases" }
                                        val bytes = zip.readLimited(BackupArchiveLimits.SETTINGS_BYTES)
                                        extractedBytes += bytes.size
                                        aliasJson = bytes.decodeToString()
                                    }

                                    BACKUP_MANIFEST_ENTRY -> {
                                        check(manifest == null) { "Backup contains duplicate manifests" }
                                        val bytes = zip.readLimited(BackupArchiveLimits.MANIFEST_BYTES)
                                        extractedBytes += bytes.size
                                        manifest = json.decodeFromString(BackupManifest.serializer(), bytes.decodeToString())
                                    }

                                    "$BACKUP_DATABASE_ENTRY-wal" -> {
                                        check(!foundWal) { "Backup contains duplicate WAL entries" }
                                        foundWal = true
                                        extractedBytes +=
                                            if (selection.includes(BackupCategory.LIBRARY)) {
                                                stagedWal.outputStream().buffered().use {
                                                    zip.copyTo(it, BackupArchiveLimits.DATABASE_BYTES)
                                                }
                                            } else {
                                                zip.discard(BackupArchiveLimits.DATABASE_BYTES)
                                            }
                                    }

                                    "$BACKUP_DATABASE_ENTRY-shm" -> {
                                        extractedBytes += zip.discard(BackupArchiveLimits.DATABASE_BYTES)
                                    }

                                    else -> {
                                        val limit = skippedBackupEntryLimit(entry.name)
                                        val isNewFont = isBackupFontEntry(entry.name) && entry.name !in fonts
                                        extractedBytes +=
                                            if (isNewFont && selection.includes(BackupCategory.SETTINGS)) {
                                                val font = File(stagedFonts.apply { mkdirs() }, fonts.size.toString())
                                                fonts[entry.name] = font
                                                font.outputStream().buffered().use { zip.copyTo(it, limit) }
                                            } else {
                                                zip.discard(limit)
                                            }
                                    }
                                }
                                check(extractedBytes <= BackupArchiveLimits.TOTAL_UNCOMPRESSED_BYTES) { "Backup is too large" }
                                zip.closeEntry()
                                entry = zip.nextEntry
                            }
                        }
                    } ?: error("Could not open backup")

                    val foundVault = selection != null && accountVault != null
                    if (!foundDb && !foundSettings && !foundLegacySettings && natuneSettings == null && aliasJson == null && !foundVault) {
                        error("Backup does not contain Metrolist data")
                    }
                    check(!foundWal || foundDb) { "Backup WAL has no database" }
                    manifest?.requireSupportedFormat()

                    restoreStage = RestoreStage.READING_SETTINGS
                    var restoredSettings =
                        if (foundSettings) {
                            Settings.shared.readBackupSettings(json, stagedSettings.readText(), manifest)
                        } else if (natuneSettings != null) {
                            natuneSettings
                        } else if (foundLegacySettings) {
                            readLegacySettings(stagedLegacySettings)
                        } else {
                            null
                        }

                    if (foundSettings) backupFont = readBackupFont(json, stagedSettings.readText(), manifest)
                    aliasJson?.let { restoredSettings = restoredSettings.withLegacyArtistNameAliases(it) }

                    if (selection != null) {
                        val accounts =
                            accountVault
                                ?.takeIf { selection.includes(BackupCategory.ACCOUNT) }
                                ?.let { Settings.shared.openBackupAccounts(it, selection.accountPassword.orEmpty()) }
                        restoredSettings =
                            selectRestoredSettings(
                                backup = restoredSettings,
                                accounts = accounts,
                                current = Settings.shared.exportBackupSettings(),
                                categories = selection.categories,
                            ).also(Settings.shared::validatePortableSettings)
                    }

                    val restoresDatabase = foundDb && selection.includes(BackupCategory.LIBRARY)
                    if (restoresDatabase) {
                        restoreStage = RestoreStage.VALIDATING_DATABASE
                        if (stagedWal.exists()) {
                            // Writable so SQLite before 3.22 can recover the WAL; without localized collators,
                            // nothing writes android_metadata before the trigger check.
                            SQLiteDatabase
                                .openDatabase(
                                    stagedDb.path,
                                    null,
                                    SQLiteDatabase.OPEN_READWRITE or SQLiteDatabase.NO_LOCALIZED_COLLATORS,
                                ).use(::checkBackupTriggers)
                            AndroidSQLiteDriver().open(stagedDb.path).use(::checkpointBackupDatabase)
                            requireBackupSize(stagedDb.length(), BackupArchiveLimits.DATABASE_BYTES)
                        }
                        val backupMetadata = readDatabaseMetadata(stagedDb)
                        manifest?.databaseVersion?.let {
                            check(
                                it == backupMetadata.version,
                            ) { "Backup database version does not match its manifest" }
                        }
                        check(backupMetadata.version > 0) { "Backup database version is missing or invalid" }
                        if (backupMetadata.version > currentDbVersion) {
                            throw IncompatibleBackupException(backupMetadata.version, currentDbVersion)
                        }
                        val currentIdentityHash = readRoomIdentityHash(File(currentDbPath))
                        val requiresConversion =
                            shouldConvertRestoredDatabase(
                                backupVersion = backupMetadata.version,
                                backupIdentityHash = backupMetadata.identityHash,
                                currentVersion = currentDbVersion,
                                currentIdentityHash = currentIdentityHash,
                            )
                        if (requiresConversion) {
                            restoreStage = RestoreStage.CONVERTING_DATABASE
                            convertLegacyDatabase(stagedDb, File(currentDbPath))
                        }
                        restoreStage = RestoreStage.VALIDATING_DATABASE
                        validateRestoredDatabase(stagedDb)
                        AndroidSQLiteDriver().open(stagedDb.path).use(::invalidateRestoredDataRepairs)
                    }

                    restoreStage = RestoreStage.INSTALLING_DATABASE
                    val font = backupFont?.takeIf { selection.includes(BackupCategory.SETTINGS) }
                    check(selection == null || restoresDatabase || font != null || !restoredSettings?.entries.isNullOrEmpty()) {
                        "Backup does not contain the selected data"
                    }
                    // A backup restored on the same install can keep using the font file that is already there.
                    val hasFont = font != null && !font.alwaysSelected && AppFontManager.hasImportedFont(context, font.fileName)
                    // It is a new file, so the current font still works if the restore fails or is undone.
                    val installedFont =
                        if (font == null || hasFont) {
                            null
                        } else {
                            val extension = font.fileName.substringAfterLast('.').lowercase()
                            fonts[font.entry]?.let { AppFontManager.installBackupFont(context, it, extension) }
                        }
                    if (font != null && installedFont != null) {
                        val activeFontId = QuickFontManager.CUSTOM_ID.takeIf { font.alwaysSelected }
                        restoredSettings = restoredSettings?.withAndroidFont(installedFont, font.name, activeFontId)
                    }
                    try {
                        Settings.shared.flush()
                        pendingRestore(context).stage(
                            database = stagedDb.takeIf { restoresDatabase },
                            settings = json.encodeToString(PendingRestoreRequest(restoresDatabase, restoredSettings)),
                        )
                    } catch (error: Throwable) {
                        installedFont?.let { AppFontManager.discardBackupFont(context, it) }
                        throw error
                    }
                    stagedDb.delete()
                    stagedSettings.delete()
                    stagedLegacySettings.delete()
                    restoreStage = RestoreStage.RESTARTING_APP
                    scheduleRestart()
                    withContext(Dispatchers.Main) {
                        Process.killProcess(Process.myPid())
                    }
                } finally {
                    stagedDb.delete()
                    File("${stagedDb.path}-wal").delete()
                    File("${stagedDb.path}-shm").delete()
                    stagedSettings.delete()
                    stagedLegacySettings.delete()
                    stagedFonts.deleteRecursively()
                }
            }.recoverCatching { error ->
                if (error is CancellationException || error is RestoreException || error is BackupPasswordException) throw error
                throw RestoreFailedException(restoreStage, error)
            }
        }

    private suspend fun createDatabaseSnapshot(
        source: File,
        destination: File,
    ) {
        database.createRoomDatabaseSnapshot(source, destination)
        readDatabaseVersion(destination)
    }

    private fun java.io.InputStream.copyTo(
        output: java.io.OutputStream,
        maxBytes: Long,
    ): Long {
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0L
        while (true) {
            val read = read(buffer)
            if (read < 0) break
            total += read
            check(total <= maxBytes) { "Backup entry is too large" }
            output.write(buffer, 0, read)
        }
        return total
    }

    private fun java.io.InputStream.readLimited(maxBytes: Long): ByteArray =
        java.io.ByteArrayOutputStream().use { output ->
            copyTo(output, maxBytes)
            output.toByteArray()
        }

    private fun java.io.InputStream.discard(maxBytes: Long): Long =
        copyTo(
            object : java.io.OutputStream() {
                override fun write(value: Int) = Unit
            },
            maxBytes,
        )

    private suspend fun readLegacySettings(bytes: ByteArray): PortableSettings {
        val directory = File(context.cacheDir, "inspect-backup-${UUID.randomUUID()}")
        check(directory.mkdir()) { "Could not create backup directory" }
        return try {
            readLegacySettings(File(directory, LEGACY_SETTINGS_ENTRY).apply { writeBytes(bytes) })
        } finally {
            directory.deleteRecursively()
        }
    }

    private suspend fun readLegacySettings(file: File): PortableSettings {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        return try {
            val store = PreferenceDataStoreFactory.create(scope = scope) { file }
            val values =
                store.data
                    .first()
                    .asMap()
                    .mapKeys { it.key.name }
            Settings.shared.portableSettingsFromLegacy(values).also(Settings.shared::validatePortableSettings)
        } finally {
            scope.cancel()
        }
    }

    internal suspend fun convertLegacyDatabase(
        legacy: File,
        current: File,
    ) {
        val legacyVersion = readDatabaseVersion(legacy)
        val converted = File(context.cacheDir, "converted-$BACKUP_DATABASE_ENTRY")
        try {
            createDatabaseSnapshot(current, converted)
            AndroidSQLiteDriver().open(converted.path).use { copyLegacyBackupTables(it, legacy.absolutePath, legacyVersion) }
            check(readDatabaseVersion(converted) == DATABASE_VERSION) { "Legacy database conversion failed" }
            converted.copyTo(legacy, overwrite = true)
        } finally {
            converted.delete()
            File("${converted.path}-wal").delete()
            File("${converted.path}-shm").delete()
        }
    }

    internal fun verifyRestoredDatabaseOpens(): List<SongItem> = verifyRestoredDatabaseOpens(context)

    private suspend fun scheduleRestart() =
        withContext(Dispatchers.Main) {
            context.startActivity(
                Intent(context, RestoreRestartActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                },
            )
        }

    private suspend fun validateRestoredDatabase(file: File) {
        val reference = File.createTempFile("restore-schema-", ".db", context.cacheDir)
        try {
            validateAndMigrateBackupDatabase(file.path, reference.path, AndroidSQLiteDriver()) { path ->
                Room.databaseBuilder<MusicDatabase>(context = context, name = path)
            }
        } finally {
            reference.delete()
            File("${reference.path}-wal").delete()
            File("${reference.path}-shm").delete()
        }
    }

    private fun readDatabaseVersion(file: File): Int = readDatabaseMetadata(file).version

    private fun readDatabaseMetadata(file: File): DatabaseMetadata =
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { database ->
            checkBackupTriggers(database)
            val integrityCheck =
                database.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                    cursor.moveToFirst() && cursor.getString(0) == "ok"
                }
            check(integrityCheck) { "Backup database failed integrity check" }
            DatabaseMetadata(database.version, database.readRoomIdentityHash())
        }

    private fun checkBackupTriggers(database: SQLiteDatabase) {
        database.rawQuery("SELECT name, sql FROM sqlite_master WHERE type = 'trigger'", null).use { cursor ->
            while (cursor.moveToNext()) {
                check(isAppTrigger(cursor.getString(0), cursor.getString(1))) { "Backup database contains unexpected triggers" }
            }
        }
    }

    private fun readRoomIdentityHash(file: File): String? =
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { database ->
            database.readRoomIdentityHash()
        }

    private fun SQLiteDatabase.readRoomIdentityHash(): String? =
        runCatching {
            rawQuery("SELECT identity_hash FROM room_master_table WHERE id = 42", null).use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()

    private data class DatabaseMetadata(
        val version: Int,
        val identityHash: String?,
    )

    open class RestoreException(
        message: String,
        cause: Throwable? = null,
    ) : Exception(message, cause)

    class IncompatibleBackupException(
        val backupVersion: Int,
        val currentVersion: Int,
    ) : RestoreException("Backup database version $backupVersion is newer than supported version $currentVersion")

    class RestoreFailedException(
        val stage: RestoreStage,
        cause: Throwable,
    ) : RestoreException(cause.message ?: "Restore failed", cause)

    enum class RestoreStage {
        READING_BACKUP,
        READING_SETTINGS,
        VALIDATING_DATABASE,
        CONVERTING_DATABASE,
        STOPPING_APP,
        INSTALLING_DATABASE,
        VERIFYING_DATABASE,
        APPLYING_SETTINGS,
        RESTARTING_APP,
    }

    /** Null, for automatic backups, means everything. */
    private class BackupSelection(
        val categories: Set<BackupCategory>,
        val accountPassword: String?,
    )

    private fun BackupSelection?.includes(category: BackupCategory): Boolean = this == null || category in categories

    @Serializable
    private data class PendingRestoreRequest(
        val hasDatabase: Boolean,
        val settings: PortableSettings?,
    )

    companion object {
        private fun verifyRestoredDatabaseOpens(context: Context): List<SongItem> {
            val restored = getDatabaseBuilder(context).build()
            return try {
                runBlocking {
                    restored.dao().eventCount().first()
                    restored
                        .dao()
                        .likedSongsByCreateDateAsc()
                        .first()
                        .map { it.toSongItem() }
                }
            } finally {
                restored.close()
            }
        }

        private val json = Json { ignoreUnknownKeys = true }
        private val inspectedEntries =
            setOf(
                BACKUP_MANIFEST_ENTRY,
                BACKUP_SETTINGS_ENTRY,
                LEGACY_SETTINGS_ENTRY,
                NATUNE_SETTINGS_XML_ENTRY,
                ArtistNameAliases.BACKUP_FILENAME,
                BackupAccountVault.ENTRY_NAME,
            )

        private fun pendingRestore(context: Context) = PendingRestore(File(context.noBackupFilesDir, "pending-restore"))

        fun hasPendingRestore(context: Context): Boolean = pendingRestore(context).request.exists()

        fun applyPendingRestore(context: Context) {
            val pending = pendingRestore(context)
            if (!pending.request.exists()) return
            DiscordTokenStore.migrateLegacyCredentials(context)
            val request = json.decodeFromString<PendingRestoreRequest>(pending.request.readText())
            pending.install(
                currentDatabase = context.getDatabasePath(BACKUP_DATABASE_ENTRY),
                exportSettings = { json.encodeToString(Settings.shared.exportBackupSettings()) },
                restoreSettings = { Settings.shared.restoreBackupSettingsSnapshot(json.decodeFromString(it)) },
            ) {
                val likedSongs =
                    if (request.hasDatabase) {
                        verifyRestoredDatabaseOpens(context)
                    } else {
                        emptyList()
                    }
                if (request.hasDatabase) {
                    // Library settings left from the replaced library would describe songs it no longer has.
                    val restoredKeys =
                        request.settings
                            ?.entries
                            .orEmpty()
                            .mapTo(mutableSetOf(), PortableSetting::key)
                    Settings.shared.resetToDefaults(libraryBackupSettingKeys - restoredKeys)
                }
                if (request.settings == null) ArtistNameAliases.restore(emptyMap())
                request.settings?.let(Settings.shared::importBackupSettings)
                if (request.hasDatabase) {
                    Settings.shared.restoreDatabaseLikes(likedSongs, request.settings?.entries?.mapTo(mutableSetOf()) { it.key })
                }
                Settings.shared.flush()
            }
        }
    }
}
