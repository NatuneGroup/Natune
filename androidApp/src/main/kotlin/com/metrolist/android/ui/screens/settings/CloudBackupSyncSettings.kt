/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 * Portions © vossgraves — github.com/vossgraves
 */

package com.metrolist.android.ui.screens.settings

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.metrolist.android.backup.CloudBackupSync
import com.metrolist.android.backup.ScheduledBackupFrequency
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.cancel
import com.metrolist.shared.generated.resources.google_drive_sync
import com.metrolist.shared.generated.resources.google_drive_sync_clear_folder
import com.metrolist.shared.generated.resources.google_drive_sync_clear_folder_description
import com.metrolist.shared.generated.resources.google_drive_sync_cloud_app_disclaimer
import com.metrolist.shared.generated.resources.google_drive_sync_enabled
import com.metrolist.shared.generated.resources.google_drive_sync_enabled_description_off
import com.metrolist.shared.generated.resources.google_drive_sync_enabled_description_on
import com.metrolist.shared.generated.resources.google_drive_sync_failed_permanent
import com.metrolist.shared.generated.resources.google_drive_sync_failed_transient
import com.metrolist.shared.generated.resources.google_drive_sync_folder_with_provider
import com.metrolist.shared.generated.resources.google_drive_sync_last_sync_failed
import com.metrolist.shared.generated.resources.google_drive_sync_last_synced
import com.metrolist.shared.generated.resources.google_drive_sync_local_folder_message
import com.metrolist.shared.generated.resources.google_drive_sync_local_folder_title
import com.metrolist.shared.generated.resources.google_drive_sync_local_folder_try_again
import com.metrolist.shared.generated.resources.google_drive_sync_local_folder_use_anyway
import com.metrolist.shared.generated.resources.google_drive_sync_never_synced
import com.metrolist.shared.generated.resources.google_drive_sync_overwrite
import com.metrolist.shared.generated.resources.google_drive_sync_overwrite_description
import com.metrolist.shared.generated.resources.google_drive_sync_pick_folder_help_message
import com.metrolist.shared.generated.resources.google_drive_sync_pick_folder_help_open
import com.metrolist.shared.generated.resources.google_drive_sync_pick_folder_help_title
import com.metrolist.shared.generated.resources.google_drive_sync_provider_drive
import com.metrolist.shared.generated.resources.google_drive_sync_provider_dropbox
import com.metrolist.shared.generated.resources.google_drive_sync_provider_local_not_cloud
import com.metrolist.shared.generated.resources.google_drive_sync_provider_nextcloud
import com.metrolist.shared.generated.resources.google_drive_sync_provider_onedrive
import com.metrolist.shared.generated.resources.google_drive_sync_provider_unknown
import com.metrolist.shared.generated.resources.google_drive_sync_remote_folder
import com.metrolist.shared.generated.resources.google_drive_sync_remote_folder_default_name
import com.metrolist.shared.generated.resources.google_drive_sync_remote_folder_description
import com.metrolist.shared.generated.resources.google_drive_sync_remote_folder_not_set
import com.metrolist.shared.generated.resources.google_drive_sync_run_now
import com.metrolist.shared.generated.resources.google_drive_sync_running
import com.metrolist.shared.generated.resources.google_drive_sync_succeeded
import com.metrolist.shared.generated.resources.google_drive_sync_update_failed
import com.metrolist.shared.generated.resources.scheduled_backup_custom
import com.metrolist.shared.generated.resources.scheduled_backup_custom_date
import com.metrolist.shared.generated.resources.scheduled_backup_daily
import com.metrolist.shared.generated.resources.scheduled_backup_frequency
import com.metrolist.shared.generated.resources.scheduled_backup_monthly
import com.metrolist.shared.generated.resources.scheduled_backup_weekly
import com.metrolist.shared.settings.Settings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import timber.log.Timber
import java.text.DateFormat
import java.util.Date

