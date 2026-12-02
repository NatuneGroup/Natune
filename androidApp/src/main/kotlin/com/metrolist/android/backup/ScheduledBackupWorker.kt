/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 * Portions © vossgraves — github.com/vossgraves
 */

package com.metrolist.android.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.metrolist.shared.backup.BackupCategory
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.settings.Settings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.context.GlobalContext
import timber.log.Timber
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

enum class ScheduledBackupFrequency {
    DAILY,
    WEEKLY,
    MONTHLY,
    CUSTOM,
    ;

    companion object {
        fun fromSetting(value: String): ScheduledBackupFrequency = entries.firstOrNull { it.name == value } ?: WEEKLY
    }
}

/** Saves backups to a folder the user chose. Each run schedules the next one, except on a custom date. */
object ScheduledBackupScheduler {
    private const val WORK_NAME = "scheduled_auto_backup"

    fun setEnabled(
        context: Context,
        enabled: Boolean,
    ) {
        Settings.shared.scheduledBackupEnabled = enabled
        replace(context)
    }

    fun setFrequency(
        context: Context,
        frequency: ScheduledBackupFrequency,
    ) {
        Settings.shared.scheduledBackupFrequency = frequency.name
        replace(context)
    }

    fun setCustomDate(
        context: Context,
        epochDay: Long,
    ) {
        require(epochDay >= LocalDate.now().toEpochDay()) { "Backup date cannot be in the past" }
        Settings.shared.scheduledBackupCustomDateEpochDay = epochDay
        setFrequency(context, ScheduledBackupFrequency.CUSTOM)
    }

    suspend fun setDirectory(
        context: Context,
        uri: Uri,
    ) {
        val name =
            withContext(Dispatchers.IO) {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
                backupFolderName(context, uri)
            }
        Settings.shared.scheduledBackupDirectoryUri = uri.toString()
        Settings.shared.scheduledBackupDirectoryName = name
        replace(context)
    }

    /** The running backup is still the current work, so the next one is added after it instead of replacing it. */
    fun appendNext(context: Context) {
        if (ScheduledBackupFrequency.fromSetting(Settings.shared.scheduledBackupFrequency) == ScheduledBackupFrequency.CUSTOM) return
        val runAt = nextRunAt() ?: return
        enqueue(context, ExistingWorkPolicy.APPEND_OR_REPLACE, runAt)
    }

    private fun replace(context: Context) {
        val runAt = nextRunAt()
        if (runAt == null) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        } else {
            enqueue(context, ExistingWorkPolicy.REPLACE, runAt)
        }
    }

    private fun enqueue(
        context: Context,
        policy: ExistingWorkPolicy,
        runAt: ZonedDateTime,
    ) {
        val request =
            OneTimeWorkRequestBuilder<ScheduledBackupWorker>()
                .setConstraints(
                    Constraints
                        .Builder()
                        .setRequiresBatteryNotLow(true)
                        .setRequiresStorageNotLow(true)
                        .build(),
                ).setInitialDelay(
                    backupDelayMillis(runAt),
                    TimeUnit.MILLISECONDS,
                ).build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, policy, request)
    }

    private fun nextRunAt(): ZonedDateTime? {
        val settings = Settings.shared
        if (!settings.scheduledBackupEnabled || settings.scheduledBackupDirectoryUri.isBlank()) return null
        return nextBackupRunAt(
            ScheduledBackupFrequency.fromSetting(settings.scheduledBackupFrequency),
            settings.scheduledBackupCustomDateEpochDay,
        )
    }
}

