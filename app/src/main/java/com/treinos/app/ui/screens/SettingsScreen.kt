package com.treinos.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import androidx.compose.material3.LinearProgressIndicator
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.treinos.app.R
import com.treinos.app.data.backup.BackupPreview
import com.treinos.app.data.csv.CsvImportState
import com.treinos.app.data.importers.GpxTcxImportState
import com.treinos.app.data.discovery.DiscoveredBackend
import com.treinos.app.data.GenerationStatsSnapshot
import com.treinos.app.data.remote.BackendDiagnosticsDto
import com.treinos.app.data.health.HealthConnectAvailability
import com.treinos.app.ui.TreinosSpacing
import com.treinos.app.ui.AppViewModel
import com.treinos.app.ui.BackupImportState
import com.treinos.app.ui.HealthConnectUiState
import com.treinos.app.ui.UiError
import com.treinos.app.ui.components.BusyButton
import com.treinos.app.ui.components.ConfirmationDialog
import com.treinos.app.ui.components.ErrorState
import com.treinos.app.ui.components.ScreenTopBar
import com.treinos.app.ui.components.StatusText
import com.treinos.app.ui.components.TreinosCard
import com.treinos.app.ui.components.statusIsSuccess
import com.treinos.app.ui.formatDateTime
import com.treinos.app.ui.formatIsoDateTime
import com.treinos.app.ui.formatKg
import com.treinos.app.ui.formatSteps
import com.treinos.app.updater.UpdateState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    backendUrl: String,
    useRemoteBackend: Boolean = false,
    remoteBackendUrl: String = "",
    apiToken: String = "",
    diagnostics: BackendDiagnosticsDto? = null,
    isLoadingDiagnostics: Boolean = false,
    diagnosticsMessage: String? = null,
    onRefreshDiagnostics: () -> Unit = {},
    // H7-1: observabilidade local da geração (sem rede, sem ID, sem prompt).
    generationStats: GenerationStatsSnapshot = GenerationStatsSnapshot.EMPTY,
    syncSpaceId: String? = null,
    syncSecret: String? = null,
    syncJoined: Boolean = false,
    syncSpaceMessage: String? = null,
    onCreateSyncSpace: () -> Unit = {},
    onJoinSyncSpace: (String, String) -> Unit = { _, _ -> },
    onRevokeSyncSpace: () -> Unit = {},
    isTesting: Boolean,
    isSyncing: Boolean,
    isDownloading: Boolean,
    connectionMessage: String?,
    syncMessage: String?,
    downloadMessage: String?,
    lastSyncAt: String?,
    deviceId: String,
    backupImportState: BackupImportState,
    backupMessage: String?,
    isRestoring: Boolean,
    restoreDeviceId: String,
    restoreMessage: String?,
    onBack: () -> Unit,
    onSaveUrl: (String) -> Unit,
    onSaveRemote: (Boolean, String, String) -> Unit = { _, _, _ -> },
    onTest: () -> Unit,
    onSync: () -> Unit,
    onDownload: () -> Unit,
    onRestoreDeviceIdChanged: (String) -> Unit,
    onRestoreByDeviceId: (String) -> Unit,
    onExportBackup: () -> Unit,
    onImportFileSelected: () -> Unit,
    onPrepareImport: (String) -> Unit,
    onConfirmImport: () -> Unit,
    onCancelImport: () -> Unit,
    onClearBackupMessage: () -> Unit,
    // H4-7: exportar CSV e importar de Strong/Hevy.
    csvImportState: CsvImportState = CsvImportState.Idle,
    csvMessage: String? = null,
    onExportCsv: () -> Unit = {},
    onExportHevyCsv: () -> Unit = {},
    onImportCsvFileSelected: () -> Unit = {},
    onConfirmCsvImport: () -> Unit = {},
    onCancelCsvImport: () -> Unit = {},
    onClearCsvMessage: () -> Unit = {},
    // H9-2: import GPX/TCX.
    gpxTcxImportState: GpxTcxImportState = GpxTcxImportState.Idle,
    gpxTcxMessage: String? = null,
    onImportGpxTcxFileSelected: () -> Unit = {},
    onConfirmGpxTcxImport: () -> Unit = {},
    onCancelGpxTcxImport: () -> Unit = {},
    onClearGpxTcxMessage: () -> Unit = {},
    // H3-9: backup automático local (SAF + WorkManager).
    autoBackupEnabled: Boolean = false,
    autoBackupDestination: String? = null,
    autoBackupLastStatus: String? = null,
    autoBackupLastError: String? = null,
    onAutoBackupEnabledChanged: (Boolean) -> Unit = {},
    onChooseAutoBackupFolder: () -> Unit = {},
    onRunAutoBackupNow: () -> Unit = {},
    onClearAutoBackupError: () -> Unit = {},
    isUpdatingCatalog: Boolean = false,
    catalogMessage: String? = null,
    onUpdateCatalog: () -> Unit = {},
    onClearCatalogMessage: () -> Unit = {},
    discoveredBackends: List<DiscoveredBackend> = emptyList(),
    isDiscovering: Boolean = false,
    isConnectingBackend: Boolean = false,
    discoveryMessage: String? = null,
    onSearchBackends: () -> Unit = {},
    onStopSearch: () -> Unit = {},
    onConnectBackend: (DiscoveredBackend) -> Unit = {},
    onClearDiscoveryMessage: () -> Unit = {},
    // H3-29: erro persistente com "Tentar de novo" para envio e download.
    syncError: UiError? = null,
    onRetrySync: () -> Unit = {},
    downloadError: UiError? = null,
    onRetryDownload: () -> Unit = {},
    // H3-51: atualização in-app via GitHub Releases (checagem sob demanda).
    updateState: UpdateState = UpdateState.Idle,
    onCheckUpdateOnOpen: () -> Unit = {},
    onCheckForUpdate: () -> Unit = {},
    onDownloadUpdate: () -> Unit = {},
    onClearUpdateMessage: () -> Unit = {},
    // H4-8: card "Peso e medidas" abrindo a tela dedicada.
    onOpenMeasurements: () -> Unit = {},
    // H4-9: integração com o Health Connect (escrever treino, ler peso/passos).
    healthConnectState: HealthConnectUiState = HealthConnectUiState(),
    healthConnectMessage: String? = null,
    onRequestHealthPermissions: () -> Unit = {},
    onSyncHealth: () -> Unit = {},
    onOpenHealthConnectSettings: () -> Unit = {},
    onOpenHealthConnectStore: () -> Unit = {},
    // Permissões pedidas em tela (notificações e apps desconhecidos; Health
    // Connect tem seção própria).
    permissions: AppViewModel.PermissionsUiState = AppViewModel.PermissionsUiState(),
    onRequestNotifications: () -> Unit = {},
    onRequestInstallPackages: () -> Unit = {},
    // Correção do canal wear: sincronização manual com o relógio pareado.
    watchSyncMessage: String? = null,
    onSyncWatch: () -> Unit = {},
    onClearWatchSyncMessage: () -> Unit = {},
    // H6-7: estado e callback do toggle "Usar cores do sistema".
    useDynamicColor: Boolean = false,
    onDynamicColorChanged: (Boolean) -> Unit = {},
    // Lembrete de treino (notificação local).
    workoutReminderEnabled: Boolean = false,
    workoutReminderHour: Int = 18,
    workoutReminderMinute: Int = 0,
    workoutReminderLastNotifiedDate: String? = null,
    workoutReminderPermissionGranted: Boolean = true,
    onWorkoutReminderChanged: (Boolean, Int, Int) -> Unit = { _, _, _ -> },
    onRequestNotificationPermission: () -> Unit = {},
) {
    var url by remember(backendUrl) { mutableStateOf(backendUrl) }
    val clipboard = LocalClipboardManager.current
    var remoteEnabled by remember(useRemoteBackend) { mutableStateOf(useRemoteBackend) }
    var remoteUrl by remember(remoteBackendUrl) { mutableStateOf(remoteBackendUrl) }
    var remoteToken by remember(apiToken) { mutableStateOf(apiToken) }
    var joinSpaceId by remember(syncSpaceId) { mutableStateOf(syncSpaceId.orEmpty()) }
    var joinSecret by remember(syncSecret) { mutableStateOf(syncSecret.orEmpty()) }
    var showDownloadConfirm by remember { mutableStateOf(false) }
    var showRestoreConfirm by remember { mutableStateOf(false) }
    var showReplaceConfirm by remember { mutableStateOf(false) }
    var hasSearched by remember { mutableStateOf(false) }
    // H3-35: seções colapsáveis. Na sub-tela "Servidor e Sincronização",
    // "Sincronização" inicia expandida.
    var treinoExpanded by remember { mutableStateOf(true) }
    var syncExpanded by remember { mutableStateOf(true) }
    var backupExpanded by remember { mutableStateOf(true) }
    // H3-51: seção de atualização inicia colapsada; expande sozinha quando a
    // checagem automática encontra uma versão nova.
    var updateExpanded by remember { mutableStateOf(false) }
    // H4-9: seção Health Connect inicia colapsada.
    var healthExpanded by remember { mutableStateOf(false) }
    // Sub-tela "Servidor e Sincronização": quando true, exibe apenas as
    // seções de servidor/backend/sync em tela cheia com botão de voltar.
    var showServerSync by remember { mutableStateOf(false) }
    // Permissões em tela: seção inicia expandida quando algo falta.
    var permissionsExpanded by remember(permissions) {
        mutableStateOf(permissions.notificationsMissing || permissions.installMissing)
    }
    var reminderEnabledLocal by remember(workoutReminderEnabled) { mutableStateOf(workoutReminderEnabled) }
    var reminderHour by remember(workoutReminderHour) { mutableIntStateOf(workoutReminderHour) }
    var reminderMinute by remember(workoutReminderMinute) { mutableIntStateOf(workoutReminderMinute) }
    var showReminderTimeDialog by remember { mutableStateOf(false) }

    // H3-51: checagem sob demanda — uma vez por processo ao abrir Ajustes;
    // nunca polling. O botão manual repete a checagem quando o usuário quiser.
    LaunchedEffect(Unit) { onCheckUpdateOnOpen() }
    LaunchedEffect(updateState) {
        if (updateState is UpdateState.Available) updateExpanded = true
    }

    if (showDownloadConfirm) {
        ConfirmationDialog(
            visible = true,
            onDismiss = { showDownloadConfirm = false },
            onConfirm = onDownload,
            title = stringResource(R.string.settings_dialog_replace_title),
            message = stringResource(R.string.settings_dialog_replace_body),
            confirmLabel = stringResource(R.string.settings_btn_restore_action),
            isDestructive = true,
        )
    }

    if (showRestoreConfirm) {
        ConfirmationDialog(
            visible = true,
            onDismiss = { showRestoreConfirm = false },
            onConfirm = { onRestoreByDeviceId(restoreDeviceId) },
            title = stringResource(R.string.settings_dialog_restore_title),
            message = stringResource(R.string.settings_dialog_restore_body, restoreDeviceId),
            confirmLabel = stringResource(R.string.settings_btn_restore_action),
            isDestructive = true,
        )
    }

    // H3-35: confirmação destrutiva antes de qualquer escrita no import.
    if (showReplaceConfirm) {
        ConfirmationDialog(
            visible = true,
            onDismiss = { showReplaceConfirm = false },
            onConfirm = onConfirmImport,
            title = stringResource(R.string.settings_dialog_replace_all_title),
            message = stringResource(R.string.settings_dialog_replace_all_body),
            confirmLabel = stringResource(R.string.settings_btn_replace_all),
            isDestructive = true,
        )
    }

    Scaffold(
        topBar = {
            ScreenTopBar(
                title = if (showServerSync) "Servidor e Sincronização" else stringResource(R.string.screen_settings),
                onBack = { if (showServerSync) showServerSync = false else onBack() },
                showBack = showServerSync,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = TreinosSpacing.spaceM, vertical = TreinosSpacing.spaceXs),
            verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
        ) {
            if (!showServerSync) {
            // Entrada para a sub-tela "Servidor e Sincronização".
            TreinosCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showServerSync = true; syncExpanded = true },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(TreinosSpacing.spaceL),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(TreinosSpacing.space2xs)) {
                        Text(
                            text = "Servidor e Sincronização",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Backend, diagnóstico, sync e descoberta",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowRight,
                        contentDescription = null,
                    )
                }
            }

            // H3-35: seção Treino (catálogo de exercícios).
            CollapsibleSection(
                title = stringResource(R.string.settings_section_training),
                expanded = treinoExpanded,
                onToggle = { treinoExpanded = it },
            ) {
                TreinosCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(TreinosSpacing.spaceL),
                        verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_catalog),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.settings_catalog_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (isUpdatingCatalog) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        catalogMessage?.let {
                            StatusText(text = it, isSuccess = statusIsSuccess(it), announce = true)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs)) {
                            Button(
                                onClick = onUpdateCatalog,
                                enabled = !isUpdatingCatalog,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text(
                                    if (isUpdatingCatalog) stringResource(R.string.settings_catalog_updating)
                                    else stringResource(R.string.settings_btn_update_catalog)
                                )
                            }
                            TextButton(onClick = onClearCatalogMessage, modifier = Modifier.minimumInteractiveComponentSize()) {
                                Text(stringResource(R.string.settings_btn_clear))
                            }
                        }
                    }
                }

                // H4-8: card "Peso e medidas" abrindo a tela dedicada.
                TreinosCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenMeasurements),
                ) {
                    Column(
                        modifier = Modifier.padding(TreinosSpacing.spaceL),
                        verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_measurements_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.settings_measurements_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onOpenMeasurements,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Text(stringResource(R.string.settings_measurements_open))
                        }
                    }
                }
            }

            }

            // H3-35: seção Sincronização — colapsada por padrão.
            if (showServerSync) {
            CollapsibleSection(
                title = stringResource(R.string.settings_section_sync),
                expanded = syncExpanded,
                onToggle = { syncExpanded = it },
            ) {
                TreinosCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(TreinosSpacing.spaceL),
                        verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_server_desc),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.settings_server_url_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = url,
                            onValueChange = { url = it },
                            label = { Text(stringResource(R.string.settings_label_server_url)) },
                            supportingText = { Text(stringResource(R.string.settings_server_url_ex)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { onSaveUrl(url) }),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = { onSaveUrl(url) },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                            ) {
                                Text(stringResource(R.string.settings_btn_save))
                            }
                            BusyButton(
                                busy = isTesting,
                                idleText = stringResource(R.string.settings_btn_test),
                                busyText = stringResource(R.string.settings_btn_testing),
                                onClick = {
                                    onSaveUrl(url)
                                    onTest()
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        connectionMessage?.let {
                            StatusText(text = it, isSuccess = statusIsSuccess(it), announce = true)
                        }
                        Text(
                            text = stringResource(R.string.settings_device_id, deviceId),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                TreinosCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(TreinosSpacing.spaceL),
                        verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
                    ) {
                        // Correção do "pedir no relógio e nada acontece": o
                        // celular publica estado/snapshot ao pulso sob demanda.
                        Text(
                            text = stringResource(R.string.settings_watch_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.settings_watch_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        watchSyncMessage?.let {
                            StatusText(text = it, isSuccess = statusIsSuccess(it), announce = true)
                        }
                        OutlinedButton(
                            onClick = {
                                onClearWatchSyncMessage()
                                onSyncWatch()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize(),
                        ) {
                            Text(stringResource(R.string.settings_btn_sync_watch))
                        }
                    }
                }

                TreinosCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(TreinosSpacing.spaceL),
                        verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_sync_space_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.settings_sync_space_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        syncSpaceMessage?.let {
                            StatusText(text = it, isSuccess = statusIsSuccess(it), announce = true)
                        }
                        if (syncJoined) {
                            Text(
                                text = "Espaço: ${syncSpaceId.orEmpty()}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                            )
                            Text(
                                text = "Segredo: ${syncSecret.orEmpty()}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                        OutlinedTextField(
                            value = joinSpaceId,
                            onValueChange = { joinSpaceId = it },
                            label = { Text(stringResource(R.string.settings_sync_space_id_label)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = joinSecret,
                            onValueChange = { joinSecret = it },
                            label = { Text(stringResource(R.string.settings_sync_space_secret_label)) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (!syncJoined) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedButton(
                                    onClick = onCreateSyncSpace,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(stringResource(R.string.settings_sync_space_create))
                                }
                                OutlinedButton(
                                    onClick = { onJoinSyncSpace(joinSpaceId, joinSecret) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(stringResource(R.string.settings_sync_space_join))
                                }
                            }
                        } else {
                            OutlinedButton(
                                onClick = onRevokeSyncSpace,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(stringResource(R.string.settings_sync_space_revoke))
                            }
                        }
                    }
                }

                TreinosCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(TreinosSpacing.spaceL),
                        verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_diagnostics_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.settings_diagnostics_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        diagnosticsMessage?.let {
                            StatusText(text = it, isSuccess = false, announce = true)
                        }
                        diagnostics?.let { report ->
                            val yes = stringResource(R.string.settings_yes)
                            val no = stringResource(R.string.settings_no)
                            Text(stringResource(
                                R.string.settings_diagnostics_status,
                                report.status,
                            ))
                            Text(stringResource(
                                R.string.settings_diagnostics_catalog,
                                if (report.catalogLoaded) yes else no,
                            ))
                            Text(stringResource(
                                R.string.settings_diagnostics_database,
                                if (report.databaseWritable) yes else no,
                            ))
                            Text(stringResource(
                                R.string.settings_diagnostics_generation,
                                report.generation.pending,
                                report.generation.running,
                                report.generation.failed24h,
                            ))
                            val lastAccepted = report.sync.lastAcceptedAt ?: "—"
                            Text(stringResource(
                                R.string.settings_diagnostics_sync,
                                report.sync.mutations24h,
                                lastAccepted,
                            ))
                            val text = buildString {
                                append("status=").append(report.status).append('\n')
                                append("catalogLoaded=").append(report.catalogLoaded).append('\n')
                                append("databaseWritable=").append(report.databaseWritable).append('\n')
                                append("generation.pending=").append(report.generation.pending).append('\n')
                                append("generation.running=").append(report.generation.running).append('\n')
                                append("generation.failed24h=").append(report.generation.failed24h).append('\n')
                                append("sync.mutations24h=").append(report.sync.mutations24h)
                            }
                            OutlinedButton(
                                onClick = { clipboard.setText(AnnotatedString(text)) },
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                            ) {
                                Text(stringResource(R.string.settings_diagnostics_copy))
                            }
                        }
                        BusyButton(
                            busy = isLoadingDiagnostics,
                            idleText = stringResource(R.string.settings_diagnostics_refresh),
                            busyText = stringResource(R.string.settings_diagnostics_refresh),
                            onClick = onRefreshDiagnostics,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // H7-1: observabilidade local — só números agregados, gerados no
                // aparelho. Nada aqui consulta backend nem envia telemetria.
                TreinosCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(TreinosSpacing.spaceL),
                        verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_gen_stats_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.settings_gen_stats_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(
                                R.string.settings_gen_stats_counts,
                                generationStats.total,
                                generationStats.ai,
                                generationStats.fallback,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(
                                R.string.settings_gen_stats_rate,
                                generationStats.fallbackRatePercent,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(
                                R.string.settings_gen_stats_latency,
                                generationStats.medianSeconds,
                                generationStats.p90Seconds,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.settings_gen_stats_privacy),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                TreinosCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(TreinosSpacing.spaceL),
                        verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.settings_remote_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Switch(
                                checked = remoteEnabled,
                                onCheckedChange = {
                                    remoteEnabled = it
                                    onSaveRemote(it, remoteUrl, remoteToken)
                                },
                            )
                        }
                        Text(
                            text = stringResource(R.string.settings_remote_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = remoteUrl,
                            onValueChange = { remoteUrl = it },
                            label = { Text(stringResource(R.string.settings_remote_url_label)) },
                            supportingText = { Text(stringResource(R.string.settings_remote_url_hint)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = remoteToken,
                            onValueChange = { remoteToken = it },
                            label = { Text(stringResource(R.string.settings_remote_token_label)) },
                            supportingText = { Text(stringResource(R.string.settings_remote_token_hint)) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedButton(
                            onClick = { onSaveRemote(remoteEnabled, remoteUrl, remoteToken) },
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                        ) {
                            Text(stringResource(R.string.settings_remote_save))
                        }
                    }
                }

                TreinosCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(TreinosSpacing.spaceL),
                        verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_section_local),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.settings_local_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = {
                                if (isDiscovering) {
                                    onStopSearch()
                                } else {
                                    hasSearched = true
                                    onClearDiscoveryMessage()
                                    onSearchBackends()
                                }
                            },
                            enabled = !isConnectingBackend,
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (isDiscovering) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(TreinosSpacing.spaceM),
                                        strokeWidth = 2.dp,
                                    )
                                    Text(stringResource(R.string.settings_btn_searching))
                                } else {
                                    Text(stringResource(R.string.settings_btn_search))
                                }
                            }
                        }

                        if (discoveredBackends.isEmpty() && hasSearched && !isDiscovering) {
                            Text(
                                text = stringResource(R.string.settings_no_server),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        discoveredBackends.forEach { backend ->
                            val isConnected = backendUrl == backend.url
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(backend.name, style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        text = backend.endpoint,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (!backend.isVersionKnown) {
                                        Text(
                                            text = stringResource(R.string.settings_server_version_unknown),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.tertiary,
                                        )
                                    }
                                }
                                if (isConnected) {
                                    Text(
                                            text = stringResource(R.string.settings_server_connected),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                    )
                                } else {
                                    BusyButton(
                                        busy = isConnectingBackend,
                                        idleText = stringResource(R.string.settings_btn_connect),
                                        busyText = stringResource(R.string.settings_btn_connecting),
                                        onClick = { onConnectBackend(backend) },
                                        enabled = !isDiscovering,
                                    )
                                }
                            }
                        }

                        discoveryMessage?.let {
                            StatusText(text = it, isSuccess = statusIsSuccess(it), announce = true)
                        }
                    }
                }

                TreinosCard(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(TreinosSpacing.spaceL),
                        verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_btn_sync),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            text = stringResource(R.string.settings_sync_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            text = stringResource(
                                R.string.settings_last_upload,
                                formatIsoDateTime(lastSyncAt) ?: stringResource(R.string.settings_upload_never),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        BusyButton(
                            busy = isSyncing,
                            idleText = stringResource(R.string.settings_btn_send),
                            busyText = stringResource(R.string.settings_btn_sending),
                            onClick = onSync,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        syncMessage?.let {
                            StatusText(text = it, isSuccess = statusIsSuccess(it), announce = true)
                        }
                        // H3-29: erro persiste com "Tentar de novo" — não é snackbar.
                        syncError?.let { uiError ->
                            ErrorState(
                                title = uiError.title,
                                message = uiError.message,
                                onRetry = if (uiError.retryLabel != null) onRetrySync else null,
                            )
                        }
                        BusyButton(
                            busy = isDownloading,
                            idleText = stringResource(R.string.settings_btn_restore),
                            busyText = stringResource(R.string.settings_btn_restoring),
                            onClick = { showDownloadConfirm = true },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        downloadMessage?.let {
                            StatusText(text = it, isSuccess = statusIsSuccess(it), announce = true)
                        }
                        // H3-29: erro persiste com "Tentar de novo" — não é snackbar.
                        downloadError?.let { uiError ->
                            ErrorState(
                                title = uiError.title,
                                message = uiError.message,
                                onRetry = if (uiError.retryLabel != null) onRetryDownload else null,
                            )
                        }
                    }
                }

                TreinosCard(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(TreinosSpacing.spaceL),
                        verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_section_restore_device),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                        Text(
                            text = stringResource(R.string.settings_restore_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                        OutlinedTextField(
                            value = restoreDeviceId,
                            onValueChange = onRestoreDeviceIdChanged,
                            label = { Text(stringResource(R.string.settings_label_other_code)) },
                            supportingText = {
                                Text(
                                    if (restoreDeviceId.isBlank()) {
                                        stringResource(R.string.settings_support_required)
                                    } else {
                                        stringResource(R.string.settings_support_ready)
                                    }
                                )
                            },
                            isError = restoreDeviceId.isBlank() && restoreMessage != null,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = {
                                if (restoreDeviceId.isNotBlank()) showRestoreConfirm = true
                            }),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        BusyButton(
                            busy = isRestoring,
                            idleText = stringResource(R.string.settings_btn_restore_device),
                            busyText = stringResource(R.string.settings_btn_restoring_device),
                            onClick = { showRestoreConfirm = true },
                            enabled = restoreDeviceId.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        restoreMessage?.let {
                            StatusText(text = it, isSuccess = statusIsSuccess(it), announce = true)
                        }
                    }
                }
            }
            }

            // H3-35: seção Backup (exportar/importar/restaurar por deviceId).
            if (!showServerSync) {
            CollapsibleSection(
                title = stringResource(R.string.settings_section_backup),
                expanded = backupExpanded,
                onToggle = { backupExpanded = it },
            ) {
                TreinosCard(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(TreinosSpacing.spaceL),
                        verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.settings_backup_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = stringResource(R.string.settings_backup_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
                        ) {
                            BusyButton(
                                busy = backupImportState is BackupImportState.Importing,
                                idleText = stringResource(R.string.settings_btn_export),
                                busyText = stringResource(R.string.settings_btn_exporting),
                                onClick = onExportBackup,
                                modifier = Modifier.weight(1f),
                            )
                            BusyButton(
                                busy = backupImportState is BackupImportState.Importing,
                                idleText = stringResource(R.string.settings_btn_import),
                                busyText = stringResource(R.string.settings_btn_importing),
                                onClick = onImportFileSelected,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        when (val state = backupImportState) {
                            is BackupImportState.Ready -> {
                                Text(
                                    text = stringResource(
                                        R.string.settings_backup_preview,
                                        state.preview.plans,
                                        state.preview.days,
                                        state.preview.planExercises,
                                        state.preview.sessions,
                                        state.preview.sessionExercises,
                                        state.preview.setLogs,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
                                ) {
                                    Button(
                                        onClick = { showReplaceConfirm = true },
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                    ) {
                                        Text(stringResource(R.string.settings_btn_replace_all))
                                    }
                                    OutlinedButton(
                                        onClick = onCancelImport,
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                    ) {
                                        Text(stringResource(R.string.common_cancel))
                                    }
                                }
                            }
                            is BackupImportState.Error -> {
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                OutlinedButton(
                                    onClick = onClearBackupMessage,
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                                ) {
                                    Text(stringResource(R.string.settings_btn_dismiss))
                                }
                            }
                            // H3-8: importar de um provedor remoto (Drive,
                            // OneDrive, Dropbox) baixa o arquivo durante a
                            // leitura — mostrar o estado em vez de parecer
                            // travada, antes da pré-visualização existir.
                            is BackupImportState.Reading -> {
                                Text(
                                    text = stringResource(R.string.settings_backup_reading),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            else -> { }
                        }

                        backupMessage?.let {
                            StatusText(text = it, isSuccess = statusIsSuccess(it), announce = true)
                        }

                        // H3-9: backup automático local (SAF). Só agenda quando há
                        // URI de destino válida e permissão persistida.
                        Text(
                            text = stringResource(R.string.settings_auto_backup_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.settings_auto_backup_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.settings_auto_backup_toggle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Switch(
                                checked = autoBackupEnabled,
                                onCheckedChange = onAutoBackupEnabledChanged,
                            )
                        }
                        val destinationLabel = autoBackupDestination
                            ?: stringResource(R.string.settings_auto_backup_no_destination)
                        Text(
                            text = stringResource(R.string.settings_auto_backup_destination, destinationLabel),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = onChooseAutoBackupFolder,
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                        ) {
                            Text(stringResource(R.string.settings_auto_backup_pick))
                        }
                        OutlinedButton(
                            onClick = onRunAutoBackupNow,
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                        ) {
                            Text(stringResource(R.string.settings_auto_backup_run_now))
                        }
                        autoBackupLastStatus?.let { last ->
                            StatusText(
                                text = stringResource(R.string.settings_auto_backup_last_ok, last),
                                isSuccess = autoBackupLastError == null,
                                announce = false,
                            )
                        }
                        autoBackupLastError?.let { err ->
                            StatusText(
                                text = err,
                                isSuccess = false,
                                announce = false,
                            )
                            TextButton(onClick = onClearAutoBackupError) {
                                Text(stringResource(R.string.action_dismiss))
                            }
                        }
                    }
                }

                // H4-7: CSV — saída que o Excel/Sheets abre e entrada dos
                // exportes do Strong e do Hevy, com pré-visualização antes de
                // gravar. Import aditivo: nada existente é apagado.
                TreinosCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(TreinosSpacing.spaceL),
                        verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_reminder_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.settings_reminder_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.settings_reminder_toggle),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Switch(
                                checked = reminderEnabledLocal,
                                onCheckedChange = { enabled ->
                                    reminderEnabledLocal = enabled
                                    if (enabled && !workoutReminderPermissionGranted) {
                                        onRequestNotificationPermission()
                                    }
                                    onWorkoutReminderChanged(enabled, reminderHour, reminderMinute)
                                },
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
                        ) {
                            Text(
                                text = stringResource(R.string.settings_reminder_time_label),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedButton(onClick = { showReminderTimeDialog = true }) {
                                Text(String.format("%02d:%02d", reminderHour, reminderMinute))
                            }
                        }
                        val today = java.time.LocalDate.now().toString()
                        val reminderStatus = when (workoutReminderLastNotifiedDate) {
                            today -> "Último disparo: hoje"
                            null, "" -> "Último disparo: nenhum ainda"
                            else -> "Último disparo: $workoutReminderLastNotifiedDate"
                        }
                        Text(
                            text = reminderStatus,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (!workoutReminderPermissionGranted && reminderEnabledLocal) {
                            StatusText(
                                text = stringResource(R.string.settings_reminder_permission_hint),
                                isSuccess = false,
                                announce = false,
                            )
                        }
                    }
                }

                // ---------------- Exportar e importar CSV (H4-7) ----------------
                TreinosCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(TreinosSpacing.spaceL),
                        verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_csv_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.settings_csv_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
                        ) {
                            BusyButton(
                                busy = csvImportState is CsvImportState.Importing,
                                idleText = stringResource(R.string.settings_btn_export_csv),
                                busyText = stringResource(R.string.settings_btn_exporting_csv),
                                onClick = onExportCsv,
                                modifier = Modifier.weight(1f),
                            )
                            BusyButton(
                                busy = csvImportState is CsvImportState.Importing,
                                idleText = stringResource(R.string.settings_btn_export_csv_hevy),
                                busyText = stringResource(R.string.settings_btn_exporting_csv),
                                onClick = onExportHevyCsv,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        BusyButton(
                            busy = csvImportState is CsvImportState.Importing,
                            idleText = stringResource(R.string.settings_btn_import_csv),
                            busyText = stringResource(R.string.settings_btn_importing_csv),
                            onClick = onImportCsvFileSelected,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        when (val state = csvImportState) {
                            is CsvImportState.Ready -> {
                                if (state.preview.sessions == 0) {
                                    Text(
                                        text = stringResource(R.string.settings_csv_preview_empty),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    Text(
                                        text = stringResource(
                                            R.string.settings_csv_preview,
                                            state.preview.sessions,
                                            state.preview.exercises,
                                            state.preview.sets,
                                            state.preview.duplicates,
                                            state.preview.skippedRows,
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
                                ) {
                                    Button(
                                        onClick = onConfirmCsvImport,
                                        // CSV vazio (só cabeçalho) não tem o que gravar.
                                        enabled = state.preview.sessions > 0,
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                    ) {
                                        Text(stringResource(R.string.settings_btn_csv_confirm))
                                    }
                                    OutlinedButton(
                                        onClick = onCancelCsvImport,
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                    ) {
                                        Text(stringResource(R.string.common_cancel))
                                    }
                                }
                            }
                            is CsvImportState.Error -> {
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                OutlinedButton(
                                    onClick = onCancelCsvImport,
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                                ) {
                                    Text(stringResource(R.string.settings_btn_dismiss))
                                }
                            }
                            else -> { }
                        }

                        csvMessage?.let {
                            StatusText(text = it, isSuccess = statusIsSuccess(it), announce = true)
                        }
                    }
                }

                // ---------------- Importar GPX/TCX (H9-2) ----------------
                TreinosCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(TreinosSpacing.spaceL),
                        verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_gpx_import_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.settings_gpx_import_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        BusyButton(
                            busy = gpxTcxImportState is GpxTcxImportState.Importing,
                            idleText = stringResource(R.string.settings_btn_import_gpx),
                            busyText = stringResource(R.string.settings_btn_importing_gpx),
                            onClick = onImportGpxTcxFileSelected,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        when (val state = gpxTcxImportState) {
                            is GpxTcxImportState.Ready -> {
                                if (state.preview.activities == 0) {
                                    Text(
                                        text = stringResource(R.string.settings_gpx_preview_empty),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    Text(
                                        text = stringResource(
                                            R.string.settings_gpx_preview,
                                            state.preview.activities,
                                            state.preview.duplicates,
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    state.preview.warnings.firstOrNull()?.let { w ->
                                        Text(
                                            text = w,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
                                ) {
                                    Button(
                                        onClick = onConfirmGpxTcxImport,
                                        enabled = state.preview.activities > 0,
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                    ) {
                                        Text(stringResource(R.string.settings_btn_gpx_confirm))
                                    }
                                    OutlinedButton(
                                        onClick = onCancelGpxTcxImport,
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                    ) {
                                        Text(stringResource(R.string.common_cancel))
                                    }
                                }
                            }
                            is GpxTcxImportState.Error -> {
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                OutlinedButton(
                                    onClick = onCancelGpxTcxImport,
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                                ) {
                                    Text(stringResource(R.string.settings_btn_dismiss))
                                }
                            }
                            is GpxTcxImportState.Done -> {
                                val r = state.result
                                Text(
                                    text = "Importadas ${r.imported} atividade(s). Ignoradas (duplicadas): ${r.duplicates}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (r.warnings.isNotEmpty()) {
                                    Text(
                                        text = r.warnings.take(3).joinToString(" "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                OutlinedButton(
                                    onClick = onCancelGpxTcxImport,
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                                ) {
                                    Text(stringResource(R.string.settings_btn_dismiss))
                                }
                            }
                            else -> { }
                        }
                    }
                }
            }

            // H3-51: atualização in-app — checagem sob demanda (uma vez por
            // processo ao abrir Ajustes + botão manual), download só com toque
            // e instalação sempre pelo instalador do sistema.
            CollapsibleSection(
                title = stringResource(R.string.settings_update_title),
                expanded = updateExpanded,
                onToggle = { updateExpanded = it },
            ) {
                TreinosCard(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(TreinosSpacing.spaceL),
                        verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
                    ) {
                        when (val state = updateState) {
                            is UpdateState.Available -> {
                                Text(
                                    text = stringResource(R.string.settings_update_available_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(
                                        R.string.settings_update_available_body,
                                        state.release.versionName ?: state.release.tagName,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                state.note?.let {
                                    StatusText(text = it, isSuccess = true, announce = true)
                                }
                                BusyButton(
                                    busy = false,
                                    idleText = stringResource(R.string.settings_update_btn_download),
                                    busyText = stringResource(R.string.settings_update_btn_download),
                                    onClick = onDownloadUpdate,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            is UpdateState.Downloading -> {
                                Text(
                                    text = stringResource(
                                        R.string.settings_update_downloading,
                                        state.progress,
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                LinearProgressIndicator(
                                    progress = { state.progress / 100f },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            else -> {
                                Text(
                                    text = stringResource(R.string.settings_update_idle_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                when (state) {
                                    is UpdateState.Checking -> { }
                                    is UpdateState.UpToDate -> StatusText(
                                        text = stringResource(R.string.settings_update_uptodate),
                                        isSuccess = true,
                                        announce = true,
                                    )
                                    is UpdateState.Failed -> Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                    else -> { }
                                }
                                BusyButton(
                                    busy = state is UpdateState.Checking,
                                    idleText = stringResource(R.string.settings_update_btn_check),
                                    busyText = stringResource(R.string.settings_update_checking),
                                    onClick = onCheckForUpdate,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                if (state is UpdateState.Failed || state is UpdateState.UpToDate) {
                                    OutlinedButton(
                                        onClick = onClearUpdateMessage,
                                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                                    ) {
                                        Text(stringResource(R.string.settings_btn_dismiss))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Permissões em tela: status de cada uma e o botão que pede —
            // sem o usuário adivinhar onde conceder em Configurações.
            CollapsibleSection(
                title = stringResource(R.string.permissions_title),
                expanded = permissionsExpanded,
                onToggle = { permissionsExpanded = it },
            ) {
                TreinosCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(TreinosSpacing.spaceL),
                        verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
                    ) {
                        PermissionStatusRow(
                            label = stringResource(R.string.permissions_notifications),
                            granted = permissions.notificationsGranted,
                            actionLabel = stringResource(R.string.permissions_btn_grant),
                            onAction = onRequestNotifications,
                        )
                        PermissionStatusRow(
                            label = stringResource(R.string.permissions_install),
                            granted = permissions.canInstallPackages,
                            actionLabel = stringResource(R.string.permissions_btn_grant),
                            onAction = onRequestInstallPackages,
                        )
                        Text(
                            text = stringResource(R.string.permissions_install_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // H4-9: seção Health Connect — escondida por inteiro quando o
            // Health Connect está indisponível no aparelho (regra 1: nunca
            // crasha, o app funciona normalmente sem ela).
            if (healthConnectState.availability != HealthConnectAvailability.UNAVAILABLE) {
                CollapsibleSection(
                    title = stringResource(R.string.settings_health_title),
                    expanded = healthExpanded,
                    onToggle = { healthExpanded = it },
                ) {
                    TreinosCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(TreinosSpacing.spaceL),
                            verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
                        ) {
                            Text(
                                text = stringResource(R.string.settings_health_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.settings_health_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (healthConnectState.availability ==
                                HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED
                            ) {
                                // Regra 1: o app do Health Connect existe, mas
                                // precisa ser atualizado antes de conectar.
                                Text(
                                    text = stringResource(R.string.settings_health_update_required),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                Button(
                                    onClick = onOpenHealthConnectStore,
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                                ) {
                                    Text(stringResource(R.string.settings_health_btn_update))
                                }
                            } else {
                                val permissions = healthConnectState.permissions
                                Text(
                                    text = stringResource(
                                        if (permissions.hasAnyPermission) {
                                            R.string.settings_health_connected
                                        } else {
                                            R.string.settings_health_not_connected
                                        }
                                    ),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (permissions.hasAnyPermission) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                                // Regra 3: mostra o que está concedido e habilita
                                // só o que dá para fazer.
                                HealthPermissionRow(
                                    label = stringResource(R.string.settings_health_perm_exercise),
                                    granted = permissions.canWriteExercise,
                                )
                                HealthPermissionRow(
                                    label = stringResource(R.string.settings_health_perm_weight),
                                    granted = permissions.canReadWeight,
                                )
                                HealthPermissionRow(
                                    label = stringResource(R.string.settings_health_perm_steps),
                                    granted = permissions.canReadSteps,
                                )
                                if (!permissions.canWriteExercise ||
                                    !permissions.canReadWeight ||
                                    !permissions.canReadSteps
                                ) {
                                    Button(
                                        onClick = onRequestHealthPermissions,
                                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                                    ) {
                                        Text(stringResource(R.string.settings_health_btn_connect))
                                    }
                                }
                                OutlinedButton(
                                    onClick = onOpenHealthConnectSettings,
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                                ) {
                                    Text(stringResource(R.string.settings_health_btn_manage))
                                }
                                Text(
                                    text = healthConnectState.lastSyncAtMillis?.let { at ->
                                        stringResource(R.string.settings_health_last_sync, formatDateTime(at))
                                    } ?: stringResource(R.string.settings_health_last_sync_never),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                healthConnectState.lastSyncSummary?.let { summary ->
                                    Text(
                                        text = summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                BusyButton(
                                    busy = healthConnectState.isSyncing,
                                    idleText = stringResource(R.string.settings_health_btn_sync),
                                    busyText = stringResource(R.string.settings_health_syncing),
                                    onClick = onSyncHealth,
                                    enabled = permissions.hasAnyPermission,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Text(
                                    text = healthConnectState.lastWeight?.let { sample ->
                                        stringResource(
                                            R.string.settings_health_last_weight,
                                            formatKg(sample.weightKg),
                                            formatDateTime(sample.timeMillis),
                                        )
                                    } ?: stringResource(R.string.settings_health_no_weight),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    text = healthConnectState.stepsTotal?.let { total ->
                                        stringResource(R.string.settings_health_steps_total, formatSteps(total))
                                    } ?: stringResource(R.string.settings_health_no_steps),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                if (healthConnectState.writeFailed) {
                                    // Regra 8: falha de escrita não bloqueou o
                                    // treino; aqui fica o "Tentar de novo".
                                    ErrorState(
                                        title = stringResource(R.string.settings_health_error_write),
                                        message = healthConnectMessage
                                            ?: stringResource(R.string.settings_health_error_write_hint),
                                        onRetry = onSyncHealth,
                                    )
                                } else {
                                    healthConnectMessage?.let {
                                        StatusText(text = it, isSuccess = statusIsSuccess(it), announce = true)
                                    }
                                }
                                Text(
                                    text = stringResource(R.string.settings_health_privacy),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // H3-37: seletor de idioma do app (per-app locale).
            TreinosCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(TreinosSpacing.spaceL),
                    verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
                ) {
                    Text(
                        text = stringResource(R.string.settings_language_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.settings_language_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    // H6-1: o seletor existia (H3-37) e nunca era chamado — o
                    // card prometia a troca mas só renderizava título+descrição.
                    // A activity é recriada pelo per-app locale, então o
                    // `onChange` não precisa de estado aqui.
                    LanguageSelector(
                        current = currentAppLanguage(),
                        onChange = {},
                    )
                }
            }

            // H6-7: toggle "Usar cores do sistema" — desligado por default; a
            // identidade própria da marca é o rosto do app.
            TreinosCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(TreinosSpacing.spaceL),
                    verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
                ) {
                    Text(
                        text = stringResource(R.string.settings_dynamic_color_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.settings_dynamic_color_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.settings_dynamic_color_label),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Switch(
                            checked = useDynamicColor,
                            onCheckedChange = { onDynamicColorChanged(it) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    }
                }
            }
            }
        }
    }
}







/** Linha de status de permissão em Ajustes: o que é, estado e botão de pedido. */
@Composable
private fun PermissionStatusRow(
    label: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(
                    if (granted) R.string.permissions_status_granted else R.string.permissions_status_missing
                ),
                style = MaterialTheme.typography.bodySmall,
                color = if (granted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                },
            )
        }
        if (!granted) {
            TextButton(
                onClick = onAction,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text(actionLabel)
            }
        }
    }
}

/**
 * H3-35: seção colapsável com título e ícone de expansão.
 */
@Composable
private fun CollapsibleSection(
    title: String,
    expanded: Boolean,
    onToggle: (Boolean) -> Unit,
    content: @Composable () -> Unit,
) {
    var localExpanded by remember { mutableStateOf(expanded) }
    LaunchedEffect(expanded) {
        localExpanded = expanded
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
    ) {
        TextButton(
            onClick = { onToggle(!localExpanded) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Icon(
                    imageVector = if (localExpanded) {
                        Icons.Filled.KeyboardArrowUp
                    } else {
                        Icons.Filled.KeyboardArrowDown
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        if (localExpanded) {
            Column(
                modifier = Modifier.padding(top = TreinosSpacing.spaceXs),
            ) {
                content()
            }
        }
    }
}

/** Idioma da interface do app, conforme a escolha do seletor ou o sistema. */
private enum class AppLanguage {
    System,
    Portuguese,
    English,
}

/** Idioma efetivo do app, lido do per-app locale (vazio = padrão do sistema). */
private fun currentAppLanguage(): AppLanguage {
    val locales = AppCompatDelegate.getApplicationLocales()
    val tag = if (locales.size() > 0) locales.get(0)?.toLanguageTag() else null
    return when (tag) {
        "pt-BR" -> AppLanguage.Portuguese
        "en" -> AppLanguage.English
        else -> AppLanguage.System
    }
}

/** Aplica o idioma escolhido, recriando a activity via per-app locale. */
private fun applyAppLanguage(language: AppLanguage) {
    val locales = when (language) {
        AppLanguage.System -> LocaleListCompat.getEmptyLocaleList()
        AppLanguage.Portuguese -> LocaleListCompat.forLanguageTags("pt-BR")
        AppLanguage.English -> LocaleListCompat.forLanguageTags("en")
    }
    AppCompatDelegate.setApplicationLocales(locales)
}

@Composable
private fun LanguageSelector(
    current: AppLanguage,
    onChange: (AppLanguage) -> Unit,
) {
    val options = listOf(
        AppLanguage.System to R.string.settings_language_system,
        AppLanguage.Portuguese to R.string.settings_language_pt,
        AppLanguage.English to R.string.settings_language_en,
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
    ) {
        options.forEachIndexed { index, (lang, resId) ->
            val selected = current == lang
            if (selected) {
                Button(
                    onClick = {
                        onChange(lang)
                        applyAppLanguage(lang)
                    },
                    enabled = true,
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                ) {
                    Text(
                        text = stringResource(resId),
                        color = MaterialTheme.colorScheme.onPrimary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                OutlinedButton(
                    onClick = {
                        onChange(lang)
                        applyAppLanguage(lang)
                    },
                    enabled = true,
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                ) {
                    Text(
                        text = stringResource(resId),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * H4-9: linha "permissão: concedida/não concedida" da seção Health Connect —
 * a regra 3 pede que a UI mostre exatamente o que foi concedido.
 */
@Composable
private fun HealthPermissionRow(label: String, granted: Boolean) {
    Text(
        text = stringResource(
            R.string.settings_health_perm_item,
            label,
            stringResource(
                if (granted) R.string.settings_health_granted
                else R.string.settings_health_not_granted
            ),
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
