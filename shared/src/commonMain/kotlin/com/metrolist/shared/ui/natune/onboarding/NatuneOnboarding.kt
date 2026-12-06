package com.metrolist.shared.ui.natune.onboarding

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.metrolist.shared.BuildConfig
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.continue_action
import com.metrolist.shared.generated.resources.no
import com.metrolist.shared.generated.resources.onboarding_crash_reports_description
import com.metrolist.shared.generated.resources.onboarding_crash_reports_title
import com.metrolist.shared.generated.resources.onboarding_language_lyrics_description
import com.metrolist.shared.generated.resources.onboarding_playback_description
import com.metrolist.shared.generated.resources.onboarding_privacy_open_failed
import com.metrolist.shared.generated.resources.onboarding_privacy_policy
import com.metrolist.shared.generated.resources.onboarding_sentry_diagnostics
import com.metrolist.shared.generated.resources.onboarding_sentry_opt_in
import com.metrolist.shared.generated.resources.onboarding_sentry_private
import com.metrolist.shared.generated.resources.settings_localization
import com.metrolist.shared.generated.resources.settings_playback
import com.metrolist.shared.generated.resources.yes
import com.metrolist.shared.ui.LocalIsTv
import com.metrolist.shared.ui.components.GroupedListItem
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.navigation.NavigationBackHandler
import com.metrolist.shared.ui.onboarding.OnboardingPage
import com.metrolist.shared.ui.onboarding.OnboardingPreferences
import com.metrolist.shared.ui.settings.SharedSettingsHost
import org.jetbrains.compose.resources.stringResource

private const val PRIVACY_POLICY_URL = "https://metrolist.cc/privacy"

/**
 * Natune's onboarding for every platform, plus the crash report and preference steps it does not have.
 * [migrationPage] draws the library migration steps, which only Android has.
 */
