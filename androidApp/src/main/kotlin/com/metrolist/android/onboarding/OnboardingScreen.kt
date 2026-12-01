package com.metrolist.android.onboarding

import android.os.Build
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.metrolist.android.BuildConfig
import com.metrolist.android.extensions.findActivity
import com.metrolist.android.locale.AppLocale
import com.metrolist.android.locale.rememberAppLanguageChoices
import com.metrolist.android.utils.isAndroidCrashReportingAvailable
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.brand_discord
import com.metrolist.shared.generated.resources.brand_google
import com.metrolist.shared.generated.resources.brand_lastfm
import com.metrolist.shared.generated.resources.continue_action
import com.metrolist.shared.generated.resources.onboarding_continue_without_migration
import com.metrolist.shared.generated.resources.onboarding_library_migrated_description
import com.metrolist.shared.generated.resources.onboarding_library_migrated_title
import com.metrolist.shared.generated.resources.onboarding_migrate_library
import com.metrolist.shared.generated.resources.onboarding_migration_complete_description
import com.metrolist.shared.generated.resources.onboarding_migration_complete_title
import com.metrolist.shared.generated.resources.onboarding_migration_description
import com.metrolist.shared.generated.resources.onboarding_migration_failed
import com.metrolist.shared.generated.resources.onboarding_migration_recovery_description
import com.metrolist.shared.generated.resources.onboarding_migration_title
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.components.ContainedLoadingIndicator
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.icons.MetrolistIconsBrand
import com.metrolist.shared.ui.natune.onboarding.NatuneOnboarding
import com.metrolist.shared.ui.natune.onboarding.NatuneOnboardingStepPage
import com.metrolist.shared.ui.onboarding.OnboardingPage
import com.metrolist.shared.ui.settings.SettingsHostChoice
import com.metrolist.shared.ui.settings.SettingsPageId
import com.metrolist.shared.ui.settings.SettingsPlatform
import com.metrolist.shared.ui.settings.SharedSettingsHost
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun OnboardingScreen(
    migration: LegacyInstallMigration,
    onComplete: (sendCrashReports: Boolean, destination: OnboardingDestination) -> Unit,
    hasLegacyInstallationOverride: Boolean? = null,
) {
    val languages = rememberAppLanguageChoices()
    val context = LocalContext.current
    val hasLegacyInstallation =
        rememberSaveable {
            hasLegacyInstallationOverride ?: migration.hasLegacyInstallation()
        }
    var libraryStartedFresh by rememberSaveable { mutableStateOf(false) }
    val pages =
        remember(hasLegacyInstallation, libraryStartedFresh) {
            buildList {
                add(OnboardingPage.WELCOME)
                if (hasLegacyInstallation && !libraryStartedFresh) {
                    add(OnboardingPage.MIGRATION)
                    add(OnboardingPage.MIGRATION_COMPLETE)
                }
                if (isCrashReportingAvailable()) add(OnboardingPage.CRASH_REPORTS)
                add(OnboardingPage.PERMISSIONS)
                add(OnboardingPage.LANGUAGE_LYRICS)
                add(OnboardingPage.PLAYBACK)
                add(OnboardingPage.LOGIN)
                add(OnboardingPage.COMMUNITY)
            }
        }
    var currentPageName by rememberSaveable { mutableStateOf(OnboardingPage.WELCOME.name) }
    var sendCrashReports by rememberSaveable { mutableStateOf(false) }
    // Opened after the last page, so logging in or restoring does not skip it.
    var destination by rememberSaveable { mutableStateOf(OnboardingDestination.HOME) }
    var startingFresh by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val working by migration.operationInProgress.collectAsState()
    val migrationResult by migration.operationResult.collectAsState()
    val pageIndex = pages.indexOfFirst { it.name == currentPageName }.coerceAtLeast(0)
    val currentPage = pages[pageIndex]

    fun showPage(page: OnboardingPage) {
        error = null
        currentPageName = page.name
    }

    val migrationFailed = stringResource(Res.string.onboarding_migration_failed)
    LaunchedEffect(currentPage, migrationResult, working) {
        val result = migrationResult ?: return@LaunchedEffect
        if (currentPage != OnboardingPage.MIGRATION || working) return@LaunchedEffect
        migration.clearResult()
        result
            .onSuccess {
                if (startingFresh) {
                    libraryStartedFresh = true
                    showPage(if (isCrashReportingAvailable()) OnboardingPage.CRASH_REPORTS else OnboardingPage.PERMISSIONS)
                } else {
                    showPage(OnboardingPage.MIGRATION_COMPLETE)
                }
            }.onFailure { error = migrationFailed }
    }

    val accounts = savedAccounts()
    val permissions =
        rememberOnboardingPermissions { permission, granted ->
            if (permission == NOTIFICATIONS_PERMISSION) Settings.shared.updateNotifications = granted
        }
    NatuneOnboarding(
        pages = pages,
        pageIndex = pageIndex,
        onPageSelected = { showPage(pages[it]) },
        onFinish = { onComplete(sendCrashReports, destination) },
        onCrashReportsSelected = { sendCrashReports = it },
        onLoginSelected = { login -> destination = if (login) OnboardingDestination.LOGIN else OnboardingDestination.HOME },
        onRestoreBackup = {
            destination = OnboardingDestination.BACKUP_RESTORE
            showPage(OnboardingPage.COMMUNITY)
        },
        versionName = BuildConfig.VERSION_NAME,
        permissions = permissions,
        preferencesHost =
            SharedSettingsHost(
                platform = SettingsPlatform.ANDROID,
                onClose = {},
                availablePages = setOf(SettingsPageId.LYRICS_AI_TRANSLATION, SettingsPageId.LYRICS_ROMANIZATION),
                hostChoices = mapOf(SettingsHostChoice.APP_LANGUAGE to languages),
                onHostChoiceSelected = { _, selected ->
                    Settings.shared.appLanguage = selected
                    AppLocale.applySelection(context, selected)
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) context.findActivity()?.recreate()
                },
            ),
        working = working,
    ) { page, progress, modifier ->
        if (page == OnboardingPage.MIGRATION) {
            val failed = error != null
            NatuneOnboardingStepPage(
                icon = MetrolistIcons.Outlined.LibraryMusic,
                title = stringResource(Res.string.onboarding_migration_title),
                subtitle =
                    stringResource(
                        if (failed) {
                            Res.string.onboarding_migration_recovery_description
                        } else {
                            Res.string.onboarding_migration_description
                        },
                    ),
                progress = progress,
                primaryLabel = stringResource(Res.string.onboarding_migrate_library),
                onPrimary = {
                    if (progress.canAct) {
                        startingFresh = false
                        migration.clearResult()
                        error = null
                        scope.launch { migration.migrate() }
                    }
                },
                modifier = modifier,
                secondaryLabel = if (failed) stringResource(Res.string.onboarding_continue_without_migration) else null,
                onSecondary = {
                    if (progress.canAct) {
                        startingFresh = true
                        error = null
                        migration.clearResult()
                        scope.launch { migration.startFresh() }
                    }
                },
                error = error,
            ) {
                MigratedAccountsCard(accounts, migrated = false)
                if (working) ContainedLoadingIndicator(Modifier.padding(top = 28.dp).size(48.dp))
            }
        } else {
            val libraryOnly = accounts.isEmpty()
            NatuneOnboardingStepPage(
                icon = MetrolistIcons.Filled.Check,
                title =
                    stringResource(
                        if (libraryOnly) {
                            Res.string.onboarding_library_migrated_title
                        } else {
                            Res.string.onboarding_migration_complete_title
                        },
                    ),
                subtitle =
                    stringResource(
                        if (libraryOnly) {
                            Res.string.onboarding_library_migrated_description
                        } else {
                            Res.string.onboarding_migration_complete_description
                        },
                    ),
                progress = progress,
                primaryLabel = stringResource(Res.string.continue_action),
                onPrimary = progress.onNext,
                modifier = modifier,
            ) {
                MigratedAccountsCard(accounts, migrated = true)
            }
        }
    }
}

