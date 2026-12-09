package com.treinos.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import android.content.Intent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.treinos.app.data.local.MANUAL_SESSION_SOURCE
import com.treinos.app.data.local.SET_TYPE_AMRAP
import com.treinos.app.data.local.SET_TYPE_DROP
import com.treinos.app.data.local.SET_TYPE_WARMUP
import com.treinos.app.data.local.SessionExerciseWithSets
import com.treinos.app.data.local.SessionWithExercises
import com.treinos.app.data.local.SetLogEntity
import com.treinos.app.data.local.WorkoutSessionEntity
import com.treinos.app.data.media.ExerciseMedia
import com.treinos.app.ui.TreinosSpacing
import com.treinos.app.ui.ActivityModality
import com.treinos.app.ui.appLocale
import com.treinos.app.ui.components.ConfirmationDialog
import com.treinos.app.ui.components.EmptyState
import com.treinos.app.ui.components.ExerciseImage
import com.treinos.app.ui.components.KeyValueRow
import com.treinos.app.ui.components.LoadingState
import com.treinos.app.ui.components.MAX_DRAWN_POINTS
import com.treinos.app.ui.components.MetricCard
import com.treinos.app.ui.components.ProgressBarChart
import com.treinos.app.ui.components.ProgressLineChart
import com.treinos.app.ui.displayExerciseName
import com.treinos.app.ui.components.ScreenTopBar
import com.treinos.app.ui.components.SectionTitle
import com.treinos.app.ui.components.SetEditDialog
import com.treinos.app.ui.components.TreinosCard
import com.treinos.app.ui.SetInput
import com.treinos.app.ui.decorativeContentDescription
import com.treinos.app.ui.formatDateTime
import com.treinos.app.ui.formatDateShort
import com.treinos.app.ui.formatDecimal
import com.treinos.app.ui.formatDistanceMeters
import com.treinos.app.ui.formatDuration
import com.treinos.app.ui.formatKg
import com.treinos.app.ui.formatMonthYear
import com.treinos.app.ui.formatPacePer100m
import com.treinos.app.ui.formatPacePerKm
import com.treinos.app.ui.formatRunDistanceKm
import com.treinos.app.ui.formatVolumeKg
import com.treinos.app.ui.history.ExerciseChartMetric
import com.treinos.app.ui.history.HistoryMetrics
import com.treinos.app.ui.history.ReportPeriod
import com.treinos.app.ui.history.STATUS_COMPLETED
import com.treinos.app.ui.history.STATUS_IN_PROGRESS
import com.treinos.app.ui.history.buildHistoryMetrics
import com.treinos.app.ui.history.buildMonthGrid
import com.treinos.app.ui.history.buildPeriodReport
import com.treinos.app.ui.history.exerciseProgressSeries
import com.treinos.app.ui.history.exercisesWithHistory
import com.treinos.app.ui.history.firstDayOfMonth
import com.treinos.app.ui.history.isBeforeCurrentMonth
import com.treinos.app.ui.history.lastDayOfMonth
import com.treinos.app.ui.history.muscleVolumeBars
import com.treinos.app.ui.history.sessionDates
import com.treinos.app.ui.history.sessionDay
import com.treinos.app.ui.history.weekDayLabels
import com.treinos.app.ui.progression.personalRecord
import com.treinos.app.ui.UiState
import androidx.compose.ui.res.stringResource
import com.treinos.app.R
import java.time.LocalDate
import java.time.DayOfWeek
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryScreen(
    sessions: List<SessionWithExercises>,
    sessionsState: UiState<List<SessionWithExercises>> = UiState.Content(emptyList()),
    onBack: () -> Unit,
    exerciseMedia: Map<String, ExerciseMedia> = emptyMap(),
    onOpenExerciseDetail: (String) -> Unit = {},
    // H4-3: abre o drill-down do histórico do exercício.
    onOpenExerciseHistory: (String) -> Unit = {},
    onEditActivity: (Long) -> Unit = {},
    onDeleteActivity: (Long) -> Unit = {},
    onDeleteSession: (Long) -> Unit = {},
    muscleByExerciseId: Map<String, String> = emptyMap(),
    onGenerate: () -> Unit = {},
    onUpdateSet: (SetLogEntity, SetInput) -> Unit = { _, _ -> },
    onDeleteSet: (SetLogEntity) -> Unit = {},
    // H6-5 regra 5: drill-down do streak define o mês de entrada; null preserva
    // o mês navegado na última visita.
    requestedMonth: YearMonth? = null,
) {
    // H3-29: Loading até o primeiro emit do Room — o empty state ("Nenhum
    // treino registrado") só aparece quando o banco realmente está vazio.
    if (sessionsState is UiState.Loading) {
        LoadingState(modifier = Modifier.fillMaxSize())
        return
    }
    // H6-5: mês/filtro/dia sobrevivem à rotação (LocalDate e YearMonth são Serializable).
    val today = remember { LocalDate.now() }
    var month by rememberSaveable { mutableStateOf(requestedMonth ?: YearMonth.from(today)) }
    var modalityFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedDate by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(requestedMonth) {
        if (requestedMonth != null) {
            month = requestedMonth
            selectedDate = null
        }
    }

    val modalities = sessions.map { it.session.modality }.distinct()
    val modalitySessions = if (modalityFilter == null) {
        sessions
    } else {
        sessions.filter { it.session.modality == modalityFilter }
    }

    val firstDay = firstDayOfMonth(month.year, month.monthValue)
    val lastDay = lastDayOfMonth(month.year, month.monthValue)
    val monthSessions = modalitySessions.filter { sessionDay(it) in firstDay..lastDay }
    val metrics = buildHistoryMetrics(modalitySessions, muscleByExerciseId, firstDay, lastDay)
    // H4-2: semana corrente (segunda a domingo de hoje) para as barras de volume.
    val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val weekEnd = weekStart.plusDays(6)
    val completedDates = sessionDates(monthSessions.filter { it.session.status == STATUS_COMPLETED })
    val inProgressDates = sessionDates(monthSessions.filter { it.session.status == STATUS_IN_PROGRESS })
    val query = searchQuery.trim()
    val queryFiltered = if (query.isEmpty()) monthSessions else monthSessions.filter { session ->
        sessionMatchesQuery(session, query)
    }
    val visible = selectedDate?.let { day -> queryFiltered.filter { sessionDay(it) == day } } ?: queryFiltered

    Scaffold(
        topBar = { ScreenTopBar(title = stringResource(R.string.screen_history), onBack = onBack, showBack = false) },
    ) { padding ->
            if (sessions.isEmpty()) {
                EmptyState(
                    title = stringResource(R.string.history_empty_title),
                    description = stringResource(R.string.history_empty_body),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    action = {
                        Button(onClick = onGenerate, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Text(stringResource(R.string.history_empty_cta))
                        }
                    },
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(TreinosSpacing.spaceM),
                    verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
                ) {
                    item {
                        MonthNavigator(
                            month = month,
                            canGoNext = isBeforeCurrentMonth(month.year, month.monthValue, today),
                            onNavigate = { deltaMonths ->
                                month = month.plusMonths(deltaMonths)
                                selectedDate = null
                            },
                        )
                    }

                    item {
                        MonthCalendar(
                            month = month,
                            today = today,
                            selectedDate = selectedDate,
                            completedDates = completedDates,
                            inProgressDates = inProgressDates,
                            onSelectDay = { date ->
                                selectedDate = if (selectedDate == date) null else date
                            },
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text(stringResource(R.string.history_search_label)) },
                            placeholder = { Text(stringResource(R.string.history_search_placeholder)) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = stringResource(R.string.history_search_clear),
                                        )
                                    }
                                }
                            },
                        )
                    }

                    // H3-28: chips logo após o calendário — filtrar muda o que está
                    // na área visível, sem rolar uma tela.
                    if (modalities.size > 1) {
                        item {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
                            ) {
                                FilterChip(
                                    selected = modalityFilter == null,
                                    onClick = { modalityFilter = null },
                                    label = { Text(stringResource(R.string.history_filter_all)) },
                                )
                                modalities.forEach { modality ->
                                    FilterChip(
                                        selected = modalityFilter == modality,
                                        onClick = { modalityFilter = modality },
                                        label = {
                                            Text(activityModalityLabel(ActivityModality.fromStorageValue(modality)))
                                        },
                                    )
                                }
                            }
                        }
                    }

                    selectedDate?.let { date ->
                        item {
                            FilterChip(
                                selected = true,
                                onClick = { selectedDate = null },
                                label = { Text(stringResource(R.string.history_day_label, formatDateShort(date))) },
                            )
                        }
                    }

                    if (selectedDate == null) {
                        item {
                            MetricsCards(metrics)
                        }
                        if (metrics.volumeByMuscle.isNotEmpty()) {
                            item { VolumeByMuscle(metrics) }
                        }
                        // H4-2: gráficos de progresso — só na visão do mês inteiro;
                        // com um dia selecionado o foco é a lista daquele dia.
                        item {
                            ExerciseEvolutionSection(
                                monthSessions = monthSessions,
                                firstDay = firstDay,
                                lastDay = lastDay,
                            )
                        }
                        item {
                            WeeklyMuscleVolumeSection(
                                sessions = modalitySessions,
                                muscleByExerciseId = muscleByExerciseId,
                                weekStart = weekStart,
                                weekEnd = weekEnd,
                            )
                        }
                    }

                    if (visible.isNotEmpty() && (searchQuery.isNotBlank() || selectedDate != null || modalityFilter != null)) {
                        item {
                            Text(
                                text = stringResource(R.string.history_filter_count, visible.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (visible.isEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs)) {
                                Text(
                                    text = when {
                                        monthSessions.isEmpty() -> stringResource(
                                            R.string.history_no_train_month,
                                            formatMonthYear(month.year, month.monthValue),
                                        )
                                        searchQuery.isNotBlank() -> stringResource(R.string.history_search_empty)
                                        else -> stringResource(R.string.history_no_record_day)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (searchQuery.isNotBlank() || selectedDate != null || modalityFilter != null) {
                                    TextButton(onClick = {
                                        searchQuery = ""
                                        selectedDate = null
                                        modalityFilter = null
                                    }) {
                                        Text(stringResource(R.string.history_search_clear))
                                    }
                                }
                            }
                        }
                    }

                    items(visible, key = { it.session.id }) { session ->
                        HistorySessionRow(
                            session = session,
                            exerciseMedia = exerciseMedia,
                            onOpenExerciseDetail = onOpenExerciseDetail,
                            onOpenExerciseHistory = onOpenExerciseHistory,
                            onEditActivity = onEditActivity,
                            onDeleteActivity = onDeleteActivity,
                            onUpdateSet = onUpdateSet,
                            onDeleteSet = onDeleteSet,
                            onDeleteSession = { onDeleteSession(session.session.id) },
                            sessionPrCount = sessionPrCount(session, sessions),
                        )
                    }

                    if (selectedDate == null) {
                        // H4-13: resumo do período (mês/ano) no fim da lista — as
                        // sessões continuam escaneáveis no topo (H3-28) e o toggle
                        // não muda o calendário.
                        item {
                            PeriodReportCard(
                                sessions = modalitySessions,
                                muscleByExerciseId = muscleByExerciseId,
                                reference = month.atDay(1),
                            )
                        }
                    }

                    if (selectedDate != null) {
                        // H3-28: com dia selecionado, a lista daquele dia vem antes
                        // das métricas e do volume.
                        item {
                            MetricsCards(metrics)
                        }
                        if (metrics.volumeByMuscle.isNotEmpty()) {
                            item { VolumeByMuscle(metrics) }
                        }
                    }
                }
            }
    }
}

