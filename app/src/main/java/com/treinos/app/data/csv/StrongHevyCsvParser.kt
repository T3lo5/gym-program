package com.treinos.app.data.csv

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.time.format.DateTimeFormatterBuilder

/**
 * Parser dos CSVs exportados pelo Strong e pelo Hevy (H4-7).
 *
 * O formato é detectado **só pelo cabeçalho** (case-insensitive, sem acento,
 * espaços normalizados): um cabeçalho que não casa com nenhuma das listas de
 * colunas obrigatórias é rejeitado, nunca interpretado "no chute". Linhas
 * inválidas são ignoradas e contadas em `skippedRows`; valores fora de faixa
 * viram `null` e a linha continua válida.
 */
object StrongHevyCsvParser {

    /** Mensagem da regra 2: cabeçalho sem as colunas de Strong nem de Hevy. */
    const val UNKNOWN_FORMAT_MESSAGE =
        "Formato não reconhecido. Exporte do Strong ou do Hevy."

    private val STRONG_REQUIRED = setOf(
        "date",
        "workout name",
        "exercise name",
        "set order",
        "weight",
        "reps",
    )

    private val HEVY_REQUIRED = setOf(
        "title",
        "start_time",
        "exercise_title",
        "set_index",
        "weight_kg",
        "reps",
    )

