package com.metrolist.shared.ui.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.metrolist.shared.ui.natune.onboarding.NatuneOnboarding
import com.metrolist.shared.utils.isCrashReportingAvailable

@Composable
internal fun IosOnboarding(onComplete: (sendCrashReports: Boolean, login: Boolean, restore: Boolean) -> Unit) {
    val pages =
        remember {
            buildList {
                add(OnboardingPage.WELCOME)
                if (isCrashReportingAvailable()) add(OnboardingPage.CRASH_REPORTS)
                add(OnboardingPage.LOGIN)
                add(OnboardingPage.COMMUNITY)
            }
        }
    var pageIndex by rememberSaveable { mutableIntStateOf(0) }
    var consent by rememberSaveable { mutableStateOf(false) }
    var login by rememberSaveable { mutableStateOf(false) }
    var restore by rememberSaveable { mutableStateOf(false) }
    NatuneOnboarding(
        pages = pages,
        pageIndex = pageIndex,
        onPageSelected = { pageIndex = it },
        onFinish = { onComplete(consent, login, restore) },
        onCrashReportsSelected = { consent = it },
        onLoginSelected = {
            login = it
            restore = false
        },
        onRestoreBackup = {
            login = false
            restore = true
            pageIndex = pages.lastIndex
        },
    )
}
