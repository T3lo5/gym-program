package com.treinos.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabPosition
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.treinos.app.data.local.MANUAL_SESSION_SOURCE
import com.treinos.app.data.local.SessionWithExercises
import com.treinos.app.data.local.WorkoutDayWithExercises
import com.treinos.app.data.local.WorkoutPlanWithDetails
import com.treinos.app.data.health.HealthConnectAvailability
import com.treinos.app.data.media.ExerciseMedia
import com.treinos.app.ui.ActivityModality
import com.treinos.app.ui.AppViewModel
import com.treinos.app.ui.ModalityTab
import com.treinos.app.ui.PlanCycle
import com.treinos.app.ui.PendingGeneration
import com.treinos.app.ui.SessionKind
import com.treinos.app.ui.TodaySession
import com.treinos.app.ui.TreinosSpacing
import com.treinos.app.ui.WorkoutSummary
import com.treinos.app.ui.defaultModalityTab
import com.treinos.app.ui.displayExerciseName
import com.treinos.app.ui.groupSessionsByModality
import com.treinos.app.ui.formatDateTime
import com.treinos.app.ui.formatDecimal
import com.treinos.app.ui.formatDistanceMeters
import com.treinos.app.ui.formatDuration
import com.treinos.app.ui.formatKg
import com.treinos.app.ui.formatPacePerKm
import com.treinos.app.ui.formatReviewDate
import com.treinos.app.ui.formatRunDistanceKm
import com.treinos.app.ui.formatVolumeKg
import com.treinos.app.ui.isToday
import com.treinos.app.ui.goalLabel
import com.treinos.app.ui.planVolumeLabel
import com.treinos.app.ui.progression.REVIEW_POSTPONE_WEEKS
import com.treinos.app.ui.reviewIsDue
import com.treinos.app.ui.reviewStateDescription
import com.treinos.app.ui.todaySessionSelector
import com.treinos.app.ui.history.StreakSummary
import com.treinos.app.ui.history.STATUS_COMPLETED
import com.treinos.app.ui.history.buildStreak
import com.treinos.app.ui.history.sessionDates
import com.treinos.app.ui.UiState
import com.treinos.app.ui.components.BusyButton
import com.treinos.app.ui.components.ConfirmationDialog
import com.treinos.app.ui.components.ExerciseImage
import com.treinos.app.ui.components.LoadingState
import com.treinos.app.ui.components.ModalityBadge
import com.treinos.app.ui.components.PermissionRowState
import com.treinos.app.ui.components.PermissionsCard
import com.treinos.app.ui.components.ScreenTopBar
import com.treinos.app.ui.components.SectionTitle
import com.treinos.app.ui.components.StatusText
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.treinos.app.R
import java.time.LocalDate

