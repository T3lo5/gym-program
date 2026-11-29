package com.treinos.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.treinos.app.R
import com.treinos.app.data.MeasurementPhotoStore
import com.treinos.app.data.MeasurementValidator
import com.treinos.app.data.local.BodyMeasurementEntity
import com.treinos.app.ui.TreinosSpacing
import com.treinos.app.ui.MeasurementDraft
import com.treinos.app.ui.components.ConfirmationDialog
import com.treinos.app.ui.components.ProgressLineChart
import com.treinos.app.ui.components.ScreenTopBar
import com.treinos.app.ui.components.StatusText
import com.treinos.app.ui.components.statusIsSuccess
import com.treinos.app.ui.formatDateTime
import com.treinos.app.ui.formatDecimal
import com.treinos.app.ui.formatKg
import com.treinos.app.ui.measurements.latestMeasurement
import com.treinos.app.ui.measurements.trendDeltaKg
import com.treinos.app.ui.measurements.weightTrendPoints
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.launch

/**
 * H4-8 + H6-5: "Peso e medidas" — tendência do peso no gráfico da H4-2
 * ([ProgressLineChart], nenhum gráfico novo), lista por `measuredAt` desc,
 * formulário validado com foto de progresso e exclusão que apaga o arquivo.
 *
 * H6-5 (regra 1): tendência + delta + último peso vêm **antes** do formulário;
 * sem dados, o empty state com CTA ocupa a primeira dobra. O formulário continua
 * sempre acessível logo abaixo. Editar reabre o formulário com prefill e grava
 * UPDATE por id, preservando `measuredAt` e `source` (regra 2). Fotos abrem em
 * tela cheia e "Comparar" mostra as duas mais recentes lado a lado (regra 3).
 *
 * Tudo é offline: as fotos ficam em `filesDir/progress-photos/` e nunca saem do
 * aparelho (o aviso de privacidade aparece no formulário).
 */

private const val MILLIS_PER_DAY = 86_400_000L

/** Saver do dia selecionado (epochDay), para sobreviver a recriação da activity. */
private val measuredDateSaver = Saver<LocalDate, Long>(
    save = { it.toEpochDay() },
    restore = { LocalDate.ofEpochDay(it) },
)

