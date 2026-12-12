package com.treinos.app.data

/** Bloco de um plano de corrida criado no aparelho (H9-3). */
data class LocalRunBlock(
    val exerciseId: String,
    val name: String,
    val durationSeconds: Int? = null,
    val distanceMeters: Int? = null,
    val notes: String? = null,
)
