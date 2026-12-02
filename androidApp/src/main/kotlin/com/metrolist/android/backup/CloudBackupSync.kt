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
import androidx.work.NetworkType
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
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

/**
 * Natune's cloud storage sync: a backup without sign-ins, uploaded to a folder picked with the system folder picker.
 * The folder can belong to any storage app, such as Google Drive, Dropbox or Nextcloud, or be on the device.
 */
object CloudBackupSync {
    private const val WORK_NAME = "google_drive_sync_backup"
    private const val BACKUP_MIME_TYPE = "application/octet-stream"
    private val fileTimestamp: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss")

    enum class Outcome { SUCCEEDED, WILL_RETRY, FAILED }

    fun setEnabled(
        context: Context,
        enabled: Boolean,
    ) {
        Settings.shared.googleDriveSyncEnabled = enabled
        replace(context)
    }

    fun setFrequency(
        context: Context,
        frequency: ScheduledBackupFrequency,
    ) {
        Settings.shared.googleDriveSyncFrequency = frequency.name
        replace(context)
    }

    fun setCustomDate(
        context: Context,
        epochDay: Long,
    ) {
        require(epochDay >= LocalDate.now().toEpochDay()) { "Sync date cannot be in the past" }
        Settings.shared.googleDriveSyncCustomDateEpochDay = epochDay
        setFrequency(context, ScheduledBackupFrequency.CUSTOM)
    }

    suspend fun setFolder(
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
        Settings.shared.googleDriveSyncRemoteFolderUri = uri.toString()
        Settings.shared.googleDriveSyncRemoteFolderName = name
        replace(context)
    }

    /** Forgets the folder and turns sync off, as it cannot run without one. */
    fun clearFolder(context: Context) {
        val settings = Settings.shared
        settings.googleDriveSyncRemoteFolderUri.takeIf(String::isNotBlank)?.let { uri ->
            runCatching {
                context.contentResolver.releasePersistableUriPermission(
                    Uri.parse(uri),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
        }
        settings.googleDriveSyncRemoteFolderUri = ""
        settings.googleDriveSyncRemoteFolderName = ""
        settings.googleDriveSyncEnabled = false
        replace(context)
    }

    /** The running sync is still the current work, so the next one is added after it instead of replacing it. */
    fun appendNext(context: Context) {
        if (ScheduledBackupFrequency.fromSetting(Settings.shared.googleDriveSyncFrequency) == ScheduledBackupFrequency.CUSTOM) return
        val delay = nextRunDelay() ?: return
        enqueue(context, ExistingWorkPolicy.APPEND_OR_REPLACE, delay)
    }

    private fun replace(context: Context) {
        val delay = nextRunDelay()
        if (delay == null) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        } else {
            enqueue(context, ExistingWorkPolicy.REPLACE, delay)
        }
    }

    private fun nextRunDelay(): Long? {
        val settings = Settings.shared
        if (!settings.googleDriveSyncEnabled || settings.googleDriveSyncRemoteFolderUri.isBlank()) return null
        return nextBackupRunAt(
            ScheduledBackupFrequency.fromSetting(settings.googleDriveSyncFrequency),
            settings.googleDriveSyncCustomDateEpochDay,
        )?.let(::backupDelayMillis)
    }

    private fun enqueue(
        context: Context,
        policy: ExistingWorkPolicy,
        delayMillis: Long,
    ) {
        val request =
            OneTimeWorkRequestBuilder<CloudBackupSyncWorker>()
                .setConstraints(
                    Constraints
                        .Builder()
                        .setRequiresBatteryNotLow(true)
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build(),
                ).setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, policy, request)
    }

    /** Uploads one backup now and records the result. */
    suspend fun upload(context: Context): Outcome {
        val outcome =
            withContext(Dispatchers.IO) {
                try {
                    uploadBackup(context)
                    Outcome.SUCCEEDED
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (error: SecurityException) {
                    Timber.w(error, "The cloud backup folder is no longer available")
                    Outcome.FAILED
                } catch (error: Exception) {
                    Timber.w(error, "Cloud backup upload failed")
                    Outcome.WILL_RETRY
                }
            }
        Settings.shared.googleDriveSyncLastSyncEpochMs = System.currentTimeMillis()
        Settings.shared.googleDriveSyncLastSyncFailed = outcome != Outcome.SUCCEEDED
        return outcome
    }

    private suspend fun uploadBackup(context: Context) {
        val settings = Settings.shared
        val directory = Uri.parse(settings.googleDriveSyncRemoteFolderUri.ifBlank { throw SecurityException("No backup folder") })
        val appName = context.applicationInfo.loadLabel(context.packageManager)
        val name =
            if (settings.googleDriveSyncOverwriteExisting) {
                "$appName.backup"
            } else {
                "${appName}_${LocalDateTime.now().format(fileTimestamp)}.backup"
            }
        val staging = File(context.cacheDir, "cloud-backup").apply { mkdirs() }
        val archive = File(staging, "${System.currentTimeMillis()}.backup")
        try {
            // The whole backup exists before the folder is touched, so a failed backup never removes the last one.
            BackupRestoreManager(context, GlobalContext.get().get<MusicDatabase>())
                .backup(archive, setOf(BackupCategory.LIBRARY, BackupCategory.SETTINGS))
                .getOrThrow()
            // Storage apps do not reliably replace a file in place, so the old one is removed first, as Natune does.
            if (settings.googleDriveSyncOverwriteExisting) {
                context.findBackupDocument(directory, name)?.let { DocumentsContract.deleteDocument(context.contentResolver, it) }
            }
            val target = context.createBackupDocument(directory, name, BACKUP_MIME_TYPE)
            try {
                context.contentResolver.openOutputStream(target, "w")?.use { output -> archive.inputStream().use { it.copyTo(output) } }
                    ?: error("Could not open the cloud backup file")
            } catch (error: Throwable) {
                runCatching { DocumentsContract.deleteDocument(context.contentResolver, target) }
                throw error
            }
        } finally {
            archive.delete()
        }
    }
}

class CloudBackupSyncWorker(
    context: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val settings = Settings.shared
        if (!settings.googleDriveSyncEnabled || settings.googleDriveSyncRemoteFolderUri.isBlank()) return Result.success()
        return when (CloudBackupSync.upload(applicationContext)) {
            CloudBackupSync.Outcome.SUCCEEDED -> {
                CloudBackupSync.appendNext(applicationContext)
                Result.success()
            }

            CloudBackupSync.Outcome.WILL_RETRY -> {
                Result.retry()
            }

            CloudBackupSync.Outcome.FAILED -> {
                Result.failure()
            }
        }
    }
}
