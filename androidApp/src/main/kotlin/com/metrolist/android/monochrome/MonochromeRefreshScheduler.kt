/*
 * Natune (2026)
 * The WorkManager schedule behind the daily Monochrome scrape.
 * ArchiveTune (2026) | © Rukamori — github.com/rukamori | Portions © vossgraves — github.com/vossgraves
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.android.monochrome

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object MonochromeRefreshScheduler {
    private const val PERIODIC_WORK_NAME = "monochrome_daily_scrape"
    private const val PERIOD_HOURS = 24L

    /** Enqueues the 24-hour scrape, or cancels it while the source is switched off. */
    fun schedule(
        context: Context,
        enabled: Boolean,
    ) {
        val workManager = WorkManager.getInstance(context)
        if (!enabled) {
            workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
            return
        }
        val request =
            PeriodicWorkRequestBuilder<MonochromeRefreshWorker>(PERIOD_HOURS, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
        workManager.enqueueUniquePeriodicWork(PERIODIC_WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }
}
