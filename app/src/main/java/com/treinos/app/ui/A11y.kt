package com.treinos.app.ui

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * H6-3: os templates de TalkBack vêm de `strings.xml`. Os valores padrão
 * abaixo existem só para os testes JVM legados (que chamam as funções puras
 * sem CompositionLocal); toda a UI passa [A11yTemplates] resolvido via
 * `stringResource`, então nenhuma descrição nasce em PT no caminho da tela.
 */
data class A11yTemplates(
    val exercise: String,
    val unnamed: String,
    val set: String,
    val reps: String,
    val kg: String,
    val rpe: String,
    val progress: String,
    val restState: String,
    val reviewDue: String,
    val reviewNext: String,
    val setCompleted: String,
) {
    companion object {
        // Compatibilidade dos testes puros; a UI nunca usa este default.
        val LEGACY_PT = A11yTemplates(
            exercise = "Exercício %1\$s",
            unnamed = "sem nome",
            set = "Série %1\$d%2\$s",
            reps = "%1\$d repetições",
            kg = "%1\$s quilos",
            rpe = "RPE %1\$s",
            progress = "%1\$d de %2\$d séries concluídas",
            restState = "Descanso: %1\$d segundos restantes de %2\$d",
            reviewDue = "Revisão atrasada desde %1\$s",
            reviewNext = "Próxima revisão em %1\$s",
            setCompleted = "concluída",
        )
    }
}

private val numberSymbols = DecimalFormatSymbols(Locale.forLanguageTag("pt-BR"))
private val numberFormat = DecimalFormat("0.#", numberSymbols)

fun formatA11yNumber(value: Double): String = numberFormat.format(value)

fun exerciseContentDescription(
    name: String,
    templates: A11yTemplates = A11yTemplates.LEGACY_PT,
): String {
    val label = name.trim().ifBlank { templates.unnamed }
    return String.format(templates.exercise, label)
}

fun setContentDescription(
    setNumber: Int,
    reps: Int?,
    weightKg: Double?,
    rpe: Double?,
    templates: A11yTemplates = A11yTemplates.LEGACY_PT,
    completed: Boolean = false,
): String {
    val parts = mutableListOf<String>()
    reps?.let { parts.add(String.format(templates.reps, it)) }
    weightKg?.let { parts.add(String.format(templates.kg, formatA11yNumber(it))) }
    rpe?.let { parts.add(String.format(templates.rpe, formatA11yNumber(it))) }
    val detail = if (parts.isEmpty()) {
        ""
    } else {
        ", " + parts.joinToString(", ") +
            if (completed) ", ${templates.setCompleted}" else ""
    }
    return String.format(templates.set, setNumber, detail)
}

fun progressStateDescription(
    completed: Int,
    planned: Int,
    templates: A11yTemplates = A11yTemplates.LEGACY_PT,
): String = String.format(templates.progress, completed, planned)

fun restStateDescription(
    remaining: Int,
    total: Int,
    templates: A11yTemplates = A11yTemplates.LEGACY_PT,
): String = String.format(templates.restState, remaining, total)

fun reviewStateDescription(
    dateLabel: String,
    due: Boolean,
    templates: A11yTemplates = A11yTemplates.LEGACY_PT,
): String = String.format(if (due) templates.reviewDue else templates.reviewNext, dateLabel)

fun timerShouldAnnounce(remaining: Int): Boolean = remaining in setOf(60, 30, 10, 0)

fun decorativeContentDescription(): String? = null
