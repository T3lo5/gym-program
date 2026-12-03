package com.treinos.app.ui

/**
 * Mapeamento dos slugs internos (exerciseId) para nomes amigáveis ao usuário.
 * Evita que identificadores técnicos (snake_case) vazem para a UI quando o
 * nome do exercício vier em branco (ex.: planos gerados no fallback local).
 */
private val EXERCISE_DISPLAY_NAMES: Map<String, String> = mapOf(
    "run_easy" to "Corrida leve",
    "run_walk" to "Caminhada e corrida",
    "run_interval" to "Corrida com intervalos",
    "run_tempo" to "Corrida em ritmo",
    "strength_core" to "Força e core",
    "strength_upper" to "Força de membros superiores",
    "strength_lower" to "Força de membros inferiores",
    "mobility_post_run" to "Pós-corrida",
    "hip-mobility-flow" to "Fluxo de mobilidade de quadril",
    "thoracic-spine-reset" to "Reset de coluna torácica",
    "ankle-knee-primer" to "Ativação de tornozelo e joelho",
)

fun displayExerciseName(exerciseId: String, exerciseName: String): String {
    if (exerciseName.isNotBlank()) return exerciseName
    return EXERCISE_DISPLAY_NAMES[exerciseId] ?: exerciseId
}
