package com.wateera.app.feature.focus

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wateera.app.R
import com.wateera.app.core.designsystem.*
import com.wateera.app.data.local.ItemStatus

@Composable
fun FocusScreen(
    isArabic: Boolean = false,
    onTaskClick: (String) -> Unit,
    onOpenQuickCapture: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    viewModel: FocusViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = WateeraTheme.colors
    var selectedSection by remember { mutableIntStateOf(0) }
    var quickTaskTitle by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var f1 by remember { mutableStateOf("") }
    var f2 by remember { mutableStateOf("") }
    var f3 by remember { mutableStateOf("") }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = {
                Text(
                    when (selectedSection) {
                        1 -> stringResource(R.string.hub_projects)
                        2 -> stringResource(R.string.hub_goals)
                        else -> stringResource(R.string.hub_routines)
                    }
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(f1, { f1 = it }, label = { Text(stringResource(R.string.field_item_title)) }, singleLine = true)
                    OutlinedTextField(
                        f2, { f2 = it },
                        label = { Text(if (selectedSection == 2) stringResource(R.string.goal_target_hint) else stringResource(R.string.field_detailed_notes)) }
                    )
                    if (selectedSection == 1 || selectedSection == 2) {
                        OutlinedTextField(f3, { f3 = it }, label = { Text(if (selectedSection == 1) stringResource(R.string.field_life_area) else stringResource(R.string.goal_unit_hint)) }, singleLine = true)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    when (selectedSection) {
                        1 -> viewModel.addProject(f1, f2, f3.ifBlank { "Work" })
                        2 -> viewModel.addGoal(f1, f2.toIntOrNull() ?: 10, f3.ifBlank { "milestones" })
                        else -> viewModel.addRoutine(f1, f2)
                    }
                    f1 = ""; f2 = ""; f3 = ""; showAddDialog = false
                }) { Text(stringResource(R.string.action_save_capture)) }
            },
            dismissButton = { TextButton({ showAddDialog = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }

    val sections = listOf(
        R.string.focus_tab_tasks,
        R.string.hub_projects,
        R.string.hub_goals,
        R.string.hub_routines
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.canvasBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { WateeraScreenHeader(stringResource(R.string.nav_focus), onSearchClick = onOpenSearch, onNotificationClick = onOpenNotifications) }

        // 4-Module Switcher: Tasks | Projects | Goals | Routines
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(sections.size) { idx ->
                    val active = selectedSection == idx
                    Surface(
                        onClick = { selectedSection = idx },
                        shape = CircleShape,
                        color = if (active) colors.primaryEmerald else colors.surfaceCard,
                        border = BorderStroke(1.3.dp, colors.inkOutline)
                    ) {
                        Text(
                            stringResource(sections[idx]),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) colors.onPrimaryEmerald else colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        when (selectedSection) {
            0 -> {
                // Tasks Views Filter Strip (Section 6.2)
                item {
                    val filters = listOf(
                        TaskViewFilter.INBOX to R.string.task_view_inbox,
                        TaskViewFilter.TODAY to R.string.task_view_today,
                        TaskViewFilter.UPCOMING to R.string.task_view_upcoming,
                        TaskViewFilter.OVERDUE to R.string.task_view_overdue,
                        TaskViewFilter.COMPLETED to R.string.task_view_completed,
                        TaskViewFilter.ALL to R.string.area_all
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filters) { (f, res) ->
                            FilterChip(
                                selected = state.taskFilter == f,
                                onClick = { viewModel.selectFilter(f) },
                                label = { Text(stringResource(res)) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.secondaryLilac, selectedLabelColor = colors.onSecondaryLilac)
                            )
                        }
                    }
                }

                // Inline Quick Task Capture
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = quickTaskTitle,
                            onValueChange = { quickTaskTitle = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            placeholder = { Text(stringResource(R.string.quick_add_task_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = colors.surfaceCard, unfocusedContainerColor = colors.surfaceCard)
                        )
                        Surface(
                            onClick = {
                                if (quickTaskTitle.isNotBlank()) { viewModel.quickAddTask(quickTaskTitle); quickTaskTitle = "" }
                                else onOpenQuickCapture()
                            },
                            modifier = Modifier.size(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = colors.primaryEmerald,
                            border = BorderStroke(1.4.dp, colors.inkOutline)
                        ) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Add, null, tint = colors.onPrimaryEmerald) } }
                    }
                }

                if (state.filteredTasks.isEmpty()) {
                    item {
                        WateeraOutlinedCard(cornerRadius = 16.dp, shadowOffset = 2.dp) {
                            Text(stringResource(R.string.empty_list_hint), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary, modifier = Modifier.padding(16.dp))
                        }
                    }
                } else {
                    items(state.filteredTasks, key = { it.id }) { task ->
                        WateeraOutlinedCard(cornerRadius = 16.dp, shadowOffset = 2.dp, onClick = { onTaskClick(task.id) }) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Checkbox(checked = task.isCompleted, onCheckedChange = { viewModel.toggleTask(task) }, colors = CheckboxDefaults.colors(checkedColor = colors.primaryEmerald))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(task.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null)
                                        Text("${WateeraLabelFormatter.formatLifeArea(task.lifeArea, isArabic)} · ${WateeraLabelFormatter.formatPriority(task.priority, isArabic)}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                    }
                                    WateeraPillBadge(WateeraLabelFormatter.formatStatus(task.status, isArabic), colors.surfaceMintTint, colors.primaryEmerald, modifier = Modifier.clickable { viewModel.cycleTaskStatus(task) })
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TextButton(onClick = { viewModel.duplicateTask(task) }) { Text(stringResource(R.string.action_duplicate)) }
                                    if (task.status == ItemStatus.INBOX.name) {
                                        TextButton(onClick = { viewModel.convertTaskToNote(task) }) { Text(stringResource(R.string.action_to_note)) }
                                        TextButton(onClick = { viewModel.convertTaskToProject(task) }) { Text(stringResource(R.string.action_to_project)) }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                item { WateeraPillButton("+ ${stringResource(R.string.hub_projects)}", { showAddDialog = true }, modifier = Modifier.fillMaxWidth()) }
                items(state.projects, key = { it.id }) { proj ->
                    val linked = state.tasks.filter { it.projectId == proj.id }
                    val autoPct = if (linked.isNotEmpty()) (linked.count { it.isCompleted } * 100) / linked.size else proj.manualProgressPercent
                    WateeraOutlinedCard(cornerRadius = 16.dp, shadowOffset = 2.dp, onClick = { viewModel.advanceProject(proj) }) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(proj.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                WateeraPillBadge("$autoPct%", colors.surfaceMintTint, colors.primaryEmerald)
                                IconButton(onClick = { viewModel.deleteProject(proj.id) }) { Icon(Icons.Rounded.DeleteOutline, null, tint = colors.dangerMuted) }
                            }
                            if (proj.description.isNotBlank()) Text(proj.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            Text("${WateeraLabelFormatter.formatLifeArea(proj.lifeArea, isArabic)} · ${linked.size} ${stringResource(R.string.focus_tab_tasks)}", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                            LinearProgressIndicator(progress = { autoPct / 100f }, modifier = Modifier.fillMaxWidth(), color = colors.primaryEmerald)
                        }
                    }
                }
            }

            2 -> {
                item { WateeraPillButton("+ ${stringResource(R.string.hub_goals)}", { showAddDialog = true }, modifier = Modifier.fillMaxWidth()) }
                items(state.goals, key = { it.id }) { goal ->
                    val pct = if (goal.targetValue > 0) goal.currentValue.toFloat() / goal.targetValue else 0f
                    WateeraOutlinedCard(cornerRadius = 16.dp, shadowOffset = 2.dp) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(goal.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                IconButton(onClick = { viewModel.deleteGoal(goal.id) }) { Icon(Icons.Rounded.DeleteOutline, null, tint = colors.dangerMuted) }
                            }
                            Text("${goal.currentValue} / ${goal.targetValue} ${goal.unitLabel}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            LinearProgressIndicator(progress = { pct.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth(), color = colors.primaryEmerald)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WateeraPillButton("-1", { viewModel.adjustGoal(goal, -1) }, filled = false)
                                WateeraPillButton("+1", { viewModel.adjustGoal(goal, 1) }, filled = true)
                            }
                        }
                    }
                }
            }

            else -> {
                item { WateeraPillButton("+ ${stringResource(R.string.hub_routines)}", { showAddDialog = true }, modifier = Modifier.fillMaxWidth()) }
                items(state.routines, key = { it.id }) { routine ->
                    val steps = routine.stepsJson.split("|").filter { it.isNotBlank() }
                    val doneCount = steps.indices.count { (routine.completedMask and (1 shl it)) != 0 }
                    WateeraOutlinedCard(cornerRadius = 16.dp, shadowOffset = 2.dp) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(routine.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    Text("${routine.scheduleHint} · $doneCount/${steps.size}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                                Row {
                                    IconButton(onClick = { viewModel.resetRoutine(routine) }) { Icon(Icons.Rounded.Refresh, null, tint = colors.primaryEmerald) }
                                    IconButton(onClick = { viewModel.deleteRoutine(routine.id) }) { Icon(Icons.Rounded.DeleteOutline, null, tint = colors.dangerMuted) }
                                }
                            }
                            LinearProgressIndicator(progress = { if (steps.isEmpty()) 0f else doneCount.toFloat() / steps.size }, modifier = Modifier.fillMaxWidth(), color = colors.primaryEmerald)
                            steps.forEachIndexed { i, step ->
                                val checked = (routine.completedMask and (1 shl i)) != 0
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { viewModel.toggleRoutineStep(routine, i) }) {
                                    Checkbox(checked = checked, onCheckedChange = { viewModel.toggleRoutineStep(routine, i) }, colors = CheckboxDefaults.colors(checkedColor = colors.primaryEmerald))
                                    Text(step, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, textDecoration = if (checked) TextDecoration.LineThrough else null)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
