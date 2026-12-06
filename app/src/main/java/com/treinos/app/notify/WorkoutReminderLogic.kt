package com.treinos.app.notify

import com.treinos.app.data.local.WorkoutDayEntity
import java.util.Calendar

/**
 * Decide o conteúdo do lembrete de treino do dia.
 *
 * Puro (sem Android) para teste unitário. O worker só coleta dados e chama aqui.
 */
object WorkoutReminderLogic {

    data class PlannedDay(val name: String, val modality: String)

    /**
     * Dias do plano ativo que caem no [weekday] de hoje (Calendar.MONDAY..SUNDAY).
     * Ordena por dayOrder para mensagem estável.
     */
    fun plannedForWeekday(
        days: List<WorkoutDayEntity>,
        activePlanId: Long?,
        weekday: Int,
    ): List<PlannedDay> {
        if (activePlanId == null) return emptyList()
        return days
            .asSequence()
            .filter { it.planId == activePlanId && it.weekday == weekday }
            .sortedBy { it.dayOrder }
            .map { PlannedDay(name = it.name, modality = it.modality) }
            .toList()
    }

    /**
     * True quando vale notificar: lembrete ligado, existe treino planejado para hoje
     * e nem todos os treinos planejados de hoje já foram concluídos.
     */
    fun shouldNotify(
        enabled: Boolean,
        planned: List<PlannedDay>,
        completedCountToday: Int,
    ): Boolean {
        if (!enabled) return false
        if (planned.isEmpty()) return false
        return completedCountToday < planned.size
    }

    /** Texto curto da notificação (nomes dos treinos do dia). */
    fun message(planned: List<PlannedDay>): String =
        planned.joinToString(" + ") { it.name }

    /** Weekday Calendar.* para um epoch millis local. */
    fun weekdayOf(epochMillis: Long): Int {
        val cal = Calendar.getInstance()
        cal.timeInMillis = epochMillis
        return cal.get(Calendar.DAY_OF_WEEK)
    }

    /**
     * Delay em ms até a próxima ocorrência de [hour]:[minute] local (sempre no futuro).
     */
    fun delayUntilNext(hour: Int, minute: Int, nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = nowMillis
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
        cal.set(Calendar.MINUTE, minute.coerceIn(0, 59))
        var target = cal.timeInMillis
        if (target <= nowMillis) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
            target = cal.timeInMillis
        }
        return (target - nowMillis).coerceAtLeast(60_000L)
    }
}
