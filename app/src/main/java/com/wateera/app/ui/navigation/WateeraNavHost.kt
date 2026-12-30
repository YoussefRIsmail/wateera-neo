package com.wateera.app.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.wateera.app.R
import com.wateera.app.core.designsystem.WateeraTheme
import com.wateera.app.feature.AppShellViewModel
import com.wateera.app.feature.calendar.CalendarScreen
import com.wateera.app.feature.capture.EditItemScreen
import com.wateera.app.feature.capture.QuickCaptureScreen
import com.wateera.app.feature.detail.ItemDetailScreen
import com.wateera.app.feature.hub.LifeHubScreen
import com.wateera.app.feature.insights.InsightsScreen
import com.wateera.app.feature.settings.SettingsScreen
import com.wateera.app.feature.today.TodayScreen
import com.wateera.app.feature.trash.TrashArchiveScreen

private data class BottomTab(val route: String, val labelRes: Int, val icon: ImageVector)

@Composable
fun WateeraRootScaffold(shellViewModel: AppShellViewModel, sharedIncomingText: String = "", onSharedConsumed: () -> Unit = {}) {
    val navController = rememberNavController()
    val prefs by shellViewModel.prefs.collectAsStateWithLifecycle()
    val lastDeleted by shellViewModel.lastDeletedTaskId.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "today"
    val snackbarHostState = remember { SnackbarHostState() }
    val trashMsg = stringResource(R.string.item_moved_to_trash)
    val undoLabel = stringResource(R.string.action_undo)

    LaunchedEffect(sharedIncomingText) { if (sharedIncomingText.isNotBlank()) navController.navigate("quick_capture") }
    LaunchedEffect(lastDeleted) {
        if (lastDeleted != null) {
            val res = snackbarHostState.showSnackbar(trashMsg, actionLabel = undoLabel, duration = SnackbarDuration.Short)
            if (res == SnackbarResult.ActionPerformed) shellViewModel.undoLastDelete() else shellViewModel.clearDeleteBanner()
        }
    }

    val tabs = remember {
        listOf(
            BottomTab("today", R.string.nav_today, Icons.Rounded.WbSunny),
            BottomTab("calendar", R.string.nav_calendar, Icons.Rounded.CalendarToday),
            BottomTab("insights", R.string.nav_insights, Icons.Rounded.BarChart),
            BottomTab("settings", R.string.nav_settings, Icons.Rounded.Settings)
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(WateeraTheme.colors.canvasBg).statusBarsPadding()) {
        NavHost(navController = navController, startDestination = "today", modifier = Modifier.fillMaxSize()) {
            composable("today") {
                TodayScreen(
                    prefs = prefs,
                    onTaskClick = { navController.navigate("detail/$it") },
                    onOpenQuickCapture = { navController.navigate("quick_capture") },
                    onOpenInsights = { navController.navigate("insights") },
                    onOpenLifeHub = { navController.navigate("life_hub") }
                )
            }
            composable("calendar") { CalendarScreen(isArabic = prefs.languageCode == "ar") }
            composable("insights") { InsightsScreen() }
            composable("settings") {
                val updateState by shellViewModel.updateState.collectAsStateWithLifecycle()
                SettingsScreen(
                    prefs = prefs,
                    updateState = updateState,
                    onToggleAutoUpdate = shellViewModel::setAutoCheckUpdates,
                    onCheckForUpdates = { shellViewModel.checkForUpdates(manual = true) },
                    onOpenTrash = { navController.navigate("trash") }
                )
            }
            composable("life_hub") { LifeHubScreen(financeEnabled = prefs.financeModuleEnabled, onBack = { navController.popBackStack() }, onOpenQuickCapture = { navController.navigate("quick_capture") }) }
            composable("trash") { TrashArchiveScreen(onBack = { navController.popBackStack() }) }
            composable("quick_capture") { QuickCaptureScreen(prefillText = sharedIncomingText, onBack = { onSharedConsumed(); navController.popBackStack() }) }
            composable("detail/{taskId}", arguments = listOf(navArgument("taskId") { type = NavType.StringType })) { entry ->
                ItemDetailScreen(
                    taskId = entry.arguments?.getString("taskId").orEmpty(),
                    isArabic = prefs.languageCode == "ar",
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate("edit/$it") },
                    onDeleted = shellViewModel::notifyTaskDeleted
                )
            }
            composable("edit/{taskId}", arguments = listOf(navArgument("taskId") { type = NavType.StringType })) { entry ->
                EditItemScreen(taskId = entry.arguments?.getString("taskId").orEmpty(), onBack = { navController.popBackStack() })
            }
        }

        SnackbarHost(snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 86.dp))

        val colors = WateeraTheme.colors
        Box(modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Box(modifier = Modifier.matchParentSize().offset(y = 3.dp).clip(CircleShape).background(colors.inkOutline))
            Surface(shape = CircleShape, color = colors.surfaceCard, border = BorderStroke(1.5.dp, colors.inkOutline)) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.CenterVertically) {
                    tabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clip(CircleShape).clickable {
                                if (!selected) navController.navigate(tab.route) { popUpTo("today") { saveState = true }; launchSingleTop = true; restoreState = true }
                            }.padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Box(modifier = Modifier.clip(CircleShape).background(if (selected) colors.primaryEmerald else colors.surfaceCard).padding(horizontal = 14.dp, vertical = 5.dp), contentAlignment = Alignment.Center) {
                                Icon(tab.icon, stringResource(tab.labelRes), tint = if (selected) colors.onPrimaryEmerald else colors.textSecondary, modifier = Modifier.size(20.dp))
                            }
                            Text(stringResource(tab.labelRes), style = MaterialTheme.typography.bodySmall, color = if (selected) colors.primaryEmerald else colors.textSecondary)
                        }
                    }
                }
            }
        }
    }
}
