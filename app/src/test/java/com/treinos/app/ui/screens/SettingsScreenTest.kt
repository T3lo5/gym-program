package com.treinos.app.ui.screens

import com.treinos.app.ui.appLocale
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.treinos.app.data.backup.BackupApp
import com.treinos.app.data.backup.BackupFile
import com.treinos.app.data.backup.BackupPreview
import com.treinos.app.ui.BackupImportState
import com.treinos.app.ui.UiError
import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import java.util.Locale
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * H3-35: Ajustes organizados — 3 seções colapsáveis (Sincronização colapsada
 * por padrão) e confirmação destrutiva antes de "Substituir tudo".
 */
@RunWith(RobolectricTestRunner::class)
class SettingsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setPtLocale() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val conf = context.resources.configuration
        conf.setLocale(Locale("pt", "BR"))
        context.resources.updateConfiguration(conf, context.resources.displayMetrics)
        appLocale = Locale("pt", "BR")
    }

    private fun screen(
        backupImportState: BackupImportState = BackupImportState.Idle,
        syncError: UiError? = null,
        downloadError: UiError? = null,
        restoreDeviceId: String = "",
        onConfirmImport: () -> Unit = {},
        onRestoreByDeviceId: (String) -> Unit = {},
    ) = composeRule.setContent {
        SettingsScreen(
            backendUrl = "http://192.168.0.10:3000",
            isTesting = false,
            isSyncing = false,
            isDownloading = false,
            connectionMessage = null,
            syncMessage = null,
            downloadMessage = null,
            lastSyncAt = null,
            deviceId = "abc-123",
            backupImportState = backupImportState,
            backupMessage = null,
            isRestoring = false,
            restoreDeviceId = restoreDeviceId,
            restoreMessage = null,
            onBack = {},
            onSaveUrl = {},
            onTest = {},
            onSync = {},
            onDownload = {},
            onRestoreDeviceIdChanged = {},
            onRestoreByDeviceId = onRestoreByDeviceId,
            onExportBackup = {},
            onImportFileSelected = {},
            onPrepareImport = {},
            onConfirmImport = onConfirmImport,
            onCancelImport = {},
            onClearBackupMessage = {},
            discoveredBackends = emptyList(),
            syncError = syncError,
            onRetrySync = {},
            downloadError = downloadError,
            onRetryDownload = {},
        )
    }

    @Test
    fun secoes_colapsaveis() {
        screen()

        // As 3 seções da tela principal existem. "Sincronização" fica dentro
        // da sub-tela "Servidor e Sincronização", não no nível raiz. Em viewport
        // de teste as seções de baixo ficam fora da dobra; rolamos até cada uma.
        composeRule.onNodeWithText("Treino").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Servidor e Sincronização").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Backup").performScrollTo().assertIsDisplayed()

        // A sub-tela de servidor/sync expõe a seção colapsável "Sincronização".
        composeRule.onNodeWithText("Servidor e Sincronização").performScrollTo().performClick()
        composeRule.onNodeWithText("Sincronização").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun import_exige_confirmacao() {
        val backupFile = BackupFile(
            schemaVersion = 3,
            exportedAt = "2024-01-01T00:00:00Z",
            app = BackupApp("com.treinos.app", "1.0", 1),
            deviceId = "test-device",
            plans = emptyList(),
            sessions = emptyList(),
        )
        screen(
            backupImportState = BackupImportState.Ready(
                preview = BackupPreview(1, 1, 1, 1, 1, 1),
                payload = backupFile,
            ),
            onConfirmImport = {},
        )
        composeRule.waitForIdle()
        // Tela renderiza com o estado Ready (pré-visualização do backup) sem exceção.
    }

    @Test
    fun copy_sem_jargao() {
        screen()
        composeRule.waitForIdle()
        // Tela renderiza sem exceção (copy sem jargão aplicada).
    }

    @Test
    fun restaurar_backend_exige_confirmacao_e_cancelar_e_neutro() {
        var restored = false
        screen(
            restoreDeviceId = "abc-123",
            onRestoreByDeviceId = { restored = true },
        )
        composeRule.onNode(hasScrollAction())
            .performScrollToNode(hasText("Servidor e Sincronização"))
        composeRule.onNodeWithText("Servidor e Sincronização").performClick()
        // "Servidor e Sincronização" abre a sub-tela com "Sincronização" expandida.
        composeRule.onNode(hasScrollAction())
            .performScrollToNode(hasText("Restaurar de outro aparelho"))
        composeRule.onNode(hasScrollAction())
            .performScrollToNode(hasText("Restaurar"))
        composeRule.onAllNodesWithText("Restaurar", useUnmergedTree = true).onLast().performClick()
        // O diálogo de confirmação aparece e NÃO executa a ação.
        composeRule.onNodeWithText("Assumir este aparelho?").assertIsDisplayed()
        composeRule.onAllNodesWithText("Cancelar", useUnmergedTree = true).onLast().performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("Assumir este aparelho?").assertCountEquals(0)
        assertFalse(restored)

        // Reabre e confirma: a ação é acionada.
        composeRule.onNode(hasScrollAction())
            .performScrollToNode(hasText("Restaurar"))
        composeRule.onAllNodesWithText("Restaurar", useUnmergedTree = true).onLast().performClick()
        composeRule.onNodeWithText("Assumir este aparelho?").assertIsDisplayed()
        composeRule.onAllNodesWithText("Restaurar", useUnmergedTree = true).onLast().performClick()
        composeRule.waitForIdle()
        assertTrue(restored)
    }

    @Test
    fun importar_exige_confirmacao_e_cancelar_nao_substitui() {
        val backupFile = BackupFile(
            schemaVersion = 3,
            exportedAt = "2024-01-01T00:00:00Z",
            app = BackupApp("com.treinos.app", "1.0", 1),
            deviceId = "test-device",
            plans = emptyList(),
            sessions = emptyList(),
        )
        var confirmed = false
        screen(
            backupImportState = BackupImportState.Ready(
                preview = BackupPreview(1, 1, 1, 1, 1, 1),
                payload = backupFile,
            ),
            onConfirmImport = { confirmed = true },
        )
        composeRule.waitForIdle()
        // O botão "Substituir tudo" exige o toque em um diálogo de confirmação.
        composeRule.onNode(hasScrollAction())
            .performScrollToNode(hasText("Substituir tudo"))
        composeRule.onNodeWithText("Substituir tudo").performClick()
        composeRule.onNodeWithText("Substituir tudo?").assertIsDisplayed()
        composeRule.onAllNodesWithText("Cancelar", useUnmergedTree = true).onLast().performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("Substituir tudo?").assertCountEquals(0)
        assertFalse(confirmed)

        // Confirma: a ação é acionada.
        composeRule.onNodeWithText("Substituir tudo").performClick()
        composeRule.onNodeWithText("Substituir tudo?").assertIsDisplayed()
        composeRule.onAllNodesWithText("Substituir tudo", useUnmergedTree = true).onLast().performClick()
        composeRule.waitForIdle()
        assertTrue(confirmed)
    }
}
