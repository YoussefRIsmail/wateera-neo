package com.wateera.app.feature.onboarding

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wateera.app.R
import com.wateera.app.core.auth.GoogleAccountSyncManager
import com.wateera.app.core.auth.GoogleSignInOutcome
import com.wateera.app.core.designsystem.*
import com.wateera.app.core.permissions.WateeraPermissionManager
import com.wateera.app.data.local.UserPrefs

@Composable
fun OnboardingScreen(
    prefs: UserPrefs,
    onToggleLanguage: () -> Unit,
    onCycleTheme: () -> Unit,
    onSelectAccent: (String) -> Unit,
    onSetFinance: (Boolean) -> Unit,
    onGoogleProfileSignedIn: (String, String) -> Unit,
    onFinish: () -> Unit
) {
    val colors = WateeraTheme.colors
    val context = LocalContext.current
    val isArabic = prefs.languageCode == "ar"
    val signedInToast = stringResource(R.string.google_signin_success)
    val skippedToast = stringResource(R.string.google_signin_skipped)
    val netErrToast = stringResource(R.string.google_signin_network_err)
    val sha1CopiedToast = stringResource(R.string.oauth_sha1_copied)
    val notifEnabledToast = stringResource(R.string.perm_notif_granted_toast)

    var notifGranted by remember { mutableStateOf(WateeraPermissionManager.isNotificationPermissionGranted(context)) }
    var oauthHelpSha1 by remember { mutableStateOf<String?>(null) }
    var manualGmail by remember { mutableStateOf(prefs.userEmail) }
    var manualName by remember { mutableStateOf(prefs.userName) }

    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifGranted = granted || WateeraPermissionManager.isNotificationPermissionGranted(context)
        if (notifGranted) {
            WateeraPermissionManager.ensureAllNotificationChannels(context)
            Toast.makeText(context, notifEnabledToast, Toast.LENGTH_SHORT).show()
        } else {
            WateeraPermissionManager.openAppNotificationSettings(context)
        }
    }

    val googleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        when (val outcome = GoogleAccountSyncManager.parseSignInOutcome(context, res.data)) {
            is GoogleSignInOutcome.Success -> {
                onGoogleProfileSignedIn(outcome.profile.displayName, outcome.profile.email)
                Toast.makeText(context, "$signedInToast (${outcome.profile.email})", Toast.LENGTH_SHORT).show()
                onFinish()
            }
            is GoogleSignInOutcome.DeveloperError -> {
                oauthHelpSha1 = outcome.sha1
            }
            GoogleSignInOutcome.Cancelled -> {
                Toast.makeText(context, skippedToast, Toast.LENGTH_SHORT).show()
            }
            GoogleSignInOutcome.NetworkError -> {
                Toast.makeText(context, netErrToast, Toast.LENGTH_LONG).show()
            }
            is GoogleSignInOutcome.OtherError -> {
                Toast.makeText(context, outcome.message, Toast.LENGTH_LONG).show()
            }
        }
    }

    // Smart OAuth Error 10 Recovery + Instant Manual Gmail Link Dialog
    oauthHelpSha1?.let { sha1 ->
        AlertDialog(
            onDismissRequest = { oauthHelpSha1 = null },
            title = { Text(stringResource(R.string.oauth_error10_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.oauth_error10_body), style = MaterialTheme.typography.bodySmall)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surfaceMintTint,
                        border = BorderStroke(1.dp, colors.inkOutline)
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Package: ${context.packageName}", style = MaterialTheme.typography.labelSmall, color = colors.textPrimary)
                            Text("SHA-1: $sha1", style = MaterialTheme.typography.labelSmall, color = colors.primaryEmerald, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedTextField(
                        value = manualName,
                        onValueChange = { manualName = it },
                        label = { Text(stringResource(R.string.pref_display_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = manualGmail,
                        onValueChange = { manualGmail = it },
                        label = { Text(stringResource(R.string.pref_account_email)) },
                        placeholder = { Text("name@gmail.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val cleanEmail = manualGmail.trim()
                    if (cleanEmail.contains("@")) {
                        val name = manualName.trim().ifBlank { cleanEmail.substringBefore("@") }
                        onGoogleProfileSignedIn(name, cleanEmail)
                        oauthHelpSha1 = null
                        onFinish()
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(6.dp))

        // Brand Identity Logo Hero
        Box {
            Box(Modifier.size(88.dp).offset(y = 3.dp).clip(RoundedCornerShape(24.dp)).background(colors.inkOutline))
            Surface(
                modifier = Modifier.size(88.dp),
                shape = RoundedCornerShape(24.dp),
                color = colors.primaryEmerald,
                border = BorderStroke(1.8.dp, colors.inkOutline)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.wateera_brand_logo),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        WateeraPillBadge(stringResource(R.string.onboarding_welcome_badge), colors.secondaryLilac, colors.onSecondaryLilac)
        Text(stringResource(R.string.splash_brand_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary, textAlign = TextAlign.Center)
        Text(stringResource(R.string.splash_brand_tagline), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary, textAlign = TextAlign.Center)

        // Setup Controls Card
        WateeraOutlinedCard(containerColor = colors.surfaceCard, cornerRadius = 20.dp) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.pref_language), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    WateeraPillButton(if (isArabic) "العربية" else "English", onToggleLanguage, filled = false)
                }
                HorizontalDivider(color = colors.dividerSubtle)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.pref_theme), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    WateeraPillButton(WateeraLabelFormatter.formatThemeMode(prefs.themeMode, isArabic), onCycleTheme, filled = false)
                }
                HorizontalDivider(color = colors.dividerSubtle)
                Text(stringResource(R.string.theme_gallery_title), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(WateeraThemeCatalog) { theme ->
                        val active = prefs.accentPreset.equals(theme.id, ignoreCase = true)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectAccent(theme.id) }
                                .border(if (active) 2.dp else 1.dp, if (active) colors.primaryEmerald else colors.dividerSubtle, RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Box(Modifier.size(24.dp).clip(CircleShape).background(theme.swatchPrimary).border(1.2.dp, colors.inkOutline, CircleShape))
                            Text(if (isArabic) theme.nameAr else theme.nameEn, style = MaterialTheme.typography.labelSmall, color = colors.textPrimary)
                        }
                    }
                }
                HorizontalDivider(color = colors.dividerSubtle)
                // Live Notifications & Permissions Activation Row
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.perm_notif_title), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text(stringResource(R.string.perm_notif_desc), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    WateeraPillButton(
                        text = if (notifGranted) stringResource(R.string.perm_status_enabled) else stringResource(R.string.perm_btn_enable),
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                WateeraPermissionManager.openAppNotificationSettings(context)
                            }
                        },
                        filled = !notifGranted
                    )
                }
                HorizontalDivider(color = colors.dividerSubtle)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.pref_finance_module), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text(stringResource(R.string.pref_finance_desc), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    Switch(checked = prefs.financeModuleEnabled, onCheckedChange = onSetFinance, colors = SwitchDefaults.colors(checkedTrackColor = colors.primaryEmerald))
                }
            }
        }

        // Dual Action Path: Sign in with Google (Free Drive Backup) OR Continue Offline
        WateeraPillButton(
            text = stringResource(R.string.google_btn_signin),
            onClick = { googleLauncher.launch(GoogleAccountSyncManager.getSignInClient(context).signInIntent) },
            modifier = Modifier.fillMaxWidth(),
            filled = true,
            showArrow = true
        )
        WateeraPillButton(
            text = stringResource(R.string.onboarding_continue_offline),
            onClick = onFinish,
            modifier = Modifier.fillMaxWidth(),
            filled = false
        )
    }
}
