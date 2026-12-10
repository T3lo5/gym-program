package com.treinos.app.widget

import com.treinos.app.data.local.WorkoutSessionEntity
import com.treinos.app.data.local.WorkoutDayEntity
import com.treinos.app.data.local.WorkoutDayWithExercises
import com.treinos.app.data.local.WorkoutPlanEntity
import com.treinos.app.data.local.WorkoutPlanWithDetails
import com.treinos.app.data.local.WorkoutSessionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetContentTest {

    @Test
    fun `sem plano mostra treino rapido`() {
        val content = resolveWidgetContent(plan = null, inProgress = null, todayWeekday = 2)
        assertEquals(WidgetContent.QuickWorkout, content)
    }

    @Test
    fun `sessao em andamento ganha prioridade e CTA de retomar`() {
        val session = session(dayName = "Upper A")
        val content = resolveWidgetContent(plan = null, inProgress = session, todayWeekday = 2)
        val resume = content as WidgetContent.Resume
        assertEquals("Upper A", resume.sessionTitle)
    }

    @Test
    fun `treino de hoje vira proximo treino`() {
        val plan = planWith(days = listOf(day(id = 10L, name = "Inferior", weekday = 2)))
        val content = resolveWidgetContent(plan = plan, inProgress = null, todayWeekday = 2)
        val next = content as WidgetContent.Next
        assertEquals(10L, next.dayId)
        assertEquals("Inferior", next.dayName)
    }

    @Test
    fun `fora do dia do treino mostra o proximo dia agendado`() {
        val plan = planWith(days = listOf(day(id = 11L, name = "Superior", weekday = 4)))
        val content = resolveWidgetContent(plan = plan, inProgress = null, todayWeekday = 2)
        val next = content as WidgetContent.Next
        assertEquals(11L, next.dayId)
        assertEquals("Superior", next.dayName)
    }

    @Test
    fun `sem treino restante na semana mostra descanso`() {
        val plan = planWith(days = listOf(day(id = 12L, name = "Segunda", weekday = 1)))
        val content = resolveWidgetContent(plan = plan, inProgress = null, todayWeekday = 5)
        assertTrue(content is WidgetContent.Rest)
    }

    private fun planWith(days: List<WorkoutDayWithExercises>) = WorkoutPlanWithDetails(
        plan = WorkoutPlanEntity(id = 1L, name = "Plano"),
        days = days,
    )

    private fun day(id: Long, name: String, weekday: Int) = WorkoutDayWithExercises(
        day = WorkoutDayEntity(
            id = id,
            planId = 1L,
            dayOrder = 0,
            name = name,
            modality = "strength",
            weekday = weekday,
        ),
        exercises = emptyList(),
    )

    private fun session(dayName: String) = SessionWithExercises(
        session = WorkoutSessionEntity(
            id = 99L,
            planId = 1L,
            dayId = 10L,
            planName = "Plano",
            dayName = dayName,
            status = "in_progress",
        ),
        exercises = emptyList(),
    )
}
