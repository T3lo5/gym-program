package com.treinos.app.ui.progression

import com.treinos.app.data.local.SessionWithExercises

/**
 * "Última vez" de um exercício: resumo da sessão concluída mais recente
 * que tem séries válidas para o exercício. Leitura pura, sem Room extra.
 */
data class LastPerformance(
    val exerciseId: String,
    val sessionStartedAt: Long,
    /** Séries concluídas (não aquecimento), na ordem registrada. */
    val sets: List<LastPerformanceSet>,
)

data class LastPerformanceSet(
    val reps: Int?,
    val weightKg: Double?,
)

fun lastPerformanceFor(
    sessions: List<SessionWithExercises>,
    exerciseId: String,
    excludeSessionId: Long? = null,
): LastPerformance? {
    val session = sessions
        .asSequence()
        .filter { it.session.status == "completed" }
        .filter { excludeSessionId == null || it.session.id != excludeSessionId }
        .sortedByDescending { it.session.startedAt }
        .firstOrNull { s -> s.exercises.any { it.exercise.exerciseId == exerciseId } }
        ?: return null

    val sets = session.exercises
        .filter { it.exercise.exerciseId == exerciseId }
        .flatMap { it.sets }
        .filter { it.isCompleted && !it.isWarmup && ((it.reps ?: 0) > 0 || (it.weightKg ?: 0.0) > 0.0) }
        .sortedBy { it.setNumber }
        .map { LastPerformanceSet(reps = it.reps, weightKg = it.weightKg) }

    if (sets.isEmpty()) return null
    return LastPerformance(
        exerciseId = exerciseId,
        sessionStartedAt = session.session.startedAt,
        sets = sets,
    )
}

fun lastPerformancesByExercise(
    sessions: List<SessionWithExercises>,
    exerciseIds: Set<String>,
    excludeSessionId: Long? = null,
): Map<String, LastPerformance> {
    if (exerciseIds.isEmpty()) return emptyMap()
    return exerciseIds.mapNotNull { id ->
        lastPerformanceFor(sessions, id, excludeSessionId)?.let { id to it }
    }.toMap()
}
