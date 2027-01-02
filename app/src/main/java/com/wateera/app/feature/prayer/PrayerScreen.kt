package com.wateera.app.feature.prayer

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wateera.app.R
import com.wateera.app.core.designsystem.*
import com.wateera.app.core.permissions.WateeraPermissionManager
import com.wateera.app.core.prayer.PrayerTimeCalculator
import com.wateera.app.data.local.UserPreferencesStore
import com.wateera.app.data.local.UserPrefs
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun PrayerScreen(
    prefs: UserPrefs,
    onBack: () -> Unit,
    onTogglePrayer: (String) -> Unit,
    onSelectCity: (String) -> Unit,
    onSelectAuthority: (String) -> Unit,
    onToggleHanafiAsr: (Boolean) -> Unit,
    onToggleExcuseMode: (Boolean) -> Unit,
    onToggleStreakFreeze: (Boolean) -> Unit = {},
    onTogglePrayerNotify: (String, (Boolean) -> Unit) -> Unit = { _, _ -> },
    onUpdateAdhkarCount: (Int, Int) -> Unit = { _, _ -> },
    onResetAdhkarCount: (Int) -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onOpenNotifications: () -> Unit = {}
) {
    val colors = WateeraTheme.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isArabic = prefs.languageCode == "ar"
    val today = rememberCurrentLocalDate()
    val city = remember(prefs.prayerCityId) { PrayerTimeCalculator.cityById(prefs.prayerCityId) }
    val authority = remember(prefs.prayerAuthorityId) { PrayerTimeCalculator.authorityById(prefs.prayerAuthorityId) }
    val schedule = remember(today, city, authority, prefs.hanafiAsr) {
        PrayerTimeCalculator.calculate(today, city, authority, prefs.hanafiAsr)
    }
    var cityFilter by remember(city.tzId) {
        mutableStateOf(if (city.tzId == "Africa/Cairo") "EGYPT" else "WORLD")
    }
    val displayedCities = remember(cityFilter) {
        if (cityFilter == "EGYPT") {
            PrayerTimeCalculator.cities.filter { it.tzId == "Africa/Cairo" }
        } else {
            PrayerTimeCalculator.cities.filter { it.tzId != "Africa/Cairo" }
        }
    }
    val liveNow by produceState(initialValue = LocalTime.now()) {
        while (true) {
            delay(30_000L)
            value = LocalTime.now()
        }
    }
    val timeFmt = remember { DateTimeFormatter.ofPattern("hh:mm a") }
    val (nextKey, nextTime) = remember(schedule, liveNow) { schedule.nextPrayer(liveNow) }
    val remaining = remember(schedule, liveNow, isArabic) { schedule.formatMinutesUntil(liveNow, isArabic) }
    val doneSet = remember(prefs.completedPrayersDate, prefs.completedPrayersCsv, today) {
        if (prefs.completedPrayersDate == today.toString()) {
            prefs.completedPrayersCsv.split(",").filter { it.isNotBlank() }.toSet()
        } else emptySet()
    }
    val notifySet = remember(prefs.prayerNotifyCsv) {
        prefs.prayerNotifyCsv.split(",").map { it.trim().uppercase() }.filter { it.isNotBlank() }.toSet()
    }
    val adhkarCounts = remember(prefs.adhkarCountsDate, prefs.adhkarCountsCsv, today) {
        if (prefs.adhkarCountsDate == today.toString()) {
            UserPreferencesStore.parseAdhkarCounts(prefs.adhkarCountsCsv)
        } else emptyMap()
    }
    val canShowExcuse = prefs.religion == "MUSLIM" && prefs.gender == "FEMALE"

    val fajrLbl = stringResource(R.string.prayer_fajr)
    val sunriseLbl = stringResource(R.string.prayer_sunrise)
    val dhuhrLbl = stringResource(R.string.prayer_dhuhr)
    val asrLbl = stringResource(R.string.prayer_asr)
    val maghribLbl = stringResource(R.string.prayer_maghrib)
    val ishaLbl = stringResource(R.string.prayer_isha)

    fun prayerLabel(key: String): String = when (key) {
        "FAJR" -> fajrLbl
        "SUNRISE" -> sunriseLbl
        "DHUHR" -> dhuhrLbl
        "ASR" -> asrLbl
        "MAGHRIB" -> maghribLbl
        "ISHA" -> ishaLbl
        else -> key
    }

    var pendingNotifyKey by remember { mutableStateOf<String?>(null) }
    val notifEnabledFmt = stringResource(R.string.prayer_notif_enabled_toast)
    val notifDisabledFmt = stringResource(R.string.prayer_notif_disabled_toast)

    fun toggleNotifyWithFeedback(key: String) {
        val lbl = prayerLabel(key)
        onTogglePrayerNotify(key) { enabled ->
            val msg = String.format(if (enabled) notifEnabledFmt else notifDisabledFmt, lbl)
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val key = pendingNotifyKey
        pendingNotifyKey = null
        if (granted && key != null) {
            toggleNotifyWithFeedback(key)
        }
    }

    val adhkar = listOf(
        Triple(stringResource(R.string.adhkar_morning_title), stringResource(R.string.adhkar_morning_body), 3),
        Triple(stringResource(R.string.adhkar_evening_title), stringResource(R.string.adhkar_evening_body), 3),
        Triple(stringResource(R.string.adhkar_tasbih_title), stringResource(R.string.adhkar_tasbih_body), 33),
        Triple(stringResource(R.string.adhkar_istighfar_title), stringResource(R.string.adhkar_istighfar_body), 33),
        Triple(stringResource(R.string.adhkar_sleep_title), stringResource(R.string.adhkar_sleep_body), 3)
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            WateeraDetailTopBar(
                title = stringResource(R.string.prayer_screen_title),
                onBack = onBack,
                onSearchClick = onOpenSearch,
                onNotificationClick = onOpenNotifications
            )
        }

        // Hero Countdown Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = colors.primaryEmerald,
                shadowElevation = 6.dp
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        WateeraPillBadge(
                            text = if (isArabic) city.nameAr else city.nameEn,
                            containerColor = colors.brandGold,
                            contentColor = colors.onBrandGold,
                            bordered = false
                        )
                        Icon(Icons.Rounded.Mosque, null, tint = colors.onPrimaryEmerald, modifier = Modifier.size(24.dp))
                    }
                    Text(
                        text = if (prefs.excuseActive && canShowExcuse) {
                            stringResource(R.string.prayer_excuse_banner_title)
                        } else {
                            "${stringResource(R.string.prayer_next_label)}: ${prayerLabel(nextKey)}"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = colors.onPrimaryEmerald
                    )
                    Text(
                        text = if (prefs.excuseActive && canShowExcuse) {
                            val days = (today.toEpochDay() - prefs.excuseStartEpochDay).coerceAtLeast(0L) + 1L
                            stringResource(R.string.prayer_excuse_banner_desc, days)
                        } else {
                            "${nextTime.format(timeFmt)} · ${stringResource(R.string.prayer_in_prefix, remaining)} · ${if (isArabic) authority.nameAr else authority.nameEn}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onPrimaryEmerald.copy(alpha = 0.9f)
                    )
                    // Tiimo-style calm elapsed progress bar between Fajr and Isha
                    val dayStart = schedule.fajr.toSecondOfDay().toFloat()
                    val dayEnd = schedule.isha.toSecondOfDay().toFloat().coerceAtLeast(dayStart + 1f)
                    val dayProgress = ((liveNow.toSecondOfDay().toFloat() - dayStart) / (dayEnd - dayStart)).coerceIn(0.03f, 1f)
                    LinearProgressIndicator(
                        progress = { dayProgress },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                        color = colors.brandGold,
                        trackColor = colors.onPrimaryEmerald.copy(alpha = 0.25f)
                    )
                }
            }
        }

        // Pillars-style Pause Streak / Rest Mode Card (persisted in DataStore, zero Room change)
        item {
            WateeraOutlinedCard(
                containerColor = if (prefs.streakFreezeActive) colors.surfaceMintTint else colors.surfaceCard,
                cornerRadius = 18.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        WateeraColoredIconTile(Icons.Rounded.AcUnit, colors.surfaceMintTint, colors.primaryEmerald, 38.dp)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(stringResource(R.string.prayer_pause_streak_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                                if (prefs.streakFreezeActive) {
                                    WateeraPillBadge(stringResource(R.string.prayer_streak_protected_badge), colors.primaryEmerald, colors.onPrimaryEmerald, bordered = false)
                                }
                            }
                            Text(stringResource(R.string.prayer_pause_streak_desc), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                    }
                    Switch(
                        checked = prefs.streakFreezeActive,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleStreakFreeze(it)
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = colors.primaryEmerald)
                    )
                }
            }
        }

        // Conditional Excuse Mode Card — ONLY visible when religion == MUSLIM && gender == FEMALE
        if (canShowExcuse) {
            item {
                WateeraOutlinedCard(containerColor = if (prefs.excuseActive) colors.secondaryLilac else colors.surfaceCard, cornerRadius = 18.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            WateeraColoredIconTile(Icons.Rounded.Spa, colors.secondaryLilac, colors.onSecondaryLilac, 38.dp)
                            Column {
                                Text(stringResource(R.string.prayer_excuse_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                                Text(stringResource(R.string.prayer_excuse_desc), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                        }
                        Switch(
                            checked = prefs.excuseActive,
                            onCheckedChange = onToggleExcuseMode,
                            colors = SwitchDefaults.colors(checkedTrackColor = colors.primaryEmerald)
                        )
                    }
                }
            }
        }

        // Official Calculation Authority & Asr Madhab Selector
        item {
            WateeraOutlinedCard(containerColor = colors.surfaceCard, cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.prayer_authority_label), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PrayerTimeCalculator.authorities, key = { it.id }) { a ->
                            FilterChip(
                                selected = a.id == authority.id,
                                onClick = { onSelectAuthority(a.id) },
                                label = { Text(if (isArabic) a.nameAr else a.nameEn) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.primaryEmerald,
                                    selectedLabelColor = colors.onPrimaryEmerald
                                )
                            )
                        }
                    }
                    Text(stringResource(R.string.prayer_asr_label), style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !prefs.hanafiAsr,
                            onClick = { onToggleHanafiAsr(false) },
                            label = { Text(stringResource(R.string.prayer_asr_standard)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.primaryEmerald,
                                selectedLabelColor = colors.onPrimaryEmerald
                            )
                        )
                        FilterChip(
                            selected = prefs.hanafiAsr,
                            onClick = { onToggleHanafiAsr(true) },
                            label = { Text(stringResource(R.string.prayer_asr_hanafi)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.primaryEmerald,
                                selectedLabelColor = colors.onPrimaryEmerald
                            )
                        )
                    }
                }
            }
        }

        // Governorate / World City Selector (All 27 Egyptian Governorates + Arab & World Cities)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.prayer_city_label), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = cityFilter == "EGYPT",
                            onClick = { cityFilter = "EGYPT" },
                            label = { Text(stringResource(R.string.prayer_filter_egypt)) }
                        )
                        FilterChip(
                            selected = cityFilter == "WORLD",
                            onClick = { cityFilter = "WORLD" },
                            label = { Text(stringResource(R.string.prayer_filter_world)) }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(displayedCities, key = { it.id }) { c ->
                        FilterChip(
                            selected = c.id == city.id,
                            onClick = {
                                onSelectCity(c.id)
                                onSelectAuthority(c.defaultAuthorityId)
                            },
                            label = { Text(if (isArabic) c.nameAr else c.nameEn) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.primaryEmerald,
                                selectedLabelColor = colors.onPrimaryEmerald
                            )
                        )
                    }
                }
            }
        }

        // Opt-In Notification Hint
        item {
            Text(
                text = stringResource(R.string.prayer_notif_opt_in_hint),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }

        // Today's 5 Prayers + Sunrise with Opt-In Notification Bell
        val rows = listOf(
            Triple("FAJR", schedule.fajr, true),
            Triple("SUNRISE", schedule.sunrise, false),
            Triple("DHUHR", schedule.dhuhr, true),
            Triple("ASR", schedule.asr, true),
            Triple("MAGHRIB", schedule.maghrib, true),
            Triple("ISHA", schedule.isha, true)
        )
        items(rows, key = { it.first }) { (key, time, checkable) ->
            val isNext = key == nextKey && !(prefs.excuseActive && canShowExcuse)
            val checked = doneSet.contains(key)
            val notifyOn = notifySet.contains(key)
            val bg = when {
                isNext -> colors.surfaceMintTint
                checked -> colors.tertiaryLime
                else -> colors.surfaceCard
            }
            WateeraOutlinedCard(
                containerColor = bg,
                cornerRadius = 16.dp,
                onClick = if (checkable && !(prefs.excuseActive && canShowExcuse)) ({
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTogglePrayer(key)
                }) else null
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        if (checkable && !(prefs.excuseActive && canShowExcuse)) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(if (checked) colors.onTertiaryLime else colors.canvasBg)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onTogglePrayer(key)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (checked) Icon(Icons.Rounded.Check, null, tint = colors.tertiaryLime, modifier = Modifier.size(16.dp))
                            }
                        } else {
                            Icon(Icons.Rounded.WbTwilight, null, tint = colors.onSecondaryLilac, modifier = Modifier.size(22.dp))
                        }
                        Text(prayerLabel(key), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(time.format(timeFmt), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = if (isNext) colors.primaryEmerald else colors.textSecondary)
                        if (checkable) {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (!notifyOn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !WateeraPermissionManager.isNotificationPermissionGranted(context)) {
                                        pendingNotifyKey = key
                                        notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        toggleNotifyWithFeedback(key)
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (notifyOn) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                                    contentDescription = prayerLabel(key),
                                    tint = if (notifyOn) colors.primaryEmerald else colors.textSecondary
                                )
                            }
                        } else {
                            Spacer(Modifier.width(12.dp))
                        }
                    }
                }
            }
        }

        // Daily Adhkar Section (Persisted in DataStore with Haptics)
        item {
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.prayer_adhkar_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
        }
        itemsIndexed(adhkar, key = { idx, item -> "adhkar_$idx" }) { idx, (title, body, target) ->
            val count = adhkarCounts[idx] ?: 0
            val completed = count >= target
            val ringProgress by androidx.compose.animation.core.animateFloatAsState(
                targetValue = (count.toFloat() / target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
                animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.78f, stiffness = 280f),
                label = "adhkarRing_$idx"
            )
            WateeraOutlinedCard(
                containerColor = if (completed) colors.surfaceMintTint else colors.surfaceCard,
                cornerRadius = 18.dp,
                onClick = {
                    val next = if (count >= target) 0 else count + 1
                    haptic.performHapticFeedback(if (next >= target) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove)
                    onUpdateAdhkarCount(idx, next)
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 4.5.dp.toPx()
                            drawArc(
                                color = colors.dividerSubtle,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(strokeW, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                            )
                            drawArc(
                                color = if (completed) colors.primaryEmerald else colors.brandGold,
                                startAngle = -90f,
                                sweepAngle = ringProgress * 360f,
                                useCenter = false,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(strokeW, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                            )
                        }
                        Text(
                            text = "\u2066$count/$target\u2069",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (completed) colors.primaryEmerald else colors.textPrimary,
                            maxLines = 1
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.primaryEmerald)
                        Text(body, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    if (count > 0) {
                        IconButton(
                            onClick = { onResetAdhkarCount(idx) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.focus_reset),
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
