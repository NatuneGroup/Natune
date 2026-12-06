package com.metrolist.android.onboarding

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.music_recognition_permission_desc
import com.metrolist.shared.generated.resources.music_recognition_permission_title
import com.metrolist.shared.generated.resources.natune_onboarding_bluetooth
import com.metrolist.shared.generated.resources.natune_onboarding_download
import com.metrolist.shared.generated.resources.natune_onboarding_library_music
import com.metrolist.shared.generated.resources.natune_onboarding_mic
import com.metrolist.shared.generated.resources.natune_onboarding_music_note
import com.metrolist.shared.generated.resources.natune_onboarding_settings
import com.metrolist.shared.generated.resources.natune_onboarding_storage
import com.metrolist.shared.generated.resources.natune_onboarding_wifi_proxy
import com.metrolist.shared.generated.resources.onboarding_permission_app_installation_desc
import com.metrolist.shared.generated.resources.onboarding_permission_app_installation_title
import com.metrolist.shared.generated.resources.onboarding_permission_audio_settings_desc
import com.metrolist.shared.generated.resources.onboarding_permission_audio_settings_title
import com.metrolist.shared.generated.resources.onboarding_permission_bluetooth_connect_desc
import com.metrolist.shared.generated.resources.onboarding_permission_bluetooth_connect_title
import com.metrolist.shared.generated.resources.onboarding_permission_bluetooth_scan_desc
import com.metrolist.shared.generated.resources.onboarding_permission_bluetooth_scan_title
import com.metrolist.shared.generated.resources.onboarding_permission_network_desc
import com.metrolist.shared.generated.resources.onboarding_permission_network_title
import com.metrolist.shared.generated.resources.onboarding_permission_notifications_desc
import com.metrolist.shared.generated.resources.onboarding_permission_notifications_title
import com.metrolist.shared.generated.resources.onboarding_permission_open_failed
import com.metrolist.shared.generated.resources.onboarding_permission_playback_service_desc
import com.metrolist.shared.generated.resources.onboarding_permission_playback_service_title
import com.metrolist.shared.generated.resources.permission_storage_desc
import com.metrolist.shared.generated.resources.permission_storage_title
import com.metrolist.shared.ui.natune.onboarding.NatuneOnboardingPermission
import com.metrolist.shared.ui.natune.onboarding.NatuneOnboardingPermissionStatus
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import timber.log.Timber
import android.provider.Settings as SystemSettings

internal const val NOTIFICATIONS_PERMISSION = "android.permission.POST_NOTIFICATIONS"

/** [runtimeSince] is the first Android version that asks for [permission]; null when installing grants it. */
private enum class PermissionSpec(
    val permission: String,
    val runtimeSince: Int?,
    val title: StringResource,
    val description: StringResource,
    val icon: DrawableResource,
) {
    NOTIFICATIONS(
        NOTIFICATIONS_PERMISSION,
        Build.VERSION_CODES.TIRAMISU,
        Res.string.onboarding_permission_notifications_title,
        Res.string.onboarding_permission_notifications_desc,
        Res.drawable.natune_onboarding_music_note,
    ),
    LOCAL_AUDIO(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            "android.permission.READ_MEDIA_AUDIO"
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        },
        Build.VERSION_CODES.M,
        Res.string.permission_storage_title,
        Res.string.permission_storage_desc,
        Res.drawable.natune_onboarding_storage,
    ),
    MICROPHONE(
        Manifest.permission.RECORD_AUDIO,
        Build.VERSION_CODES.M,
        Res.string.music_recognition_permission_title,
        Res.string.music_recognition_permission_desc,
        Res.drawable.natune_onboarding_mic,
    ),
    BLUETOOTH_CONNECT(
        "android.permission.BLUETOOTH_CONNECT",
        Build.VERSION_CODES.S,
        Res.string.onboarding_permission_bluetooth_connect_title,
        Res.string.onboarding_permission_bluetooth_connect_desc,
        Res.drawable.natune_onboarding_bluetooth,
    ),
    NETWORK(
        Manifest.permission.INTERNET,
        null,
        Res.string.onboarding_permission_network_title,
        Res.string.onboarding_permission_network_desc,
        Res.drawable.natune_onboarding_wifi_proxy,
    ),
    PLAYBACK_SERVICE(
        "android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK",
        null,
        Res.string.onboarding_permission_playback_service_title,
        Res.string.onboarding_permission_playback_service_desc,
        Res.drawable.natune_onboarding_library_music,
    ),
    AUDIO_SETTINGS(
        Manifest.permission.MODIFY_AUDIO_SETTINGS,
        null,
        Res.string.onboarding_permission_audio_settings_title,
        Res.string.onboarding_permission_audio_settings_desc,
        Res.drawable.natune_onboarding_settings,
    ),
    APP_INSTALLATION(
        Manifest.permission.REQUEST_INSTALL_PACKAGES,
        null,
        Res.string.onboarding_permission_app_installation_title,
        Res.string.onboarding_permission_app_installation_desc,
        Res.drawable.natune_onboarding_download,
    ),
    BLUETOOTH_SCAN(
        "android.permission.BLUETOOTH_SCAN",
        Build.VERSION_CODES.S,
        Res.string.onboarding_permission_bluetooth_scan_title,
        Res.string.onboarding_permission_bluetooth_scan_desc,
        Res.drawable.natune_onboarding_bluetooth,
    ),
}

