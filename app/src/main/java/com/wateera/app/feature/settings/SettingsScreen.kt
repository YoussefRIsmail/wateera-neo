package com.wateera.app.feature.settings

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wateera.app.BuildConfig
import com.wateera.app.R
import com.wateera.app.core.auth.GoogleAccountSyncManager
import com.wateera.app.core.auth.GoogleSignInOutcome
import com.wateera.app.core.designsystem.WateeraColoredIconTile
import com.wateera.app.core.designsystem.WateeraOutlinedCard
import com.wateera.app.core.designsystem.WateeraPillBadge
import com.wateera.app.core.designsystem.WateeraPillButton
import com.wateera.app.core.designsystem.WateeraProcessingOverlay
import com.wateera.app.core.designsystem.WateeraTheme
import com.wateera.app.core.designsystem.WateeraUserAvatar
import com.wateera.app.core.designsystem.wateeraStaggeredReveal
import com.wateera.app.core.permissions.WateeraPermissionManager
import com.wateera.app.core.update.UpdateCheckState
import com.wateera.app.data.local.UserPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun SettingsScreen(
    prefs: UserPrefs,
    updateState: UpdateCheckState = UpdateCheckState.Idle,
    @Suppress("UNUSED_PARAMETER") onToggleAutoUpdate: (Boolean) -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    onOpenTrash: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onOpenLifeHub: () -> Unit = {},
    onOpenPrayer: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onOpenAdminBroadcast: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onOpenSearch: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onOpenNotifications: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val colors = WateeraTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var googleProfile by remember { mutableStateOf(GoogleAccountSyncManager.getLastSignedInProfile(context)) }
    var notifGranted by remember { mutableStateOf(WateeraPermissionManager.isNotificationPermissionGranted(context)) }
    var batteryOk by remember { mutableStateOf(WateeraPermissionManager.isIgnoringBatteryOptimizations(context)) }
    var busyMessage by remember { mutableStateOf<String?>(null) }
    var showNameDialog by remember { mutableStateOf(false) }
    var draftName by remember(prefs.userName) { mutableStateOf(prefs.userName) }

    val exportedMsg = stringResource(R.string.backup_exported)
    val restoredMsg = stringResource(R.string.backup_restored)
    val restoreErrMsg = stringResource(R.string.backup_restore_error)
    val syncDoneMsg = stringResource(R.string.drive_backup_ok)
    val syncProcessingMsg = stringResource(R.string.processing_drive)

    // Auto-refresh permission states when returning from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notifGranted = WateeraPermissionManager.isNotificationPermissionGranted(context)
                batteryOk = WateeraPermissionManager.isIgnoringBatteryOptimizations(context)
                googleProfile = GoogleAccountSyncManager.getLastSignedInProfile(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val signInLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        when (val outcome = GoogleAccountSyncManager.parseSignInOutcome(context, res.data)) {
            is GoogleSignInOutcome.Success -> {
                googleProfile = outcome.profile
                viewModel.setUserEmail(outcome.profile.email)
                if (prefs.userName.isBlank()) viewModel.setUserName(outcome.profile.displayName)
            }
            is GoogleSignInOutcome.OtherError -> {
                Toast.makeText(context, outcome.message, Toast.LENGTH_SHORT).show()
            }
            else -> Unit
        }
    }

    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    runCatching {
                        val target = File(context.filesDir, "wateera_avatar.jpg")
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            target.outputStream().use { output -> input.copyTo(output) }
                        }
                        if (target.exists() && target.length() > 0) target.absolutePath else null
                    }.getOrNull()
                }
                if (savedPath != null) viewModel.setProfilePhotoPath(savedPath)
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            viewModel.exportBackupJson { payload ->
                scope.launch(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { it.write(payload.toByteArray()) }
                    }
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, exportedMsg, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val content = withContext(Dispatchers.IO) {
                    runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull()
                }
                if (!content.isNullOrBlank()) {
                    viewModel.restoreBackupJson(content) { ok ->
                        Toast.makeText(context, if (ok) restoredMsg else restoreErrMsg, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    if (showNameDialog) {
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text(stringResource(R.string.pref_display_name)) },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.setUserName(draftName.trim()); showNameDialog = false }) {
                    Text(stringResource(R.string.action_save_changes))
                }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.nav_account_tab),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary
                )
            }

            // Profile Header Card
            item {
                WateeraOutlinedCard(
                    containerColor = colors.surfaceMintTint,
                    cornerRadius = 22.dp,
                    modifier = Modifier.wateeraStaggeredReveal(0)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { photoLauncher.launch("image/*") }
                        ) {
                            WateeraUserAvatar(photoPath = prefs.profilePhotoPath, size = 60.dp)
                        }
                        Column(
                            modifier = Modifier.weight(1f).clickable { showNameDialog = true },
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = prefs.userName.ifBlank { stringResource(R.string.guest_display_name) },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                WateeraPillBadge(
                                    text = "v${BuildConfig.VERSION_NAME}",
                                    containerColor = colors.darkPillBg,
                                    contentColor = colors.darkPillText,
                                    bordered = false
                                )
                            }
                            Text(
                                text = googleProfile?.email ?: prefs.userEmail.ifBlank { stringResource(R.string.settings_google_offline) },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Group 1: Account & Sync
            item {
                AccountGroupHeader(stringResource(R.string.settings_group_sync))
                WateeraOutlinedCard(cornerRadius = 20.dp, modifier = Modifier.wateeraStaggeredReveal(1)) {
                    val isConnected = googleProfile != null
                    AccountRow(
                        icon = if (isConnected) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                        tileBg = if (isConnected) colors.surfaceMintTint else colors.secondaryLilac,
                        tileTint = if (isConnected) colors.primaryEmerald else colors.onSecondaryLilac,
                        title = if (isConnected) stringResource(R.string.settings_google_connected) else stringResource(R.string.settings_sign_in_google),
                        subtitle = googleProfile?.email ?: stringResource(R.string.settings_google_offline),
                        onClick = {
                            if (isConnected) {
                                if (busyMessage != null) return@AccountRow
                                busyMessage = syncProcessingMsg
                                viewModel.exportBackupJson { payload ->
                                    scope.launch {
                                        val driveRes = GoogleAccountSyncManager.uploadBackupToDrive(context, payload)
                                        val calRes = GoogleAccountSyncManager.fetchUpcomingCalendarEvents(context)
                                        calRes.getOrNull()?.let { events ->
                                            viewModel.importGoogleCalendarEvents(events) {}
                                        }
                                        busyMessage = null
                                        val msg = if (driveRes.isSuccess) syncDoneMsg else (driveRes.exceptionOrNull()?.localizedMessage ?: restoreErrMsg)
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            } else {
                                runCatching { signInLauncher.launch(GoogleAccountSyncManager.getSignInClient(context).signInIntent) }
                            }
                        },
                        trailing = {
                            if (isConnected) {
                                WateeraPillBadge(stringResource(R.string.settings_sync_now), colors.primaryEmerald, colors.onPrimaryEmerald, bordered = false)
                            } else {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textSecondary)
                            }
                        }
                    )
                    HorizontalDivider(color = colors.dividerSubtle, modifier = Modifier.padding(horizontal = 14.dp))
                    AccountRow(
                        icon = Icons.Rounded.Upload,
                        tileBg = colors.surfaceMintTint,
                        tileTint = colors.primaryEmerald,
                        title = stringResource(R.string.settings_export_json),
                        subtitle = "JSON",
                        onClick = { runCatching { exportLauncher.launch("wateera_backup_v${BuildConfig.VERSION_NAME}.json") } }
                    )
                    HorizontalDivider(color = colors.dividerSubtle, modifier = Modifier.padding(horizontal = 14.dp))
                    AccountRow(
                        icon = Icons.Rounded.Download,
                        tileBg = colors.secondaryLilac,
                        tileTint = colors.onSecondaryLilac,
                        title = stringResource(R.string.settings_import_json),
                        subtitle = "JSON",
                        onClick = { runCatching { restoreLauncher.launch(arrayOf("application/json", "*/*")) } }
                    )
                }
            }

            // Group 2: Prayer & Reminders
            item {
                AccountGroupHeader(stringResource(R.string.settings_group_prayer))
                WateeraOutlinedCard(cornerRadius = 20.dp, modifier = Modifier.wateeraStaggeredReveal(2)) {
                    AccountRow(
                        icon = Icons.Rounded.NightsStay,
                        tileBg = colors.surfaceMintTint,
                        tileTint = colors.primaryEmerald,
                        title = stringResource(R.string.prayer_screen_title),
                        subtitle = prefs.prayerCityId,
                        onClick = onOpenPrayer
                    )
                    HorizontalDivider(color = colors.dividerSubtle, modifier = Modifier.padding(horizontal = 14.dp))
                    AccountRow(
                        icon = Icons.Rounded.NotificationsActive,
                        tileBg = if (notifGranted) colors.surfaceMintTint else colors.secondaryLilac,
                        tileTint = if (notifGranted) colors.primaryEmerald else colors.onSecondaryLilac,
                        title = stringResource(R.string.notifications_title),
                        subtitle = if (notifGranted) stringResource(R.string.settings_battery_ok) else stringResource(R.string.settings_battery_tap),
                        onClick = { runCatching { WateeraPermissionManager.openAppNotificationSettings(context) } }
                    )
                    HorizontalDivider(color = colors.dividerSubtle, modifier = Modifier.padding(horizontal = 14.dp))
                    AccountRow(
                        icon = Icons.Rounded.BatteryChargingFull,
                        tileBg = if (batteryOk) colors.surfaceMintTint else colors.secondaryLilac,
                        tileTint = if (batteryOk) colors.primaryEmerald else colors.onSecondaryLilac,
                        title = stringResource(R.string.settings_battery_opt),
                        subtitle = if (batteryOk) stringResource(R.string.settings_battery_ok) else stringResource(R.string.settings_battery_tap),
                        onClick = { runCatching { WateeraPermissionManager.openBatteryOptimizationSettings(context) } }
                    )
                }
            }

            // Group 3: Appearance, Security & Data
            item {
                AccountGroupHeader(stringResource(R.string.settings_group_appearance))
                WateeraOutlinedCard(cornerRadius = 20.dp, modifier = Modifier.wateeraStaggeredReveal(3)) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            WateeraColoredIconTile(Icons.Rounded.DarkMode, colors.surfaceMintTint, colors.primaryEmerald, 36.dp)
                            Text(stringResource(R.string.settings_theme_row), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("SYSTEM" to R.string.theme_system, "LIGHT" to R.string.theme_light, "DARK" to R.string.theme_dark).forEach { (mode, resId) ->
                                FilterChip(
                                    selected = prefs.themeMode == mode,
                                    onClick = { viewModel.setThemeMode(mode) },
                                    label = { Text(stringResource(resId)) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.primaryEmerald, selectedLabelColor = colors.onPrimaryEmerald)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = colors.dividerSubtle, modifier = Modifier.padding(horizontal = 14.dp))
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            WateeraColoredIconTile(Icons.Rounded.Language, colors.secondaryLilac, colors.onSecondaryLilac, 36.dp)
                            Text(stringResource(R.string.settings_lang_row), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = prefs.languageCode == "ar",
                                onClick = { viewModel.setLanguageCode("ar") },
                                label = { Text("العربية") },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.primaryEmerald, selectedLabelColor = colors.onPrimaryEmerald)
                            )
                            FilterChip(
                                selected = prefs.languageCode == "en",
                                onClick = { viewModel.setLanguageCode("en") },
                                label = { Text("English") },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.primaryEmerald, selectedLabelColor = colors.onPrimaryEmerald)
                            )
                        }
                    }
                    HorizontalDivider(color = colors.dividerSubtle, modifier = Modifier.padding(horizontal = 14.dp))
                    AccountRow(
                        icon = Icons.Rounded.Fingerprint,
                        tileBg = colors.surfaceMintTint,
                        tileTint = colors.primaryEmerald,
                        title = stringResource(R.string.settings_biometric_row),
                        subtitle = null,
                        onClick = { viewModel.setBiometricLock(!prefs.biometricLockEnabled) },
                        trailing = {
                            Switch(checked = prefs.biometricLockEnabled, onCheckedChange = viewModel::setBiometricLock)
                        }
                    )
                    HorizontalDivider(color = colors.dividerSubtle, modifier = Modifier.padding(horizontal = 14.dp))
                    AccountRow(
                        icon = Icons.Rounded.DeleteOutline,
                        tileBg = colors.secondaryLilac,
                        tileTint = colors.onSecondaryLilac,
                        title = stringResource(R.string.trash_title),
                        subtitle = "${stats.allDeletedItems.size}",
                        onClick = onOpenTrash
                    )
                    HorizontalDivider(color = colors.dividerSubtle, modifier = Modifier.padding(horizontal = 14.dp))
                    AccountRow(
                        icon = Icons.Rounded.SystemUpdate,
                        tileBg = colors.surfaceMintTint,
                        tileTint = colors.primaryEmerald,
                        title = stringResource(R.string.settings_updates_row),
                        subtitle = when (updateState) {
                            is UpdateCheckState.UpdateAvailable -> "v${updateState.latestVersion}"
                            else -> "v${BuildConfig.VERSION_NAME}"
                        },
                        onClick = onCheckForUpdates,
                        trailing = {
                            Icon(Icons.Rounded.Sync, contentDescription = null, tint = colors.primaryEmerald, modifier = Modifier.size(20.dp))
                        }
                    )
                }
            }

            // Destructive / Sign-out kept cleanly separated at bottom away from accidental taps
            if (googleProfile != null) {
                item {
                    Spacer(Modifier.height(6.dp))
                    WateeraPillButton(
                        text = stringResource(R.string.settings_sign_out),
                        onClick = {
                            GoogleAccountSyncManager.signOut(context) {
                                googleProfile = null
                            }
                        },
                        filled = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                Text(
                    text = "Wateera v${BuildConfig.VERSION_NAME} · © 2026 Eng. Youssef Reda",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    maxLines = 1
                )
            }
        }

        WateeraProcessingOverlay(
            visible = busyMessage != null,
            message = busyMessage.orEmpty()
        )
    }
}

@Composable
private fun AccountGroupHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = WateeraTheme.colors.textSecondary,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
    )
}

@Composable
private fun AccountRow(
    icon: ImageVector,
    tileBg: Color,
    tileTint: Color,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = WateeraTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        WateeraColoredIconTile(icon, tileBg, tileTint, 36.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (trailing != null) {
            trailing()
        } else {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textSecondary)
        }
    }
}
