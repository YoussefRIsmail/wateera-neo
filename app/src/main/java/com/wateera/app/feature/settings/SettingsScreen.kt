package com.wateera.app.feature.settings

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.text.style.TextOverflow
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
import com.wateera.app.core.auth.GoogleSignInOutcome
import com.wateera.app.core.designsystem.*
import com.wateera.app.core.export.ExportFormat
import com.wateera.app.core.export.WateeraExportEngine
import com.wateera.app.core.notifications.AdminBroadcastManager
import com.wateera.app.core.permissions.WateeraPermissionManager
import com.wateera.app.core.update.UpdateCheckState
import com.wateera.app.data.local.UserPrefs
import com.wateera.app.data.work.WateeraBroadcastWorker
import com.wateera.app.data.work.WateeraSyncWorker
import kotlinx.coroutines.launch

private enum class SettingsCategory {
    ALL, APPEARANCE, CLOUD, ALERTS, MODULES, SYSTEM, SUPPORT
}

@Composable
fun SettingsScreen(
    prefs: UserPrefs,
    updateState: UpdateCheckState = UpdateCheckState.Idle,
    onToggleAutoUpdate: (Boolean) -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    onOpenTrash: () -> Unit,
    onOpenLifeHub: () -> Unit = {},
    onOpenPrayer: () -> Unit = {},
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
    var showLookPicker by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showPolicyDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var draftReligion by remember(prefs.religion) { mutableStateOf(prefs.religion) }
    var draftGender by remember(prefs.gender) { mutableStateOf(prefs.gender) }
    var showSmartSignOutDialog by remember { mutableStateOf(false) }
    var driveBusy by remember { mutableStateOf(false) }
    var processingLabel by remember { mutableStateOf("") }
    var showExportStudio by remember { mutableStateOf(false) }
    var googleProfile by remember { mutableStateOf(GoogleAccountSyncManager.getLastSignedInProfile(context)) }
    val gcalPullFmt = stringResource(R.string.gcal_pull_ok)
    val gcalPushFmt = stringResource(R.string.gcal_push_ok)
    val resetDoneMsg = stringResource(R.string.reset_data_done)
    var notifGranted by remember { mutableStateOf(WateeraPermissionManager.isNotificationPermissionGranted(context)) }
    var batteryUnrestricted by remember { mutableStateOf(WateeraPermissionManager.isIgnoringBatteryOptimizations(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notifGranted = WateeraPermissionManager.isNotificationPermissionGranted(context)
                batteryUnrestricted = WateeraPermissionManager.isIgnoringBatteryOptimizations(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var oauthHelpSha1 by remember { mutableStateOf<String?>(null) }
    var manualGmail by remember(prefs.userEmail) { mutableStateOf(prefs.userEmail) }
    var manualName by remember(prefs.userName) { mutableStateOf(prefs.userName) }
    val appSha1 = remember { GoogleAccountSyncManager.getAppSigningSha1(context) }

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
    val netErrToast = stringResource(R.string.google_signin_network_err)
    val sha1CopiedToast = stringResource(R.string.oauth_sha1_copied)
    val notifGrantedToast = stringResource(R.string.perm_notif_granted_toast)
    val testNotifSentToast = stringResource(R.string.test_notif_sent_toast)
    val testNotifBlockedToast = stringResource(R.string.test_notif_blocked_toast)
    val bcastCheckToast = stringResource(R.string.perm_check_broadcast_toast)

    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifGranted = granted || WateeraPermissionManager.isNotificationPermissionGranted(context)
        if (notifGranted) {
            WateeraPermissionManager.ensureAllNotificationChannels(context)
            WateeraBroadcastWorker.checkNow(context)
            Toast.makeText(context, notifGrantedToast, Toast.LENGTH_SHORT).show()
        } else {
            WateeraPermissionManager.openAppNotificationSettings(context)
        }
    }

    val googleSignInLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        when (val outcome = GoogleAccountSyncManager.parseSignInOutcome(context, result.data)) {
            is GoogleSignInOutcome.Success -> {
                googleProfile = outcome.profile
                viewModel.setUserName(outcome.profile.displayName)
                viewModel.setUserEmail(outcome.profile.email)
                Toast.makeText(context, "$googleSignedInMsg (${outcome.profile.email})", Toast.LENGTH_SHORT).show()
            }
            is GoogleSignInOutcome.DeveloperError -> {
                oauthHelpSha1 = outcome.sha1
            }
            GoogleSignInOutcome.Cancelled -> {
                Toast.makeText(context, googleCancelledMsg, Toast.LENGTH_SHORT).show()
            }
            GoogleSignInOutcome.NetworkError -> {
                Toast.makeText(context, netErrToast, Toast.LENGTH_LONG).show()
            }
            is GoogleSignInOutcome.OtherError -> {
                Toast.makeText(context, outcome.message, Toast.LENGTH_LONG).show()
            }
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
    if (showLookPicker) {
        AlertDialog(
            onDismissRequest = { showLookPicker = false },
            title = { Text(stringResource(R.string.pref_app_look_title)) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 380.dp)) {
                    items(WateeraAppLook.entries.size) { idx ->
                        val look = WateeraAppLook.entries[idx]
                        val selected = prefs.appLook.equals(look.id, ignoreCase = true)
                        Surface(
                            onClick = { viewModel.setAppLook(look.id); showLookPicker = false },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) colors.surfaceMintTint else colors.surfaceCard,
                            border = BorderStroke(if (selected) 2.dp else 1.2.dp, if (selected) colors.primaryEmerald else colors.inkOutline)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(if (isArabic) look.nameAr else look.nameEn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                                    Text(if (isArabic) look.descAr else look.descEn, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                                if (selected) Icon(Icons.Rounded.CheckCircle, null, tint = colors.primaryEmerald)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton({ showLookPicker = false }) { Text(stringResource(R.string.action_close)) } }
        )
    }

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

    oauthHelpSha1?.let { sha1 ->
        AlertDialog(
            onDismissRequest = { oauthHelpSha1 = null },
            title = { Text(stringResource(R.string.oauth_error10_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.oauth_error10_body), style = MaterialTheme.typography.bodySmall)
                    Surface(shape = RoundedCornerShape(10.dp), color = colors.surfaceMintTint, border = BorderStroke(1.dp, colors.inkOutline)) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Package: ${context.packageName}", style = MaterialTheme.typography.labelSmall, color = colors.textPrimary)
                            Text("SHA-1: $sha1", style = MaterialTheme.typography.labelSmall, color = colors.primaryEmerald, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedTextField(manualName, { manualName = it }, label = { Text(stringResource(R.string.pref_display_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(manualGmail, { manualGmail = it }, label = { Text(stringResource(R.string.pref_account_email)) }, placeholder = { Text("name@gmail.com") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = manualGmail.trim()
                    if (clean.contains("@")) {
                        viewModel.setUserName(manualName.trim().ifBlank { clean.substringBefore("@") })
                        viewModel.setUserEmail(clean)
                        oauthHelpSha1 = null
                        Toast.makeText(context, "$googleSignedInMsg ($clean)", Toast.LENGTH_SHORT).show()
                    }
                }) { Text(stringResource(R.string.oauth_btn_link_now)) }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("SHA-1", sha1))
                        Toast.makeText(context, sha1CopiedToast, Toast.LENGTH_SHORT).show()
                    }) { Text(stringResource(R.string.oauth_btn_copy_sha1)) }
                    TextButton(onClick = { oauthHelpSha1 = null }) { Text(stringResource(R.string.action_close)) }
                }
            }
        )
    }

    val exportStudioTitle = stringResource(R.string.export_studio_title)
    val exportFailToast = stringResource(R.string.export_failed_toast)
    val processingExportMsg = stringResource(R.string.processing_export)
    val processingDriveMsg = stringResource(R.string.processing_cloud)

    if (showExportStudio) {
        AlertDialog(
            onDismissRequest = { showExportStudio = false },
            title = { Text(exportStudioTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.export_studio_desc), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    ExportFormat.entries.forEach { fmt ->
                        WateeraPillButton(
                            text = if (isArabic) fmt.labelAr else fmt.labelEn,
                            onClick = {
                                showExportStudio = false
                                processingLabel = processingExportMsg
                                driveBusy = true
                                viewModel.exportBackupJson { jsonPayload ->
                                    scope.launch {
                                        val summaryBody = buildString {
                                            appendLine("User: ${prefs.userName} (${effectiveEmail.ifBlank { "Offline" }})")
                                            appendLine("Tasks: ${stats.tasksCount} | Habits: ${stats.habitsCount} | Notes: ${stats.notesCount}")
                                            appendLine()
                                            appendLine(jsonPayload.take(6000))
                                        }
                                        val csvData = buildString {
                                            appendLine("Metric,Value")
                                            appendLine("User,\"${prefs.userName.replace("\"", "\"\"")}\"")
                                            appendLine("Active Tasks,${stats.tasksCount}")
                                            appendLine("Active Habits,${stats.habitsCount}")
                                            appendLine("Notes,${stats.notesCount}")
                                            appendLine("Archived Tasks,${stats.archivedTasks.size}")
                                        }
                                        val res = WateeraExportEngine.exportToFile(
                                            context = context,
                                            baseName = "Wateera_Export",
                                            title = "Wateera Life OS Report — ${prefs.userName}",
                                            bodyContent = summaryBody,
                                            format = fmt,
                                            csvContent = csvData,
                                            jsonContent = jsonPayload
                                        )
                                        driveBusy = false
                                        res.onSuccess { file ->
                                            WateeraExportEngine.shareExportedFile(context, file, fmt, exportStudioTitle)
                                        }.onFailure {
                                            Toast.makeText(context, exportFailToast, Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            filled = fmt == ExportFormat.PDF
                        )
                    }
                }
            },
            confirmButton = { TextButton({ showExportStudio = false }) { Text(stringResource(R.string.action_close)) } }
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
    var selectedCategory by remember { mutableStateOf(SettingsCategory.ALL) }
    var showReadyPacksDialog by remember { mutableStateOf(false) }
    var showHelpCenterDialog by remember { mutableStateOf(false) }
    var supportExpanded by remember { mutableStateOf(false) }
    BackHandler(enabled = selectedCategory != SettingsCategory.ALL) {
        selectedCategory = SettingsCategory.ALL
    }
    val photoUpdatedMsg = stringResource(R.string.pref_profile_photo_updated)
    val photoRemovedMsg = stringResource(R.string.pref_profile_photo_removed)
    val photoErrorMsg = stringResource(R.string.pref_profile_photo_error)
    val profilePhotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    saveProfileAvatarFromUri(context, uri)
                }
                if (savedPath != null) {
                    viewModel.setProfilePhotoPath(savedPath)
                    Toast.makeText(context, photoUpdatedMsg, Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, photoErrorMsg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    val metrics = WateeraTheme.metrics

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = metrics.horizontalPadding, end = metrics.horizontalPadding, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
    ) {
        item { WateeraScreenHeader(stringResource(R.string.nav_settings), onSearchClick = onOpenSearch, onNotificationClick = onOpenNotifications) }

        // EXECUTIVE PROFILE & 1-TAP QUICK CONTROLS HERO CARD (Root screen only)
        if (selectedCategory == SettingsCategory.ALL) {
        item {
            WateeraOutlinedCard(containerColor = colors.surfaceMintTint, cornerRadius = 22.dp) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier.clickable { profilePhotoLauncher.launch("image/*") },
                            contentAlignment = Alignment.BottomEnd
                        ) {
                            WateeraUserAvatar(
                                photoPath = prefs.profilePhotoPath,
                                size = 62.dp
                            )
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(colors.primaryEmerald)
                                    .border(1.5.dp, colors.surfaceCard, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = colors.onPrimaryEmerald, modifier = Modifier.size(13.dp))
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = prefs.userName.ifBlank { stringResource(R.string.app_name) },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                WateeraPillBadge("v${BuildConfig.VERSION_NAME}", colors.darkPillBg, colors.darkPillText, bordered = false)
                            }
                            Text(
                                text = googleProfile?.email ?: prefs.userEmail.ifBlank { stringResource(R.string.pref_profile_photo_desc) },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = stringResource(R.string.pref_profile_photo_change),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.primaryEmerald,
                                    modifier = Modifier.clickable { profilePhotoLauncher.launch("image/*") }
                                )
                                if (prefs.profilePhotoPath.isNotBlank()) {
                                    Text("·", color = colors.textSecondary)
                                    Text(
                                        text = stringResource(R.string.pref_profile_photo_remove),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.dangerMuted,
                                        modifier = Modifier.clickable {
                                            runCatching { File(prefs.profilePhotoPath).delete() }
                                            viewModel.setProfilePhotoPath("")
                                            Toast.makeText(context, photoRemovedMsg, Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SettingsQuickTile(
                            icon = Icons.Rounded.Language,
                            label = if (isArabic) "العربية" else "English",
                            modifier = Modifier.weight(1f),
                            onClick = viewModel::toggleLanguage
                        )
                        SettingsQuickTile(
                            icon = Icons.Rounded.Contrast,
                            label = WateeraLabelFormatter.formatThemeMode(prefs.themeMode, isArabic),
                            modifier = Modifier.weight(1f),
                            onClick = viewModel::cycleTheme
                        )
                        SettingsQuickTile(
                            icon = Icons.Rounded.Palette,
                            label = if (isArabic) currentThemeInfo.nameAr else currentThemeInfo.nameEn,
                            modifier = Modifier.weight(1f),
                            onClick = { showThemeGallery = true }
                        )
                    }
                }
            }
        }

        }

        // TRUE DRILL-DOWN EXECUTIVE SETTINGS MENU (Root vs Focused Sub-Page)
        if (selectedCategory == SettingsCategory.ALL) {
            item {
                WateeraOutlinedCard(cornerRadius = 20.dp) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        SetRow(
                            Icons.Rounded.Palette,
                            colors.surfaceMintTint,
                            colors.primaryEmerald,
                            stringResource(R.string.set_sub_appearance),
                            "${if (isArabic) currentThemeInfo.nameAr else currentThemeInfo.nameEn} · ${WateeraLabelFormatter.formatThemeMode(prefs.themeMode, isArabic)}",
                            ""
                        ) { selectedCategory = SettingsCategory.APPEARANCE }
                        HorizontalDivider(color = colors.dividerSubtle)
                        SetRow(
                            Icons.Rounded.CloudDone,
                            colors.tertiaryLime,
                            colors.onTertiaryLime,
                            stringResource(R.string.set_sub_data),
                            googleProfile?.email ?: stringResource(R.string.set_sub_data_desc),
                            ""
                        ) { selectedCategory = SettingsCategory.CLOUD }
                        HorizontalDivider(color = colors.dividerSubtle)
                        SetRow(
                            Icons.Rounded.NotificationsActive,
                            colors.secondaryLilac,
                            colors.onSecondaryLilac,
                            stringResource(R.string.set_sub_tasks),
                            stringResource(R.string.set_sub_tasks_desc),
                            ""
                        ) { selectedCategory = SettingsCategory.ALERTS }
                        HorizontalDivider(color = colors.dividerSubtle)
                        SetRow(
                            Icons.Rounded.Widgets,
                            colors.surfaceMintTint,
                            colors.primaryEmerald,
                            stringResource(R.string.set_sub_modules_data),
                            stringResource(R.string.set_sub_modules_data_desc),
                            ""
                        ) { selectedCategory = SettingsCategory.MODULES }
                        HorizontalDivider(color = colors.dividerSubtle)
                        SetRow(
                            Icons.Rounded.Security,
                            colors.secondaryLilac,
                            colors.onSecondaryLilac,
                            stringResource(R.string.set_sub_system),
                            "v${BuildConfig.VERSION_NAME} · ${stringResource(R.string.set_sub_system_desc)}",
                            ""
                        ) { selectedCategory = SettingsCategory.SYSTEM }
                        HorizontalDivider(color = colors.dividerSubtle)
                        SetRow(
                            Icons.Rounded.Inventory2,
                            colors.tertiaryLime,
                            colors.onTertiaryLime,
                            stringResource(R.string.set_sub_archive),
                            stringResource(R.string.trash_all_count, stats.archivedTasks.size, stats.allDeletedItems.size),
                            ""
                        ) { onOpenTrash() }
                    }
                }
            }
        } else {
            item {
                val (subTitle, subDesc) = when (selectedCategory) {
                    SettingsCategory.APPEARANCE -> stringResource(R.string.set_sub_appearance) to stringResource(R.string.set_sub_appearance_desc)
                    SettingsCategory.CLOUD -> stringResource(R.string.set_sub_data) to stringResource(R.string.set_sub_data_desc)
                    SettingsCategory.ALERTS -> stringResource(R.string.set_sub_tasks) to stringResource(R.string.set_sub_tasks_desc)
                    SettingsCategory.MODULES -> stringResource(R.string.set_sub_modules_data) to stringResource(R.string.set_sub_modules_data_desc)
                    SettingsCategory.SYSTEM -> stringResource(R.string.set_sub_system) to stringResource(R.string.set_sub_system_desc)
                    else -> stringResource(R.string.nav_settings) to ""
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = { selectedCategory = SettingsCategory.ALL },
                        shape = CircleShape,
                        color = colors.surfaceCard,
                        border = BorderStroke(1.dp, colors.dividerSubtle),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(subTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                        if (subDesc.isNotBlank()) {
                            Text(subDesc, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                    }
                }
            }
        }

        // GENERAL Section (matching 1000955917.jpg)
        if (selectedCategory == SettingsCategory.APPEARANCE) {
        item {
            WateeraPillBadge(stringResource(R.string.section_general), colors.darkPillBg, colors.darkPillText, bordered = false)
            Spacer(Modifier.height(8.dp))
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    SetRow(Icons.Rounded.Person, colors.secondaryLilac, colors.onSecondaryLilac, stringResource(R.string.pref_display_name), stringResource(R.string.pref_display_name_desc), prefs.userName) { showNameDialog = true }
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.AccountCircle, colors.primaryEmerald, colors.onPrimaryEmerald, stringResource(R.string.pref_profile_photo), stringResource(R.string.pref_profile_photo_desc), stringResource(R.string.pref_profile_photo_change)) { profilePhotoLauncher.launch("image/*") }
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.Language, colors.primaryEmerald, colors.onPrimaryEmerald, stringResource(R.string.pref_language), stringResource(R.string.pref_language_desc), if (isArabic) "العربية" else "English", onClick = { viewModel.toggleLanguage() })
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.Contrast, colors.secondaryLilac, colors.onSecondaryLilac, stringResource(R.string.pref_theme), stringResource(R.string.pref_theme_desc), WateeraLabelFormatter.formatThemeMode(prefs.themeMode, isArabic), onClick = { viewModel.cycleTheme() })
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.Palette, colors.tertiaryLime, colors.onTertiaryLime, stringResource(R.string.theme_gallery_title), stringResource(R.string.theme_gallery_desc), if (isArabic) currentThemeInfo.nameAr else currentThemeInfo.nameEn) { showThemeGallery = true }
                    HorizontalDivider(color = colors.dividerSubtle)
                    val currentLook = WateeraAppLook.fromId(prefs.appLook)
                    SetRow(Icons.Rounded.Style, colors.primaryEmerald, colors.onPrimaryEmerald, stringResource(R.string.pref_app_look_title), stringResource(R.string.pref_app_look_desc), if (isArabic) currentLook.nameAr else currentLook.nameEn) { showLookPicker = true }
                    HorizontalDivider(color = colors.dividerSubtle)
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            WateeraColoredIconTile(Icons.Rounded.FormatSize, colors.secondaryLilac, colors.onSecondaryLilac, 36.dp)
                            Text(stringResource(R.string.pref_font_size), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                        }
                        val sizeLabels = listOf(
                            0 to stringResource(R.string.pref_font_small),
                            1 to stringResource(R.string.pref_font_normal),
                            2 to stringResource(R.string.pref_font_large),
                            3 to stringResource(R.string.pref_font_xlarge)
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            sizeLabels.forEach { (step, lbl) ->
                                val active = prefs.fontScaleStep == step
                                Surface(
                                    onClick = { viewModel.setFontScaleStep(step) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) colors.primaryEmerald else colors.canvasBg,
                                    border = BorderStroke(1.dp, if (active) colors.primaryEmerald else colors.dividerSubtle)
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = lbl,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            color = if (active) colors.onPrimaryEmerald else colors.textPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        }

        // GOOGLE CLOUD SYNC (100% Free Per-User Google Drive AppData)
        if (selectedCategory == SettingsCategory.CLOUD) {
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
                        HorizontalDivider(color = colors.dividerSubtle)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.drive_auto_sync_title), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text(stringResource(R.string.drive_auto_sync_desc), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                            Switch(
                                checked = prefs.autoDriveBackup,
                                onCheckedChange = { enabled ->
                                    viewModel.setAutoDriveBackup(enabled)
                                    WateeraSyncWorker.setAutoDriveSyncEnabled(context, enabled)
                                },
                                colors = SwitchDefaults.colors(checkedTrackColor = colors.primaryEmerald)
                            )
                        }
                        TextButton(onClick = { showSmartSignOutDialog = true }) { Text(stringResource(R.string.google_btn_signout), color = colors.dangerMuted) }
                    }
                }
            }
        }

        // GOOGLE CALENDAR TWO-WAY SYNC & FLEXIBLE INTERVALS
        item {
            WateeraOutlinedCard(containerColor = colors.surfaceCard, cornerRadius = 18.dp) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        WateeraColoredIconTile(Icons.Rounded.EventRepeat, colors.surfaceMintTint, colors.primaryEmerald, 38.dp)
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.gcal_sync_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                            Text(stringResource(R.string.gcal_sync_desc), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WateeraPillButton(
                            text = stringResource(R.string.gcal_btn_pull),
                            onClick = {
                                if (driveBusy) return@WateeraPillButton
                                driveBusy = true
                                processingLabel = processingDriveMsg
                                scope.launch {
                                    val res = GoogleAccountSyncManager.fetchUpcomingCalendarEvents(context)
                                    res.onSuccess { list ->
                                        viewModel.importGoogleCalendarEvents(list) { count ->
                                            driveBusy = false
                                            Toast.makeText(context, String.format(gcalPullFmt, count), Toast.LENGTH_LONG).show()
                                        }
                                    }.onFailure { err ->
                                        driveBusy = false
                                        Toast.makeText(context, err.localizedMessage ?: "Sign in with Google first", Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            filled = true
                        )
                        WateeraPillButton(
                            text = stringResource(R.string.gcal_btn_push),
                            onClick = {
                                if (driveBusy) return@WateeraPillButton
                                driveBusy = true
                                processingLabel = processingDriveMsg
                                viewModel.getLocalEventsForSync { localEvents ->
                                    scope.launch {
                                        var pushed = 0
                                        localEvents.take(20).forEach { ev ->
                                            val startMin = Regex(""":(\d{2})""").find(ev.timeDisplay)?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
                                            val isAllDay = ev.timeDisplay.equals("All day", ignoreCase = true)
                                            val r = GoogleAccountSyncManager.pushEventToGoogleCalendar(
                                                context, ev.title, ev.location, ev.epochDay, ev.startHour, ev.durationMinutes, startMinute = startMin, isAllDay = isAllDay
                                            )
                                            val googleId = r.getOrNull()
                                            if (r.isSuccess && !googleId.isNullOrBlank()) {
                                                viewModel.markLocalEventSynced(ev, googleId)
                                                pushed++
                                            }
                                        }
                                        driveBusy = false
                                        Toast.makeText(context, String.format(gcalPushFmt, pushed), Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            filled = false
                        )
                    }
                    Text(stringResource(R.string.gcal_interval_label), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            1 to stringResource(R.string.gcal_interval_1h),
                            7 to stringResource(R.string.gcal_interval_7h),
                            24 to stringResource(R.string.gcal_interval_24h),
                            168 to stringResource(R.string.gcal_interval_weekly)
                        ).forEach { (hours, label) ->
                            FilterChip(
                                selected = prefs.calendarSyncIntervalHours == hours,
                                onClick = {
                                    viewModel.setCalendarSyncIntervalHours(hours)
                                    WateeraSyncWorker.setCalendarSyncInterval(context, hours)
                                },
                                label = { Text(label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.primaryEmerald,
                                    selectedLabelColor = colors.onPrimaryEmerald
                                )
                            )
                        }
                    }
                }
            }
        }

        }

        // PERMISSIONS & NOTIFICATIONS HEALTH CENTER (Android 13–15 Runtime + Battery + Live Test)
        if (selectedCategory == SettingsCategory.ALERTS) {
        item {
            WateeraPillBadge(stringResource(R.string.section_permissions), colors.darkPillBg, colors.darkPillText, bordered = false)
            Spacer(Modifier.height(8.dp))
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    SetRow(Icons.Rounded.AutoAwesome, colors.brandGold, colors.onBrandGold, stringResource(R.string.pref_ready_packs_title), stringResource(R.string.pref_ready_packs_desc), stringResource(R.string.action_open)) { showReadyPacksDialog = true }
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(
                        Icons.Rounded.NotificationsActive,
                        colors.primaryEmerald,
                        colors.onPrimaryEmerald,
                        stringResource(R.string.perm_notif_title),
                        stringResource(R.string.perm_notif_desc),
                        if (notifGranted) stringResource(R.string.perm_status_enabled) else stringResource(R.string.perm_status_disabled)
                    ) {
                        if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            WateeraPermissionManager.openAppNotificationSettings(context)
                        }
                    }
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(
                        Icons.Rounded.BatteryChargingFull,
                        colors.secondaryLilac,
                        colors.onSecondaryLilac,
                        stringResource(R.string.perm_battery_title),
                        stringResource(R.string.perm_battery_desc),
                        if (batteryUnrestricted) stringResource(R.string.perm_status_unrestricted) else stringResource(R.string.perm_status_restricted)
                    ) {
                        WateeraPermissionManager.openBatteryOptimizationSettings(context)
                        batteryUnrestricted = WateeraPermissionManager.isIgnoringBatteryOptimizations(context)
                    }
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(
                        Icons.Rounded.Send,
                        colors.tertiaryLime,
                        colors.onTertiaryLime,
                        stringResource(R.string.perm_test_notif_title),
                        stringResource(R.string.perm_test_notif_desc),
                        stringResource(R.string.perm_btn_test)
                    ) {
                        notifGranted = WateeraPermissionManager.isNotificationPermissionGranted(context)
                        val sent = WateeraPermissionManager.sendInstantTestNotification(context)
                        Toast.makeText(context, if (sent) testNotifSentToast else testNotifBlockedToast, Toast.LENGTH_LONG).show()
                        if (!sent && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(
                        Icons.Rounded.Campaign,
                        colors.primaryEmerald,
                        colors.onPrimaryEmerald,
                        stringResource(R.string.perm_check_broadcast_title),
                        stringResource(R.string.perm_check_broadcast_desc),
                        stringResource(R.string.sync_now_badge)
                    ) {
                        WateeraBroadcastWorker.checkNow(context)
                        Toast.makeText(context, bcastCheckToast, Toast.LENGTH_SHORT).show()
                    }
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(
                        Icons.Rounded.Key,
                        colors.secondaryLilac,
                        colors.onSecondaryLilac,
                        stringResource(R.string.oauth_sha1_row_title),
                        appSha1,
                        stringResource(R.string.oauth_btn_copy_sha1)
                    ) {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Wateera SHA-1", appSha1))
                        Toast.makeText(context, sha1CopiedToast, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        }

        // PREFERENCES Section (matching 1000955917.jpg)
        if (selectedCategory == SettingsCategory.MODULES) {
        item {
            WateeraPillBadge(stringResource(R.string.section_preferences), colors.darkPillBg, colors.darkPillText, bordered = false)
            Spacer(Modifier.height(8.dp))
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    SetSwitch(Icons.Rounded.CalendarMonth, colors.secondaryLilac, colors.onSecondaryLilac, stringResource(R.string.pref_calendar_display), stringResource(R.string.pref_calendar_desc), prefs.dualHijriCalendar, viewModel::setDualHijri)
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetSwitch(Icons.Rounded.AccountBalanceWallet, colors.tertiaryLime, colors.onTertiaryLime, stringResource(R.string.pref_finance_module), stringResource(R.string.pref_finance_desc), prefs.financeModuleEnabled, viewModel::setFinanceEnabled)
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.Widgets, colors.primaryEmerald, colors.onPrimaryEmerald, stringResource(R.string.life_hub), stringResource(R.string.life_hub_shortcut_desc), stringResource(R.string.action_open), onClick = onOpenLifeHub)
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.IosShare, colors.secondaryLilac, colors.onSecondaryLilac, stringResource(R.string.export_studio_title), stringResource(R.string.export_studio_desc), "PDF / MD / CSV") {
                        showExportStudio = true
                    }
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
                        Toast.makeText(context, syncMsg, Toast.LENGTH_SHORT).show()
                    }
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.Mosque, colors.tertiaryLime, colors.onTertiaryLime, stringResource(R.string.prayer_row_title), stringResource(R.string.prayer_row_desc), stringResource(R.string.action_open), onClick = onOpenPrayer)
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.PersonOutline, colors.primaryEmerald, colors.onPrimaryEmerald, stringResource(R.string.pref_comp_profile_row), stringResource(R.string.pref_comp_profile_desc), prefs.religion.ifBlank { "—" }) { showProfileDialog = true }
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.DeleteOutline, colors.secondaryLilac, colors.onSecondaryLilac, stringResource(R.string.pref_trash), stringResource(R.string.trash_all_count, stats.archivedTasks.size, stats.allDeletedItems.size), "${stats.archivedTasks.size + stats.allDeletedItems.size}", onClick = onOpenTrash)
                }
            }
        }

        }

        // SYSTEM Section (matching 1000955917.jpg)
        if (selectedCategory == SettingsCategory.SYSTEM) {
        item {
            WateeraPillBadge(stringResource(R.string.section_system), colors.darkPillBg, colors.darkPillText, bordered = false)
            Spacer(Modifier.height(8.dp))
            WateeraOutlinedCard(cornerRadius = 18.dp) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    SetSwitch(Icons.Rounded.Fingerprint, colors.tertiaryLime, colors.onTertiaryLime, stringResource(R.string.pref_app_lock), stringResource(R.string.pref_app_lock_desc), prefs.biometricLockEnabled, viewModel::setBiometricLock)
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.Storage, colors.primaryEmerald, colors.onPrimaryEmerald, stringResource(R.string.pref_storage), stringResource(R.string.pref_storage_desc, stats.tasksCount, stats.habitsCount, stats.notesCount), "v${BuildConfig.VERSION_NAME}", showChevron = false) {}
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
                    SetRow(Icons.Rounded.Refresh, colors.secondaryLilac, colors.onSecondaryLilac, stringResource(R.string.pref_check_updates), stringResource(R.string.pref_check_updates_desc), updateTrailing, onClick = onCheckForUpdates)
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.Shield, colors.secondaryLilac, colors.onSecondaryLilac, stringResource(R.string.pref_privacy), stringResource(R.string.pref_privacy_desc), "100%") { showPrivacyDialog = true }
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.Policy, colors.primaryEmerald, colors.onPrimaryEmerald, stringResource(R.string.policy_row_title), stringResource(R.string.policy_row_desc), stringResource(R.string.action_open)) { showPolicyDialog = true }
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.RestartAlt, colors.dangerMuted.copy(alpha = 0.14f), colors.dangerMuted, stringResource(R.string.reset_data_title), stringResource(R.string.reset_data_desc), stringResource(R.string.reset_data_btn)) { showResetDialog = true }
                    HorizontalDivider(color = colors.dividerSubtle)
                    SetRow(Icons.Rounded.Email, colors.primaryEmerald, colors.onPrimaryEmerald, stringResource(R.string.pref_account_email), stringResource(R.string.pref_account_email_desc), effectiveEmail.ifBlank { "—" }) { showEmailDialog = true }
                    if (isMasterAdmin) {
                        HorizontalDivider(color = colors.dividerSubtle)
                        SetRow(Icons.Rounded.Campaign, colors.tertiaryLime, colors.onTertiaryLime, stringResource(R.string.admin_broadcast_title), stringResource(R.string.admin_broadcast_row_desc), "ADMIN", onClick = onOpenAdminBroadcast)
                    }
                }
            }
        }
        }

        // SUPPORT & CUSTOM REQUESTS Section
        if (selectedCategory == SettingsCategory.ALL || selectedCategory == SettingsCategory.SUPPORT) {
        item {
            val supportCopiedMsg = stringResource(R.string.support_copied_toast)
            WateeraPillBadge(stringResource(R.string.section_support_dev), colors.brandGold, colors.onBrandGold, bordered = false)
            Spacer(Modifier.height(8.dp))
            WateeraOutlinedCard(containerColor = colors.secondaryLilac, cornerRadius = 18.dp, onClick = { supportExpanded = !supportExpanded }) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        WateeraColoredIconTile(Icons.Rounded.VolunteerActivism, colors.brandGold, colors.onBrandGold, 40.dp)
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.support_card_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                            Text(
                                text = if (supportExpanded) stringResource(R.string.support_phone_display) else stringResource(R.string.support_tap_expand),
                                style = if (supportExpanded) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodySmall,
                                fontWeight = if (supportExpanded) FontWeight.ExtraBold else FontWeight.Normal,
                                color = colors.onSecondaryLilac
                            )
                        }
                        Icon(if (supportExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null, tint = colors.onSecondaryLilac)
                    }
                    if (supportExpanded) {
                    Text(stringResource(R.string.support_card_desc), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WateeraPillButton(
                            text = stringResource(R.string.support_btn_copy),
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Wateera Support", "01019584594"))
                                Toast.makeText(context, supportCopiedMsg, Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f),
                            filled = true
                        )
                        WateeraPillButton(
                            text = stringResource(R.string.support_btn_whatsapp),
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/201019584594"))
                                runCatching { context.startActivity(intent) }
                            },
                            modifier = Modifier.weight(1f),
                            filled = false
                        )
                    }
                    TextButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:yousefzaky25@outlook.com"))
                            runCatching { context.startActivity(intent) }
                        }
                    ) {
                        Icon(Icons.Rounded.Email, null, tint = colors.primaryEmerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("${stringResource(R.string.support_btn_email)}: yousefzaky25@outlook.com", color = colors.primaryEmerald, style = MaterialTheme.typography.labelMedium)
                    }
                    }
                }
            }
        }
        }

        // CLEAN 4-ACTION FOOTER BAR (Help · About · Contact · Share)
        item {
            val shareAppMsg = stringResource(R.string.share_app_text)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    SettingsFooterAction(Icons.Rounded.HelpOutline, stringResource(R.string.footer_help)) { showHelpCenterDialog = true }
                    SettingsFooterAction(Icons.Rounded.Info, stringResource(R.string.footer_about)) { showPolicyDialog = true }
                    SettingsFooterAction(Icons.Rounded.ChatBubbleOutline, stringResource(R.string.footer_contact)) {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/201019584594"))) }
                    }
                    SettingsFooterAction(Icons.Rounded.Share, stringResource(R.string.footer_share)) {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareAppMsg)
                        }
                        runCatching { context.startActivity(Intent.createChooser(intent, null)) }
                    }
                }
                Text(
                    text = "${stringResource(R.string.app_name)} v${BuildConfig.VERSION_NAME} · © 2026 Eng. Youssef Reda",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }
        }
    }
        WateeraProcessingOverlay(visible = driveBusy, message = processingLabel.ifBlank { processingDriveMsg })
    }

    if (showReadyPacksDialog) {
        WateeraReadyPacksDialog(
            isArabic = isArabic,
            onDismiss = { showReadyPacksDialog = false },
            onAddItems = { items ->
                viewModel.addStarterPackItems(items) { added ->
                    Toast.makeText(context, context.getString(R.string.pref_ready_packs_added, added), Toast.LENGTH_SHORT).show()
                }
                showReadyPacksDialog = false
            }
        )
    }

    if (showHelpCenterDialog) {
        WateeraHelpCenterDialog(
            isArabic = isArabic,
            onDismiss = { showHelpCenterDialog = false },
            onContact = {
                showHelpCenterDialog = false
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/201019584594"))) }
            }
        )
    }

    if (showPolicyDialog) {
        AlertDialog(
            onDismissRequest = { showPolicyDialog = false },
            title = { Text(stringResource(R.string.policy_dialog_title)) },
            text = {
                androidx.compose.foundation.lazy.LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                    item {
                        Text(
                            text = stringResource(R.string.policy_dialog_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPolicyDialog = false }) { Text(stringResource(R.string.action_ok)) }
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(stringResource(R.string.reset_data_confirm_title)) },
            text = { Text(stringResource(R.string.reset_data_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        viewModel.resetUserDataPreservingTemplates {
                            Toast.makeText(context, resetDoneMsg, Toast.LENGTH_LONG).show()
                        }
                    }
                ) { Text(stringResource(R.string.reset_data_btn), color = colors.dangerMuted) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    if (showProfileDialog) {
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text(stringResource(R.string.comp_profile_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.comp_profile_desc), style = MaterialTheme.typography.bodySmall)
                    Text(stringResource(R.string.comp_religion_label), style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = draftReligion == "MUSLIM",
                            onClick = { draftReligion = "MUSLIM" },
                            label = { Text(stringResource(R.string.comp_religion_muslim)) }
                        )
                        FilterChip(
                            selected = draftReligion == "OTHER",
                            onClick = { draftReligion = "OTHER" },
                            label = { Text(stringResource(R.string.comp_religion_other)) }
                        )
                    }
                    Text(stringResource(R.string.comp_gender_label), style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = draftGender == "MALE",
                            onClick = { draftGender = "MALE" },
                            label = { Text(stringResource(R.string.comp_gender_male)) }
                        )
                        FilterChip(
                            selected = draftGender == "FEMALE",
                            onClick = { draftGender = "FEMALE" },
                            label = { Text(stringResource(R.string.comp_gender_female)) }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setComplementaryProfile(draftReligion, draftGender)
                    showProfileDialog = false
                }) { Text(stringResource(R.string.action_save_changes)) }
            },
            dismissButton = {
                TextButton(onClick = { showProfileDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}

@Composable
private fun SetRow(icon: ImageVector, tileBg: Color, tileTint: Color, title: String, subtitle: String, trailingText: String, showChevron: Boolean = true, onClick: () -> Unit) {
    val colors = WateeraTheme.colors
    Row(modifier = Modifier.fillMaxWidth().then(if (showChevron) Modifier.clickable(onClick = onClick) else Modifier).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        WateeraColoredIconTile(icon, tileBg, tileTint, 38.dp)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (trailingText.isNotBlank()) {
                Text(trailingText, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
            }
            if (showChevron) {
                Surface(shape = CircleShape, color = colors.surfaceMintTint, modifier = Modifier.size(22.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.primaryEmerald, modifier = Modifier.size(16.dp))
                    }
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


@Composable
private fun SettingsQuickTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = WateeraTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceCard,
        border = BorderStroke(1.dp, colors.dividerSubtle),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = colors.primaryEmerald, modifier = Modifier.size(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun saveProfileAvatarFromUri(context: Context, uri: Uri): String? = runCatching {
    val original = context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream)
    } ?: return null
    val maxDim = 512
    val longest = max(original.width, original.height)
    val scaled = if (longest > maxDim && longest > 0) {
        val ratio = maxDim.toFloat() / longest.toFloat()
        Bitmap.createScaledBitmap(
            original,
            (original.width * ratio).roundToInt().coerceAtLeast(1),
            (original.height * ratio).roundToInt().coerceAtLeast(1),
            true
        )
    } else {
        original
    }
    context.filesDir.listFiles()?.forEach { f ->
        if (f.name.startsWith("wateera_profile_avatar")) {
            runCatching { f.delete() }
        }
    }
    val outFile = File(context.filesDir, "wateera_profile_avatar_${System.currentTimeMillis()}.jpg")
    FileOutputStream(outFile).use { fos ->
        scaled.compress(Bitmap.CompressFormat.JPEG, 90, fos)
    }
    if (scaled !== original) original.recycle()
    scaled.recycle()
    outFile.absolutePath
}.getOrNull()


@Composable
private fun SettingsFooterAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    val colors = WateeraTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Icon(icon, contentDescription = label, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
    }
}

private data class ReadyPackDef(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val quoteAr: String,
    val quoteEn: String,
    val category: String,
    val icon: ImageVector,
    val itemsAr: List<String>,
    val itemsEn: List<String>
)

@Composable
private fun WateeraReadyPacksDialog(
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onAddItems: (List<Pair<String, String>>) -> Unit
) {
    val colors = WateeraTheme.colors
    val packs = remember {
        listOf(
            ReadyPackDef(
                "azkar", "أذكار الصباح والمساء", "Morning & Evening Adhkar",
                "فَاذْكُرُونِي أَذْكُرْكُمْ — البقرة 152", "Remember Me; I will remember you — Al-Baqarah 152",
                "Personal", Icons.Rounded.WbTwilight,
                listOf("أذكار الصباح", "أذكار المساء"),
                listOf("Morning Adhkar", "Evening Adhkar")
            ),
            ReadyPackDef(
                "quran", "ورد القرآن", "Daily Quran Wird",
                "اقرؤوا القرآن فإنه يأتي يوم القيامة شفيعاً لأصحابه", "Recite the Quran; it will intercede for its companions.",
                "Personal", Icons.Rounded.MenuBook,
                listOf("ورد القرآن اليومي", "مراجعة الحفظ الأسبوعية"),
                listOf("Daily Quran Reading", "Weekly Memorization Review")
            ),
            ReadyPackDef(
                "sunan", "سنن يومية", "Daily Sunnahs",
                "أحب الأعمال إلى الله أدومها وإن قلّ", "The most beloved deeds are the most consistent.",
                "Personal", Icons.Rounded.NightsStay,
                listOf("سنة الفجر", "صلاة الضحى", "صلاة الوتر", "صيام الاثنين والخميس"),
                listOf("Fajr Sunnah", "Duha Prayer", "Witr Prayer", "Mon & Thu Fasting")
            ),
            ReadyPackDef(
                "health", "عادات صحية", "Healthy Habits",
                "جسمك أمانة — خطوات صغيرة تصنع فرقاً كبيراً", "Small daily health habits compound into lifelong energy.",
                "Health", Icons.Rounded.DirectionsRun,
                listOf("مشي 30 دقيقة", "شرب 2 لتر ماء", "تمارين إطالة", "تناول الفيتامينات"),
                listOf("30-min Walk", "Drink 2L Water", "Daily Stretching", "Take Vitamins")
            ),
            ReadyPackDef(
                "reading", "القراءة والتعلّم", "Reading & Learning",
                "20 دقيقة يومياً تصنع 12 كتاباً في السنة", "20 minutes a day equals 12+ books a year.",
                "Learning", Icons.Rounded.AutoStories,
                listOf("قراءة 20 دقيقة", "تدوين فكرة مفيدة"),
                listOf("Read 20 Minutes", "Capture 1 Key Insight")
            ),
            ReadyPackDef(
                "sleep", "راحة ونوم هادئ", "Calm Sleep & Rest",
                "بلا شاشات قبل النوم لنوم أعمق وصباح أنشط", "Screen-free wind-down for deeper sleep and calmer mornings.",
                "Health", Icons.Rounded.Bedtime,
                listOf("إغلاق الشاشات قبل النوم", "النوم مبكراً", "قيلولة قصيرة"),
                listOf("Screen-Free Wind Down", "Sleep Early", "Short Power Nap")
            )
        )
    }
    var selectedPack by remember { mutableStateOf<ReadyPackDef?>(null) }

    if (selectedPack == null) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.pref_ready_packs_title), fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 380.dp)) {
                    items(packs.size) { i ->
                        val p = packs[i]
                        val count = p.itemsAr.size
                        Surface(
                            onClick = { selectedPack = p },
                            shape = RoundedCornerShape(16.dp),
                            color = colors.surfaceCard,
                            border = BorderStroke(1.dp, colors.dividerSubtle)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                WateeraColoredIconTile(p.icon, colors.surfaceMintTint, colors.primaryEmerald, 42.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(if (isArabic) p.titleAr else p.titleEn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                                    Text(if (isArabic) "$count مهام جاهزة" else "$count ready items", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = colors.textSecondary)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
        )
    } else {
        val pack = selectedPack ?: return
        val labels = if (isArabic) pack.itemsAr else pack.itemsEn
        val checked = remember(pack.id) { mutableStateListOf<Boolean>().apply { repeat(labels.size) { add(true) } } }
        val selectedCount = checked.count { it }
        AlertDialog(
            onDismissRequest = { selectedPack = null },
            title = { Text(if (isArabic) pack.titleAr else pack.titleEn, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = RoundedCornerShape(12.dp), color = colors.surfaceMintTint) {
                        Text(
                            text = if (isArabic) pack.quoteAr else pack.quoteEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.primaryEmerald,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    labels.forEachIndexed { idx, label ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { checked[idx] = !checked[idx] }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(checked = checked[idx], onCheckedChange = { checked[idx] = it })
                            Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = selectedCount > 0,
                    onClick = {
                        val toAdd = labels.mapIndexedNotNull { idx, lbl -> if (checked[idx]) lbl to pack.category else null }
                        onAddItems(toAdd)
                    }
                ) { Text(stringResource(R.string.pref_ready_packs_add_btn, selectedCount)) }
            },
            dismissButton = {
                TextButton(onClick = { selectedPack = null }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}

@Composable
private fun WateeraHelpCenterDialog(
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onContact: () -> Unit
) {
    val colors = WateeraTheme.colors
    var query by remember { mutableStateOf("") }
    var expandedIdx by remember { mutableStateOf<Int?>(null) }
    val faqs = remember(isArabic) {
        if (isArabic) listOf(
            "كيف أزامن مواعيد تقويم Google بدون خطأ 403؟" to "من الإعدادات ← السحابة والمزامنة، اضغط تسجيل خروج (مع إبقاء البيانات محلياً) ثم سجّل الدخول مرة واحدة بحساب Google لمنح صلاحية التقويم، ثم اضغط سحب المواعيد.",
            "كيف أغيّر ترتيب الشريط السفلي؟" to "اضغط على زر «المزيد» في الشريط السفلي ثم اضغط أيقونة القلم في أعلى القائمة لاختيار الشاشات الأربع المثبتة في الشريط.",
            "هل يعمل وتيرة بدون إنترنت؟" to "نعم 100% — كل مهامك وملاحظاتك ومواقيت الصلاة محفوظة محلياً على جهازك وتعمل بدون اتصال، والمزامنة السحابية اختيارية بالكامل.",
            "كيف أغيّر حجم الخط أو المظهر الورقي؟" to "من الإعدادات ← المظهر، اختر حجم الخط (صغير / عادي / كبير / أكبر) وجرّب مظهر «ورق نقطي هادئ» وثيم «وتيرة السكينة».",
            "كيف أضيف عادات جاهزة بسرعة؟" to "من الإعدادات ← الوحدات والبيانات ← مجموعات جاهزة، اختر الباقة المناسبة واضغط إضافة المهام."
        ) else listOf(
            "How do I fix Google Calendar 403 sync?" to "In Settings → Cloud & Sync, tap Sign Out (Keep Local Data), sign in once again to grant Calendar access, then tap Pull Events.",
            "How do I customize the bottom navigation bar?" to "Tap More on the bottom bar, then tap the edit pencil icon at the top of the popup to reorder your 4 pinned tabs.",
            "Does Wateera work offline?" to "Yes 100% — all tasks, habits, notes, and prayer times run offline on your device. Google Drive sync is completely optional.",
            "How do I adjust font size or paper dot-grid look?" to "Go to Settings → Appearance to choose Small / Normal / Large / XL font scale and select Wateera Calm Dot-Grid look.",
            "How do I add ready-made habit packs?" to "Open Settings → Modules & Data → Ready-made habit packs, pick a pack, and tap Add items."
        )
    }
    val filtered = remember(faqs, query) {
        if (query.isBlank()) faqs else faqs.filter { it.first.contains(query, true) || it.second.contains(query, true) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.help_center_title), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.heightIn(max = 400.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.help_center_search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filtered.size) { idx ->
                        val (q, a) = filtered[idx]
                        val open = expandedIdx == idx
                        Surface(
                            onClick = { expandedIdx = if (open) null else idx },
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surfaceCard,
                            border = BorderStroke(1.dp, colors.dividerSubtle)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(q, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                    Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = colors.textSecondary)
                                }
                                if (open) {
                                    Text(a, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onContact) { Text(stringResource(R.string.footer_contact)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}
