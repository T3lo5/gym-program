package com.treinos.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * H7-1: a estatística é pura — nenhum teste aqui toca Android, rede ou Room.
 * `now` é fixo para que janela, percentis e poda sejam determinísticos.
 */
class GenerationStatsTest {

    private val now = 1_800_000_000_000L
    private val day = 86_400_000L

    private fun event(
        source: String = "ai",
        seconds: Int = 12,
        daysAgo: Long = 0,
        at: Long = now - daysAgo * day,
    ) = GenerationOutcomeEvent(occurredAt = at, source = source, durationSeconds = seconds)

    @Test
    fun `sem eventos devolve agregado zerado`() {
        assertEquals(GenerationStatsSnapshot.EMPTY, GenerationStats.snapshot(null, now))
        assertEquals(GenerationStatsSnapshot.EMPTY, GenerationStats.snapshot("", now))
        assertEquals(GenerationStatsSnapshot.EMPTY, GenerationStats.snapshot("lixo", now))
    }

    @Test
    fun `um evento de IA conta como sucesso e latencia exata`() {
        val raw = GenerationStats.add(null, event(source = "ai", seconds = 42), now)
        val stats = GenerationStats.snapshot(raw, now)
        assertEquals(1, stats.total)
        assertEquals(1, stats.ai)
        assertEquals(0, stats.fallback)
        assertEquals(0, stats.fallbackRatePercent)
        assertEquals(42, stats.medianSeconds)
        assertEquals(42, stats.p90Seconds)
    }

    @Test
    fun `qualquer origem diferente de ai conta como fallback`() {
        val raw = GenerationStats.add(null, event(source = "local", seconds = 3), now)
        val stats = GenerationStats.snapshot(raw, now)
        assertEquals(0, stats.ai)
        assertEquals(1, stats.fallback)
        assertEquals(100, stats.fallbackRatePercent)
    }

    @Test
    fun `taxa de fallback arredonda para o inteiro mais proximo`() {
        var raw: String? = null
        repeat(2) { raw = GenerationStats.add(raw, event(source = "ai"), now) }
        raw = GenerationStats.add(raw, event(source = "unknown", seconds = 9), now)
        val stats = GenerationStats.snapshot(raw, now)
        assertEquals(3, stats.total)
        assertEquals(2, stats.ai)
        assertEquals(1, stats.fallback)
        assertEquals(33, stats.fallbackRatePercent)
    }

    @Test
    fun `percentis usam nearest rank sobre duracoes ordenadas`() {
        var raw: String? = null
        for (seconds in 10 downTo 1) {
            raw = GenerationStats.add(raw, event(seconds = seconds, at = now - seconds * 1_000L), now)
        }
        val stats = GenerationStats.snapshot(raw, now)
        assertEquals(10, stats.total)
        assertEquals(5, stats.medianSeconds)
        assertEquals(9, stats.p90Seconds)
    }

    @Test
    fun `eventos fora da janela de trinta dias sao descartados`() {
        var raw: String? = null
        raw = GenerationStats.add(raw, event(seconds = 1, daysAgo = 31), now)
        raw = GenerationStats.add(raw, event(seconds = 7, daysAgo = 2), now)
        val stats = GenerationStats.snapshot(raw, now)
        assertEquals(1, stats.total)
        assertEquals(7, stats.medianSeconds)
    }

    @Test
    fun `limite de duzentos eventos preserva os mais recentes`() {
        var raw: String? = null
        repeat(220) { index ->
            raw = GenerationStats.add(raw, event(seconds = index % 60, at = now - (220 - index) * 1_000L), now)
        }
        val stats = GenerationStats.snapshot(raw, now)
        assertEquals(200, stats.total)
        // Os 20 primeiros (seconds 0..19) caíram; o mais antigo sobrevivente é 20.
        assertTrue(stats.medianSeconds >= 20)
    }

    @Test
    fun `evento futuro e duracao negativa sao ignorados`() {
        var raw = GenerationStats.add(null, event(at = now + day), now)
        raw = GenerationStats.add(raw, event(seconds = -1), now)
        assertEquals(GenerationStatsSnapshot.EMPTY, GenerationStats.snapshot(raw, now))
    }

    @Test
    fun `json corrompido nao quebra a leitura e proximo evento e aceito`() {
        val recovered = GenerationStats.add("{ quebrado", event(seconds = 15), now)
        val stats = GenerationStats.snapshot(recovered, now)
        assertEquals(1, stats.total)
        assertEquals(15, stats.p90Seconds)
    }

    @Test
    fun `campos desconhecidos de versoes futuras sao tolerados`() {
        val raw = """[{"occurredAt":${now},"source":"ai","durationSeconds":8,"extra":"x"}]"""
        assertEquals(8, GenerationStats.snapshot(raw, now).medianSeconds)
    }
}
