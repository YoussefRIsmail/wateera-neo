package com.wateera.app.feature.hub

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wateera.app.R
import com.wateera.app.core.designsystem.*
import com.wateera.app.data.local.GoalEntity
import com.wateera.app.data.local.ProjectEntity
import com.wateera.app.domain.engine.DomainCalculators

@Composable
fun LifeHubScreen(
    financeEnabled: Boolean,
    isArabic: Boolean = false,
    initialTab: Int = 0,
    onEnableFinance: () -> Unit = {},
    onBack: () -> Unit,
    onOpenSearch: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    viewModel: LifeHubViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = WateeraTheme.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }

    var showProjectDialog by remember { mutableStateOf(false) }
    var editingProject by remember { mutableStateOf<ProjectEntity?>(null) }
    var pName by remember { mutableStateOf("") }
    var pDesc by remember { mutableStateOf("") }
    var pArea by remember { mutableStateOf("Work") }
    var pProgress by remember { mutableFloatStateOf(0f) }

    var showGoalDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<GoalEntity?>(null) }
    var gTitle by remember { mutableStateOf("") }
    var gTarget by remember { mutableStateOf("10") }
    var gUnit by remember { mutableStateOf("milestones") }
    var gArea by remember { mutableStateOf("Learning") }

    var showFinanceDialog by remember { mutableStateOf(false) }
    var txTitle by remember { mutableStateOf("") }
    var txMajor by remember { mutableStateOf("") }
    var txIncome by remember { mutableStateOf(false) }
    var txCategory by remember { mutableStateOf("General") }
    val shareNoAppMsg = stringResource(R.string.share_no_app)

    val tabs = listOf(
        stringResource(R.string.hub_projects),
        stringResource(R.string.hub_goals),
        stringResource(R.string.hub_finance)
    )
    val financeCats = listOf("General", "Savings", "Food", "Transport", "Bills", "Work")
    val lifeAreas = listOf("Work", "Personal", "Health", "Learning", "Home", "Finance")

    if (showProjectDialog || editingProject != null) {
        val current = editingProject
        AlertDialog(
            onDismissRequest = { showProjectDialog = false; editingProject = null },
            title = { Text(stringResource(if (current == null) R.string.project_add_title else R.string.project_edit_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(pName, { pName = it }, label = { Text(stringResource(R.string.field_item_title)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(pDesc, { pDesc = it }, label = { Text(stringResource(R.string.field_detailed_notes)) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(lifeAreas) { area ->
                            FilterChip(selected = pArea == area, onClick = { pArea = area }, label = { Text(WateeraLabelFormatter.formatLifeArea(area, isArabic)) })
                        }
                    }
                    if (current != null) {
                        Text(stringResource(R.string.project_progress_label, pProgress.toInt()), style = MaterialTheme.typography.labelMedium)
                        Slider(value = pProgress, onValueChange = { pProgress = it }, valueRange = 0f..100f)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (current == null) viewModel.addProject(pName, pDesc, pArea)
                    else viewModel.updateProject(current, pName, pDesc, pArea, pProgress.toInt())
                    pName = ""; pDesc = ""; showProjectDialog = false; editingProject = null
                }) { Text(stringResource(R.string.action_save_capture)) }
            },
            dismissButton = { TextButton({ showProjectDialog = false; editingProject = null }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }

    if (showGoalDialog || editingGoal != null) {
        val current = editingGoal
        AlertDialog(
            onDismissRequest = { showGoalDialog = false; editingGoal = null },
            title = { Text(stringResource(if (current == null) R.string.goal_add_title else R.string.goal_edit_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(gTitle, { gTitle = it }, label = { Text(stringResource(R.string.field_item_title)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(gTarget, { gTarget = it.filter(Char::isDigit) }, label = { Text(stringResource(R.string.goal_target_hint)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(gUnit, { gUnit = it }, label = { Text(stringResource(R.string.goal_unit_hint)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(lifeAreas) { area ->
                            FilterChip(selected = gArea == area, onClick = { gArea = area }, label = { Text(WateeraLabelFormatter.formatLifeArea(area, isArabic)) })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val targetInt = gTarget.toIntOrNull()?.coerceAtLeast(1) ?: 10
                    if (current == null) viewModel.addGoal(gTitle, targetInt, gUnit)
                    else viewModel.updateGoal(current, gTitle, targetInt, gUnit, gArea)
                    gTitle = ""; showGoalDialog = false; editingGoal = null
                }) { Text(stringResource(R.string.action_save_capture)) }
            },
            dismissButton = { TextButton({ showGoalDialog = false; editingGoal = null }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }

    if (showFinanceDialog) {
        AlertDialog(
            onDismissRequest = { showFinanceDialog = false },
            title = { Text(stringResource(R.string.finance_add_expense)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !txIncome, onClick = { txIncome = false }, label = { Text(stringResource(R.string.finance_expense_label)) })
                        FilterChip(selected = txIncome, onClick = { txIncome = true }, label = { Text(stringResource(R.string.finance_income_label)) })
                    }
                    OutlinedTextField(txTitle, { txTitle = it }, label = { Text(stringResource(R.string.field_item_title)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(txMajor, { txMajor = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text(stringResource(R.string.finance_amount_egp)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text(stringResource(R.string.finance_category_label), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(financeCats) { cat ->
                            FilterChip(selected = txCategory == cat, onClick = { txCategory = cat }, label = { Text(cat) })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton({
                    val minor = runCatching { txMajor.trim().toBigDecimal().movePointRight(2).setScale(0, java.math.RoundingMode.HALF_UP).longValueExact() }.getOrDefault(0L)
                    if (txTitle.isNotBlank() && minor > 0L) {
                        viewModel.addTransaction(txTitle, minor, txIncome, txCategory)
                        txTitle = ""; txMajor = ""; showFinanceDialog = false
                    }
                }) { Text(stringResource(R.string.action_save_capture)) }
            },
            dismissButton = { TextButton({ showFinanceDialog = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { WateeraDetailTopBar(stringResource(R.string.life_hub), onBack, onOpenSearch, onOpenNotifications) }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(tabs) { idx, label ->
                    val active = selectedTab == idx
                    Surface(onClick = { selectedTab = idx }, shape = CircleShape, color = if (active) colors.primaryEmerald else colors.surfaceCard, border = BorderStroke(1.3.dp, colors.inkOutline)) {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = if (active) colors.onPrimaryEmerald else colors.textPrimary, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> {
                item {
                    WateeraPillButton("+ ${stringResource(R.string.project_add_title)}", {
                        editingProject = null; pName = ""; pDesc = ""; pArea = "Work"; pProgress = 0f; showProjectDialog = true
                    }, modifier = Modifier.fillMaxWidth())
                }
                if (state.projects.isEmpty()) item { WateeraOutlinedCard { Text(stringResource(R.string.empty_projects_hint), Modifier.padding(16.dp), color = colors.textSecondary) } }
                else items(state.projects, key = { it.id }) { project ->
                    val linked = state.tasks.filter { it.projectId == project.id }
                    val pct = if (linked.isNotEmpty()) DomainCalculators.completionPercent(linked.count { it.isCompleted }, linked.size) else project.manualProgressPercent
                    WateeraOutlinedCard(cornerRadius = 18.dp, onClick = { viewModel.advanceProject(project) }) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(project.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                WateeraPillBadge("$pct%", colors.tertiaryLime, colors.onTertiaryLime)
                                IconButton(onClick = {
                                    editingProject = project
                                    pName = project.name
                                    pDesc = project.description
                                    pArea = project.lifeArea
                                    pProgress = project.manualProgressPercent.toFloat()
                                }) { Icon(Icons.Rounded.Edit, stringResource(R.string.action_edit), tint = colors.textSecondary) }
                                IconButton(onClick = { viewModel.deleteProject(project) }) { Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.action_delete), tint = colors.dangerMuted) }
                            }
                            if (project.description.isNotBlank()) Text(project.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            Text("${WateeraLabelFormatter.formatLifeArea(project.lifeArea, isArabic)} · ${linked.size} ${stringResource(R.string.focus_tab_tasks)}", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            LinearProgressIndicator(progress = { pct / 100f }, modifier = Modifier.fillMaxWidth().height(8.dp), color = colors.primaryEmerald, trackColor = colors.surfaceMintTint)
                        }
                    }
                }
            }
            1 -> {
                item {
                    WateeraPillButton("+ ${stringResource(R.string.goal_add_title)}", {
                        editingGoal = null; gTitle = ""; gTarget = "10"; gUnit = "milestones"; gArea = "Learning"; showGoalDialog = true
                    }, modifier = Modifier.fillMaxWidth())
                }
                if (state.goals.isEmpty()) item { WateeraOutlinedCard { Text(stringResource(R.string.empty_goals_hint), Modifier.padding(16.dp), color = colors.textSecondary) } }
                else items(state.goals, key = { it.id }) { goal ->
                    val pct = DomainCalculators.completionPercent(goal.currentValue, goal.targetValue)
                    WateeraOutlinedCard(cornerRadius = 18.dp) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(goal.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                WateeraPillBadge("${goal.currentValue}/${goal.targetValue}", colors.secondaryLilac, colors.onSecondaryLilac)
                                IconButton(onClick = {
                                    editingGoal = goal
                                    gTitle = goal.title
                                    gTarget = goal.targetValue.toString()
                                    gUnit = goal.unitLabel
                                    gArea = goal.lifeArea
                                }) { Icon(Icons.Rounded.Edit, stringResource(R.string.action_edit), tint = colors.textSecondary) }
                                IconButton(onClick = { viewModel.deleteGoal(goal) }) { Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.action_delete), tint = colors.dangerMuted) }
                            }
                            LinearProgressIndicator(progress = { pct / 100f }, modifier = Modifier.fillMaxWidth().height(8.dp), color = colors.primaryEmerald, trackColor = colors.surfaceMintTint)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WateeraPillButton("-1", { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); viewModel.adjustGoal(goal, -1) }, filled = false)
                                WateeraPillButton("+1", { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); viewModel.adjustGoal(goal, 1) }, filled = true)
                            }
                        }
                    }
                }
            }
            else -> {
                if (!financeEnabled) item {
                    WateeraOutlinedCard(containerColor = colors.surfaceMintTint) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(stringResource(R.string.finance_disabled_hint), color = colors.textPrimary)
                            WateeraPillButton(stringResource(R.string.action_enable_finance), onEnableFinance, filled = true)
                        }
                    }
                } else {
                    item {
                        WateeraOutlinedCard(containerColor = colors.primaryEmerald, cornerRadius = 20.dp) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.finance_balance), style = MaterialTheme.typography.bodySmall, color = colors.onPrimaryEmerald.copy(alpha = 0.85f))
                                Text(DomainCalculators.formatMinorUnits(state.netBalanceMinor, "EGP"), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = colors.onPrimaryEmerald)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    WateeraPillButton(stringResource(R.string.finance_add_expense), { showFinanceDialog = true }, filled = false)
                                    WateeraPillButton(stringResource(R.string.export_csv_btn), {
                                        viewModel.exportFinanceCsv { csv ->
                                            val i = Intent(Intent.ACTION_SEND).apply { type = "text/csv"; putExtra(Intent.EXTRA_TEXT, csv) }
                                            runCatching { context.startActivity(Intent.createChooser(i, context.getString(R.string.export_csv_btn))) }
                                                .onFailure { android.widget.Toast.makeText(context, shareNoAppMsg, android.widget.Toast.LENGTH_SHORT).show() }
                                        }
                                    }, filled = false)
                                }
                            }
                        }
                    }
                    items(state.transactions, key = { it.id }) { tx ->
                        WateeraOutlinedCard(cornerRadius = 14.dp, shadowOffset = 2.dp) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(tx.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                    Text(tx.category, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                                val signed = if (tx.isIncome) tx.amountMinorUnits else -tx.amountMinorUnits
                                Text(DomainCalculators.formatMinorUnits(signed, tx.currencyCode), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = if (tx.isIncome) colors.primaryEmerald else colors.dangerMuted)
                                IconButton(onClick = { viewModel.deleteTransaction(tx) }) { Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.action_delete), tint = colors.dangerMuted) }
                            }
                        }
                    }
                }
            }
        }
    }
}
