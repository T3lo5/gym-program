package com.treinos.app.ui

import java.util.Locale

/**
 * Mapeamento dos slugs internos (exerciseId) para nomes amigáveis ao usuário.
 * Evita que identificadores técnicos (snake_case) vazem para a UI quando o
 * nome do exercício vier em branco ou vier salvo como o próprio slug (ex.:
 * planos gerados no fallback local / seed).
 */
private val EXERCISE_DISPLAY_NAMES: Map<String, String> = mapOf(
    "run_easy" to "Corrida leve",
    "run_walk" to "Caminhada e corrida",
    "run_interval" to "Intervalado de corrida",
    "run_long" to "Corrida longa",
    "running_easy" to "Corrida leve",
    "run_tempo" to "Corrida tempo",
    "bike_endurance" to "Bike endurance",
    "mobility_full" to "Mobilidade completa",
    "mobillity_full" to "Mobilidade completa",
    "mobility_quick" to "Mobilidade rápida",
    "mobillity_quick" to "Mobilidade rápida",
    "mobillity_full" to "Mobilidade completa",
    "mobillity_quick" to "Mobilidade rápida",
    "ankle_knee_activation" to "Ativação de tornozelo e joelho",
)

fun displayExerciseName(exerciseId: String, exerciseName: String): String {
    val name = exerciseName.trim()
    val id = exerciseId.trim()
    val leaked = name.isBlank() ||
        name.equals(id, ignoreCase = true) ||
        EXERCISE_DISPLAY_NAMES.containsKey(name) ||
        EXERCISE_DISPLAY_NAMES.containsKey(name.lowercase(Locale.ROOT))
    if (!leaked) return name
    return EXERCISE_DISPLAY_NAMES[id]
        ?: EXERCISE_DISPLAY_NAMES[id.lowercase(Locale.ROOT)]
        ?: EXERCISE_DISPLAY_NAMES[name]
        ?: EXERCISE_DISPLAY_NAMES[name.lowercase(Locale.ROOT)]
        ?: humanizeExerciseId(id.ifBlank { name })
}

/** Converte um slug técnico em rótulo legível como fallback (sem acento perfeito, mas humano). */
private fun humanizeExerciseId(exerciseId: String): String {
    val id = exerciseId.trim()
    if (id.isBlank()) return "Exercício"
    EXERCISE_DISPLAY_NAMES[id]?.let { return it }
    val clean = id.replace('_', ' ').replace('-', ' ').trim()
    if (clean.isBlank()) return "Exercício"
    return clean.replaceFirstChar {
        if (it.isLowerCase()) it.titlecase(Locale.forLanguageTag("pt-BR")) else it.toString()
    }
}
