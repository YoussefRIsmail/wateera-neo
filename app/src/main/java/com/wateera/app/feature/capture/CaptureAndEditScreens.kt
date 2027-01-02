package com.wateera.app.feature.capture

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wateera.app.R
import com.wateera.app.core.designsystem.*
import com.wateera.app.core.notifications.WateeraAlarmScheduler
import com.wateera.app.data.local.ItemModuleType
import com.wateera.app.data.local.PriorityLevel
import com.wateera.app.domain.engine.DomainCalculators
import com.wateera.app.feature.detail.ItemDetailViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickCaptureScreen(
    prefillText: String = "",
    isArabic: Boolean = false,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    viewModel: ItemDetailViewModel = hiltViewModel()
) {
    val colors = WateeraTheme.colors
    val isUrl = prefillText.startsWith("http://") || prefillText.startsWith("https://")
    var title by remember(prefillText) { mutableStateOf(if (isUrl) "Saved Link" else prefillText.take(60)) }
    var moduleType by remember(prefillText) { mutableStateOf(if (isUrl) ItemModuleType.RESOURCE.name else ItemModuleType.TASK.name) }
    var lifeArea by remember { mutableStateOf("Work") }
    var priority by remember { mutableStateOf(PriorityLevel.HIGH.name) }
    var recurrence by remember { mutableStateOf("NONE") }
    var notes by remember(prefillText) { mutableStateOf(prefillText) }
    var dueEpochDay by remember { mutableStateOf<Long?>(LocalDate.now().toEpochDay()) }
    var dueTimeLabel by remember { mutableStateOf("") }
    var reminderLabel by remember { mutableStateOf("AT_TIME") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        val initMillis = (dueEpochDay ?: LocalDate.now().toEpochDay()).let {
            LocalDate.ofEpochDay(it).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val state = rememberDatePickerState(initialSelectedDateMillis = initMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        dueEpochDay = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                    }
                    showDatePicker = false
                }) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        ) { DatePicker(state = state) }
    }

    if (showTimePicker) {
        val existingTime = remember(dueTimeLabel) { WateeraAlarmScheduler.parseLocalTime(dueTimeLabel) }
        val tState = rememberTimePickerState(
            initialHour = existingTime?.hour ?: 10,
            initialMinute = existingTime?.minute ?: 0,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(stringResource(R.string.action_pick_time)) },
            text = { TimePicker(state = tState) },
            confirmButton = {
                TextButton(onClick = {
                    dueTimeLabel = String.format("%02d:%02d", tState.hour, tState.minute)
                    showTimePicker = false
                }) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { dueTimeLabel = ""; showTimePicker = false }) { Text(stringResource(R.string.action_clear_time)) }
                    TextButton(onClick = { showTimePicker = false }) { Text(stringResource(R.string.action_cancel)) }
                }
            }
        )
    }

    val context = LocalContext.current
    var batchMode by remember { mutableStateOf(false) }
    var batchText by remember { mutableStateOf("") }
    val batchLines = remember(batchText) {
        DomainCalculators.parseBatchCaptureLines(batchText)
    }
    var quickDurationMin by remember { mutableIntStateOf(30) }
    val batchSavedFmt = stringResource(R.string.capture_saved_batch)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        WateeraDetailTopBar(stringResource(R.string.quick_capture), onBack, onOpenSearch, onOpenNotifications)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !batchMode,
                onClick = { batchMode = false },
                label = { Text(stringResource(R.string.capture_single_mode)) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.primaryEmerald, selectedLabelColor = colors.onPrimaryEmerald)
            )
            FilterChip(
                selected = batchMode,
                onClick = { batchMode = true },
                label = { Text(stringResource(R.string.capture_batch_mode)) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.primaryEmerald, selectedLabelColor = colors.onPrimaryEmerald)
            )
        }
        // Zero-Keyboard Prayer-Anchored Time Presets
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(
                listOf(
                    R.string.capture_anchor_fajr to "06:00",
                    R.string.capture_anchor_dhuhr to "13:00",
                    R.string.capture_anchor_asr to "16:30",
                    R.string.capture_anchor_evening to "19:30"
                )
            ) { (labelRes, timeStr) ->
                FilterChip(
                    selected = dueTimeLabel == timeStr,
                    onClick = { dueTimeLabel = if (dueTimeLabel == timeStr) "" else timeStr },
                    label = { Text(stringResource(labelRes)) }
                )
            }
        }
        // Zero-Keyboard Duration Chips + (-5 / +5) Steppers
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            item {
                Text(
                    stringResource(R.string.capture_duration_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(end = 4.dp)
                )
            }
            item {
                FilterChip(
                    selected = false,
                    onClick = { quickDurationMin = (quickDurationMin - 5).coerceAtLeast(5) },
                    label = { Text("−5") }
                )
            }
            items(listOf(15, 30, 45, 60)) { mins ->
                FilterChip(
                    selected = quickDurationMin == mins,
                    onClick = { quickDurationMin = mins },
                    label = { Text(if (isArabic) "$mins د" else "${mins}m") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.primaryEmerald, selectedLabelColor = colors.onPrimaryEmerald)
                )
            }
            item {
                FilterChip(
                    selected = false,
                    onClick = { quickDurationMin = (quickDurationMin + 5).coerceAtMost(180) },
                    label = { Text("+5") }
                )
            }
        }
        if (batchMode) {
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = batchText,
                        onValueChange = { batchText = it },
                        placeholder = { Text(stringResource(R.string.capture_batch_hint)) },
                        minLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (batchLines.isNotEmpty()) {
                        Text(
                            stringResource(R.string.capture_preview_title, batchLines.size),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.primaryEmerald
                        )
                        batchLines.forEachIndexed { idx, line ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.surfaceMintTint,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${idx + 1}. $line", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                    IconButton(
                                        onClick = {
                                            val updated = batchLines.toMutableList().apply { removeAt(idx) }
                                            batchText = updated.joinToString("\n")
                                        },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_delete), tint = colors.dangerMuted, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                        WateeraPillButton(
                            text = stringResource(R.string.capture_save_all, batchLines.size),
                            onClick = {
                                batchLines.forEach { line ->
                                    viewModel.saveCapture(
                                        title = line,
                                        moduleType = ItemModuleType.TASK.name,
                                        lifeArea = lifeArea,
                                        priority = priority,
                                        recurrence = recurrence,
                                        notes = "",
                                        dueEpochDay = dueEpochDay,
                                        dueTimeLabel = dueTimeLabel,
                                        reminderLabel = reminderLabel
                                    )
                                }
                                Toast.makeText(context, String.format(batchSavedFmt, batchLines.size), Toast.LENGTH_SHORT).show()
                                onBack()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            filled = true
                        )
                    }
                }
            }
        } else {
        val voiceUnavailableMsg = stringResource(R.string.voice_capture_unavailable)
        val voicePromptMsg = stringResource(R.string.voice_capture_prompt)
        val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
            if (res.resultCode == Activity.RESULT_OK) {
                val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim().orEmpty()
                if (spoken.isNotBlank()) {
                    if (title.isBlank()) title = spoken.take(80)
                    else notes = if (notes.isBlank()) spoken else "$notes\n$spoken"
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.new_quick_capture_item), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = colors.textPrimary, modifier = Modifier.weight(1f))
            WateeraIconCircleButton(
                icon = Icons.Rounded.Mic,
                contentDescription = stringResource(R.string.voice_capture_btn),
                onClick = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isArabic) "ar-EG" else "en-US")
                        putExtra(RecognizerIntent.EXTRA_PROMPT, voicePromptMsg)
                    }
                    runCatching { voiceLauncher.launch(intent) }
                        .onFailure { Toast.makeText(context, voiceUnavailableMsg, Toast.LENGTH_SHORT).show() }
                },
                size = 42.dp
            )
        }

        TactileFieldBlock(stringResource(R.string.field_item_title), stringResource(R.string.field_title_helper), title) { title = it }
        TactileDropdownField(stringResource(R.string.field_module_type), stringResource(R.string.field_module_helper), ItemModuleType.entries.map { it.name }, moduleType, { WateeraLabelFormatter.formatModuleType(it, isArabic) }) { moduleType = it }
        TactileDropdownField(stringResource(R.string.field_priority), stringResource(R.string.field_priority_helper), listOf("URGENT", "HIGH", "MEDIUM", "LOW"), priority, { WateeraLabelFormatter.formatPriority(it, isArabic) }) { priority = it }
        TactileDropdownField(stringResource(R.string.field_life_area), stringResource(R.string.field_life_area_helper), listOf("Work", "Personal", "Health", "Learning", "Home", "Finance", "Relationships"), lifeArea, { WateeraLabelFormatter.formatLifeArea(it, isArabic) }) { lifeArea = it }
        if (moduleType == ItemModuleType.TASK.name || moduleType == ItemModuleType.EVENT.name) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = dueEpochDay != null,
                    onClick = { showDatePicker = true },
                    leadingIcon = { Icon(Icons.Rounded.CalendarToday, null, modifier = Modifier.size(16.dp)) },
                    label = { Text(dueEpochDay?.let { LocalDate.ofEpochDay(it).toString() } ?: stringResource(R.string.action_pick_date)) }
                )
                FilterChip(
                    selected = dueTimeLabel.isNotBlank(),
                    onClick = { showTimePicker = true },
                    leadingIcon = { Icon(Icons.Rounded.Schedule, null, modifier = Modifier.size(16.dp)) },
                    label = { Text(dueTimeLabel.ifBlank { stringResource(R.string.action_pick_time) }) }
                )
            }
        }
        if (moduleType == ItemModuleType.TASK.name) {
            TactileDropdownField(stringResource(R.string.field_recurrence), stringResource(R.string.field_recurrence_helper), listOf("NONE", "DAILY", "WEEKDAYS", "WEEKLY", "MONTHLY"), recurrence, { WateeraLabelFormatter.formatRecurrence(it, isArabic) }) { recurrence = it }
        }
        TactileFieldBlock(stringResource(R.string.field_notes), stringResource(R.string.field_notes_helper), notes, minLines = 4) { notes = it }

        Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            WateeraPillButton(stringResource(R.string.action_discard), onBack, filled = false, modifier = Modifier.weight(1f))
            WateeraPillButton(stringResource(R.string.action_save_capture), {
                if (title.isNotBlank()) {
                    viewModel.saveCapture(title, moduleType, lifeArea, priority, recurrence, notes, dueEpochDay, dueTimeLabel, reminderLabel)
                    onBack()
                }
            }, filled = true, modifier = Modifier.weight(1.35f))
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditItemScreen(
    taskId: String,
    isArabic: Boolean = false,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    viewModel: ItemDetailViewModel = hiltViewModel()
) {
    val task by viewModel.observeTask(taskId).collectAsStateWithLifecycle(null)
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val current = task ?: return
    val colors = WateeraTheme.colors
    var title by remember(current.id) { mutableStateOf(current.title) }
    var lifeArea by remember(current.id) { mutableStateOf(current.lifeArea) }
    var priority by remember(current.id) { mutableStateOf(current.priority) }
    var dueEpochDay by remember(current.id) { mutableStateOf(current.dueEpochDay ?: LocalDate.now().toEpochDay()) }
    var dueTimeLabel by remember(current.id) { mutableStateOf(current.dueTimeLabel) }
    var projectId by remember(current.id) { mutableStateOf(current.projectId ?: "") }
    var reminderCode by remember(current.id) {
        mutableStateOf(
            when (current.reminderLabel.uppercase()) {
                "NONE", "AT_TIME", "15M_BEFORE", "30M_BEFORE", "1H_BEFORE" -> current.reminderLabel.uppercase()
                else -> if (current.dueTimeLabel.isNotBlank()) "AT_TIME" else "NONE"
            }
        )
    }
    var recurrence by remember(current.id) { mutableStateOf(current.recurrenceRule) }
    var location by remember(current.id) { mutableStateOf(current.locationLabel) }
    var notes by remember(current.id) { mutableStateOf(current.notes) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        val initMillis = LocalDate.ofEpochDay(dueEpochDay).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val state = rememberDatePickerState(initialSelectedDateMillis = initMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        dueEpochDay = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                    }
                    showDatePicker = false
                }) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        ) { DatePicker(state = state) }
    }

    if (showTimePicker) {
        val existingTime = remember(dueTimeLabel) { WateeraAlarmScheduler.parseLocalTime(dueTimeLabel) }
        val tState = rememberTimePickerState(
            initialHour = existingTime?.hour ?: 10,
            initialMinute = existingTime?.minute ?: 0,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(stringResource(R.string.action_pick_time)) },
            text = { TimePicker(state = tState) },
            confirmButton = {
                TextButton(onClick = {
                    dueTimeLabel = String.format("%02d:%02d", tState.hour, tState.minute)
                    if (reminderCode == "NONE") reminderCode = "AT_TIME"
                    showTimePicker = false
                }) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { dueTimeLabel = ""; reminderCode = "NONE"; showTimePicker = false }) {
                        Text(stringResource(R.string.action_clear_time))
                    }
                    TextButton(onClick = { showTimePicker = false }) { Text(stringResource(R.string.action_cancel)) }
                }
            }
        )
    }

    val reminderLabels = mapOf(
        "NONE" to stringResource(R.string.reminder_none),
        "AT_TIME" to stringResource(R.string.reminder_at_time),
        "15M_BEFORE" to stringResource(R.string.reminder_15m),
        "30M_BEFORE" to stringResource(R.string.reminder_30m),
        "1H_BEFORE" to stringResource(R.string.reminder_1h)
    )
    val noProjectLabel = stringResource(R.string.project_none)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        WateeraDetailTopBar(stringResource(R.string.edit_item), onBack, onOpenSearch, onOpenNotifications)
        Text(stringResource(R.string.edit_item), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = colors.textPrimary)

        TactileFieldBlock(stringResource(R.string.field_item_title), stringResource(R.string.field_title_helper), title) { title = it }
        TactileDropdownField(stringResource(R.string.field_priority), stringResource(R.string.field_priority_helper), listOf("URGENT", "HIGH", "MEDIUM", "LOW"), priority, { WateeraLabelFormatter.formatPriority(it, isArabic) }) { priority = it }

        // Material 3 Date & Time Pickers (replaces raw YYYY-MM-DD text input)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.prop_due_date), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WateeraOutlinedCard(modifier = Modifier.weight(1f), cornerRadius = 14.dp, onClick = { showDatePicker = true }) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.CalendarToday, null, tint = colors.primaryEmerald, modifier = Modifier.size(18.dp))
                        Text(DomainCalculators.formatDualDate(LocalDate.ofEpochDay(dueEpochDay), isArabic, true), style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                    }
                }
                WateeraOutlinedCard(cornerRadius = 14.dp, onClick = { showTimePicker = true }) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Schedule, null, tint = colors.primaryEmerald, modifier = Modifier.size(18.dp))
                        Text(dueTimeLabel.ifBlank { stringResource(R.string.action_pick_time) }, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                    }
                }
            }
        }

        // Reminder timing chips (used to schedule real AlarmManager notifications)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.field_reminder_timing), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("NONE", "AT_TIME", "15M_BEFORE", "30M_BEFORE", "1H_BEFORE")) { code ->
                    FilterChip(
                        selected = reminderCode == code,
                        onClick = { reminderCode = code },
                        label = { Text(reminderLabels[code] ?: code) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.primaryEmerald, selectedLabelColor = colors.onPrimaryEmerald)
                    )
                }
            }
        }

        // Project link dropdown
        val projectOptions = listOf("") + projects.map { it.id }
        TactileDropdownField(
            label = stringResource(R.string.field_project_link),
            helper = stringResource(R.string.field_module_helper),
            options = projectOptions,
            selected = projectId,
            labelFormatter = { id -> if (id.isBlank()) noProjectLabel else (projects.firstOrNull { it.id == id }?.name ?: noProjectLabel) }
        ) { projectId = it }

        TactileDropdownField(stringResource(R.string.field_life_area), stringResource(R.string.field_life_area_helper), listOf("Work", "Personal", "Health", "Learning", "Home", "Finance", "Relationships"), lifeArea, { WateeraLabelFormatter.formatLifeArea(it, isArabic) }) { lifeArea = it }
        TactileDropdownField(stringResource(R.string.field_recurrence), stringResource(R.string.field_recurrence_helper), listOf("NONE", "DAILY", "WEEKDAYS", "WEEKLY", "MONTHLY"), recurrence, { WateeraLabelFormatter.formatRecurrence(it, isArabic) }) { recurrence = it }
        TactileFieldBlock(stringResource(R.string.field_location), stringResource(R.string.field_location_helper), location) { location = it }
        TactileFieldBlock(stringResource(R.string.field_notes), stringResource(R.string.field_notes_helper), notes, minLines = 4) { notes = it }

        Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            WateeraPillButton(stringResource(R.string.action_cancel), onBack, filled = false, modifier = Modifier.weight(1f))
            WateeraPillButton(stringResource(R.string.action_save_changes), {
                viewModel.updateTask(
                    existing = current,
                    title = title,
                    priority = priority,
                    recurrence = recurrence,
                    lifeArea = lifeArea,
                    location = location,
                    notes = notes,
                    dueEpochDay = dueEpochDay,
                    dueTimeLabel = dueTimeLabel,
                    projectId = projectId.ifBlank { null },
                    reminderLabel = reminderCode
                )
                onBack()
            }, filled = true, modifier = Modifier.weight(1.35f))
        }
    }
}