/** H3-28: ranking de volume por músculo, extraído para poder reordenar a tela. */
@Composable
private fun VolumeByMuscle(metrics: HistoryMetrics) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(TreinosSpacing.space2xs),
    ) {
        SectionTitle(stringResource(R.string.history_volume_section))
        metrics.volumeByMuscle.entries
            .sortedByDescending { it.value }
            .forEach { (muscle, volume) ->
                KeyValueRow(label = muscle, value = formatVolumeKg(volume))
            }
    }
}

/**
 * H4-2: evolução do exercício no mês selecionado — seletor dropdown, métrica
 * (melhor série ou volume) e gráfico de linha. Sem exercício de musculação no
 * mês, a seção não aparece.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseEvolutionSection(
    monthSessions: List<SessionWithExercises>,
    firstDay: LocalDate,
    lastDay: LocalDate,
) {
    val options = remember(monthSessions, firstDay, lastDay) {
        exercisesWithHistory(monthSessions, firstDay, lastDay)
    }
    if (options.isEmpty()) return

    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var metric by rememberSaveable { mutableStateOf(ExerciseChartMetric.BEST_SET_KG) }
    val selected = options.firstOrNull { it.exerciseId == selectedId } ?: options.first()
    val series = remember(monthSessions, selected.exerciseId, metric, firstDay, lastDay) {
        exerciseProgressSeries(monthSessions, selected.exerciseId, metric, firstDay, lastDay)
    }
    val metricLabel = if (metric == ExerciseChartMetric.BEST_SET_KG) {
        stringResource(R.string.chart_metric_best)
    } else {
        stringResource(R.string.history_metric_volume)
    }
    // A formatação do valor fica no chamador: o gráfico não formata sozinho.
    val valueLabel: (Double) -> String = if (metric == ExerciseChartMetric.BEST_SET_KG) {
        { value -> formatKg(value) }
    } else {
        { value -> formatVolumeKg(value) }
    }

    var expanded by rememberSaveable { mutableStateOf(false) }
    val selectedExercise = options.firstOrNull { it.exerciseId == selectedId } ?: options.first()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(TreinosSpacing.space2xs),
    ) {
        SectionTitle(stringResource(R.string.chart_exercise_title))
        // Seletor dropdown do exercício (card clicável + DropdownMenu)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = TreinosSpacing.spaceXs)
                .background(
                    MaterialTheme.colorScheme.surfaceContainerHighest,
                    RoundedCornerShape(TreinosSpacing.spaceXs),
                )
                .clickable(onClick = { expanded = true }),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = TreinosSpacing.spaceM, vertical = TreinosSpacing.spaceS),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = selectedExercise.name,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    onClick = {
                        selectedId = option.exerciseId
                        expanded = false
                    },
                )
            }
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
        ) {
            ExerciseChartMetric.entries.forEach { candidate ->
                FilterChip(
                    selected = candidate == metric,
                    onClick = { metric = candidate },
                    label = {
                        Text(
                            if (candidate == ExerciseChartMetric.BEST_SET_KG) {
                                stringResource(R.string.chart_metric_best)
                            } else {
                                stringResource(R.string.history_metric_volume)
                            },
                        )
                    },
                )
            }
        }
        if (series.points.size < 2) {
            // Um ponto isolado não é tendência (H4-2, regra 6).
            Text(
                text = stringResource(R.string.chart_few_data),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            // Mesma janela desenhada pelo gráfico (últimos MAX_DRAWN_POINTS).
            val drawn = series.points.takeLast(MAX_DRAWN_POINTS)
            val description = stringResource(
                R.string.chart_line_a11y,
                selected.name,
                metricLabel,
                drawn.size,
                valueLabel(drawn.first().value),
                drawn.first().label,
                valueLabel(drawn.last().value),
                drawn.last().label,
            )
            ProgressLineChart(
                points = series.points,
                valueLabel = valueLabel,
                contentDescription = description,
            )
            // H6-5: a janela desenhada é explícita — nunca parecer que o
            // gráfico mostra todo o histórico quando ele trunca.
            if (series.points.size > MAX_DRAWN_POINTS) {
                Text(
                    text = stringResource(R.string.chart_truncated_format, MAX_DRAWN_POINTS),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * H4-2: volume por músculo na semana corrente (segunda a domingo) — barras em
 * `Canvas` com o ranking textual logo abaixo (o gráfico nunca é o único
 * canal). Sem treinos de musculação na semana, mostra o estado vazio.
 */
