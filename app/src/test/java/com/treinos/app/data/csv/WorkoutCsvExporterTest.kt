package com.treinos.app.data.csv

import com.treinos.app.data.local.SessionExerciseEntity
import com.treinos.app.data.local.SessionExerciseWithSets
import com.treinos.app.data.local.SessionWithExercises
import com.treinos.app.data.local.SetLogEntity
import com.treinos.app.data.local.WorkoutSessionEntity
import java.time.Instant
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * H4-7: export CSV. Formato padrão = Hevy (compatível com import do Hevy).
 * Formato "Treinos" mantido como função separada.
 */
class WorkoutCsvExporterTest {

    private val originalTimeZone = TimeZone.getDefault()

    @Before
    fun fixTimeZone() {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    }

    @After
    fun restoreTimeZone() {
        TimeZone.setDefault(originalTimeZone)
    }

    private fun session(
        startedAt: Long,
        id: Long = 1,
        title: String = "",
        dayName: String = "Treino A",
        planName: String = "Plano",
        notes: String = "",
        endedAt: Long? = null,
    ) = WorkoutSessionEntity(
        id = id,
        planId = 1,
        dayId = 10,
        planName = planName,
        dayName = dayName,
        status = "completed",
        startedAt = startedAt,
        endedAt = endedAt,
        notes = notes,
        title = title,
    )

    private fun exercise(
        sessionId: Long,
        id: Long = 100,
        name: String = "Supino reto",
        order: Int = 0,
    ) = SessionExerciseEntity(
        id = id,
        sessionId = sessionId,
        exerciseId = "ex1",
        exerciseName = name,
        exerciseOrder = order,
    )

    private fun set(
        exerciseLogId: Long,
        id: Long = 1000,
        setNumber: Int = 1,
        reps: Int? = 10,
        weightKg: Double? = 40.0,
        rpe: Double? = null,
        isWarmup: Boolean = false,
        durationSeconds: Long? = null,
        distanceMeters: Double? = null,
    ) = SetLogEntity(
        id = id,
        exerciseLogId = exerciseLogId,
        setNumber = setNumber,
        reps = reps,
        weightKg = weightKg,
        rpe = rpe,
        isCompleted = true,
        isWarmup = isWarmup,
        durationSeconds = durationSeconds,
        distanceMeters = distanceMeters,
    )

    private fun details(
        sessionEntity: WorkoutSessionEntity,
        vararg exercises: Pair<SessionExerciseEntity, List<SetLogEntity>>,
    ) = SessionWithExercises(
        session = sessionEntity,
        exercises = exercises.map { (exercise, sets) ->
            SessionExerciseWithSets(exercise = exercise, sets = sets)
        },
    )

    private val noonUtc = Instant.parse("2026-11-10T12:00:00Z").toEpochMilli()
    private val endUtc = Instant.parse("2026-11-10T13:00:00Z").toEpochMilli()

    private fun dataLines(csv: String): List<String> =
        csv.removePrefix(CsvCodec.UTF8_BOM)
            .split("\r\n")
            .filter { it.isNotEmpty() }

    @Test
    fun hevy_cabecalho_exato() {
        val csv = WorkoutCsvExporter.exportSessionsCsv(emptyList())
        val lines = dataLines(csv)
        assertEquals(1, lines.size)
        assertEquals(
            "title,start_time,end_time,description,exercise_title,superset_id,exercise_notes,set_index,set_type,weight_kg,reps,distance_km,duration_seconds,rpe",
            lines.first(),
        )
        assertTrue(csv.startsWith(CsvCodec.UTF8_BOM))
    }

    @Test
    fun hevy_uma_linha_por_serie() {
        val csv = WorkoutCsvExporter.exportSessionsCsv(
            listOf(
                details(
                    session(noonUtc, endedAt = endUtc),
                    exercise(sessionId = 1) to listOf(
                        set(exerciseLogId = 100, setNumber = 1),
                        set(exerciseLogId = 100, setNumber = 2, reps = 8, weightKg = 42.5),
                    ),
                ),
            ),
        )
        val lines = dataLines(csv)
        assertEquals(3, lines.size)
        // title,start_time,end_time,description,exercise_title,superset_id,exercise_notes,set_index,set_type,weight_kg,reps,distance_km,duration_seconds,rpe
        assertTrue(lines[1].startsWith("Treino A,10 Nov 2026, 12:00,10 Nov 2026, 13:00,,Supino reto,,,0,normal,40,10,,,"))
        assertTrue(lines[2].contains(",1,normal,42.5,8,,,"))
    }

    @Test
    fun hevy_warmup_e_distancia() {
        val csv = WorkoutCsvExporter.exportSessionsCsv(
            listOf(
                details(
                    session(noonUtc, endedAt = endUtc),
                    exercise(sessionId = 1, name = "Corrida") to listOf(
                        set(exerciseLogId = 100, isWarmup = true, weightKg = null, reps = null, distanceMeters = 1500.0, durationSeconds = 600),
                    ),
                ),
            ),
        )
        val line = dataLines(csv)[1]
        assertTrue(line.contains(",warmup,"))
        assertTrue(line.contains(",1.5,"))
        assertTrue(line.contains(",600,"))
    }

    @Test
    fun treinos_formato_ainda_disponivel() {
        val csv = WorkoutCsvExporter.exportSessionsCsvTreinos(emptyList())
        val lines = dataLines(csv)
        assertEquals(
            "Data;Hora;Treino;Exercício;Série;Reps;Carga (kg);RPE;Aquecimento;Duração (s);Distância (m);Notas",
            lines.first(),
        )
    }
}