    private val BR_DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ROOT)

    fun detectFormat(header: List<String>): CsvImportFormat? {
        val columns = header.map { CsvCodec.normalizeHeaderField(it) }.toSet()
        return when {
            STRONG_REQUIRED.all { it in columns } -> CsvImportFormat.STRONG
            HEVY_REQUIRED.all { it in columns } -> CsvImportFormat.HEVY
            else -> null
        }
    }

    /**
     * Converte as linhas do arquivo (a primeira é o cabeçalho) em um
     * [CsvImportPlan]. Cabeçalho desconhecido lança
     * [IllegalArgumentException]; linhas de dados todas inválidas devolvem um
     * plano vazio com `skippedRows > 0` — é isso que a UI transforma em erro,
     * em vez de pré-visualização vazia.
     */
    fun parse(rows: List<List<String>>): CsvImportPlan {
        val header = rows.firstOrNull().orEmpty()
        val format = detectFormat(header)
            ?: throw IllegalArgumentException(UNKNOWN_FORMAT_MESSAGE)

        val columns = header.map { CsvCodec.normalizeHeaderField(it) }
        fun columnOf(vararg names: String): Int =
            columns.indexOfFirst { column -> names.any { it == column } }

        val zone = ZoneId.systemDefault()
        val sessionsByKey = LinkedHashMap<String, MutableSession>()
        var skippedRows = 0
        val warnings = mutableListOf<String>()

        rows.drop(1).forEachIndexed { offset, raw ->
            val row = CsvImportRow(lineNumber = offset + 2, raw = raw)
            fun cell(column: Int): String = raw.getOrNull(column)?.trim().orEmpty()

            val exerciseName = cell(
                when (format) {
                    CsvImportFormat.STRONG -> columnOf("exercise name")
                    CsvImportFormat.HEVY -> columnOf("exercise_title")
                },
            )
            val setNumber = cell(
                when (format) {
                    CsvImportFormat.STRONG -> columnOf("set order")
                    CsvImportFormat.HEVY -> columnOf("set_index")
                },
            ).toIntOrNull()

            if (exerciseName.isEmpty() || setNumber == null) {
                skippedRows++
                warnings += skippedRowWarning(row, "exercício vazio ou ordem de série inválida")
                return@forEachIndexed
            }

            val startedAt = when (format) {
                CsvImportFormat.STRONG -> parseStrongStartedAt(
                    dateCell = cell(columnOf("date")),
                    timeCell = cell(columnOf("time")),
                    zone = zone,
                )
                CsvImportFormat.HEVY -> parseHevyInstant(cell(columnOf("start_time")))?.toEpochMilli()
            }
            if (startedAt == null) {
                skippedRows++
                warnings += skippedRowWarning(row, "data ilegível")
                return@forEachIndexed
            }

            val title = cell(
                when (format) {
                    CsvImportFormat.STRONG -> columnOf("workout name")
                    CsvImportFormat.HEVY -> columnOf("title")
                },
            )
            val notes = cell(
                when (format) {
                    CsvImportFormat.STRONG -> columnOf("notes")
                    CsvImportFormat.HEVY -> columnOf("description")
                },
            )
            val rpe = parseFlexibleNumber(cell(columnOf("rpe")))?.takeIf { it in 1.0..10.0 }
            val weightKg = parseFlexibleNumber(
                cell(
                    when (format) {
                        CsvImportFormat.STRONG -> columnOf("weight")
                        CsvImportFormat.HEVY -> columnOf("weight_kg")
                    },
                ),
            )?.takeIf { it >= 0.0 }
            val reps = cell(columnOf("reps")).toIntOrNull()?.takeIf { it >= 0 }
            val durationSeconds = parseDurationSeconds(
                cell(
                    when (format) {
                        CsvImportFormat.STRONG -> columnOf("seconds")
                        CsvImportFormat.HEVY -> columnOf("duration_seconds")
                    },
                ),
            )?.takeIf { it >= 0 }
            val distanceMeters = parseFlexibleNumber(
                cell(
                    when (format) {
                        // Strong e Hevy trazem distância em km; o app guarda metros.
                        CsvImportFormat.STRONG -> columnOf("distance")
                        CsvImportFormat.HEVY -> columnOf("distance_km")
                    },
                ),
            )?.takeIf { it >= 0.0 }?.times(1000.0)

            val date = when (format) {
                CsvImportFormat.STRONG ->
                    LocalDateTime.ofInstant(Instant.ofEpochMilli(startedAt), zone).toLocalDate()
                CsvImportFormat.HEVY ->
                    Instant.ofEpochMilli(startedAt).atZone(zone).toLocalDate()
            }
            val titleKey = csvImportRefTitle(title)
            val session = sessionsByKey.getOrPut("$date|$titleKey") {
                MutableSession(
                    date = date,
                    title = title,
                    startedAt = startedAt,
                )
            }
            if (session.notes.isEmpty() && notes.isNotEmpty()) session.notes = notes
            if (session.durationSeconds == null) {
                session.durationSeconds = when (format) {
                    CsvImportFormat.STRONG ->
                        parseDurationSeconds(cell(columnOf("workout duration")))
                    CsvImportFormat.HEVY -> {
                        val endedAt = parseHevyInstant(cell(columnOf("end_time")))
                        parseHevyDurationSeconds(Instant.ofEpochMilli(startedAt), endedAt)
                    }
                }
            }
            val exercise = session.exercises.getOrPut(csvImportRefTitle(exerciseName)) {
                MutableExercise(name = exerciseName, order = session.exercises.size)
            }
            exercise.sets += CsvSetDraft(
                setNumber = setNumber,
                reps = reps,
                weightKg = weightKg,
                rpe = rpe,
                durationSeconds = durationSeconds,
                distanceMeters = distanceMeters,
                // Os formatos do concorrente não marcam aquecimento; a série
                // importada nasce como série de trabalho.
                isWarmup = false,
            )
        }

        val sessions = sessionsByKey.values.map { session ->
            CsvSessionDraft(
                importRef = "${format.name.lowercase()}:${session.date}:${
                    csvImportRefTitle(session.title)
                }",
                startedAt = session.startedAt,
                title = session.title,
                notes = session.notes,
                durationSeconds = session.durationSeconds,
                exercises = session.exercises.values.map { exercise ->
                    CsvExerciseDraft(
                        exerciseName = exercise.name,
                        exerciseOrder = exercise.order,
                        sets = exercise.sets.sortedBy { it.setNumber },
                    )
                },
            )
        }
        return CsvImportPlan(
            format = format,
            sessions = sessions,
            skippedRows = skippedRows,
            warnings = warnings,
        )
    }

    /** Strong: `yyyy-MM-dd` ou `dd/MM/yyyy`, com hora opcional na mesma coluna ou em `Time`. */
    private fun parseStrongStartedAt(dateCell: String, timeCell: String, zone: ZoneId): Long? {
        if (dateCell.isEmpty()) return null
        val parts = dateCell.split(Regex("\\s+"), limit = 2)
        val date = parseStrongDate(parts[0]) ?: return null
        val time = (parts.getOrNull(1)?.takeIf { it.isNotBlank() } ?: timeCell)
            .let { it.ifBlank { null } }
            ?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
            ?: LocalTime.MIDNIGHT
        return LocalDateTime.of(date, time).atZone(zone).toInstant().toEpochMilli()
    }

    private fun parseStrongDate(value: String): LocalDate? =
        runCatching { LocalDate.parse(value) }
            .recoverCatching { LocalDate.parse(value, BR_DATE_FORMAT) }
            .getOrNull()

    /** Hevy: ISO-8601 com offset (`Z` ou `+00:00`); sem offset, vira hora local.
     *  Também aceita o export "humano" do Hevy (ex.: "24 ago 2026, 17:42" em pt/en). */
    private fun parseHevyInstant(value: String): Instant? {
        val trimmed = value.trim().removePrefix("\uFEFF")
        if (trimmed.isEmpty()) return null
        runCatching { return Instant.parse(trimmed) }
        runCatching { return OffsetDateTime.parse(trimmed).toInstant() }
        // Sem offset (export antigo / alguns clientes): interpreta como hora local.
        runCatching {
            return LocalDateTime.parse(trimmed, DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                .atZone(ZoneId.systemDefault()).toInstant()
        }
        // Hevy/Strong: "24 ago 2026, 17:42" (locale do aparelho), "Dec 24, 2025, 6:08 PM" (EN)
        val locales = listOf(Locale.ENGLISH, Locale("pt", "BR"), Locale("es", "ES"), Locale.getDefault(), Locale.ROOT)
        val patterns = listOf(
            "d MMM yyyy, HH:mm",
            "dd MMM yyyy, HH:mm",
            "d MMM yyyy HH:mm",
            "dd MMM yyyy HH:mm",
            "MMM d, yyyy, h:mm a",
            "MMM dd, yyyy, h:mm a",
            "MMM d, yyyy h:mm a",
            "MMM dd, yyyy h:mm a",
            "d MMM yyyy, h:mm a",
            "dd MMM yyyy, h:mm a",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd HH:mm",
            "d MMM yyyy, H:mm",
            "dd MMM yyyy, H:mm",
        )
        for (locale in locales) {
            for (pattern in patterns) {
                val parsed = runCatching {
                    DateTimeFormatterBuilder()
                        .parseCaseInsensitive()
                        .appendPattern(pattern)
                        .toFormatter(locale)
                        .parse(trimmed)
                        .let { LocalDateTime.from(it).atZone(ZoneId.systemDefault()).toInstant() }
                }.getOrNull()
                if (parsed != null) return parsed
            }
        }
        // Fallback: pega só a parte da data antes da vírgula+hora ("24 ago 2026, 17:42" -> "24 ago 2026")
        val dateOnly = trimmed.substringBefore(",").trim()
        if (dateOnly != trimmed && dateOnly.isNotEmpty()) {
            val datePatterns = listOf("d MMM yyyy", "dd MMM yyyy", "MMM d, yyyy", "MMM dd, yyyy", "yyyy-MM-dd")
            for (locale in locales) {
                for (pattern in datePatterns) {
                    val parsed = runCatching {
                        DateTimeFormatterBuilder()
                            .parseCaseInsensitive()
                            .appendPattern(pattern)
                            .toFormatter(locale)
                            .parse(dateOnly)
                            .let { LocalDate.from(it).atStartOfDay(ZoneId.systemDefault()).toInstant() }
                    }.getOrNull()
                    if (parsed != null) return parsed
                }
            }
        }
        return null
    }

    private fun parseFlexibleNumber(value: String): Double? {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return null
        // Normaliza decimal pt-BR (1.234,56 ou 34,5) e ponto en-US.
        val normalized = when {
            trimmed.contains(',') && trimmed.contains('.') -> {
                // assume dot thousands, comma decimal (pt-BR) OR vice versa; pick last separator as decimal
                val lastComma = trimmed.lastIndexOf(',')
                val lastDot = trimmed.lastIndexOf('.')
                if (lastComma > lastDot) trimmed.replace(".", "").replace(',', '.')
                else trimmed.replace(",", "")
            }
            trimmed.contains(',') -> trimmed.replace(',', '.')
            else -> trimmed
        }
        return normalized.toDoubleOrNull()
    }

    private fun parseDurationSeconds(value: String): Long? {
        val trimmed = value.trim().lowercase(Locale.ROOT)
        if (trimmed.isEmpty()) return null
        trimmed.toLongOrNull()?.let { return it }
        val parts = trimmed.split(":").mapNotNull { it.toLongOrNull() }
        if (parts.size == 3) return parts[0] * 3600 + parts[1] * 60 + parts[2]
        if (parts.size == 2) return parts[0] * 60 + parts[1]
        var total = 0L
        var found = false
        Regex("(\\d+)\\s*h").find(trimmed)?.let { total += it.groupValues[1].toLong() * 3600; found = true }
        Regex("(\\d+)\\s*m").find(trimmed)?.let { total += it.groupValues[1].toLong() * 60; found = true }
        Regex("(\\d+)\\s*s").find(trimmed)?.let { total += it.groupValues[1].toLong(); found = true }
        return if (found) total else null
    }

    /** Hevy: duração em segundos inteiros (pode vir "1200" ou "20m"). */
    private fun parseHevyDurationSeconds(start: Instant, end: Instant?): Long? {
        if (end == null) return null
        val sec = java.time.Duration.between(start, end).seconds
        return if (sec > 0) sec else null
    }

    private fun skippedRowWarning(row: CsvImportRow, reason: String): String =
        "Linha ${row.lineNumber} ignorada: $reason."

    private class MutableSession(
        val date: LocalDate,
        val title: String,
        val startedAt: Long,
    ) {
        var notes: String = ""
        var durationSeconds: Long? = null
        val exercises = LinkedHashMap<String, MutableExercise>()
    }

    private class MutableExercise(
        val name: String,
        val order: Int,
    ) {
        val sets = mutableListOf<CsvSetDraft>()
    }
}
