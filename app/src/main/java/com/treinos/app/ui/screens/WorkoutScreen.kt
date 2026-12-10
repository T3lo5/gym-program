package com.treinos.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import com.treinos.app.ui.displayExerciseName
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.treinos.app.data.local.SET_TYPE_AMRAP
import com.treinos.app.data.local.SET_TYPE_DROP
import com.treinos.app.data.local.SET_TYPE_NORMAL
import com.treinos.app.data.local.SET_TYPE_WARMUP
import com.treinos.app.data.local.SessionExerciseEntity
import com.treinos.app.data.local.SessionExerciseWithSets
import com.treinos.app.data.local.SessionWithExercises
import com.treinos.app.data.local.SetLogEntity
import com.treinos.app.data.local.WorkoutPlanExerciseEntity
import com.treinos.app.data.media.ExerciseMedia
import com.treinos.app.data.SwapResult
import com.treinos.app.data.SwapScope
import com.treinos.app.data.sessionSwapCandidates
import com.treinos.app.ui.A11yTemplates
import com.treinos.app.ui.HapticEvent
import com.treinos.app.ui.KeepScreenOnEffect
import com.treinos.app.ui.rememberA11yTemplates
import com.treinos.app.ui.SetInput
import com.treinos.app.ui.SetRecord
import com.treinos.app.ui.DEFAULT_PLATE_INVENTORY
import com.treinos.app.ui.components.ConfirmationDialog
import com.treinos.app.ui.components.EmptyState
import com.treinos.app.ui.components.ExerciseImage
import com.treinos.app.ui.components.ModalityBadge
import com.treinos.app.ui.components.NoteEditDialog
import com.treinos.app.ui.components.ScreenTopBar
import com.treinos.app.ui.components.SetEditDialog
import com.treinos.app.ui.components.suggestionLabel
import com.treinos.app.ui.calculateProgress
import com.treinos.app.ui.decorativeContentDescription
import com.treinos.app.ui.equipmentLabel
import com.treinos.app.ui.exerciseContentDescription
import com.treinos.app.ui.formatDateTime
import com.treinos.app.ui.formatDecimal
import com.treinos.app.ui.formatKg
import com.treinos.app.ui.hapticFeedbackForEvent
import com.treinos.app.ui.isPlateLoadedEquipment
import com.treinos.app.ui.muscleLabel
import com.treinos.app.ui.progression.PersonalRecord
import com.treinos.app.ui.progression.LastPerformance
import com.treinos.app.ui.progression.ProgressionAction
import com.treinos.app.ui.progression.ProgressionSuggestion
import com.treinos.app.ui.progression.RecordSet
import com.treinos.app.ui.progression.isPersonalRecord
import com.treinos.app.ui.progressStateDescription
import com.treinos.app.ui.restStateDescription
import com.treinos.app.ui.setContentDescription
import com.treinos.app.ui.TreinosSpacing
import com.treinos.app.ui.timerShouldAnnounce
import com.treinos.app.ui.workoutexecution.SupersetGroup
import com.treinos.app.ui.workoutexecution.canJoinSuperset
import com.treinos.app.ui.workoutexecution.supersetGroups
import androidx.compose.ui.res.stringResource
import com.treinos.app.R

