package com.treinos.app.ui

import com.treinos.app.data.local.WorkoutDayWithExercises

/** Ordena os dias da semana híbrida por weekday (1=seg … 7=dom) e dayOrder. */
fun sortWeekDays(days: List<WorkoutDayWithExercises>): List<WorkoutDayWithExercises> =
    days.sortedWith(
        compareBy(
            { it.day.weekday ?: Int.MAX_VALUE },
            { it.day.dayOrder },
        )
    )

enum class ModalityTab { STRENGTH, RUN, MOBILITY }

/** Aba correspondente a uma modalidade armazenada. */
fun tabOfModality(modality: String?): ModalityTab = when (modality) {
    "run" -> ModalityTab.RUN
    "mobility" -> ModalityTab.MOBILITY
    else -> ModalityTab.STRENGTH
}

/** Agrupa as sessões do plano por modalidade, preservando o dayOrder dentro de cada grupo. */
fun groupSessionsByModality(
    days: List<WorkoutDayWithExercises>,
): Map<ModalityTab, List<WorkoutDayWithExercises>> {
    return days.groupBy { day -> tabOfModality(day.day.modality) }
        .mapValues { (_, sessions) ->
            sessions.sortedWith(
                compareBy(
                    { it.day.dayOrder },
                    { it.day.weekday ?: Int.MAX_VALUE },
                )
            )
        }
}

/** O que a Home mostra como "treino de hoje", derivado do plano e do weekday atual. */
sealed interface TodaySession {
    /** Hoje tem sessão(ões): herói com "Iniciar" direto. Híbrido pode ter várias. */
    data class Today(val days: List<WorkoutDayWithExercises>) : TodaySession {
        val day: WorkoutDayWithExercises get() = days.first()
    }

    /** Hoje é descanso; a próxima sessão(ões) do plano caem em [days]. */
    data class Next(val days: List<WorkoutDayWithExercises>) : TodaySession {
        val day: WorkoutDayWithExercises get() = days.first()
    }

    /** Plano sem sessão em dia fixo da semana (dias flexíveis): nada marca "hoje". */
    data object Rest : TodaySession
}

/**
 * Seleção pura do treino de hoje (H3-28): sessão de hoje, próxima sessão futura
 * — procurando dia a dia na semana, com volta ao domingo — ou descanso. Dias sem
 * weekday fixo nunca são "hoje". Consumido pela Home (herói) e pela aba inicial.
 */
fun todaySessionSelector(
    days: List<WorkoutDayWithExercises>,
    todayWeekday: Int,
): TodaySession {
    val today = sessionsOnWeekday(days, todayWeekday).filterNot { it.day.isRestDay }
    if (today.isNotEmpty()) return TodaySession.Today(today)
    for (offset in 1..7) {
        val weekday = (todayWeekday + offset - 1) % 7 + 1
        val next = sessionsOnWeekday(days, weekday).filterNot { it.day.isRestDay }
        if (next.isNotEmpty()) return TodaySession.Next(next)
    }
    return TodaySession.Rest
}

/**
 * Próximo treino por progressão real: última sessão concluída do plano → próximo
 * dia no ciclo (ordem weekday/dayOrder, wrap). Sem histórico, cai no seletor por
 * dia da semana (hoje/próximo). Pure function — relógio fora.
 */
/**
 * Próximo treino por progressão real: último dia concluído/pulado no plano → próximo
 * dia no ciclo (ordem weekday/dayOrder, wrap). Sem histórico, cai no seletor por
 * dia da semana (hoje/próximo). Pure function — relógio fora.
 */
fun nextWorkoutSelector(
    days: List<WorkoutDayWithExercises>,
    todayWeekday: Int,
    lastResolvedDayId: Long?,
): TodaySession {
    val ordered = days.filterNot { it.day.isRestDay }.sortedWith(
        compareBy({ it.day.weekday ?: Int.MAX_VALUE }, { it.day.dayOrder })
    )
    if (ordered.isEmpty()) return TodaySession.Rest
    if (lastResolvedDayId != null) {
        val idx = ordered.indexOfFirst { it.day.id == lastResolvedDayId }
        if (idx >= 0) {
            val next = ordered[(idx + 1) % ordered.size]
            return TodaySession.Next(listOf(next))
        }
    }
    return when (val byDay = todaySessionSelector(days, todayWeekday)) {
        is TodaySession.Today -> byDay
        is TodaySession.Next -> byDay
        TodaySession.Rest -> TodaySession.Next(listOf(ordered.first()))
    }
}

/** Aba inicial: a de hoje quando hoje tem sessão; senão a da próxima sessão futura. */
fun defaultModalityTab(
    days: List<WorkoutDayWithExercises>,
    todayWeekday: Int,
): ModalityTab? =
    when (val today = todaySessionSelector(days, todayWeekday)) {
        is TodaySession.Today -> tabOfModality(today.days.firstOrNull()?.day?.modality ?: "strength")
        is TodaySession.Next -> tabOfModality(today.days.firstOrNull()?.day?.modality ?: "strength")
        TodaySession.Rest -> null
    }

/** Todas as sessões de um weekday, ordenadas por dayOrder. */
fun sessionsOnWeekday(
    days: List<WorkoutDayWithExercises>,
    weekday: Int,
): List<WorkoutDayWithExercises> =
    days.filter { it.day.weekday == weekday }
        .sortedBy { it.day.dayOrder }

/** Rótulo do plano contando sessões (dias podem repetir por weekday). */
fun planVolumeLabel(plan: com.treinos.app.data.local.WorkoutPlanWithDetails): String {
    val sessions = plan.days.size
    return "$sessions ${if (sessions != 1) "sessões" else "sessão"}/semana"
}