@Composable
fun MeasurementsScreen(
    measurements: List<BodyMeasurementEntity>,
    message: String?,
    pendingPhotoPath: String?,
    onBack: () -> Unit,
    onSave: suspend (MeasurementDraft) -> Boolean,
    onUpdate: suspend (Long, MeasurementDraft, String?) -> Boolean,
    onDelete: (Long) -> Unit,
    onRemovePhoto: () -> Unit,
    onCopyLatestToProfile: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenGallery: () -> Unit,
    onClearMessage: () -> Unit,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var pendingDeleteId by remember { mutableStateOf<Long?>(null) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var formEpoch by rememberSaveable { mutableIntStateOf(0) }
    var viewerPhotoPath by remember { mutableStateOf<String?>(null) }
    var compareOpen by remember { mutableStateOf(false) }

    val editing = measurements.firstOrNull { it.id == editingId }
    val photosForCompare = remember(measurements) {
        measurements
            .mapNotNull { measurement ->
                measurement.photoPath?.takeIf { path -> MeasurementPhotoStore.exists(path) }
                    ?.let { path -> path to measurement.measuredAt }
            }
            .sortedBy { it.second }
            .takeLast(2)
    }

    Scaffold(
        topBar = { ScreenTopBar(title = stringResource(R.string.screen_measurements), onBack = onBack) },
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
            contentPadding = PaddingValues(TreinosSpacing.spaceM),
            verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceM),
        ) {
            // H6-5 regra 1: tendência (ou empty state) na primeira dobra.
            item {
                if (measurements.isNotEmpty()) {
                    MeasurementTrendCard(
                        measurements = measurements,
                        onCopyLatestToProfile = onCopyLatestToProfile,
                        onCompare = { compareOpen = true },
                        canCompare = photosForCompare.size >= 2,
                    )
                } else {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(TreinosSpacing.spaceXL),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
                        ) {
                            Text(
                                text = stringResource(R.string.measurements_empty_title),
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = stringResource(R.string.measurements_empty_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(
                                onClick = { scope.launch { listState.animateScrollToItem(1) } },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text(stringResource(R.string.measurements_empty_cta))
                            }
                        }
                    }
                }
            }

            // Formulário sempre acessível; `key` reinicia os campos ao trocar
            // entre criação e edição (e ao salvar com sucesso).
            item {
                key(editing?.id, formEpoch) {
                    MeasurementFormCard(
                        initial = editing,
                        pendingPhotoPath = pendingPhotoPath,
                        message = message,
                        onSave = onSave,
                        onUpdate = onUpdate,
                        onRemovePhoto = onRemovePhoto,
                        onOpenCamera = onOpenCamera,
                        onOpenGallery = onOpenGallery,
                        onClearMessage = onClearMessage,
                        onDone = {
                            editingId = null
                            formEpoch++
                        },
                    )
                }
            }

            items(measurements.size) { index ->
                val measurement = measurements[index]
                MeasurementRow(
                    measurement = measurement,
                    isEditing = editingId == measurement.id,
                    onEdit = {
                        editingId = measurement.id
                        scope.launch { listState.animateScrollToItem(1) }
                    },
                    onDelete = { pendingDeleteId = measurement.id },
                    onOpenPhoto = { viewerPhotoPath = it },
                )
            }
        }
    }

    ConfirmationDialog(
        visible = pendingDeleteId != null,
        onDismiss = { pendingDeleteId = null },
        onConfirm = {
            pendingDeleteId?.let(onDelete)
            pendingDeleteId = null
        },
        title = stringResource(R.string.measurements_delete_title),
        message = stringResource(R.string.measurements_delete_body),
        confirmLabel = stringResource(R.string.common_delete),
        isDestructive = true,
    )

    viewerPhotoPath?.let { path ->
        PhotoViewerDialog(
            photoPath = path,
            caption = measurements.firstOrNull { it.photoPath == path }?.let { formatDateTime(it.measuredAt) }.orEmpty(),
            onDismiss = { viewerPhotoPath = null },
        )
    }

    if (compareOpen && photosForCompare.size >= 2) {
        ComparePhotosDialog(
            photos = photosForCompare,
            onDismiss = { compareOpen = false },
        )
    }
}

