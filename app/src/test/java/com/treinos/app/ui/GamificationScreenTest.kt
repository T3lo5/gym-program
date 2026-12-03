package com.treinos.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.treinos.app.ui.gamification.Badge
import com.treinos.app.ui.gamification.UserGamificationState
import com.treinos.app.ui.gamification.GamificationScreen
import com.treinos.app.ui.TreinosTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * H6-8: tela de progresso/gamificação — renderiza nível e XP.
 * Robolectric + Compose. A lógica de badges é coberta por GamificationEngineTest.
 */
@RunWith(RobolectricTestRunner::class)
class GamificationScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val estadoBase = UserGamificationState(
        level = 1,
        xp = 0,
        xpToNext = 100,
        badges = emptyList(),
        totalSessions = 0,
        currentStreak = 0,
        totalPrs = 0,
    )

    @Test
    fun tela_mostra_nivel_e_xp() {
        composeRule.setContent {
            TreinosTheme {
                GamificationScreen(state = estadoBase, onBack = {})
            }
        }

        composeRule.onNodeWithText("Nível 1 — Iniciante").assertIsDisplayed()
        composeRule.onNodeWithText("0 / 100 XP").assertIsDisplayed()
    }

    @Test
    fun tela_rola_ate_o_ultimo_badge_em_tela_baixa() {
        // H6-8: regressão do "congelamento" — num viewport baixo o último badge
        // só aparece se a coluna tiver verticalScroll de verdade.
        val badges = (1..8).map { index ->
            Badge(
                id = "badge_$index",
                title = "Conquista $index",
                description = "Descrição $index",
                icon = "fitness_center",
                xpReward = 50,
                color = 0xFF00C853.toInt(),
                unlocked = true,
                unlockedAt = null,
            )
        }
        composeRule.setContent {
            TreinosTheme {
                Box(modifier = Modifier.height(200.dp)) {
                    GamificationScreen(
                        state = estadoBase.copy(badges = badges),
                        onBack = {},
                    )
                }
            }
        }

        composeRule.onNodeWithText("Conquista 8").performScrollTo().assertIsDisplayed()
    }
}
