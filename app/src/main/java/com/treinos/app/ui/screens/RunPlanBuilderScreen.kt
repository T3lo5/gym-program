package com.treinos.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.treinos.app.R
import com.treinos.app.data.LocalRunBlock
import com.treinos.app.ui.components.BusyButton
import com.treinos.app.ui.components.SectionTitle
import com.treinos.app.ui.TreinosSpacing

@Composable
fun RunPlanBuilderScreen(
    initialName: String = "",
    initialBlocks: List<LocalRunBlock> = emptyList(),
    onBack: () -> Unit,
    onSave: (name: String, blocks: List<LocalRunBlock>) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var blocks by remember { mutableStateOf(initialBlocks.ifEmpty { listOf(LocalRunBlock(exerciseId = "run_easy", name = "Rodagem leve", durationSeconds = 600)) }) }
    var nameError by remember { mutableStateOf(false) }

    Scaffold { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(TreinosSpacing.spaceM),
            verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS),
        ) {
            item {
                TextButton(onClick = onBack) { Text(stringResource(R.string.common_back)) }
                SectionTitle(stringResource(R.string.run_plan_builder_title))
                Spacer(Modifier.height(TreinosSpacing.spaceS))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; nameError = false },
                    label = { Text(stringResource(R.string.run_plan_name)) },
                    isError = nameError,
                    supportingText = { if (nameError) Text(stringResource(R.string.run_plan_name_error)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
            }

            itemsIndexed(blocks, key = { index, _ -> index }) { index, block ->
                RunBlockEditor(
                    index = index,
                    block = block,
                    canRemove = blocks.size > 1,
                    onChange = { updated ->
                        blocks = blocks.toMutableList().also { it[index] = updated }
                    },
                    onRemove = { blocks = blocks.toMutableList().also { it.removeAt(index) } },
                )
            }

            item {
                OutlinedButton(onClick = {
                    blocks = blocks + LocalRunBlock(exerciseId = "run_interval", name = "Intervalo", durationSeconds = 300)
                }) {
                    Text(stringResource(R.string.run_plan_add_block))
                }
                Spacer(Modifier.height(TreinosSpacing.spaceM))
                HorizontalDivider()
                Spacer(Modifier.height(TreinosSpacing.spaceM))
                Row(horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS)) {
                    BusyButton(
                        busy = false,
                        idleText = stringResource(R.string.run_plan_save),
                        busyText = stringResource(R.string.common_loading),
                        onClick = {
                            val trimmed = name.trim()
                            if (trimmed.isBlank()) { nameError = true; return@BusyButton }
                            val cleaned = blocks.map { b ->
                                b.copy(
                                    name = b.name.trim().ifBlank { "Bloco" },
                                    exerciseId = b.exerciseId.trim().ifBlank { "run_block_${System.currentTimeMillis()}" },
                                )
                            }.filter { (it.durationSeconds ?: 0) > 0 || (it.distanceMeters ?: 0) > 0 || it.name.isNotBlank() }
                            if (cleaned.isEmpty()) return@BusyButton
                            onSave(trimmed, cleaned)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onBack) { Text(stringResource(R.string.common_cancel)) }
                }
            }
        }
    }
}

@Composable
private fun RunBlockEditor(
    index: Int,
    block: LocalRunBlock,
    canRemove: Boolean,
    onChange: (LocalRunBlock) -> Unit,
    onRemove: () -> Unit,
) {
    var name by remember(block.name, index) { mutableStateOf(block.name) }
    var minutes by remember(block.durationSeconds, index) { mutableStateOf(((block.durationSeconds ?: 0) / 60).takeIf { it > 0 }?.toString() ?: "") }
    var meters by remember(block.distanceMeters, index) { mutableStateOf(block.distanceMeters?.toString() ?: "") }
    var notes by remember(block.notes, index) { mutableStateOf(block.notes.orEmpty()) }

    fun emit(n: String = name, m: String = minutes, d: String = meters, no: String = notes) {
        val mins = m.toIntOrNull()?.coerceAtLeast(0)
        val dist = d.toIntOrNull()?.coerceAtLeast(0)
        onChange(
            block.copy(
                name = n,
                durationSeconds = mins?.let { it * 60 }?.takeIf { it > 0 },
                distanceMeters = dist?.takeIf { it > 0 },
                notes = no.trim().ifBlank { null },
            )
        )
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(TreinosSpacing.spaceM), verticalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceXs)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Bloco ${index + 1}", style = MaterialTheme.typography.titleSmall)
                if (canRemove) TextButton(onClick = onRemove) { Text(stringResource(R.string.common_delete)) }
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; emit(n = it) },
                label = { Text(stringResource(R.string.run_plan_block_name)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(TreinosSpacing.spaceS)) {
                OutlinedTextField(
                    value = minutes,
                    onValueChange = { v -> val f = v.filter(Char::isDigit); minutes = f; emit(m = f) },
                    label = { Text(stringResource(R.string.run_plan_block_minutes)) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = meters,
                    onValueChange = { v -> val f = v.filter(Char::isDigit); meters = f; emit(d = f) },
                    label = { Text(stringResource(R.string.run_plan_block_meters)) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
            }
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it; emit(no = it) },
                label = { Text(stringResource(R.string.run_plan_block_notes)) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
