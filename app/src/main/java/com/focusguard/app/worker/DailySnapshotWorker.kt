package com.focusguard.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.focusguard.app.data.FocusHistoryDbHelper
import com.focusguard.app.data.FocusPrefs
import com.focusguard.app.data.UsageStatsRepository
import java.util.concurrent.TimeUnit

class DailySnapshotWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefs = FocusPrefs(applicationContext)
        val dbHelper = FocusHistoryDbHelper(applicationContext)
        UsageStatsRepository.syncTodayAndRecentHistory(
            context = applicationContext,
            prefs = prefs,
            dbHelper = dbHelper
        )
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "focusguard_daily_snapshot"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<DailySnapshotWorker>(6, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
