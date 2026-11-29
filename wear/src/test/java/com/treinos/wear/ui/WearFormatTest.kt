package com.treinos.wear.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class WearFormatTest {

    private val ptBr = Locale("pt", "BR")

    @Test
    fun ultima_serie_completa() {
        assertEquals("55 kg × 10 reps", formatLastSet(55.0, 10, locale = ptBr))
    }

    @Test
    fun ultima_serie_somente_reps() {
        assertEquals("× 10 reps", formatLastSet(null, 10, locale = ptBr))
    }

    @Test
    fun ultima_serie_somente_carga() {
        assertEquals("55 kg ×", formatLastSet(55.0, null, locale = ptBr))
    }

    @Test
    fun carga_inteira_sem_decimais() {
        assertEquals("55 kg × 10 reps", formatLastSet(55.0, 10, locale = ptBr))
    }

    @Test
    fun carga_fracionaria_com_virgula() {
        assertEquals("52,5 kg × 8 reps", formatLastSet(52.5, 8, locale = ptBr))
    }

    @Test
    fun carga_fracionaria_segue_o_locale_da_interface() {
        assertEquals("52.5 kg × 8 reps", formatLastSet(52.5, 8, locale = Locale.US))
        assertEquals("52,5 kg × 8 reps", formatLastSet(52.5, 8, locale = ptBr))
    }

    @Test
    fun unidades_vem_dos_recursos() {
        assertEquals(
            "52,5 quilogramas × 8 repetições",
            formatLastSet(52.5, 8, unitKg = "quilogramas", unitReps = "repetições", locale = ptBr),
        )
    }

    @Test
    fun sem_nenhuma_ultima_serie_retorna_nulo() {
        assertNull(formatLastSet(null, null, locale = ptBr))
    }
}