@Composable
fun WorkoutScreen(
    session: SessionWithExercises?,
    restRemaining: Int?,
    restTotal: Int?,
    onLeave: () -> Unit,
    onLogSet: (SessionExerciseWithSets, SetInput) -> Unit,
    onSkipRest: () -> Unit,
    onFinish: () -> Unit,
    hasInProgressSession: Boolean,
    restPaused: Boolean = false,
    onPauseRest: () -> Unit = {},
    onResumeRest: () -> Unit = {},
    onExtendRest: () -> Unit = {},
    // H6-2: reconstrói o deadline quando o descanso já zerou.
    onRestartRest: () -> Unit = {},
    exerciseMedia: Map<String, ExerciseMedia> = emptyMap(),
    progressionSuggestions: Map<String, ProgressionSuggestion> = emptyMap(),
    personalRecords: Map<String, PersonalRecord> = emptyMap(),
    lastPerformances: Map<String, LastPerformance> = emptyMap(),
    onOpenExerciseDetail: (String) -> Unit = {},
    onUpdateSet: (SetLogEntity, SetInput) -> Unit = { _, _ -> },
    onDeleteSet: (SetLogEntity) -> Unit = {},
    onAbandon: () -> Unit = {},
    onNextExercise: () -> Unit = {},
    availableEquipment: List<String> = emptyList(),
    onSwapExercise: ((Long, String, SwapScope) -> Unit)? = null,
    onLoadCatalog: () -> Unit = {},
    // H4-6: agrupamento de superset derivado do plano do dia da sessão.
    planExercises: List<WorkoutPlanExerciseEntity> = emptyList(),
    onToggleSuperset: (Long, Boolean) -> Unit = { _, _ -> },
    // H4-11: notas da sessão e do exercício durante o treino. A nota do
    // exercício é do PLANO (reaparece nas próximas sessões do dia).
    onEditSessionNote: (String) -> Unit = {},
    onEditExerciseNote: (SessionExerciseEntity, String) -> Unit = { _, _ -> },
    // H4-12: aplicar a sugestão de progressão ao plano com um toque —
    // opt-in e explícito; nenhum caminho aplica sem o toque.
    applicableProgressions: Set<Long> = emptySet(),
    planTargetWeights: Map<Long, Double> = emptyMap(),
    onApplyProgression: (SessionExerciseWithSets) -> Unit = {},
    onOpenExerciseHistory: (String) -> Unit = {},
    // H6-6: revisão antecipada a partir do treino em andamento.
    onReviewNow: (() -> Unit)? = null,
) {
    // H3-31: o alvo do diálogo sobrevive à rotação — guardamos apenas os ids
    // (Bundle-friendly) e rederivamos os objetos da sessão a cada composição.
    var exerciseToLogId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editSetId by rememberSaveable { mutableStateOf<Long?>(null) }
    // H6-2: selo de PR derivado das séries salvas. `achievedAtMillis` do PR é
    // o início da sessão que bateu o recorde — basta casar com a sessão atual.
    // Sobrevive à rotação e a processo morto, sem estado local volátil.
    val prSessionExercises = remember(session?.session?.startedAt, personalRecords) {
        val startedAt = session?.session?.startedAt
        if (startedAt == null) {
            emptySet()
        } else {
            personalRecords.filterValues { record -> record.achievedAtMillis == startedAt }.keys
        }
    }
    val exerciseToLog = session?.exercises?.firstOrNull { it.exercise.id == exerciseToLogId }
    val editTarget = editSetId?.let { setId ->
        session?.exercises
            ?.firstOrNull { candidate -> candidate.sets.any { it.id == setId } }
            ?.let { exercise -> exercise to exercise.sets.first { it.id == setId } }
    }
    // H6-2: confirmações e índice de rolagem sobrevivem à rotação. Guardamos
    // apenas ids/Boolean/Int (Bundle-friendly) e rederivamos a entidade.
    var setToDeleteId by rememberSaveable { mutableStateOf<Long?>(null) }
    val setToDelete = setToDeleteId?.let { id ->
        session?.exercises?.firstNotNullOfOrNull { exercise ->
            exercise.sets.firstOrNull { it.id == id }
        }
    }
    var showFinishConfirm by rememberSaveable { mutableStateOf(false) }
    var showAbandonConfirm by rememberSaveable { mutableStateOf(false) }
    var scrollTargetIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var setSavedAnnouncement by remember { mutableStateOf<String?>(null) }
    // H6-2: "+ série" abre o diálogo sem pré-preencher da última série e sem
    // avançar de exercício; o id sobrevive à rotação como o resto dos flags.
    var extraSetForId by rememberSaveable { mutableStateOf<Long?>(null) }
    var lastLoggedExerciseId by rememberSaveable { mutableStateOf<String?>(null) }
    var prBanner by remember { mutableStateOf<String?>(null) }
    // H6-2: aquecimento pulado por exercício (local, não persiste).
    var warmupSkippedIds by remember { mutableStateOf(setOf<String>()) }

    // Troca de exercício durante o treino em andamento (H3-41/H3-42).
    var showSwapConfirm by rememberSaveable { mutableStateOf(false) }
    var swapTargetId by rememberSaveable { mutableStateOf<Long?>(null) }
    val listState = rememberLazyListState()
    // H6-3: descrições de TalkBack resolvidas dos recursos do idioma atual.
    val a11y = rememberA11yTemplates()

    LaunchedEffect(prBanner) {
        if (prBanner != null) {
            kotlinx.coroutines.delay(3_000)
            prBanner = null
        }
    }

    // H4-11: alvo do diálogo de nota em rememberSaveable (padrão H3-31) —
    // guardamos ids (Bundle-friendly) e rederivamos os objetos da sessão a
    // cada composição; o rascunho do texto usa a key do diálogo.
    var showSessionNote by rememberSaveable { mutableStateOf(false) }
    var exerciseNoteTargetId by rememberSaveable { mutableStateOf<Long?>(null) }
    val exerciseNoteTarget = session?.exercises
        ?.firstOrNull { it.exercise.id == exerciseNoteTargetId }?.exercise

    // H4-6: agrupamento de superset derivado do plano vivo. O cabeçalho do
    // grupo é renderizado DENTRO do card do primeiro membro — nenhum item
    // extra na LazyColumn, então o índice de rolagem do H3-27 se mantém.
    val sortedPlanExercises = remember(planExercises) { planExercises.sortedBy { it.exerciseOrder } }
    val groups = remember(sortedPlanExercises) { supersetGroups(sortedPlanExercises) }
    val supersetMembership = remember(groups) {
        val membership = mutableMapOf<String, Triple<Int, Int, SupersetGroup>>()
        groups.forEachIndexed { groupIndex, group ->
            group.exerciseIds.forEachIndexed { memberIndex, exerciseId ->
                membership.putIfAbsent(exerciseId, Triple(groupIndex, memberIndex, group))
            }
        }
        membership
    }

    // Sessão ativa mantém a tela acesa (H3-26); ao sair da tela a flag é liberada.
    KeepScreenOnEffect(enabled = session != null)

    val sortedSessionExercises = remember(session) {
        session?.exercises?.sortedBy { it.exercise.exerciseOrder }.orEmpty()
    }
    // H6-2: após registrar série de membro não-último do superset, a lista
    // rola até o próximo membro (item 0 é o resumo). Declarado depois de
    // `supersetMembership`/`sortedSessionExercises` porque deriva de ambos.
    fun markLogged(exercise: SessionExerciseWithSets) {
        lastLoggedExerciseId = exercise.exercise.exerciseId
        val membership = supersetMembership[exercise.exercise.exerciseId] ?: return
        val (_, memberIndex, group) = membership
        val nextId = group.exerciseIds.getOrNull(memberIndex + 1) ?: return
        val nextIndex = sortedSessionExercises.indexOfFirst { it.exercise.exerciseId == nextId }
        if (nextIndex >= 0) scrollTargetIndex = nextIndex + 1
    }

    // H6-2: exercício corrente = primeiro com séries pendentes. O destaque e a
    // rolagem na entrada usam a mesma regra do botão "próximo" (H3-27).
    val currentExerciseIndex = sortedSessionExercises.indexOfFirst { !exerciseIsCompleted(it) }
    val currentExerciseId = sortedSessionExercises.getOrNull(currentExerciseIndex)?.exercise?.id

    // H6-2: ao abrir/retomar uma sessão já começada, rola uma vez até o
    // exercício corrente (item 0 é o card de resumo).
    LaunchedEffect(session?.session?.id) {
        if (currentExerciseIndex > 0) {
            listState.scrollToItem(currentExerciseIndex + 1)
        }
    }

    // "Exercício concluído — próximo" (H3-27): rola a lista até o próximo
    // exercício com séries pendentes.
    LaunchedEffect(scrollTargetIndex) {
        scrollTargetIndex?.let { listState.animateScrollToItem(it) }
        scrollTargetIndex = null
    }

    // H6-2: "A seguir: <nome>" do próximo membro do superset. Derivado do
    // último exercício registrado — fora de grupo não mostra nada; último membro
    // mostra marcador de round concluído (H6-2 item 4.8).
    val nextSupersetName = remember(lastLoggedExerciseId, supersetMembership, sortedSessionExercises) {
        val membership = lastLoggedExerciseId?.let { supersetMembership[it] } ?: return@remember null
        val (_, memberIndex, group) = membership
        val nextId = group.exerciseIds.getOrNull(memberIndex + 1)
        if (nextId == null) return@remember "__ROUND_DONE__"
        val nextExercise = sortedSessionExercises.firstOrNull { it.exercise.exerciseId == nextId }
            ?: return@remember null
        nextExercise.exercise.exerciseName.ifBlank { null }
    }

    Scaffold(
        topBar = {
            ScreenTopBar(
                title = session?.session?.dayName?.ifBlank { stringResource(R.string.screen_workout) }
                    ?: stringResource(R.string.screen_workout),
                modifier = Modifier.statusBarsPadding(),
                onBack = onLeave,
                actions = {
                    if (session != null) {
                        TextButton(
                            onClick = { showAbandonConfirm = true },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Text(
                                text = stringResource(R.string.home_abandon_confirm),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (session != null) {
                Column {
                    // Faixa fixa acima do botão de finalizar: o timer continua
                    // visível em qualquer ponto da rolagem (H3-26).
                    if (restRemaining != null && restTotal != null) {
                        RestBar(
                            remaining = restRemaining,
                            total = restTotal,
                            paused = restPaused,
                            a11y = a11y,
                            nextUp = nextSupersetName,
                            onSkip = onSkipRest,
                            onExtend = onExtendRest,
                            onRestart = onRestartRest,
                            onTogglePause = if (restPaused) onResumeRest else onPauseRest,
                        )
                    }
                    Surface(tonalElevation = 3.dp) {
                        Button(
                            onClick = { showFinishConfirm = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = TreinosSpacing.spaceL, vertical = TreinosSpacing.spaceM),
                        ) {
                            Text(
                                stringResource(R.string.action_finish),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        },
    ) { padding ->
        // Anúncio TalkBack: série salva (dispara quando o texto muda).
        setSavedAnnouncement?.let { announcement ->
            Text(
                text = announcement,
                modifier = Modifier
                    .size(0.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        // H6-2: banner efêmero de novo recorde (3 s), além do háptico e do selo.
        prBanner?.let { banner ->
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                ),
                modifier = Modifier.padding(horizontal = 16.dp),
            ) {
                Text(
                    text = banner,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(TreinosSpacing.spaceM)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }

        val current = session
        if (current == null) {
            if (hasInProgressSession) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator()
                    Text(
                        text = stringResource(R.string.workout_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            } else {
                EmptyState(
                    title = stringResource(R.string.workout_none_title),
                    description = stringResource(R.string.workout_none_body),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    action = {
                        OutlinedButton(onClick = onLeave) { Text(stringResource(R.string.common_back)) }
                    },
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(TreinosSpacing.spaceL),
                            verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = current.session.planName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                ModalityBadge(
                                    kind = current.session.modality,
                                    label = when (current.session.modality) {
                                        "run" -> stringResource(R.string.modality_run)
                                        "mobility" -> stringResource(R.string.modality_mobility)
                                        "swim" -> stringResource(R.string.modality_swim)
                                        else -> stringResource(R.string.modality_strength)
                                    },
                                )
                            }
                            Text(
                                text = stringResource(R.string.workout_started, formatDateTime(current.session.startedAt)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            val done = current.exercises.sumOf { it.exercise.completedSets }
                            val planned = current.exercises.sumOf { it.exercise.plannedSets }
                            LinearProgressIndicator(
                                progress = { if (planned > 0) done.toFloat() / planned else 0f },
                                modifier = Modifier.fillMaxWidth().semantics {
                                    progressBarRangeInfo = ProgressBarRangeInfo(
                                        current = done.toFloat(),
                                        range = 0f..planned.coerceAtLeast(1).toFloat(),
                                    )
                                    stateDescription = progressStateDescription(done, planned, a11y)
                                },
                            )
                            Text(
                                text = progressStateDescription(done, planned, a11y),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            // H4-11: nota da sessão — texto atual ou convite
                            // para adicionar; tocar abre o diálogo de nota.
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = { showSessionNote = true }),
                            ) {
                                Text(
                                    text = stringResource(R.string.workout_note_session_label),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = current.session.notes.ifBlank {
                                        stringResource(R.string.workout_note_add)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                }

                items(current.exercises.sortedBy { it.exercise.exerciseOrder }, key = { it.exercise.id }) { exercise ->
                    // H4-6: rótulos derivados do grupo (A, A1, A2…); exercício
                    // fora do plano (troca só-na-sessão) fica sem rótulo e sem
                    // botão, e o descanso volta ao normal.
                    val membership = supersetMembership[exercise.exercise.exerciseId]
                    val supersetHeader = membership
                        ?.takeIf { (_, memberIndex, _) -> memberIndex == 0 }
                        ?.let { (groupIndex, _, _) ->
                            stringResource(R.string.workout_superset_header, supersetGroupLetter(groupIndex))
                        }
                    val supersetLabel = membership
                        ?.let { (groupIndex, memberIndex, _) ->
                            stringResource(
                                R.string.workout_superset_label,
                                supersetGroupLetter(groupIndex) + (memberIndex + 1),
                            )
                        }
                    ExerciseCard(
                        exercise = exercise,
                        media = exerciseMedia[exercise.exercise.exerciseId],
                        a11y = a11y,
                        onLogSet = { exerciseToLogId = exercise.exercise.id },
                        onRepeatLastSet = { reps, weight, rpe ->
                            // H4-4: repetir registra série de trabalho (normal) —
                            // a última série pode ser aquecimento.
                            markLogged(exercise)
                            onLogSet(exercise, SetInput(reps = reps, weightKg = weight, rpe = rpe))
                        },
                        repeatHaptic = { reps, weight, rpe ->
                            // H4-1: repetir a última série também avalia PR.
                            val candidate = RecordSet(
                                sessionId = session?.session?.id ?: 0L,
                                sessionStartedAt = session?.session?.startedAt ?: 0L,
                                reps = reps,
                                weightKg = weight,
                                rpe = rpe,
                            )
                            if (isPersonalRecord(candidate, personalRecords[exercise.exercise.exerciseId])) {
                                // H6-2: selo derivado — nenhuma mutação local
                                HapticEvent.PersonalRecord
                            } else {
                                HapticEvent.RepeatLastSet
                            }
                        },
                        showPrSeal = exercise.exercise.exerciseId in prSessionExercises,
                        lastPerformance = lastPerformances[exercise.exercise.exerciseId],
                        onOpenDetail = { onOpenExerciseDetail(exercise.exercise.exerciseId) },
                        onEditSet = { set -> editSetId = set.id },
                        onNextExercise = {
                            // Rola até o primeiro exercício com séries pendentes;
                            // o ViewModel alinha o índice usado pelo relógio.
                            val sorted = current.exercises.sortedBy { it.exercise.exerciseOrder }
                            val nextIndex = sorted.indexOfFirst { candidate ->
                                !exerciseIsCompleted(candidate)
                            }
                            if (nextIndex >= 0) {
                                scrollTargetIndex = nextIndex + 1 // item 0 é o card de resumo
                            }
                            onNextExercise()
                        },
                        onSwapExercise = {
                            swapTargetId = exercise.exercise.id
                            showSwapConfirm = true
                        },
                        supersetHeader = supersetHeader,
                        supersetLabel = supersetLabel,
                        canToggleSuperset = canJoinSuperset(sortedPlanExercises, exercise.exercise.exerciseId),
                        isSuperset = membership != null,
                        onToggleSuperset = { enabled -> onToggleSuperset(exercise.exercise.id, enabled) },
                        // H4-11: nota do exercício no plano, casada por
                        // `exerciseOrder` (a troca THIS_SESSION preserva a ordem).
                        exerciseNote = sortedPlanExercises
                            .firstOrNull { it.exerciseOrder == exercise.exercise.exerciseOrder }
                            ?.notes.orEmpty(),
                        onEditNote = { exerciseNoteTargetId = exercise.exercise.id },
                        // H4-12: linha de sugestão com o botão "Aplicar ao plano".
                        // O botão só existe com sugestão aplicável e par de plano
                        // casando por `exerciseOrder` + `exerciseId`.
                        suggestion = progressionSuggestions[exercise.exercise.exerciseId],
                        canApplyProgression = exercise.exercise.id in applicableProgressions,
                        onApplyProgression = { onApplyProgression(exercise) },
                        isCurrent = exercise.exercise.id == currentExerciseId,
                        onAddExtraSet = {
                            extraSetForId = exercise.exercise.id
                            exerciseToLogId = exercise.exercise.id
                        },
                        warmupSkipped = exercise.exercise.exerciseId in warmupSkippedIds,
                        onSkipWarmup = { warmupSkippedIds = warmupSkippedIds + exercise.exercise.exerciseId },
                        onReviewNow = onReviewNow,
                    )
                }

                item {
                    Text(
                        text = stringResource(R.string.workout_footer),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            }
        }
    }

    exerciseToLog?.let { exercise ->
        // H6-1: o pré-preenchimento usa a última série de TRABALHO — aquecimento
        // não vira "última série"; sem série de trabalho, a cascata cai no alvo
        // do plano / sugestão (valores nulos seguem o fluxo existente).
        // H6-2: "+ série" abre vazio — só o alvo/carga do plano como cascata,
        // nunca a última série registrada, e sem avançar de exercício.
        val isExtraSet = extraSetForId == exercise.exercise.id
        val warmupSkipped = exercise.exercise.exerciseId in warmupSkippedIds
        val last = if (isExtraSet) {
            null
        } else {
            // H6-2: se aquecimento foi pulado, ignora séries de aquecimento no pré-preenchimento.
            exercise.sets
                .filter { !(warmupSkipped && it.setType == SET_TYPE_WARMUP) }
                .maxByOrNull { it.setNumber }
        }
        // H3-52: os templates do anúncio são resolvidos na composição — o
        // callback roda fora dela e não pode chamar `stringResource`.
        val savedDetailTemplate = stringResource(R.string.workout_set_saved_detail)
        val savedTemplate = stringResource(R.string.workout_set_saved)
        val prSavedTemplate = stringResource(R.string.workout_set_saved_pr)
        val prSavedDetailTemplate = stringResource(R.string.workout_set_saved_pr_detail)
        val repsTemplate = stringResource(R.string.common_reps_short)
        // H6-2: templates do selo de PR hoistados — `onConfirm` não é @Composable.
        val prBannerTemplate = stringResource(R.string.workout_pr_banner)
        val prSeal = stringResource(R.string.workout_pr_seal)
        SetEditDialog(
            // H3-31: chave por diálogo — reabrir para outra série não herda o
            // rascunho da anterior, e girar não perde o que foi digitado.
            key = "log-${exercise.exercise.id}-${exercise.sets.size + 1}-${if (isExtraSet) "extra" else "normal"}",
            title = stringResource(
                R.string.workout_set_dialog_title,
                exercise.sets.size + 1,
                exercise.exercise.exerciseName,
            ),
            helper = exercise.exercise.targetReps.takeIf { it.isNotBlank() }?.let { alvo ->
                stringResource(
                    R.string.workout_set_dialog_helper_target,
                    exercise.exercise.plannedSets,
                    alvo,
                )
            } ?: stringResource(R.string.workout_set_dialog_helper, exercise.exercise.plannedSets),
            suggestion = progressionSuggestions[exercise.exercise.exerciseId]
                ?.takeIf { it.action != ProgressionAction.NONE },
            initialReps = last?.reps?.toString().orEmpty(),
            // H4-12: a carga pré-preenchida segue esta ordem — última série
            // registrada → carga-alvo aplicada ao plano → sugestão. O valor
            // digitado pelo usuário sempre prevalece.
            initialWeight = (
                last?.weightKg?.let { formatDecimal(it, 1) }
                    ?: planTargetWeights[exercise.exercise.id]?.let { formatDecimal(it, 1) }
                    ?: progressionSuggestions[exercise.exercise.exerciseId]
                        ?.takeIf { it.action != ProgressionAction.NONE }
                        ?.suggestedWeightKg
                        ?.let { formatDecimal(it, 1) }
                ).orEmpty(),
            initialRpe = last?.rpe?.let { formatDecimal(it, 1) }.orEmpty(),
            confirmLabel = stringResource(R.string.workout_set_dialog_save),
            onDelete = null,
            onDismiss = {
                exerciseToLogId = null
                extraSetForId = null
            },
            confirmHaptic = { input ->
                // H4-1: PR substitui o SetSaved na mesma confirmação (um háptico).
                val candidate = RecordSet(
                    sessionId = session?.session?.id ?: 0L,
                    sessionStartedAt = session?.session?.startedAt ?: 0L,
                    reps = input.reps,
                    weightKg = input.weightKg,
                    rpe = input.rpe,
                )
                if (isPersonalRecord(candidate, personalRecords[exercise.exercise.exerciseId])) {
                    // H6-2: selo derivado — nenhuma mutação local
                    HapticEvent.PersonalRecord
                } else {
                    HapticEvent.SetSaved
                }
            },
            onConfirm = { input ->
                val nextSetNumber = exercise.sets.size + 1
                val partes = mutableListOf<String>()
                input.reps?.let { partes.add(String.format(repsTemplate, it)) }
                input.weightKg?.let { partes.add(formatKg(it)) }
                val detalhe = partes.joinToString(" • ")
                val candidate = RecordSet(
                    sessionId = session?.session?.id ?: 0L,
                    sessionStartedAt = session?.session?.startedAt ?: 0L,
                    reps = input.reps,
                    weightKg = input.weightKg,
                    rpe = input.rpe,
                )
                val bateuPr = isPersonalRecord(candidate, personalRecords[exercise.exercise.exerciseId])
                setSavedAnnouncement =
                    when {
                        bateuPr && detalhe.isNotBlank() ->
                            String.format(prSavedDetailTemplate, nextSetNumber, detalhe)
                        bateuPr -> String.format(prSavedTemplate, nextSetNumber)
                        detalhe.isNotBlank() -> String.format(savedDetailTemplate, nextSetNumber, detalhe)
                        else -> String.format(savedTemplate, nextSetNumber)
                    }
                if (bateuPr) {
                    val partesBanner = listOfNotNull(
                        input.weightKg?.let { formatKg(it) },
                        input.reps?.let { String.format(repsTemplate, it) },
                    )
                    prBanner = String.format(
                        prBannerTemplate,
                        partesBanner.joinToString(" × ").ifBlank { prSeal },
                    )
                }
                markLogged(exercise)
                onLogSet(exercise, input)
                exerciseToLogId = null
                extraSetForId = null
            },
            // H4-5: atalho de anilhas só para equipamento carregado com anilhas.
            plateInventory = if (
                isPlateLoadedEquipment(exerciseMedia[exercise.exercise.exerciseId]?.equipment)
            ) {
                DEFAULT_PLATE_INVENTORY
            } else {
                null
            },
        )
    }

    editTarget?.let { (exercise, set) ->
        SetEditDialog(
            key = "edit-${set.id}",
            title = stringResource(R.string.workout_set_edit_title, set.setNumber, exercise.exercise.exerciseName),
            helper = stringResource(R.string.workout_set_dialog_edit_helper),
            suggestion = null,
            initialReps = set.reps?.toString().orEmpty(),
            initialWeight = set.weightKg?.let { formatDecimal(it, 1) }.orEmpty(),
            initialRpe = set.rpe?.let { formatDecimal(it, 1) }.orEmpty(),
            initialSetType = set.setType,
            initialRir = set.rir?.toString().orEmpty(),
            confirmLabel = stringResource(R.string.workout_set_dialog_save_changes),
            onDelete = { setToDeleteId = set.id },
            onDismiss = { editSetId = null },
            onConfirm = { input ->
                onUpdateSet(set, input)
                editSetId = null
            },
            // H4-5: o diálogo é o mesmo no treino e no Histórico; o atalho
            // aparece sempre que o inventário é passado, sem mudar o salvamento.
            plateInventory = if (
                isPlateLoadedEquipment(exerciseMedia[exercise.exercise.exerciseId]?.equipment)
            ) {
                DEFAULT_PLATE_INVENTORY
            } else {
                null
            },
        )
    }

    // H6-4: confirmação destrutiva unificada (o comportamento continua o mesmo).
    ConfirmationDialog(
        visible = setToDelete != null,
        onDismiss = { setToDeleteId = null },
        onConfirm = {
            setToDelete?.let { set ->
                onDeleteSet(set)
                editSetId = null
            }
        },
        title = stringResource(R.string.workout_set_delete_title),
        message = setToDelete?.let { stringResource(R.string.workout_set_delete_body, it.setNumber) }.orEmpty(),
        confirmLabel = stringResource(R.string.common_delete),
        isDestructive = true,
    )

    if (showFinishConfirm) {
        val done = session?.exercises?.sumOf { it.sets.size } ?: 0
        val planned = session?.exercises?.sumOf { it.exercise.plannedSets } ?: 0
        val haptics = LocalHapticFeedback.current
        ConfirmationDialog(
            visible = true,
            onDismiss = { showFinishConfirm = false },
            onConfirm = {
                haptics.performHapticFeedback(hapticFeedbackForEvent(HapticEvent.WorkoutFinished))
                showFinishConfirm = false
                onFinish()
            },
            title = stringResource(R.string.workout_finish_title),
            message = stringResource(R.string.workout_finish_body, done, planned),
            confirmLabel = stringResource(R.string.workout_finish_confirm),
            isDestructive = false,
        )
    }

    if (showAbandonConfirm) {
        val haptics = LocalHapticFeedback.current
        ConfirmationDialog(
            visible = true,
            onDismiss = { showAbandonConfirm = false },
            onConfirm = {
                haptics.performHapticFeedback(hapticFeedbackForEvent(HapticEvent.WorkoutAbandoned))
                showAbandonConfirm = false
                onAbandon()
            },
            title = stringResource(R.string.home_abandon_title),
            message = stringResource(R.string.home_abandon_body),
            confirmLabel = stringResource(R.string.home_abandon_confirm),
            isDestructive = true,
        )
    }

    // H3-44/H3-43: troca de exercício durante o treino em andamento.
    if (showSwapConfirm && swapTargetId != null && session != null) {
        val exerciseEntity = session.exercises.firstOrNull { it.exercise.id == swapTargetId }
        val takenExerciseIds = session.exercises.map { it.exercise.exerciseId }.toList()
        // H3-44: catálogo local (cache/asset) já deve estar pronto. Vazio aqui
        // significa "não tenho substitutos", não "ainda estou baixando": nada de
        // spinner nem de disparar rede ao abrir o diálogo.
        val catalogEmpty = exerciseMedia.isEmpty()
        val candidates = exerciseEntity?.let {
            sessionSwapCandidates(
                sessionExercise = it.exercise,
                takenExerciseIds = takenExerciseIds,
                catalog = exerciseMedia,
                availableEquipment = availableEquipment,
            )
        } ?: emptyList()
        val currentName = exerciseEntity?.exercise?.exerciseName
            ?.takeIf { it.isNotBlank() }
            ?: swapTargetId.toString()
        SwapExerciseSheet(
            currentExerciseName = currentName,
            candidates = candidates,
            catalogEmpty = catalogEmpty,
            onDismiss = { showSwapConfirm = false },
            onConfirm = { replacementId, scope ->
                showSwapConfirm = false
                onSwapExercise?.invoke(swapTargetId!!, replacementId, scope)
            },
            onRefreshCatalog = onLoadCatalog,
        )
    }

    // H4-11: diálogo da nota da sessão. Cancelar/fechar por fora não grava.
    if (showSessionNote && session != null) {
        NoteEditDialog(
            key = "session-note-${session.session.id}",
            title = stringResource(R.string.workout_note_session_title),
            initialNote = session.session.notes,
            onDismiss = { showSessionNote = false },
            onConfirm = { note ->
                showSessionNote = false
                onEditSessionNote(note)
            },
        )
    }

    // H4-11: diálogo da nota do exercício — alvo rederivado por id (H3-31) e
    // nota inicial lida do slot do plano de mesmo `exerciseOrder`.
    exerciseNoteTarget?.let { exercise ->
        NoteEditDialog(
            key = "exercise-note-${exercise.id}",
            title = stringResource(R.string.workout_note_exercise_title),
            initialNote = sortedPlanExercises
                .firstOrNull { it.exerciseOrder == exercise.exerciseOrder }
                ?.notes.orEmpty(),
            onDismiss = { exerciseNoteTargetId = null },
            onConfirm = { note ->
                exerciseNoteTargetId = null
                onEditExerciseNote(exercise, note)
            },
        )
    }
}

/**
 * Seleção do substituto de exercício (H3-44/H3-43).
 *
 * Bottom sheet com busca, cartões selecionáveis, escopo explícito e confirmação
 * única — no lugar do antigo AlertDialog com um par de botões por linha.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwapExerciseSheet(
    currentExerciseName: String,
    candidates: List<ExerciseMedia>,
    catalogEmpty: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, SwapScope) -> Unit,
    onRefreshCatalog: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var search by remember { mutableStateOf("") }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var scope by remember { mutableStateOf(SwapScope.THIS_SESSION) }

    val filtered = if (search.isBlank()) {
        candidates
    } else {
        candidates.filter { it.name.contains(search, ignoreCase = true) }
    }
    val selected = filtered.firstOrNull { it.id == selectedId }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        // H6-2: candidatos rolam; escopo e ações ficam fixos no rodapé.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding(),
        ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("swap_sheet_list")
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.workout_swap_exercise),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = stringResource(R.string.workout_swap_replace_label, currentExerciseName),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.common_close))
                    }
                }
            }

            if (catalogEmpty) {
                item {
                    Text(
                        text = stringResource(R.string.workout_swap_catalog_offline),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                item {
                    Text(
                        text = stringResource(R.string.workout_swap_catalog_update_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                item {
                    Button(
                        onClick = onRefreshCatalog,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.settings_btn_update_catalog))
                    }
                }
            } else if (candidates.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.workout_swap_none_same_muscle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            } else {
                item {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.workout_swap_search_label)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                    )
                }
                item {
                    Text(
                        text = stringResource(R.string.workout_swap_count, filtered.size),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(filtered, key = { it.id }) { candidate ->
                    val isSelected = candidate.id == selectedId
                    val muscles = candidate.primaryMuscles
                        .joinToString(" • ") { muscleLabel(it) }
                    val equipment = candidate.equipment
                        .takeIf { it.isNotBlank() }
                        ?.let { " • ${equipmentLabel(it)}" }
                        .orEmpty()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = { selectedId = candidate.id },
                            )
                            .background(
                                if (isSelected) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                MaterialTheme.shapes.medium,
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                shape = MaterialTheme.shapes.medium,
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = null,
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 8.dp),
                        ) {
                            Text(
                                text = candidate.name,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                text = "$muscles$equipment",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (filtered.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.workout_swap_search_empty, search),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                }
                item {
                    Text(
                        text = stringResource(R.string.workout_swap_scope_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = scope == SwapScope.THIS_SESSION,
                            onClick = { scope = SwapScope.THIS_SESSION },
                            label = { Text(stringResource(R.string.workout_swap_scope_session)) },
                        )
                        FilterChip(
                            selected = scope == SwapScope.ALL_FUTURE,
                            onClick = { scope = SwapScope.ALL_FUTURE },
                            label = { Text(stringResource(R.string.workout_swap_scope_all)) },
                        )
                    }
                }
                item {
                    Text(
                        text = if (scope == SwapScope.THIS_SESSION) {
                            stringResource(R.string.workout_swap_scope_session_desc)
                        } else {
                            stringResource(R.string.workout_swap_scope_all_desc)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
            Button(
                onClick = { selected?.let { onConfirm(it.id, scope) } },
                enabled = selected != null,
                modifier = Modifier.padding(start = 8.dp),
            ) {
                Text(stringResource(R.string.workout_swap_confirm))
            }
        }
        }
    }
}

/**
 * Faixa fixa de descanso (H3-26): vive fora da lista rolável, então o timer
 * continua visível em qualquer ponto da rolagem. Ao zerar entra em destaque
 * visual e o anúncio para leitor de tela é repetido.
 */
@Composable
private fun RestBar(
    remaining: Int,
    total: Int,
    paused: Boolean,
    a11y: A11yTemplates = A11yTemplates.LEGACY_PT,
    nextUp: String? = null,
    onSkip: () -> Unit,
    onExtend: () -> Unit,
    onRestart: () -> Unit = {},
    onTogglePause: () -> Unit,
) {
    val announce = timerShouldAnnounce(remaining)
    val finished = remaining <= 0
    val restStarted = remaining == total && remaining > 0 && !paused && !finished
    var restStartedAnnouncement by remember { mutableStateOf<String?>(null) }
    // H3-52: o template do anúncio é resolvido na composição; o efeito roda
    // fora dela e formata com o template já traduzido.
    val restStartedTemplate = stringResource(R.string.workout_rest_started_announcement)
    val restStateDone = stringResource(R.string.workout_rest_state_done)
    val restStatePaused = stringResource(R.string.workout_rest_state_paused)
    LaunchedEffect(remaining, total, paused, finished) {
        if (restStarted) {
            restStartedAnnouncement = String.format(restStartedTemplate, formatSeconds(remaining))
        } else {
            restStartedAnnouncement = null
        }
    }
    val message = when {
        finished -> stringResource(R.string.workout_rest_finished)
        paused -> stringResource(R.string.workout_rest_paused, formatSeconds(remaining))
        else -> stringResource(R.string.workout_rest_running, formatSeconds(remaining))
    }
    val haptics = LocalHapticFeedback.current
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (finished) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp).semantics(mergeDescendants = true) {
                stateDescription = when {
                    finished -> restStateDone
                    paused -> restStatePaused
                    else -> restStateDescription(remaining, total, a11y)
                }
                if (announce) liveRegion = LiveRegionMode.Polite
            },
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            restStartedAnnouncement?.let {
                Text(
                    text = it,
                    modifier = Modifier
                        .size(0.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            // H6-4: número em headlineLarge (leitura rápida) e frase de estado
            // em labelMedium — o liveRegion da Column continua intacto.
            Text(
                text = formatSeconds(remaining.coerceAtLeast(0)),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            if (!finished) {
                LinearProgressIndicator(
                    progress = { if (total > 0) (total - remaining).toFloat() / total else 0f },
                    modifier = Modifier.fillMaxWidth().clearAndSetSemantics { },
                )
                Text(
                    text = stringResource(R.string.workout_rest_total, formatSeconds(total)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                // H6-2: superset — próximo membro (rodando ou encerrado).
                nextUp?.takeIf { it.isNotBlank() }?.let { name ->
                    Text(
                        text = stringResource(R.string.workout_rest_next_member, name),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            } else {
                // H6-2: descanso encerrado mantém texto visível + próximo membro.
                nextUp?.takeIf { it.isNotBlank() }?.let { name ->
                    Text(
                        text = stringResource(R.string.workout_rest_next_member, name),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        haptics.performHapticFeedback(hapticFeedbackForEvent(HapticEvent.RestAdjusted))
                        onSkip()
                    },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Text(stringResource(R.string.common_skip))
                }
                // H6-2: "+15 s" permanece depois de zerado e ganha "Reiniciar".
                OutlinedButton(
                    onClick = {
                        haptics.performHapticFeedback(hapticFeedbackForEvent(HapticEvent.RestAdjusted))
                        onExtend()
                    },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Text(stringResource(R.string.workout_rest_extend))
                }
                if (finished) {
                    OutlinedButton(
                        onClick = {
                            haptics.performHapticFeedback(hapticFeedbackForEvent(HapticEvent.RestAdjusted))
                            onRestart()
                        },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text(stringResource(R.string.workout_rest_restarted))
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            haptics.performHapticFeedback(hapticFeedbackForEvent(HapticEvent.RestAdjusted))
                            onTogglePause()
                        },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text(if (paused) stringResource(R.string.workout_rest_resume) else stringResource(R.string.workout_rest_pause))
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseCard(
    exercise: SessionExerciseWithSets,
    media: ExerciseMedia?,
    /** H6-3: templates de TalkBack resolvidos no idioma da interface. */
    a11y: A11yTemplates = A11yTemplates.LEGACY_PT,
    onLogSet: () -> Unit,
    onRepeatLastSet: (Int?, Double?, Double?) -> Unit,
    repeatHaptic: (Int?, Double?, Double?) -> HapticEvent = { _, _, _ -> HapticEvent.RepeatLastSet },
    showPrSeal: Boolean = false,
    lastPerformance: LastPerformance? = null,
    onOpenDetail: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    onEditSet: (SetLogEntity) -> Unit,
    onNextExercise: () -> Unit,
    onSwapExercise: (() -> Unit)? = null,
    // H4-6: rótulos do superset e botão de alternância com o anterior.
    supersetHeader: String? = null,
    supersetLabel: String? = null,
    canToggleSuperset: Boolean = false,
    isSuperset: Boolean = false,
    onToggleSuperset: (Boolean) -> Unit = {},
    // H4-11: nota do exercício no plano — texto atual ou convite; tocar abre
    // o diálogo. A nota vive no plano e reaparece nas próximas sessões do dia.
    exerciseNote: String = "",
    onEditNote: () -> Unit = {},
    // H4-12: sugestão de progressão e botão "Aplicar ao plano" (opt-in).
    suggestion: ProgressionSuggestion? = null,
    canApplyProgression: Boolean = false,
    onApplyProgression: () -> Unit = {},
    // H6-2: exercício corrente destacado e ação compacta de série extra.
    isCurrent: Boolean = false,
    onAddExtraSet: () -> Unit = {},
    warmupSkipped: Boolean = false,
    onSkipWarmup: () -> Unit = {},
    // H6-6: revisão antecipada do plano a partir do treino.
    onReviewNow: (() -> Unit)? = null,
) {
    val name = displayExerciseName(exercise.exercise.exerciseId, exercise.exercise.exerciseName)
    // H3-27: progresso derivado das séries gravadas — editar/excluir série
    // reflete aqui sem agregado extra.
    val completed = exerciseIsCompleted(exercise)
    val haptics = LocalHapticFeedback.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isCurrent && !completed) {
                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium)
                } else {
                    Modifier
                },
            ),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // H4-6: cabeçalho do grupo dentro do card do primeiro membro.
            supersetHeader?.let { header ->
                Text(
                    text = header,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            // Exercício com as séries planejadas cumpridas fica atenuado (H3-27);
            // o botão de ação fica fora do bloco, em contraste pleno.
            Column(
                modifier = Modifier.alpha(if (completed) 0.55f else 1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .semantics { role = Role.Button }
                            .clickable(
                                onClickLabel = stringResource(R.string.a11y_open_exercise_details),
                                onClick = onOpenDetail,
                            ),
                        horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ExerciseImage(
                            imageUrl = media?.imageUrl,
                            exerciseName = name,
                            contentDescription = decorativeContentDescription(),
                            size = 56.dp,
                            modifier = Modifier.clip(RoundedCornerShape(10.dp)),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.semantics { heading(); contentDescription = exerciseContentDescription(name, a11y) },
                            )
                            // H4-6: rótulo do membro na ordem de execução (A1, A2…).
                            supersetLabel?.let { label ->
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            // P1.1: alvo do plano visível no cabeçalho (antes ficava só na Home/relógio).
                            val plannedLabel = exercise.exercise.targetReps.takeIf { it.isNotBlank() }?.let { alvo ->
                                stringResource(
                                    R.string.workout_planned_sets_with_target,
                                    exercise.exercise.plannedSets,
                                    alvo,
                                    exercise.exercise.restSeconds,
                                )
                            } ?: stringResource(
                                R.string.workout_planned_sets,
                                exercise.exercise.plannedSets,
                                exercise.exercise.restSeconds,
                            )
                            Text(
                                text = plannedLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (isCurrent && !completed) {
                                Text(
                                    text = stringResource(R.string.workout_current_exercise),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            if (showPrSeal) {
                                // H4-1: selo do recorde batido nesta sessão.
                                Text(
                                    text = stringResource(R.string.workout_pr_seal),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    var menuExpanded by remember { mutableStateOf(false) }
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = stringResource(R.string.workout_exercise_options),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            if (onSwapExercise != null) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.workout_swap_exercise)) },
                                    onClick = {
                                        menuExpanded = false
                                        onSwapExercise()
                                    },
                                )
                            }
                            if (canToggleSuperset) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(
                                                if (isSuperset) {
                                                    R.string.workout_superset_toggle_off
                                                } else {
                                                    R.string.workout_superset_toggle_on
                                                },
                                            ),
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onToggleSuperset(!isSuperset)
                                    },
                                )
                            }
                            // H6-6: revisão antecipada do plano a partir do treino.
                            val reviewNow = onReviewNow
                            if (reviewNow != null) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.review_menu_now)) },
                                    onClick = {
                                        menuExpanded = false
                                        reviewNow()
                                    },
                                )
                            }
                        }
                    }
                }

                lastPerformance?.let { lp ->
                    val resumo = lp.sets.joinToString(", ") { s ->
                        val w = s.weightKg?.let {
                            if (it % 1.0 == 0.0) "${it.toInt()}kg" else "${it}kg"
                        }
                        val r = s.reps?.let { "${it}" }
                        when {
                            w != null && r != null -> "${w}×${r}"
                            w != null -> w
                            r != null -> "${r} reps"
                            else -> "-"
                        }
                    }
                    Text(
                        text = stringResource(R.string.workout_last_performance, resumo),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                val cues = media?.cues.orEmpty()
                val mistakes = media?.mistakes.orEmpty()
                if (cues.isNotEmpty() || mistakes.isNotEmpty()) {
                    var tipsExpanded by rememberSaveable(exercise.exercise.id) { mutableStateOf(false) }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(
                            onClick = { tipsExpanded = !tipsExpanded },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = if (tipsExpanded) {
                                    stringResource(R.string.workout_hide_tips)
                                } else {
                                    stringResource(R.string.workout_show_tips)
                                },
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                        if (tipsExpanded) {
                            if (cues.isNotEmpty()) {
                                Text(
                                    text = stringResource(R.string.exercise_detail_cues),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                cues.take(3).forEach { cue ->
                                    Text(
                                        text = "• $cue",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (mistakes.isNotEmpty()) {
                                Text(
                                    text = stringResource(R.string.exercise_detail_mistakes),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                mistakes.take(2).forEach { mistake ->
                                    Text(
                                        text = "• $mistake",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                val sets = exercise.sets.sortedBy { it.setNumber }
                if (sets.isEmpty()) {
                    Text(
                        text = stringResource(R.string.workout_no_sets),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    sets.forEach { set ->
                        HorizontalDivider(modifier = Modifier                .padding(vertical = TreinosSpacing.space2xs))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .semantics(mergeDescendants = true) {
                                    stateDescription = setContentDescription(
                                        set.setNumber,
                                        set.reps,
                                        set.weightKg,
                                        set.rpe,
                                        templates = a11y,
                                        completed = true,
                                    )
                                }
                                .clickable(
                                    onClickLabel = stringResource(R.string.workout_set_edit_label, set.setNumber),
                                    role = Role.Button,
                                    onClick = { onEditSet(set) },
                                ),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.workout_set, set.setNumber),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = setDetailText(set),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                // "Repetir última série" em 1 toque (H3-26): grava com carga/reps/RPE
                // da última série e dispara o descanso, sem abrir o diálogo.
                // H6-1: só série de TRABALHO — aquecimento não é repetível como
                // série de trabalho (sem warmup, o botão não aparece).
                val lastSet = sets
                    .filter { it.setType != SET_TYPE_WARMUP }
                    .maxByOrNull { it.setNumber }
                if (lastSet != null) {
                    OutlinedButton(
                        onClick = {
                            // H4-1: o evento é decidido antes de gravar — PR
                            // substitui o RepeatLastSet na mesma confirmação.
                            val event = repeatHaptic(lastSet.reps, lastSet.weightKg, lastSet.rpe)
                            haptics.performHapticFeedback(hapticFeedbackForEvent(event))
                            onRepeatLastSet(lastSet.reps, lastSet.weightKg, lastSet.rpe)
                        },
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                    ) {
                        val label = lastSetLabel(lastSet, stringResource(R.string.common_reps_short))
                        Text(if (label == null) stringResource(R.string.workout_repeat_last) else stringResource(R.string.workout_repeat_last_with_label, label))
                    }
                }
            }

            Button(
                onClick = if (completed) {
                    {
                        haptics.performHapticFeedback(hapticFeedbackForEvent(HapticEvent.ExerciseAdvanced))
                        onNextExercise()
                    }
                } else onLogSet,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                // H3-32: ícone de add na ação principal de registrar série.
                if (!completed) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.padding(end = TreinosSpacing.spaceXs),
                    )
                }
                // H3-27: cumprido o planejado, o botão avança em vez de empilhar
                // séries extras sem sinalizar.
                Text(
                    if (completed) {
                        stringResource(R.string.workout_exercise_done)
                    } else {
                        stringResource(R.string.workout_log_set, exercise.sets.size + 1)
                    }
                )
            }

            // H6-2: cumprido o planejado, a ação principal avança — e esta
            // ação compacta permite registrar uma série extra (drop set) sem
            // perder o lugar nem herdar o pré-preenchimento do plano.
            if (completed) {
                TextButton(
                    onClick = onAddExtraSet,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize(),
                ) {
                    Text(stringResource(R.string.workout_extra_set))
                }
            }

            // H6-2: estado "aquecimento" antes da 1ª série válida + opção pular.
            // Local à tela (não persiste): pular apenas oculta o aviso.
            if (exercise.sets.isEmpty() && !warmupSkipped) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.workout_warmup_state),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    TextButton(
                        onClick = onSkipWarmup,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text(stringResource(R.string.workout_warmup_skip))
                    }
                }
            }

            // H4-12: linha de sugestão com o botão de aplicar ao plano. O
            // toque no botão é o único caminho que grava o alvo no plano.
            val suggestionText = suggestionLabel(suggestion)
            if (suggestionText != null) {
                Text(
                    text = suggestionText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = TreinosSpacing.space2xs),
                )
            }
            if (canApplyProgression) {
                OutlinedButton(
                    onClick = onApplyProgression,
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().padding(top = TreinosSpacing.spaceXs),
                ) {
                    Text(stringResource(R.string.workout_apply_progression))
                }
            }

            // H4-11: nota do exercício no plano — texto atual ou convite;
            // tocar abre o diálogo de nota.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onEditNote),
            ) {
                Text(
                    text = stringResource(R.string.workout_note_exercise_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = exerciseNote.ifBlank { stringResource(R.string.workout_note_exercise_add) },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

/** H4-6: letra do grupo derivada do índice (A, B, …); além de Z usa G+n. */
private fun supersetGroupLetter(groupIndex: Int): String =
    if (groupIndex < 26) ('A' + groupIndex).toString() else "G${groupIndex + 1}"

@Composable
private fun setDetailText(set: SetLogEntity): String {
    val typePart = setTypeLabel(set.setType)
    val repsPart = set.reps?.let { stringResource(R.string.workout_reps, it) }
    val weightPart = set.weightKg?.let { formatKg(it) }
    val rpePart = set.rpe?.let { "RPE ${formatDecimal(it, 1)}" }
    val rirPart = set.rir?.let { "RIR $it" }
    return buildString {
        typePart?.let { append(it) }
        repsPart?.let { if (isNotEmpty()) append(" • "); append(it) }
        weightPart?.let { if (isNotEmpty()) append(" • "); append(it) }
        rpePart?.let { if (isNotEmpty()) append(" • "); append(it) }
        rirPart?.let { if (isNotEmpty()) append(" • "); append(it) }
        if (repsPart == null && weightPart == null && rpePart == null && rirPart == null) {
            append(stringResource(R.string.workout_set_recorded))
        }
    }
}

/** H4-4: rótulo do tipo; `null` para série normal (sem selo). */
@Composable
private fun setTypeLabel(setType: String): String? = when (setType) {
    SET_TYPE_WARMUP -> stringResource(R.string.workout_set_type_warmup)
    SET_TYPE_DROP -> stringResource(R.string.workout_set_type_drop)
    SET_TYPE_AMRAP -> stringResource(R.string.workout_set_type_amrap)
    else -> null
}

/** Verdadeiro quando as séries planejadas do exercício já foram registradas. */
private fun exerciseIsCompleted(exercise: SessionExerciseWithSets): Boolean =
    calculateProgress(
        plannedSets = exercise.exercise.plannedSets,
        completedSets = exercise.exercise.completedSets,
        sets = exercise.sets.map { SetRecord(it.setNumber, it.reps, it.weightKg, it.rpe) },
    ).isCompleted

/** Rótulo da última série: "60 kg × 10", "10 reps" ou "60 kg"; `null` sem dados. */
private fun lastSetLabel(set: SetLogEntity, repsTemplate: String): String? = when {
    set.weightKg != null && set.reps != null -> "${formatKg(set.weightKg)} × ${set.reps}"
    set.reps != null -> String.format(repsTemplate, set.reps)
    set.weightKg != null -> formatKg(set.weightKg)
    else -> null
}

private fun formatSeconds(seconds: Int): String {
    val minutes = seconds / 60
    val rest = seconds % 60
    return "${minutes.toString().padStart(2, '0')}:${rest.toString().padStart(2, '0')}"
}
