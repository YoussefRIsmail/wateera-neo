package com.wateera.app.feature.focus

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.wateera.app.data.local.RoutineEntity
import com.wateera.app.domain.engine.DomainCalculators

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusScreen(
    isArabic: Boolean = false,
    initialTab: Int = 0,
    onBack: () -> Unit = {},
    onTaskClick: (String) -> Unit,
    onOpenQuickCapture: () -> Unit,
    onOpenLifeHub: (Int) -> Unit = {},
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    viewModel: FocusViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = WateeraTheme.colors
    val haptic = LocalHapticFeedback.current
    var selectedSection by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var quickTaskTitle by remember { mutableStateOf("") }
    var showRoutineDialog by remember { mutableStateOf(false) }
    var editingRoutine by remember { mutableStateOf<RoutineEntity?>(null) }
    var rTitle by remember { mutableStateOf("") }
    var rSchedule by remember { mutableStateOf("") }
    var rSteps by remember { mutableStateOf("") }
    var showEndFrictionDialog by remember { mutableStateOf(false) }
    var endCountdownSec by remember { mutableIntStateOf(5) }

    LaunchedEffect(showEndFrictionDialog) {
        if (showEndFrictionDialog) {
            endCountdownSec = 5
            while (endCountdownSec > 0) {
                kotlinx.coroutines.delay(1000L)
                endCountdownSec--
            }
        }
    }

    if (showEndFrictionDialog) {
        val minsLeft = ((state.focusSession.remainingSeconds + 59) / 60).coerceAtLeast(1)
        AlertDialog(
            onDismissRequest = { showEndFrictionDialog = false },
            title = { Text(stringResource(R.string.focus_end_early_title), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.focus_end_early_msg, minsLeft)) },
            confirmButton = {
                Button(
                    onClick = { showEndFrictionDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primaryEmerald, contentColor = colors.onPrimaryEmerald)
                ) { Text(stringResource(R.string.focus_continue_btn)) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showEndFrictionDialog = false
                        viewModel.resetFocusTimer()
                    },
                    enabled = endCountdownSec == 0
                ) {
                    Text(
                        if (endCountdownSec > 0) stringResource(R.string.focus_end_confirm_wait, endCountdownSec)
                        else stringResource(R.string.focus_end_confirm_now),
                        color = if (endCountdownSec > 0) colors.textSecondary else colors.dangerMuted
                    )
                }
            }
        )
    }

    if (showRoutineDialog || editingRoutine != null) {
        val current = editingRoutine
        AlertDialog(
            onDismissRequest = { showRoutineDialog = false; editingRoutine = null },
            title = { Text(stringResource(if (current == null) R.string.routine_add_title else R.string.routine_edit_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(rTitle, { rTitle = it }, label = { Text(stringResource(R.string.field_item_title)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(rSchedule, { rSchedule = it }, label = { Text(stringResource(R.string.routine_schedule_hint)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(rSteps, { rSteps = it }, label = { Text(stringResource(R.string.routine_steps_hint)) }, minLines = 3, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (current == null) viewModel.addRoutine(rTitle, rSteps, rSchedule)
                    else viewModel.updateRoutine(current, rTitle, rSteps, rSchedule)
                    rTitle = ""; rSchedule = ""; rSteps = ""; showRoutineDialog = false; editingRoutine = null
                }) { Text(stringResource(R.string.action_save_capture)) }
            },
            dismissButton = {
                TextButton({ showRoutineDialog = false; editingRoutine = null }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    val session = state.focusSession
    val totalSec = (session.presetMinutes * 60).coerceAtLeast(1)
    val progress = (session.remainingSeconds.toFloat() / totalSec.toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { WateeraDetailTopBar(stringResource(R.string.nav_focus), onBack, onOpenSearch, onOpenNotifications) }

        // Calm Monotonic Pomodoro Focus Studio Hero Card
        item {
            WateeraOutlinedCard(
                containerColor = colors.surfaceMintTint,
                cornerRadius = 24.dp,
                shadowOffset = 2.dp,
                modifier = Modifier.wateeraStaggeredReveal(0)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    WateeraAuroraBackdrop(
                        modifier = Modifier.matchParentSize(),
                        intensity = if (session.isRunning) 1.35f else 0.75f
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.focus_timer_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                            WateeraPillBadge(
                                text = if (session.isRunning) (if (isArabic) "${session.presetMinutes} د" else "${session.presetMinutes}m") else stringResource(R.string.focus_open_projects_goals),
                                containerColor = if (session.isRunning) colors.primaryEmerald else colors.surfaceCard,
                                contentColor = if (session.isRunning) colors.onPrimaryEmerald else colors.primaryEmerald,
                                modifier = Modifier.clickable { if (!session.isRunning) onOpenLifeHub(0) }
                            )
                        }

                        Box(modifier = Modifier.size(148.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeW = 9.dp.toPx()
                                drawArc(
                                    color = colors.dividerSubtle,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = colors.primaryEmerald,
                                    startAngle = -90f,
                                    sweepAngle = progress * 360f,
                                    useCenter = false,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                )
                            }
                            val formatted = DomainCalculators.formatTimerMmSs(session.remainingSeconds)
                            val minsPart = formatted.substringBefore(":")
                            val secsPart = formatted.substringAfter(":", "00")
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "$minsPart:",
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.primaryEmerald
                                )
                                WateeraAnimatedCounter(
                                    text = secsPart,
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.primaryEmerald
                                )
                            }
                        }

                    // Linked Task Banner
                    if (session.linkedTaskId != null) {
                        if (session.remainingSeconds == 0) {
                            WateeraPillButton(
                                text = stringResource(R.string.action_mark_done),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.completeLinkedTask()
                                },
                                filled = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surfaceCard,
                            border = BorderStroke(1.dp, colors.dividerSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stringResource(R.string.focus_linked_task), style = MaterialTheme.typography.labelSmall, color = colors.primaryEmerald)
                                    Text(session.linkedTaskTitle, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    IconButton(onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        viewModel.completeLinkedTask()
                                    }) { Icon(Icons.Rounded.CheckCircle, stringResource(R.string.action_mark_done), tint = colors.primaryEmerald) }
                                    IconButton(onClick = viewModel::unlinkFocusTask) {
                                        Icon(Icons.Rounded.Close, stringResource(R.string.focus_unlink), tint = colors.textSecondary)
                                    }
                                }
                            }
                        }
                    } else {
                        Text(stringResource(R.string.focus_pick_task), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        item {
                            FilterChip(
                                selected = false,
                                enabled = !session.isRunning,
                                onClick = { viewModel.setFocusPreset((session.presetMinutes - 5).coerceAtLeast(5)) },
                                label = { Text("−5") }
                            )
                        }
                        items(listOf(15, 25, 45, 60)) { mins ->
                            FilterChip(
                                selected = session.presetMinutes == mins,
                                enabled = !session.isRunning,
                                onClick = { viewModel.setFocusPreset(mins) },
                                label = { Text(if (isArabic) "$mins د" else "${mins}m") },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.primaryEmerald, selectedLabelColor = colors.onPrimaryEmerald)
                            )
                        }
                        item {
                            FilterChip(
                                selected = false,
                                enabled = !session.isRunning,
                                onClick = { viewModel.setFocusPreset((session.presetMinutes + 5).coerceAtMost(120)) },
                                label = { Text("+5") }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        WateeraPillButton(
                            text = if (session.isRunning) stringResource(R.string.focus_pause) else stringResource(R.string.focus_start),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.toggleFocusTimer()
                            },
                            filled = true,
                            modifier = Modifier.weight(1f)
                        )
                        WateeraIconCircleButton(
                            Icons.Rounded.Refresh,
                            stringResource(R.string.focus_reset),
                            onClick = {
                                if (session.isRunning) showEndFrictionDialog = true
                                else viewModel.resetFocusTimer()
                            },
                            size = 44.dp
                        )
                        var tickSoundOn by remember { mutableStateOf(false) }
                        val toneGen = remember {
                            runCatching { android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC, 22) }.getOrNull()
                        }
                        DisposableEffect(toneGen) {
                            onDispose { runCatching { toneGen?.release() } }
                        }
                        LaunchedEffect(session.remainingSeconds, session.isRunning, tickSoundOn) {
                            if (session.isRunning && tickSoundOn && session.remainingSeconds > 0) {
                                runCatching { toneGen?.startTone(android.media.ToneGenerator.TONE_PROP_BEEP, 28) }
                            }
                        }
                        WateeraIconCircleButton(
                            icon = if (tickSoundOn) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = stringResource(R.string.focus_tick_sound),
                            onClick = { tickSoundOn = !tickSoundOn },
                            containerColor = if (tickSoundOn) colors.primaryEmerald else colors.surfaceCard,
                            iconTint = if (tickSoundOn) colors.onPrimaryEmerald else colors.textSecondary,
                            size = 44.dp
                        )
                    }
                }
                }
            }
        }

        // 2 Focused Tabs: Focus Tasks | Daily Routines
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(R.string.focus_tab_tasks, R.string.hub_routines).forEachIndexed { idx, resId ->
                    val active = selectedSection == idx
                    Surface(
                        onClick = { selectedSection = idx },
                        shape = CircleShape,
                        color = if (active) colors.primaryEmerald else colors.surfaceCard,
                        border = BorderStroke(1.3.dp, colors.inkOutline)
                    ) {
                        Text(
                            stringResource(resId),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) colors.onPrimaryEmerald else colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        if (selectedSection == 0) {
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
                    val dismissState = rememberSwipeToDismissBoxState(
                        positionalThreshold = { it * 0.42f },
                        confirmValueChange = { value ->
                            when (value) {
                                SwipeToDismissBoxValue.StartToEnd -> {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.toggleTask(task)
                                }
                                SwipeToDismissBoxValue.EndToStart -> {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.snoozeTaskToTomorrow(task)
                                }
                                SwipeToDismissBoxValue.Settled -> Unit
                            }
                            false
                        }
                    )
                    SwipeToDismissBox(
                        state = dismissState,
                        backgroundContent = {
                            val dir = dismissState.dismissDirection
                            val bg = when (dir) {
                                SwipeToDismissBoxValue.StartToEnd -> colors.surfaceMintTint
                                SwipeToDismissBoxValue.EndToStart -> colors.brandGold.copy(alpha = 0.25f)
                                else -> colors.canvasBg
                            }
                            Row(
                                modifier = Modifier.fillMaxSize().background(bg, RoundedCornerShape(16.dp)).padding(horizontal = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = if (dir == SwipeToDismissBoxValue.EndToStart) Arrangement.End else Arrangement.Start
                            ) {
                                if (dir == SwipeToDismissBoxValue.StartToEnd) {
                                    Icon(Icons.Rounded.Check, null, tint = colors.primaryEmerald)
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.swipe_complete), color = colors.primaryEmerald, fontWeight = FontWeight.Bold)
                                } else if (dir == SwipeToDismissBoxValue.EndToStart) {
                                    Text(stringResource(R.string.swipe_tomorrow), color = colors.onBrandGold, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.Rounded.Schedule, null, tint = colors.onBrandGold)
                                }
                            }
                        }
                    ) {
                        WateeraOutlinedCard(cornerRadius = 16.dp, shadowOffset = 2.dp, onClick = { onTaskClick(task.id) }) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Checkbox(
                                        checked = task.isCompleted,
                                        onCheckedChange = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            viewModel.toggleTask(task)
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = colors.primaryEmerald)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(task.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null)
                                        Text("${WateeraLabelFormatter.formatLifeArea(task.lifeArea, isArabic)} · ${WateeraLabelFormatter.formatPriority(task.priority, isArabic)}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                    }
                                    if (!task.isCompleted) {
                                        IconButton(onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.startFocusOnTask(task)
                                        }) {
                                            Icon(Icons.Rounded.Timer, stringResource(R.string.focus_start_for_task), tint = colors.primaryEmerald)
                                        }
                                    }
                                    WateeraPillBadge(WateeraLabelFormatter.formatStatus(task.status, isArabic), colors.surfaceMintTint, colors.primaryEmerald, modifier = Modifier.clickable { viewModel.cycleTaskStatus(task) })
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(onClick = { viewModel.duplicateTask(task) }) { Text(stringResource(R.string.action_duplicate)) }
                                    if (task.status == ItemStatus.INBOX.name) {
                                        TextButton(onClick = { viewModel.convertTaskToNote(task) }) { Text(stringResource(R.string.action_to_note)) }
                                        TextButton(onClick = { viewModel.convertTaskToProject(task) }) { Text(stringResource(R.string.action_to_project)) }
                                    }
                                    Spacer(Modifier.weight(1f))
                                    IconButton(onClick = { viewModel.deleteTask(task) }) {
                                        Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.action_delete), tint = colors.dangerMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item {
                WateeraPillButton("+ ${stringResource(R.string.routine_add_title)}", {
                    editingRoutine = null; rTitle = ""; rSchedule = ""; rSteps = ""; showRoutineDialog = true
                }, modifier = Modifier.fillMaxWidth())
            }
            if (state.routines.isEmpty()) {
                item {
                    WateeraOutlinedCard(cornerRadius = 16.dp) {
                        Text(stringResource(R.string.empty_routines_hint), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary, modifier = Modifier.padding(16.dp))
                    }
                }
            } else {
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
                                    IconButton(onClick = {
                                        editingRoutine = routine
                                        rTitle = routine.title
                                        rSchedule = routine.scheduleHint
                                        rSteps = routine.stepsJson
                                    }) { Icon(Icons.Rounded.Edit, stringResource(R.string.action_edit), tint = colors.textSecondary) }
                                    IconButton(onClick = { viewModel.resetRoutine(routine) }) { Icon(Icons.Rounded.Refresh, stringResource(R.string.focus_reset), tint = colors.primaryEmerald) }
                                    IconButton(onClick = { viewModel.deleteRoutine(routine) }) { Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.action_delete), tint = colors.dangerMuted) }
                                }
                            }
                            LinearProgressIndicator(progress = { if (steps.isEmpty()) 0f else doneCount.toFloat() / steps.size }, modifier = Modifier.fillMaxWidth(), color = colors.primaryEmerald)
                            steps.forEachIndexed { i, step ->
                                val checked = (routine.completedMask and (1 shl i)) != 0
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.toggleRoutineStep(routine, i)
                                }) {
                                    Checkbox(checked = checked, onCheckedChange = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.toggleRoutineStep(routine, i)
                                    }, colors = CheckboxDefaults.colors(checkedColor = colors.primaryEmerald))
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
