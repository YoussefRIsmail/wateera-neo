package com.wateera.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wateera.app.R
import com.wateera.app.core.database.HabitEntity
import com.wateera.app.core.database.TaskEntity
import com.wateera.app.core.designsystem.*
import com.wateera.app.core.util.DomainCalculators
import com.wateera.app.ui.viewmodel.WateeraUiState
import java.time.LocalDate

@Composable
fun TodayScreen(
    state: WateeraUiState,
    onSearchChange: (String) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onTaskClick: (String) -> Unit,
    onToggleHabit: (HabitEntity) -> Unit,
    onOpenQuickCapture: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenLifeHub: () -> Unit
) {
    val colors = WateeraTheme.colors
    val isArabic = state.prefs.languageCode == "ar"
    val formattedDate = remember(isArabic, state.prefs.dualHijriCalendar) {
        DomainCalculators.formatDualDate(LocalDate.now(), isArabic, state.prefs.dualHijriCalendar)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Greeting Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(colors.secondaryLilac)
                            .border(1.4.dp, colors.inkOutline, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = colors.onSecondaryLilac)
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.good_morning),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        Text(
                            text = state.prefs.userName,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WateeraIconCircleButton(Icons.Rounded.Apps, stringResource(R.string.life_hub), onOpenLifeHub)
                    WateeraIconCircleButton(Icons.Rounded.Add, stringResource(R.string.quick_capture), onOpenQuickCapture)
                }
            }
        }

        // Dual Gregorian + Hijri Date Pill
        item {
            WateeraPillBadge(
                text = formattedDate,
                containerColor = colors.surfaceCard,
                contentColor = colors.textSecondary
            )
        }

        // Daily Momentum Hero Card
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
                        WateeraPillBadge(text = stringResource(R.string.daily_momentum))
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(colors.primaryEmerald)
                                .border(1.2.dp, colors.inkOutline, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = colors.onPrimaryEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(
                            R.string.momentum_headline,
                            state.onTrackDailyItems,
                            state.totalDailyItems.coerceAtLeast(1)
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.streak_active, state.bestActiveStreak),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WateeraPillButton(
                            text = stringResource(R.string.review_day),
                            onClick = onOpenInsights,
                            showArrow = true
                        )
                        WateeraPillButton(
                            text = stringResource(R.string.life_hub),
                            onClick = onOpenLifeHub,
                            filled = false
                        )
                    }
                }
            }
        }

        // Search & Quick Capture Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchChange,
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = CircleShape,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.primaryEmerald)
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.surfaceCard,
                        unfocusedContainerColor = colors.surfaceCard,
                        focusedBorderColor = colors.inkOutline,
                        unfocusedBorderColor = colors.inkOutline
                    )
                )
                Surface(
                    onClick = onOpenQuickCapture,
                    modifier = Modifier.size(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = colors.primaryEmerald,
                    border = BorderStroke(1.4.dp, colors.inkOutline)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.quick_capture), tint = colors.onPrimaryEmerald)
                    }
                }
            }
        }

        // Today Priorities
        item {
            WateeraSectionHeader(
                title = stringResource(R.string.today_priorities),
                countBadge = state.filteredTasks.size,
                actionText = stringResource(R.string.see_all),
                onActionClick = onOpenQuickCapture
            )
        }

        items(state.filteredTasks.take(6), key = { it.id }) { task ->
            WateeraOutlinedCard(
                cornerRadius = 16.dp,
                shadowOffset = 2.dp,
                onClick = { onTaskClick(task.id) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Checkbox(
                        checked = task.isCompleted,
                        onCheckedChange = { onToggleTask(task) },
                        colors = CheckboxDefaults.colors(checkedColor = colors.primaryEmerald)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null
                        )
                        Text(
                            text = buildString {
                                append(task.lifeArea)
                                if (task.dueTimeLabel.isNotBlank()) append(" · ${task.dueTimeLabel}")
                                else append(" · ${task.priority}")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.textSecondary
                    )
                }
            }
        }

        // Active Habits
        item {
            Spacer(modifier = Modifier.height(4.dp))
            WateeraSectionHeader(
                title = stringResource(R.string.active_habits),
                countBadge = state.habits.size,
                actionText = stringResource(R.string.manage),
                onActionClick = onOpenInsights
            )
        }

        items(state.habits, key = { it.id }) { habit ->
            val (tileBg, tileTint, tileIcon) = when (habit.toneIndex % 3) {
                0 -> Triple(colors.primaryEmerald, colors.onPrimaryEmerald, Icons.Rounded.Timer)
                1 -> Triple(colors.secondaryLilac, colors.onSecondaryLilac, Icons.Rounded.MenuBook)
                else -> Triple(colors.tertiaryLime, colors.onTertiaryLime, Icons.Rounded.DirectionsWalk)
            }
            val doneToday = habit.completedTodayEpochDay == state.todayEpochDay
            WateeraOutlinedCard(
                cornerRadius = 16.dp,
                shadowOffset = 2.dp,
                containerColor = if (doneToday) colors.surfaceMintTint else colors.surfaceCard,
                onClick = { onToggleHabit(habit) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    WateeraColoredIconTile(icon = tileIcon, containerColor = tileBg, iconTint = tileTint)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = habit.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.habit_meta_format, habit.weeklyTargetDays, habit.currentStreak),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    Icon(
                        imageVector = if (doneToday) Icons.Rounded.CheckCircle else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = if (doneToday) colors.primaryEmerald else colors.textSecondary
                    )
                }
            }
        }
    }
}
