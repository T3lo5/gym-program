package com.treinos.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.treinos.app.R
import com.treinos.app.ui.TreinosSpacing
import com.treinos.app.ui.history.ExerciseHistory
import com.treinos.app.ui.history.ExerciseSessionSummary
import java.text.DateFormat
import java.util.Date
import kotlin.math.abs

/**
 * H4-2/H4-3: drill-down por exercício — histórico real + PR + tendência.
 * Lê apenas de [ExerciseHistory] (Room local). Sem backend, sem gravação.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseHistorySheet(
    history: ExerciseHistory,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dateFormat = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }
    val latest = history.sessions.firstOrNull()
    val previous = history.sessions.getOrNull(1)
    val trend = trendLabel(latest, previous)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = TreinosSpacing.spaceL)
                .padding(bottom = TreinosSpacing.spaceXL),
            verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceM),
        ) {
            Text(
                text = history.exerciseName.ifBlank { history.exerciseId },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )

            // PR / recorde de todos os tempos — legível no topo.
            val record = history.allTimeRecord
            if (record != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                    ),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(TreinosSpacing.spaceM),
                        verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
                    ) {
                        Text(
                            text = stringResource(R.string.exercise_history_pr_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = formatBestSet(record.weightKg, record.reps),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        val e1rm = record.estimated1RmKg
                        val detail = buildString {
                            if (e1rm != null && e1rm > 0.0) {
                                append("1RM est. ${formatWeight(e1rm)} kg")
                                append(" · ")
                            }
                            append(dateFormat.format(Date(record.achievedAtMillis ?: 0L)))
                        }
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }

            // Tendência simples vs treino anterior (evolução legível).
            if (trend != null) {
                Text(
                    text = trend,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            HorizontalDivider()

            Text(
                text = stringResource(R.string.exercise_history_recent_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )

            if (history.sessions.isEmpty()) {
                Text(
                    text = stringResource(R.string.exercise_history_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                history.sessions.forEach { entry ->
                    SessionRow(entry = entry, dateFormat = dateFormat)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        }
    }
}

@Composable
private fun SessionRow(
    entry: ExerciseSessionSummary,
    dateFormat: DateFormat,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = TreinosSpacing.spaceS),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = dateFormat.format(Date(entry.startedAtMillis)),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (entry.isPersonalRecord) {
                    Text(
                        text = stringResource(R.string.exercise_history_pr_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Text(
                text = "${entry.sets} séries",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = formatBestSet(entry.bestSetWeightKg, entry.bestSetReps),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            val e1rm = entry.estimated1RmKg
            if (e1rm != null && e1rm > 0.0) {
                Text(
                    text = stringResource(R.string.exercise_history_estimated_1rm, formatWeight(e1rm)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun trendLabel(
    latest: ExerciseSessionSummary?,
    previous: ExerciseSessionSummary?,
): String? {
    if (latest == null || previous == null) return null
    val a = latest.bestSetWeightKg
    val b = previous.bestSetWeightKg
    if (a == null || b == null) return null
    val delta = a - b
    return when {
        abs(delta) < 0.01 -> "Tendência: carga estável vs. treino anterior"
        delta > 0 -> "Tendência: ↑ +${formatWeight(delta)} kg vs. treino anterior"
        else -> "Tendência: ↓ ${formatWeight(delta)} kg vs. treino anterior"
    }
}

private fun formatBestSet(weightKg: Double?, reps: Int?): String {
    val repsLabel = reps?.toString() ?: "—"
    val weight = weightKg?.takeIf { it > 0.0 }
    return if (weight == null) {
        "Peso corporal × $repsLabel"
    } else {
        "${formatWeight(weight)} kg × $repsLabel"
    }
}

private fun formatWeight(value: Double): String {
    return if (abs(value % 1.0) < 0.01) value.toInt().toString() else String.format("%.1f", value)
}
