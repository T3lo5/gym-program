package com.treinos.app.data.reminder

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.treinos.app.data.prefs.AppPreferences
import com.treinos.app.notify.WorkoutReminderLogic
import com.treinos.app.notify.WorkoutReminderNotifier
import com.treinos.app.notify.WorkoutReminderWorker
import java.util.concurrent.TimeUnit

/**
 * Agenda/cancela o lembrete diário de treino.
 * Usa WorkManager (sem alarme exato) — entrega confiável, sem permissão extra.
 */
object WorkoutReminderScheduler {
    private const val WORK_NAME = "workout_reminder_daily"
    private const val NUDGE_WORK_NAME = "workout_reminder_nudge"

    fun sync(context: Context, prefs: AppPreferences) {
        val appContext = context.applicationContext
        if (!prefs.workoutReminderEnabled) {
            cancel(appContext)
            return
        }
        val now = System.currentTimeMillis()
        val initialDelay = WorkoutReminderLogic.delayUntilNext(
            nowMillis = now,
            hour = prefs.workoutReminderHour,
            minute = prefs.workoutReminderMinute,
        )
        val request = PeriodicWorkRequestBuilder<WorkoutReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
            .addTag(WorkoutReminderWorker.TAG)
            .build()
        WorkManager.getInstance(appContext).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun cancel(context: Context) {
        val wm = WorkManager.getInstance(context.applicationContext)
        wm.cancelUniqueWork(WORK_NAME)
        wm.cancelUniqueWork(NUDGE_WORK_NAME)
    }

    /** Reagenda um toque único (usado pelo worker quando não deve notificar hoje). */
    fun enqueueNext(context: Context, delayMillis: Long) {
        val request = OneTimeWorkRequestBuilder<WorkoutReminderWorker>()
            .setInitialDelay(delayMillis.coerceAtLeast(60_000L), TimeUnit.MILLISECONDS)
            .addTag(WorkoutReminderWorker.TAG)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            NUDGE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }
}
