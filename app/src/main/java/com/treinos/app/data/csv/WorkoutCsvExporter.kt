package com.treinos.app.data.csv

import com.treinos.app.data.local.SessionWithExercises
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Exporta o histórico de treinos para CSV em dois formatos.
 *
 * - [exportSessionsCsv]: formato "Treinos" do app (delimitador `;`, decimal vírgula, PT-BR).
 * - [exportHevySessionsCsv]: formato Hevy/Strong (vírgula, decimal ponto, cabeçalho EN) — reimportável.
 */
object WorkoutCsvExporter {
    private val DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private val TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    private val HEVY_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH)

    private val HEADER = listOf(
        "Data",
        "Hora",
        "Treino",
        "Exercício",
        "Série",
        "Peso (kg)",
        "Reps",
        "RPE",
        "Duração (s)",
        "Distância (m)",
        "Tipo da série",
    )

    private val HEVY_HEADER = listOf(
        "title",
        "start_time",
        "end_time",
        "description",
        "exercise_title",
        "superset_id",
        "exercise_notes",
        "set_index",
        "set_type",
        "weight_kg",
        "reps",
        "distance_km",
        "duration_seconds",
        "rpe",
    )

    fun exportSessionsCsv(
        sessions: List<SessionWithExercises>,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String {
        val rows = mutableListOf<List<String>>()
        rows += HEADER
        sessions
            .asSequence()
            .filter { it.exercises.isNotEmpty() && it.exercises.any { ex -> ex.sets.isNotEmpty() } }
            .sortedBy { it.session.startedAt }
            .forEach { details ->
                val session = details.session
                val date = Instant.ofEpochMilli(session.startedAt).atZone(zoneId).toLocalDate()
                val time = Instant.ofEpochMilli(session.startedAt).atZone(zoneId).toLocalTime()
                val dateStr = DATE_FMT.format(date)
                val timeStr = TIME_FMT.format(time)
                val workoutName = session.title.ifBlank { session.planName.ifBlank { "Treino" } }
                details.exercises
                    .sortedBy { it.exercise.exerciseOrder }
                    .forEach { ex ->
                        val exName = ex.exercise.exerciseName.ifBlank { "Exercício" }
                        ex.sets.sortedBy { it.setNumber }.forEach { set ->
                            val type = when {
                                set.isWarmup || set.setType == "warmup" -> "warmup"
                                set.setType == "drop" -> "dropset"
                                set.setType == "amrap" || set.setType == "failure" -> "failure"
                                else -> "normal"
                            }
                            rows += listOf(
                                dateStr,
                                timeStr,
                                workoutName,
                                exName,
                                set.setNumber.toString(),
                                formatDecimalComma(set.weightKg),
                                set.reps?.toString() ?: "",
                                set.rpe?.let { formatDecimalComma(it.toDouble()) } ?: "",
                                set.durationSeconds?.toString() ?: "",
                                set.distanceMeters?.let { formatDecimalComma(it) } ?: "",
                                type,
                            )
                        }
                    }
            }
        return renderCsv(rows, delimiter = ';')
    }

    fun exportHevySessionsCsv(
        sessions: List<SessionWithExercises>,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String {
        val rows = mutableListOf<List<String>>()
        rows += HEVY_HEADER
        sessions
            .asSequence()
            .filter { it.exercises.isNotEmpty() && it.exercises.any { ex -> ex.sets.isNotEmpty() } }
            .sortedBy { it.session.startedAt }
            .forEach { details ->
                val session = details.session
                val start = Instant.ofEpochMilli(session.startedAt).atZone(zoneId)
                val end = session.endedAt?.let { Instant.ofEpochMilli(it).atZone(zoneId) }
                val title = session.title.ifBlank { session.planName.ifBlank { "Treino" } }
                details.exercises
                    .sortedBy { it.exercise.exerciseOrder }
                    .forEach { ex ->
                        val exName = ex.exercise.exerciseName.ifBlank { "Exercício" }
                        ex.sets.sortedBy { it.setNumber }.forEachIndexed { idx, set ->
                            val type = when {
                                set.isWarmup || set.setType == "warmup" -> "warmup"
                                set.setType == "drop" -> "dropset"
                                set.setType == "amrap" || set.setType == "failure" -> "failure"
                                else -> "normal"
                            }
                            rows += listOf(
                                title,
                                HEVY_DATE_FMT.format(start),
                                end?.let { HEVY_DATE_FMT.format(it) } ?: "",
                                "",
                                exName,
                                "",
                                "",
                                idx.toString(),
                                type,
                                formatDecimal(set.weightKg),
                                set.reps?.toString() ?: "",
                                "",
                                set.durationSeconds?.toString() ?: "",
                                set.rpe?.let { formatDecimal(it.toDouble()) } ?: "",
                            )
                        }
                    }
            }
        return renderCsv(rows, delimiter = ',')
    }

    private fun renderCsv(rows: List<List<String>>, delimiter: Char): String {
        val sb = StringBuilder()
        rows.forEachIndexed { index, row ->
            if (index > 0) sb.append('\n')
            sb.append(row.joinToString(delimiter.toString()) { cell(it, delimiter) })
        }
        return sb.toString()
    }

    private fun cell(value: String, delimiter: Char): String {
        val needsQuote = value.any { it == delimiter || it == '"' || it == '\n' || it == '\r' }
        if (!needsQuote) return value
        return "\"" + value.replace("\"", "\"\"") + "\""
    }

    private fun formatDecimalComma(value: Double?): String {
        if (value == null) return ""
        return String.format(Locale.forLanguageTag("pt-BR"), "%.2f", value)
            .trimEnd('0')
            .trimEnd(',')
            .ifEmpty { "0" }
    }

    private fun formatDecimal(value: Double?): String {
        if (value == null) return ""
        return String.format(Locale.ROOT, "%.10f", value)
            .trimEnd('0')
            .trimEnd('.')
    }
}