@Composable
fun HomeScreen(
    plan: WorkoutPlanWithDetails?,
    inProgressSession: SessionWithExercises?,
    sessions: List<SessionWithExercises> = emptyList(),
    planCycle: PlanCycle? = null,
    showDeloadNotice: Boolean = false,
    exerciseMedia: Map<String, ExerciseMedia> = emptyMap(),
    onGenerate: () -> Unit,
    onHistory: () -> Unit,
    // H6-5 regra 5: o streak abre o histórico no mês corrente.
    onOpenStreak: () -> Unit = {},
    onSettings: () -> Unit,
    onStartDay: (Long) -> Unit,
    onResume: () -> Unit,
    onAbandonWorkout: () -> Unit = {},
    onLogActivity: () -> Unit,
    onOpenMobility: () -> Unit = {},
    onPostponeReview: (Long) -> Unit = {},
    // H6-6: revisão sob demanda/antecipada — proposta → aceitar/descartar.
    onReviewNow: () -> Unit = {},
    onAcceptReview: () -> Unit = {},
    onDiscardReview: () -> Unit = {},
    onClearReviewMessage: () -> Unit = {},
    isReviewing: Boolean = false,
    reviewChanges: List<String> = emptyList(),
    reviewMessage: String? = null,
    onDismissDeloadNotice: () -> Unit = {},
    plans: List<WorkoutPlanWithDetails> = emptyList(),
    plansState: UiState<List<WorkoutPlanWithDetails>> = UiState.Content(emptyList()),
    onSelectPlan: (Long) -> Unit = {},
    onDeletePlan: (Long) -> Unit = {},
    // H3-30: motivo do último fallback local, já traduzido; o selo do plano
    // gerado localmente cita o motivo até a próxima geração da IA.
    fallbackReasonLabel: String? = null,
    // H3-40: envelope da geração em andamento e ações do card pendente.
    pendingGeneration: PendingGeneration? = null,
    pendingGenerationStatus: String? = null,
    onRefreshPending: () -> Unit = {},
    onCancelPending: () -> Unit = {},
    onRetryPending: () -> Unit = {},
    onDismissPending: () -> Unit = {},
    // H3-53: resumo do treino recém-finalizado, efêmero, dispensável com "Fechar".
    postWorkoutSummary: WorkoutSummary? = null,
    onDismissPostWorkoutSummary: () -> Unit = {},
    // H4-8: atalho "Peso e medidas" com o último peso registrado, se houver.
    onOpenMeasurements: () -> Unit = {},
    latestWeightKg: Double? = null,
    // H9-3: planos de corrida criados no aparelho.
    runPlans: List<WorkoutPlanWithDetails> = emptyList(),
    onOpenRunPlanBuilder: () -> Unit = {},
    onStartRunPlan: (Long) -> Unit = {},
    onEditRunPlan: (Long) -> Unit = {},
    onDeleteRunPlan: (Long) -> Unit = {},
    // Permissões em tela: estado do sistema + Health Connect e ações de pedido.
    permissions: AppViewModel.PermissionsUiState = AppViewModel.PermissionsUiState(),
    healthAvailability: HealthConnectAvailability = HealthConnectAvailability.UNAVAILABLE,
    healthPermissionsGranted: Boolean = false,
    onRequestNotifications: () -> Unit = {},
    onRequestHealthPermissions: () -> Unit = {},
    onRequestInstallPackages: () -> Unit = {},
) {
    // H3-29: Loading até o primeiro emit do Room — o empty state ("Nenhum
    // treino ainda") só aparece quando o banco realmente está vazio. Enquanto
    // `activePlan` (um combine) ainda não convergiu com planos no banco, segue
    // carregando em vez de piscar o empty state.
    val loadedPlans = (plansState as? UiState.Content)?.data.orEmpty()
    if (plansState is UiState.Loading || (plan == null && loadedPlans.isNotEmpty())) {
        LoadingState(modifier = Modifier.fillMaxSize())
        return
    }
    val tabsByModality = remember(plan) {
        plan?.let { groupSessionsByModality(it.days) } ?: emptyMap()
    }
    val presentTabs = tabsByModality.keys.filter { tab ->
        tabsByModality[tab]?.isNotEmpty() == true
    }
    val todayWeekday = java.time.LocalDate.now()
        .get(java.time.temporal.ChronoField.DAY_OF_WEEK)
    val defaultTab = remember(plan, todayWeekday) {
        plan?.let { defaultModalityTab(it.days, todayWeekday) }
    }
    var selectedTab by remember(plan) { mutableStateOf<ModalityTab?>(defaultTab) }
    var showDeletePlanDialog by remember { mutableStateOf(false) }
    // Card de permissões: "Agora não" esconde até o próximo abrir do app.
    var permissionsDismissed by rememberSaveable { mutableStateOf(false) }
    var showPlanMenu by remember { mutableStateOf(false) }
    // H3-28: o treino de hoje vem de um seletor puro (testável em JVM).
    val todaySession = remember(plan, todayWeekday) {
        plan?.let { todaySessionSelector(it.days, todayWeekday) }
    }

    // H4-13: sequência de treinos — dias com sessão concluída (qualquer
    // modalidade conta igual) alimentam o streak; leitura pura do histórico,
    // nada é gravado e funciona offline.
    val today = remember { LocalDate.now() }
    val streak = remember(sessions, today) {
        buildStreak(
            sessionDates(sessions.filter { it.session.status == STATUS_COMPLETED }),
            today,
        )
    }

    Scaffold(
        topBar = {
            ScreenTopBar(
                title = stringResource(R.string.screen_home),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(TreinosSpacing.spaceM),
            verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
        ) {
            // H3-53: resumo do treino recém-finalizado no topo — o fechamento
            // mostra o que foi feito e some com "Fechar".
            postWorkoutSummary?.let { summary ->
                item {
                    PostWorkoutSummaryCard(
                        summary = summary,
                        onClose = onDismissPostWorkoutSummary,
                    )
                }
            }

            // H3-40: card de geração pendente no topo — em andamento ou falhou.
            pendingGeneration?.let {
                item {
                    PendingGenerationCard(
                        envelope = it,
                        status = pendingGenerationStatus,
                        onRefresh = onRefreshPending,
                        onCancel = onCancelPending,
                        onRetry = onRetryPending,
                        onDismiss = onDismissPending,
                    )
                }
            }

            if (inProgressSession != null) {
                item {
                    InProgressCard(
                        session = inProgressSession,
                        onResume = onResume,
                        onAbandon = onAbandonWorkout,
                    )
                }
            }

            // H6-5 regra 6: o herói "Hoje" vem logo após o treino em andamento.
            // Com geração pendente ativa, a ordem resumo → pendente → herói se
            // mantém (os dois cards acima continuam na frente).
            if (plan != null && todaySession != null && todaySession !is TodaySession.Rest) {
                item { TodayHeroCard(todaySession, onStartDay) }
            }

            // Último treino concluído — ação secundária dominante, logo após "Hoje".
            val lastCompleted = sessions
                .filter { it.session.status == "completed" }
                .maxByOrNull { it.session.endedAt ?: it.session.startedAt }
            if (lastCompleted != null) {
                item {
                    LastWorkoutCard(
                        session = lastCompleted,
                        onOpenHistory = onHistory,
                    )
                }
            }

            // Métricas secundárias: streak/peso ficam abaixo da ação principal.
            if (streak.bestDays > 0) {
                item {
                    TopMetricsCard(
                        streak = streak,
                        latestWeightKg = latestWeightKg,
                        onOpenMeasurements = onOpenMeasurements,
                        onOpenStreak = onOpenStreak,
                    )
                }
            } else {
                item { MeasurementsShortcutCard(latestWeightKg, onOpenMeasurements) }
            }

            // H6-1: permissões em qualquer dia — o bloco estava aninhado por
            // acidente dentro do `if (todaySession != null)` e desaparecia em
            // dia de descanso.
            if (!permissionsDismissed) {
                item {
                    PermissionsCard(
                        rows = listOf(
                            PermissionRowState(
                                label = stringResource(R.string.permissions_notifications),
                                granted = permissions.notificationsGranted,
                                actionLabel = stringResource(R.string.permissions_btn_grant),
                                onAction = onRequestNotifications,
                            ),
                            PermissionRowState(
                                label = stringResource(R.string.permissions_health),
                                granted = healthAvailability == HealthConnectAvailability.AVAILABLE &&
                                    healthPermissionsGranted,
                                actionLabel = if (healthAvailability == HealthConnectAvailability.AVAILABLE) {
                                    stringResource(R.string.permissions_btn_connect)
                                } else {
                                    null
                                },
                                onAction = onRequestHealthPermissions,
                            ),
                            PermissionRowState(
                                label = stringResource(R.string.permissions_install),
                                granted = permissions.canInstallPackages,
                                actionLabel = stringResource(R.string.permissions_btn_grant),
                                onAction = onRequestInstallPackages,
                            ),
                        ),
                        onDismiss = { permissionsDismissed = true },
                    )
                }
            }

            if (plan == null) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(TreinosSpacing.spaceXL),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.home_empty_title),
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = stringResource(R.string.home_empty_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(onClick = onGenerate, modifier = Modifier.minimumInteractiveComponentSize()) {
                                Text(stringResource(R.string.home_empty_cta))
                            }
                        }
                    }
                }

                item { HomeQuickActions(onGenerate, onLogActivity, onOpenMobility) }

                // H3-28: os parágrafos de rodapé só fazem sentido no empty state.
                item {
                    Text(
                                text = stringResource(R.string.home_footnote_activity),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                item {
                    Text(
                                text = stringResource(R.string.home_footnote_mobility),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                item {
                    Text(
                                text = stringResource(R.string.home_footnote_privacy),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                // H6-1/H6-5: plano flexível (Rest) não renderiza herói; quando
                // há sessão, o herói já foi emitido logo após o InProgressCard.
                item { HomeQuickActions(onGenerate, onLogActivity, onOpenMobility) }

                // Seletor de plano ativo: dropdown + botão de gerenciar
                item { ActivePlanSelector(plans, plan, fallbackReasonLabel, onSelectPlan, onDeletePlan, onReviewNow) }

                if (reviewIsDue(plan.plan.nextReviewAt)) {
                    item {
                        ReviewPlanCard(
                            reviewDate = formatReviewDate(plan.plan.nextReviewAt).orEmpty(),
                            onGenerate = onGenerate,
                            onPostpone = { onPostponeReview(plan.plan.id) },
                        )
                    }
                } else if (plan.plan.kind != "extra") {
                    // H6-6 regra 1: com plano `main`, a revisão antecipada fica
                    // sempre acessível — não só quando o prazo vence.
                    item {
                        EarlyReviewCard(
                            reviewDate = formatReviewDate(plan.plan.nextReviewAt).orEmpty(),
                            isReviewing = isReviewing,
                            onReview = onReviewNow,
                            onPostpone = { onPostponeReview(plan.plan.id) },
                        )
                    }
                }

                val cycle = planCycle
                if (showDeloadNotice && cycle != null) {
                    item {
                        DeloadNoticeCard(week = cycle.week, onDismiss = onDismissDeloadNotice)
                    }
                }

                if (presentTabs.isNotEmpty()) {
                    item {
                        TabRow(
                            selectedTabIndex = presentTabs.indexOf(selectedTab ?: presentTabs.first())
                                .coerceAtLeast(0),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            presentTabs.forEach { tab ->
                                Tab(
                                    selected = selectedTab == tab,
                                    onClick = { selectedTab = tab },
                                    text = {
                                        Text(when (tab) {
                                            ModalityTab.STRENGTH -> stringResource(R.string.home_tab_gym)
                                            ModalityTab.RUN -> stringResource(R.string.home_tab_run)
                                            ModalityTab.MOBILITY -> stringResource(R.string.home_tab_mobility)
                                        })
                                    },
                                )
                            }
                        }
                    }

                    val currentTab = selectedTab ?: presentTabs.first()
                    if (currentTab == ModalityTab.RUN) {
                        item {
                            SectionTitle(stringResource(R.string.run_plan_manage))
                            Card(modifier = Modifier.fillMaxWidth().padding(vertical = TreinosSpacing.spaceXs)) {
                                Column(modifier = Modifier.padding(TreinosSpacing.spaceM), verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS)) {
                                    if (runPlans.isEmpty()) {
                                        Text(stringResource(R.string.run_plan_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    BusyButton(busy = false, idleText = stringResource(R.string.run_plan_builder_new), busyText = stringResource(R.string.common_loading), onClick = onOpenRunPlanBuilder)
                                }
                            }
                        }
                        items(runPlans, key = { it.plan.id }) { runPlan ->
                            Card(modifier = Modifier.fillMaxWidth().padding(vertical = TreinosSpacing.spaceXs)) {
                                Column(modifier = Modifier.padding(TreinosSpacing.spaceM), verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs)) {
                                    Text(runPlan.plan.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    runPlan.days.sortedBy { it.day.dayOrder }.forEach { day ->
                                        Text("${day.day.name} • ${day.exercises.joinToString { displayExerciseName(it.exerciseId, it.exerciseName) }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS)) {
                                        Button(onClick = { onStartRunPlan(runPlan.plan.id) }, enabled = runPlan.days.isNotEmpty()) { Text(stringResource(R.string.run_plan_start)) }
                                        TextButton(onClick = { onEditRunPlan(runPlan.plan.id) }) { Text(stringResource(R.string.run_plan_edit_action)) }
                                        TextButton(onClick = { onDeleteRunPlan(runPlan.plan.id) }) { Text(stringResource(R.string.common_delete), color = MaterialTheme.colorScheme.error) }
                                    }
                                }
                            }
                        }
                    } else {
                        val currentSessions = tabsByModality[currentTab].orEmpty()
                        item {
                            val currentTabLabel = stringResource(tabLabel(currentTab))
                            SectionTitle(stringResource(R.string.home_sessions_of, currentTabLabel))
                        }
                        items(currentSessions, key = { it.day.id }) { day ->
                            ModalityDayCard(
                                day = day,
                                exerciseMedia = exerciseMedia,
                                isToday = day.day.weekday == todayWeekday,
                                onStart = { onStartDay(day.day.id) },
                            )
                        }
                    }
                } else {
                    item { SectionTitle(stringResource(R.string.home_workout_days)) }
                    items(plan.days.sortedBy { it.day.dayOrder }, key = { it.day.id }) { day ->
                        DayCard(
                            day = day,
                            exerciseMedia = exerciseMedia,
                            isToday = day.day.weekday == todayWeekday,
                            onStart = { onStartDay(day.day.id) },
                        )
                    }
                }

                val todayManual = sessions.filter {
                    it.session.source == MANUAL_SESSION_SOURCE && isToday(it.session.startedAt)
                }
                if (todayManual.isNotEmpty()) {
                    item { SectionTitle(stringResource(R.string.home_today_activities)) }
                    items(todayManual, key = { it.session.id }) { session ->
                        ActivitySummaryCard(session)
                    }
                }

                // H3-28: com plano ativo, a Home termina na lista do dia —
                // sem botões empilhados e sem parágrafos de rodapé.
            }
        }
    }

    if (showDeletePlanDialog && plan != null) {
        AlertDialog(
            onDismissRequest = { showDeletePlanDialog = false },
            title = { Text(stringResource(R.string.home_plan_delete_title)) },
            text = {
                Text(
                    stringResource(R.string.home_plan_delete_body, plan.plan.name)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeletePlanDialog = false
                        onDeletePlan(plan.plan.id)
                    },
                ) {
                    Text(stringResource(R.string.common_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeletePlanDialog = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    // H6-6: proposta de revisão — o aceite só acontece aqui, explícito.
    if (reviewMessage != null) {
        AlertDialog(
            onDismissRequest = onClearReviewMessage,
            title = { Text(stringResource(R.string.review_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs)) {
                    Text(reviewMessage)
                    reviewChanges.forEach { change ->
                        Text(
                            text = "• $change",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            confirmButton = {
                if (reviewChanges.isNotEmpty()) {
                    TextButton(
                        onClick = onAcceptReview,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text(stringResource(R.string.review_apply))
                    }
                } else {
                    TextButton(
                        onClick = onClearReviewMessage,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text(stringResource(R.string.common_ok))
                    }
                }
            },
            dismissButton = {
                if (reviewChanges.isNotEmpty()) {
                    TextButton(
                        onClick = onDiscardReview,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text(stringResource(R.string.review_discard))
                    }
                }
            },
        )
    }
}

/**
 * H3-40: card de geração pendente no topo da Home.
 * - `pending`/`running`: mostra "Atualizar" (consulta o status) e "Cancelar".
 * - `failed`: mostra "Tentar de novo" (reenvia o request do envelope) e "Descartar".
 */
@Composable
private fun PendingGenerationCard(
    envelope: PendingGeneration,
    status: String?,
    onRefresh: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isFailed = status == "failed"
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = if (isFailed) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer) else CardDefaults.cardColors(),
    ) {
        Column(
            modifier = Modifier.padding(TreinosSpacing.spaceM),
            verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
        ) {
            Text(
                text = if (isFailed) stringResource(R.string.home_pending_titulo_falhou) else stringResource(R.string.home_pending_titulo_andamento),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isFailed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            if (!isFailed) {
                Text(
                    text = stringResource(R.string.home_pending_subtitulo_andamento),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
            ) {
                if (status == "pending" || status == "running") {
                    BusyButton(
                        busy = false,
                        idleText = stringResource(R.string.home_pending_btn_atualizar),
                        busyText = stringResource(R.string.common_loading),
                        onClick = onRefresh,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.home_pending_btn_cancelar))
                    }
                } else if (isFailed) {
                    Button(
                        onClick = onRetry,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.home_pending_btn_tentar_de_novo))
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.home_pending_btn_descartar))
                    }
                } else {
                    StatusText(
                        text = stringResource(R.string.home_pending_msg_sem_plano),
                        isSuccess = false,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

private fun tabLabel(tab: ModalityTab): Int = when (tab) {
    ModalityTab.STRENGTH -> R.string.home_tab_label_gym
    ModalityTab.RUN -> R.string.home_tab_label_run
    ModalityTab.MOBILITY -> R.string.home_tab_label_mobility
}

private fun modalityTabOf(kind: SessionKind): ModalityTab = when (kind) {
    SessionKind.STRENGTH -> ModalityTab.STRENGTH
    SessionKind.RUN -> ModalityTab.RUN
    SessionKind.MOBILITY -> ModalityTab.MOBILITY
}


/**
 * H3-28: card-herói do dia. Com sessão hoje, mostra o nome e "Iniciar" direto;
 * em dia de descanso, aponta a próxima sessão do plano.
 * H6-7: herói em superfície tonal da modalidade, número grande de séries,
 * gradiente sutil via container colorido.
 */
@Composable
private fun TodayHeroCard(today: TodaySession, onStartDay: (Long) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(TreinosSpacing.spaceL),
            verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
        ) {
            when (today) {
                is TodaySession.Today -> {
                    val sessions = today.days
                    val title = if (sessions.size == 1) {
                        stringResource(R.string.home_hero_today, sessions.first().day.name)
                    } else {
                        stringResource(R.string.home_hero_today_hybrid, sessions.size)
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() },
                    )
                    sessions.forEach { session ->
                        val subtitle = when (SessionKind.fromModality(session.day.modality)) {
                            SessionKind.RUN -> stringResource(R.string.home_hero_run_subtitle, session.exercises.size)
                            SessionKind.MOBILITY -> stringResource(R.string.home_hero_mobility_subtitle, session.exercises.size)
                            SessionKind.STRENGTH -> stringResource(
                                R.string.home_hero_strength_subtitle,
                                session.exercises.size,
                                if (session.exercises.size != 1) "s" else "",
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = session.day.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                            Button(onClick = { onStartDay(session.day.id) }) {
                                Text(stringResource(R.string.action_start))
                            }
                        }
                    }
                }
                is TodaySession.Next -> {
                    val next = today.days.firstOrNull { !it.day.isRestDay } ?: today.days.first()
                    Text(
                        text = stringResource(R.string.home_hero_rest),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = stringResource(R.string.home_hero_next, next.day.name),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                TodaySession.Rest -> Unit
            }
        }
    }
}

/**
 * H3-53: card de conclusão do treino, no topo da Home. Comemorativo:
 * destaca o feito (séries/volume/tempo) e fecha com "Fechar". Efêmero.
 */
@Composable
private fun PostWorkoutSummaryCard(
    summary: WorkoutSummary,
    onClose: () -> Unit,
) {
    val setsValue = when (val planned = summary.setsPlanned) {
        null -> summary.setsDone.toString()
        else -> stringResource(R.string.home_summary_sets_of, summary.setsDone, planned)
    }
    val durationValue = if (summary.durationSeconds < 60) {
        stringResource(R.string.home_summary_duration_under_minute)
    } else {
        formatDuration(summary.durationSeconds.toLong())
    }
    val volumeValue = if (summary.volumeKg > 0.0) {
        formatVolumeKg(summary.volumeKg)
    } else {
        "—"
    }
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(TreinosSpacing.spaceL),
            verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceM),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            shape = MaterialTheme.shapes.small,
                        )
                        .padding(7.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.home_summary_kicker),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.home_summary_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() },
                    )
                }
            }
            Text(
                text = pluralStringResource(
                    R.plurals.home_summary_exercises,
                    summary.exercisesDone,
                    summary.exercisesDone,
                    summary.exercisesTotal,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
            ) {
                SummaryMetric(
                    value = durationValue,
                    label = stringResource(R.string.home_summary_metric_duration),
                    modifier = Modifier.weight(1f),
                )
                SummaryMetric(
                    value = setsValue,
                    label = stringResource(R.string.home_summary_metric_sets),
                    modifier = Modifier.weight(1f),
                )
                SummaryMetric(
                    value = volumeValue,
                    label = stringResource(R.string.home_summary_metric_volume),
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Button(onClick = onClose) {
                    Text(stringResource(R.string.home_summary_close))
                }
            }
        }
    }
}

@Composable
private fun SummaryMetric(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                shape = MaterialTheme.shapes.medium,
            )
            .padding(TreinosSpacing.spaceS),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

/** H3-28: ações secundárias em uma única linha compacta (ícone + rótulo curto). */
@Composable
private fun HomeQuickActions(
    onGenerate: () -> Unit,
    onLogActivity: () -> Unit,
    onOpenMobility: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
    ) {
        HomeQuickAction(
            label = stringResource(R.string.home_quick_new_workout_short),
            icon = Icons.Default.Add,
            onClick = onGenerate,
            modifier = Modifier.weight(1f),
        )
        HomeQuickAction(
            label = stringResource(R.string.home_quick_activity_short),
            icon = Icons.Default.Edit,
            onClick = onLogActivity,
            modifier = Modifier.weight(1f),
        )
        HomeQuickAction(
            label = stringResource(R.string.home_quick_stretching_short),
            icon = Icons.Default.Favorite,
            onClick = onOpenMobility,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun HomeQuickAction(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .padding(PaddingValues(horizontal = 8.dp, vertical = 8.dp))
            .minimumInteractiveComponentSize(),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                maxLines = 1,
                overflow = TextOverflow.Clip,
                softWrap = false,
            )
        }
    }
}

/**
 * H4-8: atalho "Peso e medidas" na Home — abre a tela de medidas; com peso
 * registrado, o card já mostra o último valor.
 */
@Composable
private fun LastWorkoutCard(
    session: SessionWithExercises,
    onOpenHistory: () -> Unit,
) {
    val endedAt = session.session.endedAt ?: session.session.startedAt
    val date = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
        .format(java.util.Date(endedAt))
    val minutes = (endedAt - session.session.startedAt).coerceAtLeast(0L) / 60_000L
    val duration = if (minutes <= 0L) stringResource(R.string.home_summary_duration_under_minute)
        else formatDuration(minutes * 60L)
    val completedSets = session.exercises.flatMap { it.sets }.filter { it.isCompleted }
    val volume = completedSets.sumOf { (it.weightKg ?: 0.0) * (it.reps ?: 0) }
    val volumeLabel = if (volume > 0.0) formatKg(volume) else "—"
    val setsDone = completedSets.size
    val dayLabel = session.session.dayName.ifBlank { stringResource(R.string.home_last_workout_fallback) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenHistory),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(TreinosSpacing.spaceM),
            verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_last_workout_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = dayLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = date,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = stringResource(R.string.home_last_workout_action),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS)) {
                SummaryMetric(label = stringResource(R.string.home_summary_metric_duration), value = duration, modifier = Modifier.weight(1f))
                SummaryMetric(label = stringResource(R.string.home_summary_metric_sets), value = setsDone.toString(), modifier = Modifier.weight(1f))
                SummaryMetric(label = stringResource(R.string.home_summary_metric_volume), value = volumeLabel, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MeasurementsShortcutCard(
    latestWeightKg: Double?,
    onOpen: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.screen_measurements),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = latestWeightKg?.let {
                        stringResource(R.string.home_measurements_last_weight, formatKg(it))
                    } ?: stringResource(R.string.home_measurements_subtitle),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/** H3-28: marca o card do dia de hoje na lista de sessões. */
@Composable
private fun TodayBadge() {
    Box(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.small)
                        .padding(horizontal = TreinosSpacing.spaceXs, vertical = TreinosSpacing.space2xs),
    ) {
        Text(
                        text = stringResource(R.string.home_today),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@Composable
private fun WeekdayBadge(weekday: Int?) {
    val label = when (weekday) {
        1 -> "Seg"
        2 -> "Ter"
        3 -> "Qua"
        4 -> "Qui"
        5 -> "Sex"
        6 -> "Sáb"
        7 -> "Dom"
        else -> ""
    }
    if (label.isBlank()) return
    Box(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)
            .padding(horizontal = TreinosSpacing.spaceXs, vertical = TreinosSpacing.space2xs),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ModalityDayCard(
    day: WorkoutDayWithExercises,
    exerciseMedia: Map<String, ExerciseMedia>,
    isToday: Boolean = false,
    onStart: () -> Unit,
) {
    val kind = SessionKind.fromModality(day.day.modality)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onStart() },
    ) {
        Column(
            modifier = Modifier.padding(TreinosSpacing.spaceM),
            verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(TreinosSpacing.space2xs),
                ) {
                    Text(
                        text = day.day.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (isToday) {
                        TodayBadge()
                    } else {
                        WeekdayBadge(day.day.weekday)
                    }
                    when (kind) {
                        SessionKind.RUN -> {
                            val distance = day.exercises.firstOrNull()?.targetDistanceMeters
                            val pace = day.exercises.firstOrNull()?.targetPaceSecondsPerKm
                            Text(
                                text = buildList {
                                    add(stringResource(R.string.home_blocks_count, day.exercises.size))
                                    distance?.let { add(formatDistanceMeters(it)) }
                                    pace?.let { add(com.treinos.app.ui.formatMinuteSecond(pace.toLong()) + "/km") }
                                }.joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                        SessionKind.MOBILITY -> {
                            val duration = day.exercises.firstOrNull()?.targetDurationSeconds?.let { it / 60 }
                            Text(
                                text = stringResource(
                                    R.string.home_routines_count,
                                    day.exercises.size,
                                    duration ?: 0,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                        SessionKind.STRENGTH -> {
                            Text(
                                text = pluralStringResource(
                                    R.plurals.home_exercises_count,
                                    day.exercises.size,
                                    day.exercises.size,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                ModalityBadge(
                    kind = when (kind) {
                        SessionKind.RUN -> "run"
                        SessionKind.MOBILITY -> "mobility"
                        SessionKind.STRENGTH -> "strength"
                    },
                    label = when (kind) {
                        SessionKind.RUN -> stringResource(R.string.modality_run)
                        SessionKind.MOBILITY -> stringResource(R.string.modality_mobility)
                        SessionKind.STRENGTH -> stringResource(R.string.modality_strength)
                    },
                    modifier = Modifier.align(Alignment.Bottom),
                )
            }

            if (day.day.isRestDay) {
                Text(
                                text = stringResource(R.string.home_rest_day),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(TreinosSpacing.space2xs),
                ) {
                    day.exercises
                        .sortedBy { it.exerciseOrder }
                        .take(6)
                        .forEach { exercise ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
                            ) {
                                ExerciseImage(
                                    imageUrl = exerciseMedia[exercise.exerciseId]?.imageUrl,
                                    exerciseName = displayExerciseName(exercise.exerciseId, exercise.exerciseName),
                                    size = 36.dp,
                                    modalityKind = when (kind) {
                                        SessionKind.RUN -> "run"
                                        SessionKind.MOBILITY -> "mobility"
                                        SessionKind.STRENGTH -> "strength"
                                    },
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(TreinosSpacing.space2xs),
                                ) {
                                    Text(
                                        text = displayExerciseName(exercise.exerciseId, exercise.exerciseName),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (exercise.targetReps.isNotBlank()) {
                                        Text(
                                            text = stringResource(R.string.home_sets_by_reps, exercise.sets, exercise.targetReps),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                                        )
                                    } else if (exercise.sets > 0) {
                                        Text(
                                            text = pluralStringResource(
                                                R.plurals.home_sets_count,
                                                exercise.sets,
                                                exercise.sets,
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = stringResource(R.string.home_start_modality, stringResource(tabLabel(modalityTabOf(kind)))),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}

/** H3-27: card de treino em andamento com número grande do descanso/progresso. */
@Composable
private fun InProgressCard(
    session: SessionWithExercises,
    onResume: () -> Unit,
    onAbandon: () -> Unit,
) {
    val done = session.exercises.sumOf { it.sets.size }
    var showAbandonConfirm by remember { mutableStateOf(false) }
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(TreinosSpacing.spaceM),
            verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
        ) {
                            Text(
                                text = stringResource(R.string.home_in_progress),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = stringResource(
                                    R.string.home_in_progress_detail,
                                    session.session.dayName,
                                    formatDateTime(session.session.startedAt),
                                    done,
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                            )
            Button(
                onClick = onResume,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.action_resume))
            }
            // H3-27: "Abandonar treino" também na Home, sempre com confirmação —
            // a sessão some do aparelho junto com as séries registradas.
            TextButton(
                onClick = { showAbandonConfirm = true },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
            ) {
                Text(
                    text = stringResource(R.string.action_abandon),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
    if (showAbandonConfirm) {
        ConfirmationDialog(
            visible = true,
            onDismiss = { showAbandonConfirm = false },
            onConfirm = onAbandon,
            title = stringResource(R.string.home_abandon_title),
            message = stringResource(R.string.home_abandon_body),
            confirmLabel = stringResource(R.string.home_abandon_confirm),
            isDestructive = true,
        )
    }
}

/**
 * H4-13: card de consistência da Home — sequência atual e melhor sequência de
 * dias com treino concluído, calculadas por [buildStreak] a partir das sessões
 * já recebidas pela tela. Só é renderizado quando `bestDays > 0` (regra 12).
 * H6-7: números protagonistas (display).
 */
@Composable
private fun StreakCard(streak: StreakSummary) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(TreinosSpacing.spaceM),
            verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
        ) {
            Text(
                text = stringResource(R.string.home_streak_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = pluralStringResource(
                    R.plurals.home_streak_current,
                    streak.currentDays,
                    streak.currentDays,
                ),
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = pluralStringResource(
                    R.plurals.home_streak_best,
                    streak.bestDays,
                    streak.bestDays,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Top metrics row: streak + measurements shortcut side by side as compact mini-cards.
 */
@Composable
private fun TopMetricsCard(
    streak: StreakSummary,
    latestWeightKg: Double?,
    onOpenMeasurements: () -> Unit,
    onOpenStreak: () -> Unit = {},
) {
    val streakOpenHistoryDescription = stringResource(R.string.streak_open_history)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
    ) {
        // Streak mini-card — H6-5 regra 5: abre o histórico no mês corrente.
        Card(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onOpenStreak)
                .semantics { contentDescription = streakOpenHistoryDescription },
        ) {
            Column(
                modifier = Modifier.padding(TreinosSpacing.spaceM),
                verticalArrangement = Arrangement.spacedBy(TreinosSpacing.space2xs),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Text(
                    text = streak.currentDays.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.home_streak_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Measurements mini-card
        Card(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onOpenMeasurements)
                .fillMaxHeight(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(TreinosSpacing.spaceM),
                verticalArrangement = Arrangement.spacedBy(TreinosSpacing.space2xs),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Text(
                    text = latestWeightKg?.let { formatKg(it) } ?: stringResource(R.string.home_weight_placeholder),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.home_weight_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Seletor de plano ativo: dropdown com o nome do plano + botão de gerenciar (ícone de editar).
 */
@Composable
private fun ActivePlanSelector(
    plans: List<WorkoutPlanWithDetails>,
    currentPlan: WorkoutPlanWithDetails,
    fallbackReasonLabel: String? = null,
    onSelectPlan: (Long) -> Unit,
    onDeletePlan: (Long) -> Unit,
    // H6-6: revisão sob demanda pelo menu ⋮ do card do plano ativo.
    onReviewNow: () -> Unit = {},
) {
    val entity = currentPlan.plan
    val review = formatReviewDate(entity.nextReviewAt)
    val due = reviewIsDue(entity.nextReviewAt)
    var showPlanMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var planToDelete: Long? by remember { mutableStateOf(null) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.padding(TreinosSpacing.spaceM),
            verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
        ) {
            // Row com dropdown do plano + botão de gerenciar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
            ) {
                // Área clicável do plano (ocupa o espaço restante) - abre dropdown
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clickable(onClick = { showPlanMenu = true })
                        .padding(vertical = TreinosSpacing.spaceXs, horizontal = TreinosSpacing.spaceS),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = entity.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Botão compacto de gerenciar (ícone de editar) - sempre abre o dropdown
                IconButton(
                    onClick = { showPlanMenu = true },
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.home_plan_manage),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Dropdown menu do seletor de plano
            DropdownMenu(
                expanded = showPlanMenu,
                onDismissRequest = { showPlanMenu = false },
            ) {
                plans.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.plan.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        onClick = {
                            showPlanMenu = false
                            onSelectPlan(option.plan.id)
                        },
                        leadingIcon = {
                            if (option.plan.id == entity.id) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        },
                    )
                }
                if (entity.kind != "extra") {
                    // H6-6 regra 1: gatilho sempre disponível com plano `main`.
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.review_menu_now)) },
                        onClick = {
                            showPlanMenu = false
                            onReviewNow()
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                    )
                }
                if (entity.kind == "extra") {
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(R.string.home_plan_delete_menu),
                                color = MaterialTheme.colorScheme.error,
                            )
                        },
                        onClick = {
                            showPlanMenu = false
                            planToDelete = entity.id
                            showDeleteDialog = true
                        },
                    )
                }
            }

            // Info do plano (volume, origem, review)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(TreinosSpacing.space2xs),
            ) {
                Text(
                    text = planVolumeLabel(currentPlan),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = when {
                        entity.source == "ai" -> stringResource(R.string.home_plan_ai)
                        fallbackReasonLabel != null -> stringResource(R.string.home_plan_local_reason, fallbackReasonLabel)
                        else -> stringResource(R.string.home_plan_local)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (review != null) {
                    Text(
                        text = if (due) {
                            stringResource(R.string.home_review_overdue, review)
                        } else {
                            stringResource(R.string.home_review_next, review)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (due) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }

    if (showDeleteDialog && planToDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.home_plan_delete_title)) },
            text = {
                Text(stringResource(R.string.home_plan_delete_body, currentPlan.plan.name))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeletePlan(planToDelete!!)
                        planToDelete = null
                    },
                ) {
                    Text(stringResource(R.string.common_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false; planToDelete = null }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

@Composable
private fun ReviewPlanCard(reviewDate: String, onGenerate: () -> Unit, onPostpone: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                if (reviewDate.isNotBlank()) stateDescription = reviewStateDescription(reviewDate, true)
            },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(TreinosSpacing.spaceM),
            verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
        ) {
            Text(
                text = stringResource(R.string.home_review_card_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.home_review_card_body, reviewDate),
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs)) {
                Button(
                    onClick = onGenerate,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Text(stringResource(R.string.home_review_cta))
                }
                OutlinedButton(
                    onClick = onPostpone,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Text(stringResource(R.string.home_review_postpone, REVIEW_POSTPONE_WEEKS))
                }
            }
        }
    }
}

/**
 * H6-6: card de revisão antecipada — sempre visível com plano `main`, mesmo
 * antes do prazo. "Revisar agora" roda a revisão com o histórico do ciclo.
 */
@Composable
private fun EarlyReviewCard(
    reviewDate: String,
    isReviewing: Boolean,
    onReview: () -> Unit,
    onPostpone: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                if (reviewDate.isNotBlank()) stateDescription = reviewStateDescription(reviewDate, false)
            },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(TreinosSpacing.spaceM),
            verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
        ) {
            Text(
                text = stringResource(R.string.review_early_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = if (reviewDate.isNotBlank()) {
                    stringResource(R.string.review_early_desc, reviewDate)
                } else {
                    stringResource(R.string.review_early_desc_soon)
                },
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs)) {
                BusyButton(
                    busy = isReviewing,
                    idleText = stringResource(R.string.review_menu_now),
                    busyText = stringResource(R.string.review_reviewing),
                    onClick = onReview,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                )
                OutlinedButton(
                    onClick = onPostpone,
                    enabled = !isReviewing,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Text(stringResource(R.string.home_review_postpone, REVIEW_POSTPONE_WEEKS))
                }
            }
        }
    }
}

@Composable
private fun DeloadNoticeCard(week: Int, onDismiss: () -> Unit) {    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(TreinosSpacing.spaceM),
            verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
        ) {
            Text(
                text = stringResource(R.string.home_cycle_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.home_cycle_body, week),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = stringResource(R.string.home_cycle_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text(stringResource(R.string.common_got_it))
            }
        }
    }
}

@Composable
private fun DayCard(
    day: WorkoutDayWithExercises,
    exerciseMedia: Map<String, ExerciseMedia>,
    isToday: Boolean = false,
    onStart: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onStart() },
    ) {
        Column(
            modifier = Modifier.padding(TreinosSpacing.spaceM),
            verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(TreinosSpacing.space2xs),
                ) {
                    Text(
                        text = day.day.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (isToday) {
                        TodayBadge()
                    } else {
                        WeekdayBadge(day.day.weekday)
                    }
                    Text(
                        text = pluralStringResource(
                            R.plurals.home_exercises_count,
                            day.exercises.size,
                            day.exercises.size,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (day.day.isRestDay) {
                Text(
                                text = stringResource(R.string.home_rest_day),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(TreinosSpacing.space2xs),
                ) {
                    day.exercises
                        .sortedBy { it.exerciseOrder }
                        .take(6)
                        .forEach { exercise ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
                            ) {
                                ExerciseImage(
                                    imageUrl = exerciseMedia[exercise.exerciseId]?.imageUrl,
                                    exerciseName = displayExerciseName(exercise.exerciseId, exercise.exerciseName),
                                    size = 36.dp,
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(TreinosSpacing.space2xs),
                                ) {
                                    Text(
                                        text = displayExerciseName(exercise.exerciseId, exercise.exerciseName),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (exercise.targetReps.isNotBlank()) {
                                        Text(
                                            text = stringResource(R.string.home_sets_by_reps, exercise.sets, exercise.targetReps),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                                        )
                                    } else if (exercise.sets > 0) {
                                        Text(
                                            text = pluralStringResource(
                                                R.plurals.home_sets_count,
                                                exercise.sets,
                                                exercise.sets,
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                }
                Button(
                    onClick = onStart,
                    modifier = Modifier.fillMaxWidth().padding(top = TreinosSpacing.space2xs).minimumInteractiveComponentSize(),
                ) {
                    Text(stringResource(R.string.action_start_workout))
                }
            }
        }
    }
}

@Composable
private fun ActivitySummaryCard(session: SessionWithExercises) {
    val modality = ActivityModality.fromStorageValue(session.session.modality)
    val title = session.session.title.ifBlank { session.session.dayName }.ifBlank { activityModalityLabel(modality) }
    // H3-31: corrida em km como o corredor pensa; demais modalidades em metros.
    val distance = if (modality == ActivityModality.RUN) {
        formatRunDistanceKm(session.session.totalDistanceMeters)
    } else {
        formatDistanceMeters(session.session.totalDistanceMeters)
    }
    val pace = when (modality) {
        ActivityModality.RUN ->
            formatPacePerKm(session.session.totalDurationSeconds, session.session.totalDistanceMeters)
        else -> null
    }
    val summary = buildList {
        add(formatDuration(session.session.totalDurationSeconds))
        distance?.let { add(it) }
        pace?.let { add(it) }
        session.session.sessionRpe?.let { add("RPE ${formatDecimal(it, 1)}") }
    }.joinToString(" • ")

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(TreinosSpacing.spaceM),
            verticalArrangement = Arrangement.spacedBy(TreinosSpacing.space2xs),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "$summary • ${formatDateTime(session.session.startedAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
