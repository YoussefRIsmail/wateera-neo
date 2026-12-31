package com.wateera.app.feature.prayer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wateera.app.R
import com.wateera.app.core.designsystem.*
import com.wateera.app.core.prayer.PrayerTimeCalculator
import com.wateera.app.data.local.UserPrefs
import kotlinx.coroutines.delay
import java.time.LocalDate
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
    onOpenSearch: () -> Unit = {},
    onOpenNotifications: () -> Unit = {}
) {
    val colors = WateeraTheme.colors
    val isArabic = prefs.languageCode == "ar"
    val today = remember { LocalDate.now() }
    val city = remember(prefs.prayerCityId) { PrayerTimeCalculator.cityById(prefs.prayerCityId) }
    val authority = remember(prefs.prayerAuthorityId) { PrayerTimeCalculator.authorityById(prefs.prayerAuthorityId) }
    val schedule = remember(today, city, authority, prefs.hanafiAsr) {
        PrayerTimeCalculator.calculate(today, city, authority, prefs.hanafiAsr)
    }
    var cityFilter by remember { mutableStateOf("EGYPT") } // "EGYPT" or "WORLD"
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
    val remaining = remember(schedule, liveNow) { schedule.formatMinutesUntil(liveNow) }
    val doneSet = remember(prefs.completedPrayersDate, prefs.completedPrayersCsv) {
        if (prefs.completedPrayersDate == today.toString()) {
            prefs.completedPrayersCsv.split(",").filter { it.isNotBlank() }.toSet()
        } else emptySet()
    }
    val canShowExcuse = prefs.religion == "MUSLIM" && prefs.gender == "FEMALE"

    fun prayerLabel(key: String): String = when (key) {
        "FAJR" -> if (isArabic) "الفجر" else "Fajr"
        "SUNRISE" -> if (isArabic) "الشروق" else "Sunrise"
        "DHUHR" -> if (isArabic) "الظهر" else "Dhuhr"
        "ASR" -> if (isArabic) "العصر" else "Asr"
        "MAGHRIB" -> if (isArabic) "المغرب" else "Maghrib"
        "ISHA" -> if (isArabic) "العشاء" else "Isha"
        else -> key
    }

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
                            contentColor = Color(0xFF1A152E),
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
                            "${nextTime.format(timeFmt)} · $remaining · ${if (isArabic) authority.nameAr else authority.nameEn}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onPrimaryEmerald.copy(alpha = 0.9f)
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
                            label = { Text(if (isArabic) "مصر (27)" else "Egypt (27)") }
                        )
                        FilterChip(
                            selected = cityFilter == "WORLD",
                            onClick = { cityFilter = "WORLD" },
                            label = { Text(if (isArabic) "خارج مصر" else "World") }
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

        // Today's 5 Prayers + Sunrise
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
            val bg = when {
                isNext -> colors.surfaceMintTint
                checked -> colors.tertiaryLime
                else -> colors.surfaceCard
            }
            WateeraOutlinedCard(
                containerColor = bg,
                cornerRadius = 16.dp,
                onClick = if (checkable && !(prefs.excuseActive && canShowExcuse)) ({ onTogglePrayer(key) }) else null
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (checkable && !(prefs.excuseActive && canShowExcuse)) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(if (checked) colors.onTertiaryLime else colors.canvasBg)
                                    .clickable { onTogglePrayer(key) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (checked) Icon(Icons.Rounded.Check, null, tint = colors.tertiaryLime, modifier = Modifier.size(16.dp))
                            }
                        } else {
                            Icon(Icons.Rounded.WbTwilight, null, tint = colors.onSecondaryLilac, modifier = Modifier.size(22.dp))
                        }
                        Text(prayerLabel(key), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    }
                    Text(time.format(timeFmt), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = if (isNext) colors.primaryEmerald else colors.textSecondary)
                }
            }
        }

        // Daily Adhkar Section
        item {
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.prayer_adhkar_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
        }
        val adhkar = if (isArabic) {
            listOf(
                Triple("أذكار الصباح", "أصبحنا وأصبح الملك لله، والحمد لله، لا إله إلا الله وحده لا شريك له.", 3),
                Triple("أذكار المساء", "أمسينا وأمسى الملك لله، والحمد لله، رب أسألك خير ما في هذه الليلة.", 3),
                Triple("التسبيح بعد الصلاة", "سبحان الله · الحمد لله · الله أكبر", 33),
                Triple("الاستغفار", "أستغفر الله العظيم وأتوب إليه", 33),
                Triple("أذكار النوم", "باسمك ربي وضعت جنبي وبك أرفعه، فإن أمسكت نفسي فارحمها.", 3)
            )
        } else {
            listOf(
                Triple("Morning Adhkar", "We have reached the morning and at this very time all sovereignty belongs to Allah.", 3),
                Triple("Evening Adhkar", "We have reached the evening and at this very time all sovereignty belongs to Allah.", 3),
                Triple("Post-Prayer Tasbih", "SubhanAllah · Alhamdulillah · Allahu Akbar", 33),
                Triple("Istighfar", "Astaghfirullah al-Azim wa atubu ilayh", 33),
                Triple("Before Sleep", "In Your name my Lord, I lie down and in Your name I rise.", 3)
            )
        }
        items(adhkar, key = { it.first }) { (title, body, target) ->
            var count by remember(title) { mutableIntStateOf(0) }
            val completed = count >= target
            WateeraOutlinedCard(
                containerColor = if (completed) colors.surfaceMintTint else colors.surfaceCard,
                cornerRadius = 16.dp,
                onClick = { count = if (count >= target) 0 else count + 1 }
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.primaryEmerald)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            WateeraPillBadge(
                                text = "$count / $target",
                                containerColor = if (completed) colors.primaryEmerald else colors.secondaryLilac,
                                contentColor = if (completed) colors.onPrimaryEmerald else colors.onSecondaryLilac,
                                bordered = false
                            )
                            if (count > 0) {
                                Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp).clickable { count = 0 }
                                )
                            }
                        }
                    }
                    Text(body, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
            }
        }
    }
}
