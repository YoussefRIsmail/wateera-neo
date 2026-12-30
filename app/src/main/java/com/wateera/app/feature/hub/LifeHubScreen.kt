package com.wateera.app.feature.hub

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.wateera.app.R
import com.wateera.app.core.database.*
import com.wateera.app.core.designsystem.*
import com.wateera.app.domain.DomainCalculators
import com.wateera.app.feature.WateeraUiState

@Composable
fun LifeHubScreen(
    state: WateeraUiState,
    onBack: () -> Unit,
    onOpenQuickCapture: () -> Unit,
    onAdvanceProject: (ProjectEntity) -> Unit,
    onIncrementGoal: (GoalEntity) -> Unit,
    onToggleRoutineStep: (RoutineEntity, Int) -> Unit,
    onResetRoutine: (RoutineEntity) -> Unit,
    onCycleResourceStatus: (ResourceEntity) -> Unit,
    onUpdateNote: (NoteEntity, String, String) -> Unit,
    onExportFinanceCsv: ((String) -> Unit) -> Unit,
    onAddFinanceEntry: (String, Long, Boolean, String) -> Unit
) {
    val colors = WateeraTheme.colors
    val context = LocalContext.current
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var editNoteTitle by remember { mutableStateOf("") }
    var editNoteContent by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showFinanceDialog by remember { mutableStateOf(false) }
    var txTitle by remember { mutableStateOf("") }
    var txMajor by remember { mutableStateOf("") }
    var txIncome by remember { mutableStateOf(false) }

    val tabs = listOf(
        stringResource(R.string.hub_notebook),
        stringResource(R.string.hub_projects),
        stringResource(R.string.hub_goals),
        stringResource(R.string.hub_routines),
        stringResource(R.string.hub_resources),
        stringResource(R.string.hub_finance)
    )


    editingNote?.let { targetNote ->
        AlertDialog(
            onDismissRequest = { editingNote = null },
            title = { Text(stringResource(R.string.edit_note_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(editNoteTitle, { editNoteTitle = it }, singleLine = true)
                    OutlinedTextField(editNoteContent, { editNoteContent = it }, minLines = 4)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateNote(targetNote, editNoteTitle, editNoteContent)
                    editingNote = null
                }) { Text(stringResource(R.string.action_save_changes)) }
            },
            dismissButton = { TextButton({ editingNote = null }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }

    if (showFinanceDialog) {
        AlertDialog(
            onDismissRequest = { showFinanceDialog = false },
            title = { Text(stringResource(R.string.finance_add_expense)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(txTitle, { txTitle = it }, label = { Text(stringResource(R.string.field_item_title)) }, singleLine = true)
                    OutlinedTextField(txMajor, { txMajor = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Amount (EGP)") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(txIncome, { txIncome = it })
                        Text("Income (+)")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val minor = ((txMajor.toDoubleOrNull() ?: 0.0) * 100.0).toLong()
                    if (txTitle.isNotBlank() && minor > 0L) {
                        onAddFinanceEntry(txTitle, minor, txIncome, "Personal")
                        txTitle = ""; txMajor = ""; showFinanceDialog = false
                    }
                }) { Text(stringResource(R.string.action_save_capture)) }
            },
            dismissButton = { TextButton({ showFinanceDialog = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.canvasBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            WateeraDetailTopBar(stringResource(R.string.life_hub), onBack, onOpenQuickCapture, onOpenQuickCapture)
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(tabs) { idx, label ->
                    val active = selectedTab == idx
                    Surface(
                        onClick = { selectedTab = idx },
                        shape = CircleShape,
                        color = if (active) colors.primaryEmerald else colors.surfaceCard,
                        border = BorderStroke(1.3.dp, colors.inkOutline)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) colors.onPrimaryEmerald else colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> { // Notebook
                if (state.notes.isEmpty()) {
                    item { WateeraOutlinedCard { Text(stringResource(R.string.empty_notes_hint), modifier = Modifier.padding(16.dp), color = colors.textSecondary) } }
                } else {
                    items(state.notes, key = { it.id }) { note ->
                        WateeraOutlinedCard(cornerRadius = 18.dp, onClick = { editingNote = note; editNoteTitle = note.title; editNoteContent = note.content }) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(note.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                    WateeraPillBadge(stringResource(R.string.revisions_badge, note.revisionCount), colors.surfaceMintTint, colors.primaryEmerald)
                                }
                                Text(note.content, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                                val links = note.backlinksCsv.split(",").filter { it.isNotBlank() }
                                if (links.isNotEmpty()) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(links) { link -> WateeraPillBadge("[[$link]]", colors.secondaryLilac, colors.onSecondaryLilac) }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> { // Projects
                if (state.projects.isEmpty()) {
                    item { WateeraOutlinedCard { Text(stringResource(R.string.empty_projects_hint), modifier = Modifier.padding(16.dp), color = colors.textSecondary) } }
                } else {
                    items(state.projects, key = { it.id }) { project ->
                        val linked = state.tasks.filter { it.projectId == project.id }
                        val pct = if (linked.isNotEmpty()) DomainCalculators.completionPercent(linked.count { it.isCompleted }, linked.size) else project.manualProgressPercent
                        WateeraOutlinedCard(cornerRadius = 18.dp, onClick = { onAdvanceProject(project) }) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(project.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    WateeraPillBadge("$pct%", colors.tertiaryLime, colors.onTertiaryLime)
                                }
                                if (project.description.isNotBlank()) Text(project.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                LinearProgressIndicator(progress = { pct / 100f }, modifier = Modifier.fillMaxWidth().height(8.dp), color = colors.primaryEmerald, trackColor = colors.surfaceMintTint)
                            }
                        }
                    }
                }
            }

            2 -> { // Goals
                if (state.goals.isEmpty()) {
                    item { WateeraOutlinedCard { Text(stringResource(R.string.empty_goals_hint), modifier = Modifier.padding(16.dp), color = colors.textSecondary) } }
                } else {
                    items(state.goals, key = { it.id }) { goal ->
                        val pct = DomainCalculators.completionPercent(goal.currentValue, goal.targetValue)
                        WateeraOutlinedCard(cornerRadius = 18.dp, onClick = { onIncrementGoal(goal) }) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(goal.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                    WateeraPillBadge("${goal.currentValue}/${goal.targetValue} ${goal.unitLabel}", colors.secondaryLilac, colors.onSecondaryLilac)
                                }
                                LinearProgressIndicator(progress = { pct / 100f }, modifier = Modifier.fillMaxWidth().height(8.dp), color = colors.primaryEmerald, trackColor = colors.surfaceMintTint)
                            }
                        }
                    }
                }
            }

            3 -> { // Routines
                if (state.routines.isEmpty()) {
                    item { WateeraOutlinedCard { Text(stringResource(R.string.empty_routines_hint), modifier = Modifier.padding(16.dp), color = colors.textSecondary) } }
                } else {
                    items(state.routines, key = { it.id }) { routine ->
                        val steps = routine.stepsJson.split("|").filter { it.isNotBlank() }
                        WateeraOutlinedCard(cornerRadius = 18.dp) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text(routine.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                        Text(routine.scheduleHint, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                    }
                                    WateeraPillButton(stringResource(R.string.routine_reset), { onResetRoutine(routine) }, filled = false)
                                }
                                steps.forEachIndexed { idx, step ->
                                    val done = (routine.completedMask and (1 shl idx)) != 0
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(checked = done, onCheckedChange = { onToggleRoutineStep(routine, idx) })
                                        Text(
                                            text = step,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textPrimary,
                                            textDecoration = if (done) TextDecoration.LineThrough else null
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            4 -> { // Resources
                if (state.resources.isEmpty()) {
                    item { WateeraOutlinedCard { Text(stringResource(R.string.empty_resources_hint), modifier = Modifier.padding(16.dp), color = colors.textSecondary) } }
                } else {
                    items(state.resources, key = { it.id }) { res ->
                        WateeraOutlinedCard(cornerRadius = 16.dp, onClick = { onCycleResourceStatus(res) }) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(res.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                    WateeraPillBadge(res.status, colors.tertiaryLime, colors.onTertiaryLime)
                                }
                                if (res.url.isNotBlank()) Text(res.url, style = MaterialTheme.typography.bodySmall, color = colors.primaryEmerald)
                            }
                        }
                    }
                }
            }

            else -> { // Optional Finance
                if (!state.prefs.financeModuleEnabled) {
                    item { WateeraOutlinedCard(containerColor = colors.surfaceMintTint) { Text(stringResource(R.string.finance_disabled_hint), modifier = Modifier.padding(16.dp), color = colors.textPrimary) } }
                } else {
                    item {
                        WateeraOutlinedCard(containerColor = colors.primaryEmerald, cornerRadius = 20.dp) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.finance_balance), style = MaterialTheme.typography.bodySmall, color = colors.onPrimaryEmerald.copy(alpha = 0.85f))
                                Text(DomainCalculators.formatMinorUnits(state.netFinanceMinorUnits, "EGP"), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = colors.onPrimaryEmerald)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    WateeraPillButton(stringResource(R.string.finance_add_expense), { showFinanceDialog = true }, filled = false)
                                    WateeraPillButton(stringResource(R.string.export_csv_btn), {
                                        onExportFinanceCsv { csv ->
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/csv"
                                                putExtra(Intent.EXTRA_SUBJECT, "wateera_finance.csv")
                                                putExtra(Intent.EXTRA_TEXT, csv)
                                            }
                                            context.startActivity(Intent.createChooser(intent, "Export CSV"))
                                        }
                                    }, filled = false)
                                }
                            }
                        }
                    }
                    items(state.transactions, key = { it.id }) { tx ->
                        WateeraOutlinedCard(cornerRadius = 14.dp, shadowOffset = 2.dp) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(tx.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                    Text(tx.category, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                                val signed = if (tx.isIncome) tx.amountMinorUnits else -tx.amountMinorUnits
                                Text(
                                    text = DomainCalculators.formatMinorUnits(signed, tx.currencyCode),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (tx.isIncome) colors.primaryEmerald else colors.dangerMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
