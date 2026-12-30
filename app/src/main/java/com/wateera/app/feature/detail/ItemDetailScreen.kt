package com.wateera.app.feature.detail

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.wateera.app.data.work.WateeraReminderWorker
import com.wateera.app.domain.engine.DomainCalculators

@Composable
fun ItemDetailScreen(
    taskId: String,
    isArabic: Boolean,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onDeleted: (String) -> Unit,
    viewModel: ItemDetailViewModel = hiltViewModel()
) {
    val task by viewModel.observeTask(taskId).collectAsStateWithLifecycle(null)
    val subtasks by viewModel.observeSubtasks(taskId).collectAsStateWithLifecycle(emptyList())
    val colors = WateeraTheme.colors
    val context = LocalContext.current
    var showAddSub by remember { mutableStateOf(false) }
    var subTitle by remember { mutableStateOf("") }
    val current = task ?: return

    if (showAddSub) {
        AlertDialog(
            onDismissRequest = { showAddSub = false },
            title = { Text(stringResource(R.string.add_subtask)) },
            text = { OutlinedTextField(subTitle, { subTitle = it }, placeholder = { Text(stringResource(R.string.subtask_title_hint)) }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    if (subTitle.isNotBlank()) { viewModel.addSubtask(taskId, subTitle, "", subtasks.size % 3); subTitle = ""; showAddSub = false }
                }) { Text(stringResource(R.string.action_save_capture)) }
            },
            dismissButton = { TextButton({ showAddSub = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.canvasBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { WateeraDetailTopBar(stringResource(R.string.item_details), onBack, { showAddSub = true }, { viewModel.archiveTask(taskId); onBack() }) }

        item {
            WateeraOutlinedCard(containerColor = colors.primaryEmerald, cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        WateeraIconCircleButton(if (current.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder, "Fav", { viewModel.toggleFavorite(current) }, size = 34.dp)
                        Spacer(Modifier.width(8.dp))
                        WateeraIconCircleButton(Icons.Rounded.Share, "Share", {
                            val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, "${current.title}\n${current.notes}") }
                            context.startActivity(Intent.createChooser(i, current.title))
                        }, size = 34.dp)
                        Spacer(Modifier.width(8.dp))
                        WateeraIconCircleButton(Icons.Rounded.Edit, "Edit", { onEdit(current.id) }, size = 34.dp)
                    }
                    Text(current.title, style = MaterialTheme.typography.headlineMedium, color = colors.onPrimaryEmerald)
                    WateeraPillBadge("${current.lifeArea} · ${current.priority}", colors.onPrimaryEmerald.copy(alpha = 0.16f), colors.onPrimaryEmerald, bordered = false)
                }
            }
        }

        items(subtasks, key = { it.id }) { sub ->
            val (bg, tint, icon) = when (sub.toneIndex % 3) {
                0 -> Triple(colors.primaryEmerald, colors.onPrimaryEmerald, Icons.Rounded.Storage)
                1 -> Triple(colors.secondaryLilac, colors.onSecondaryLilac, Icons.Rounded.Speed)
                else -> Triple(colors.tertiaryLime, colors.onTertiaryLime, Icons.Rounded.Translate)
            }
            WateeraOutlinedCard(cornerRadius = 16.dp, shadowOffset = 2.dp, onClick = { viewModel.toggleSubtask(sub) }) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    WateeraColoredIconTile(icon, bg, tint)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(sub.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, textDecoration = if (sub.isCompleted) TextDecoration.LineThrough else null)
                        if (sub.subtitle.isNotBlank()) Text(sub.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    Checkbox(checked = sub.isCompleted, onCheckedChange = { viewModel.toggleSubtask(sub) })
                }
            }
        }

        item {
            val reminderMsg = stringResource(R.string.reminder_scheduled_msg)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WateeraPillButton(stringResource(R.string.add_subtask), { showAddSub = true }, filled = false, modifier = Modifier.weight(1f))
                WateeraPillButton(stringResource(R.string.schedule_reminder_btn), {
                    WateeraReminderWorker.schedule(context, current.title, current.notes, 30L)
                    Toast.makeText(context, reminderMsg, Toast.LENGTH_SHORT).show()
                }, filled = false, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WateeraPillButton(stringResource(R.string.archive_item), { viewModel.archiveTask(taskId); onBack() }, filled = false, modifier = Modifier.weight(1f))
                WateeraPillButton(stringResource(R.string.delete_item), { viewModel.softDeleteTask(taskId); onDeleted(taskId); onBack() }, filled = false, modifier = Modifier.weight(1f))
            }
        }

        item {
            Text(stringResource(R.string.item_properties), style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Spacer(Modifier.height(6.dp))
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp)) {
                    PropRow(stringResource(R.string.prop_due_date), DomainCalculators.formatEpochDay(current.dueEpochDay, isArabic))
                    HorizontalDivider(color = colors.dividerSubtle)
                    PropRow(stringResource(R.string.prop_recurrence), current.recurrenceRule)
                    HorizontalDivider(color = colors.dividerSubtle)
                    PropRow(stringResource(R.string.prop_status), current.status)
                    HorizontalDivider(color = colors.dividerSubtle)
                    PropRow(stringResource(R.string.prop_location), current.locationLabel.ifBlank { "—" })
                }
            }
        }
    }
}

@Composable
private fun PropRow(label: String, value: String) {
    val colors = WateeraTheme.colors
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
    }
}
