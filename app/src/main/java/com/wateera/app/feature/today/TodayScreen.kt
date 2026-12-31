package com.wateera.app.feature.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.wateera.app.core.prayer.PrayerTimeCalculator
import java.time.format.DateTimeFormatter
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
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
import java.time.LocalTime

@Composable
fun TodayScreen(
    prefs: UserPrefs,
    onTaskClick: (String) -> Unit,
    onOpenQuickCapture: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenPlan: () -> Unit,
    onOpenNotebook: () -> Unit,
    onOpenLifeHub: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    viewModel: TodayViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = WateeraTheme.colors
    val isArabic = prefs.languageCode == "ar"
    val selectedDate = remember(state.selectedDayOffset) { LocalDate.now().plusDays(state.selectedDayOffset.toLong()) }
    val formattedDate = remember(selectedDate, isArabic, prefs.dualHijriCalendar) {
        DomainCalculators.formatDualDate(selectedDate, isArabic, prefs.dualHijriCalendar)
    }
    val areas = listOf("ALL", "Work", "Personal", "Health", "Learning", "Home", "Finance", "Relationships")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Unified Calm Editorial Top Bar (• Wateera | Pill Search | Notifications | Avatar)
        item {
            val hourNow = remember { LocalTime.now().hour }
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
                        shape = RoundedCornerShape(14.dp),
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
                    WateeraUserAvatar(photoPath = prefs.profilePhotoPath, size = 40.dp)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${stringResource(greetingRes)}، ${prefs.userName.ifBlank { stringResource(R.string.guest_display_name) }}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Date Switcher Bar (Gregorian + Optional Hijri)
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


        // Wateera Calm Solar Prayer Arc Card (inspired by editorial calm rhythm)
        if (prefs.religion != "OTHER") {
            item {
                val schedule = remember(selectedDate, prefs.prayerCityId, prefs.prayerAuthorityId, prefs.hanafiAsr) {
                    val city = PrayerTimeCalculator.cityById(prefs.prayerCityId)
                    val auth = PrayerTimeCalculator.authorityById(prefs.prayerAuthorityId)
                    PrayerTimeCalculator.calculate(selectedDate, city, auth, prefs.hanafiAsr)
                }
                val nowTime = remember { LocalTime.now() }
                val nextPair = remember(schedule, nowTime) { schedule.nextPrayer(nowTime) }
                val countdown = remember(schedule, nowTime) { schedule.formatMinutesUntil(nowTime) }
                val timeFmt = remember { DateTimeFormatter.ofPattern("h:mm") }
                fun fmtPrayer(t: LocalTime): String { val base = t.format(timeFmt); val suf = if (t.hour < 12) (if (isArabic) " ص" else " AM") else (if (isArabic) " م" else " PM"); return base + suf }
                val prayerRows = listOf(
                    Triple("FAJR", if (isArabic) "الفجر" else "Fajr", schedule.fajr),
                    Triple("DHUHR", if (isArabic) "الظهر" else "Dhuhr", schedule.dhuhr),
                    Triple("ASR", if (isArabic) "العصر" else "Asr", schedule.asr),
                    Triple("MAGHRIB", if (isArabic) "المغرب" else "Maghrib", schedule.maghrib),
                    Triple("ISHA", if (isArabic) "العشاء" else "Isha", schedule.isha)
                )
                val nextLabel = prayerRows.firstOrNull { it.first == nextPair.first }?.second ?: nextPair.first
                val fajrSec = schedule.fajr.toSecondOfDay().toFloat()
                val ishaSec = schedule.isha.toSecondOfDay().toFloat().coerceAtLeast(fajrSec + 1f)
                val sunProgress = ((nowTime.toSecondOfDay().toFloat() - fajrSec) / (ishaSec - fajrSec)).coerceIn(0.04f, 0.96f)

                WateeraOutlinedCard(cornerRadius = 20.dp) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "$nextLabel  ${fmtPrayer(nextPair.second)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (isArabic) "بعد $countdown" else "in $countdown",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.brandGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Canvas(modifier = Modifier.fillMaxWidth().height(54.dp)) {
                            val w = size.width
                            val h = size.height
                            val padX = 16.dp.toPx()
                            val startX = padX
                            val endX = w - padX
                            val baseY = h - 8.dp.toPx()
                            val peakY = 10.dp.toPx()

                            val bgPath = Path().apply {
                                moveTo(startX, baseY)
                                quadraticTo(w / 2f, peakY - 12.dp.toPx(), endX, baseY)
                            }
                            drawPath(
                                path = bgPath,
                                color = colors.dividerSubtle,
                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                            )
                            val t = sunProgress
                            val oneMinusT = 1f - t
                            val cx = w / 2f
                            val cy = peakY - 12.dp.toPx()
                            val sunX = oneMinusT * oneMinusT * startX + 2f * oneMinusT * t * cx + t * t * endX
                            val sunY = oneMinusT * oneMinusT * baseY + 2f * oneMinusT * t * cy + t * t * baseY

                            val steps = 18
                            for (s in 0..steps) {
                                val st = (s.toFloat() / steps) * t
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
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isNext) colors.primaryEmerald else colors.textSecondary
                                    )
                                    Text(
                                        text = time.format(timeFmt),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isNext) FontWeight.ExtraBold else FontWeight.Medium,
                                        color = if (isNext) colors.primaryEmerald else colors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Calm Daily Progress Ring Card ("إنجاز اليوم")
        item {
            val doneCount = state.completedDaily
            val totalCount = state.totalDaily.coerceAtLeast(1)
            val pct = ((doneCount.toFloat() / totalCount.toFloat()) * 100f).toInt().coerceIn(0, 100)
            WateeraOutlinedCard(cornerRadius = 18.dp, onClick = onOpenInsights) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.today_progress_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textSecondary
                        )
                        Text(
                            text = stringResource(R.string.today_progress_of, doneCount, totalCount),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    }
                    Box(modifier = Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 5.dp.toPx()
                            drawArc(
                                color = colors.dividerSubtle,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = colors.primaryEmerald,
                                startAngle = -90f,
                                sweepAngle = (pct / 100f) * 360f,
                                useCenter = false,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.primaryEmerald
                        )
                    }
                }
            }
        }

        // 2-Minute Calm Daily Ritual Card (Morning Priorities / Evening Carry-Over)
        if (state.selectedDayOffset == 0) {
            val todayIso = LocalDate.now().toString()
            val hourNow = LocalTime.now().hour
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
                                    Icon(
                                        if (showMorning) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay,
                                        contentDescription = null,
                                        tint = colors.primaryEmerald,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        stringResource(if (showMorning) R.string.ritual_morning_title else R.string.ritual_evening_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary
                                    )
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
                                    WateeraPillButton(stringResource(R.string.ritual_morning_start), { viewModel.dismissMorningRitual() }, filled = true)
                                    WateeraPillButton(stringResource(R.string.ritual_dismiss), { viewModel.dismissMorningRitual() }, filled = false)
                                }
                            } else {
                                Text(
                                    stringResource(R.string.ritual_evening_summary, state.completedDaily, unfinished.size),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (unfinished.isNotEmpty()) {
                                        WateeraPillButton(stringResource(R.string.ritual_evening_carryover), { viewModel.carryOverUnfinishedToTomorrow() }, filled = true)
                                    }
                                    WateeraPillButton(stringResource(R.string.ritual_dismiss), { viewModel.dismissEveningRitual() }, filled = false)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Hybrid Stitch V2 Hero Action Cards: Violet New Note + Warm Amber New Task
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    onClick = onOpenNotebook,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(22.dp),
                    color = colors.primaryEmerald,
                    shadowElevation = 4.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(38.dp).clip(CircleShape).background(colors.onPrimaryEmerald),
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Rounded.Add, null, tint = colors.primaryEmerald, modifier = Modifier.size(22.dp)) }
                            Text(stringResource(R.string.hero_create_badge), style = MaterialTheme.typography.labelMedium, color = colors.onPrimaryEmerald.copy(alpha = 0.88f))
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(stringResource(R.string.hero_new_note_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = colors.onPrimaryEmerald, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(stringResource(R.string.hero_new_note_sub), style = MaterialTheme.typography.bodySmall, color = colors.onPrimaryEmerald.copy(alpha = 0.82f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                Surface(
                    onClick = onOpenQuickCapture,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(22.dp),
                    color = colors.brandGold,
                    shadowElevation = 4.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(38.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Color(0xFFFFFFFF)),
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Rounded.AddTask, null, tint = androidx.compose.ui.graphics.Color(0xFF1A152E), modifier = Modifier.size(20.dp)) }
                            Text(stringResource(R.string.hero_create_badge), style = MaterialTheme.typography.labelMedium, color = androidx.compose.ui.graphics.Color(0xFF1A152E).copy(alpha = 0.8f))
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(stringResource(R.string.hero_new_task_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = androidx.compose.ui.graphics.Color(0xFF1A152E), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(stringResource(R.string.hero_new_task_sub), style = MaterialTheme.typography.bodySmall, color = androidx.compose.ui.graphics.Color(0xFF1A152E).copy(alpha = 0.78f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // Daily Momentum Hero Card (hybrid pastel + crisp tactile layout)
        item {
            WateeraOutlinedCard(containerColor = colors.surfaceCard, cornerRadius = 22.dp) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.daily_momentum), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                            WateeraPillBadge(stringResource(R.string.streak_active, state.bestStreak), colors.tertiaryLime, colors.onTertiaryLime, bordered = false)
                        }
                        Box(
                            modifier = Modifier.size(34.dp).clip(CircleShape).background(colors.surfaceMintTint),
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Rounded.EmojiEvents, null, tint = colors.primaryEmerald, modifier = Modifier.size(18.dp)) }
                    }
                    Text(
                        stringResource(R.string.momentum_headline, state.completedDaily, state.totalDaily),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary
                    )
                    val pct = if (state.totalDaily > 0) (state.completedDaily.toFloat() / state.totalDaily.toFloat()).coerceIn(0f, 1f) else 0f
                    LinearProgressIndicator(
                        progress = { pct },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                        color = colors.primaryEmerald,
                        trackColor = colors.surfaceMintTint
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WateeraPillButton(stringResource(R.string.review_day), onOpenInsights, showArrow = true)
                        WateeraPillButton("+ ${stringResource(R.string.quick_capture)}", onOpenQuickCapture, filled = false)
                    }
                }
            }
        }

        // 4 Pastel Quick-Action Tiles (Focus, Notebook, Life Hub, Calendar)
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    onClick = onOpenFocus,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceMintTint
                ) {
                    Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.Timer, null, tint = colors.primaryEmerald, modifier = Modifier.size(20.dp))
                        Text(stringResource(R.string.nav_focus), style = MaterialTheme.typography.labelMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Surface(
                    onClick = onOpenNotebook,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = androidx.compose.ui.graphics.Color(0xFFEAF6FF)
                ) {
                    Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.MenuBook, null, tint = androidx.compose.ui.graphics.Color(0xFF0369A1), modifier = Modifier.size(20.dp))
                        Text(stringResource(R.string.nav_notebook), style = MaterialTheme.typography.labelMedium, color = androidx.compose.ui.graphics.Color(0xFF0369A1), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Surface(
                    onClick = onOpenLifeHub,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.secondaryLilac
                ) {
                    Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.GridView, null, tint = colors.onSecondaryLilac, modifier = Modifier.size(20.dp))
                        Text(stringResource(R.string.life_hub), style = MaterialTheme.typography.labelMedium, color = colors.onSecondaryLilac, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Surface(
                    onClick = onOpenPlan,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = androidx.compose.ui.graphics.Color(0xFFFFF0F6)
                ) {
                    Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.Event, null, tint = androidx.compose.ui.graphics.Color(0xFFBE185D), modifier = Modifier.size(20.dp))
                        Text(stringResource(R.string.nav_calendar), style = MaterialTheme.typography.labelMedium, color = androidx.compose.ui.graphics.Color(0xFFBE185D), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Screenshot 1 Search Bar Pill + Emerald Filter Toggle Button with active badge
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
                Box {
                    Surface(
                        onClick = viewModel::toggleAreaFilters,
                        modifier = Modifier.size(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = colors.primaryEmerald,
                        border = BorderStroke(1.4.dp, colors.inkOutline)
                    ) {
                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Tune, stringResource(R.string.filter_areas), tint = colors.onPrimaryEmerald) }
                    }
                    if (state.selectedArea != "ALL") {
                        Box(
                            modifier = Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp).size(18.dp).clip(CircleShape).background(colors.secondaryLilac).border(1.dp, colors.inkOutline, CircleShape),
                            contentAlignment = Alignment.Center
                        ) { Text("1", style = MaterialTheme.typography.labelSmall, color = colors.onSecondaryLilac) }
                    }
                }
            }
        }

        // Collapsible Life Area Filter Strip
        if (state.showAreaFilters || state.selectedArea != "ALL") {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(areas) { area ->
                        val active = state.selectedArea == area
                        FilterChip(
                            selected = active,
                            onClick = { viewModel.selectArea(area) },
                            label = { Text(WateeraLabelFormatter.formatLifeArea(area, isArabic), style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.primaryEmerald, selectedLabelColor = colors.onPrimaryEmerald)
                        )
                    }
                }
            }
        }

        // Today Priorities Section (matching Screenshot 1)
        item { WateeraSectionHeader(stringResource(R.string.today_priorities), state.tasks.size, stringResource(R.string.see_all), onOpenFocus) }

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
            items(state.tasks.take(6), key = { it.id }) { task ->
                WateeraOutlinedCard(cornerRadius = 16.dp, shadowOffset = 2.dp, onClick = { onTaskClick(task.id) }) {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Checkbox(checked = task.isCompleted, onCheckedChange = { viewModel.toggleTask(task) }, colors = CheckboxDefaults.colors(checkedColor = colors.primaryEmerald))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(task.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null)
                            val meta = buildString {
                                append(WateeraLabelFormatter.formatLifeArea(task.lifeArea, isArabic))
                                append(" · ")
                                append(if (task.dueTimeLabel.isNotBlank()) task.dueTimeLabel else WateeraLabelFormatter.formatPriority(task.priority, isArabic))
                            }
                            Text(meta, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Box(modifier = Modifier.size(28.dp).clip(CircleShape).border(1.1.dp, colors.inkOutline, CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Today's Scheduled Events Strip (Section 6.1)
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

        // Active Habits Section (matching Screenshot 1)
        if (prefs.streakFreezeActive) {
            item {
                WateeraPillBadge(
                    text = stringResource(R.string.streak_freeze_active_badge),
                    containerColor = colors.secondaryLilac,
                    contentColor = colors.onSecondaryLilac
                )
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

        // Built-in Pomodoro Focus Timer Card
        item {
            WateeraOutlinedCard(containerColor = colors.surfaceCard, cornerRadius = 16.dp, shadowOffset = 2.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            WateeraColoredIconTile(Icons.Rounded.Timer, colors.secondaryLilac, colors.onSecondaryLilac, 36.dp)
                            Column {
                                Text(stringResource(R.string.focus_timer_title), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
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
                                label = { Text(if (isArabic) "${mins} د" else "${mins}m") },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.primaryEmerald, selectedLabelColor = colors.onPrimaryEmerald)
                            )
                        }
                    }
                }
            }
        }

        // "Continue where you left off" (Section 6.1)
        if (state.continueProject != null || state.continueNote != null) {
            item { WateeraSectionHeader(stringResource(R.string.continue_where_left_off)) }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.continueProject?.let { proj ->
                        WateeraOutlinedCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp, shadowOffset = 2.dp, onClick = onOpenFocus) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                WateeraPillBadge(stringResource(R.string.hub_projects), colors.surfaceMintTint, colors.primaryEmerald)
                                Text(proj.name, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${proj.manualProgressPercent}%", style = MaterialTheme.typography.labelMedium, color = colors.primaryEmerald)
                            }
                        }
                    }
                    state.continueNote?.let { note ->
                        WateeraOutlinedCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp, shadowOffset = 2.dp, onClick = onOpenNotebook) {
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
