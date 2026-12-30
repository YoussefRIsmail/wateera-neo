package com.wateera.app.feature.more

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wateera.app.R
import com.wateera.app.core.designsystem.*
import com.wateera.app.data.local.UserPrefs

@Composable
fun MoreScreen(
    prefs: UserPrefs,
    onOpenInsights: () -> Unit,
    onOpenLifeHub: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenAdminBroadcast: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    val colors = WateeraTheme.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.canvasBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { WateeraScreenHeader(stringResource(R.string.nav_more), onSearchClick = onOpenSearch, onNotificationClick = onOpenNotifications) }

        item {
            MoreActionCard(
                icon = Icons.Rounded.BarChart,
                tileBg = colors.primaryEmerald,
                tileTint = colors.onPrimaryEmerald,
                title = stringResource(R.string.nav_insights),
                subtitle = stringResource(R.string.more_insights_sub),
                onClick = onOpenInsights
            )
        }

        if (prefs.financeModuleEnabled) {
            item {
                MoreActionCard(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    tileBg = colors.tertiaryLime,
                    tileTint = colors.onTertiaryLime,
                    title = stringResource(R.string.hub_finance),
                    subtitle = stringResource(R.string.more_finance_sub),
                    onClick = onOpenLifeHub
                )
            }
        }

        item {
            MoreActionCard(
                icon = Icons.Rounded.Widgets,
                tileBg = colors.secondaryLilac,
                tileTint = colors.onSecondaryLilac,
                title = stringResource(R.string.life_hub),
                subtitle = stringResource(R.string.more_hub_sub),
                onClick = onOpenLifeHub
            )
        }

        item {
            MoreActionCard(
                icon = Icons.Rounded.DeleteSweep,
                tileBg = colors.surfaceMintTint,
                tileTint = colors.primaryEmerald,
                title = stringResource(R.string.trash_archive_title),
                subtitle = stringResource(R.string.more_trash_sub),
                onClick = onOpenTrash
            )
        }

        if (com.wateera.app.core.notifications.AdminBroadcastManager.isMasterAdmin(prefs.userEmail)) {
            item {
                MoreActionCard(
                    icon = Icons.Rounded.Campaign,
                    tileBg = colors.tertiaryLime,
                    tileTint = colors.onTertiaryLime,
                    title = stringResource(R.string.admin_broadcast_title),
                    subtitle = stringResource(R.string.admin_broadcast_row_desc),
                    onClick = onOpenAdminBroadcast
                )
            }
        }

        item {
            MoreActionCard(
                icon = Icons.Rounded.Settings,
                tileBg = colors.primaryEmerald,
                tileTint = colors.onPrimaryEmerald,
                title = stringResource(R.string.nav_settings),
                subtitle = stringResource(R.string.more_settings_sub),
                onClick = onOpenSettings
            )
        }
    }
}

@Composable
private fun MoreActionCard(
    icon: ImageVector,
    tileBg: Color,
    tileTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = WateeraTheme.colors
    WateeraOutlinedCard(cornerRadius = 18.dp, shadowOffset = 2.5.dp, onClick = onClick) {
        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            WateeraColoredIconTile(icon, tileBg, tileTint, 44.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = colors.textSecondary)
        }
    }
}
