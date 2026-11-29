package com.treinos.app.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private const val WINDOW_DAYS = 30L
private const val DAY_MILLIS = 24L * 60L * 60L * 1_000L
private const val MAX_EVENTS = 200

/**
 * H7-1: desfecho de uma geração, reduzido ao mínimo necessário para decidir se o
 * prompt/modelo ainda merece ajuste. Sem `deviceId`, sem prompt, sem resposta da
 * IA, sem URL e sem motivo textual — só origem, duração e quando aconteceu.
 */
@Serializable
data class GenerationOutcomeEvent(
    val occurredAt: Long,
    val source: String,
    val durationSeconds: Int,
)

/** Agregado exibido em Ajustes. Todos os números vêm só dos eventos locais. */
@Serializable
data class GenerationStatsSnapshot(
    val total: Int = 0,
    val ai: Int = 0,
    val fallback: Int = 0,
    val fallbackRatePercent: Int = 0,
    val medianSeconds: Int = 0,
    val p90Seconds: Int = 0,
) {
    companion object {
        val EMPTY = GenerationStatsSnapshot()
    }
}

/**
 * Estatística local da geração (H7-1).
 *
 * Janela deslizante de 30 dias e teto de 200 eventos: o arquivo de prefs não
 * cresce sem limite e nada sai do aparelho. JSON corrompido ou de versão
 * diferente devolve lista vazia em vez de quebrar a tela de Ajustes — o mesmo
 * padrão de tolerância do `PendingGenerationCodec`.
 */
object GenerationStats {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    /** Acrescenta um desfecho e devolve o JSON já podado. Evento inválido é ignorado. */
    fun add(raw: String?, event: GenerationOutcomeEvent, nowMillis: Long): String {
        val events = decode(raw, nowMillis).toMutableList()
        if (event.occurredAt in 0..nowMillis && event.durationSeconds >= 0) {
            events.add(event)
        }
        return encode(prune(events, nowMillis))
    }

    /** Agrega a janela atual: contagem, taxa de fallback e latência p50/p90. */
    fun snapshot(raw: String?, nowMillis: Long): GenerationStatsSnapshot {
        val events = prune(decode(raw, nowMillis), nowMillis).sortedBy { it.occurredAt }
        if (events.isEmpty()) return GenerationStatsSnapshot.EMPTY

        val durations = events.map { it.durationSeconds.toLong() }.sorted()
        val aiCount = events.count { it.source == "ai" }
        val fallbackCount = events.size - aiCount
        return GenerationStatsSnapshot(
            total = events.size,
            ai = aiCount,
            fallback = fallbackCount,
            fallbackRatePercent = ((fallbackCount * 100) + (events.size / 2)) / events.size,
            medianSeconds = percentile(durations, 50),
            p90Seconds = percentile(durations, 90),
        )
    }

    private fun decode(raw: String?, nowMillis: Long): List<GenerationOutcomeEvent> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            json.decodeFromString<List<GenerationOutcomeEvent>>(raw)
                .filter { it.occurredAt in 0..nowMillis && it.durationSeconds >= 0 }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encode(events: List<GenerationOutcomeEvent>): String =
        json.encodeToString(events)

    /** Mantém no máximo [MAX_EVENTS] eventos, sempre os mais recentes. */
    private fun prune(
        events: List<GenerationOutcomeEvent>,
        nowMillis: Long,
    ): List<GenerationOutcomeEvent> {
        val cutoff = nowMillis - WINDOW_DAYS * DAY_MILLIS
        return events.asSequence()
            .filter { it.occurredAt >= cutoff }
            .sortedByDescending { it.occurredAt }
            .take(MAX_EVENTS)
            .toList()
    }

    /** Percentil por rank mais próximo (nearest-rank), sobre lista já ordenada. */
    private fun percentile(sorted: List<Long>, percent: Int): Int {
        if (sorted.isEmpty()) return 0
        val rank = ((sorted.size.toLong() * percent + 99L) / 100L)
            .coerceIn(1L, sorted.size.toLong())
        return sorted[(rank - 1L).toInt()].toInt()
    }
}
