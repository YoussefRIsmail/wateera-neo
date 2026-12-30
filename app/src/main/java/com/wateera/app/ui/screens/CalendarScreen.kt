package com.wateera.app.ui.screens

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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wateera.app.R
import com.wateera.app.core.designsystem.*
import com.wateera.app.core.util.DomainCalculators
import com.wateera.app.ui.viewmodel.WateeraUiState
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun CalendarScreen(
    state: WateeraUiState,
    onSelectDayOffset: (Int) -> Unit,
    onOpenQuickCapture: () -> Unit
) {
    val colors = WateeraTheme.colors
    val context = LocalContext.current
    val isArabic = state.prefs.languageCode == "ar"
    val locale = if (isArabic) Locale("ar") else Locale.ENGLISH
    val today = remember { LocalDate.now() }
    val offsets = remember { (-2..4).toList() }
    val dayEvents = state.eventsForSelectedDay
    val nextEvent = dayEvents.firstOrNull() ?: state.events.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            WateeraScreenHeader(
                title = stringResource(R.string.nav_calendar),
                onSearchClick = onOpenQuickCapture,
                onNotificationClick = onOpenQuickCapture
            )
        }

        if (nextEvent != null) {
            item {
                WateeraOutlinedCard(containerColor = colors.surfaceMintTint, cornerRadius = 20.dp) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WateeraPillBadge(text = stringResource(R.string.next_event))
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(colors.primaryEmerald)
                                    .border(1.2.dp, colors.inkOutline, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Alarm, null, tint = colors.onPrimaryEmerald, modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(
                            text = nextEvent.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary
                        )
                        Text(
                            text = nextEvent.location,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        WateeraPillBadge(
                            text = nextEvent.timeDisplay,
                            containerColor = colors.secondaryLilac,
                            contentColor = colors.onSecondaryLilac
                        )
                        WateeraPillButton(
                            text = stringResource(R.string.open_event_action),
                            onClick = {
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "${nextEvent.title}\n${nextEvent.timeDisplay}\n${nextEvent.location}")
                                }
                                context.startActivity(Intent.createChooser(share, nextEvent.title))
                            },
                            showArrow = true
                        )
                    }
                }
            }
        }

        // Interactive 7-Day Time-Block Grid
        item {
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        offsets.forEach { offset ->
                            val day = today.plusDays(offset.toLong())
                            val selected = offset == state.selectedCalendarDayOffset
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectDayOffset(offset) }
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = day.dayOfWeek.getDisplayName(TextStyle.SHORT, locale),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) colors.primaryEmerald else colors.surfaceCard)
                                        .border(
                                            width = if (selected) 1.2.dp else 0.dp,
                                            color = colors.inkOutline,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = day.dayOfMonth.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) colors.onPrimaryEmerald else colors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = colors.dividerSubtle)
                    Spacer(modifier = Modifier.height(8.dp))
                    val hours = listOf(9, 10, 11, 14, 16)
                    hours.forEach { hour ->
                        val slotEvent = dayEvents.firstOrNull { it.startHour == hour }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = DomainCalculators.formatHourLabel(hour, isArabic),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                modifier = Modifier.width(50.dp)
                            )
                            if (slotEvent != null) {
                                val (bg, fg) = when (slotEvent.toneIndex % 3) {
                                    0 -> colors.primaryEmerald to colors.onPrimaryEmerald
                                    1 -> colors.secondaryLilac to colors.onSecondaryLilac
                                    else -> colors.tertiaryLime to colors.onTertiaryLime
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(bg)
                                        .border(1.2.dp, colors.inkOutline, RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = slotEvent.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = fg
                                    )
                                }
                            } else {
                                HorizontalDivider(modifier = Modifier.weight(1f), color = colors.dividerSubtle)
                            }
                        }
                    }
                }
            }
        }

        // Upcoming Schedule Card
        item {
            Text(
                text = stringResource(R.string.upcoming_schedule),
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp)) {
                    if (dayEvents.isEmpty()) {
                        Text(
                            text = stringResource(R.string.no_events_for_day),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    } else {
                        dayEvents.forEachIndexed { idx, event ->
                            val dotColor = when (event.toneIndex % 3) {
                                0 -> colors.primaryEmerald
                                1 -> colors.onSecondaryLilac
                                else -> colors.onTertiaryLime
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 5.dp)
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                        .border(1.dp, colors.inkOutline, CircleShape)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = event.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary
                                    )
                                    Text(event.moduleLabel, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                    Text(event.timeDisplay, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                            }
                            if (idx < dayEvents.lastIndex) {
                                HorizontalDivider(color = colors.dividerSubtle)
                            }
                        }
                    }
                }
            }
        }
    }
}