@Composable
private fun savedAccounts(): List<OnboardingAccount> {
    val google = stringResource(Res.string.brand_google)
    val lastFm = stringResource(Res.string.brand_lastfm)
    val discord = stringResource(Res.string.brand_discord)
    return buildList {
        if (
            Settings.shared.accountName.isNotBlank() ||
            Settings.shared.accountEmail.isNotBlank() ||
            Settings.shared.accountThumbnail.isNotBlank()
        ) {
            add(
                OnboardingAccount(
                    service = google,
                    displayName = Settings.shared.accountName.ifBlank { Settings.shared.accountEmail },
                    imageUrl = Settings.shared.accountThumbnail.ifBlank { null },
                    fallbackIcon = MetrolistIcons.Outlined.AccountCircle,
                    fetchGoogleImage = true,
                ),
            )
        }
        if (Settings.shared.lastFmUsername.isNotBlank() || Settings.shared.lastFmSession.isNotBlank()) {
            add(
                OnboardingAccount(
                    service = lastFm,
                    displayName = Settings.shared.lastFmUsername.ifBlank { lastFm },
                    imageUrl = null,
                    fallbackIcon = MetrolistIconsBrand.LastFm,
                    fetchLastFmImage = true,
                ),
            )
        }
        if (
            Settings.shared.discordName.isNotBlank() ||
            Settings.shared.discordUsername.isNotBlank() ||
            Settings.shared.discordAvatar.isNotBlank()
        ) {
            add(
                OnboardingAccount(
                    service = discord,
                    displayName = Settings.shared.discordName.ifBlank { Settings.shared.discordUsername },
                    imageUrl = Settings.shared.discordAvatar.ifBlank { null },
                    fallbackIcon = MetrolistIconsBrand.Discord,
                ),
            )
        }
    }
}
