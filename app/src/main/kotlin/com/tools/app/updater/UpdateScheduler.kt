package com.tools.app.updater

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object UpdateScheduler {
    private const val PERIODIC_NAME = "automatic-release-update-check"
    private const val STARTUP_NAME = "startup-release-update-check"

    fun schedule(context: Context) {
        val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val periodic = PeriodicWorkRequestBuilder<ReleaseUpdateWorker>(12, TimeUnit.HOURS)
            .setConstraints(constraints).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_NAME, ExistingPeriodicWorkPolicy.KEEP, periodic,
        )
        val startup = OneTimeWorkRequestBuilder<ReleaseUpdateWorker>()
            .setConstraints(constraints).build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            STARTUP_NAME, ExistingWorkPolicy.KEEP, startup,
        )
    }

    fun checkNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<ReleaseUpdateWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context).enqueue(request)
    }
}
