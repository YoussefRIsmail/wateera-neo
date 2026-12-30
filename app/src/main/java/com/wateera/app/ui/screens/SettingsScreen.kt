package com.wateera.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wateera.app.R
import com.wateera.app.core.designsystem.*
import com.wateera.app.ui.viewmodel.WateeraUiState

@Composable
fun SettingsScreen(
    state: WateeraUiState,
    onToggleLanguage: () -> Unit,
    onCycleTheme: () -> Unit,
    onCycleAccent: () -> Unit,
    onToggleHijri: (Boolean) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleFinance: (Boolean) -> Unit
) {
    val colors = WateeraTheme.colors
    val prefs = state.prefs

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            WateeraScreenHeader(
                title = stringResource(R.string.nav_settings),
                onSearchClick = {},
                onNotificationClick = {}
            )
        }

        // GENERAL
        item {
            WateeraPillBadge(
                text = stringResource(R.string.section_general),
                containerColor = colors.darkPillBg,
                contentColor = colors.darkPillText,
                bordered = false
            )
            Spacer(modifier = Modifier.height(8.dp))
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    SettingsRow(
                        icon = Icons.Rounded.Language,
                        tileBg = colors.primaryEmerald,
                        tileTint = colors.onPrimaryEmerald,
                        title = stringResource(R.string.pref_language),
                        subtitle = stringResource(R.string.pref_language_desc),
                        trailingText = if (prefs.languageCode == "ar") "العربية" else "English",
                        onClick = onToggleLanguage
                    )
                    HorizontalDivider(color = colors.dividerSubtle)
                    SettingsRow(
                        icon = Icons.Rounded.DarkMode,
                        tileBg = colors.secondaryLilac,
                        tileTint = colors.onSecondaryLilac,
                        title = stringResource(R.string.pref_theme),
                        subtitle = stringResource(R.string.pref_theme_desc),
                        trailingText = prefs.themeMode,
                        onClick = onCycleTheme
                    )
                    HorizontalDivider(color = colors.dividerSubtle)
                    SettingsRow(
                        icon = Icons.Rounded.Palette,
                        tileBg = colors.tertiaryLime,
                        tileTint = colors.onTertiaryLime,
                        title = stringResource(R.string.pref_accent),
                        subtitle = stringResource(R.string.pref_accent_desc),
                        trailingText = prefs.accentPreset,
                        onClick = onCycleAccent
                    )
                }
            }
        }

        // PREFERENCES
        item {
            WateeraPillBadge(
                text = stringResource(R.string.section_preferences),
                containerColor = colors.darkPillBg,
                contentColor = colors.darkPillText,
                bordered = false
            )
            Spacer(modifier = Modifier.height(8.dp))
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    SettingsSwitchRow(
                        icon = Icons.Rounded.CalendarMonth,
                        tileBg = colors.secondaryLilac,
                        tileTint = colors.onSecondaryLilac,
                        title = stringResource(R.string.pref_calendar_display),
                        subtitle = stringResource(R.string.pref_calendar_desc),
                        checked = prefs.dualHijriCalendar,
                        onCheckedChange = onToggleHijri
                    )
                    HorizontalDivider(color = colors.dividerSubtle)
                    SettingsSwitchRow(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        tileBg = colors.tertiaryLime,
                        tileTint = colors.onTertiaryLime,
                        title = stringResource(R.string.pref_finance_module),
                        subtitle = stringResource(R.string.pref_finance_desc),
                        checked = prefs.financeModuleEnabled,
                        onCheckedChange = onToggleFinance
                    )
                    HorizontalDivider(color = colors.dividerSubtle)
                    SettingsRow(
                        icon = Icons.Rounded.CloudSync,
                        tileBg = colors.primaryEmerald,
                        tileTint = colors.onPrimaryEmerald,
                        title = stringResource(R.string.pref_cloud_sync),
                        subtitle = stringResource(R.string.pref_cloud_sync_desc),
                        trailingText = stringResource(R.string.local_first_badge),
                        onClick = {}
                    )
                }
            }
        }

        // SYSTEM
        item {
            WateeraPillBadge(
                text = stringResource(R.string.section_system),
                containerColor = colors.darkPillBg,
                contentColor = colors.darkPillText,
                bordered = false
            )
            Spacer(modifier = Modifier.height(8.dp))
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Fingerprint,
                        tileBg = colors.tertiaryLime,
                        tileTint = colors.onTertiaryLime,
                        title = stringResource(R.string.pref_app_lock),
                        subtitle = stringResource(R.string.pref_app_lock_desc),
                        checked = prefs.biometricLockEnabled,
                        onCheckedChange = onToggleBiometric
                    )
                    HorizontalDivider(color = colors.dividerSubtle)
                    SettingsRow(
                        icon = Icons.Rounded.Storage,
                        tileBg = colors.primaryEmerald,
                        tileTint = colors.onPrimaryEmerald,
                        title = stringResource(R.string.pref_storage),
                        subtitle = stringResource(R.string.pref_storage_desc),
                        trailingText = "Room DB",
                        onClick = {}
                    )
                    HorizontalDivider(color = colors.dividerSubtle)
                    SettingsRow(
                        icon = Icons.Rounded.Shield,
                        tileBg = colors.secondaryLilac,
                        tileTint = colors.onSecondaryLilac,
                        title = stringResource(R.string.pref_privacy),
                        subtitle = stringResource(R.string.pref_privacy_desc),
                        trailingText = "100% Private",
                        onClick = {}
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    tileBg: Color,
    tileTint: Color,
    title: String,
    subtitle: String,
    trailingText: String,
    onClick: () -> Unit
) {
    val colors = WateeraTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        WateeraColoredIconTile(icon = icon, containerColor = tileBg, iconTint = tileTint, size = 38.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        Text(trailingText, style = MaterialTheme.typography.labelMedium, color = colors.primaryEmerald)
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    tileBg: Color,
    tileTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = WateeraTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        WateeraColoredIconTile(icon = icon, containerColor = tileBg, iconTint = tileTint, size = 38.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = colors.primaryEmerald)
        )
    }
}
