package com.wateera.app.feature.settings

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
import com.wateera.app.feature.WateeraUiState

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
    onOpenTrash: () -> Unit,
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
            text = { OutlinedTextField(nameInput, { nameInput = it }, singleLine = true) },
            confirmButton = { TextButton({ onUpdateUserName(nameInput); showNameDialog = false }) { Text(stringResource(R.string.action_save_changes)) } },
            dismissButton = { TextButton({ showNameDialog = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(stringResource(R.string.pref_privacy)) },
            text = { Text(stringResource(R.string.privacy_dialog_body)) },
            confirmButton = { TextButton({ showPrivacyDialog = false }) { Text(stringResource(R.string.action_ok)) } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.canvasBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { WateeraScreenHeader(stringResource(R.string.nav_settings), onSearchClick = {}, onNotificationClick = {}) }

        item {
            WateeraPillBadge(stringResource(R.string.section_general), colors.darkPillBg, colors.darkPillText, bordered = false)
            Spacer(modifier = Modifier.height(8.dp))
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    SettingsRow(Icons.Rounded.Person, colors.surfaceMintTint, colors.primaryEmerald, stringResource(R.string.pref_profile_name), stringResource(R.string.pref_profile_name_desc), prefs.userName) { showNameDialog = true }
                    HorizontalDivider(color = colors.dividerSubtle)
                    SettingsRow(Icons.Rounded.Language, colors.primaryEmerald, colors.onPrimaryEmerald, stringResource(R.string.pref_language), stringResource(R.string.pref_language_desc), if (prefs.languageCode == "ar") "العربية" else "English", onToggleLanguage)
                    HorizontalDivider(color = colors.dividerSubtle)
                    SettingsRow(Icons.Rounded.DarkMode, colors.secondaryLilac, colors.onSecondaryLilac, stringResource(R.string.pref_theme), stringResource(R.string.pref_theme_desc), prefs.themeMode, onCycleTheme)
                    HorizontalDivider(color = colors.dividerSubtle)
                    SettingsRow(Icons.Rounded.Palette, colors.tertiaryLime, colors.onTertiaryLime, stringResource(R.string.pref_accent), stringResource(R.string.pref_accent_desc), prefs.accentPreset, onCycleAccent)
                }
            }
        }

        item {
            WateeraPillBadge(stringResource(R.string.section_preferences), colors.darkPillBg, colors.darkPillText, bordered = false)
            Spacer(modifier = Modifier.height(8.dp))
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    SettingsSwitchRow(Icons.Rounded.CalendarMonth, colors.secondaryLilac, colors.onSecondaryLilac, stringResource(R.string.pref_calendar_display), stringResource(R.string.pref_calendar_desc), prefs.dualHijriCalendar, onToggleHijri)
                    HorizontalDivider(color = colors.dividerSubtle)
                    SettingsSwitchRow(Icons.Rounded.AccountBalanceWallet, colors.tertiaryLime, colors.onTertiaryLime, stringResource(R.string.pref_finance_module), stringResource(R.string.pref_finance_desc), prefs.financeModuleEnabled, onToggleFinance)
                    HorizontalDivider(color = colors.dividerSubtle)
                    SettingsRow(Icons.Rounded.CloudSync, colors.primaryEmerald, colors.onPrimaryEmerald, stringResource(R.string.pref_cloud_sync), stringResource(R.string.pref_cloud_sync_desc), stringResource(R.string.export_json_badge)) {
                        onExportJsonBackup { jsonText ->
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/json"
                                putExtra(Intent.EXTRA_SUBJECT, "wateera_backup_v2.json")
                                putExtra(Intent.EXTRA_TEXT, jsonText)
                            }
                            context.startActivity(Intent.createChooser(intent, "Wateera Backup"))
                        }
                    }
                    HorizontalDivider(color = colors.dividerSubtle)
                    SettingsRow(Icons.Rounded.DeleteOutline, colors.secondaryLilac, colors.onSecondaryLilac, stringResource(R.string.pref_trash), stringResource(R.string.pref_trash_desc, state.deletedTasks.size), "${state.deletedTasks.size}", onOpenTrash)
                }
            }
        }

        item {
            WateeraPillBadge(stringResource(R.string.section_system), colors.darkPillBg, colors.darkPillText, bordered = false)
            Spacer(modifier = Modifier.height(8.dp))
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    SettingsSwitchRow(Icons.Rounded.Fingerprint, colors.tertiaryLime, colors.onTertiaryLime, stringResource(R.string.pref_app_lock), stringResource(R.string.pref_app_lock_desc), prefs.biometricLockEnabled, onToggleBiometric)
                    HorizontalDivider(color = colors.dividerSubtle)
                    SettingsRow(Icons.Rounded.Storage, colors.primaryEmerald, colors.onPrimaryEmerald, stringResource(R.string.pref_storage), stringResource(R.string.pref_storage_desc, state.tasks.size, state.habitsWithStats.size, state.notes.size), "v2.0.0") {}
                    HorizontalDivider(color = colors.dividerSubtle)
                    SettingsSwitchRow(Icons.Rounded.SystemUpdate, colors.primaryEmerald, colors.onPrimaryEmerald, stringResource(R.string.pref_auto_update), stringResource(R.string.pref_auto_update_desc), prefs.autoCheckUpdates, onToggleAutoUpdate)
                    HorizontalDivider(color = colors.dividerSubtle)
                    val updateTrailing = when (val u = updateState) {
                        is com.wateera.app.core.update.UpdateCheckState.Checking -> stringResource(R.string.update_status_checking)
                        is com.wateera.app.core.update.UpdateCheckState.UpToDate -> stringResource(R.string.update_status_up_to_date)
                        is com.wateera.app.core.update.UpdateCheckState.UpdateAvailable -> stringResource(R.string.update_status_available, u.latestVersion)
                        is com.wateera.app.core.update.UpdateCheckState.Error -> stringResource(R.string.update_status_error)
                        else -> "v${com.wateera.app.BuildConfig.VERSION_NAME}"
                    }
                    SettingsRow(Icons.Rounded.Refresh, colors.secondaryLilac, colors.onSecondaryLilac, stringResource(R.string.pref_check_updates), stringResource(R.string.pref_check_updates_desc), updateTrailing, onCheckForUpdates)
                    HorizontalDivider(color = colors.dividerSubtle)
                    SettingsRow(Icons.Rounded.Shield, colors.secondaryLilac, colors.onSecondaryLilac, stringResource(R.string.pref_privacy), stringResource(R.string.pref_privacy_desc), "100%") { showPrivacyDialog = true }
                }
            }
        }
    }
}

@Composable
private fun SettingsRow(icon: ImageVector, tileBg: Color, tileTint: Color, title: String, subtitle: String, trailingText: String, onClick: () -> Unit) {
    val colors = WateeraTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        WateeraColoredIconTile(icon, tileBg, tileTint, 38.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        Text(trailingText, style = MaterialTheme.typography.labelMedium, color = colors.primaryEmerald)
    }
}

@Composable
private fun SettingsSwitchRow(icon: ImageVector, tileBg: Color, tileTint: Color, title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val colors = WateeraTheme.colors
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        WateeraColoredIconTile(icon, tileBg, tileTint, 38.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, colors = SwitchDefaults.colors(checkedTrackColor = colors.primaryEmerald))
    }
}
