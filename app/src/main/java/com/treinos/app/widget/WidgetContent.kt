package com.treinos.app.widget

import com.treinos.app.data.local.WorkoutPlanWithDetails
import com.treinos.app.data.local.WorkoutSessionEntity
import com.treinos.app.ui.TodaySession
import com.treinos.app.ui.todaySessionSelector

/**
 * Estado puro do widget de tela inicial (H8-1). Sem Android: quem
 * renderiza resolve os recursos de string; aqui só se decide O QUE mostrar.
 */
sealed interface WidgetContent {
    /** Próximo treino do plano ativo (próximo dia não-descanso na janela). */
    data class Next(
        val dayId: Long,
        val dayName: String,
        val exerciseCount: Int,
    ) : WidgetContent

    /** Treino já em andamento: CTA retoma, sem iniciar sessão nova. */
    data class Resume(val sessionTitle: String) : WidgetContent

    /** Plano ativo mas sem treino restante na janela. */
    data object Rest : WidgetContent

    /** Sem plano ativo: fallback treino rápido. */
    data object QuickWorkout : WidgetContent
}

/**
 * Decide o conteúdo do widget. Prioridade: sessão em andamento > treino de
 * hoje > próximo treino > descanso > sem plano.
 */
fun resolveWidgetContent(
    inProgressSession: WorkoutSessionEntity?,
    activePlan: WorkoutPlanWithDetails?,
    weekday: Int,
): WidgetContent {
    val inProgress = inProgressSession
    if (inProgress != null) {
        val title = inProgress.dayName.takeIf { it.isNotBlank() }
            ?: inProgress.planName.takeIf { it.isNotBlank() }
            ?: "Treino"
        return WidgetContent.Resume(sessionTitle = title)
    }

    val plan = activePlan ?: return WidgetContent.QuickWorkout

    return when (val today = todaySessionSelector(plan.days, weekday)) {
        is TodaySession.Today -> {
            val day = today.days.firstOrNull { !it.day.isRestDay } ?: today.days.first()
            WidgetContent.Next(
                dayId = day.day.id,
                dayName = day.day.name,
                exerciseCount = day.exercises.size,
            )
        }
        is TodaySession.Next -> {
            val day = today.days.firstOrNull { !it.day.isRestDay } ?: today.days.first()
            WidgetContent.Next(
                dayId = day.day.id,
                dayName = day.day.name,
                exerciseCount = day.exercises.size,
            )
        }
        TodaySession.Rest -> WidgetContent.Rest
    }
}
