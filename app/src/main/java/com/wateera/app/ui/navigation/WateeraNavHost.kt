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
import com.wateera.app.feature.focus.FocusScreen
import com.wateera.app.feature.hub.LifeHubScreen
import com.wateera.app.feature.insights.InsightsScreen
import com.wateera.app.feature.more.MoreScreen
import com.wateera.app.feature.notebook.NotebookScreen
import com.wateera.app.feature.search.GlobalSearchScreen
import com.wateera.app.feature.search.NotificationsScreen
import com.wateera.app.feature.settings.AdminBroadcastScreen
import com.wateera.app.feature.settings.SettingsScreen
import com.wateera.app.feature.today.TodayScreen
import com.wateera.app.feature.trash.TrashArchiveScreen

private data class PrimaryTab(val route: String, val labelRes: Int, val icon: ImageVector)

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

    // Section 5 Master IA: 5 Primary Destinations (Today, Plan, Focus, Notebook, More)
    val tabs = remember {
        listOf(
            PrimaryTab("today", R.string.nav_today, Icons.Rounded.WbSunny),
            PrimaryTab("plan", R.string.nav_plan, Icons.Rounded.CalendarToday),
            PrimaryTab("focus", R.string.nav_focus, Icons.Rounded.CheckCircle),
            PrimaryTab("notebook", R.string.nav_notebook, Icons.Rounded.MenuBook),
            PrimaryTab("more", R.string.nav_more, Icons.Rounded.GridView)
        )
    }

    fun navigateTab(route: String) {
        if (currentRoute != route) {
            navController.navigate(route) {
                popUpTo("today") { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val colors = WateeraTheme.colors
    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(colors.canvasBg).statusBarsPadding()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(containerColor = colors.surfaceCard) {
                    tabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTab(tab.route) },
                            icon = { Icon(tab.icon, stringResource(tab.labelRes)) },
                            label = { Text(stringResource(tab.labelRes)) }
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                NavHost(navController = navController, startDestination = "today", modifier = Modifier.fillMaxSize()) {
                    composable("today") {
                        TodayScreen(
                            prefs = prefs,
                            onTaskClick = { navController.navigate("detail/$it") },
                            onOpenQuickCapture = { navController.navigate("quick_capture") },
                            onOpenInsights = { navController.navigate("insights") },
                            onOpenFocus = { navigateTab("focus") },
                            onOpenPlan = { navigateTab("plan") },
                            onOpenNotebook = { navigateTab("notebook") },
                            onOpenSearch = { navController.navigate("search") },
                            onOpenNotifications = { navController.navigate("notifications") }
                        )
                    }
                    composable("plan") {
                        CalendarScreen(
                            isArabic = prefs.languageCode == "ar",
                            onOpenSearch = { navController.navigate("search") },
                            onOpenNotifications = { navController.navigate("notifications") },
                            onTaskClick = { navController.navigate("detail/$it") }
                        )
                    }
                    composable("focus") {
                        FocusScreen(
                            onTaskClick = { navController.navigate("detail/$it") },
                            onOpenQuickCapture = { navController.navigate("quick_capture") },
                            onOpenSearch = { navController.navigate("search") },
                            onOpenNotifications = { navController.navigate("notifications") }
                        )
                    }
                    composable("notebook") {
                        NotebookScreen(
                            onOpenSearch = { navController.navigate("search") },
                            onOpenNotifications = { navController.navigate("notifications") }
                        )
                    }
                    composable("more") {
                        MoreScreen(
                            prefs = prefs,
                            onOpenInsights = { navController.navigate("insights") },
                            onOpenLifeHub = { navController.navigate("life_hub") },
                            onOpenTrash = { navController.navigate("trash") },
                            onOpenAdminBroadcast = { navController.navigate("admin_broadcast") },
                            onOpenSettings = { navController.navigate("settings") },
                            onOpenSearch = { navController.navigate("search") },
                            onOpenNotifications = { navController.navigate("notifications") }
                        )
                    }
                    composable("insights") { InsightsScreen() }
                    composable("settings") {
                        val updateState by shellViewModel.updateState.collectAsStateWithLifecycle()
                        SettingsScreen(
                            prefs = prefs,
                            updateState = updateState,
                            onToggleAutoUpdate = shellViewModel::setAutoCheckUpdates,
                            onCheckForUpdates = { shellViewModel.checkForUpdates(manual = true) },
                            onOpenTrash = { navController.navigate("trash") },
                            onOpenAdminBroadcast = { navController.navigate("admin_broadcast") }
                        )
                    }
                    composable("life_hub") {
                        LifeHubScreen(
                            financeEnabled = prefs.financeModuleEnabled,
                            onBack = { navController.popBackStack() },
                            onOpenQuickCapture = { navController.navigate("quick_capture") }
                        )
                    }
                    composable("trash") { TrashArchiveScreen(onBack = { navController.popBackStack() }) }
                    composable("admin_broadcast") { AdminBroadcastScreen(onBack = { navController.popBackStack() }) }
                    composable("search") {
                        GlobalSearchScreen(
                            onBack = { navController.popBackStack() },
                            onTaskClick = { navController.navigate("detail/$it") },
                            onOpenFocus = { navigateTab("focus") },
                            onOpenPlan = { navigateTab("plan") },
                            onOpenNotebook = { navigateTab("notebook") }
                        )
                    }
                    composable("notifications") {
                        NotificationsScreen(
                            onBack = { navController.popBackStack() },
                            onTaskClick = { navController.navigate("detail/$it") }
                        )
                    }
                    composable("quick_capture") {
                        QuickCaptureScreen(prefillText = sharedIncomingText, onBack = { onSharedConsumed(); navController.popBackStack() })
                    }
                    composable("detail/{taskId}", arguments = listOf(navArgument("taskId") { type = NavType.StringType })) { entry ->
                        ItemDetailScreen(
                            taskId = entry.arguments?.getString("taskId").orEmpty(),
                            isArabic = prefs.languageCode == "ar",
                            onBack = { navController.popBackStack() },
                            onEdit = { navController.navigate("edit/$it") },
                            onDeleted = shellViewModel::notifyTaskDeleted,
                            onOpenSearch = { navController.navigate("search") },
                            onOpenNotifications = { navController.navigate("notifications") }
                        )
                    }
                    composable("edit/{taskId}", arguments = listOf(navArgument("taskId") { type = NavType.StringType })) { entry ->
                        EditItemScreen(taskId = entry.arguments?.getString("taskId").orEmpty(), onBack = { navController.popBackStack() })
                    }
                }

                SnackbarHost(snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 86.dp))

                if (!useRail) {
                    Box(modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Box(modifier = Modifier.matchParentSize().offset(y = 3.dp).clip(CircleShape).background(colors.inkOutline))
                        Surface(shape = CircleShape, color = colors.surfaceCard, border = BorderStroke(1.5.dp, colors.inkOutline)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 7.dp), horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.CenterVertically) {
                                tabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.clip(CircleShape).clickable { navigateTab(tab.route) }.padding(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Box(modifier = Modifier.clip(CircleShape).background(if (selected) colors.primaryEmerald else colors.surfaceCard).padding(horizontal = 11.dp, vertical = 4.dp), contentAlignment = Alignment.Center) {
                                            Icon(tab.icon, stringResource(tab.labelRes), tint = if (selected) colors.onPrimaryEmerald else colors.textSecondary, modifier = Modifier.size(19.dp))
                                        }
                                        Text(stringResource(tab.labelRes), style = MaterialTheme.typography.labelSmall, color = if (selected) colors.primaryEmerald else colors.textSecondary, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
