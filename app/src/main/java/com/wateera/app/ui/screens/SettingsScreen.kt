package com.wateera.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wateera.app.R
import com.wateera.app.core.designsystem.*
import com.wateera.app.ui.viewmodel.WateeraUiState

@Composable
fun SettingsScreen(
    state: WateeraUiState,
    updateState: com.wateera.app.core.update.UpdateCheckState = com.wateera.app.core.update.UpdateCheckState.Idle,
    onUpdateUserName: (String) -> Unit,
    onToggleLanguage: () -> Unit,
    onCycleTheme: () -> Unit,
    onCycleAccent: () -> Unit,
    onToggleHijri: (Boolean) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleFinance: (Boolean) -> Unit,
    onToggleAutoUpdate: (Boolean) -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    onExportJsonBackup: ((String) -> Unit) -> Unit
) {
    val colors = WateeraTheme.colors
    val prefs = state.prefs
    val context = LocalContext.current

    var showNameDialog by remember { mutableStateOf(false) }
    var nameInput by remember(prefs.userName) { mutableStateOf(prefs.userName) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    if (showNameDialog) {
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text(stringResource(R.string.pref_profile_name)) },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateUserName(nameInput)
                    showNameDialog = false
                }) { Text(stringResource(R.string.action_save_changes)) }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(stringResource(R.string.pref_privacy)) },
            text = { Text(stringResource(R.string.privacy_dialog_body)) },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text(stringResource(R.string.action_ok))
                }
            }
        )
    }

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
                        icon = Icons.Rounded.Person,
                        tileBg = colors.surfaceMintTint,
                        tileTint = colors.primaryEmerald,
                        title = stringResource(R.string.pref_profile_name),
                        subtitle = stringResource(R.string.pref_profile_name_desc),
                        trailingText = prefs.userName,
                        onClick = { showNameDialog = true }
                    )
                    HorizontalDivider(color = colors.dividerSubtle)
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
                        trailingText = stringResource(R.string.export_json_badge),
                        onClick = {
                            onExportJsonBackup { jsonText ->
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_SUBJECT, "wateera_backup.json")
                                    putExtra(Intent.EXTRA_TEXT, jsonText)
                                }
                                context.startActivity(Intent.createChooser(intent, "Wateera Backup"))
                            }
                        }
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
                        subtitle = stringResource(
                            R.string.pref_storage_desc,
                            state.tasks.size,
                            state.habits.size,
                            state.notes.size
                        ),
                        trailingText = "v1.1.0",
                        onClick = {}
                    )
                    HorizontalDivider(color = colors.dividerSubtle)
                    SettingsSwitchRow(
                        icon = Icons.Rounded.SystemUpdate,
                        tileBg = colors.primaryEmerald,
                        tileTint = colors.onPrimaryEmerald,
                        title = stringResource(R.string.pref_auto_update),
                        subtitle = stringResource(R.string.pref_auto_update_desc),
                        checked = prefs.autoCheckUpdates,
                        onCheckedChange = onToggleAutoUpdate
                    )
                    HorizontalDivider(color = colors.dividerSubtle)
                    val updateTrailing = when (val u = updateState) {
                        is com.wateera.app.core.update.UpdateCheckState.Checking ->
                            stringResource(R.string.update_status_checking)
                        is com.wateera.app.core.update.UpdateCheckState.UpToDate ->
                            stringResource(R.string.update_status_up_to_date)
                        is com.wateera.app.core.update.UpdateCheckState.UpdateAvailable ->
                            stringResource(R.string.update_status_available, u.latestVersion)
                        is com.wateera.app.core.update.UpdateCheckState.Error ->
                            stringResource(R.string.update_status_error)
                        else -> "v${com.wateera.app.BuildConfig.VERSION_NAME}"
                    }
                    SettingsRow(
                        icon = Icons.Rounded.Refresh,
                        tileBg = colors.secondaryLilac,
                        tileTint = colors.onSecondaryLilac,
                        title = stringResource(R.string.pref_check_updates),
                        subtitle = stringResource(R.string.pref_check_updates_desc),
                        trailingText = updateTrailing,
                        onClick = onCheckForUpdates
                    )
                    HorizontalDivider(color = colors.dividerSubtle)
                    SettingsRow(
                        icon = Icons.Rounded.Shield,
                        tileBg = colors.secondaryLilac,
                        tileTint = colors.onSecondaryLilac,
                        title = stringResource(R.string.pref_privacy),
                        subtitle = stringResource(R.string.pref_privacy_desc),
                        trailingText = "100%",
                        onClick = { showPrivacyDialog = true }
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
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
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