class ScheduledBackupWorker(
    context: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val settings = Settings.shared
        if (!settings.scheduledBackupEnabled || settings.scheduledBackupDirectoryUri.isBlank()) return Result.success()
        return try {
            withContext(Dispatchers.IO) {
                saveBackup(Uri.parse(settings.scheduledBackupDirectoryUri), settings.scheduledBackupOverwriteExisting)
            }
            ScheduledBackupScheduler.appendNext(applicationContext)
            Result.success()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: SecurityException) {
            Timber.w(error, "The scheduled backup folder is no longer available")
            Result.failure()
        } catch (error: Exception) {
            Timber.w(error, "Scheduled backup failed")
            Result.retry()
        }
    }

    private suspend fun saveBackup(
        directory: Uri,
        overwrite: Boolean,
    ) {
        val appName = applicationContext.applicationInfo.loadLabel(applicationContext.packageManager)
        val existing = if (overwrite) applicationContext.findBackupDocument(directory, "$appName.zip") else null
        val destination =
            existing ?: applicationContext.createBackupDocument(
                directory,
                if (overwrite) "$appName.zip" else "${appName}_${LocalDateTime.now().format(FILE_TIMESTAMP)}.zip",
            )
        try {
            BackupRestoreManager(applicationContext, GlobalContext.get().get<MusicDatabase>())
                .backup(destination, setOf(BackupCategory.LIBRARY, BackupCategory.SETTINGS), accountPassword = null)
                .getOrThrow()
        } catch (error: Throwable) {
            // Also when cancelled, or every retry would leave an unfinished backup behind.
            if (existing == null) runCatching { DocumentsContract.deleteDocument(applicationContext.contentResolver, destination) }
            throw error
        }
    }

    private companion object {
        val FILE_TIMESTAMP: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss")
    }
}

/** The name of a folder picked with the system folder picker. */
internal fun backupFolderName(
    context: Context,
    uri: Uri,
): String {
    val documentId = DocumentsContract.getTreeDocumentId(uri)
    return context.contentResolver
        .query(
            DocumentsContract.buildDocumentUriUsingTree(uri, documentId),
            arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
        ?.takeIf(String::isNotBlank)
        ?: documentId.substringAfterLast(':').ifBlank { documentId }
}

internal fun Context.createBackupDocument(
    directory: Uri,
    name: String,
    mimeType: String = "application/zip",
): Uri =
    DocumentsContract.createDocument(
        contentResolver,
        DocumentsContract.buildDocumentUriUsingTree(directory, DocumentsContract.getTreeDocumentId(directory)),
        mimeType,
        name,
    ) ?: error("Could not create the backup file")

internal fun Context.findBackupDocument(
    directory: Uri,
    name: String,
): Uri? =
    contentResolver
        .query(
            DocumentsContract.buildChildDocumentsUriUsingTree(directory, DocumentsContract.getTreeDocumentId(directory)),
            arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                if (cursor.getString(1) == name) {
                    return@use DocumentsContract.buildDocumentUriUsingTree(directory, cursor.getString(0))
                }
            }
            null
        }

/** The next run for [frequency], at 2:00. Null when a custom date has passed. */
internal fun nextBackupRunAt(
    frequency: ScheduledBackupFrequency,
    customEpochDay: Long,
): ZonedDateTime? {
    val now = ZonedDateTime.now()
    val today = now.toLocalDate()
    val date =
        when (frequency) {
            ScheduledBackupFrequency.DAILY -> today.plusDays(1)
            ScheduledBackupFrequency.WEEKLY -> today.plusWeeks(1)
            ScheduledBackupFrequency.MONTHLY -> today.plusMonths(1)
            ScheduledBackupFrequency.CUSTOM -> LocalDate.ofEpochDay(customEpochDay).takeUnless { it.isBefore(today) } ?: return null
        }
    return date.atTime(BACKUP_HOUR, 0).atZone(now.zone)
}

private const val BACKUP_HOUR = 2

/** Waits until [runAt], with at least a second's delay, so a backup never starts while it is being scheduled. */
internal fun backupDelayMillis(runAt: ZonedDateTime): Long = Duration.between(ZonedDateTime.now(), runAt).toMillis().coerceAtLeast(1_000L)