@Composable
private fun WeeklyMuscleVolumeSection(
    sessions: List<SessionWithExercises>,
    muscleByExerciseId: Map<String, String>,
    weekStart: LocalDate,
    weekEnd: LocalDate,
) {
    val bars = remember(sessions, muscleByExerciseId, weekStart, weekEnd) {
        muscleVolumeBars(sessions, muscleByExerciseId, weekStart, weekEnd)
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(TreinosSpacing.space2xs),
    ) {
        SectionTitle(stringResource(R.string.chart_weekly_title))
        if (bars.isEmpty()) {
            Text(
                text = stringResource(R.string.chart_week_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            // Descrição por músculo para o TalkBack (regra 14 da spec).
            val parts = ArrayList<String>(bars.size)
            bars.forEach { bar ->
                parts.add(
                    stringResource(
                        R.string.chart_bar_a11y,
                        bar.muscle,
                        formatVolumeKg(bar.volumeKg),
                        bar.sets,
                    ),
                )
            }
            val description = stringResource(R.string.chart_bars_a11y, parts.joinToString("; "))
            ProgressBarChart(
                bars = bars,
                valueLabel = { volume -> formatVolumeKg(volume) },
                contentDescription = description,
            )
            bars.forEach { bar ->
                KeyValueRow(
                    label = bar.muscle,
                    value = formatVolumeKg(bar.volumeKg) +
                        " • " + stringResource(R.string.history_series_count, bar.sets),
                )
            }
        }
    }
}

/**
 * H4-13: resumo do mês ou do ano — treinos concluídos, volume, dias ativos,
 * média por semana e PRs batidos no período, calculados por
 * [buildPeriodReport] a partir das sessões já carregadas (offline, nada é
 * gravado). O toggle Mês/Ano é independente do calendário: navegar o mês
 * muda a referência do relatório mensal e o anual usa o ano do mês exibido.
 */
@Composable
private fun PeriodReportCard(
    sessions: List<SessionWithExercises>,
    muscleByExerciseId: Map<String, String>,
    reference: LocalDate,
) {
    var period by rememberSaveable { mutableStateOf(ReportPeriod.MONTH) }
    val report = remember(sessions, muscleByExerciseId, period, reference) {
        buildPeriodReport(sessions, muscleByExerciseId, period, reference)
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(TreinosSpacing.space2xs),
    ) {
        SectionTitle(stringResource(R.string.history_report_title))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
        ) {
            FilterChip(
                selected = period == ReportPeriod.MONTH,
                onClick = { period = ReportPeriod.MONTH },
                label = { Text(stringResource(R.string.history_report_month)) },
            )
            FilterChip(
                selected = period == ReportPeriod.YEAR,
                onClick = { period = ReportPeriod.YEAR },
                label = { Text(stringResource(R.string.history_report_year)) },
            )
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(TreinosSpacing.spaceM),
                verticalArrangement = Arrangement.spacedBy(TreinosSpacing.space2xs),
            ) {
                KeyValueRow(
                    label = stringResource(R.string.history_report_workouts),
                    value = report.metrics.completedCount.toString(),
                )
                KeyValueRow(
                    label = stringResource(R.string.history_report_volume),
                    value = formatVolumeKg(report.metrics.totalVolumeKg),
                )
                KeyValueRow(
                    label = stringResource(R.string.history_report_active_days),
                    value = report.activeDays.toString(),
                )
                KeyValueRow(
                    label = stringResource(R.string.history_report_weekly_average),
                    value = formatDecimal(report.sessionsPerWeek, 1),
                )
                KeyValueRow(
                    label = stringResource(R.string.history_report_new_prs),
                    value = report.newPrCount.toString(),
                )
            }
        }
    }
}