@Composable
private fun TactileFieldBlock(label: String, helper: String, value: String, minLines: Int = 1, onChange: (String) -> Unit) {
    val colors = WateeraTheme.colors
    val shape = RoundedCornerShape(14.dp)
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.matchParentSize().offset(y = 2.dp).clip(shape).background(colors.inkOutline))
            OutlinedTextField(
                value = value,
                onValueChange = onChange,
                modifier = Modifier.fillMaxWidth(),
                minLines = minLines,
                shape = shape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surfaceCard,
                    unfocusedContainerColor = colors.surfaceCard,
                    focusedBorderColor = colors.inkOutline,
                    unfocusedBorderColor = colors.inkOutline
                )
            )
        }
        Text(helper, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
    }
}

@Composable
private fun TactileDropdownField(label: String, helper: String, options: List<String>, selected: String, labelFormatter: (String) -> String = { it }, onSelect: (String) -> Unit) {
    val colors = WateeraTheme.colors
    val shape = RoundedCornerShape(14.dp)
    var expanded by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.matchParentSize().offset(y = 2.dp).clip(shape).background(colors.inkOutline))
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { expanded = true },
                shape = shape,
                color = colors.surfaceCard,
                border = BorderStroke(1.4.dp, colors.inkOutline)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(labelFormatter(selected), style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = colors.textSecondary)
                }
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { opt ->
                    DropdownMenuItem(
                        text = { Text(labelFormatter(opt), fontWeight = if (opt == selected) FontWeight.Bold else FontWeight.Normal) },
                        onClick = { onSelect(opt); expanded = false }
                    )
                }
            }
        }
        Text(helper, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
    }
}