/** Natune's permission rows. One the installed app does not declare is left out, as it could never be granted. */
@Composable
internal fun rememberOnboardingPermissions(): List<NatuneOnboardingPermission> {
    val context = LocalContext.current
    val launchError = stringResource(Res.string.onboarding_permission_open_failed)
    var refresh by remember { mutableIntStateOf(0) }
    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }
    val settingsLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { refresh++ }
    LifecycleResumeEffect(Unit) {
        refresh++
        onPauseOrDispose {}
    }
    val declared = remember(context) { context.declaredPermissions() }
    return remember(context, declared, refresh, launchError) {
        PermissionSpec.entries.filter { it.permission in declared }.map { spec ->
            val status = spec.status(context)
            NatuneOnboardingPermission(
                id = spec.name,
                title = spec.title,
                description = spec.description,
                icon = spec.icon,
                status = status,
                onAllow =
                    when {
                        status != NatuneOnboardingPermissionStatus.NEEDS_ACTION -> {
                            null
                        }

                        else -> {
                            {
                                try {
                                    if (spec == PermissionSpec.APP_INSTALLATION) {
                                        settingsLauncher.launch(
                                            Intent(
                                                SystemSettings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                                "package:${context.packageName}".toUri(),
                                            ),
                                        )
                                    } else {
                                        permissionLauncher.launch(spec.permission)
                                    }
                                } catch (error: RuntimeException) {
                                    when (error) {
                                        is ActivityNotFoundException, is SecurityException, is IllegalStateException -> {
                                            Timber.w(error, "Could not request onboarding permission %s", spec.permission)
                                            Toast.makeText(context, launchError, Toast.LENGTH_LONG).show()
                                        }

                                        else -> {
                                            throw error
                                        }
                                    }
                                }
                            }
                        }
                    },
            )
        }
    }
}

private fun Context.declaredPermissions(): Set<String> =
    runCatching {
        packageManager
            .getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
            .requestedPermissions
            .orEmpty()
            .toSet()
    }.getOrDefault(emptySet())

private fun PermissionSpec.status(context: Context): NatuneOnboardingPermissionStatus {
    val allowed =
        when {
            this == PermissionSpec.APP_INSTALLATION -> {
                Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()
            }

            runtimeSince == null || Build.VERSION.SDK_INT < runtimeSince -> {
                return NatuneOnboardingPermissionStatus.ALLOWED_BY_INSTALL
            }

            else -> {
                ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
            }
        }
    return if (allowed) NatuneOnboardingPermissionStatus.ALLOWED else NatuneOnboardingPermissionStatus.NEEDS_ACTION
}
