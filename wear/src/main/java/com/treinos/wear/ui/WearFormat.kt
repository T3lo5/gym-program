package com.treinos.wear.ui

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

/**
 * H6-3: formatação do pulso segue o locale da interface. A unidade vem de
 * recursos (`unit_kg`/`unit_reps`) — nada de "kg" fixo no código.
 */
fun formatLastSet(
    weightKg: Double?,
    reps: Int?,
    unitKg: String = "kg",
    unitReps: String = "reps",
    locale: Locale = Locale.getDefault(),
): String? {
    if (weightKg == null && reps == null) return null
    val peso = weightKg?.let { formatWeightKg(it, unitKg, locale) }
    val repeticoes = reps?.let { "× $it $unitReps" }
    return when {
        peso != null && repeticoes != null -> "$peso $repeticoes"
        peso != null -> "$peso ×"
        else -> repeticoes
    }
}

fun formatWeightKg(
    weightKg: Double,
    unitKg: String = "kg",
    locale: Locale = Locale.getDefault(),
): String {
    // `trimEnd` cobre tanto '.' (locale ponto) quanto ',' (locale vírgula):
    // sem a vírgula, "55,0" viraria "55," e apareceria na tela do pulso.
    val texto = String.format(locale, "%.1f", weightKg)
        .trimEnd('0', '.', ',')
    return "$texto $unitKg"
}
