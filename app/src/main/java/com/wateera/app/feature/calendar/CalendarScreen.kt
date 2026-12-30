package com.wateera.app.feature.calendar

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wateera.app.R
import com.wateera.app.core.designsystem.*
import com.wateera.app.domain.engine.DomainCalculators
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun CalendarScreen(
    isArabic: Boolean,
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
    var evHour by remember { mutableStateOf("10") }

    if (showAddEvent) {
        AlertDialog(
            onDismissRequest = { showAddEvent = false },
            title = { Text(stringResource(R.string.add_event_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(evTitle, { evTitle = it }, label = { Text(stringResource(R.string.field_item_title)) }, singleLine = true)
                    OutlinedTextField(evLoc, { evLoc = it }, label = { Text(stringResource(R.string.field_location)) }, singleLine = true)
                    OutlinedTextField(evHour, { evHour = it.filter(Char::isDigit) }, label = { Text(stringResource(R.string.event_hour_hint)) }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.addEvent(evTitle, evLoc, evHour.toIntOrNull() ?: 10)
                    evTitle = ""; evLoc = ""; showAddEvent = false
                }) { Text(stringResource(R.string.action_save_capture)) }
            },
            dismissButton = { TextButton({ showAddEvent = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.canvasBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { WateeraScreenHeader(stringResource(R.string.nav_calendar), onSearchClick = { showAddEvent = true }, onNotificationClick = { showAddEvent = true }) }

        if (nextEvent != null) {
            val hasConflict = state.conflictingIds.contains(nextEvent.id)
            item {
                WateeraOutlinedCard(containerColor = colors.surfaceMintTint, cornerRadius = 20.dp) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                WateeraPillBadge(stringResource(R.string.next_event))
                                if (hasConflict) WateeraPillBadge(stringResource(R.string.conflict_warning), colors.dangerMuted, colors.onPrimaryEmerald, bordered = false)
                            }
                            Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(colors.primaryEmerald).border(1.2.dp, colors.inkOutline, CircleShape), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Alarm, null, tint = colors.onPrimaryEmerald, modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(nextEvent.title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        Text(nextEvent.location, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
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

        item {
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        offsets.forEach { offset ->
                            val day = today.plusDays(offset.toLong())
                            val selected = offset == state.selectedDayOffset
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { viewModel.selectDayOffset(offset) }.padding(4.dp)
                            ) {
                                Text(day.dayOfWeek.getDisplayName(TextStyle.SHORT, locale), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                Box(modifier = Modifier.size(30.dp).clip(CircleShape).background(if (selected) colors.primaryEmerald else colors.surfaceCard).border(if (selected) 1.2.dp else 0.dp, colors.inkOutline, CircleShape), contentAlignment = Alignment.Center) {
                                    Text(day.dayOfMonth.toString(), style = MaterialTheme.typography.labelMedium, color = if (selected) colors.onPrimaryEmerald else colors.textPrimary)
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = colors.dividerSubtle)
                    Spacer(modifier = Modifier.height(8.dp))
                    listOf(9, 10, 11, 14, 16).forEach { hour ->
                        val slot = dayEvents.firstOrNull { it.startHour == hour }
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(DomainCalculators.formatHourLabel(hour, isArabic), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, modifier = Modifier.width(50.dp))
                            if (slot != null) {
                                val (bg, fg) = when (slot.toneIndex % 3) { 0 -> colors.primaryEmerald to colors.onPrimaryEmerald; 1 -> colors.secondaryLilac to colors.onSecondaryLilac; else -> colors.tertiaryLime to colors.onTertiaryLime }
                                Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(bg).border(1.2.dp, colors.inkOutline, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(slot.title, style = MaterialTheme.typography.labelMedium, color = fg)
                                }
                            } else {
                                HorizontalDivider(modifier = Modifier.weight(1f), color = colors.dividerSubtle)
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.upcoming_schedule), style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                WateeraPillButton("+ ${stringResource(R.string.add_event_title)}", { showAddEvent = true }, filled = false)
            }
            Spacer(modifier = Modifier.height(8.dp))
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp)) {
                    if (dayEvents.isEmpty()) {
                        Text(stringResource(R.string.no_events_for_day), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    } else {
                        dayEvents.forEachIndexed { idx, event ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(event.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                                    Text(event.timeDisplay, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                                IconButton(onClick = { viewModel.deleteEvent(event.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = colors.dangerMuted)
                                }
                            }
                            if (idx < dayEvents.lastIndex) HorizontalDivider(color = colors.dividerSubtle)
                        }
                    }
                }
            }
        }
    }
}
