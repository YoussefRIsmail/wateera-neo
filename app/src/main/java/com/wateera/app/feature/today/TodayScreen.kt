package com.wateera.app.feature.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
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
import com.wateera.app.core.prayer.PrayerTimeCalculator
import com.wateera.app.data.local.HabitEntity
import com.wateera.app.data.local.UserPrefs
import com.wateera.app.domain.engine.DomainCalculators
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    prefs: UserPrefs,
    initialManageHabits: Boolean = false,
    onTaskClick: (String) -> Unit,
    onOpenQuickCapture: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenFocus: (Int) -> Unit,
    onOpenPlan: () -> Unit,
    onOpenNotebook: (Int, String) -> Unit,
    onOpenLifeHub: (Int) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenPrayer: () -> Unit = {},
    onOpenProfileSettings: () -> Unit = {},
    viewModel: TodayViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = WateeraTheme.colors
    val haptic = LocalHapticFeedback.current
    val isArabic = prefs.languageCode == "ar"
    val liveNow by produceState(initialValue = LocalTime.now()) {
        while (true) {
            delay(30_000L)
            value = LocalTime.now()
        }
    }
    val today = rememberCurrentLocalDate()
    val selectedDate = remember(state.selectedDayOffset, today) { today.plusDays(state.selectedDayOffset.toLong()) }
    val formattedDate = remember(selectedDate, isArabic, prefs.dualHijriCalendar) {
        DomainCalculators.formatDualDate(selectedDate, isArabic, prefs.dualHijriCalendar)
    }
    val areas = listOf("ALL", "Work", "Personal", "Health", "Learning", "Home", "Finance", "Relationships")
    val habitCats = listOf("Personal", "Health", "Work", "Learning", "Home", "Finance")

    var showHabitsManager by remember(initialManageHabits) { mutableStateOf(initialManageHabits) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
    var hTitle by remember { mutableStateOf("") }
    var hCategory by remember { mutableStateOf("Personal") }
    var hWeekly by remember { mutableIntStateOf(5) }
    var hGoalDays by remember { mutableIntStateOf(21) }

    var showMorningRitualSheet by remember { mutableStateOf(false) }
    var showAllTasks by remember { mutableStateOf(false) }
    var ritualSelectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var ritualQuickTitle by remember { mutableStateOf("") }

    // Full Interactive Habits Manager Bottom Sheet (Add / Edit / Delete)
    if (showHabitsManager) {
        ModalBottomSheet(
            onDismissRequest = { showHabitsManager = false; editingHabit = null },
            containerColor = colors.surfaceCard
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(stringResource(R.string.habits_manager_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = colors.textPrimary)

                // Add / Edit Form Card
                WateeraOutlinedCard(containerColor = colors.surfaceMintTint, cornerRadius = 16.dp) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            stringResource(if (editingHabit == null) R.string.habit_add_title else R.string.habit_edit_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.primaryEmerald
                        )
                        OutlinedTextField(
                            value = hTitle,
                            onValueChange = { hTitle = it },
                            label = { Text(stringResource(R.string.field_item_title)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(habitCats) { cat ->
                                FilterChip(
                                    selected = hCategory == cat,
                                    onClick = { hCategory = cat },
                                    label = { Text(WateeraLabelFormatter.formatLifeArea(cat, isArabic)) }
                                )
                            }
                        }
                        Text("${stringResource(R.string.habit_weekly_target)}: $hWeekly", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items((1..7).toList()) { d ->
                                FilterChip(selected = hWeekly == d, onClick = { hWeekly = d }, label = { Text("$d") })
                            }
                        }
                        Text("${stringResource(R.string.habit_streak_goal)}: $hGoalDays", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf(14, 21, 30, 66)) { g ->
                                FilterChip(selected = hGoalDays == g, onClick = { hGoalDays = g }, label = { Text("$g") })
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (editingHabit != null) {
                                WateeraPillButton(stringResource(R.string.action_cancel), {
                                    editingHabit = null; hTitle = ""; hCategory = "Personal"; hWeekly = 5; hGoalDays = 21
                                }, filled = false, modifier = Modifier.weight(1f))
                            }
                            WateeraPillButton(
                                text = stringResource(if (editingHabit == null) R.string.habit_add_title else R.string.action_save_changes),
                                onClick = {
                                    if (hTitle.isNotBlank()) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        viewModel.saveHabit(editingHabit, hTitle, hCategory, hWeekly, hGoalDays)
                                        editingHabit = null; hTitle = ""; hCategory = "Personal"; hWeekly = 5; hGoalDays = 21
                                    }
                                },
                                filled = true,
                                modifier = Modifier.weight(1.2f)
                            )
                        }
                    }
                }

                // Existing Habits List with Edit & Delete
                if (state.habits.isEmpty()) {
                    Text(stringResource(R.string.habits_empty_hint), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                } else {
                    state.habits.forEach { hi ->
                        WateeraOutlinedCard(cornerRadius = 14.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(hi.habit.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${WateeraLabelFormatter.formatLifeArea(hi.habit.category, isArabic)} · ${stringResource(R.string.habit_meta_format, hi.habit.weeklyTargetDays, hi.currentStreak)}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                                Row {
                                    IconButton(onClick = {
                                        editingHabit = hi.habit
                                        hTitle = hi.habit.title
                                        hCategory = hi.habit.category
                                        hWeekly = hi.habit.weeklyTargetDays
                                        hGoalDays = hi.habit.targetDays
                                    }) { Icon(Icons.Rounded.Edit, stringResource(R.string.action_edit), tint = colors.primaryEmerald) }
                                    IconButton(onClick = {
                                        viewModel.deleteHabit(hi.habit)
                                        if (editingHabit?.id == hi.habit.id) { editingHabit = null; hTitle = "" }
                                    }) { Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.action_delete), tint = colors.dangerMuted) }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Interactive 2-Minute Morning Ritual Sheet
    if (showMorningRitualSheet) {
        val pendingTasks = state.tasks.filter { !it.isCompleted }
        ModalBottomSheet(
            onDismissRequest = { showMorningRitualSheet = false },
            containerColor = colors.surfaceCard
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(stringResource(R.string.morning_ritual_sheet_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                Text(stringResource(R.string.morning_ritual_sheet_desc), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                OutlinedTextField(
                    value = ritualQuickTitle,
                    onValueChange = { ritualQuickTitle = it },
                    placeholder = { Text(stringResource(R.string.morning_ritual_quick_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                pendingTasks.take(8).forEach { task ->
                    val selected = task.id in ritualSelectedIds
                    WateeraOutlinedCard(
                        containerColor = if (selected) colors.surfaceMintTint else colors.surfaceCard,
                        cornerRadius = 14.dp,
                        onClick = {
                            ritualSelectedIds = when {
                                selected -> ritualSelectedIds - task.id
                                ritualSelectedIds.size < 3 -> ritualSelectedIds + task.id
                                else -> ritualSelectedIds
                            }
                        }
                    ) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Checkbox(checked = selected, onCheckedChange = null, colors = CheckboxDefaults.colors(checkedColor = colors.primaryEmerald))
                            Text(task.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                WateeraPillButton(
                    text = stringResource(R.string.morning_ritual_commit),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.commitMorningRitual(ritualSelectedIds, ritualQuickTitle)
                        ritualSelectedIds = emptySet()
                        ritualQuickTitle = ""
                        showMorningRitualSheet = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    filled = true
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    val fajrLbl = stringResource(R.string.prayer_fajr)
    val dhuhrLbl = stringResource(R.string.prayer_dhuhr)
    val asrLbl = stringResource(R.string.prayer_asr)
    val maghribLbl = stringResource(R.string.prayer_maghrib)
    val ishaLbl = stringResource(R.string.prayer_isha)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Unified Calm Editorial Top Bar
        item {
            val hourNow = liveNow.hour
            val greetingRes = when (hourNow) {
                in 5..11 -> R.string.good_morning
                in 12..16 -> R.string.greeting_afternoon
                else -> R.string.greeting_evening
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(colors.brandGold))
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.primaryEmerald,
                            maxLines = 1
                        )
                    }
                    Surface(
                        onClick = onOpenSearch,
                        modifier = Modifier.weight(1f).height(40.dp),
                        shape = CircleShape,
                        color = colors.surfaceCard,
                        border = BorderStroke(1.dp, colors.dividerSubtle)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                            Text(
                                text = stringResource(R.string.search_placeholder_short),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    WateeraIconCircleButton(Icons.Rounded.NotificationsNone, stringResource(R.string.notifications_title), onOpenNotifications, size = 40.dp)
                    WateeraUserAvatar(
                        photoPath = prefs.profilePhotoPath,
                        size = 40.dp,
                        modifier = Modifier.minimumInteractiveComponentSize().clip(CircleShape).clickable(onClick = onOpenProfileSettings)
                    )
                }
                Text(
                    text = "${stringResource(greetingRes)}${if (isArabic) "، " else ", "}${prefs.userName.ifBlank { stringResource(R.string.guest_display_name) }}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Date Switcher Bar
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                WateeraIconCircleButton(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, stringResource(R.string.prev_day), { viewModel.shiftDay(-1) }, size = 34.dp)
                WateeraPillBadge(
                    text = formattedDate,
                    containerColor = if (state.selectedDayOffset == 0) colors.surfaceMintTint else colors.surfaceCard,
                    contentColor = colors.textPrimary,
                    modifier = Modifier.clickable { viewModel.resetToToday() }
                )
                WateeraIconCircleButton(Icons.AutoMirrored.Rounded.KeyboardArrowRight, stringResource(R.string.next_day), { viewModel.shiftDay(1) }, size = 34.dp)
            }
        }

        // Calm Solar Prayer Arc Card (unified condition: != OTHER && != SKIPPED)
        if (prefs.religion != "OTHER" && prefs.religion != "SKIPPED") {
            item {
                val schedule = remember(selectedDate, prefs.prayerCityId, prefs.prayerAuthorityId, prefs.hanafiAsr) {
                    val city = PrayerTimeCalculator.cityById(prefs.prayerCityId)
                    val auth = PrayerTimeCalculator.authorityById(prefs.prayerAuthorityId)
                    PrayerTimeCalculator.calculate(selectedDate, city, auth, prefs.hanafiAsr)
                }
                val nowTime = liveNow
                val nextPair = remember(schedule, nowTime) { schedule.nextPrayer(nowTime) }
                val countdown = remember(schedule, nowTime, isArabic) { schedule.formatMinutesUntil(nowTime, isArabic) }
                val timeFmt = remember { DateTimeFormatter.ofPattern("h:mm") }
                val completedPrayers = remember(prefs.completedPrayersDate, prefs.completedPrayersCsv, selectedDate) {
                    if (prefs.completedPrayersDate == selectedDate.toString()) {
                        prefs.completedPrayersCsv.split(",").filter { it.isNotBlank() }.toSet()
                    } else emptySet()
                }
                fun fmtPrayer(t: LocalTime): String {
                    val base = t.format(timeFmt)
                    val suf = if (t.hour < 12) (if (isArabic) " ص" else " AM") else (if (isArabic) " م" else " PM")
                    return base + suf
                }
                val prayerRows = listOf(
                    Triple("FAJR", fajrLbl, schedule.fajr),
                    Triple("DHUHR", dhuhrLbl, schedule.dhuhr),
                    Triple("ASR", asrLbl, schedule.asr),
                    Triple("MAGHRIB", maghribLbl, schedule.maghrib),
                    Triple("ISHA", ishaLbl, schedule.isha)
                )
                val nextLabel = prayerRows.firstOrNull { it.first == nextPair.first }?.second ?: nextPair.first
                val fajrSec = schedule.fajr.toSecondOfDay().toFloat()
                val ishaSec = schedule.isha.toSecondOfDay().toFloat().coerceAtLeast(fajrSec + 1f)
                val sunProgress = ((nowTime.toSecondOfDay().toFloat() - fajrSec) / (ishaSec - fajrSec)).coerceIn(0.04f, 0.96f)

                WateeraOutlinedCard(cornerRadius = 20.dp, onClick = onOpenPrayer, modifier = Modifier.wateeraStaggeredReveal(1)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("$nextLabel  ${fmtPrayer(nextPair.second)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                            Text(stringResource(R.string.prayer_in_prefix, countdown), style = MaterialTheme.typography.labelMedium, color = colors.brandGold, fontWeight = FontWeight.Bold)
                        }
                        Canvas(modifier = Modifier.fillMaxWidth().height(54.dp)) {
                            val w = size.width
                            val h = size.height
                            val padX = 16.dp.toPx()
                            val startX = if (isArabic) w - padX else padX
                            val endX = if (isArabic) padX else w - padX
                            val baseY = h - 8.dp.toPx()
                            val peakY = 10.dp.toPx()
                            val bgPath = Path().apply {
                                moveTo(startX, baseY)
                                quadraticTo(w / 2f, peakY - 12.dp.toPx(), endX, baseY)
                            }
                            drawPath(path = bgPath, color = colors.dividerSubtle, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                            val t = sunProgress
                            val oneMinusT = 1f - t
                            val cx = w / 2f
                            val cy = peakY - 12.dp.toPx()
                            val sunX = oneMinusT * oneMinusT * startX + 2f * oneMinusT * t * cx + t * t * endX
                            val sunY = oneMinusT * oneMinusT * baseY + 2f * oneMinusT * t * cy + t * t * baseY
                            for (s in 0..18) {
                                val st = (s.toFloat() / 18f) * t
                                val omt = 1f - st
                                val px = omt * omt * startX + 2f * omt * st * cx + st * st * endX
                                val py = omt * omt * baseY + 2f * omt * st * cy + st * st * baseY
                                drawCircle(color = colors.primaryEmerald, radius = 1.8.dp.toPx(), center = Offset(px, py))
                            }
                            drawCircle(color = colors.brandGold.copy(alpha = 0.25f), radius = 10.dp.toPx(), center = Offset(sunX, sunY))
                            drawCircle(color = colors.brandGold, radius = 5.dp.toPx(), center = Offset(sunX, sunY))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            prayerRows.forEach { (key, label, time) ->
                                val isNext = key == nextPair.first
                                val isDone = completedPrayers.contains(key)
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        if (isDone) Icon(Icons.Rounded.CheckCircle, null, tint = colors.primaryEmerald, modifier = Modifier.size(11.dp))
                                        Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = if (isNext || isDone) FontWeight.Bold else FontWeight.Normal, color = if (isNext || isDone) colors.primaryEmerald else colors.textSecondary)
                                    }
                                    Text(time.format(timeFmt), style = MaterialTheme.typography.labelMedium, fontWeight = if (isNext) FontWeight.ExtraBold else FontWeight.Medium, color = if (isNext) colors.primaryEmerald else colors.textPrimary)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.prayer_next_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                            val firstPending = state.tasks.firstOrNull { !it.isCompleted }
                            WateeraPillBadge(
                                text = "▶ ${stringResource(R.string.today_start_focus)}",
                                containerColor = colors.primaryEmerald,
                                contentColor = colors.onPrimaryEmerald,
                                bordered = false,
                                modifier = Modifier.wateeraPressBounce(0.94f).clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (firstPending != null) viewModel.startFocusOnTask(firstPending)
                                    onOpenFocus(0)
                                }
                            )
                        }
                    }
                }
            }
        }

        // Daily Progress Ring Card
        item {
            val doneCount = state.completedDaily
            val totalCount = state.totalDaily.coerceAtLeast(1)
            val pct = ((doneCount.toFloat() / totalCount.toFloat()) * 100f).toInt().coerceIn(0, 100)
            val animatedSweep by androidx.compose.animation.core.animateFloatAsState(
                targetValue = (pct / 100f) * 360f,
                animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.78f, stiffness = 260f),
                label = "dailyRingSweep"
            )
            WateeraOutlinedCard(
                cornerRadius = 20.dp,
                onClick = onOpenInsights,
                modifier = Modifier.wateeraStaggeredReveal(2)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    WateeraAuroraBackdrop(modifier = Modifier.matchParentSize(), intensity = 0.65f)
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(stringResource(R.string.today_progress_title), style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                            Text(stringResource(R.string.today_progress_of, doneCount, totalCount), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                            if (state.bestStreak > 0) {
                                Spacer(Modifier.height(2.dp))
                                WateeraPillBadge(stringResource(R.string.streak_active, state.bestStreak), colors.tertiaryLime, colors.onTertiaryLime, bordered = false)
                            }
                        }
                        Box(modifier = Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeW = 5.5.dp.toPx()
                                drawArc(colors.dividerSubtle, 0f, 360f, false, style = Stroke(strokeW, cap = StrokeCap.Round))
                                drawArc(colors.primaryEmerald, -90f, animatedSweep, false, style = Stroke(strokeW, cap = StrokeCap.Round))
                            }
                            WateeraAnimatedCounter(
                                text = "$pct%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.primaryEmerald
                            )
                        }
                    }
                }
            }
        }

        // 2-Minute Calm Daily Ritual Card
        if (state.selectedDayOffset == 0) {
            val todayIso = today.toString()
            val hourNow = liveNow.hour
            val showMorning = hourNow in 5..11 && prefs.lastMorningRitualDate != todayIso
            val showEvening = hourNow >= 18 && prefs.lastEveningRitualDate != todayIso
            if (showMorning || showEvening) {
                item {
                    val unfinished = state.tasks.filter { !it.isCompleted }
                    WateeraOutlinedCard(
                        containerColor = if (showMorning) colors.surfaceMintTint else colors.secondaryLilac.copy(alpha = 0.25f),
                        cornerRadius = 18.dp
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(if (showMorning) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay, null, tint = colors.primaryEmerald, modifier = Modifier.size(20.dp))
                                    Text(stringResource(if (showMorning) R.string.ritual_morning_title else R.string.ritual_evening_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                                }
                                WateeraPillBadge(stringResource(R.string.ritual_badge_2min), colors.tertiaryLime, colors.onTertiaryLime)
                            }
                            if (showMorning) {
                                val top3 = unfinished.take(3)
                                Text(
                                    if (top3.isEmpty()) stringResource(R.string.ritual_morning_empty)
                                    else top3.mapIndexed { i, t -> "${i + 1}. ${t.title}" }.joinToString("\n"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    WateeraPillButton(stringResource(R.string.ritual_morning_start), {
                                        ritualSelectedIds = top3.map { it.id }.toSet()
                                        showMorningRitualSheet = true
                                    }, filled = true)
                                    WateeraPillButton(stringResource(R.string.ritual_dismiss), { viewModel.dismissMorningRitual() }, filled = false)
                                }
                            } else {
                                Text(stringResource(R.string.ritual_evening_summary, state.completedDaily, unfinished.size), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (unfinished.isNotEmpty()) WateeraPillButton(stringResource(R.string.ritual_evening_carryover), { viewModel.carryOverUnfinishedToTomorrow() }, filled = true)
                                    WateeraPillButton(stringResource(R.string.ritual_dismiss), { viewModel.dismissEveningRitual() }, filled = false)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Hero Action Cards
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(onClick = { onOpenNotebook(0, "") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(22.dp), color = colors.primaryEmerald, shadowElevation = 4.dp) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(38.dp).clip(CircleShape).background(colors.onPrimaryEmerald), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Add, null, tint = colors.primaryEmerald, modifier = Modifier.size(22.dp))
                            }
                            Text(stringResource(R.string.hero_create_badge), style = MaterialTheme.typography.labelMedium, color = colors.onPrimaryEmerald.copy(alpha = 0.88f))
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(stringResource(R.string.hero_new_note_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = colors.onPrimaryEmerald, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(stringResource(R.string.hero_new_note_sub), style = MaterialTheme.typography.bodySmall, color = colors.onPrimaryEmerald.copy(alpha = 0.82f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                Surface(onClick = onOpenQuickCapture, modifier = Modifier.weight(1f), shape = RoundedCornerShape(22.dp), color = colors.brandGold, shadowElevation = 4.dp) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(38.dp).clip(CircleShape).background(colors.surfaceCard), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.AddTask, null, tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                            }
                            Text(stringResource(R.string.hero_create_badge), style = MaterialTheme.typography.labelMedium, color = colors.onBrandGold.copy(alpha = 0.8f))
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(stringResource(R.string.hero_new_task_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = colors.onBrandGold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(stringResource(R.string.hero_new_task_sub), style = MaterialTheme.typography.bodySmall, color = colors.onBrandGold.copy(alpha = 0.78f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // 4 Quick-Action Tiles
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(onClick = { onOpenFocus(0) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp), color = colors.surfaceMintTint, border = BorderStroke(1.dp, colors.dividerSubtle)) {
                    Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.Timer, null, tint = colors.primaryEmerald, modifier = Modifier.size(20.dp))
                        Text(stringResource(R.string.nav_focus), style = MaterialTheme.typography.labelMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Surface(onClick = { onOpenNotebook(0, "") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp), color = colors.surfaceCard, border = BorderStroke(1.dp, colors.dividerSubtle)) {
                    Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.MenuBook, null, tint = colors.primaryEmerald, modifier = Modifier.size(20.dp))
                        Text(stringResource(R.string.nav_notebook), style = MaterialTheme.typography.labelMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Surface(onClick = { onOpenLifeHub(0) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp), color = colors.secondaryLilac, border = BorderStroke(1.dp, colors.dividerSubtle)) {
                    Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.GridView, null, tint = colors.onSecondaryLilac, modifier = Modifier.size(20.dp))
                        Text(stringResource(R.string.life_hub), style = MaterialTheme.typography.labelMedium, color = colors.onSecondaryLilac, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Surface(onClick = onOpenPlan, modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp), color = colors.tertiaryLime, border = BorderStroke(1.dp, colors.dividerSubtle)) {
                    Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.Event, null, tint = colors.onTertiaryLime, modifier = Modifier.size(20.dp))
                        Text(stringResource(R.string.nav_calendar), style = MaterialTheme.typography.labelMedium, color = colors.onTertiaryLime, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Life Area Filter Strip
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Surface(onClick = viewModel::toggleAreaFilters, shape = CircleShape, color = if (state.selectedArea != "ALL") colors.primaryEmerald else colors.surfaceCard, border = BorderStroke(1.dp, colors.dividerSubtle)) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Tune, stringResource(R.string.filter_areas), tint = if (state.selectedArea != "ALL") colors.onPrimaryEmerald else colors.primaryEmerald, modifier = Modifier.size(16.dp))
                        Text(if (state.selectedArea == "ALL") stringResource(R.string.filter_areas) else WateeraLabelFormatter.formatLifeArea(state.selectedArea, isArabic), style = MaterialTheme.typography.labelMedium, color = if (state.selectedArea != "ALL") colors.onPrimaryEmerald else colors.textPrimary)
                    }
                }
                if (state.selectedArea != "ALL") {
                    TextButton(onClick = { viewModel.selectArea("ALL") }) { Text(stringResource(R.string.cal_filter_all), style = MaterialTheme.typography.labelMedium, color = colors.primaryEmerald) }
                }
            }
        }

        if (state.showAreaFilters || state.selectedArea != "ALL") {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(areas) { area ->
                        FilterChip(
                            selected = state.selectedArea == area,
                            onClick = { viewModel.selectArea(area) },
                            label = { Text(WateeraLabelFormatter.formatLifeArea(area, isArabic), style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.primaryEmerald, selectedLabelColor = colors.onPrimaryEmerald)
                        )
                    }
                }
            }
        }

        // Today Priorities with Busy-Thursday Top-3 Progressive Disclosure & 1-Tap Carry-Over
        item { WateeraSectionHeader(stringResource(R.string.today_priorities), state.tasks.size, stringResource(R.string.see_all), { onOpenFocus(0) }) }

        val overdueTasks = state.tasks.filter { !it.isCompleted && it.dueEpochDay != null && it.dueEpochDay < today.toEpochDay() }
        if (overdueTasks.isNotEmpty()) {
            item {
                WateeraOutlinedCard(containerColor = colors.secondaryLilac, cornerRadius = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.today_carry_over_banner, overdueTasks.size),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSecondaryLilac,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { viewModel.carryOverUnfinishedToTomorrow() }) {
                            Text(stringResource(R.string.today_carry_over_btn), fontWeight = FontWeight.Bold, color = colors.primaryEmerald)
                        }
                    }
                }
            }
        }

        if (state.tasks.isEmpty()) {
            item {
                WateeraOutlinedCard(cornerRadius = 16.dp, shadowOffset = 2.dp, onClick = onOpenQuickCapture) {
                    Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.empty_today_tasks), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                        WateeraPillBadge("+ ${stringResource(R.string.add_label)}", colors.primaryEmerald, colors.onPrimaryEmerald)
                    }
                }
            }
        } else {
            val visibleTasks = if (showAllTasks) state.tasks else state.tasks.take(3)
            items(visibleTasks, key = { it.id }) { task ->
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
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Checkbox(
                                checked = task.isCompleted,
                                onCheckedChange = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.toggleTask(task)
                                },
                                colors = CheckboxDefaults.colors(checkedColor = colors.primaryEmerald)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(task.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null)
                                val meta = buildString {
                                    append(WateeraLabelFormatter.formatLifeArea(task.lifeArea, isArabic))
                                    append(" · ")
                                    append(if (task.dueTimeLabel.isNotBlank()) task.dueTimeLabel else WateeraLabelFormatter.formatPriority(task.priority, isArabic))
                                }
                                Text(meta, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (!task.isCompleted) {
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.startFocusOnTask(task)
                                        onOpenFocus(0)
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Rounded.Timer, stringResource(R.string.focus_start_for_task), tint = colors.primaryEmerald, modifier = Modifier.size(19.dp))
                                }
                            }
                            Box(modifier = Modifier.size(28.dp).clip(CircleShape).border(1.1.dp, colors.inkOutline, CircleShape), contentAlignment = Alignment.Center) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
            if (state.tasks.size > 3) {
                item {
                    WateeraPillButton(
                        text = if (showAllTasks) stringResource(R.string.today_hide_more_tasks) else stringResource(R.string.today_show_more_tasks, state.tasks.size - 3),
                        onClick = { showAllTasks = !showAllTasks },
                        filled = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Today's Scheduled Events Strip
        if (state.todayEvents.isNotEmpty()) {
            item { WateeraSectionHeader(stringResource(R.string.today_schedule_section), state.todayEvents.size, stringResource(R.string.nav_plan), onOpenPlan) }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.todayEvents, key = { it.id }) { ev ->
                        val bg = when (ev.toneIndex % 3) { 0 -> colors.surfaceMintTint; 1 -> colors.secondaryLilac; else -> colors.tertiaryLime }
                        WateeraOutlinedCard(modifier = Modifier.width(210.dp), containerColor = bg, cornerRadius = 16.dp, shadowOffset = 2.dp, onClick = onOpenPlan) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(ev.timeDisplay, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                Text(ev.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (ev.location.isNotBlank()) Text(ev.location, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Active Habits Section (Manage opens full CRUD Habits Manager Bottom Sheet)
        if (prefs.streakFreezeActive) {
            item { WateeraPillBadge(stringResource(R.string.streak_freeze_active_badge), colors.secondaryLilac, colors.onSecondaryLilac) }
        }
        item {
            WateeraSectionHeader(stringResource(R.string.active_habits), state.habits.size, stringResource(R.string.manage), {
                editingHabit = null; hTitle = ""; hCategory = "Personal"; hWeekly = 5; hGoalDays = 21
                showHabitsManager = true
            })
        }

        items(state.habits, key = { it.habit.id }) { item ->
            val (tileBg, tileTint, tileIcon) = when (item.habit.toneIndex % 3) {
                0 -> Triple(colors.primaryEmerald, colors.onPrimaryEmerald, Icons.Rounded.Timer)
                1 -> Triple(colors.secondaryLilac, colors.onSecondaryLilac, Icons.Rounded.MenuBook)
                else -> Triple(colors.tertiaryLime, colors.onTertiaryLime, Icons.Rounded.DirectionsWalk)
            }
            WateeraOutlinedCard(cornerRadius = 16.dp, shadowOffset = 2.dp, containerColor = if (item.doneToday) colors.surfaceMintTint else colors.surfaceCard, onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.toggleHabit(item.habit.id)
            }) {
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

        // Compact Shared Monotonic Focus Timer Shortcut Card
        item {
            WateeraOutlinedCard(containerColor = colors.surfaceCard, cornerRadius = 16.dp, shadowOffset = 2.dp, onClick = { onOpenFocus(0) }) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            WateeraColoredIconTile(Icons.Rounded.Timer, colors.secondaryLilac, colors.onSecondaryLilac, 36.dp)
                            Column {
                                Text(
                                    text = state.focusLinkedTaskTitle.ifBlank { stringResource(R.string.focus_timer_title) },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(DomainCalculators.formatTimerMmSs(state.focusSecondsRemaining), style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            WateeraPillButton(if (state.focusRunning) stringResource(R.string.focus_pause) else stringResource(R.string.focus_start), viewModel::toggleFocusTimer, filled = true)
                            WateeraIconCircleButton(Icons.Rounded.Refresh, stringResource(R.string.focus_reset), viewModel::resetFocusTimer, size = 40.dp)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(25, 15, 5).forEach { mins ->
                            FilterChip(
                                selected = state.focusPresetMinutes == mins,
                                onClick = { viewModel.setFocusPreset(mins) },
                                label = { Text(if (isArabic) "$mins د" else "${mins}m") },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.primaryEmerald, selectedLabelColor = colors.onPrimaryEmerald)
                            )
                        }
                    }
                }
            }
        }

        // "Continue where you left off" — links straight to Project tab & exact Note ID
        if (state.continueProject != null || state.continueNote != null) {
            item { WateeraSectionHeader(stringResource(R.string.continue_where_left_off)) }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.continueProject?.let { proj ->
                        WateeraOutlinedCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp, shadowOffset = 2.dp, onClick = { onOpenLifeHub(0) }) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                WateeraPillBadge(stringResource(R.string.hub_projects), colors.surfaceMintTint, colors.primaryEmerald)
                                Text(proj.name, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${proj.manualProgressPercent}%", style = MaterialTheme.typography.labelMedium, color = colors.primaryEmerald)
                            }
                        }
                    }
                    state.continueNote?.let { note ->
                        WateeraOutlinedCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp, shadowOffset = 2.dp, onClick = { onOpenNotebook(0, note.id) }) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                WateeraPillBadge(stringResource(R.string.hub_notes), colors.secondaryLilac, colors.onSecondaryLilac)
                                Text(note.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(WateeraLabelFormatter.formatLifeArea(note.lifeArea, isArabic), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}