@Composable
fun NatuneOnboarding(
    pages: List<OnboardingPage>,
    pageIndex: Int,
    onPageSelected: (Int) -> Unit,
    onFinish: () -> Unit,
    onCrashReportsSelected: (send: Boolean) -> Unit,
    onLoginSelected: (login: Boolean) -> Unit,
    onRestoreBackup: () -> Unit,
    modifier: Modifier = Modifier,
    versionName: String = BuildConfig.APP_VERSION,
    permissions: List<NatuneOnboardingPermission> = emptyList(),
    preferencesHost: SharedSettingsHost? = null,
    working: Boolean = false,
    error: String? = null,
    migrationPage: @Composable (OnboardingPage, NatuneOnboardingProgress, Modifier) -> Unit = { _, _, _ -> },
) {
    val uriHandler = LocalUriHandler.current
    val isTv = LocalIsTv.current
    val focusRequester = remember { FocusRequester() }
    val pagerState = rememberPagerState(initialPage = pageIndex) { pages.size }
    LaunchedEffect(pageIndex, pages.size) {
        if (pagerState.currentPage != pageIndex || pagerState.settledPage != pageIndex) pagerState.animateScrollToPage(pageIndex)
    }
    LaunchedEffect(isTv, pagerState.settledPage, pageIndex, working) {
        if (isTv && !working && pagerState.settledPage == pageIndex) {
            withFrameNanos {}
            runCatching { focusRequester.requestFocus() }
        }
    }
    NavigationBackHandler(enabled = working || pageIndex > 0) {
        if (!working && pageIndex > 0) onPageSelected(pageIndex - 1)
    }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize().padding(padding),
            userScrollEnabled = false,
            key = { pages[it].name },
        ) { index ->
            val page = pages.getOrNull(index) ?: return@HorizontalPager
            val isCurrent = index == pageIndex
            val canAct = isCurrent && pagerState.settledPage == index && !working
            val next = { if (index < pages.lastIndex) onPageSelected(index + 1) else onFinish() }
            val progress =
                NatuneOnboardingProgress(
                    page = index,
                    pageCount = pages.size,
                    canAct = canAct,
                    working = working,
                    onBack = { if (canAct && index > 0) onPageSelected(index - 1) },
                    onNext = { if (canAct) next() },
                )
            val pageModifier = if (isCurrent) Modifier.focusRequester(focusRequester).focusGroup() else Modifier
            when (page) {
                OnboardingPage.WELCOME -> {
                    NatuneWelcomePage(
                        versionName = versionName,
                        // The crash report step has the link too, so it is shown once either way.
                        showPrivacyPolicy = OnboardingPage.CRASH_REPORTS !in pages,
                        progress = progress,
                        modifier = pageModifier,
                    )
                }

                OnboardingPage.MIGRATION, OnboardingPage.MIGRATION_COMPLETE -> {
                    migrationPage(page, progress, pageModifier)
                }

                OnboardingPage.CRASH_REPORTS -> {
                    val choose = { send: Boolean ->
                        if (canAct) {
                            onCrashReportsSelected(send)
                            next()
                        }
                    }
                    NatuneOnboardingStepPage(
                        icon = MetrolistIcons.Outlined.Security,
                        title = stringResource(Res.string.onboarding_crash_reports_title),
                        subtitle = stringResource(Res.string.onboarding_crash_reports_description),
                        progress = progress,
                        primaryLabel = stringResource(Res.string.yes),
                        onPrimary = { choose(true) },
                        modifier = pageModifier,
                        secondaryLabel = stringResource(Res.string.no),
                        onSecondary = { choose(false) },
                    ) {
                        CrashReportDetails()
                        OnboardingPrivacyPolicy(Modifier.fillMaxWidth().padding(top = 16.dp))
                    }
                }

                OnboardingPage.PERMISSIONS -> {
                    NatunePermissionsPage(permissions, progress, pageModifier)
                }

                OnboardingPage.LANGUAGE_LYRICS, OnboardingPage.PLAYBACK -> {
                    val language = page == OnboardingPage.LANGUAGE_LYRICS
                    NatuneOnboardingStepPage(
                        icon = if (language) MetrolistIcons.Outlined.Language else MetrolistIcons.Outlined.PlayArrow,
                        title = stringResource(if (language) Res.string.settings_localization else Res.string.settings_playback),
                        subtitle =
                            stringResource(
                                if (language) {
                                    Res.string.onboarding_language_lyrics_description
                                } else {
                                    Res.string.onboarding_playback_description
                                },
                            ),
                        progress = progress,
                        primaryLabel = stringResource(Res.string.continue_action),
                        onPrimary = progress.onNext,
                        modifier = pageModifier,
                    ) {
                        preferencesHost?.let { OnboardingPreferences(page, it) }
                    }
                }

                OnboardingPage.LOGIN -> {
                    val choose = { login: Boolean ->
                        if (canAct) {
                            onLoginSelected(login)
                            next()
                        }
                    }
                    NatuneLoginPage(
                        progress =
                            NatuneOnboardingProgress(
                                page = index,
                                pageCount = pages.size,
                                canAct = canAct,
                                working = working,
                                onBack = progress.onBack,
                                onNext = { choose(false) },
                            ),
                        onLogin = { choose(true) },
                        onRestoreBackup = { if (canAct) onRestoreBackup() },
                        modifier = pageModifier,
                        error = error.takeIf { isCurrent },
                    )
                }

                OnboardingPage.COMMUNITY -> {
                    NatuneCommunityPage(
                        progress = progress,
                        onOpenLink = { url -> runCatching { uriHandler.openUri(url) } },
                        modifier = pageModifier,
                    )
                }
            }
        }
    }
}

@Composable
private fun CrashReportDetails() {
    val details =
        listOf(
            MetrolistIcons.Outlined.Tune to stringResource(Res.string.onboarding_sentry_opt_in),
            MetrolistIcons.Outlined.Info to stringResource(Res.string.onboarding_sentry_diagnostics),
            MetrolistIcons.Rounded.Lock to stringResource(Res.string.onboarding_sentry_private),
        )
    Column(Modifier.fillMaxWidth()) {
        details.forEachIndexed { index, (icon, label) ->
            GroupedListItem(index = index, count = details.size) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun OnboardingPrivacyPolicy(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    var openFailed by remember { mutableStateOf(false) }
    Column(modifier) {
        TextButton(
            onClick = { openFailed = runCatching { uriHandler.openUri(PRIVACY_POLICY_URL) }.isFailure },
            shapes = ButtonDefaults.shapes(),
        ) {
            Text(stringResource(Res.string.onboarding_privacy_policy))
        }
        if (openFailed) {
            Text(
                text = stringResource(Res.string.onboarding_privacy_open_failed),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = MaterialTheme.colorScheme.error,
            )
            SelectionContainer { Text(PRIVACY_POLICY_URL) }
        }
    }
}