@Composable
private fun HistorySessionRow(
    session: SessionWithExercises,
    exerciseMedia: Map<String, ExerciseMedia>,
    onOpenExerciseDetail: (String) -> Unit,
    onOpenExerciseHistory: (String) -> Unit,
    onUpdateSet: (SetLogEntity, SetInput) -> Unit,
    onDeleteSet: (SetLogEntity) -> Unit,
    onEditActivity: (Long) -> Unit,
    onDeleteActivity: (Long) -> Unit,
    onDeleteSession: (Long) -> Unit,
    sessionPrCount: Int = 0,
) {
    if (session.session.source == MANUAL_SESSION_SOURCE) {
        ActivityCard(
            session = session.session,
            onEdit = { onEditActivity(session.session.id) },
            onDelete = { onDeleteActivity(session.session.id) },
        )
    } else {
        SessionCard(
            session = session,
            exerciseMedia = exerciseMedia,
            sessionPrCount = sessionPrCount,
            onOpenExerciseDetail = onOpenExerciseDetail,
            onOpenExerciseHistory = onOpenExerciseHistory,
            onUpdateSet = onUpdateSet,
            onDeleteSet = onDeleteSet,
            onDeleteSession = { onDeleteSession(session.session.id) },
        )
    }
}

@Composable
private fun MonthNavigator(
    month: YearMonth,
    canGoNext: Boolean,
    onNavigate: (Long) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.space2xs),
    ) {
        IconButton(onClick = { onNavigate(-1L) }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.history_nav_prev))
        }
        Text(
            text = formatMonthYear(month.year, month.monthValue),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { onNavigate(1L) }, enabled = canGoNext) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.history_nav_next))
        }
    }
}

