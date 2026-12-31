package com.wateera.app

import android.content.Intent
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wateera.app.core.designsystem.*
import com.wateera.app.core.security.BiometricLockGate
import com.wateera.app.feature.AppShellViewModel
import androidx.compose.animation.Crossfade
import com.wateera.app.feature.onboarding.OnboardingScreen
import com.wateera.app.feature.splash.WateeraSplashScreen
import com.wateera.app.ui.navigation.WateeraRootScaffold
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    private val incomingShareState = mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureSharedText(intent)
        com.wateera.app.core.permissions.WateeraPermissionManager.ensureAllNotificationChannels(this)
        setContent {
            val shellVm: AppShellViewModel = hiltViewModel()
            val prefs by shellVm.prefs.collectAsStateWithLifecycle()
            var isUnlocked by remember { mutableStateOf(false) }
            var showSplash by remember { mutableStateOf(true) }

            LaunchedEffect(prefs.languageCode) {
                val targetLocales = LocaleListCompat.forLanguageTags(prefs.languageCode)
                if (AppCompatDelegate.getApplicationLocales() != targetLocales) {
                    AppCompatDelegate.setApplicationLocales(targetLocales)
                }
            }

            WateeraAppTheme(themeMode = prefs.themeMode, accentPreset = prefs.accentPreset, appLook = prefs.appLook, isRtl = prefs.languageCode == "ar") {
                val lockRequired = prefs.biometricLockEnabled && !isUnlocked && BiometricLockGate.canAuthenticate(this)
                if (showSplash) {
                    WateeraSplashScreen(onFinished = { showSplash = false })
                } else if (lockRequired) {
                    val bioTitle = stringResource(R.string.biometric_title)
                    val bioSub = stringResource(R.string.biometric_subtitle)
                    LaunchedEffect(Unit) { BiometricLockGate.promptUnlock(this@MainActivity, bioTitle, bioSub, { isUnlocked = true }, {}) }
                    Box(Modifier.fillMaxSize().background(WateeraTheme.colors.canvasBg).padding(24.dp), contentAlignment = Alignment.Center) {
                        WateeraOutlinedCard(containerColor = WateeraTheme.colors.surfaceMintTint) {
                            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Icon(Icons.Rounded.Lock, null, tint = WateeraTheme.colors.primaryEmerald, modifier = Modifier.size(40.dp))
                                Text(bioTitle, style = MaterialTheme.typography.titleLarge, color = WateeraTheme.colors.textPrimary)
                                Text(bioSub, style = MaterialTheme.typography.bodyMedium, color = WateeraTheme.colors.textSecondary)
                                WateeraPillButton(stringResource(R.string.biometric_button), {
                                    BiometricLockGate.promptUnlock(this@MainActivity, bioTitle, bioSub, { isUnlocked = true }, {})
                                })
                            }
                        }
                    }
                } else if (!prefs.onboardingCompleted) {
                    OnboardingScreen(prefs, shellVm::toggleLanguage, shellVm::cycleTheme, shellVm::setAccentPreset, shellVm::setFinanceEnabled, shellVm::saveGoogleProfile, shellVm::completeOnboarding)
                } else {
                    WateeraRootScaffold(shellVm, incomingShareState.value) { incomingShareState.value = "" }
                }

                val updateState by shellVm.updateState.collectAsStateWithLifecycle()
                val manualActive by shellVm.manualCheckActive.collectAsStateWithLifecycle()
                val downloadProgress by shellVm.downloadProgress.collectAsStateWithLifecycle()
                when (val u = updateState) {
                    is com.wateera.app.core.update.UpdateCheckState.Checking -> if (manualActive) {
                        androidx.compose.material3.AlertDialog(
                            onDismissRequest = {},
                            title = { Text(stringResource(R.string.update_status_checking)) },
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                                    Text(stringResource(R.string.update_checking_desc), style = MaterialTheme.typography.bodySmall)
                                }
                            },
                            confirmButton = {}
                        )
                    }
                    is com.wateera.app.core.update.UpdateCheckState.UpToDate -> if (manualActive) {
                        androidx.compose.material3.AlertDialog(
                            onDismissRequest = { shellVm.dismissUpdateDialog() },
                            title = { Text(stringResource(R.string.update_uptodate_title)) },
                            text = { Text(stringResource(R.string.update_uptodate_body, com.wateera.app.BuildConfig.VERSION_NAME)) },
                            confirmButton = {
                                androidx.compose.material3.TextButton(onClick = { shellVm.dismissUpdateDialog() }) {
                                    Text(stringResource(R.string.action_ok))
                                }
                            }
                        )
                    }
                    is com.wateera.app.core.update.UpdateCheckState.Error -> if (manualActive) {
                        androidx.compose.material3.AlertDialog(
                            onDismissRequest = { shellVm.dismissUpdateDialog() },
                            title = { Text(stringResource(R.string.update_error_title)) },
                            text = { Text(stringResource(R.string.update_error_body)) },
                            confirmButton = {
                                androidx.compose.material3.TextButton(onClick = { shellVm.checkForUpdates(manual = true) }) {
                                    Text(stringResource(R.string.action_retry))
                                }
                            },
                            dismissButton = {
                                androidx.compose.material3.TextButton(onClick = { shellVm.dismissUpdateDialog() }) {
                                    Text(stringResource(R.string.update_btn_later))
                                }
                            }
                        )
                    }
                    is com.wateera.app.core.update.UpdateCheckState.UpdateAvailable -> {
                        androidx.compose.material3.AlertDialog(
                            onDismissRequest = { if (downloadProgress == null) shellVm.dismissUpdateDialog() },
                            title = {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(stringResource(R.string.update_dialog_title))
                                    Text(
                                        text = stringResource(R.string.update_dialog_version, u.currentVersion, u.latestVersion),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = WateeraTheme.colors.primaryEmerald
                                    )
                                }
                            },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (u.releaseNotes.isNotBlank()) {
                                        Text(u.releaseNotes.take(600), style = MaterialTheme.typography.bodySmall, color = WateeraTheme.colors.textSecondary)
                                    }
                                    downloadProgress?.let { p ->
                                        androidx.compose.material3.LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth())
                                        Text(stringResource(R.string.update_downloading_pct, (p * 100).toInt()), style = MaterialTheme.typography.labelSmall, color = WateeraTheme.colors.primaryEmerald)
                                    }
                                }
                            },
                            confirmButton = {
                                androidx.compose.material3.TextButton(
                                    enabled = downloadProgress == null,
                                    onClick = { shellVm.downloadAndInstallUpdate(this@MainActivity, u.apkDownloadUrl, u.releasePageUrl) }
                                ) { Text(stringResource(R.string.update_btn_install)) }
                            },
                            dismissButton = {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    androidx.compose.material3.TextButton(onClick = {
                                        runCatching { startActivity(com.wateera.app.core.update.AppUpdateChecker.openBrowserIntent(u.releasePageUrl)) }
                                        shellVm.dismissUpdateDialog()
                                    }) { Text(stringResource(R.string.update_btn_browser)) }
                                    androidx.compose.material3.TextButton(enabled = downloadProgress == null, onClick = { shellVm.dismissUpdateDialog() }) {
                                        Text(stringResource(R.string.update_btn_later))
                                    }
                                }
                            }
                        )
                    }
                    else -> Unit
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); captureSharedText(intent)
        com.wateera.app.core.permissions.WateeraPermissionManager.ensureAllNotificationChannels(this) }

    private fun captureSharedText(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            intent.getStringExtra(Intent.EXTRA_TEXT)?.takeIf { it.isNotBlank() }?.let { incomingShareState.value = it }
        }
    }
}