/**
 * Formulário de entrada (regras 1–3 e 8): validação inline por campo com os
 * helpers puros de [MeasurementValidator], botão de salvar desabilitado quando
 * algo está fora da faixa e foto anexada antes de gravar.
 *
 * H6-5 regra 3: todos os campos usam `rememberSaveable` — girar o aparelho não
 * perde o que foi digitado (o `key` do chamador só muda em criação/edição/save).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MeasurementFormCard(
    initial: BodyMeasurementEntity?,
    pendingPhotoPath: String?,
    message: String?,
    onSave: suspend (MeasurementDraft) -> Boolean,
    onUpdate: suspend (Long, MeasurementDraft, String?) -> Boolean,
    onRemovePhoto: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenGallery: () -> Unit,
    onClearMessage: () -> Unit,
    onDone: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var measuredDate by rememberSaveable(stateSaver = measuredDateSaver) {
        mutableStateOf(
            initial?.measuredAt
                ?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate() }
                ?: LocalDate.now(),
        )
    }
    var weightText by rememberSaveable { mutableStateOf(initial?.weightKg?.let { formatDecimal(it, 1) } ?: "") }
    var bodyFatText by rememberSaveable { mutableStateOf(initial?.bodyFatPercent?.let { formatDecimal(it, 1) } ?: "") }
    var waistText by rememberSaveable { mutableStateOf(initial?.waistCm?.let { formatDecimal(it, 1) } ?: "") }
    var chestText by rememberSaveable { mutableStateOf(initial?.chestCm?.let { formatDecimal(it, 1) } ?: "") }
    var armText by rememberSaveable { mutableStateOf(initial?.armCm?.let { formatDecimal(it, 1) } ?: "") }
    var thighText by rememberSaveable { mutableStateOf(initial?.thighCm?.let { formatDecimal(it, 1) } ?: "") }
    var hipText by rememberSaveable { mutableStateOf(initial?.hipCm?.let { formatDecimal(it, 1) } ?: "") }
    var notesText by rememberSaveable { mutableStateOf(initial?.notes ?: "") }
    var photoCleared by rememberSaveable { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    val parsedWeight = MeasurementValidator.parse(weightText)
    val parsedBodyFat = MeasurementValidator.parse(bodyFatText)
    val parsedWaist = MeasurementValidator.parse(waistText)
    val parsedChest = MeasurementValidator.parse(chestText)
    val parsedArm = MeasurementValidator.parse(armText)
    val parsedThigh = MeasurementValidator.parse(thighText)
    val parsedHip = MeasurementValidator.parse(hipText)

    // `measuredAt` = dia escolhido + hora atual: hoje é ~agora, ontem é passado
    // e um dia futuro cai na regra 3 ("Data no futuro"). Na edição, a data
    // original é preservada — editar não reordena a série temporal.
    val zone = ZoneId.systemDefault()
    val draftMillis = if (initial != null && measuredDate.toEpochDay() ==
        Instant.ofEpochMilli(initial.measuredAt).atZone(zone).toLocalDate().toEpochDay()
    ) {
        initial.measuredAt
    } else {
        measuredDate.atTime(LocalTime.now()).atZone(zone).toInstant().toEpochMilli()
    }
    val dateValid = MeasurementValidator.isDateValid(draftMillis, System.currentTimeMillis())
    val hasValue = listOf(parsedWeight, parsedBodyFat, parsedWaist, parsedChest, parsedArm, parsedThigh, parsedHip)
        .any { it != null }
    val formValid = hasValue && dateValid &&
        weightErrorRes(weightText, parsedWeight) == null &&
        bodyFatErrorRes(bodyFatText, parsedBodyFat) == null &&
        circumferenceErrorRes(waistText, parsedWaist) == null &&
        circumferenceErrorRes(chestText, parsedChest) == null &&
        circumferenceErrorRes(armText, parsedArm) == null &&
        circumferenceErrorRes(thighText, parsedThigh) == null &&
        circumferenceErrorRes(hipText, parsedHip) == null

    val shownPhotoPath = when {
        photoCleared -> null
        pendingPhotoPath != null -> pendingPhotoPath
        else -> initial?.photoPath
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(TreinosSpacing.spaceM),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(
                    if (initial != null) R.string.measurements_form_title_edit
                    else R.string.measurements_form_title,
                ),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )

            // Campo somente leitura: o toque abre o seletor de datas (o overlay
            // cobre o campo, então o teclado nunca aparece).
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = measuredDate.format(inputDateFormatter),
                    onValueChange = { },
                    readOnly = true,
                    label = { Text(stringResource(R.string.measurements_field_date)) },
                    isError = !dateValid,
                    supportingText = {
                        if (!dateValid) Text(stringResource(R.string.measurements_error_future_date))
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable { showDatePicker = true },
                )
            }

            MeasurementNumberField(
                label = stringResource(R.string.measurements_field_weight),
                value = weightText,
                onValueChange = { weightText = it },
                errorRes = weightErrorRes(weightText, parsedWeight),
            )
            MeasurementNumberField(
                label = stringResource(R.string.measurements_field_body_fat),
                value = bodyFatText,
                onValueChange = { bodyFatText = it },
                errorRes = bodyFatErrorRes(bodyFatText, parsedBodyFat),
            )
            MeasurementNumberField(
                label = stringResource(R.string.measurements_field_waist),
                value = waistText,
                onValueChange = { waistText = it },
                errorRes = circumferenceErrorRes(waistText, parsedWaist),
            )
            MeasurementNumberField(
                label = stringResource(R.string.measurements_field_chest),
                value = chestText,
                onValueChange = { chestText = it },
                errorRes = circumferenceErrorRes(chestText, parsedChest),
            )
            MeasurementNumberField(
                label = stringResource(R.string.measurements_field_arm),
                value = armText,
                onValueChange = { armText = it },
                errorRes = circumferenceErrorRes(armText, parsedArm),
            )
            MeasurementNumberField(
                label = stringResource(R.string.measurements_field_thigh),
                value = thighText,
                onValueChange = { thighText = it },
                errorRes = circumferenceErrorRes(thighText, parsedThigh),
            )
            MeasurementNumberField(
                label = stringResource(R.string.measurements_field_hip),
                value = hipText,
                onValueChange = { hipText = it },
                errorRes = circumferenceErrorRes(hipText, parsedHip),
            )
            OutlinedTextField(
                value = notesText,
                onValueChange = { notesText = it },
                label = { Text(stringResource(R.string.measurements_field_notes)) },
                modifier = Modifier.fillMaxWidth(),
            )

            if (!hasValue) {
                Text(
                    text = stringResource(R.string.measurements_error_no_value),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            MeasurementPhotoSection(
                photoPath = shownPhotoPath,
                onRemovePhoto = {
                    photoCleared = true
                    onRemovePhoto()
                },
                onOpenCamera = {
                    photoCleared = false
                    onOpenCamera()
                },
                onOpenGallery = {
                    photoCleared = false
                    onOpenGallery()
                },
            )

            message?.let {
                StatusText(text = it, isSuccess = statusIsSuccess(it), announce = true)
                TextButton(onClick = onClearMessage) {
                    Text(stringResource(R.string.settings_btn_clear))
                }
            }

            Button(
                onClick = {
                    scope.launch {
                        val draft = MeasurementDraft(
                            measuredAtMillis = draftMillis,
                            weightKg = weightText,
                            bodyFatPercent = bodyFatText,
                            waistCm = waistText,
                            chestCm = chestText,
                            armCm = armText,
                            thighCm = thighText,
                            hipCm = hipText,
                            notes = notesText,
                        )
                        val saved = if (initial != null) {
                            onUpdate(initial.id, draft, shownPhotoPath)
                        } else {
                            onSave(draft)
                        }
                        // O dia escolhido fica (facilita registrar medidas
                        // antigas em sequência); o `key` do chamador limpa os
                        // valores depois de salvar/ editar com sucesso.
                        if (saved) onDone()
                    }
                },
                enabled = formValid,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.common_save))
            }

            if (initial != null) {
                TextButton(onClick = onDone, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = measuredDate
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        measuredDate = LocalDate.ofEpochDay(millis / MILLIS_PER_DAY)
                    }
                    showDatePicker = false
                }) {
                    Text(stringResource(R.string.common_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun MeasurementNumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    errorRes: Int?,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        isError = errorRes != null,
        supportingText = {
            errorRes?.let { Text(stringResource(it)) }
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun MeasurementPhotoSection(
    photoPath: String?,
    onRemovePhoto: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenGallery: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs)) {
        Row(horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs)) {
            Button(onClick = onOpenCamera, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.measurements_photo_camera))
            }
            OutlinedButton(onClick = onOpenGallery, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.measurements_photo_gallery))
            }
        }
        if (photoPath != null && MeasurementPhotoStore.exists(photoPath)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
            ) {
                AsyncImage(
                    model = File(photoPath),
                    contentDescription = stringResource(R.string.measurements_photo_thumbnail),
                    modifier = Modifier.size(96.dp),
                )
                TextButton(onClick = onRemovePhoto) {
                    Text(stringResource(R.string.measurements_photo_remove))
                }
            }
        }
        Text(
            text = stringResource(R.string.measurements_photo_privacy),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Gráfico da H4-2 + delta do período + cópia explícita do último peso (regra 13). */
