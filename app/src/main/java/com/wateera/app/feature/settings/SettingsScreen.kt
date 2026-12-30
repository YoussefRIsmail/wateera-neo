package com.wateera.app.feature.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wateera.app.R
import com.wateera.app.core.designsystem.*
import com.wateera.app.data.local.UserPrefs
import com.wateera.app.data.work.WateeraSyncWorker

@Composable
fun SettingsScreen(
    prefs: UserPrefs,
    updateState: com.wateera.app.core.update.UpdateCheckState = com.wateera.app.core.update.UpdateCheckState.Idle,
    onToggleAutoUpdate: (Boolean) -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    onOpenTrash: () -> Unit,
    onOpenAdminBroadcast: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val colors = WateeraTheme.colors
    val context = LocalContext.current
    var showNameDialog by remember { mutableStateOf(false) }
    var showEmailDialog by remember { mutableStateOf(false) }
    var draftEmail by remember(prefs.userEmail) { mutableStateOf(prefs.userEmail) }
    val isMasterAdmin = com.wateera.app.core.notifications.AdminBroadcastManager.isMasterAdmin(prefs.userEmail)
    var nameInput by remember(prefs.userName) { mutableStateOf(prefs.userName) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    val savedMsg = stringResource(R.string.backup_saved_msg)
    val restoredMsg = stringResource(R.string.backup_restored_msg)
    val syncMsg = stringResource(R.string.sync_queued_msg)

    // Real Android SAF Backup Export (CreateDocument)
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            viewModel.exportBackupJson { jsonText ->
                context.contentResolver.openOutputStream(uri)?.use { it.write(jsonText.toByteArray()) }
                Toast.makeText(context, savedMsg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Real Android SAF Backup Restore (OpenDocument)
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val jsonText = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (jsonText.isNotBlank()) {
                viewModel.restoreBackupJson(jsonText) { ok ->
                    if (ok) Toast.makeText(context, restoredMsg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    if (showNameDialog) {
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text(stringResource(R.string.pref_profile_name)) },
            text = { OutlinedTextField(nameInput, { nameInput = it }, singleLine = true) },
            confirmButton = { TextButton({ viewModel.setUserName(nameInput); showNameDialog = false }) { Text(stringResource(R.string.action_save_changes)) } },
            dismissButton = { TextButton({ showNameDialog = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
    
    if (showEmailDialog) {
        AlertDialog(
            onDismissRequest = { showEmailDialog = false },
            title = { Text(stringResource(R.string.pref_account_email)) },
            text = { OutlinedTextField(draftEmail, { draftEmail = it }, singleLine = true, placeholder = { Text("name@example.com") }) },
            confirmButton = { TextButton({ viewModel.setUserEmail(draftEmail); showEmailDialog = false }) { Text(stringResource(R.string.action_save_changes)) } },
            dismissButton = { TextButton({ showEmailDialog = false }) { Text(stringResource(R.string.action_cancel)) } }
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
        item { WateeraScreenHeader(stringResource(R.string.nav_settings), onSearchClick = onOpenSearch, onNotificationClick = onOpenNotifications) }

        item {
            WateeraPillBadge(stringResource(R.string.section_general), colors.darkPillBg, colors.darkPillText, bordered = false)
            Spacer(Modifier.height(8.dp))
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    SetRow(Icons.Rounded.Person, colors.surfaceMintTint, colors.primaryEmerald, stringResource(R.string.pref_profile_name), stringResource(R.string.pref_profile_name_desc), prefs.userName) { showNameDialog = true }
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.Language, colors.primaryEmerald, colors.onPrimaryEmerald, stringResource(R.string.pref_language), stringResource(R.string.pref_language_desc), if (prefs.languageCode == "ar") "العربية" else "English", viewModel::toggleLanguage)
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.DarkMode, colors.secondaryLilac, colors.onSecondaryLilac, stringResource(R.string.pref_theme), stringResource(R.string.pref_theme_desc), prefs.themeMode, viewModel::cycleTheme)
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.Palette, colors.tertiaryLime, colors.onTertiaryLime, stringResource(R.string.pref_accent), stringResource(R.string.pref_accent_desc), prefs.accentPreset, viewModel::cycleAccent)
                }
            }
        }

        item {
            WateeraPillBadge(stringResource(R.string.section_preferences), colors.darkPillBg, colors.darkPillText, bordered = false)
            Spacer(Modifier.height(8.dp))
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    SetSwitch(Icons.Rounded.CalendarMonth, colors.secondaryLilac, colors.onSecondaryLilac, stringResource(R.string.pref_calendar_display), stringResource(R.string.pref_calendar_desc), prefs.dualHijriCalendar, viewModel::setDualHijri)
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetSwitch(Icons.Rounded.AccountBalanceWallet, colors.tertiaryLime, colors.onTertiaryLime, stringResource(R.string.pref_finance_module), stringResource(R.string.pref_finance_desc), prefs.financeModuleEnabled, viewModel::setFinanceEnabled)
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.SaveAlt, colors.primaryEmerald, colors.onPrimaryEmerald, stringResource(R.string.pref_backup_export), stringResource(R.string.pref_backup_export_desc), stringResource(R.string.export_json_badge)) {
                        exportLauncher.launch("wateera_backup_v3.json")
                    }
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.Restore, colors.secondaryLilac, colors.onSecondaryLilac, stringResource(R.string.pref_backup_restore), stringResource(R.string.pref_backup_restore_desc), stringResource(R.string.restore_json_badge)) {
                        restoreLauncher.launch(arrayOf("application/json", "text/plain"))
                    }
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.CloudSync, colors.tertiaryLime, colors.onTertiaryLime, stringResource(R.string.pref_sync_queue), stringResource(R.string.pref_sync_queue_desc, stats.pendingSyncOps), stringResource(R.string.sync_now_badge)) {
                        WateeraSyncWorker.enqueueNow(context)
                        viewModel.triggerLocalSyncClear()
                        Toast.makeText(context, syncMsg, Toast.LENGTH_SHORT).show()
                    }
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.DeleteOutline, colors.secondaryLilac, colors.onSecondaryLilac, stringResource(R.string.pref_trash), stringResource(R.string.pref_trash_desc, stats.archivedTasks.size, stats.deletedTasks.size), "${stats.archivedTasks.size + stats.deletedTasks.size}", onOpenTrash)
                }
            }
        }

        item {
            WateeraPillBadge(stringResource(R.string.section_system), colors.darkPillBg, colors.darkPillText, bordered = false)
            Spacer(Modifier.height(8.dp))
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    SetSwitch(Icons.Rounded.Fingerprint, colors.tertiaryLime, colors.onTertiaryLime, stringResource(R.string.pref_app_lock), stringResource(R.string.pref_app_lock_desc), prefs.biometricLockEnabled, viewModel::setBiometricLock)
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.Storage, colors.primaryEmerald, colors.onPrimaryEmerald, stringResource(R.string.pref_storage), stringResource(R.string.pref_storage_desc, stats.tasksCount, stats.habitsCount, stats.notesCount), "v${com.wateera.app.BuildConfig.VERSION_NAME}") {}
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetSwitch(Icons.Rounded.SystemUpdate, colors.primaryEmerald, colors.onPrimaryEmerald, stringResource(R.string.pref_auto_update), stringResource(R.string.pref_auto_update_desc), prefs.autoCheckUpdates, onToggleAutoUpdate)
                    HorizontalDivider(color = colors.dividerSubtle)
                    val updateTrailing = when (val u = updateState) {
                        is com.wateera.app.core.update.UpdateCheckState.Checking -> stringResource(R.string.update_status_checking)
                        is com.wateera.app.core.update.UpdateCheckState.UpToDate -> stringResource(R.string.update_status_up_to_date)
                        is com.wateera.app.core.update.UpdateCheckState.UpdateAvailable -> stringResource(R.string.update_status_available, u.latestVersion)
                        is com.wateera.app.core.update.UpdateCheckState.Error -> stringResource(R.string.update_status_error)
                        else -> "v${com.wateera.app.BuildConfig.VERSION_NAME}"
                    }
                    SetRow(Icons.Rounded.Refresh, colors.secondaryLilac, colors.onSecondaryLilac, stringResource(R.string.pref_check_updates), stringResource(R.string.pref_check_updates_desc), updateTrailing, onCheckForUpdates)
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.Shield, colors.secondaryLilac, colors.onSecondaryLilac, stringResource(R.string.pref_privacy), stringResource(R.string.pref_privacy_desc), "100%") { showPrivacyDialog = true }
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.Email, colors.primaryEmerald, colors.onPrimaryEmerald, stringResource(R.string.pref_account_email), stringResource(R.string.pref_account_email_desc), prefs.userEmail.ifBlank { "—" }) { showEmailDialog = true }
                    if (isMasterAdmin) {
                        HorizontalDivider(color = colors.dividerSubtle)
                        SetRow(Icons.Rounded.Campaign, colors.tertiaryLime, colors.onTertiaryLime, stringResource(R.string.admin_broadcast_title), stringResource(R.string.admin_broadcast_row_desc), "ADMIN", onOpenAdminBroadcast)
                    }

                }
            }
        }
    }
}

@Composable
private fun SetRow(icon: ImageVector, tileBg: Color, tileTint: Color, title: String, subtitle: String, trailingText: String, onClick: () -> Unit) {
    val colors = WateeraTheme.colors
    Row(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        WateeraColoredIconTile(icon, tileBg, tileTint, 38.dp)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(trailingText, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
            Surface(shape = androidx.compose.foundation.shape.CircleShape, color = colors.surfaceMintTint, modifier = Modifier.size(22.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Text("›", style = MaterialTheme.typography.labelMedium, color = colors.primaryEmerald)
                }
            }
        }
    }
}

@Composable
private fun SetSwitch(icon: ImageVector, tileBg: Color, tileTint: Color, title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val colors = WateeraTheme.colors
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        WateeraColoredIconTile(icon, tileBg, tileTint, 38.dp)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, colors = SwitchDefaults.colors(checkedTrackColor = colors.primaryEmerald))
    }
}
