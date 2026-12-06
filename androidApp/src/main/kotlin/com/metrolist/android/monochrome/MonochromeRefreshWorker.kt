/*
 * Natune (2026)
 * The daily Monochrome scrape on Android. The scrape itself lives in shared; this only decides when WorkManager runs
 * it and what counts as a failure worth another attempt.
 * ArchiveTune (2026) | © Rukamori — github.com/rukamori | Portions © vossgraves — github.com/vossgraves
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.android.monochrome

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.source.MonochromeScrape
import com.metrolist.shared.utils.Logger
import kotlinx.coroutines.CancellationException

/** Scrapes Monochrome once. A failed scrape leaves the previous links in place, so the next run tries again. */
class MonochromeRefreshWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        // The source can be switched off between two runs of the periodic work.
        if (!Settings.shared.monochromeEnabled) return Result.success()
        return try {
            if (MonochromeScrape.refreshIfDue()) Result.success() else retryOrStop()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            Logger.w(TAG, "Monochrome scrape failed", error)
            retryOrStop()
        }
    }

    /** WorkManager backs off between retries; past [MAX_ATTEMPTS] the next periodic run is the next chance. */
    private fun retryOrStop(): Result = if (runAttemptCount + 1 < MAX_ATTEMPTS) Result.retry() else Result.success()

    private companion object {
        const val TAG = "MonochromeRefresh"
        const val MAX_ATTEMPTS = 3
    }
}