@Composable
private fun MonthCalendar(
    month: YearMonth,
    today: LocalDate,
    selectedDate: LocalDate?,
    completedDates: Set<LocalDate>,
    inProgressDates: Set<LocalDate>,
    onSelectDay: (LocalDate) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(TreinosSpacing.spaceS),
            verticalArrangement = Arrangement.spacedBy(TreinosSpacing.space2xs),
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                weekDayLabels().forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            buildMonthGrid(month.year, month.monthValue).chunked(7).forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    week.forEach { date ->
                        val hasSession = date != null && (date in completedDates || date in inProgressDates)
                        DayCell(
                            date = date,
                            isToday = date == today,
                            isSelected = date != null && date == selectedDate,
                            hasCompleted = date != null && date in completedDates,
                            hasInProgress = date != null && date in inProgressDates,
                            modifier = Modifier.weight(1f),
                            onClick = { date?.let(onSelectDay) },
                            clickable = hasSession,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate?,
    isToday: Boolean,
    isSelected: Boolean,
    hasCompleted: Boolean,
    hasInProgress: Boolean,
    clickable: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val contentColor = when {
        date == null -> Color.Transparent
        isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
        isToday -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val workoutCount = (if (hasCompleted) 1 else 0) + (if (hasInProgress) 1 else 0)
    // H3-52: descrições de estado resolvidas na composição — o bloco de
    // semântica roda fora dela e não pode chamar `stringResource`.
    val selectedDesc = stringResource(R.string.history_session_selected)
    val inProgressDesc = stringResource(R.string.history_session_in_progress)
    val completedDesc = stringResource(R.string.history_session_done)
    // H6-3: rótulo e contagem vêm dos recursos do idioma atual.
    val dayDescription = date?.let { day ->
        val pattern = if (appLocale.language.equals("pt", ignoreCase = true)) {
            "d 'de' MMMM"
        } else {
            "MMMM d"
        }
        val label = day.format(DateTimeFormatter.ofPattern(pattern, appLocale))
        if (workoutCount == 1) {
            stringResource(R.string.history_day_a11y_format_one, label, workoutCount)
        } else if (workoutCount > 0) {
            stringResource(R.string.history_day_a11y_format, label, workoutCount)
        } else {
            stringResource(R.string.history_day_a11y_none_format, label)
        }
    }
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .wrapContentSize(Alignment.Center)
            .clip(RoundedCornerShape(TreinosSpacing.spaceXs))
            .background(
                if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
            )
            .then(
                if (date != null && clickable) {
                    Modifier
                        .clickable(onClick = onClick)
                        .semantics {
                            role = Role.Button
                            contentDescription = dayDescription.orEmpty()
                            stateDescription = when {
                                isSelected -> selectedDesc
                                else -> if (hasInProgress && !hasCompleted) inProgressDesc else completedDesc
                            }
                        }
                } else {
                    Modifier.clearAndSetSemantics { }
                },
            )
            .padding(vertical = TreinosSpacing.space2xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = date?.dayOfMonth?.toString() ?: "",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
            color = contentColor,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            if (hasCompleted) DayDot(filled = true)
            if (hasInProgress) DayDot(filled = false)
        }
    }
}

/** Ponto cheio = dia com treino concluído; ponto oco = só treino em andamento. */
@Composable
private fun DayDot(filled: Boolean) {
    val color = if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
    Box(
        modifier = Modifier
            .size(7.dp)
            .then(
                if (filled) Modifier.background(color, CircleShape)
                else Modifier.border(1.5.dp, color, CircleShape)
            ),
    )
}

@Composable
private fun MetricsCards(metrics: HistoryMetrics) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
        ) {
            MetricCard(
                label = stringResource(R.string.history_metric_workouts),
                value = metrics.completedCount.toString(),
                detail = if (metrics.sessionCount > metrics.completedCount) {
                    stringResource(
                        R.string.history_metric_sets_progress,
                        metrics.sessionCount - metrics.completedCount,
                    )
                } else {
                    null
                },
                modifier = Modifier.weight(1f),
            )
            MetricCard(
                label = stringResource(R.string.history_metric_sets),
                value = metrics.totalSets.toString(),
                detail = stringResource(R.string.history_metric_sets_reps, metrics.totalReps),
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
        ) {
            MetricCard(
                label = stringResource(R.string.history_metric_volume),
                value = formatVolumeKg(metrics.totalVolumeKg),
                detail = stringResource(R.string.history_metric_volume_detail),
                modifier = Modifier.weight(1f),
            )
            MetricCard(
                label = stringResource(R.string.history_metric_duration),
                value = formatDuration(metrics.totalDurationSeconds),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Card do registro avulso: resumo e notas, sem séries e sem expansão de exercícios. */
@Composable
private fun ActivityCard(
    session: WorkoutSessionEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var showDeleteDialog by remember(session.id) { mutableStateOf(false) }
    val modality = ActivityModality.fromStorageValue(session.modality)
    val title = session.title.ifBlank { session.dayName }.ifBlank { activityModalityLabel(modality) }
    // H3-31: corrida em km como o corredor pensa; demais modalidades em metros.
    val distance = if (modality == ActivityModality.RUN) {
        formatRunDistanceKm(session.totalDistanceMeters)
    } else {
        formatDistanceMeters(session.totalDistanceMeters)
    }
    val pace = when (modality) {
        ActivityModality.SWIM ->
            formatPacePer100m(session.totalDurationSeconds, session.totalDistanceMeters)
        ActivityModality.RUN ->
            formatPacePerKm(session.totalDurationSeconds, session.totalDistanceMeters)
        else -> null
    }
    val summary = buildList {
        add(formatDuration(session.totalDurationSeconds))
        distance?.let { add(it) }
        pace?.let { add(it) }
        session.sessionRpe?.let { add("RPE ${formatDecimal(it, 1)}") }
    }.joinToString(" • ")

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(TreinosSpacing.spaceM),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "$title • $summary",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = formatDateTime(session.startedAt),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            session.poolLengthMeters?.let {
                Text(text = stringResource(R.string.history_pool_length, it), style = MaterialTheme.typography.bodySmall)
            }
            session.stroke?.let { stroke ->
                Text(
                    text = stringResource(R.string.history_stroke_label, strokeDisplayName(stroke)),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (session.notes.isNotBlank()) {
                Text(
                    text = session.notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs)) {
                TextButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) { Text(stringResource(R.string.history_activity_edit)) }
                TextButton(onClick = { showDeleteDialog = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Text(stringResource(R.string.common_delete), color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (showDeleteDialog) {
        ConfirmationDialog(
            visible = true,
            onDismiss = { showDeleteDialog = false },
            onConfirm = onDelete,
            title = stringResource(R.string.history_activity_delete_title),
            message = stringResource(R.string.history_activity_delete_body, title),
            confirmLabel = stringResource(R.string.common_delete),
            isDestructive = true,
        )
    }
}

private fun sessionPrCount(session: SessionWithExercises, allSessions: List<SessionWithExercises>): Int {
    val zone = java.time.ZoneId.systemDefault()
    val day = sessionDay(session) ?: return 0
    return session.exercises.count { ex ->
        val pr = personalRecord(allSessions, ex.exercise.exerciseId) ?: return@count false
        val achieved = pr.achievedAtMillis ?: return@count false
        java.time.Instant.ofEpochMilli(achieved).atZone(zone).toLocalDate() == day
    }
}

@Composable
private fun SessionCard(
    session: SessionWithExercises,
    exerciseMedia: Map<String, ExerciseMedia>,
    sessionPrCount: Int = 0,
    onOpenExerciseDetail: (String) -> Unit,
    onOpenExerciseHistory: (String) -> Unit,
    onUpdateSet: (SetLogEntity, SetInput) -> Unit,
    onDeleteSet: (SetLogEntity) -> Unit,
    onDeleteSession: () -> Unit,
) {
    var expanded by remember(session.session.id) { mutableStateOf(false) }
    // H3-54: a folha "Editar séries" só existe para sessão concluída. Como na
    // H3-31, guardamos ids (Bundle-friendly) e rederivamos os objetos a cada
    // composição — girar não perde o alvo e série recém-excluída fecha o diálogo.
    var showEditSheet by rememberSaveable(session.session.id) { mutableStateOf(false) }
    var editSetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deleteSetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var confirmDeleteSession by rememberSaveable(session.session.id) { mutableStateOf(false) }
    val totalSets = session.exercises.sumOf { it.sets.size }
    val completed = session.session.status == STATUS_COMPLETED
    val expandedDesc = stringResource(R.string.history_state_expanded)
    val collapsedDesc = stringResource(R.string.history_state_collapsed)
    val durationText = stringResource(
        R.string.history_session_duration,
        formatDuration(session.session.totalDurationSeconds),
    )
    val setsText = stringResource(R.string.history_series_count, totalSets)
    val totalVolumeKg = session.exercises.sumOf { ex -> ex.sets.sumOf { (it.weightKg ?: 0.0) * (it.reps ?: 0) } }
    val totalReps = session.exercises.sumOf { ex -> ex.sets.sumOf { (it.reps ?: 0).toLong() } }.toInt()

    TreinosCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(TreinosSpacing.spaceM),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // H4-3: só o cabeçalho alterna expand/recolher — o clickable fica
            // aqui, não no card inteiro, para não interceptar os botões das
            // linhas de exercício (Ver histórico, editar séries).
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {
                        role = Role.Button
                        stateDescription = if (expanded) expandedDesc else collapsedDesc
                    }
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = session.session.dayName.ifBlank { stringResource(R.string.screen_workout) },
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.space2xs),
                ) {
                    Text(
                        text = if (completed) stringResource(R.string.history_badge_done)
                        else stringResource(R.string.history_badge_in_progress),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Default.KeyboardArrowUp
                        else Icons.Default.KeyboardArrowDown,
                        contentDescription = decorativeContentDescription(),
                    )
                }
            }

            Text(
                text = session.session.planName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val prBadge = if (sessionPrCount > 0) " • " + stringResource(R.string.history_session_pr_count, sessionPrCount) else ""
            Text(
                text = buildString {
                    append("${formatDateTime(session.session.startedAt)} • ")
                    append(durationText)
                    // H3-31: corrida planejada mostra a distância em km.
                    session.session.totalDistanceMeters
                        ?.takeIf { it > 0.0 }
                        ?.let { append(" • ${formatRunDistanceKm(it)}") }
                    append(" • $setsText")
                    append(prBadge)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (totalVolumeKg > 0.0 || totalReps > 0) {
                Text(
                    text = buildString {
                        if (totalVolumeKg > 0.0) append(formatVolumeKg(totalVolumeKg))
                        if (totalReps > 0) {
                            if (isNotEmpty()) append(" • ")
                            append(stringResource(R.string.history_session_total_reps, totalReps))
                        }
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            // H4-11: nota da sessão no histórico — só quando existe; sessões
            // antigas sem nota não ganham linha vazia.
            if (session.session.notes.isNotBlank()) {
                Text(
                    text = stringResource(R.string.history_note_label, session.session.notes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (expanded) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                session.exercises
                    .sortedBy { it.exercise.exerciseOrder }
                    .forEach { exercise ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .semantics(mergeDescendants = true) {},
                            horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // H4-3: imagem + nome abrem o detalhe do exercício.
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .semantics { role = Role.Button }
                                    .clickable(
                                        onClickLabel = stringResource(R.string.a11y_open_exercise_details),
                                        onClick = { onOpenExerciseDetail(exercise.exercise.exerciseId) },
                                    ),
                                horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ExerciseImage(
                                    imageUrl = exerciseMedia[exercise.exercise.exerciseId]?.imageUrl,
                                    exerciseName = displayExerciseName(exercise.exercise.exerciseId, exercise.exercise.exerciseName),
                                    contentDescription = decorativeContentDescription(),
                                    size = 48.dp,
                                )
                                Column {
                                    Text(
                                        text = displayExerciseName(exercise.exercise.exerciseId, exercise.exercise.exerciseName),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    if (exercise.sets.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.history_series_empty),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    } else {
                                        exercise.sets.sortedBy { it.setNumber }.forEach { set ->
                                            Text(
                                                text = historySetLabel(set),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                            // H4-3: ação secundária da linha de exercício — drill-down do
                            // exercício. O toque no botão não abre o detalhe.
                            val openHistoryDesc = stringResource(R.string.a11y_exercise_history_action)
                            TextButton(
                                onClick = { onOpenExerciseHistory(exercise.exercise.exerciseId) },
                                modifier = Modifier.semantics {
                                    contentDescription = openHistoryDesc
                                },
                            ) {
                                Text(stringResource(R.string.history_exercise_history_action))
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = TreinosSpacing.space2xs))
                    }

                // H3-54: corrigir registro de treino passado — só sessão concluída.
                if (completed) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = { confirmDeleteSession = true },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Text(
                                text = stringResource(R.string.history_delete_session),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        TextButton(
                            onClick = { showEditSheet = true },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Text(stringResource(R.string.history_edit_sets))
                        }
                    }
                }
            }
        }
    }

    if (showEditSheet) {
        SessionSetsEditSheet(
            session = session,
            onDismiss = {
                showEditSheet = false
                editSetId = null
                deleteSetId = null
            },
            onEditSet = { _, set -> editSetId = set.id },
        )
    }

    val sessionLabel = session.session.dayName.ifBlank { stringResource(R.string.screen_workout) }
    ConfirmationDialog(
        visible = confirmDeleteSession,
        onDismiss = { confirmDeleteSession = false },
        onConfirm = {
            confirmDeleteSession = false
            expanded = false
            onDeleteSession()
        },
        title = stringResource(R.string.history_delete_session_title),
        message = stringResource(R.string.history_delete_session_body, sessionLabel),
        confirmLabel = stringResource(R.string.history_delete_session),
        isDestructive = true,
    )

    val editTarget = editSetId?.let { id ->
        session.exercises.firstNotNullOfOrNull { exercise ->
            exercise.sets.firstOrNull { it.id == id }?.let { exercise to it }
        }
    }
    editTarget?.let { (exercise, set) ->
        SetEditDialog(
            key = "history-edit-${set.id}",
            title = stringResource(R.string.workout_set_edit_title, set.setNumber, displayExerciseName(exercise.exercise.exerciseId, exercise.exercise.exerciseName)),
            helper = stringResource(R.string.workout_set_dialog_edit_helper),
            suggestion = null,
            initialReps = set.reps?.toString().orEmpty(),
            initialWeight = set.weightKg?.let { formatDecimal(it, 1) }.orEmpty(),
            initialRpe = set.rpe?.let { formatDecimal(it, 1) }.orEmpty(),
            initialSetType = set.setType,
            initialRir = set.rir?.toString().orEmpty(),
            confirmLabel = stringResource(R.string.workout_set_dialog_save_changes),
            onDelete = {
                editSetId = null
                deleteSetId = set.id
            },
            onDismiss = { editSetId = null },
            onConfirm = { input ->
                onUpdateSet(set, input)
                editSetId = null
            },
        )
    }

    val deleteTarget = deleteSetId?.let { id ->
        session.exercises.flatMap { it.sets }.firstOrNull { it.id == id }
    }
    if (deleteTarget != null) {
        ConfirmationDialog(
            visible = true,
            onDismiss = { deleteSetId = null },
            onConfirm = {
                onDeleteSet(deleteTarget)
                deleteSetId = null
            },
            title = stringResource(R.string.workout_set_delete_title),
            message = stringResource(R.string.workout_set_delete_body, deleteTarget.setNumber),
            confirmLabel = stringResource(R.string.common_delete),
        )
    }
}

/**
 * H3-54: folha "Editar séries" da sessão concluída — lista os exercícios e as
 * séries gravadas; tocar numa série abre o mesmo diálogo da H3-27, com as
 * mesmas validações. A lista vem do Room: editar/excluir recalcula na hora.
 */
private fun buildWorkoutShareText(session: SessionWithExercises): String {
    val date = sessionDay(session)
    val title = session.session.title.ifBlank {
        session.session.dayName.ifBlank { session.session.planName.ifBlank { session.session.source } }
    }
    val sb = StringBuilder()
    sb.appendLine(title)
    sb.appendLine("Data: $date")
    sb.appendLine("Status: ${session.session.status}")
    session.session.totalDurationSeconds?.let { secs ->
        val m = secs / 60
        val sRem = secs % 60
        sb.appendLine("Duração: ${m}m ${sRem}s")
    }
    session.session.sessionRpe?.let { sb.appendLine("RPE sessão: $it") }
    val notes = session.session.notes?.trim().orEmpty()
    if (notes.isNotBlank()) {
        sb.appendLine("Notas: $notes")
    }
    sb.appendLine()
    session.exercises.sortedBy { it.exercise.exerciseOrder }.forEach { ex ->
        val name = displayExerciseName(ex.exercise.exerciseId, ex.exercise.exerciseName)
        val sets = ex.sets.sortedBy { it.setNumber }
        if (sets.isEmpty()) {
            sb.appendLine("- $name: sem séries")
        } else {
            sb.appendLine("- $name")
            sets.forEach { set ->
                val reps = set.reps?.toString() ?: "-"
                val w = set.weightKg?.let { formatDecimal(it, 1) } ?: "-"
                val extras = buildList {
                    set.rpe?.let { add("RPE ${formatDecimal(it, 1)}") }
                    set.rir?.let { add("RIR $it") }
                    if (set.setType.isNotBlank() && set.setType != "normal") add(set.setType)
                }
                val suffix = if (extras.isEmpty()) "" else " (${extras.joinToString(", ")})"
                sb.appendLine("  ${set.setNumber}. ${w} kg x $reps$suffix")
            }
        }
    }
    return sb.toString().trim()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SessionSetsEditSheet(
    session: SessionWithExercises,
    onDismiss: () -> Unit,
    onEditSet: (SessionExerciseWithSets, SetLogEntity) -> Unit,
) {
    val context = LocalContext.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = TreinosSpacing.spaceM)
                .padding(bottom = TreinosSpacing.spaceXL),
            verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.history_edit_sets_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.history_edit_sets_helper),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = {
                        val shareText = buildWorkoutShareText(session)
                        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(android.content.Intent.EXTRA_SUBJECT, context.getString(R.string.history_share_title))
                            putExtra(android.content.Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(android.content.Intent.createChooser(intent, context.getString(R.string.history_share_chooser)))
                    },
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = stringResource(R.string.history_share),
                    )
                }
            }
            if (session.exercises.isEmpty()) {
                Text(
                    text = stringResource(R.string.history_series_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            session.exercises
                .sortedBy { it.exercise.exerciseOrder }
                .forEach { exercise ->
                    Text(
                        text = exercise.exercise.exerciseName.ifBlank { exercise.exercise.exerciseId },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    if (exercise.sets.isEmpty()) {
                        Text(
                            text = stringResource(R.string.history_series_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        exercise.sets.sortedBy { it.setNumber }.forEach { set ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .semantics { role = Role.Button }
                                    .clickable(onClick = { onEditSet(exercise, set) }),
                                horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = historySetLabel(set),
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = decorativeContentDescription(),
                                    modifier = Modifier.size(TreinosSpacing.spaceM),
                                )
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = TreinosSpacing.space2xs))
                }
        }
    }
}


private fun sessionMatchesQuery(session: SessionWithExercises, query: String): Boolean {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return true
    if (session.session.modality.lowercase().contains(q)) return true
    if (session.session.notes?.lowercase()?.contains(q) == true) return true
    return session.exercises.any { ex ->
        ex.exercise.exerciseName.lowercase().contains(q) ||
            ex.exercise.exerciseId.lowercase().contains(q)
    }
}
/** H3-54: linha "Série N • reps • carga • RPE", reusada pelo card e pela folha. */
@Composable
private fun historySetLabel(set: SetLogEntity): String = buildString {
    append(stringResource(R.string.workout_set, set.setNumber))
    setTypeLabel(set.setType)?.let { append(" • $it") }
    set.reps?.let { append(" • ${stringResource(R.string.history_metric_sets_reps, it)}") }
    set.weightKg?.let { append(" • ${formatKg(it)}") }
    set.rpe?.let { append(" • RPE ${formatDecimal(it, 1)}") }
    set.rir?.let { append(" • RIR $it") }
}

/** H4-4: rótulo do tipo; `null` para série normal (sem selo). */
@Composable
private fun setTypeLabel(setType: String): String? = when (setType) {
    SET_TYPE_WARMUP -> stringResource(R.string.workout_set_type_warmup)
    SET_TYPE_DROP -> stringResource(R.string.workout_set_type_drop)
    SET_TYPE_AMRAP -> stringResource(R.string.workout_set_type_amrap)
    else -> null
}
