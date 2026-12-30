package com.wateera.app.feature.notebook

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wateera.app.R
import com.wateera.app.core.designsystem.*
import com.wateera.app.data.local.NoteEntity

@Composable
fun NotebookScreen(
    isArabic: Boolean = false,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    viewModel: NotebookViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = WateeraTheme.colors
    val context = LocalContext.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var f1 by remember { mutableStateOf("") }
    var f2 by remember { mutableStateOf("") }
    var f3 by remember { mutableStateOf("Learning") }

    if (editingNote != null) {
        val current = editingNote!!
        var nTitle by remember(current.id) { mutableStateOf(current.title) }
        var nBody by remember(current.id) { mutableStateOf(current.content) }
        AlertDialog(
            onDismissRequest = { editingNote = null },
            title = { Text("${stringResource(R.string.edit_item_title)} (rev ${current.revisionCount})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(nTitle, { nTitle = it }, label = { Text(stringResource(R.string.field_item_title)) }, singleLine = true)
                    OutlinedTextField(nBody, { nBody = it }, label = { Text(stringResource(R.string.field_detailed_notes)) }, minLines = 4)
                }
            },
            confirmButton = { TextButton({ viewModel.updateNote(current, nTitle, nBody); editingNote = null }) { Text(stringResource(R.string.action_save_changes)) } },
            dismissButton = { TextButton({ editingNote = null }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(if (selectedTab == 0) stringResource(R.string.hub_notes) else stringResource(R.string.hub_resources)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(f1, { f1 = it }, label = { Text(stringResource(R.string.field_item_title)) }, singleLine = true)
                    OutlinedTextField(f2, { f2 = it }, label = { Text(if (selectedTab == 0) stringResource(R.string.note_backlink_hint) else stringResource(R.string.resource_url_hint)) }, minLines = if (selectedTab == 0) 3 else 1)
                    OutlinedTextField(f3, { f3 = it }, label = { Text(if (selectedTab == 0) stringResource(R.string.field_life_area) else stringResource(R.string.field_module_type)) }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (selectedTab == 0) viewModel.addNote(f1, f2, f3.ifBlank { "Learning" })
                    else viewModel.addResource(f1, f2, f3.ifBlank { "ARTICLE" })
                    f1 = ""; f2 = ""; showAddDialog = false
                }) { Text(stringResource(R.string.action_save_capture)) }
            },
            dismissButton = { TextButton({ showAddDialog = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.canvasBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { WateeraScreenHeader(stringResource(R.string.nav_notebook), onSearchClick = onOpenSearch, onNotificationClick = onOpenNotifications) }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(R.string.hub_notes, R.string.hub_resources).forEachIndexed { idx, resId ->
                    val active = selectedTab == idx
                    Surface(
                        onClick = { selectedTab = idx; f3 = if (idx == 0) "Learning" else "ARTICLE" },
                        shape = CircleShape,
                        color = if (active) colors.primaryEmerald else colors.surfaceCard,
                        border = BorderStroke(1.3.dp, colors.inkOutline)
                    ) {
                        Text(
                            stringResource(resId),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) colors.onPrimaryEmerald else colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        if (selectedTab == 0) {
            item { WateeraPillButton("+ ${stringResource(R.string.hub_notes)}", { showAddDialog = true }, modifier = Modifier.fillMaxWidth()) }
            items(state.notes, key = { it.id }) { note ->
                WateeraOutlinedCard(cornerRadius = 16.dp, shadowOffset = 2.dp, onClick = { editingNote = note }) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(note.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                            Row {
                                IconButton(onClick = { viewModel.togglePinNote(note) }) {
                                    Icon(Icons.Rounded.PushPin, null, tint = if (note.isPinned) colors.primaryEmerald else colors.textSecondary)
                                }
                                IconButton(onClick = { viewModel.deleteNote(note.id) }) { Icon(Icons.Rounded.DeleteOutline, null, tint = colors.dangerMuted) }
                            }
                        }
                        Text(note.content, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            WateeraPillBadge("${WateeraLabelFormatter.formatLifeArea(note.lifeArea, isArabic)} · ${stringResource(R.string.revisions_badge, note.revisionCount)}", colors.surfaceMintTint, colors.primaryEmerald)
                            if (note.backlinksCsv.isNotBlank()) {
                                WateeraPillBadge("[[${note.backlinksCsv}]]", colors.secondaryLilac, colors.onSecondaryLilac)
                            }
                        }
                    }
                }
            }
        } else {
            item {
                val statuses = listOf("ALL", "TO_READ", "IN_PROGRESS", "COMPLETED", "REFERENCE")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(statuses) { st ->
                        FilterChip(
                            selected = state.resourceStatusFilter == st,
                            onClick = { viewModel.selectResourceFilter(st) },
                            label = { Text(WateeraLabelFormatter.formatResourceStatus(st, isArabic)) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.secondaryLilac, selectedLabelColor = colors.onSecondaryLilac)
                        )
                    }
                }
            }
            item { WateeraPillButton("+ ${stringResource(R.string.hub_resources)}", { showAddDialog = true }, modifier = Modifier.fillMaxWidth()) }
            items(state.resources, key = { it.id }) { res ->
                WateeraOutlinedCard(cornerRadius = 16.dp, shadowOffset = 2.dp, onClick = { viewModel.cycleResourceStatus(res) }) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(res.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text("${res.type} · ${WateeraLabelFormatter.formatResourceStatus(res.status, isArabic)}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        Row {
                            if (res.url.startsWith("http")) {
                                IconButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(res.url))) } }) {
                                    Icon(Icons.Rounded.OpenInNew, null, tint = colors.primaryEmerald)
                                }
                            }
                            IconButton(onClick = { viewModel.deleteResource(res.id) }) { Icon(Icons.Rounded.DeleteOutline, null, tint = colors.dangerMuted) }
                        }
                    }
                }
            }
        }
    }
}
