package com.treinos.wear.ui

import com.treinos.protocol.WearWorkoutState

data class WearTimerState(
    val remainingSeconds: Int,
    val isRunning: Boolean,
    val connected: Boolean,
    /**
     * Chave do descanso sincronizado: "sessionId:exerciseIndex:setNumber:restRemainingSeconds:paused".
     * Nula quando o timer não está preso a um descanso (início, Skip, sessão finalizada).
     * H6-2: o estado de pausa entra na chave — retomar/estender troca a chave e
     * reinicia a contagem local sem duplicar nem continuar um tick congelado.
     */
    val restKey: String? = null,
    /** H6-2: pausa vinda do celular congela o tick local. */
    val paused: Boolean = false,
    /** H6-2: evento de fim — consumido uma vez pelo Activity para háptico/anúncio. */
    val restJustFinished: Boolean = false,
)

sealed interface WearTimerAction {
    object Tick : WearTimerAction
    data class Reset(val seconds: Int) : WearTimerAction
    object Skip : WearTimerAction
    data class SetConnection(val connected: Boolean) : WearTimerAction
    /** H6-2: pausa/retomada vindas do estado publicado pelo celular. */
    data class SetPaused(val paused: Boolean) : WearTimerAction
    /** H6-2: limpa o evento depois de anunciado. */
    object ConsumeRestFinished : WearTimerAction
}

object WearTimer {
    fun reduce(state: WearTimerState, action: WearTimerAction): WearTimerState {
        return when (action) {
            is WearTimerAction.Tick -> {
                if (!state.isRunning || state.paused) state
                else {
                    val novo = state.remainingSeconds - 1
                    if (novo <= 0) {
                        state.copy(remainingSeconds = 0, isRunning = false, restJustFinished = true)
                    } else {
                        state.copy(remainingSeconds = novo)
                    }
                }
            }
            is WearTimerAction.Reset -> state.copy(
                remainingSeconds = action.seconds.coerceAtLeast(0),
                isRunning = action.seconds > 0,
                paused = false,
                restJustFinished = false,
            )
            WearTimerAction.Skip -> state.copy(
                remainingSeconds = 0,
                isRunning = false,
                paused = false,
                restJustFinished = false,
            )
            is WearTimerAction.SetConnection -> state.copy(connected = action.connected)
            is WearTimerAction.SetPaused -> state.copy(
                paused = action.paused,
                isRunning = !action.paused && state.remainingSeconds > 0 && state.restKey != null,
            )
            WearTimerAction.ConsumeRestFinished -> state.copy(restJustFinished = false)
        }
    }

    /**
     * Decide Reset/Skip a partir de um `WearWorkoutState` novo, usando a regra de
     * sincronização do spec H3-18 estendida pela H6-2:
     *
     * - `restPaused = true` com restante > 0 → congela no valor recebido;
     * - restante > 0 e chave diferente (inclui a troca de pausa) → Reset;
     * - restante > 0 e chave igual → nada;
     * - restante nulo/0 com timer rodando → Skip (acabou ou foi pulado no celular).
     */
    fun syncFromState(
        state: WearTimerState,
        incoming: WearWorkoutState?,
    ): WearTimerState {
        if (incoming == null) return state
        val rest = incoming.restRemainingSeconds ?: 0
        val newKey = if (rest > 0) restKeyFor(incoming) else null
        return when {
            incoming.restPaused && rest > 0 -> {
                reduce(state, WearTimerAction.SetPaused(paused = true))
                    .copy(remainingSeconds = rest, restKey = newKey)
            }
            rest > 0 && newKey != state.restKey -> {
                reduce(state, WearTimerAction.Reset(rest)).copy(restKey = newKey)
            }
            rest > 0 -> state
            state.isRunning -> reduce(state, WearTimerAction.Skip).copy(restKey = null)
            else -> state
        }
    }

    /**
     * Chave do descanso: "sessionId:exerciseIndex:setNumber:restRemainingSeconds:paused".
     * `setNumber` muda a cada série logada, então dois descansos consecutivos com a
     * mesma duração reiniciam corretamente; `paused` distingue congelar de retomar.
     */
    fun restKeyFor(state: WearWorkoutState): String =
        "${state.sessionId}:${state.exerciseIndex}:${state.setNumber}:${state.restRemainingSeconds}:${state.restPaused}"
}