// The storage apps Natune names in the folder row.
private val providerLabels: Map<String, StringResource> =
    mapOf(
        "com.google.android.apps.docs.storage" to Res.string.google_drive_sync_provider_drive,
        "com.google.android.apps.docs.storage.legacy" to Res.string.google_drive_sync_provider_drive,
        "com.dropbox.android.providers.DocumentsProvider" to Res.string.google_drive_sync_provider_dropbox,
        "org.nextcloud.documents" to Res.string.google_drive_sync_provider_nextcloud,
        "org.nextcloud.android.files.documentsStorageAccess" to Res.string.google_drive_sync_provider_nextcloud,
        "com.microsoft.skydrive.content.SkyDriveProvider" to Res.string.google_drive_sync_provider_onedrive,
        "com.onedrive.android.content.OneDriveDocumentsProvider" to Res.string.google_drive_sync_provider_onedrive,
    )

private const val LOCAL_STORAGE_AUTHORITY = "com.android.externalstorage.documents"

/** Natune's cloud storage sync section. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
@Suppress("FunctionName")
fun CloudBackupSyncSettings() {
    val context = LocalContext.current.applicationContext
    val settings = Settings.shared
    val scope = rememberCoroutineScope()
    var showPickerHelp by remember { mutableStateOf(false) }
    var pendingLocalFolder by remember { mutableStateOf<Uri?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var syncing by remember { mutableStateOf(false) }
    val updateFailed = stringResource(Res.string.google_drive_sync_update_failed)
    val defaultFolderName = stringResource(Res.string.google_drive_sync_remote_folder_default_name)

    fun saveFolder(uri: Uri) {
        scope.launch {
            try {
                CloudBackupSync.setFolder(context, uri)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                Timber.w(error, "Could not use the cloud backup folder")
                Toast.makeText(context, updateFailed, Toast.LENGTH_SHORT).show()
            }
        }
    }
    val folderLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            when {
                uri == null -> Unit

                // A folder on the device is allowed, but backups would not reach the cloud, so ask first.
                uri.authority == LOCAL_STORAGE_AUTHORITY -> pendingLocalFolder = uri

                else -> saveFolder(uri)
            }
        }

    val folderUri = settings.googleDriveSyncRemoteFolderUri
    val hasFolder = folderUri.isNotBlank()
    val folderName = settings.googleDriveSyncRemoteFolderName.ifBlank { defaultFolderName }
    val authority = folderUri.takeIf { hasFolder }?.let { runCatching { Uri.parse(it).authority }.getOrNull() }
    val provider =
        when {
            authority == null -> null
            authority == LOCAL_STORAGE_AUTHORITY -> stringResource(Res.string.google_drive_sync_provider_local_not_cloud)
            else -> stringResource(providerLabels[authority] ?: Res.string.google_drive_sync_provider_unknown)
        }
    val frequency = ScheduledBackupFrequency.fromSetting(settings.googleDriveSyncFrequency)
    val customDate = settings.googleDriveSyncCustomDateEpochDay.takeIf { it > 0L }
    val lastSync = settings.googleDriveSyncLastSyncEpochMs.takeIf { it > 0L }

    SettingsSubScreenGroup(
        title = stringResource(Res.string.google_drive_sync),
        description = stringResource(Res.string.google_drive_sync_cloud_app_disclaimer),
        items =
            listOfNotNull(
                SettingsSubScreenItem(
                    title = stringResource(Res.string.google_drive_sync_remote_folder),
                    description =
                        when {
                            !hasFolder -> stringResource(Res.string.google_drive_sync_remote_folder_not_set)
                            provider != null -> stringResource(Res.string.google_drive_sync_folder_with_provider, folderName, provider)
                            else -> folderName
                        },
                    onClick = { showPickerHelp = true },
                ),
                SettingsSubScreenItem(
                    title = stringResource(Res.string.google_drive_sync_clear_folder),
                    description = stringResource(Res.string.google_drive_sync_clear_folder_description),
                    onClick = { CloudBackupSync.clearFolder(context) },
                ).takeIf { hasFolder },
                SettingsSubScreenItem(
                    title = stringResource(Res.string.google_drive_sync_enabled),
                    description =
                        stringResource(
                            if (settings.googleDriveSyncEnabled) {
                                Res.string.google_drive_sync_enabled_description_on
                            } else {
                                Res.string.google_drive_sync_enabled_description_off
                            },
                        ),
                    checked = settings.googleDriveSyncEnabled,
                    enabled = hasFolder,
                    onClick = { CloudBackupSync.setEnabled(context, !settings.googleDriveSyncEnabled) },
                ),
                listChooserSettingsItem(
                    title = stringResource(Res.string.scheduled_backup_frequency),
                    description =
                        if (frequency == ScheduledBackupFrequency.CUSTOM && customDate != null) {
                            stringResource(Res.string.scheduled_backup_custom_date, formatDate(customDate))
                        } else {
                            stringResource(Res.string.google_drive_sync_remote_folder_description)
                        },
                    options = ScheduledBackupFrequency.entries,
                    selectedOption = if (showDatePicker) ScheduledBackupFrequency.CUSTOM else frequency,
                    optionToString = { option ->
                        stringResource(
                            when (option) {
                                ScheduledBackupFrequency.DAILY -> Res.string.scheduled_backup_daily
                                ScheduledBackupFrequency.WEEKLY -> Res.string.scheduled_backup_weekly
                                ScheduledBackupFrequency.MONTHLY -> Res.string.scheduled_backup_monthly
                                ScheduledBackupFrequency.CUSTOM -> Res.string.scheduled_backup_custom
                            },
                        )
                    },
                    enabled = hasFolder,
                ) { option ->
                    if (option == ScheduledBackupFrequency.CUSTOM) {
                        showDatePicker = true
                    } else {
                        CloudBackupSync.setFrequency(context, option)
                    }
                },
                SettingsSubScreenItem(
                    title = stringResource(Res.string.google_drive_sync_overwrite),
                    description = stringResource(Res.string.google_drive_sync_overwrite_description),
                    checked = settings.googleDriveSyncOverwriteExisting,
                    enabled = hasFolder,
                    onClick = { settings.googleDriveSyncOverwriteExisting = !settings.googleDriveSyncOverwriteExisting },
                ),
                SettingsSubScreenItem(
                    title = stringResource(Res.string.google_drive_sync_run_now),
                    description =
                        when {
                            syncing -> {
                                stringResource(Res.string.google_drive_sync_running)
                            }

                            settings.googleDriveSyncLastSyncFailed -> {
                                stringResource(Res.string.google_drive_sync_last_sync_failed)
                            }

                            lastSync != null -> {
                                val label = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(lastSync))
                                stringResource(Res.string.google_drive_sync_last_synced, label)
                            }

                            else -> {
                                stringResource(Res.string.google_drive_sync_never_synced)
                            }
                        },
                    enabled = hasFolder && !syncing,
                    onClick = {
                        scope.launch {
                            syncing = true
                            val message =
                                when (CloudBackupSync.upload(context)) {
                                    CloudBackupSync.Outcome.SUCCEEDED -> Res.string.google_drive_sync_succeeded
                                    CloudBackupSync.Outcome.WILL_RETRY -> Res.string.google_drive_sync_failed_transient
                                    CloudBackupSync.Outcome.FAILED -> Res.string.google_drive_sync_failed_permanent
                                }
                            syncing = false
                            Toast.makeText(context, getString(message), Toast.LENGTH_SHORT).show()
                        }
                    },
                ),
            ),
    )

    if (showPickerHelp) {
        AlertDialog(
            onDismissRequest = { showPickerHelp = false },
            title = { Text(stringResource(Res.string.google_drive_sync_pick_folder_help_title)) },
            text = { Text(stringResource(Res.string.google_drive_sync_pick_folder_help_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPickerHelp = false
                        runCatching { folderLauncher.launch(null) }
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(Res.string.google_drive_sync_pick_folder_help_open))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPickerHelp = false }, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(Res.string.cancel))
                }
            },
        )
    }

    pendingLocalFolder?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingLocalFolder = null },
            title = { Text(stringResource(Res.string.google_drive_sync_local_folder_title)) },
            text = { Text(stringResource(Res.string.google_drive_sync_local_folder_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingLocalFolder = null
                        saveFolder(uri)
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(Res.string.google_drive_sync_local_folder_use_anyway))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingLocalFolder = null
                        runCatching { folderLauncher.launch(null) }
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(Res.string.google_drive_sync_local_folder_try_again))
                }
            },
        )
    }

    if (showDatePicker) {
        ScheduledBackupDatePicker(
            selectedEpochDay = customDate,
            onDateSelected = { epochDay ->
                showDatePicker = false
                runCatching { CloudBackupSync.setCustomDate(context, epochDay) }
                    .onFailure { Toast.makeText(context, updateFailed, Toast.LENGTH_SHORT).show() }
            },
            onDismiss = { showDatePicker = false },
        )
    }
}
