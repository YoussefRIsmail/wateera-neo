package com.wateera.app

import android.os.Bundle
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
import com.wateera.app.ui.navigation.WateeraRootScaffold
import com.wateera.app.ui.viewmodel.WateeraViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: WateeraViewModel = hiltViewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            var isUnlocked by remember { mutableStateOf(false) }

            LaunchedEffect(state.prefs.languageCode) {
                val targetLocales = LocaleListCompat.forLanguageTags(state.prefs.languageCode)
                if (AppCompatDelegate.getApplicationLocales() != targetLocales) {
                    AppCompatDelegate.setApplicationLocales(targetLocales)
                }
            }

            WateeraAppTheme(
                themeMode = state.prefs.themeMode,
                accentPreset = state.prefs.accentPreset,
                isRtl = state.prefs.languageCode == "ar"
            ) {
                val lockRequired = state.prefs.biometricLockEnabled &&
                    !isUnlocked &&
                    BiometricLockGate.canAuthenticate(this)

                if (lockRequired) {
                    val bioTitle = stringResource(R.string.biometric_title)
                    val bioSub = stringResource(R.string.biometric_subtitle)
                    LaunchedEffect(Unit) {
                        BiometricLockGate.promptUnlock(
                            activity = this@MainActivity,
                            title = bioTitle,
                            subtitle = bioSub,
                            onAuthenticated = { isUnlocked = true },
                            onError = {}
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(WateeraTheme.colors.canvasBg)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        WateeraOutlinedCard(containerColor = WateeraTheme.colors.surfaceMintTint) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = WateeraTheme.colors.primaryEmerald,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(bioTitle, style = MaterialTheme.typography.titleLarge, color = WateeraTheme.colors.textPrimary)
                                Text(bioSub, style = MaterialTheme.typography.bodyMedium, color = WateeraTheme.colors.textSecondary)
                                WateeraPillButton(
                                    text = stringResource(R.string.biometric_button),
                                    onClick = {
                                        BiometricLockGate.promptUnlock(
                                            activity = this@MainActivity,
                                            title = bioTitle,
                                            subtitle = bioSub,
                                            onAuthenticated = { isUnlocked = true },
                                            onError = {}
                                        )
                                    }
                                )
                            }
                        }
                    }
                } else {
                    WateeraRootScaffold(viewModel = viewModel)
                }
            }
        }
    }
}
