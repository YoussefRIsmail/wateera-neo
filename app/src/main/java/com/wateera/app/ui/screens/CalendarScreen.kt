package com.wateera.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wateera.app.R
import com.wateera.app.core.designsystem.*
import com.wateera.app.ui.viewmodel.WateeraUiState
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun CalendarScreen(
    state: WateeraUiState,
    onOpenQuickCapture: () -> Unit
) {
    val colors = WateeraTheme.colors
    val today = remember { LocalDate.now() }
    val weekDays = remember(today) { (-2..4).map { today.plusDays(it.toLong()) } }
    val nextEvent = state.events.firstOrNull()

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
                onNotificationClick = {}
            )
        }

        // Next Event Hero Card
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
                            text = stringResource(R.string.starts_in_mins, 35),
                            containerColor = colors.secondaryLilac,
                            contentColor = colors.onSecondaryLilac
                        )
                        WateeraPillButton(
                            text = stringResource(R.string.join_meeting),
                            onClick = {},
                            showArrow = true
                        )
                    }
                }
            }
        }

        // Weekly Time-Block Grid
        item {
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        weekDays.forEach { day ->
                            val isToday = day == today
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(if (isToday) colors.primaryEmerald else colors.surfaceCard),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = day.dayOfMonth.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isToday) colors.onPrimaryEmerald else colors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = colors.dividerSubtle)
                    Spacer(modifier = Modifier.height(8.dp))
                    val hours = listOf(9, 11, 14, 16)
                    hours.forEach { hour ->
                        val slotEvent = state.events.firstOrNull { it.startHour == hour }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (hour < 12) "$hour am" else "${if (hour == 12) 12 else hour - 12} pm",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                modifier = Modifier.width(46.dp)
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
                                HorizontalDivider(
                                    modifier = Modifier.weight(1f),
                                    color = colors.dividerSubtle
                                )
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
                    state.events.forEachIndexed { idx, event ->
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
                                Text(
                                    text = event.moduleLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                                Text(
                                    text = event.timeDisplay,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                        if (idx < state.events.lastIndex) {
                            HorizontalDivider(color = colors.dividerSubtle)
                        }
                    }
                }
            }
        }
    }
}
