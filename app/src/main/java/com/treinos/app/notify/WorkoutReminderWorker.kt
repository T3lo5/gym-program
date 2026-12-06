package com.treinos.app.notify

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.treinos.app.data.local.AppDatabase
import com.treinos.app.data.prefs.AppPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

/**
 * Lembrete diário de treino. Dispara notificação só quando:
 * - pref ligada
 * - existe plano ativo com treino(s) planejado(s) para o dia da semana de hoje
 * - hoje não teve todos os treinos do dia concluídos
 * - ainda não notificou hoje
 */
class WorkoutReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        runCatching {
            val prefs = AppPreferences(applicationContext)
            if (!prefs.reminderEnabled) return@runCatching

            val now = System.currentTimeMillis()
            val todayYmd = ymd(now)
            if (prefs.reminderLastNotifiedDate == todayYmd) return@runCatching

            val db = AppDatabase.get(applicationContext)
            val dao = db.workoutDao()
            val plan = dao.getActivePlanByKind("main") ?: dao.getAllPlanEntities().firstOrNull { it.isActive } ?: return@runCatching
            val days = dao.getDaysForPlan(plan.id)
            val weekday = WorkoutReminderLogic.weekdayOf(now)
            val planned = WorkoutReminderLogic.plannedForWeekday(days, plan.id, weekday)
            if (planned.isEmpty()) return@runCatching

            val todayStart = startOfDay(now)
            val completedToday = dao.getAllSessionEntities().count { s ->
                s.planId == plan.id && s.status == "completed" && s.endedAt != null && s.endedAt >= todayStart
            }
            if (!WorkoutReminderLogic.shouldNotify(true, planned, completedToday)) return@runCatching

            val posted = WorkoutReminderNotifier(applicationContext).show(planned.map { it.name })
            if (posted) prefs.reminderLastNotifiedDate = todayYmd
        }.onFailure {
            Log.w(TAG, "reminder worker failed", it)
        }
        Result.success()
    }

    private fun ymd(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return "%04d-%02d-%02d".format(y, m, d)
    }

    private fun startOfDay(millis: Long): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    companion object {
        const val TAG = "workout_reminder"
    }
}
