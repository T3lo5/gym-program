package com.treinos.app.ui

/**
 * Mapeamento dos slugs internos (exerciseId) para nomes amigáveis ao usuário.
 * Evita que identificadores técnicos (snake_case) vazem para a UI quando o
 * nome do exercício vier em branco (ex.: planos gerados no fallback local).
 */
private val EXERCISE_DISPLAY_NAMES: Map<String, String> = mapOf(
    "run_easy" to "Corrida leve",
    "run_walk" to "Caminhada e corrida",
    "run_interval" to "Tiros / Ritmo forte",
    "run_tempo" to "Ritmo de prova",
    "run_long" to "Longão",
    "mobility_full" to "Corpo inteiro",
    "mobility_hips" to "Quadril e Lombar",
    "mobility_back" to "Costas e Postura",
    "mobility_post_run" to "Pós-corrida",
)

fun displayExerciseName(exerciseId: String, exerciseName: String): String {
    if (exerciseName.isNotBlank()) return exerciseName
    return EXERCISE_DISPLAY_NAMES[exerciseId] ?: exerciseId
}