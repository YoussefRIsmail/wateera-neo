package com.wateera.app.feature.detail

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wateera.app.R
import com.wateera.app.core.designsystem.*
import com.wateera.app.domain.engine.DomainCalculators
import java.time.LocalDate

@Composable
fun ItemDetailScreen(
    taskId: String,
    isArabic: Boolean,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onDeleted: (String) -> Unit,
    onStartFocus: () -> Unit = {},
    onOpenLifeHub: (Int) -> Unit = {},
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    viewModel: ItemDetailViewModel = hiltViewModel()
) {
    val task by viewModel.observeTask(taskId).collectAsStateWithLifecycle(initialValue = null)
    val subtasks by viewModel.observeSubtasks(taskId).collectAsStateWithLifecycle(initialValue = emptyList())
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val colors = WateeraTheme.colors
    val context = LocalContext.current
    val shareNoAppMsg = stringResource(R.string.share_no_app)
    var showAddSubtask by remember { mutableStateOf(false) }
    var subTitle by remember { mutableStateOf("") }
    var subDesc by remember { mutableStateOf("") }
    var reminderSet by remember { mutableStateOf(false) }
    var duplicated by remember { mutableStateOf(false) }

    if (showAddSubtask && task != null) {
        AlertDialog(
            onDismissRequest = { showAddSubtask = false },
            title = { Text(stringResource(R.string.add_subtask)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(subTitle, { subTitle = it }, label = { Text(stringResource(R.string.field_item_title)) }, singleLine = true)
                    OutlinedTextField(subDesc, { subDesc = it }, label = { Text(stringResource(R.string.field_detailed_notes)) }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.addSubtask(taskId, subTitle, subDesc, subtasks.size % 3)
                    subTitle = ""; subDesc = ""; showAddSubtask = false
                }) { Text(stringResource(R.string.action_save_capture)) }
            },
            dismissButton = { TextButton({ showAddSubtask = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { WateeraDetailTopBar(stringResource(R.string.item_details_title), onBack, onOpenSearch, onOpenNotifications) }

        val current = task
        if (current != null) {
            val linkedProject = projects.firstOrNull { it.id == current.projectId }
            item {
                WateeraOutlinedCard(containerColor = colors.primaryEmerald, cornerRadius = 22.dp) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WateeraIconCircleButton(
                                    if (current.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    stringResource(R.string.action_favorite),
                                    { viewModel.toggleFavorite(current) },
                                    containerColor = colors.surfaceCard,
                                    iconTint = colors.primaryEmerald,
                                    size = 34.dp
                                )
                                WateeraIconCircleButton(
                                    Icons.Rounded.Share,
                                    stringResource(R.string.action_share),
                                    {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, "${current.title}\n${current.notes}")
                                        }
                                        runCatching { context.startActivity(Intent.createChooser(share, current.title)) }
                                            .onFailure { android.widget.Toast.makeText(context, shareNoAppMsg, android.widget.Toast.LENGTH_SHORT).show() }
                                    },
                                    containerColor = colors.surfaceCard,
                                    iconTint = colors.primaryEmerald,
                                    size = 34.dp
                                )
                                WateeraIconCircleButton(
                                    Icons.Rounded.Edit,
                                    stringResource(R.string.edit_item_title),
                                    { onEdit(current.id) },
                                    containerColor = colors.surfaceCard,
                                    iconTint = colors.primaryEmerald,
                                    size = 34.dp
                                )
                            }
                        }
                        Text(current.title, style = MaterialTheme.typography.headlineSmall, color = colors.onPrimaryEmerald)
                        if (current.notes.isNotBlank()) {
                            Text(current.notes, style = MaterialTheme.typography.bodySmall, color = colors.onPrimaryEmerald.copy(alpha = 0.9f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            WateeraPillBadge("${WateeraLabelFormatter.formatLifeArea(current.lifeArea, isArabic)} · ${WateeraLabelFormatter.formatPriority(current.priority, isArabic)}", colors.onPrimaryEmerald.copy(alpha = 0.18f), colors.onPrimaryEmerald, bordered = false)
                            if (linkedProject != null) {
                                WateeraPillBadge(linkedProject.name, colors.brandGold, colors.onBrandGold, bordered = false)
                            }
                        }
                    }
                }
            }

            // Direct Focus Link Button
            if (!current.isCompleted) {
                item {
                    WateeraPillButton(
                        text = stringResource(R.string.focus_start_for_task),
                        onClick = { viewModel.startFocusForTask(current); onStartFocus() },
                        modifier = Modifier.fillMaxWidth(),
                        filled = true
                    )
                }
            }

            item { WateeraSectionHeader(stringResource(R.string.subtasks_title), subtasks.size, stringResource(R.string.add_subtask), { showAddSubtask = true }) }

            itemsIndexed(subtasks, key = { _, s -> s.id }) { idx, sub ->
                val (bg, fg, icon) = when ((sub.toneIndex + idx) % 3) {
                    0 -> Triple(colors.primaryEmerald, colors.onPrimaryEmerald, Icons.Rounded.Checklist)
                    1 -> Triple(colors.secondaryLilac, colors.onSecondaryLilac, Icons.Rounded.Schedule)
                    else -> Triple(colors.tertiaryLime, colors.onTertiaryLime, Icons.Rounded.TaskAlt)
                }
                WateeraOutlinedCard(cornerRadius = 16.dp, shadowOffset = 2.dp, onClick = { viewModel.toggleSubtask(sub) }) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        WateeraColoredIconTile(icon, bg, fg, 38.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sub.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, textDecoration = if (sub.isCompleted) TextDecoration.LineThrough else null)
                            if (sub.subtitle.isNotBlank()) Text(sub.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        Checkbox(checked = sub.isCompleted, onCheckedChange = { viewModel.toggleSubtask(sub) }, colors = CheckboxDefaults.colors(checkedColor = colors.primaryEmerald))
                        IconButton(onClick = { viewModel.deleteSubtask(sub.id) }) { Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.action_delete), tint = colors.dangerMuted) }
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WateeraPillButton(
                        text = if (reminderSet) stringResource(R.string.reminder_scheduled) else stringResource(R.string.schedule_reminder_30m),
                        onClick = { viewModel.scheduleReminderIn30m(context, current); reminderSet = true },
                        modifier = Modifier.weight(1f),
                        filled = false
                    )
                    WateeraPillButton(
                        text = if (duplicated) stringResource(R.string.action_duplicated) else stringResource(R.string.action_duplicate),
                        onClick = { viewModel.duplicate(current); duplicated = true },
                        modifier = Modifier.weight(1f),
                        filled = false
                    )
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WateeraPillButton(stringResource(R.string.action_archive), { viewModel.archive(current.id); onBack() }, modifier = Modifier.weight(1f), filled = false)
                    WateeraPillButton(stringResource(R.string.action_move_to_trash), { viewModel.softDelete(current); onDeleted(current.id); onBack() }, modifier = Modifier.weight(1f), filled = false)
                }
            }

            item {
                Text(stringResource(R.string.task_properties), style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(Modifier.height(8.dp))
                val formattedDue = current.dueEpochDay?.let { DomainCalculators.formatDualDate(LocalDate.ofEpochDay(it), isArabic, true) } ?: "—"
                WateeraOutlinedCard(cornerRadius = 18.dp) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        PropertyRow(stringResource(R.string.prop_due_date), formattedDue)
                        if (current.dueTimeLabel.isNotBlank()) {
                            HorizontalDivider(color = colors.dividerSubtle)
                            PropertyRow(stringResource(R.string.field_due_time), current.dueTimeLabel)
                        }
                        if (linkedProject != null) {
                            HorizontalDivider(color = colors.dividerSubtle)
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(R.string.prop_project), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                TextButton(onClick = { onOpenLifeHub(0) }) { Text(linkedProject.name, fontWeight = FontWeight.Bold) }
                            }
                        }
                        HorizontalDivider(color = colors.dividerSubtle)
                        PropertyRow(stringResource(R.string.prop_recurrence), WateeraLabelFormatter.formatRecurrence(current.recurrenceRule, isArabic))
                        HorizontalDivider(color = colors.dividerSubtle)
                        PropertyRow(stringResource(R.string.prop_reminder), current.reminderLabel.ifBlank { "—" })
                        HorizontalDivider(color = colors.dividerSubtle)
                        PropertyRow(stringResource(R.string.prop_status), WateeraLabelFormatter.formatStatus(current.status, isArabic))
                        HorizontalDivider(color = colors.dividerSubtle)
                        PropertyRow(stringResource(R.string.field_life_area), WateeraLabelFormatter.formatLifeArea(current.lifeArea, isArabic))
                        HorizontalDivider(color = colors.dividerSubtle)
                        PropertyRow(stringResource(R.string.prop_location), current.locationLabel.ifBlank { "—" })
                    }
                }
            }
        }
    }
}

@Composable
private fun PropertyRow(label: String, value: String) {
    val colors = WateeraTheme.colors
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
    }
}
