package com.wateera.app.feature.insights

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wateera.app.R
import com.wateera.app.core.designsystem.*
import com.wateera.app.feature.WateeraUiState

@Composable
fun InsightsScreen(
    state: WateeraUiState,
    onSelectTimeRange: (Int) -> Unit
) {
    val colors = WateeraTheme.colors
    val ranges = listOf(stringResource(R.string.this_week), stringResource(R.string.this_month), stringResource(R.string.this_year))

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.canvasBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            WateeraScreenHeader(stringResource(R.string.nav_insights), onSearchClick = {}, onNotificationClick = {})
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ranges.forEachIndexed { idx, label ->
                    val selected = state.selectedTimeRange == idx
                    Surface(
                        onClick = { onSelectTimeRange(idx) },
                        shape = CircleShape,
                        color = if (selected) colors.primaryEmerald else colors.surfaceCard,
                        border = BorderStroke(1.3.dp, colors.inkOutline)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) colors.onPrimaryEmerald else colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WateeraOutlinedCard(modifier = Modifier.weight(1f), containerColor = colors.primaryEmerald, cornerRadius = 18.dp) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocalFireDepartment, null, tint = colors.onPrimaryEmerald)
                            WateeraPillBadge("${state.completedHabitsTodayCount}/${state.habitsWithStats.size.coerceAtLeast(1)}", colors.tertiaryLime, colors.onTertiaryLime)
                        }
                        Text(stringResource(R.string.habit_streak), style = MaterialTheme.typography.bodySmall, color = colors.onPrimaryEmerald.copy(alpha = 0.85f))
                        Text(stringResource(R.string.days_count, state.bestActiveStreak), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = colors.onPrimaryEmerald)
                        Text(stringResource(R.string.vs_last_month), style = MaterialTheme.typography.bodySmall, color = colors.onPrimaryEmerald.copy(alpha = 0.75f))
                        MiniSparkline(state.weeklyHabitSeries, colors.tertiaryLime)
                    }
                }
                WateeraOutlinedCard(modifier = Modifier.weight(1f), containerColor = colors.secondaryLilac, cornerRadius = 18.dp) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Bolt, null, tint = colors.onSecondaryLilac)
                            WateeraPillBadge("${state.completedTasksCount}/${state.tasks.size.coerceAtLeast(1)}", colors.tertiaryLime, colors.onTertiaryLime)
                        }
                        Text(stringResource(R.string.task_completion), style = MaterialTheme.typography.bodySmall, color = colors.onSecondaryLilac)
                        Text("${state.taskCompletionPercent}%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = colors.onSecondaryLilac)
                        Text(stringResource(R.string.vs_last_week), style = MaterialTheme.typography.bodySmall, color = colors.onSecondaryLilac.copy(alpha = 0.75f))
                        MiniSparkline(state.weeklyTaskSeries, colors.onSecondaryLilac)
                    }
                }
            }
        }

        item {
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.weekly_productivity_balance), style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    MultiSeriesChart(
                        emerald = state.weeklyTaskSeries,
                        lilac = state.weeklyHabitSeries,
                        lime = listOf(0.20f, 0.25f, 0.30f, 0.28f, 0.35f, 0.40f, 0.38f),
                        emeraldColor = colors.primaryEmerald,
                        lilacColor = colors.onSecondaryLilac,
                        limeColor = colors.onTertiaryLime
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WateeraPillBadge(stringResource(R.string.deep_work), colors.surfaceMintTint, colors.primaryEmerald)
                        WateeraPillBadge(stringResource(R.string.routine), colors.secondaryLilac, colors.onSecondaryLilac)
                        WateeraPillBadge(stringResource(R.string.rest), colors.tertiaryLime, colors.onTertiaryLime)
                    }
                }
            }
        }

        item {
            Text(stringResource(R.string.active_habits_routines), style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Spacer(modifier = Modifier.height(8.dp))
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp)) {
                    state.habitsWithStats.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.habit.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text(item.habit.category, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(stringResource(R.string.days_streak_label, item.currentStreak), style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                                Text(stringResource(R.string.target_days_label, item.habit.targetDays), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                        }
                        if (idx < state.habitsWithStats.lastIndex) HorizontalDivider(color = colors.dividerSubtle)
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniSparkline(points: List<Float>, lineColor: Color) {
    Canvas(modifier = Modifier.fillMaxWidth().height(26.dp)) {
        if (points.size < 2) return@Canvas
        val stepX = size.width / (points.size - 1)
        val path = Path().apply {
            points.forEachIndexed { i, v ->
                val x = i * stepX
                val y = size.height * (1f - v.coerceIn(0.05f, 0.95f))
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        drawPath(path, color = lineColor, style = Stroke(width = 4f, cap = StrokeCap.Round))
    }
}

@Composable
private fun MultiSeriesChart(
    emerald: List<Float>,
    lilac: List<Float>,
    lime: List<Float>,
    emeraldColor: Color,
    lilacColor: Color,
    limeColor: Color
) {
    Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
        fun drawSeries(values: List<Float>, color: Color) {
            if (values.size < 2) return
            val stepX = size.width / (values.size - 1)
            val path = Path().apply {
                values.forEachIndexed { i, v ->
                    val x = i * stepX
                    val y = size.height * (1f - v.coerceIn(0.05f, 0.95f))
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
            }
            drawPath(path, color = color, style = Stroke(width = 5f, cap = StrokeCap.Round))
        }
        drawSeries(lime, limeColor)
        drawSeries(lilac, lilacColor)
        drawSeries(emerald, emeraldColor)
        val peakIdx = emerald.indices.maxByOrNull { emerald[it] } ?: 0
        val peakX = (size.width / (emerald.size - 1).coerceAtLeast(1)) * peakIdx
        val peakY = size.height * (1f - emerald[peakIdx])
        drawCircle(color = emeraldColor, radius = 9f, center = Offset(peakX, peakY))
    }
}
