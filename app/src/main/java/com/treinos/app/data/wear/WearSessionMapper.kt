package com.treinos.app.data.wear

import com.treinos.app.data.local.SessionWithExercises
import com.treinos.app.ui.ExerciseSessionData
import com.treinos.app.ui.SetRecord
import com.treinos.app.ui.calculateProgress
import com.treinos.app.ui.run.intervalPhaseAt
import com.treinos.protocol.WearWorkoutState

object WearSessionMapper {

    fun toWearState(
        session: SessionWithExercises,
        exerciseIndex: Int,
        restRemainingSeconds: Int?,
        nowMillis: Long = System.currentTimeMillis(),
        restPaused: Boolean = false,
    ): WearWorkoutState {
        val exercicios = session.exercises
        val idx = exerciseIndex.coerceIn(0, (exercicios.size - 1).coerceAtLeast(0))
        val atual = exercicios.getOrNull(idx)
        val ex = atual?.exercise

        val proximo = if (idx + 1 < exercicios.size) {
            exercicios.subList(idx + 1, exercicios.size).firstOrNull { ses ->
                val progress = calculateProgress(
                    plannedSets = ses.exercise.plannedSets,
                    completedSets = ses.exercise.completedSets,
                    sets = ses.sets.map { SetRecord(it.setNumber, it.reps, it.weightKg) },
                )
                !progress.isCompleted
            }
        } else {
            null
        }

        val ultimoSet = atual?.sets?.lastOrNull()
        val plannedSets = ex?.plannedSets ?: 0
        val setCount = atual?.sets?.size ?: 0
        var setNumber = (setCount + 1).coerceAtLeast(1)
        if (plannedSets > 0) setNumber = setNumber.coerceAtMost(plannedSets)

        // H6-1: intervalos da corrida no pulso — fase + contagem derivadas do
        // tempo decorrido com a MESMA regra pura da tela (intervalPhaseAt,
        // H4-17). O pulso recalcula o restante localmente com `updatedAt`.
        val intervalo = if (session.session.modality == "run") {
            val elapsed = ((nowMillis - session.session.startedAt) / 1000L).coerceAtLeast(0L)
            val (fase, restante) = intervalPhaseAt(elapsed)
            fase to restante
        } else {
            null
        }

        return WearWorkoutState(
            sessionId = session.session.id,
            dayName = session.session.dayName,
            modality = session.session.modality,
            exerciseIndex = idx,
            exerciseCount = exercicios.size,
            exerciseName = ex?.let { e ->
                val nome = e.exerciseName
                if (nome.isNotEmpty()) nome else e.exerciseId
            } ?: "",
            setNumber = setNumber,
            plannedSets = plannedSets,
            targetReps = ex?.targetReps ?: "",
            lastWeightKg = ultimoSet?.weightKg,
            lastReps = ultimoSet?.reps,
            restSeconds = ex?.restSeconds ?: 90,
            restRemainingSeconds = restRemainingSeconds,
            restPaused = restPaused,
            intervalPhase = intervalo?.first,
            intervalRemainingSeconds = intervalo?.second,
            nextExerciseName = proximo?.let { e ->
                val nome = e.exercise.exerciseName
                if (nome.isNotEmpty()) nome else e.exercise.exerciseId
            },
            status = session.session.status,
            updatedAt = nowMillis,
            liveDistanceMeters = session.session.totalDistanceMeters,
            liveHeartRate = null,
        )
    }

    /**
     * H4-16: snapshot da SESSÃO do dia com a lista completa de exercícios — o
     * relógio guarda no Room próprio e treina sem o celular. Corrida/mobilidade
     * geram snapshot com 0 exercícios (a sessão finaliza offline sem séries).
     */
    fun toSnapshot(session: SessionWithExercises): com.treinos.protocol.WearSessionSnapshot =
        com.treinos.protocol.WearSessionSnapshot(
            sessionId = session.session.id,
            dayName = session.session.dayName,
            modality = session.session.modality,
            startedAt = session.session.startedAt,
            exercises = session.exercises.map { ses ->
                com.treinos.protocol.WearSessionExercise(
                    exerciseIndex = ses.exercise.exerciseOrder,
                    sessionExerciseId = ses.exercise.id,
                    exerciseName = ses.exercise.exerciseName.ifEmpty { ses.exercise.exerciseId },
                    plannedSets = ses.exercise.plannedSets,
                    targetReps = ses.exercise.targetReps,
                    restSeconds = ses.exercise.restSeconds,
                )
            },
        )
}
