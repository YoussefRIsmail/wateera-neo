package com.wateera.app.feature.insights

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.AcUnit
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Share
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wateera.app.R
import com.wateera.app.core.designsystem.*
import com.wateera.app.data.local.UserPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun InsightsScreen(prefs: UserPrefs = UserPrefs(), onToggleStreakFreeze: (Boolean) -> Unit = {}, onOpenSearch: () -> Unit = {}, onOpenNotifications: () -> Unit = {}, viewModel: InsightsViewModel = hiltViewModel()) {
    var showAnnualGrid by remember { mutableStateOf(false) }
    var showAchievementCard by remember { mutableStateOf(false) }
    var exportingPoster by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = WateeraTheme.colors
    val ranges = listOf(stringResource(R.string.this_week), stringResource(R.string.this_month), stringResource(R.string.this_year))

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { WateeraScreenHeader(stringResource(R.string.nav_insights), onSearchClick = onOpenSearch, onNotificationClick = onOpenNotifications) }

        // Month Day Progress Bar + Attention Needed Smart Banner (inspired by calm editorial analytics)
        item {
            val today = rememberCurrentLocalDate()
            val dayOfMonth = today.dayOfMonth
            val monthLength = today.lengthOfMonth()
            val monthProgress = (dayOfMonth.toFloat() / monthLength.toFloat()).coerceIn(0f, 1f)
            val weakestHabit = remember(state.habits) { state.habits.minByOrNull { it.currentStreak } }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                WateeraOutlinedCard(cornerRadius = 16.dp) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.insights_day_of_month, dayOfMonth, monthLength),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                        LinearProgressIndicator(
                            progress = { monthProgress },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                            color = colors.primaryEmerald,
                            trackColor = colors.dividerSubtle
                        )
                    }
                }
                if (weakestHabit != null && !weakestHabit.doneToday) {
                    WateeraOutlinedCard(containerColor = colors.secondaryLilac, cornerRadius = 16.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = colors.onSecondaryLilac, modifier = Modifier.size(18.dp))
                            Text(
                                text = stringResource(R.string.insights_needs_attention, weakestHabit.habit.title),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ranges.forEachIndexed { idx, label ->
                        val selected = state.selectedRange == idx
                        Surface(onClick = { viewModel.selectRange(idx) }, shape = CircleShape, color = if (selected) colors.primaryEmerald else colors.surfaceCard, border = BorderStroke(1.dp, if (selected) colors.primaryEmerald else colors.dividerSubtle)) {
                            Text(label, style = MaterialTheme.typography.labelMedium, color = if (selected) colors.onPrimaryEmerald else colors.textPrimary, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                        }
                    }
                }
                Surface(
                    onClick = { showAchievementCard = true },
                    shape = CircleShape,
                    color = colors.surfaceMintTint,
                    border = BorderStroke(1.dp, colors.dividerSubtle)
                ) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = colors.primaryEmerald, modifier = Modifier.size(16.dp))
                        Text(stringResource(R.string.insights_share_card_btn), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.primaryEmerald)
                    }
                }
            }
        }

        item {
            WateeraOutlinedCard(
                containerColor = if (state.bestStreak > 0) colors.surfaceMintTint else colors.secondaryLilac,
                cornerRadius = 16.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (state.bestStreak > 0) Icons.Rounded.LocalFireDepartment else Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = if (state.bestStreak > 0) colors.primaryEmerald else colors.onSecondaryLilac,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(if (state.bestStreak > 0) R.string.insights_msg_great else R.string.insights_msg_comeback),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (state.bestStreak > 0) colors.textPrimary else colors.onSecondaryLilac
                    )
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WateeraOutlinedCard(modifier = Modifier.weight(1f), containerColor = colors.primaryEmerald, cornerRadius = 18.dp) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocalFireDepartment, null, tint = colors.onPrimaryEmerald)
                            WateeraPillBadge("${state.completedHabitsToday}/${state.totalHabits.coerceAtLeast(1)}", colors.tertiaryLime, colors.onTertiaryLime)
                        }
                        Text(stringResource(R.string.habit_streak), style = MaterialTheme.typography.bodySmall, color = colors.onPrimaryEmerald.copy(alpha = 0.85f))
                        Text(stringResource(R.string.days_count, state.bestStreak), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = colors.onPrimaryEmerald)
                        Text(stringResource(R.string.vs_last_month), style = MaterialTheme.typography.bodySmall, color = colors.onPrimaryEmerald.copy(alpha = 0.75f))
                        MiniSparkline(state.weeklyHabitSeries, colors.tertiaryLime)
                    }
                }
                WateeraOutlinedCard(modifier = Modifier.weight(1f), containerColor = colors.secondaryLilac, cornerRadius = 18.dp) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Bolt, null, tint = colors.onSecondaryLilac)
                            WateeraPillBadge("${state.completedTasks}/${state.totalTasks.coerceAtLeast(1)}", colors.tertiaryLime, colors.onTertiaryLime)
                        }
                        Text(stringResource(R.string.task_completion), style = MaterialTheme.typography.bodySmall, color = colors.onSecondaryLilac)
                        Text("${state.taskCompletionPercent}%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = colors.onSecondaryLilac)
                        Text(stringResource(R.string.vs_last_week), style = MaterialTheme.typography.bodySmall, color = colors.onSecondaryLilac.copy(alpha = 0.75f))
                        MiniSparkline(state.weeklyTaskSeries, colors.onSecondaryLilac)
                    }
                }
            }
        }

        // Streak Freeze / Vacation Pause Mode Card
        item {
            WateeraOutlinedCard(
                containerColor = if (prefs.streakFreezeActive) colors.secondaryLilac.copy(alpha = 0.35f) else colors.surfaceCard,
                cornerRadius = 18.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier.size(40.dp).clip(CircleShape).background(colors.secondaryLilac).border(1.2.dp, colors.inkOutline, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AcUnit, null, tint = colors.onSecondaryLilac, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(stringResource(R.string.streak_freeze_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                        Text(stringResource(R.string.streak_freeze_desc), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    Switch(checked = prefs.streakFreezeActive, onCheckedChange = onToggleStreakFreeze)
                }
            }
        }

        // 28-Day & 16-Week Annual Consistency Heatmap (GitHub-style)
        item {
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.habit_heatmap_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !showAnnualGrid,
                                onClick = { showAnnualGrid = false },
                                label = { Text(stringResource(R.string.heatmap_28d_label), style = MaterialTheme.typography.labelSmall) }
                            )
                            FilterChip(
                                selected = showAnnualGrid,
                                onClick = { showAnnualGrid = true },
                                label = { Text(stringResource(R.string.heatmap_annual_label), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    if (!showAnnualGrid) {
                        state.heatmap28.chunked(7).forEach { weekRow ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                weekRow.forEach { level ->
                                    val cellColor = when (level) {
                                        0 -> colors.surfaceMintTint
                                        1 -> colors.tertiaryLime
                                        2 -> colors.secondaryLilac
                                        else -> colors.primaryEmerald
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1.4f)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(cellColor)
                                            .border(1.dp, colors.inkOutline.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                    )
                                }
                            }
                        }
                    } else {
                        // 16 weeks x 7 days horizontally scrollable matrix
                        val weeks = state.heatmap112.chunked(7)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            weeks.forEach { weekCol ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    weekCol.forEach { level ->
                                        val cellColor = when (level) {
                                            0 -> colors.surfaceMintTint
                                            1 -> colors.tertiaryLime
                                            2 -> colors.secondaryLilac
                                            else -> colors.primaryEmerald
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(cellColor)
                                                .border(0.8.dp, colors.inkOutline.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.weekly_productivity_balance), style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    MultiSeriesChart(state.weeklyTaskSeries, state.weeklyHabitSeries, state.weeklyBalanceSeries, colors.primaryEmerald, colors.onSecondaryLilac, colors.onTertiaryLime)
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
                    state.habits.forEachIndexed { idx, item ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.habit.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text(item.habit.category, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(stringResource(R.string.days_streak_label, item.currentStreak), style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                                Text(stringResource(R.string.target_days_label, item.habit.targetDays), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                        }
                        if (idx < state.habits.lastIndex) HorizontalDivider(color = colors.dividerSubtle)
                    }
                }
            }
        }
    }

    if (showAchievementCard) {
        var cardTab by remember { mutableStateOf(state.selectedRange) }
        val pct = when (cardTab) {
            0 -> state.weekCompletionPct
            1 -> state.monthCompletionPct
            else -> state.yearCompletionPct
        }
        val periodTitle = when (cardTab) {
            0 -> stringResource(R.string.insights_card_week_title)
            1 -> stringResource(R.string.insights_card_month_title)
            else -> stringResource(R.string.insights_card_year_title)
        }
        val appNameStr = stringResource(R.string.app_name)
        val completionLabel = stringResource(R.string.insights_completion_rate)
        val streakLabel = stringResource(R.string.habit_streak)
        val shareText = stringResource(
            R.string.insights_share_card_text,
            prefs.userName.ifBlank { appNameStr },
            periodTitle,
            pct,
            state.bestStreak
        )
        AlertDialog(
            onDismissRequest = { showAchievementCard = false },
            title = { Text(stringResource(R.string.insights_share_card_title), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ranges.forEachIndexed { idx, lbl ->
                            val active = cardTab == idx
                            Surface(
                                onClick = { cardTab = idx },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) colors.primaryEmerald else colors.surfaceCard,
                                border = BorderStroke(1.dp, if (active) colors.primaryEmerald else colors.dividerSubtle)
                            ) {
                                Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                    Text(lbl, style = MaterialTheme.typography.labelMedium, color = if (active) colors.onPrimaryEmerald else colors.textPrimary)
                                }
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.canvasBg,
                        border = BorderStroke(1.2.dp, colors.dividerSubtle)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("• ${stringResource(R.string.app_name)}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = colors.primaryEmerald)
                                Text(prefs.userName.ifBlank { "Wateera" }, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                            }
                            Text(periodTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
                            HorizontalDivider(color = colors.dividerSubtle)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("$pct%", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = colors.brandGold)
                                    Text(stringResource(R.string.insights_completion_rate), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("${state.bestStreak}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = colors.primaryEmerald)
                                    Text(stringResource(R.string.habit_streak), style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !exportingPoster,
                    onClick = {
                        exportingPoster = true
                        scope.launch {
                            val result = runCatching {
                                withContext(Dispatchers.Default) {
                                    renderAchievementPosterPng(
                                        context = context,
                                        appName = appNameStr,
                                        userName = prefs.userName.ifBlank { appNameStr },
                                        periodTitle = periodTitle,
                                        completionPct = pct,
                                        bestStreak = state.bestStreak,
                                        completionLabel = completionLabel,
                                        streakLabel = streakLabel,
                                        bgArgb = colors.canvasBg.toArgb(),
                                        cardArgb = colors.surfaceCard.toArgb(),
                                        primaryArgb = colors.primaryEmerald.toArgb(),
                                        goldArgb = colors.brandGold.toArgb(),
                                        textArgb = colors.textPrimary.toArgb(),
                                        subTextArgb = colors.textSecondary.toArgb(),
                                        dividerArgb = colors.dividerSubtle.toArgb()
                                    )
                                }
                            }
                            exportingPoster = false
                            result.onSuccess { posterUri ->
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "image/png"
                                    putExtra(Intent.EXTRA_STREAM, posterUri)
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                runCatching { context.startActivity(Intent.createChooser(intent, null)) }
                                    .onFailure { android.widget.Toast.makeText(context, context.getString(R.string.share_no_app), android.widget.Toast.LENGTH_SHORT).show() }
                            }.onFailure {
                                val fallback = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                runCatching { context.startActivity(Intent.createChooser(fallback, null)) }
                            }
                            showAchievementCard = false
                        }
                    }
                ) {
                    if (exportingPoster) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_share))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAchievementCard = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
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
private fun MultiSeriesChart(emerald: List<Float>, lilac: List<Float>, lime: List<Float>, emeraldColor: Color, lilacColor: Color, limeColor: Color) {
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
        drawSeries(lime, limeColor); drawSeries(lilac, lilacColor); drawSeries(emerald, emeraldColor)
        if (emerald.size >= 2) {
            val peakIdx = emerald.indices.maxByOrNull { emerald[it] } ?: 0
            drawCircle(emeraldColor, 9f, Offset((size.width / (emerald.size - 1)) * peakIdx, size.height * (1f - emerald[peakIdx])))
        }
    }
}


private fun renderAchievementPosterPng(
    context: android.content.Context,
    appName: String,
    userName: String,
    periodTitle: String,
    completionPct: Int,
    bestStreak: Int,
    completionLabel: String,
    streakLabel: String,
    bgArgb: Int,
    cardArgb: Int,
    primaryArgb: Int,
    goldArgb: Int,
    textArgb: Int,
    subTextArgb: Int,
    dividerArgb: Int
): android.net.Uri {
    val w = 1080
    val h = 1350
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp)
    c.drawColor(bgArgb)

    // Subtle dot-grid paper backdrop
    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = dividerArgb
        alpha = 90
        style = Paint.Style.FILL
    }
    var y = 42f
    while (y < h) {
        var x = 42f
        while (x < w) {
            c.drawCircle(x, y, 2.2f, dotPaint)
            x += 48f
        }
        y += 48f
    }

    // Center editorial card
    val cardRect = RectF(96f, 160f, w - 96f, h - 160f)
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = cardArgb
        style = Paint.Style.FILL
    }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = dividerArgb
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    c.drawRoundRect(cardRect, 56f, 56f, cardPaint)
    c.drawRoundRect(cardRect, 56f, 56f, borderPaint)

    // Brand header pill
    val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = primaryArgb
        textSize = 42f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = subTextArgb
        textSize = 36f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    }
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textArgb
        textSize = 68f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val metricGoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = goldArgb
        textSize = 136f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val metricPrimaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = primaryArgb
        textSize = 136f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    c.drawCircle(178f, 262f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = goldArgb })
    c.drawText(appName, 206f, 276f, brandPaint)
    c.drawText(userName, 166f, 344f, subPaint)
    c.drawText(periodTitle, 166f, 470f, titlePaint)

    val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = dividerArgb
        strokeWidth = 3f
    }
    c.drawLine(166f, 530f, w - 166f, 530f, divPaint)

    // Metric 1: Completion %
    c.drawText("$completionPct%", 166f, 710f, metricGoldPaint)
    c.drawText(completionLabel, 166f, 774f, subPaint)

    // Metric 2: Best Streak
    c.drawText("$bestStreak", 166f, 970f, metricPrimaryPaint)
    c.drawText(streakLabel, 166f, 1034f, subPaint)

    // Footer watermark
    c.drawText("Wateera Neo · Calm Productivity", 166f, h - 220f, subPaint)

    val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val outFile = File(exportDir, "wateera_achievement_${System.currentTimeMillis()}.png")
    FileOutputStream(outFile).use { fos ->
        bmp.compress(Bitmap.CompressFormat.PNG, 95, fos)
    }
    bmp.recycle()
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
}
