/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 * Portions © vossgraves — github.com/vossgraves
 */

package com.metrolist.android.ui.screens.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.metrolist.android.backup.ScheduledBackupFrequency
import com.metrolist.android.backup.ScheduledBackupScheduler
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.cancel
import com.metrolist.shared.generated.resources.ok
import com.metrolist.shared.generated.resources.scheduled_backup
import com.metrolist.shared.generated.resources.scheduled_backup_custom
import com.metrolist.shared.generated.resources.scheduled_backup_custom_date
import com.metrolist.shared.generated.resources.scheduled_backup_custom_title
import com.metrolist.shared.generated.resources.scheduled_backup_daily
import com.metrolist.shared.generated.resources.scheduled_backup_directory
import com.metrolist.shared.generated.resources.scheduled_backup_directory_description
import com.metrolist.shared.generated.resources.scheduled_backup_directory_saved
import com.metrolist.shared.generated.resources.scheduled_backup_disabled_description
import com.metrolist.shared.generated.resources.scheduled_backup_enabled
import com.metrolist.shared.generated.resources.scheduled_backup_enabled_description
import com.metrolist.shared.generated.resources.scheduled_backup_frequency
import com.metrolist.shared.generated.resources.scheduled_backup_frequency_description
import com.metrolist.shared.generated.resources.scheduled_backup_monthly
import com.metrolist.shared.generated.resources.scheduled_backup_overwrite
import com.metrolist.shared.generated.resources.scheduled_backup_overwrite_description
import com.metrolist.shared.generated.resources.scheduled_backup_update_failed
import com.metrolist.shared.generated.resources.scheduled_backup_weekly
import com.metrolist.shared.settings.Settings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import timber.log.Timber
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Natune's scheduled backups, saved to a folder the user chooses. */
@Composable
@Suppress("FunctionName")
fun ScheduledBackupSettings() {
    val context = LocalContext.current.applicationContext
    val settings = Settings.shared
    val scope = rememberCoroutineScope()
    val directorySaved = stringResource(Res.string.scheduled_backup_directory_saved)
    val updateFailed = stringResource(Res.string.scheduled_backup_update_failed)
    var showDatePicker by remember { mutableStateOf(false) }
    val directoryLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null) {
                scope.launch {
                    val message =
                        try {
                            ScheduledBackupScheduler.setDirectory(context, uri)
                            directorySaved
                        } catch (cancellation: CancellationException) {
                            throw cancellation
                        } catch (error: Exception) {
                            Timber.w(error, "Could not use the scheduled backup folder")
                            updateFailed
                        }
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    val storedFrequency = ScheduledBackupFrequency.fromSetting(settings.scheduledBackupFrequency)
    val customDate = settings.scheduledBackupCustomDateEpochDay.takeIf { it > 0L }
    val hasDirectory = settings.scheduledBackupDirectoryUri.isNotBlank()

    SettingsSubScreenGroup(
        title = stringResource(Res.string.scheduled_backup),
        items =
            listOf(
                SettingsSubScreenItem(
                    title = stringResource(Res.string.scheduled_backup_enabled),
                    description =
                        stringResource(
                            if (settings.scheduledBackupEnabled) {
                                Res.string.scheduled_backup_enabled_description
                            } else {
                                Res.string.scheduled_backup_disabled_description
                            },
                        ),
                    checked = settings.scheduledBackupEnabled,
                    onClick = { ScheduledBackupScheduler.setEnabled(context, !settings.scheduledBackupEnabled) },
                ),
                listChooserSettingsItem(
                    title = stringResource(Res.string.scheduled_backup_frequency),
                    description =
                        if (storedFrequency == ScheduledBackupFrequency.CUSTOM && customDate != null) {
                            stringResource(Res.string.scheduled_backup_custom_date, formatDate(customDate))
                        } else {
                            stringResource(Res.string.scheduled_backup_frequency_description)
                        },
                    options = ScheduledBackupFrequency.entries,
                    selectedOption = if (showDatePicker) ScheduledBackupFrequency.CUSTOM else storedFrequency,
                    optionToString = { frequency ->
                        stringResource(
                            when (frequency) {
                                ScheduledBackupFrequency.DAILY -> Res.string.scheduled_backup_daily
                                ScheduledBackupFrequency.WEEKLY -> Res.string.scheduled_backup_weekly
                                ScheduledBackupFrequency.MONTHLY -> Res.string.scheduled_backup_monthly
                                ScheduledBackupFrequency.CUSTOM -> Res.string.scheduled_backup_custom
                            },
                        )
                    },
                ) { frequency ->
                    if (frequency == ScheduledBackupFrequency.CUSTOM) {
                        showDatePicker = true
                    } else {
                        ScheduledBackupScheduler.setFrequency(context, frequency)
                    }
                },
                SettingsSubScreenItem(
                    title = stringResource(Res.string.scheduled_backup_directory),
                    description =
                        settings.scheduledBackupDirectoryName.ifBlank {
                            stringResource(Res.string.scheduled_backup_directory_description)
                        },
                    onClick = { runCatching { directoryLauncher.launch(null) } },
                ),
                SettingsSubScreenItem(
                    title = stringResource(Res.string.scheduled_backup_overwrite),
                    description = stringResource(Res.string.scheduled_backup_overwrite_description),
                    checked = settings.scheduledBackupOverwriteExisting,
                    enabled = hasDirectory,
                    onClick = { settings.scheduledBackupOverwriteExisting = !settings.scheduledBackupOverwriteExisting },
                ),
            ),
    )

    if (showDatePicker) {
        ScheduledBackupDatePicker(
            selectedEpochDay = customDate,
            onDateSelected = { epochDay ->
                showDatePicker = false
                runCatching { ScheduledBackupScheduler.setCustomDate(context, epochDay) }
                    .onFailure { Toast.makeText(context, updateFailed, Toast.LENGTH_SHORT).show() }
            },
            onDismiss = { showDatePicker = false },
        )
    }
}

internal fun formatDate(epochDay: Long): String =
    LocalDate
        .ofEpochDay(epochDay)
        .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault()))

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
@Suppress("FunctionName")
internal fun ScheduledBackupDatePicker(
    selectedEpochDay: Long?,
    onDateSelected: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val today = remember { LocalDate.now().toEpochDay() }
    // Material date pickers use UTC midnight.
    val state =
        rememberDatePickerState(
            initialSelectedDateMillis =
                LocalDate
                    .ofEpochDay(selectedEpochDay?.coerceAtLeast(today) ?: (today + 1))
                    .atStartOfDay(ZoneOffset.UTC)
                    .toInstant()
                    .toEpochMilli(),
            selectableDates =
                remember(today) {
                    object : SelectableDates {
                        override fun isSelectableDate(utcTimeMillis: Long): Boolean = epochDay(utcTimeMillis) >= today
                    }
                },
        )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = { state.selectedDateMillis?.let { onDateSelected(epochDay(it)) } },
                enabled = state.selectedDateMillis != null,
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(stringResource(Res.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(Res.string.cancel))
            }
        },
    ) {
        DatePicker(
            state = state,
            modifier = Modifier.verticalScroll(rememberScrollState()),
            title = { Text(stringResource(Res.string.scheduled_backup_custom_title)) },
            showModeToggle = false,
        )
    }
}

private fun epochDay(utcTimeMillis: Long): Long =
    Instant
        .ofEpochMilli(utcTimeMillis)
        .atZone(ZoneOffset.UTC)
        .toLocalDate()
        .toEpochDay()
