package com.wateera.app.feature.calendar

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wateera.app.R
import com.wateera.app.core.designsystem.*
import com.wateera.app.core.prayer.PrayerTimeCalculator
import com.wateera.app.data.local.CalendarEventEntity
import com.wateera.app.data.local.UserPrefs
import com.wateera.app.domain.engine.DomainCalculators
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    isArabic: Boolean,
    prefs: UserPrefs = UserPrefs(),
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onTaskClick: (String) -> Unit,
    viewModel: CalendarViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = WateeraTheme.colors
    val metrics = WateeraTheme.metrics
    val context = LocalContext.current
    val locale = if (isArabic) Locale("ar") else Locale.ENGLISH
    val today = rememberCurrentLocalDate()
    val selectedDate = remember(state.selectedDayOffset, today) { today.plusDays(state.selectedDayOffset.toLong()) }
    val dayEvents = state.dayEvents
    val nextEvent = remember(dayEvents, state.events, today) {
        val todayEpoch = today.toEpochDay()
        dayEvents.firstOrNull()
            ?: state.events.firstOrNull { it.epochDay >= todayEpoch }
            ?: state.events.firstOrNull()
    }
    val googleSignedIn = remember {
        com.wateera.app.core.auth.GoogleAccountSyncManager.getLastSignedInProfile(context) != null
    }
    val googleSyncedMsg = stringResource(R.string.cal_synced_google_toast)
    val shareNoAppMsg = stringResource(R.string.share_no_app)

    var showAddEvent by remember { mutableStateOf(false) }
    var evTitle by remember { mutableStateOf("") }
    var evLoc by remember { mutableStateOf("") }
    var evArea by remember { mutableStateOf("Work") }
    var evHour by remember { mutableIntStateOf(10) }
    var evMinute by remember { mutableIntStateOf(0) }
    var evDuration by remember { mutableIntStateOf(60) }
    var evAllDay by remember { mutableStateOf(false) }
    var evSyncGoogle by remember { mutableStateOf(googleSignedIn) }
    var showEvTimePicker by remember { mutableStateOf(false) }
    var inspectedEvent by remember { mutableStateOf<CalendarEventEntity?>(null) }

    if (showEvTimePicker) {
        val tpState = rememberTimePickerState(initialHour = evHour, initialMinute = evMinute, is24Hour = false)
        AlertDialog(
            onDismissRequest = { showEvTimePicker = false },
            title = { Text(stringResource(R.string.action_pick_time)) },
            text = { TimePicker(state = tpState) },
            confirmButton = {
                TextButton(onClick = {
                    evHour = tpState.hour
                    evMinute = tpState.minute
                    showEvTimePicker = false
                }) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showEvTimePicker = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    // Add Event Dialog with M3 TimePicker, Duration Chips & Google Calendar Sync
    if (showAddEvent) {
        AlertDialog(
            onDismissRequest = { showAddEvent = false },
            title = { Text(stringResource(R.string.add_event_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(evTitle, { evTitle = it }, label = { Text(stringResource(R.string.field_item_title)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(evLoc, { evLoc = it }, label = { Text(stringResource(R.string.field_location)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text(stringResource(R.string.field_life_area), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("Work", "Personal", "Health", "Learning", "Focus", "Finance")) { area ->
                            FilterChip(
                                selected = evArea.equals(area, ignoreCase = true),
                                onClick = { evArea = area },
                                label = { Text(WateeraLabelFormatter.formatLifeArea(area, isArabic)) }
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.cal_all_day_label), style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = evAllDay, onCheckedChange = { evAllDay = it })
                    }
                    if (!evAllDay) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.action_pick_time), style = MaterialTheme.typography.bodyMedium)
                            WateeraPillButton(
                                text = String.format("%02d:%02d", evHour, evMinute),
                                onClick = { showEvTimePicker = true },
                                filled = false
                            )
                        }
                        Text(stringResource(R.string.cal_duration_label), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf(30, 60, 90, 120)) { mins ->
                                FilterChip(
                                    selected = evDuration == mins,
                                    onClick = { evDuration = mins },
                                    label = { Text(if (isArabic) "$mins د" else "${mins}m") }
                                )
                            }
                        }
                    }
                    if (googleSignedIn) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.cal_sync_to_google), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Switch(checked = evSyncGoogle, onCheckedChange = { evSyncGoogle = it })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.addEvent(
                        title = evTitle,
                        location = evLoc,
                        moduleLabel = evArea,
                        startHour = evHour,
                        startMinute = evMinute,
                        durationMinutes = evDuration,
                        isAllDay = evAllDay,
                        syncToGoogle = googleSignedIn && evSyncGoogle,
                        onGoogleSynced = { ok ->
                            if (ok) android.widget.Toast.makeText(context, googleSyncedMsg, android.widget.Toast.LENGTH_SHORT).show()
                        }
                    )
                    evTitle = ""; evLoc = ""; evAllDay = false; showAddEvent = false
                }) { Text(stringResource(R.string.action_save_capture)) }
            },
            dismissButton = { TextButton({ showAddEvent = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }

    // Event Inspector Dialog
    inspectedEvent?.let { ev ->
        val evDate = LocalDate.ofEpochDay(ev.epochDay)
        val dateStr = remember(ev.epochDay, isArabic) {
            DomainCalculators.formatDualDate(evDate, isArabic, prefs.dualHijriCalendar)
        }
        AlertDialog(
            onDismissRequest = { inspectedEvent = null },
            title = { Text(ev.title, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(dateStr, style = MaterialTheme.typography.bodyMedium, color = colors.primaryEmerald, fontWeight = FontWeight.SemiBold)
                    Text("${WateeraLabelFormatter.formatLifeArea(ev.moduleLabel, isArabic)} · ${ev.timeDisplay}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    if (ev.location.isNotBlank()) {
                        Text(ev.location, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = {
                        val diff = ChronoUnit.DAYS.between(today, evDate).toInt()
                        viewModel.selectDayOffset(diff)
                        viewModel.selectViewMode(CalendarViewMode.DAY)
                        inspectedEvent = null
                    }) { Text(stringResource(R.string.cal_jump_to_day)) }
                    TextButton(onClick = {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "${ev.title}\n$dateStr\n${ev.timeDisplay}\n${ev.location}")
                        }
                        runCatching { context.startActivity(Intent.createChooser(share, ev.title)) }
                            .onFailure { android.widget.Toast.makeText(context, shareNoAppMsg, android.widget.Toast.LENGTH_SHORT).show() }
                        inspectedEvent = null
                    }) { Text(stringResource(R.string.open_event_action)) }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.deleteEvent(ev.id)
                    inspectedEvent = null
                }) { Text(stringResource(R.string.action_delete), color = colors.dangerMuted) }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = metrics.horizontalPadding, end = metrics.horizontalPadding, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
    ) {
        item { WateeraScreenHeader(stringResource(R.string.nav_plan), onSearchClick = onOpenSearch, onNotificationClick = onOpenNotifications) }

        // 5 Flexible View Modes: Day / 3-Day / Week / Month / Agenda
        item {
            val modes = listOf(
                CalendarViewMode.DAY to R.string.cal_view_day,
                CalendarViewMode.THREE_DAY to R.string.cal_view_3day,
                CalendarViewMode.WEEK to R.string.cal_view_week,
                CalendarViewMode.MONTH to R.string.cal_view_month,
                CalendarViewMode.HABITS to R.string.cal_view_habits,
                CalendarViewMode.AGENDA to R.string.cal_view_agenda
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(modes) { (mode, resId) ->
                    val selected = state.viewMode == mode
                    Surface(
                        onClick = { viewModel.selectViewMode(mode) },
                        shape = CircleShape,
                        color = if (selected) colors.primaryEmerald else colors.surfaceCard,
                        border = BorderStroke(1.3.dp, colors.inkOutline)
                    ) {
                        Text(
                            stringResource(resId),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) colors.onPrimaryEmerald else colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // Free Date Navigator + Zoom In/Out + Source Filter Bar
        item {
            WateeraOutlinedCard(cornerRadius = 16.dp, shadowOffset = 2.dp) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Row 1: Previous / Current Date Title (Tap to Jump Today) / Next
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        val stepDays = when (state.viewMode) {
                            CalendarViewMode.DAY -> 1
                            CalendarViewMode.THREE_DAY -> 3
                            CalendarViewMode.WEEK -> 7
                            CalendarViewMode.MONTH -> 30
                            CalendarViewMode.HABITS -> 30
                            CalendarViewMode.AGENDA -> 7
                        }
                        WateeraIconCircleButton(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, stringResource(R.string.prev_day), { viewModel.shiftDays(-stepDays) }, size = 34.dp)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable { viewModel.jumpToToday() }.padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                "${selectedDate.month.getDisplayName(TextStyle.FULL, locale)} ${selectedDate.year}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                DomainCalculators.formatDualDate(selectedDate, isArabic, prefs.dualHijriCalendar),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        WateeraIconCircleButton(Icons.AutoMirrored.Rounded.KeyboardArrowRight, stringResource(R.string.next_day), { viewModel.shiftDays(stepDays) }, size = 34.dp)
                    }

                    // Row 2: Source Filter (All / Local / Google) + Jump Today + Zoom Controls
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            val filters = listOf(
                                CalendarSourceFilter.ALL to R.string.cal_filter_all,
                                CalendarSourceFilter.LOCAL to R.string.cal_filter_local,
                                CalendarSourceFilter.GOOGLE to R.string.cal_filter_google
                            )
                            filters.forEach { (f, labelRes) ->
                                val active = state.sourceFilter == f
                                Surface(
                                    onClick = { viewModel.selectSourceFilter(f) },
                                    shape = CircleShape,
                                    color = if (active) colors.secondaryLilac else colors.surfaceCard,
                                    border = BorderStroke(1.dp, if (active) colors.inkOutline else colors.dividerSubtle)
                                ) {
                                    Text(
                                        stringResource(labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) colors.onSecondaryLilac else colors.textSecondary,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (state.selectedDayOffset != 0) {
                                Surface(
                                    onClick = { viewModel.jumpToToday() },
                                    shape = CircleShape,
                                    color = colors.tertiaryLime,
                                    border = BorderStroke(1.dp, colors.inkOutline)
                                ) {
                                    Text(
                                        stringResource(R.string.cal_today_btn),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onTertiaryLime,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (state.viewMode == CalendarViewMode.DAY || state.viewMode == CalendarViewMode.THREE_DAY || state.viewMode == CalendarViewMode.WEEK) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.surfaceMintTint,
                                    border = BorderStroke(1.dp, colors.inkOutline.copy(alpha = 0.5f))
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) {
                                        Icon(
                                            Icons.Rounded.ZoomOut,
                                            contentDescription = stringResource(R.string.cal_zoom_out),
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(18.dp).clickable { viewModel.zoomOut() }
                                        )
                                        Text(
                                            "${(state.zoomScale * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textPrimary,
                                            modifier = Modifier.clickable { viewModel.resetZoom() }.padding(horizontal = 4.dp)
                                        )
                                        Icon(
                                            Icons.Rounded.ZoomIn,
                                            contentDescription = stringResource(R.string.cal_zoom_in),
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(18.dp).clickable { viewModel.zoomIn() }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Next Event Hero Card with Live Countdown
        if (nextEvent != null) {
            val hasConflict = state.conflictingIds.contains(nextEvent.id)
            item {
                WateeraOutlinedCard(containerColor = colors.surfaceMintTint, cornerRadius = 20.dp, onClick = { inspectedEvent = nextEvent }) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            val nowTime = LocalTime.now()
                            val countdownLabel = remember(nextEvent.id, nextEvent.startHour, nextEvent.epochDay, isArabic) {
                                val todayEpoch = today.toEpochDay()
                                if (nextEvent.epochDay > todayEpoch) {
                                    val days = (nextEvent.epochDay - todayEpoch).toInt()
                                    if (isArabic) "بعد $days يوم" else "In ${days}d"
                                } else if (nextEvent.timeDisplay.equals("All day", ignoreCase = true) || nextEvent.startHour == 0) {
                                    if (isArabic) "طوال اليوم" else "All day"
                                } else {
                                    val diffMin = (nextEvent.startHour * 60) - (nowTime.hour * 60 + nowTime.minute)
                                    when {
                                        diffMin <= 0 && diffMin >= -nextEvent.durationMinutes -> if (isArabic) "جارٍ الآن" else "Now"
                                        diffMin > 0 -> {
                                            val h = diffMin / 60
                                            val m = diffMin % 60
                                            if (isArabic) {
                                                if (h > 0) "بعد $h س $m د" else "بعد $m د"
                                            } else {
                                                if (h > 0) "In ${h}h ${m}m" else "In ${m}m"
                                            }
                                        }
                                        else -> ""
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                WateeraPillBadge(stringResource(R.string.next_event))
                                if (countdownLabel.isNotBlank()) {
                                    WateeraPillBadge(countdownLabel, colors.tertiaryLime, colors.onTertiaryLime)
                                }
                                if (hasConflict) WateeraPillBadge(stringResource(R.string.conflict_warning), colors.dangerMuted, colors.onPrimaryEmerald, bordered = false)
                            }
                            Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(colors.primaryEmerald).border(1.2.dp, colors.inkOutline, CircleShape), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Alarm, null, tint = colors.onPrimaryEmerald, modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(nextEvent.title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        val evDateLabel = remember(nextEvent.epochDay, isArabic) {
                            LocalDate.ofEpochDay(nextEvent.epochDay).format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", locale))
                        }
                        Text(
                            "$evDateLabel · ${WateeraLabelFormatter.formatLifeArea(nextEvent.moduleLabel, isArabic)}${if (nextEvent.location.isNotBlank()) " · ${nextEvent.location}" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        WateeraPillBadge(nextEvent.timeDisplay, colors.secondaryLilac, colors.onSecondaryLilac)
                    }
                }
            }
        }

        // ===================== MONTH VIEW (True Weekday-Aligned Grid with Event Counts) =====================
        if (state.viewMode == CalendarViewMode.MONTH) {
            item {
                val ym = YearMonth.from(selectedDate)
                val daysInMonth = ym.lengthOfMonth()
                val firstDayOfMonth = ym.atDay(1)
                // Start week on Saturday for Arabic, Sunday for English
                val weekOrder = if (isArabic) {
                    listOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)
                } else {
                    listOf(DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY)
                }
                val leadingBlanks = weekOrder.indexOf(firstDayOfMonth.dayOfWeek).coerceAtLeast(0)
                val cells: List<LocalDate?> = List(leadingBlanks) { null } + (1..daysInMonth).map { ym.atDay(it) }
                val rows = cells.chunked(7)

                WateeraOutlinedCard(cornerRadius = 18.dp) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Weekday Headers
                        Row(modifier = Modifier.fillMaxWidth()) {
                            weekOrder.forEach { dow ->
                                Text(
                                    dow.getDisplayName(TextStyle.NARROW, locale),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        HorizontalDivider(color = colors.dividerSubtle)
                        rows.forEach { week ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                week.forEach { date ->
                                    if (date == null) {
                                        Spacer(Modifier.weight(1f))
                                    } else {
                                        val isSel = date == selectedDate
                                        val isTodayCell = date == today
                                        val count = state.eventCountsByDay[date.toEpochDay()] ?: 0
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isSel) colors.primaryEmerald.copy(alpha = 0.14f) else androidx.compose.ui.graphics.Color.Transparent)
                                                .clickable {
                                                    val diff = ChronoUnit.DAYS.between(today, date).toInt()
                                                    viewModel.selectDayOffset(diff)
                                                }
                                                .padding(vertical = 5.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isSel) colors.primaryEmerald else if (isTodayCell) colors.tertiaryLime else colors.surfaceCard)
                                                    .border(if (isSel || isTodayCell) 1.2.dp else 0.dp, colors.inkOutline, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    date.dayOfMonth.toString(),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (isSel || isTodayCell) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isSel) colors.onPrimaryEmerald else if (isTodayCell) colors.onTertiaryLime else colors.textPrimary
                                                )
                                            }
                                            Spacer(Modifier.height(3.dp))
                                            if (count > 0) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    repeat(count.coerceAtMost(3)) { idx ->
                                                        val dotC = when (idx % 3) {
                                                            0 -> colors.primaryEmerald
                                                            1 -> colors.onSecondaryLilac
                                                            else -> colors.brandGold
                                                        }
                                                        Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(dotC))
                                                    }
                                                }
                                            } else {
                                                Spacer(Modifier.height(5.dp))
                                            }
                                        }
                                    }
                                }
                                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }

        // ===================== HABITS 14-DAY MATRIX VIEW (Retroactive Toggle) =====================
        if (state.viewMode == CalendarViewMode.HABITS) {
            item {
                WateeraHabitsMatrixCard(
                    habits = state.habits,
                    logsByHabitId = state.habitLogsByHabitId,
                    isArabic = isArabic,
                    onToggleOnDate = { habitId, epochDay -> viewModel.toggleHabitOnDate(habitId, epochDay) }
                )
            }
        }

        // ===================== 3-DAY SIDE-BY-SIDE VIEW (Pinch-to-Zoom) =====================
        if (state.viewMode == CalendarViewMode.THREE_DAY) {
            item {
                val days3 = remember(selectedDate) { listOf(selectedDate, selectedDate.plusDays(1), selectedDate.plusDays(2)) }
                val dayEpochs = remember(days3) { days3.map { it.toEpochDay() }.toSet() }
                val allDayMap = remember(state.events, dayEpochs) {
                    state.events
                        .filter { it.epochDay in dayEpochs && (it.timeDisplay.equals("All day", ignoreCase = true) || it.startHour == 0) }
                        .groupBy { it.epochDay }
                }
                val timedMap = remember(state.events, dayEpochs) {
                    state.events
                        .filter { it.epochDay in dayEpochs && !it.timeDisplay.equals("All day", ignoreCase = true) && it.startHour > 0 }
                        .groupBy { it.epochDay to it.startHour }
                }
                val hourHeight = (54f * state.zoomScale).dp
                WateeraOutlinedCard(
                    cornerRadius = 18.dp,
                    modifier = Modifier.pointerInput(Unit) {
                        detectTransformGestures { _, _, zoom, _ ->
                            if (zoom != 1f) viewModel.adjustZoom(zoom)
                        }
                    }
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // 3-Day Column Headers
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Spacer(Modifier.width(42.dp))
                            days3.forEach { d ->
                                val isSel = d == selectedDate
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable {
                                        viewModel.selectDayOffset(ChronoUnit.DAYS.between(today, d).toInt())
                                    }.padding(vertical = 4.dp)
                                ) {
                                    Text(d.dayOfWeek.getDisplayName(TextStyle.SHORT, locale), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                    Box(
                                        modifier = Modifier.size(28.dp).clip(CircleShape).background(if (isSel) colors.primaryEmerald else colors.surfaceCard).border(1.dp, colors.inkOutline, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(d.dayOfMonth.toString(), style = MaterialTheme.typography.labelMedium, color = if (isSel) colors.onPrimaryEmerald else colors.textPrimary)
                                    }
                                }
                            }
                        }

                        // All-Day Strip for the 3 days (Pre-indexed O(1))
                        val allDayByDay = days3.map { d -> allDayMap[d.toEpochDay()].orEmpty() }
                        if (allDayByDay.any { it.isNotEmpty() }) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                                Text(stringResource(R.string.cal_all_day_short), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary, modifier = Modifier.width(42.dp))
                                allDayByDay.forEach { list ->
                                    Column(modifier = Modifier.weight(1f).padding(horizontal = 2.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        list.take(3).forEach { ev ->
                                            Box(
                                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(colors.secondaryLilac).clickable { inspectedEvent = ev }.padding(horizontal = 5.dp, vertical = 3.dp)
                                            ) {
                                                Text(ev.title, style = MaterialTheme.typography.labelSmall, color = colors.onSecondaryLilac, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = colors.dividerSubtle)
                        val hours = (6..22).toList()
                        hours.forEach { hour ->
                            Row(modifier = Modifier.fillMaxWidth().heightIn(min = hourHeight), verticalAlignment = Alignment.Top) {
                                Text(DomainCalculators.formatHourLabel(hour, isArabic), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary, modifier = Modifier.width(42.dp).padding(top = 2.dp))
                                days3.forEach { d ->
                                    val cellEvents = timedMap[d.toEpochDay() to hour].orEmpty()
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 2.dp)
                                            .clickable {
                                                viewModel.selectDayOffset(ChronoUnit.DAYS.between(today, d).toInt())
                                                evHour = hour
                                                evMinute = 0
                                                evAllDay = false
                                                showAddEvent = true
                                            },
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        if (cellEvents.isEmpty()) {
                                            HorizontalDivider(color = colors.dividerSubtle.copy(alpha = 0.6f), modifier = Modifier.padding(top = 8.dp))
                                        } else {
                                            cellEvents.forEach { ev ->
                                                val (bg, fg) = when (ev.toneIndex % 3) {
                                                    0 -> colors.primaryEmerald to colors.onPrimaryEmerald
                                                    1 -> colors.secondaryLilac to colors.onSecondaryLilac
                                                    else -> colors.tertiaryLime to colors.onTertiaryLime
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(bg)
                                                        .border(0.8.dp, colors.inkOutline, RoundedCornerShape(8.dp))
                                                        .clickable { inspectedEvent = ev }
                                                        .padding(horizontal = 5.dp, vertical = 4.dp)
                                                ) {
                                                    Text(ev.title, style = MaterialTheme.typography.labelSmall, color = fg, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ===================== DAY / WEEK VISUAL TIMELINE (Pinch-to-Zoom + All-Day Strip + Multi-Event Stacking) =====================
        if (state.viewMode == CalendarViewMode.DAY || state.viewMode == CalendarViewMode.WEEK) {
            item {
                val weekOffsets = remember(state.selectedDayOffset) {
                    val base = state.selectedDayOffset
                    ((base - 3)..(base + 3)).toList()
                }
                val hourHeight = (54f * state.zoomScale).dp
                val allDayEvents = dayEvents.filter { it.timeDisplay.equals("All day", ignoreCase = true) || it.startHour == 0 }
                val timedEvents = dayEvents.filter { !it.timeDisplay.equals("All day", ignoreCase = true) && it.startHour > 0 }
                val currentHourNow = LocalTime.now().hour
                val isSelectedToday = selectedDate == today

                WateeraOutlinedCard(
                    cornerRadius = 18.dp,
                    modifier = Modifier.pointerInput(Unit) {
                        awaitPointerEventScope {
                            var prevDist = 0f
                            while (true) {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.size >= 2) {
                                    val dx = pressed[0].position.x - pressed[1].position.x
                                    val dy = pressed[0].position.y - pressed[1].position.y
                                    val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                                    if (prevDist > 10f && dist > 10f) {
                                        val zoom = dist / prevDist
                                        if (kotlin.math.abs(zoom - 1f) > 0.015f) {
                                            viewModel.adjustZoom(zoom)
                                        }
                                    }
                                    prevDist = dist
                                    pressed.forEach { it.consume() }
                                } else {
                                    prevDist = 0f
                                }
                            }
                        }
                    }
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        // Sliding 7-day strip centered on selectedDate
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            weekOffsets.forEach { offset ->
                                val day = today.plusDays(offset.toLong())
                                val selected = offset == state.selectedDayOffset
                                val count = state.eventCountsByDay[day.toEpochDay()] ?: 0
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { viewModel.selectDayOffset(offset) }.padding(vertical = 4.dp)
                                ) {
                                    Text(day.dayOfWeek.getDisplayName(TextStyle.SHORT, locale), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 1)
                                    Box(
                                        modifier = Modifier.size(30.dp).clip(CircleShape).background(if (selected) colors.primaryEmerald else colors.surfaceCard).border(if (selected) 1.2.dp else 0.dp, colors.inkOutline, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(day.dayOfMonth.toString(), style = MaterialTheme.typography.labelMedium, color = if (selected) colors.onPrimaryEmerald else colors.textPrimary)
                                    }
                                    Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(if (count > 0) colors.primaryEmerald else androidx.compose.ui.graphics.Color.Transparent))
                                }
                            }
                        }

                        // Dedicated All-Day Banner (Google Birthdays / Holidays / Full-Day Events)
                        if (allDayEvents.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.secondaryLilac.copy(alpha = 0.25f))
                                    .border(1.dp, colors.inkOutline.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(stringResource(R.string.cal_all_day_label), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.textSecondary)
                                allDayEvents.forEach { ev ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.secondaryLilac)
                                            .clickable { inspectedEvent = ev }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(ev.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = colors.onSecondaryLilac, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        Text(WateeraLabelFormatter.formatLifeArea(ev.moduleLabel, isArabic), style = MaterialTheme.typography.labelSmall, color = colors.onSecondaryLilac.copy(alpha = 0.8f))
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = colors.dividerSubtle)
                        Spacer(modifier = Modifier.height(6.dp))

                        val fajrLabel = stringResource(R.string.prayer_fajr)
                        val dhuhrLabel = stringResource(R.string.prayer_dhuhr)
                        val asrLabel = stringResource(R.string.prayer_asr)
                        val maghribLabel = stringResource(R.string.prayer_maghrib)
                        val ishaLabel = stringResource(R.string.prayer_isha)
                        val prayerByHour = remember(selectedDate, prefs.religion, prefs.prayerCityId, prefs.prayerAuthorityId, prefs.hanafiAsr, fajrLabel) {
                            if (prefs.religion != "OTHER" && prefs.religion != "SKIPPED") {
                                val city = PrayerTimeCalculator.cityById(prefs.prayerCityId)
                                val auth = PrayerTimeCalculator.authorityById(prefs.prayerAuthorityId)
                                val sch = PrayerTimeCalculator.calculate(selectedDate, city, auth, prefs.hanafiAsr)
                                val fmt = DateTimeFormatter.ofPattern("hh:mm a")
                                listOf(
                                    fajrLabel to sch.fajr,
                                    dhuhrLabel to sch.dhuhr,
                                    asrLabel to sch.asr,
                                    maghribLabel to sch.maghrib,
                                    ishaLabel to sch.isha
                                ).associate { (name, t) -> t.hour to "$name · ${t.format(fmt)}" }
                            } else emptyMap()
                        }

                        val hours = if (state.viewMode == CalendarViewMode.DAY) (5..23).toList() else (7..22).toList()
                        hours.forEach { hour ->
                            val hourSlots = timedEvents.filter { it.startHour == hour }
                            val prayerAnchor = prayerByHour[hour]
                            val isNowHour = isSelectedToday && hour == currentHourNow
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = hourHeight)
                                    .clickable {
                                        if (hourSlots.isEmpty()) {
                                            evHour = hour
                                            evMinute = 0
                                            evAllDay = false
                                            showAddEvent = true
                                        }
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    DomainCalculators.formatHourLabel(hour, isArabic),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isNowHour) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isNowHour) colors.primaryEmerald else colors.textSecondary,
                                    modifier = Modifier.width(52.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .size(if (isNowHour) 10.dp else if (hourSlots.isNotEmpty() || prayerAnchor != null) 8.dp else 5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isNowHour -> colors.dangerMuted
                                                hourSlots.isNotEmpty() -> colors.primaryEmerald
                                                prayerAnchor != null -> colors.onSecondaryLilac
                                                else -> colors.dividerSubtle
                                            }
                                        )
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (isNowHour) {
                                        HorizontalDivider(thickness = 1.6.dp, color = colors.dangerMuted.copy(alpha = 0.75f))
                                    }
                                    if (hourSlots.isNotEmpty()) {
                                        hourSlots.forEach { slot ->
                                            val (bg, fg) = when (slot.toneIndex % 3) {
                                                0 -> colors.primaryEmerald to colors.onPrimaryEmerald
                                                1 -> colors.secondaryLilac to colors.onSecondaryLilac
                                                else -> colors.tertiaryLime to colors.onTertiaryLime
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(bg)
                                                    .border(1.2.dp, colors.inkOutline, RoundedCornerShape(12.dp))
                                                    .clickable { inspectedEvent = slot }
                                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                            ) {
                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(slot.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    if (state.zoomScale >= 1.15f) {
                                                        Text(
                                                            "${slot.timeDisplay}${if (slot.location.isNotBlank()) " · ${slot.location}" else ""}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = fg.copy(alpha = 0.85f),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (prayerAnchor != null) {
                                        Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(colors.secondaryLilac.copy(alpha = 0.30f)).padding(horizontal = 10.dp, vertical = 5.dp)) {
                                            Text(prayerAnchor, style = MaterialTheme.typography.labelSmall, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    if (hourSlots.isEmpty() && prayerAnchor == null && !isNowHour) {
                                        HorizontalDivider(color = colors.dividerSubtle)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ===================== DATE-GROUPED AGENDA & UPCOMING SCHEDULE =====================
        item {
            val listToShow = if (state.viewMode == CalendarViewMode.AGENDA) state.events else dayEvents
            val groupedByDate = remember(listToShow) { listToShow.groupBy { it.epochDay }.toSortedMap() }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.upcoming_schedule), style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                WateeraPillButton("+ ${stringResource(R.string.add_event_title)}", { showAddEvent = true }, filled = false)
            }
            Spacer(modifier = Modifier.height(8.dp))
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (listToShow.isEmpty()) {
                        Text(stringResource(R.string.no_events_for_day), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    } else {
                        groupedByDate.forEach { (epochDay, eventsForDate) ->
                            val dateObj = LocalDate.ofEpochDay(epochDay)
                            val headerLabel = DomainCalculators.formatDualDate(dateObj, isArabic, prefs.dualHijriCalendar)
                            Surface(
                                onClick = {
                                    viewModel.selectDayOffset(ChronoUnit.DAYS.between(today, dateObj).toInt())
                                    viewModel.selectViewMode(CalendarViewMode.DAY)
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = colors.surfaceMintTint
                            ) {
                                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(headerLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colors.primaryEmerald)
                                    Text("${eventsForDate.size}", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                }
                            }
                            eventsForDate.forEachIndexed { idx, event ->
                                val dotColor = when (event.toneIndex % 3) { 0 -> colors.primaryEmerald; 1 -> colors.onSecondaryLilac; else -> colors.onTertiaryLime }
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { inspectedEvent = event }.padding(vertical = 6.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(dotColor).border(1.dp, colors.inkOutline, CircleShape))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(event.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                                        Text(
                                            "${WateeraLabelFormatter.formatLifeArea(event.moduleLabel, isArabic)} · ${event.timeDisplay}${if (event.location.isNotBlank()) " · ${event.location}" else ""}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                    IconButton(onClick = { viewModel.deleteEvent(event.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = colors.dangerMuted)
                                    }
                                }
                                if (idx < eventsForDate.lastIndex) HorizontalDivider(color = colors.dividerSubtle)
                            }
                        }
                    }
                }
            }
        }

        // Tasks Due on Selected Day (Time-blocking bridge)
        if (state.dayTasks.isNotEmpty()) {
            item { WateeraSectionHeader(stringResource(R.string.tasks_due_day), state.dayTasks.size) }
            items(state.dayTasks, key = { it.id }) { task ->
                WateeraOutlinedCard(cornerRadius = 16.dp, shadowOffset = 2.dp, onClick = { onTaskClick(task.id) }) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(task.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text("${WateeraLabelFormatter.formatLifeArea(task.lifeArea, isArabic)} · ${WateeraLabelFormatter.formatPriority(task.priority, isArabic)}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        WateeraPillBadge(WateeraLabelFormatter.formatStatus(task.status, isArabic), colors.secondaryLilac, colors.onSecondaryLilac)
                    }
                }
            }
        }
    }
}


@Composable
private fun WateeraHabitsMatrixCard(
    habits: List<com.wateera.app.data.local.HabitEntity>,
    logsByHabitId: Map<String, Set<Long>>,
    isArabic: Boolean,
    onToggleOnDate: (String, Long) -> Unit
) {
    val colors = WateeraTheme.colors
    val today = rememberCurrentLocalDate()
    val todayEpoch = today.toEpochDay()
    val days = remember(today) { (0..13).map { today.minusDays(it.toLong()) } }

    WateeraOutlinedCard(cornerRadius = 18.dp) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.cal_habits_matrix_hint),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
            if (habits.isEmpty()) {
                Text(
                    text = stringResource(R.string.cal_habits_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                Row(modifier = Modifier.fillMaxWidth()) {
                    // Fixed habit title column
                    Column(modifier = Modifier.width(120.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Spacer(modifier = Modifier.height(32.dp))
                        habits.forEach { habit ->
                            Box(modifier = Modifier.height(34.dp), contentAlignment = Alignment.CenterStart) {
                                Text(
                                    text = habit.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    // Horizontally scrollable 14-day check matrix
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        days.forEach { d ->
                            val ep = d.toEpochDay()
                            val isToday = ep == todayEpoch
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.width(34.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text(
                                        text = "${d.dayOfMonth}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Medium,
                                        color = if (isToday) colors.primaryEmerald else colors.textPrimary
                                    )
                                    Text(
                                        text = if (isArabic) {
                                            when (d.dayOfWeek.value) {
                                                1 -> "ن"; 2 -> "ث"; 3 -> "ر"; 4 -> "خ"; 5 -> "ج"; 6 -> "س"; else -> "ح"
                                            }
                                        } else d.dayOfWeek.name.take(2),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary
                                    )
                                }
                                habits.forEach { habit ->
                                    val done = logsByHabitId[habit.id]?.contains(ep) == true
                                    Surface(
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (done) colors.primaryEmerald else colors.canvasBg,
                                        border = BorderStroke(1.dp, if (isToday) colors.primaryEmerald else colors.dividerSubtle),
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clickable { onToggleOnDate(habit.id, ep) }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (done) {
                                                Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.onPrimaryEmerald, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
