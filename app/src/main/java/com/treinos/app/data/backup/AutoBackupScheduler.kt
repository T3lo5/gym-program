package com.treinos.app.data.backup

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.treinos.app.data.prefs.AppPreferences
import java.util.concurrent.TimeUnit

object AutoBackupScheduler {
    private const val UNIQUE_PERIODIC = "auto_backup_periodic"
    private const val UNIQUE_NOW = "auto_backup_now"

    fun sync(context: Context, prefs: AppPreferences) {
        val wm = WorkManager.getInstance(context)
        val hasDestination = !prefs.autoBackupUri.isNullOrBlank()
        if (!prefs.autoBackupEnabled || !hasDestination) {
            wm.cancelUniqueWork(UNIQUE_PERIODIC)
            wm.cancelUniqueWork(UNIQUE_NOW)
            return
        }
        val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(24, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.NOT_REQUIRED).build())
            .build()
        wm.enqueueUniquePeriodicWork(UNIQUE_PERIODIC, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun runNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<AutoBackupWorker>().build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(UNIQUE_NOW, ExistingWorkPolicy.REPLACE, request)
    }
}
