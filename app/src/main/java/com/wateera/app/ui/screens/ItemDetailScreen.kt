package com.wateera.app.ui.screens

import android.content.Intent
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
import com.wateera.app.R
import com.wateera.app.core.database.SubtaskEntity
import com.wateera.app.core.database.TaskEntity
import com.wateera.app.core.designsystem.*
import com.wateera.app.core.util.DomainCalculators

@Composable
fun ItemDetailScreen(
    task: TaskEntity?,
    subtasks: List<SubtaskEntity>,
    isArabic: Boolean,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onToggleFavorite: (TaskEntity) -> Unit,
    onToggleSubtask: (SubtaskEntity) -> Unit,
    onAddSubtask: (String, String) -> Unit,
    onDeleteTask: (String) -> Unit
) {
    val colors = WateeraTheme.colors
    val context = LocalContext.current
    var showAddSubtaskDialog by remember { mutableStateOf(false) }
    var newSubtaskTitle by remember { mutableStateOf("") }

    if (task == null) return

    if (showAddSubtaskDialog) {
        AlertDialog(
            onDismissRequest = { showAddSubtaskDialog = false },
            title = { Text(stringResource(R.string.add_subtask)) },
            text = {
                OutlinedTextField(
                    value = newSubtaskTitle,
                    onValueChange = { newSubtaskTitle = it },
                    placeholder = { Text(stringResource(R.string.subtask_title_hint)) },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newSubtaskTitle.isNotBlank()) {
                        onAddSubtask(newSubtaskTitle, "")
                        newSubtaskTitle = ""
                        showAddSubtaskDialog = false
                    }
                }) { Text(stringResource(R.string.action_save_capture)) }
            },
            dismissButton = {
                TextButton(onClick = { showAddSubtaskDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            WateeraDetailTopBar(
                title = stringResource(R.string.item_details),
                onBack = onBack,
                onSearchClick = { showAddSubtaskDialog = true },
                onNotificationClick = {
                    onDeleteTask(task.id)
                    onBack()
                }
            )
        }

        // Deep Emerald Hero Banner Card
        item {
            WateeraOutlinedCard(containerColor = colors.primaryEmerald, cornerRadius = 20.dp) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WateeraIconCircleButton(
                            icon = if (task.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = "Favorite",
                            onClick = { onToggleFavorite(task) },
                            size = 34.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        WateeraIconCircleButton(
                            icon = Icons.Rounded.Share,
                            contentDescription = "Share",
                            onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "${task.title}\n${task.notes}")
                                }
                                context.startActivity(Intent.createChooser(intent, task.title))
                            },
                            size = 34.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        WateeraIconCircleButton(
                            icon = Icons.Rounded.Edit,
                            contentDescription = "Edit",
                            onClick = { onEdit(task.id) },
                            size = 34.dp
                        )
                    }
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.onPrimaryEmerald
                    )
                    WateeraPillBadge(
                        text = "${task.lifeArea} · ${task.priority}",
                        containerColor = colors.onPrimaryEmerald.copy(alpha = 0.16f),
                        contentColor = colors.onPrimaryEmerald,
                        bordered = false
                    )
                }
            }
        }

        items(subtasks, key = { it.id }) { sub ->
            val (bg, tint, icon) = when (sub.toneIndex % 3) {
                0 -> Triple(colors.primaryEmerald, colors.onPrimaryEmerald, Icons.Rounded.Storage)
                1 -> Triple(colors.secondaryLilac, colors.onSecondaryLilac, Icons.Rounded.Speed)
                else -> Triple(colors.tertiaryLime, colors.onTertiaryLime, Icons.Rounded.Translate)
            }
            WateeraOutlinedCard(
                cornerRadius = 16.dp,
                shadowOffset = 2.dp,
                onClick = { onToggleSubtask(sub) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    WateeraColoredIconTile(icon = icon, containerColor = bg, iconTint = tint)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = sub.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            textDecoration = if (sub.isCompleted) TextDecoration.LineThrough else null
                        )
                        if (sub.subtitle.isNotBlank()) {
                            Text(sub.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                    }
                    Checkbox(
                        checked = sub.isCompleted,
                        onCheckedChange = { onToggleSubtask(sub) },
                        colors = CheckboxDefaults.colors(checkedColor = colors.primaryEmerald)
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                WateeraPillButton(
                    text = stringResource(R.string.add_subtask),
                    onClick = { showAddSubtaskDialog = true },
                    filled = false,
                    modifier = Modifier.weight(1f)
                )
                WateeraPillButton(
                    text = stringResource(R.string.delete_item),
                    onClick = {
                        onDeleteTask(task.id)
                        onBack()
                    },
                    filled = false,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Text(
                text = stringResource(R.string.item_properties),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp)) {
                    PropertyRow(
                        stringResource(R.string.prop_due_date),
                        DomainCalculators.formatEpochDay(task.dueEpochDay, isArabic)
                    )
                    HorizontalDivider(color = colors.dividerSubtle)
                    PropertyRow(stringResource(R.string.prop_recurrence), task.recurrenceLabel.ifBlank { "—" })
                    HorizontalDivider(color = colors.dividerSubtle)
                    PropertyRow(stringResource(R.string.prop_reminder), task.reminderLabel.ifBlank { "—" })
                    HorizontalDivider(color = colors.dividerSubtle)
                    PropertyRow(stringResource(R.string.prop_status), task.status)
                    HorizontalDivider(color = colors.dividerSubtle)
                    PropertyRow(stringResource(R.string.prop_location), task.locationLabel.ifBlank { "—" })
                }
            }
        }
    }
}

@Composable
private fun PropertyRow(label: String, value: String) {
    val colors = WateeraTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        Text(text = value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
    }
}
