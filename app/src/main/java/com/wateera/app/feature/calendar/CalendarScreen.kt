package com.wateera.app.feature.calendar

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wateera.app.R
import com.wateera.app.core.designsystem.*
import com.wateera.app.core.prayer.PrayerTimeCalculator
import com.wateera.app.data.local.UserPrefs
import com.wateera.app.domain.engine.DomainCalculators
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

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
    val context = LocalContext.current
    val locale = if (isArabic) Locale("ar") else Locale.ENGLISH
    val today = remember { LocalDate.now() }
    val offsets = remember { (-2..4).toList() }
    val dayEvents = state.dayEvents
    val nextEvent = dayEvents.firstOrNull() ?: state.events.firstOrNull()

    var showAddEvent by remember { mutableStateOf(false) }
    var evTitle by remember { mutableStateOf("") }
    var evLoc by remember { mutableStateOf("") }
    var evArea by remember { mutableStateOf("Work") }
    var evHour by remember { mutableStateOf("10") }

    if (showAddEvent) {
        AlertDialog(
            onDismissRequest = { showAddEvent = false },
            title = { Text(stringResource(R.string.add_event_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(evTitle, { evTitle = it }, label = { Text(stringResource(R.string.field_item_title)) }, singleLine = true)
                    OutlinedTextField(evLoc, { evLoc = it }, label = { Text(stringResource(R.string.field_location)) }, singleLine = true)
                    OutlinedTextField(evArea, { evArea = it }, label = { Text(stringResource(R.string.field_life_area)) }, singleLine = true)
                    OutlinedTextField(evHour, { evHour = it.filter(Char::isDigit) }, label = { Text(stringResource(R.string.event_hour_hint)) }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.addEvent(evTitle, evLoc, evArea, evHour.toIntOrNull() ?: 10)
                    evTitle = ""; evLoc = ""; showAddEvent = false
                }) { Text(stringResource(R.string.action_save_capture)) }
            },
            dismissButton = { TextButton({ showAddEvent = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.canvasBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { WateeraScreenHeader(stringResource(R.string.nav_plan), onSearchClick = onOpenSearch, onNotificationClick = onOpenNotifications) }

        // View Mode Switcher (Day / Week / Month / Agenda per Section 6.3)
        item {
            val modes = listOf(
                CalendarViewMode.DAY to R.string.cal_view_day,
                CalendarViewMode.WEEK to R.string.cal_view_week,
                CalendarViewMode.MONTH to R.string.cal_view_month,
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

        // Screenshot 1 NEXT EVENT Hero Card
        if (nextEvent != null) {
            val hasConflict = state.conflictingIds.contains(nextEvent.id)
            item {
                WateeraOutlinedCard(containerColor = colors.surfaceMintTint, cornerRadius = 20.dp) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            val nowTime = LocalTime.now()
                            val countdownLabel = remember(nextEvent.id, nextEvent.startHour, nextEvent.epochDay, isArabic) {
                                val todayEpoch = LocalDate.now().toEpochDay()
                                if (nextEvent.epochDay > todayEpoch) {
                                    val days = (nextEvent.epochDay - todayEpoch).toInt()
                                    if (isArabic) "بعد $days يوم" else "In ${days}d"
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
                        Text("${WateeraLabelFormatter.formatLifeArea(nextEvent.moduleLabel, isArabic)} · ${nextEvent.location}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        WateeraPillBadge(nextEvent.timeDisplay, colors.secondaryLilac, colors.onSecondaryLilac)
                        WateeraPillButton(stringResource(R.string.open_event_action), {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "${nextEvent.title}\n${nextEvent.timeDisplay}\n${nextEvent.location}")
                            }
                            context.startActivity(Intent.createChooser(share, nextEvent.title))
                        }, showArrow = true)
                    }
                }
            }
        }

        // MONTH VIEW GRID
        if (state.viewMode == CalendarViewMode.MONTH) {
            item {
                val ym = YearMonth.from(today.plusDays(state.selectedDayOffset.toLong()))
                val daysInMonth = ym.lengthOfMonth()
                val firstDayOfMonth = ym.atDay(1)
                val selectedDate = today.plusDays(state.selectedDayOffset.toLong())
                WateeraOutlinedCard(cornerRadius = 18.dp) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "${ym.month.getDisplayName(TextStyle.FULL, locale)} ${ym.year}",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        val weeks = (1..daysInMonth).chunked(7)
                        weeks.forEach { week ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                week.forEach { dayNum ->
                                    val date = ym.atDay(dayNum)
                                    val isSel = date == selectedDate
                                    val hasItems = state.eventDays.contains(date.toEpochDay())
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable {
                                            val diff = ChronoUnit.DAYS.between(today, date).toInt()
                                            viewModel.selectDayOffset(diff)
                                        }.padding(vertical = 4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.size(30.dp).clip(CircleShape).background(if (isSel) colors.primaryEmerald else colors.surfaceCard).border(if (isSel) 1.2.dp else 0.dp, colors.inkOutline, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) { Text(dayNum.toString(), style = MaterialTheme.typography.labelMedium, color = if (isSel) colors.onPrimaryEmerald else colors.textPrimary) }
                                        Spacer(Modifier.height(2.dp))
                                        Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(if (hasItems) colors.primaryEmerald else colors.surfaceCard))
                                    }
                                }
                                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }

        // DAY / WEEK TIME-BLOCK GRID (matching Screenshot 1)
        if (state.viewMode == CalendarViewMode.DAY || state.viewMode == CalendarViewMode.WEEK) {
            item {
                WateeraOutlinedCard(cornerRadius = 18.dp) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            offsets.forEach { offset ->
                                val day = today.plusDays(offset.toLong())
                                val selected = offset == state.selectedDayOffset
                                val hasItems = state.eventDays.contains(day.toEpochDay())
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { viewModel.selectDayOffset(offset) }.padding(4.dp)
                                ) {
                                    Text(day.dayOfWeek.getDisplayName(TextStyle.SHORT, locale), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                    Box(modifier = Modifier.size(30.dp).clip(CircleShape).background(if (selected) colors.primaryEmerald else colors.surfaceCard).border(if (selected) 1.2.dp else 0.dp, colors.inkOutline, CircleShape), contentAlignment = Alignment.Center) {
                                        Text(day.dayOfMonth.toString(), style = MaterialTheme.typography.labelMedium, color = if (selected) colors.onPrimaryEmerald else colors.textPrimary)
                                    }
                                    Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(if (hasItems) colors.primaryEmerald else colors.surfaceCard))
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = colors.dividerSubtle)
                        Spacer(modifier = Modifier.height(6.dp))
                        val selectedDayDate = today.plusDays(state.selectedDayOffset.toLong())
                        val prayerByHour = remember(selectedDayDate, prefs.religion, prefs.prayerCityId, prefs.prayerAuthorityId, prefs.hanafiAsr, isArabic) {
                            if (prefs.religion == "MUSLIM") {
                                val city = PrayerTimeCalculator.cityById(prefs.prayerCityId)
                                val auth = PrayerTimeCalculator.authorityById(prefs.prayerAuthorityId)
                                val sch = PrayerTimeCalculator.calculate(selectedDayDate, city, auth, prefs.hanafiAsr)
                                val fmt = java.time.format.DateTimeFormatter.ofPattern("hh:mm a")
                                listOf(
                                    (if (isArabic) "الفجر" else "Fajr") to sch.fajr,
                                    (if (isArabic) "الظهر" else "Dhuhr") to sch.dhuhr,
                                    (if (isArabic) "العصر" else "Asr") to sch.asr,
                                    (if (isArabic) "المغرب" else "Maghrib") to sch.maghrib,
                                    (if (isArabic) "العشاء" else "Isha") to sch.isha
                                ).associate { (name, t) -> t.hour to "$name · ${t.format(fmt)}" }
                            } else emptyMap()
                        }
                        val hours = if (state.viewMode == CalendarViewMode.DAY) (5..22).toList() else listOf(8, 9, 10, 11, 13, 15, 17, 19)
                        hours.forEach { hour ->
                            val slot = dayEvents.firstOrNull { it.startHour == hour }
                            val prayerAnchor = prayerByHour[hour]
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    if (slot == null) { evHour = hour.toString(); showAddEvent = true }
                                }.padding(vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(DomainCalculators.formatHourLabel(hour, isArabic), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, modifier = Modifier.width(52.dp))
                                Box(
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .size(if (slot != null || prayerAnchor != null) 9.dp else 5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                slot != null -> colors.primaryEmerald
                                                prayerAnchor != null -> colors.onSecondaryLilac
                                                else -> colors.dividerSubtle
                                            }
                                        )
                                )
                                if (slot != null) {
                                    val (bg, fg) = when (slot.toneIndex % 3) { 0 -> colors.primaryEmerald to colors.onPrimaryEmerald; 1 -> colors.secondaryLilac to colors.onSecondaryLilac; else -> colors.tertiaryLime to colors.onTertiaryLime }
                                    Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(bg).border(1.2.dp, colors.inkOutline, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 8.dp)) {
                                        Text("${slot.title} · ${slot.location}", style = MaterialTheme.typography.labelMedium, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                } else if (prayerAnchor != null) {
                                    Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(colors.secondaryLilac.copy(alpha = 0.35f)).padding(horizontal = 10.dp, vertical = 5.dp)) {
                                        Text(prayerAnchor, style = MaterialTheme.typography.labelSmall, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                } else {
                                    HorizontalDivider(modifier = Modifier.weight(1f), color = colors.dividerSubtle)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Upcoming Schedule Card (matching Screenshot 1 colored status dots)
        item {
            val listToShow = if (state.viewMode == CalendarViewMode.AGENDA) state.events else dayEvents
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.upcoming_schedule), style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                WateeraPillButton("+ ${stringResource(R.string.add_event_title)}", { showAddEvent = true }, filled = false)
            }
            Spacer(modifier = Modifier.height(8.dp))
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp)) {
                    if (listToShow.isEmpty()) {
                        Text(stringResource(R.string.no_events_for_day), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    } else {
                        listToShow.forEachIndexed { idx, event ->
                            val dotColor = when (event.toneIndex % 3) { 0 -> colors.primaryEmerald; 1 -> colors.onSecondaryLilac; else -> colors.onTertiaryLime }
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(dotColor).border(1.dp, colors.inkOutline, CircleShape))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(event.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                                    Text("${WateeraLabelFormatter.formatLifeArea(event.moduleLabel, isArabic)} · ${event.timeDisplay} · ${event.location}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                                IconButton(onClick = { viewModel.deleteEvent(event.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = colors.dangerMuted)
                                }
                            }
                            if (idx < listToShow.lastIndex) HorizontalDivider(color = colors.dividerSubtle)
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
