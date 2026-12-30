package com.wateera.app.feature.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wateera.app.BuildConfig
import com.wateera.app.R
import com.wateera.app.core.auth.GoogleAccountSyncManager
import com.wateera.app.core.designsystem.*
import com.wateera.app.core.notifications.AdminBroadcastManager
import com.wateera.app.core.update.UpdateCheckState
import com.wateera.app.data.local.UserPrefs
import com.wateera.app.data.work.WateeraSyncWorker
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    prefs: UserPrefs,
    updateState: UpdateCheckState = UpdateCheckState.Idle,
    onToggleAutoUpdate: (Boolean) -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    onOpenTrash: () -> Unit,
    onOpenLifeHub: () -> Unit = {},
    onOpenAdminBroadcast: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val colors = WateeraTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isArabic = prefs.languageCode == "ar"

    var showNameDialog by remember { mutableStateOf(false) }
    var draftName by remember(prefs.userName) { mutableStateOf(prefs.userName) }
    var showEmailDialog by remember { mutableStateOf(false) }
    var draftEmail by remember(prefs.userEmail) { mutableStateOf(prefs.userEmail) }
    var showThemeGallery by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showSmartSignOutDialog by remember { mutableStateOf(false) }
    var driveBusy by remember { mutableStateOf(false) }
    var googleProfile by remember { mutableStateOf(GoogleAccountSyncManager.getLastSignedInProfile(context)) }

    val effectiveEmail = googleProfile?.email?.ifBlank { prefs.userEmail } ?: prefs.userEmail
    val isMasterAdmin = AdminBroadcastManager.isMasterAdmin(effectiveEmail)

    val exportedMsg = stringResource(R.string.backup_export_success)
    val restoredMsg = stringResource(R.string.backup_restore_success)
    val restoreErr = stringResource(R.string.backup_restore_failed)
    val syncMsg = stringResource(R.string.sync_queued_toast)
    val googleSignedInMsg = stringResource(R.string.google_signin_success)
    val googleSignedOutMsg = stringResource(R.string.google_signout_success)
    val driveUploadOk = stringResource(R.string.drive_backup_success)
    val driveRestoreOk = stringResource(R.string.drive_restore_success)
    val googleCancelledMsg = stringResource(R.string.google_signin_cancelled)
    val driveBackupFailMsg = stringResource(R.string.drive_backup_failed)
    val driveRestoreFailMsg = stringResource(R.string.drive_restore_failed)

    val googleSignInLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        GoogleAccountSyncManager.parseSignInResult(result.data).onSuccess { profile ->
            googleProfile = profile
            viewModel.setUserName(profile.displayName)
            viewModel.setUserEmail(profile.email)
            Toast.makeText(context, "$googleSignedInMsg (${profile.email})", Toast.LENGTH_SHORT).show()
        }.onFailure { err ->
            Toast.makeText(context, err.localizedMessage ?: googleCancelledMsg, Toast.LENGTH_LONG).show()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            viewModel.exportBackupJson { payload ->
                runCatching { context.contentResolver.openOutputStream(uri)?.use { it.write(payload.toByteArray()) } }
                Toast.makeText(context, exportedMsg, Toast.LENGTH_SHORT).show()
            }
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val content = runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull()
            if (!content.isNullOrBlank()) {
                viewModel.restoreBackupJson(content) { ok ->
                    Toast.makeText(context, if (ok) restoredMsg else restoreErr, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    if (showNameDialog) {
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text(stringResource(R.string.pref_display_name)) },
            text = { OutlinedTextField(draftName, { draftName = it }, singleLine = true) },
            confirmButton = { TextButton({ viewModel.setUserName(draftName); showNameDialog = false }) { Text(stringResource(R.string.action_save_changes)) } },
            dismissButton = { TextButton({ showNameDialog = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }

    if (showEmailDialog) {
        AlertDialog(
            onDismissRequest = { showEmailDialog = false },
            title = { Text(stringResource(R.string.pref_account_email)) },
            text = { OutlinedTextField(draftEmail, { draftEmail = it }, singleLine = true, placeholder = { Text("name@gmail.com") }) },
            confirmButton = { TextButton({ viewModel.setUserEmail(draftEmail); showEmailDialog = false }) { Text(stringResource(R.string.action_save_changes)) } },
            dismissButton = { TextButton({ showEmailDialog = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }

    // Visual 10-Theme Gallery Dialog (inspired by Obsidian, Bear, Things 3, Catppuccin, Nord, Solarized, Dracula)
    if (showThemeGallery) {
        AlertDialog(
            onDismissRequest = { showThemeGallery = false },
            title = { Text(stringResource(R.string.theme_gallery_title)) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 420.dp)) {
                    items(WateeraThemeCatalog.size) { idx ->
                        val item = WateeraThemeCatalog[idx]
                        val selected = prefs.accentPreset.equals(item.id, ignoreCase = true)
                        Surface(
                            onClick = { viewModel.setAccentPreset(item.id); showThemeGallery = false },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) colors.surfaceMintTint else colors.surfaceCard,
                            border = BorderStroke(if (selected) 2.dp else 1.2.dp, if (selected) colors.primaryEmerald else colors.inkOutline)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(Modifier.size(20.dp).clip(CircleShape).background(item.swatchPrimary).border(1.dp, colors.inkOutline, CircleShape))
                                    Box(Modifier.size(16.dp).clip(CircleShape).background(item.swatchSecondary).border(1.dp, colors.inkOutline, CircleShape))
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(if (isArabic) item.nameAr else item.nameEn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                                    Text(item.inspiration, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                                if (selected) Icon(Icons.Rounded.CheckCircle, null, tint = colors.primaryEmerald)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton({ showThemeGallery = false }) { Text(stringResource(R.string.action_close)) } }
        )
    }

    
    if (showSmartSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSmartSignOutDialog = false },
            title = { Text(stringResource(R.string.smart_signout_title)) },
            text = { Text(stringResource(R.string.smart_signout_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showSmartSignOutDialog = false
                    driveBusy = true
                    viewModel.exportBackupJson { payload ->
                        scope.launch {
                            GoogleAccountSyncManager.uploadBackupToDrive(context, payload)
                            driveBusy = false
                            GoogleAccountSyncManager.signOut(context) {
                                googleProfile = null
                                Toast.makeText(context, googleSignedOutMsg, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }) { Text(stringResource(R.string.smart_signout_backup_exit)) }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        showSmartSignOutDialog = false
                        GoogleAccountSyncManager.signOut(context) {
                            googleProfile = null
                            Toast.makeText(context, googleSignedOutMsg, Toast.LENGTH_SHORT).show()
                        }
                    }) { Text(stringResource(R.string.smart_signout_only)) }
                    TextButton(onClick = { showSmartSignOutDialog = false }) { Text(stringResource(R.string.action_cancel)) }
                }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(stringResource(R.string.pref_privacy)) },
            text = { Text(stringResource(R.string.privacy_policy_body)) },
            confirmButton = { TextButton({ showPrivacyDialog = false }) { Text(stringResource(R.string.action_close)) } }
        )
    }

    val currentThemeInfo = remember(prefs.accentPreset) {
        WateeraThemeCatalog.firstOrNull { it.id.equals(prefs.accentPreset, ignoreCase = true) } ?: WateeraThemeCatalog.first()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.canvasBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { WateeraScreenHeader(stringResource(R.string.nav_settings), onSearchClick = onOpenSearch, onNotificationClick = onOpenNotifications) }

        // GENERAL Section (matching 1000955917.jpg)
        item {
            WateeraPillBadge(stringResource(R.string.section_general), colors.darkPillBg, colors.darkPillText, bordered = false)
            Spacer(Modifier.height(8.dp))
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    SetRow(Icons.Rounded.Person, colors.secondaryLilac, colors.onSecondaryLilac, stringResource(R.string.pref_display_name), stringResource(R.string.pref_display_name_desc), prefs.userName) { showNameDialog = true }
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.Language, colors.primaryEmerald, colors.onPrimaryEmerald, stringResource(R.string.pref_language), stringResource(R.string.pref_language_desc), if (isArabic) "العربية" else "English", viewModel::toggleLanguage)
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.Contrast, colors.secondaryLilac, colors.onSecondaryLilac, stringResource(R.string.pref_theme), stringResource(R.string.pref_theme_desc), WateeraLabelFormatter.formatThemeMode(prefs.themeMode, isArabic), viewModel::cycleTheme)
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.Palette, colors.tertiaryLime, colors.onTertiaryLime, stringResource(R.string.theme_gallery_title), stringResource(R.string.theme_gallery_desc), if (isArabic) currentThemeInfo.nameAr else currentThemeInfo.nameEn) { showThemeGallery = true }
                }
            }
        }

        // GOOGLE CLOUD SYNC (100% Free Per-User Google Drive AppData)
        item {
            WateeraPillBadge(stringResource(R.string.section_google_cloud), colors.darkPillBg, colors.darkPillText, bordered = false)
            Spacer(Modifier.height(8.dp))
            WateeraOutlinedCard(containerColor = colors.surfaceMintTint, cornerRadius = 18.dp) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        WateeraColoredIconTile(Icons.Rounded.CloudDone, colors.primaryEmerald, colors.onPrimaryEmerald, 40.dp)
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = googleProfile?.displayName ?: stringResource(R.string.google_signin_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = googleProfile?.email ?: stringResource(R.string.google_signin_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }

                    if (googleProfile == null) {
                        WateeraPillButton(
                            text = stringResource(R.string.google_btn_signin),
                            onClick = { googleSignInLauncher.launch(GoogleAccountSyncManager.getSignInClient(context).signInIntent) },
                            modifier = Modifier.fillMaxWidth(),
                            filled = true
                        )
                    } else {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WateeraPillButton(
                                text = if (driveBusy) "..." else stringResource(R.string.drive_btn_backup),
                                onClick = {
                                    if (driveBusy) return@WateeraPillButton
                                    driveBusy = true
                                    viewModel.exportBackupJson { payload ->
                                        scope.launch {
                                            val res = GoogleAccountSyncManager.uploadBackupToDrive(context, payload)
                                            driveBusy = false
                                            Toast.makeText(context, res.fold({ driveUploadOk }, { it.message ?: driveBackupFailMsg }), Toast.LENGTH_LONG).show()
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                filled = true
                            )
                            WateeraPillButton(
                                text = if (driveBusy) "..." else stringResource(R.string.drive_btn_restore),
                                onClick = {
                                    if (driveBusy) return@WateeraPillButton
                                    driveBusy = true
                                    scope.launch {
                                        val res = GoogleAccountSyncManager.downloadBackupFromDrive(context)
                                        res.onSuccess { jsonText ->
                                            viewModel.restoreBackupJson(jsonText) { ok ->
                                                driveBusy = false
                                                Toast.makeText(context, if (ok) driveRestoreOk else restoreErr, Toast.LENGTH_LONG).show()
                                            }
                                        }.onFailure { err ->
                                            driveBusy = false
                                            Toast.makeText(context, err.message ?: driveRestoreFailMsg, Toast.LENGTH_LONG).show()
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                filled = false
                            )
                        }
                        TextButton(onClick = { showSmartSignOutDialog = true }) { Text(stringResource(R.string.google_btn_signout), color = colors.dangerMuted) }
                    }
                }
            }
        }

        // PREFERENCES Section (matching 1000955917.jpg)
        item {
            WateeraPillBadge(stringResource(R.string.section_preferences), colors.darkPillBg, colors.darkPillText, bordered = false)
            Spacer(Modifier.height(8.dp))
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    SetSwitch(Icons.Rounded.CalendarMonth, colors.secondaryLilac, colors.onSecondaryLilac, stringResource(R.string.pref_calendar_display), stringResource(R.string.pref_calendar_desc), prefs.dualHijriCalendar, viewModel::setDualHijri)
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetSwitch(Icons.Rounded.AccountBalanceWallet, colors.tertiaryLime, colors.onTertiaryLime, stringResource(R.string.pref_finance_module), stringResource(R.string.pref_finance_desc), prefs.financeModuleEnabled, viewModel::setFinanceEnabled)
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.Widgets, colors.primaryEmerald, colors.onPrimaryEmerald, stringResource(R.string.life_hub), stringResource(R.string.life_hub_shortcut_desc), stringResource(R.string.action_open), onOpenLifeHub)
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.SaveAlt, colors.primaryEmerald, colors.onPrimaryEmerald, stringResource(R.string.pref_backup_export), stringResource(R.string.pref_backup_export_desc), stringResource(R.string.export_json_badge)) {
                        exportLauncher.launch("wateera_backup_v4.json")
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

        // SYSTEM Section (matching 1000955917.jpg)
        item {
            WateeraPillBadge(stringResource(R.string.section_system), colors.darkPillBg, colors.darkPillText, bordered = false)
            Spacer(Modifier.height(8.dp))
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    SetSwitch(Icons.Rounded.Fingerprint, colors.tertiaryLime, colors.onTertiaryLime, stringResource(R.string.pref_app_lock), stringResource(R.string.pref_app_lock_desc), prefs.biometricLockEnabled, viewModel::setBiometricLock)
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.Storage, colors.primaryEmerald, colors.onPrimaryEmerald, stringResource(R.string.pref_storage), stringResource(R.string.pref_storage_desc, stats.tasksCount, stats.habitsCount, stats.notesCount), "v${BuildConfig.VERSION_NAME}") {}
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetSwitch(Icons.Rounded.SystemUpdate, colors.primaryEmerald, colors.onPrimaryEmerald, stringResource(R.string.pref_auto_update), stringResource(R.string.pref_auto_update_desc), prefs.autoCheckUpdates, onToggleAutoUpdate)
                    HorizontalDivider(color = colors.dividerSubtle)
                    val updateTrailing = when (val u = updateState) {
                        is UpdateCheckState.Checking -> stringResource(R.string.update_status_checking)
                        is UpdateCheckState.UpToDate -> stringResource(R.string.update_status_up_to_date)
                        is UpdateCheckState.UpdateAvailable -> stringResource(R.string.update_status_available, u.latestVersion)
                        is UpdateCheckState.Error -> stringResource(R.string.update_status_error)
                        else -> "v${BuildConfig.VERSION_NAME}"
                    }
                    SetRow(Icons.Rounded.Refresh, colors.secondaryLilac, colors.onSecondaryLilac, stringResource(R.string.pref_check_updates), stringResource(R.string.pref_check_updates_desc), updateTrailing, onCheckForUpdates)
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.Shield, colors.secondaryLilac, colors.onSecondaryLilac, stringResource(R.string.pref_privacy), stringResource(R.string.pref_privacy_desc), "100%") { showPrivacyDialog = true }
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.Email, colors.primaryEmerald, colors.onPrimaryEmerald, stringResource(R.string.pref_account_email), stringResource(R.string.pref_account_email_desc), effectiveEmail.ifBlank { "—" }) { showEmailDialog = true }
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
            Surface(shape = CircleShape, color = colors.surfaceMintTint, modifier = Modifier.size(22.dp)) {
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
