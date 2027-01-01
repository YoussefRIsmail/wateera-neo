package com.wateera.app.feature.trash

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wateera.app.R
import com.wateera.app.core.designsystem.*
import com.wateera.app.feature.settings.SettingsViewModel

@Composable
fun TrashArchiveScreen(
    isArabic: Boolean = false,
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val colors = WateeraTheme.colors
    var tab by remember { mutableIntStateOf(0) } // 0=Archive, 1=Universal Trash
    var showEmptyConfirm by remember { mutableStateOf(false) }

    if (showEmptyConfirm) {
        AlertDialog(
            onDismissRequest = { showEmptyConfirm = false },
            title = { Text(stringResource(R.string.trash_empty_confirm_title)) },
            text = { Text(stringResource(R.string.trash_empty_confirm_desc)) },
            confirmButton = {
                TextButton(onClick = { viewModel.emptyAllTrash(); showEmptyConfirm = false }) {
                    Text(stringResource(R.string.trash_empty_all), color = colors.dangerMuted)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyConfirm = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { WateeraDetailTopBar(stringResource(R.string.trash_title), onBack, showActions = false) }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "${stringResource(R.string.tab_archive)} (${stats.archivedTasks.size})",
                        "${stringResource(R.string.tab_trash)} (${stats.allDeletedItems.size})"
                    ).forEachIndexed { idx, label ->
                        Surface(onClick = { tab = idx }, shape = CircleShape, color = if (tab == idx) colors.primaryEmerald else colors.surfaceCard, border = BorderStroke(1.3.dp, colors.inkOutline)) {
                            Text(label, style = MaterialTheme.typography.labelMedium, color = if (tab == idx) colors.onPrimaryEmerald else colors.textPrimary, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                        }
                    }
                }
                if (tab == 1 && stats.allDeletedItems.isNotEmpty()) {
                    TextButton(onClick = { showEmptyConfirm = true }) {
                        Text(stringResource(R.string.trash_empty_all), color = colors.dangerMuted)
                    }
                }
            }
        }
        if (tab == 0) {
            if (stats.archivedTasks.isEmpty()) {
                item { WateeraOutlinedCard { Text(stringResource(R.string.trash_empty), Modifier.padding(16.dp), color = colors.textSecondary) } }
            } else {
                items(stats.archivedTasks, key = { "arch_${it.id}" }) { task ->
                    WateeraOutlinedCard(cornerRadius = 16.dp) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(task.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WateeraPillButton(stringResource(R.string.action_restore), { viewModel.restoreTask(task.id) }, filled = true, modifier = Modifier.weight(1f))
                                WateeraPillButton(stringResource(R.string.action_purge), { viewModel.purgeTask(task.id) }, filled = false, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        } else {
            if (stats.allDeletedItems.isEmpty()) {
                item { WateeraOutlinedCard { Text(stringResource(R.string.trash_empty), Modifier.padding(16.dp), color = colors.textSecondary) } }
            } else {
                items(stats.allDeletedItems, key = { "${it.entityType}_${it.id}" }) { item ->
                    WateeraOutlinedCard(cornerRadius = 16.dp) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                WateeraPillBadge(WateeraLabelFormatter.formatSearchType(item.entityType, isArabic), colors.secondaryLilac, colors.onSecondaryLilac)
                            }
                            if (item.subtitle.isNotBlank()) {
                                Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WateeraPillButton(stringResource(R.string.action_restore), { viewModel.restoreDeletedItem(item.entityType, item.id) }, filled = true, modifier = Modifier.weight(1f))
                                WateeraPillButton(stringResource(R.string.action_purge), { viewModel.purgeDeletedItem(item.entityType, item.id) }, filled = false, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}
