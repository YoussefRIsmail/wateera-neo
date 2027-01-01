package com.wateera.app.feature.notebook

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wateera.app.R
import com.wateera.app.core.designsystem.*
import com.wateera.app.core.export.ExportFormat
import com.wateera.app.core.export.WateeraExportEngine
import com.wateera.app.data.local.NoteEntity
import kotlinx.coroutines.launch

@Composable
fun NotebookScreen(
    isArabic: Boolean = false,
    initialTab: Int = 0,
    initialNoteId: String = "",
    onBack: () -> Unit = {},
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    viewModel: NotebookViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = WateeraTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var selectedPaper by remember { mutableStateOf(WateeraPaperStyle.RULED) }
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var consumedInitialNote by remember(initialNoteId) { mutableStateOf(false) }
    var exportingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var exportBusy by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var f1 by remember { mutableStateOf("") }
    var f2 by remember { mutableStateOf("") }
    var f3 by remember { mutableStateOf("Learning") }

    LaunchedEffect(initialNoteId, state.notes) {
        if (!consumedInitialNote && initialNoteId.isNotBlank() && state.notes.isNotEmpty()) {
            state.notes.firstOrNull { it.id == initialNoteId }?.let {
                editingNote = it
                consumedInitialNote = true
            }
        }
    }

    val exportFailMsg = stringResource(R.string.export_failed_toast)
    val shareTitle = stringResource(R.string.export_studio_title)

    exportingNote?.let { note ->
        AlertDialog(
            onDismissRequest = { exportingNote = null },
            title = { Text(stringResource(R.string.export_note_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(note.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    listOf(ExportFormat.PDF, ExportFormat.MARKDOWN, ExportFormat.HTML, ExportFormat.TXT).forEach { fmt ->
                        WateeraPillButton(
                            text = if (isArabic) fmt.labelAr else fmt.labelEn,
                            onClick = {
                                exportingNote = null
                                exportBusy = true
                                scope.launch {
                                    val res = WateeraExportEngine.exportToFile(context, note.title, note.title, note.content, fmt)
                                    exportBusy = false
                                    res.onSuccess { file ->
                                        WateeraExportEngine.shareExportedFile(context, file, fmt, shareTitle)
                                    }.onFailure {
                                        Toast.makeText(context, exportFailMsg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            filled = fmt == ExportFormat.PDF
                        )
                    }
                }
            },
            confirmButton = { TextButton({ exportingNote = null }) { Text(stringResource(R.string.action_close)) } }
        )
    }

    editingNote?.let { current ->
        var nTitle by remember(current.id) { mutableStateOf(current.title) }
        var nBody by remember(current.id) { mutableStateOf(current.content) }
        val incomingMentions = remember(state.notes, current.id, current.title) {
            state.notes.filter { other ->
                other.id != current.id && other.backlinksCsv
                    .split(",")
                    .any { link -> link.trim().equals(current.title, ignoreCase = true) }
            }
        }
        val outgoingLinks = remember(current.backlinksCsv) {
            current.backlinksCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.distinct()
        }
        AlertDialog(
            onDismissRequest = { editingNote = null },
            title = { Text("${stringResource(R.string.edit_item_title)} (${stringResource(R.string.revisions_badge, current.revisionCount)})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(WateeraPaperStyle.entries) { p ->
                            FilterChip(
                                selected = selectedPaper == p,
                                onClick = { selectedPaper = p },
                                label = { Text(if (isArabic) p.nameAr else p.nameEn, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.primaryEmerald, selectedLabelColor = colors.onPrimaryEmerald)
                            )
                        }
                    }
                    OutlinedTextField(nTitle, { nTitle = it }, label = { Text(stringResource(R.string.field_item_title)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    WateeraPaperSurface(paperStyle = selectedPaper, modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = nBody,
                            onValueChange = { nBody = it },
                            minLines = 5,
                            modifier = Modifier.fillMaxWidth().padding(4.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent
                            )
                        )
                    }
                    if (outgoingLinks.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(outgoingLinks) { target ->
                                WateeraPillBadge(
                                    text = "[[$target]]",
                                    containerColor = colors.secondaryLilac,
                                    contentColor = colors.onSecondaryLilac,
                                    modifier = Modifier.clickable {
                                        viewModel.openOrCreateLinkedNote(target) { linked -> editingNote = linked }
                                    }
                                )
                            }
                        }
                    }
                    if (incomingMentions.isNotEmpty()) {
                        Text(stringResource(R.string.backlinks_incoming_title), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(incomingMentions, key = { it.id }) { src ->
                                WateeraPillBadge(
                                    text = src.title,
                                    containerColor = colors.surfaceMintTint,
                                    contentColor = colors.primaryEmerald,
                                    modifier = Modifier.clickable { editingNote = src }
                                )
                            }
                        }
                    }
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
                    OutlinedTextField(f1, { f1 = it }, label = { Text(stringResource(R.string.field_item_title)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (selectedTab == 0) {
                        WateeraPaperSurface(paperStyle = selectedPaper, modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = f2,
                                onValueChange = { f2 = it },
                                placeholder = { Text(stringResource(R.string.note_backlink_hint)) },
                                minLines = 5,
                                modifier = Modifier.fillMaxWidth().padding(4.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent
                                )
                            )
                        }
                    } else {
                        OutlinedTextField(f2, { f2 = it }, label = { Text(stringResource(R.string.resource_url_hint)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    OutlinedTextField(f3, { f3 = it }, label = { Text(if (selectedTab == 0) stringResource(R.string.field_life_area) else stringResource(R.string.field_module_type)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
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

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { WateeraDetailTopBar(stringResource(R.string.nav_notebook), onBack, onOpenSearch, onOpenNotifications) }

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
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(R.string.paper_style_title), style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(WateeraPaperStyle.entries) { paper ->
                                FilterChip(
                                    selected = selectedPaper == paper,
                                    onClick = { selectedPaper = paper },
                                    label = { Text(if (isArabic) paper.nameAr else paper.nameEn) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.secondaryLilac, selectedLabelColor = colors.onSecondaryLilac)
                                )
                            }
                        }
                    }
                }

                item { WateeraPillButton("+ ${stringResource(R.string.hub_notes)}", { showAddDialog = true }, modifier = Modifier.fillMaxWidth()) }

                items(state.notes, key = { it.id }) { note ->
                    val outgoingLinks = remember(note.backlinksCsv) {
                        note.backlinksCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.distinct()
                    }
                    WateeraPaperSurface(paperStyle = selectedPaper, modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            onClick = { editingNote = note },
                            color = Color.Transparent,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(note.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                    Row {
                                        IconButton(onClick = { exportingNote = note }) {
                                            Icon(Icons.Rounded.Share, stringResource(R.string.export_note_title), tint = colors.primaryEmerald)
                                        }
                                        IconButton(onClick = { viewModel.togglePinNote(note) }) {
                                            Icon(Icons.Rounded.PushPin, null, tint = if (note.isPinned) colors.primaryEmerald else colors.textSecondary)
                                        }
                                        IconButton(onClick = { viewModel.deleteNote(note) }) { Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.action_delete), tint = colors.dangerMuted) }
                                    }
                                }
                                Text(note.content, style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 26.sp), color = colors.textSecondary)
                                @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    WateeraPillBadge("${WateeraLabelFormatter.formatLifeArea(note.lifeArea, isArabic)} · ${stringResource(R.string.revisions_badge, note.revisionCount)}", colors.surfaceMintTint, colors.primaryEmerald)
                                    outgoingLinks.forEach { target ->
                                        WateeraPillBadge(
                                            text = "↗ $target",
                                            containerColor = colors.secondaryLilac,
                                            contentColor = colors.onSecondaryLilac,
                                            modifier = Modifier.clickable {
                                                viewModel.openOrCreateLinkedNote(target) { linked -> editingNote = linked }
                                            }
                                        )
                                    }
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
                                Text("${WateeraLabelFormatter.formatResourceType(res.type, isArabic)} · ${WateeraLabelFormatter.formatResourceStatus(res.status, isArabic)}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                            Row {
                                if (res.url.startsWith("http")) {
                                    IconButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(res.url))) } }) {
                                        Icon(Icons.Rounded.OpenInNew, null, tint = colors.primaryEmerald)
                                    }
                                }
                                IconButton(onClick = { viewModel.deleteResource(res) }) { Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.action_delete), tint = colors.dangerMuted) }
                            }
                        }
                    }
                }
            }
        }

        WateeraProcessingOverlay(visible = exportBusy, message = stringResource(R.string.processing_export))
    }
}
