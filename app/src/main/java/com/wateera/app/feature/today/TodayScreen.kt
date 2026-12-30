package com.wateera.app.feature.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wateera.app.R
import com.wateera.app.core.designsystem.*
import com.wateera.app.data.local.UserPrefs
import com.wateera.app.domain.engine.DomainCalculators
import java.time.LocalDate

@Composable
fun TodayScreen(
    prefs: UserPrefs,
    onTaskClick: (String) -> Unit,
    onOpenQuickCapture: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenLifeHub: () -> Unit,
    viewModel: TodayViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = WateeraTheme.colors
    val isArabic = prefs.languageCode == "ar"
    val formattedDate = remember(isArabic, prefs.dualHijriCalendar) {
        DomainCalculators.formatDualDate(LocalDate.now(), isArabic, prefs.dualHijriCalendar)
    }
    val areas = listOf("ALL", "Work", "Personal", "Health", "Learning", "Finance")

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.canvasBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    Box(modifier = Modifier.size(42.dp).clip(CircleShape).background(colors.secondaryLilac).border(1.4.dp, colors.inkOutline, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Person, null, tint = colors.onSecondaryLilac)
                    }
                    Column {
                        Text(stringResource(R.string.good_morning), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        Text(prefs.userName, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WateeraIconCircleButton(Icons.Rounded.Apps, stringResource(R.string.life_hub), onOpenLifeHub)
                    WateeraIconCircleButton(Icons.Rounded.Add, stringResource(R.string.quick_capture), onOpenQuickCapture)
                }
            }
        }

        item { WateeraPillBadge(formattedDate, colors.surfaceCard, colors.textSecondary) }

        // Daily Momentum Hero
        item {
            WateeraOutlinedCard(containerColor = colors.surfaceMintTint, cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        WateeraPillBadge(stringResource(R.string.daily_momentum))
                        Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(colors.primaryEmerald).border(1.2.dp, colors.inkOutline, CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.EmojiEvents, null, tint = colors.onPrimaryEmerald, modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(stringResource(R.string.momentum_headline, state.completedDaily, state.totalDaily.coerceAtLeast(1)), style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Text(stringResource(R.string.streak_active, state.bestStreak), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WateeraPillButton(stringResource(R.string.review_day), onOpenInsights, showArrow = true)
                        WateeraPillButton(stringResource(R.string.life_hub), onOpenLifeHub, filled = false)
                    }
                }
            }
        }

        // Built-in Pomodoro Focus Timer Card
        item {
            WateeraOutlinedCard(containerColor = colors.surfaceCard, cornerRadius = 16.dp, shadowOffset = 2.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        WateeraColoredIconTile(Icons.Rounded.Timer, colors.secondaryLilac, colors.onSecondaryLilac, 36.dp)
                        Column {
                            Text(stringResource(R.string.focus_timer_title), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            Text(DomainCalculators.formatTimerMmSs(state.focusSecondsRemaining), style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WateeraPillButton(
                            text = if (state.focusRunning) stringResource(R.string.focus_pause) else stringResource(R.string.focus_start),
                            onClick = viewModel::toggleFocusTimer,
                            filled = true
                        )
                        WateeraIconCircleButton(Icons.Rounded.Refresh, stringResource(R.string.focus_reset), viewModel::resetFocusTimer, size = 40.dp)
                    }
                }
            }
        }

        // Search Bar
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::updateSearch,
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = CircleShape,
                    placeholder = { Text(stringResource(R.string.search_placeholder), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = colors.primaryEmerald) },
                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = colors.surfaceCard, unfocusedContainerColor = colors.surfaceCard, focusedBorderColor = colors.inkOutline, unfocusedBorderColor = colors.inkOutline)
                )
                Surface(onClick = onOpenQuickCapture, modifier = Modifier.size(50.dp), shape = RoundedCornerShape(14.dp), color = colors.primaryEmerald, border = BorderStroke(1.4.dp, colors.inkOutline)) {
                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Add, stringResource(R.string.quick_capture), tint = colors.onPrimaryEmerald) }
                }
            }
        }

        // Life Areas Filter Strip
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(areas) { area ->
                    val active = state.selectedArea == area
                    FilterChip(
                        selected = active,
                        onClick = { viewModel.selectArea(area) },
                        label = { Text(if (area == "ALL") stringResource(R.string.area_all) else area, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.primaryEmerald, selectedLabelColor = colors.onPrimaryEmerald)
                    )
                }
            }
        }

        if (state.searchQuery.isNotBlank()) {
            item { WateeraPillBadge(stringResource(R.string.search_results_title, state.globalMatchCount), colors.secondaryLilac, colors.onSecondaryLilac) }
        }

        item { WateeraSectionHeader(stringResource(R.string.today_priorities), state.filteredTasks.size, stringResource(R.string.see_all), onOpenQuickCapture) }

        items(state.filteredTasks.take(8), key = { it.id }) { task ->
            WateeraOutlinedCard(cornerRadius = 16.dp, shadowOffset = 2.dp, onClick = { onTaskClick(task.id) }) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Checkbox(checked = task.isCompleted, onCheckedChange = { viewModel.toggleTask(task) }, colors = CheckboxDefaults.colors(checkedColor = colors.primaryEmerald))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(task.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null)
                        Text("${task.lifeArea} · ${if (task.recurrenceRule != "NONE") task.recurrenceRule else task.priority}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = colors.textSecondary)
                }
            }
        }

        item { WateeraSectionHeader(stringResource(R.string.active_habits), state.habits.size, stringResource(R.string.manage), onOpenInsights) }

        items(state.habits, key = { it.habit.id }) { item ->
            val (tileBg, tileTint, tileIcon) = when (item.habit.toneIndex % 3) {
                0 -> Triple(colors.primaryEmerald, colors.onPrimaryEmerald, Icons.Rounded.Timer)
                1 -> Triple(colors.secondaryLilac, colors.onSecondaryLilac, Icons.Rounded.MenuBook)
                else -> Triple(colors.tertiaryLime, colors.onTertiaryLime, Icons.Rounded.DirectionsWalk)
            }
            WateeraOutlinedCard(cornerRadius = 16.dp, shadowOffset = 2.dp, containerColor = if (item.doneToday) colors.surfaceMintTint else colors.surfaceCard, onClick = { viewModel.toggleHabit(item.habit.id) }) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    WateeraColoredIconTile(tileIcon, tileBg, tileTint)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.habit.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(stringResource(R.string.habit_meta_format, item.habit.weeklyTargetDays, item.currentStreak), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    Icon(if (item.doneToday) Icons.Rounded.CheckCircle else Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = if (item.doneToday) colors.primaryEmerald else colors.textSecondary)
                }
            }
        }
    }
}
