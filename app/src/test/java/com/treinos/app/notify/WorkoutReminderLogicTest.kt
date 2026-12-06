package com.treinos.app.notify

import com.treinos.app.data.local.WorkoutDayEntity
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutReminderLogicTest {

    private fun day(id: Long, plan: Long, order: Int, name: String, dow: Int) =
        WorkoutDayEntity(
            id = id,
            planId = plan,
            dayOrder = order,
            name = name,
            modality = "strength",
            dayOfWeek = dow,
        )

    @Test
    fun plannedForWeekday_filtra_e_ordena() {
        val days = listOf(
            day(1, 10, 2, "B", Calendar.MONDAY),
            day(2, 10, 1, "A", Calendar.MONDAY),
            day(3, 10, 1, "C", Calendar.TUESDAY),
        )
        val planned = WorkoutReminderLogic.plannedForWeekday(days, Calendar.MONDAY)
        assertEquals(listOf("A", "B"), planned.map { it.name })
    }

    @Test
    fun shouldNotify_so_quando_habilitado_com_plano_e_sem_conclusao() {
        val planned = listOf(WorkoutReminderLogic.PlannedDay("A", "strength"))
        assertTrue(WorkoutReminderLogic.shouldNotify(true, planned, completedToday = false))
        assertFalse(WorkoutReminderLogic.shouldNotify(false, planned, completedToday = false))
        assertFalse(WorkoutReminderLogic.shouldNotify(true, emptyList(), completedToday = false))
        assertFalse(WorkoutReminderLogic.shouldNotify(true, planned, completedToday = true))
    }

    @Test
    fun message_usa_nome_quando_um_treino() {
        val msg = WorkoutReminderLogic.message(listOf(WorkoutReminderLogic.PlannedDay("Peito", "strength")))
        assertTrue(msg.contains("Peito"))
    }

    @Test
    fun delayUntil_retorna_positivo() {
        val now = System.currentTimeMillis()
        val delay = WorkoutReminderLogic.delayUntil(now, 18, 0)
        assertTrue(delay >= 60_000L)
        assertTrue(delay <= 24L * 60L * 60L * 1000L + 60_000L)
    }
}