@Composable
private fun MeasurementTrendCard(
    measurements: List<BodyMeasurementEntity>,
    onCopyLatestToProfile: () -> Unit,
    onCompare: () -> Unit,
    canCompare: Boolean,
) {
    val points = remember(measurements) { weightTrendPoints(measurements) }
    val delta = remember(measurements) { trendDeltaKg(measurements) }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(TreinosSpacing.spaceM),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.measurements_chart_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            if (points.isNotEmpty()) {
                ProgressLineChart(
                    points = points,
                    valueLabel = { formatKg(it) },
                    contentDescription = stringResource(
                        R.string.measurements_chart_desc,
                        formatKg(points.first().value),
                        formatKg(points.last().value),
                        points.size,
                    ),
                )
                delta?.let {
                    Text(
                        text = stringResource(R.string.measurements_delta, formatKg(it)),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            val latestWeight = remember(measurements) { latestMeasurement(measurements)?.weightKg }
            if (latestWeight != null) {
                TextButton(onClick = onCopyLatestToProfile) {
                    Text(stringResource(R.string.measurements_copy_profile))
                }
            }
            if (canCompare) {
                OutlinedButton(onClick = onCompare, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.measurement_compare_photos))
                }
            }
        }
    }
}

@Composable
private fun MeasurementRow(
    measurement: BodyMeasurementEntity,
    isEditing: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenPhoto: (String) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = if (isEditing) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
        ),
    ) {
        Row(
            modifier = Modifier.padding(TreinosSpacing.spaceS),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(TreinosSpacing.space2xs),
            ) {
                Text(
                    text = formatDateTime(measurement.measuredAt),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (measurement.weightKg != null) {
                    Text(
                        text = formatKg(measurement.weightKg),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }
                val details = measurementDetailsLine(measurement)
                if (details.isNotBlank()) {
                    Text(
                        text = details,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (measurement.notes.isNotBlank()) {
                    Text(
                        text = measurement.notes,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (measurement.photoPath != null) {
                    if (MeasurementPhotoStore.exists(measurement.photoPath)) {
                        AsyncImage(
                            model = File(measurement.photoPath),
                            contentDescription = stringResource(R.string.measurements_photo_thumbnail),
                            modifier = Modifier
                                .size(72.dp)
                                .clickable { onOpenPhoto(measurement.photoPath) },
                        )
                    } else {
                        // Regra 12: medida importada sem o arquivo continua válida.
                        Text(
                            text = stringResource(R.string.measurements_photo_missing),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(TreinosSpacing.space2xs)) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.measurement_edit),
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.common_delete),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

/** Visualizador em tela cheia (H6-5 regra 3). */
@Composable
private fun PhotoViewerDialog(
    photoPath: String,
    caption: String,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = File(photoPath),
                contentDescription = stringResource(R.string.measurements_photo_thumbnail),
                modifier = Modifier.fillMaxWidth(),
            )
            if (caption.isNotBlank()) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(TreinosSpacing.spaceM),
                )
            }
        }
    }
}

/** Duas fotos lado a lado, identificadas pela data (H6-5 regra 3). */
@Composable
private fun ComparePhotosDialog(
    photos: List<Pair<String, Long>>,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(TreinosSpacing.spaceM),
            verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
        ) {
            Text(
                text = stringResource(R.string.measurement_compare_photos),
                style = MaterialTheme.typography.titleMedium,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
            ) {
                photos.forEach { (path, measuredAt) ->
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(TreinosSpacing.space2xs),
                    ) {
                        AsyncImage(
                            model = File(path),
                            contentDescription = stringResource(R.string.measurements_photo_thumbnail),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = formatDateTime(measuredAt),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.common_close))
            }
        }
    }
}

/** Linha resumo "Gordura 18,5% · Cintura 84,0 cm" com os campos presentes. */
@Composable
private fun measurementDetailsLine(measurement: BodyMeasurementEntity): String = listOfNotNull(
    measurement.bodyFatPercent?.let {
        stringResource(R.string.measurements_short_body_fat) + " " + formatDecimal(it, 1) + "%"
    },
    measurement.waistCm?.let { shortCm(R.string.measurements_short_waist, it) },
    measurement.chestCm?.let { shortCm(R.string.measurements_short_chest, it) },
    measurement.armCm?.let { shortCm(R.string.measurements_short_arm, it) },
    measurement.thighCm?.let { shortCm(R.string.measurements_short_thigh, it) },
    measurement.hipCm?.let { shortCm(R.string.measurements_short_hip, it) },
).joinToString(" · ")

@Composable
private fun shortCm(labelRes: Int, value: Double): String =
    stringResource(labelRes) + " " + formatDecimal(value, 1) + " cm"

private fun weightErrorRes(text: String, parsed: Double?): Int? = when {
    text.isBlank() -> null
    parsed == null -> R.string.measurements_error_invalid_number
    !MeasurementValidator.isValidWeight(parsed) -> R.string.measurements_error_weight
    else -> null
}

private fun bodyFatErrorRes(text: String, parsed: Double?): Int? = when {
    text.isBlank() -> null
    parsed == null -> R.string.measurements_error_invalid_number
    !MeasurementValidator.isValidBodyFat(parsed) -> R.string.measurements_error_body_fat
    else -> null
}

private fun circumferenceErrorRes(text: String, parsed: Double?): Int? = when {
    text.isBlank() -> null
    parsed == null -> R.string.measurements_error_invalid_number
    !MeasurementValidator.isValidCircumference(parsed) -> R.string.measurements_error_circumference
    else -> null
}

private val inputDateFormatter = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")
