package com.wateera.app.feature.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wateera.app.R
import com.wateera.app.core.datastore.UserPrefs
import com.wateera.app.core.designsystem.*

@Composable
fun OnboardingScreen(
    prefs: UserPrefs,
    onToggleLanguage: () -> Unit,
    onCycleTheme: () -> Unit,
    onToggleFinance: (Boolean) -> Unit,
    onContinueOffline: () -> Unit
) {
    val colors = WateeraTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        WateeraOutlinedCard(containerColor = colors.surfaceMintTint, cornerRadius = 22.dp) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WateeraColoredIconTile(Icons.Rounded.AutoAwesome, colors.primaryEmerald, colors.onPrimaryEmerald, 46.dp)
                    TextButton(onClick = onContinueOffline) {
                        Text(stringResource(R.string.onboarding_skip), color = colors.textSecondary)
                    }
                }
                Text(stringResource(R.string.onboarding_title), style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                Text(stringResource(R.string.onboarding_subtitle), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)

                WateeraOutlinedCard(cornerRadius = 14.dp, shadowOffset = 2.dp, onClick = onToggleLanguage) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.pref_language), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text(if (prefs.languageCode == "ar") "العربية" else "English", style = MaterialTheme.typography.labelMedium, color = colors.primaryEmerald)
                    }
                }

                WateeraOutlinedCard(cornerRadius = 14.dp, shadowOffset = 2.dp, onClick = onCycleTheme) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.pref_theme), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text(prefs.themeMode, style = MaterialTheme.typography.labelMedium, color = colors.primaryEmerald)
                    }
                }

                WateeraOutlinedCard(cornerRadius = 14.dp, shadowOffset = 2.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.pref_finance_module), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Switch(checked = prefs.financeModuleEnabled, onCheckedChange = onToggleFinance)
                    }
                }

                WateeraPillButton(
                    text = stringResource(R.string.onboarding_continue_offline),
                    onClick = onContinueOffline,
                    filled = true,
                    showArrow = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
