package com.wateera.app.ui.navigation

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.platform.LocalContext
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
import com.wateera.app.feature.notebook.NotebookScreen
import com.wateera.app.feature.search.GlobalSearchScreen
import com.wateera.app.feature.search.NotificationsScreen
import com.wateera.app.feature.settings.AdminBroadcastScreen
import com.wateera.app.feature.settings.SettingsScreen
import com.wateera.app.feature.today.TodayScreen
import com.wateera.app.feature.trash.TrashArchiveScreen

private data class PrimaryTab(val route: String, val labelRes: Int, val icon: ImageVector)

@Composable
fun WateeraRootScaffold(shellViewModel: AppShellViewModel, sharedIncomingText: String = "", onSharedConsumed: () -> Unit = {}, openQuickCapture: Boolean = false, onQuickCaptureConsumed: () -> Unit = {}) {
    val navController = rememberNavController()
    val prefs by shellViewModel.prefs.collectAsStateWithLifecycle()
    val lastDeleted by shellViewModel.lastDeletedTaskId.collectAsStateWithLifecycle()
    val pendingTodayCount by shellViewModel.pendingTodayCount.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "today"
    val snackbarHostState = remember { SnackbarHostState() }
    val activity = LocalContext.current as? Activity
    var showSmartExitDialog by remember { mutableStateOf(false) }
    var draftReligion by remember(prefs.religion) { mutableStateOf(prefs.religion) }
    var draftGender by remember(prefs.gender) { mutableStateOf(prefs.gender) }

    // One-time, non-blocking, skippable optional complementary profile prompt
    if (prefs.onboardingCompleted && !prefs.complementaryPromptShown) {
        AlertDialog(
            onDismissRequest = { shellViewModel.dismissComplementaryPrompt() },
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
                TextButton(onClick = { shellViewModel.setComplementaryProfile(draftReligion, draftGender) }) {
                    Text(stringResource(R.string.action_save_changes))
                }
            },
            dismissButton = {
                TextButton(onClick = { shellViewModel.dismissComplementaryPrompt() }) {
                    Text(stringResource(R.string.comp_btn_skip))
                }
            }
        )
    }

    LaunchedEffect(openQuickCapture) {
        if (openQuickCapture) {
            navController.navigate("quick_capture") { launchSingleTop = true }
            onQuickCaptureConsumed()
        }
    }

    // Smart Exit Question when pressing Back on the root Home screen
    BackHandler(enabled = currentRoute == "today") {
        showSmartExitDialog = true
    }

    if (showSmartExitDialog) {
        AlertDialog(
            onDismissRequest = { showSmartExitDialog = false },
            title = { Text(stringResource(R.string.smart_exit_title)) },
            text = { Text(if (pendingTodayCount > 0) stringResource(R.string.smart_exit_message_count, pendingTodayCount) else stringResource(R.string.smart_exit_message_done)) },
            confirmButton = {
                TextButton(onClick = { showSmartExitDialog = false; activity?.finish() }) {
                    Text(stringResource(R.string.smart_exit_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSmartExitDialog = false }) {
                    Text(stringResource(R.string.smart_exit_stay))
                }
            }
        )
    }
    val trashMsg = stringResource(R.string.item_moved_to_trash)
    val undoLabel = stringResource(R.string.action_undo)

    LaunchedEffect(sharedIncomingText) { if (sharedIncomingText.isNotBlank()) navController.navigate("quick_capture") }
    LaunchedEffect(lastDeleted) {
        if (lastDeleted != null) {
            val res = snackbarHostState.showSnackbar(trashMsg, actionLabel = undoLabel, duration = SnackbarDuration.Short)
            if (res == SnackbarResult.ActionPerformed) shellViewModel.undoLastDelete() else shellViewModel.clearDeleteBanner()
        }
    }

    // EXACT 4-Tab Floating Pill Bottom Navigation matching provided UI screenshots
    val tabs = remember {
        listOf(
            PrimaryTab("today", R.string.nav_today, Icons.Rounded.WbSunny),
            PrimaryTab("calendar", R.string.nav_calendar, Icons.Rounded.CalendarToday),
            PrimaryTab("insights", R.string.nav_insights, Icons.Rounded.BarChart),
            PrimaryTab("settings", R.string.nav_settings, Icons.Rounded.Settings)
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
    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(colors.canvasBg).statusBarsPadding().imePadding()) {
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

            Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                NavHost(
                    navController = navController,
                    startDestination = "today",
                    modifier = Modifier.fillMaxHeight().widthIn(max = WateeraTheme.metrics.maxContentWidth).fillMaxWidth(),
                    enterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(240)) { it / 10 } },
                    exitTransition = { fadeOut(tween(180)) },
                    popEnterTransition = { fadeIn(tween(200)) + slideInHorizontally(tween(220)) { -it / 10 } },
                    popExitTransition = { fadeOut(tween(180)) + slideOutHorizontally(tween(200)) { it / 10 } }
                ) {
                    composable("today") {
                        TodayScreen(
                            prefs = prefs,
                            onTaskClick = { navController.navigate("detail/$it") },
                            onOpenQuickCapture = { navController.navigate("quick_capture") },
                            onOpenInsights = { navigateTab("insights") },
                            onOpenFocus = { navController.navigate("focus") },
                            onOpenPlan = { navigateTab("calendar") },
                            onOpenNotebook = { navController.navigate("notebook") },
                            onOpenLifeHub = { navController.navigate("life_hub") },
                            onOpenSearch = { navController.navigate("search") },
                            onOpenNotifications = { navController.navigate("notifications") }
                        )
                    }
                    composable("calendar") {
                        CalendarScreen(
                            isArabic = prefs.languageCode == "ar",
                            prefs = prefs,
                            onOpenSearch = { navController.navigate("search") },
                            onOpenNotifications = { navController.navigate("notifications") },
                            onTaskClick = { navController.navigate("detail/$it") }
                        )
                    }
                    composable("insights") {
                        InsightsScreen(
                            prefs = prefs,
                            onToggleStreakFreeze = shellViewModel::setStreakFreeze,
                            onOpenSearch = { navController.navigate("search") },
                            onOpenNotifications = { navController.navigate("notifications") }
                        )
                    }
                    composable("settings") {
                        val updateState by shellViewModel.updateState.collectAsStateWithLifecycle()
                        SettingsScreen(
                            prefs = prefs,
                            updateState = updateState,
                            onToggleAutoUpdate = shellViewModel::setAutoCheckUpdates,
                            onCheckForUpdates = { shellViewModel.checkForUpdates(manual = true) },
                            onOpenTrash = { navController.navigate("trash") },
                            onOpenLifeHub = { navController.navigate("life_hub") },
                            onOpenPrayer = { navController.navigate("prayer") },
                            onOpenAdminBroadcast = { navController.navigate("admin_broadcast") },
                            onOpenSearch = { navController.navigate("search") },
                            onOpenNotifications = { navController.navigate("notifications") }
                        )
                    }
                    composable("prayer") {
                        com.wateera.app.feature.prayer.PrayerScreen(
                            prefs = prefs,
                            onBack = { navController.popBackStack() },
                            onTogglePrayer = shellViewModel::togglePrayerDone,
                            onSelectCity = shellViewModel::setPrayerCity,
                            onSelectAuthority = shellViewModel::setPrayerAuthority,
                            onToggleHanafiAsr = shellViewModel::setHanafiAsr,
                            onToggleExcuseMode = shellViewModel::setExcuseMode,
                            onOpenSearch = { navController.navigate("search") },
                            onOpenNotifications = { navController.navigate("notifications") }
                        )
                    }
                    composable("focus") {
                        FocusScreen(
                            isArabic = prefs.languageCode == "ar",
                            onBack = { navController.popBackStack() },
                            onTaskClick = { navController.navigate("detail/$it") },
                            onOpenQuickCapture = { navController.navigate("quick_capture") },
                            onOpenSearch = { navController.navigate("search") },
                            onOpenNotifications = { navController.navigate("notifications") }
                        )
                    }
                    composable("notebook") {
                        NotebookScreen(
                            isArabic = prefs.languageCode == "ar",
                            onBack = { navController.popBackStack() },
                            onOpenSearch = { navController.navigate("search") },
                            onOpenNotifications = { navController.navigate("notifications") }
                        )
                    }
                    composable("life_hub") {
                        LifeHubScreen(
                            financeEnabled = prefs.financeModuleEnabled,
                            isArabic = prefs.languageCode == "ar",
                            onBack = { navController.popBackStack() },
                            onOpenSearch = { navController.navigate("search") },
                            onOpenNotifications = { navController.navigate("notifications") }
                        )
                    }
                    composable("trash") { TrashArchiveScreen(onBack = { navController.popBackStack() }) }
                    composable("admin_broadcast") { AdminBroadcastScreen(onBack = { navController.popBackStack() }) }
                    composable("search") {
                        GlobalSearchScreen(
                            isArabic = prefs.languageCode == "ar",
                            onBack = { navController.popBackStack() },
                            onTaskClick = { navController.navigate("detail/$it") },
                            onOpenFocus = { navController.navigate("focus") },
                            onOpenPlan = { navigateTab("calendar") },
                            onOpenNotebook = { navController.navigate("notebook") }
                        )
                    }
                    composable("notifications") {
                        NotificationsScreen(
                            onBack = { navController.popBackStack() },
                            onTaskClick = { navController.navigate("detail/$it") }
                        )
                    }
                    composable("quick_capture") {
                        QuickCaptureScreen(
                            prefillText = sharedIncomingText,
                            isArabic = prefs.languageCode == "ar",
                            onBack = { onSharedConsumed(); navController.popBackStack() },
                            onOpenSearch = { navController.navigate("search") },
                            onOpenNotifications = { navController.navigate("notifications") }
                        )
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
                        EditItemScreen(
                            taskId = entry.arguments?.getString("taskId").orEmpty(),
                            isArabic = prefs.languageCode == "ar",
                            onBack = { navController.popBackStack() },
                            onOpenSearch = { navController.navigate("search") },
                            onOpenNotifications = { navController.navigate("notifications") }
                        )
                    }
                }

                SnackbarHost(snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 88.dp))

                if (!useRail) {
                    val showFab = currentRoute !in listOf("quick_capture", "search", "trash", "admin_broadcast") &&
                        !currentRoute.startsWith("detail/") &&
                        !currentRoute.startsWith("edit/")
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = CircleShape,
                            color = androidx.compose.ui.graphics.Color(0xFF1A152E),
                            shadowElevation = 10.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                tabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    Surface(
                                        onClick = { navigateTab(tab.route) },
                                        shape = CircleShape,
                                        color = if (selected) androidx.compose.ui.graphics.Color(0xFFFFFFFF) else androidx.compose.ui.graphics.Color.Transparent
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(
                                                horizontal = if (selected) 14.dp else 12.dp,
                                                vertical = 10.dp
                                            ),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                tab.icon,
                                                contentDescription = stringResource(tab.labelRes),
                                                tint = if (selected) androidx.compose.ui.graphics.Color(0xFF1A152E) else androidx.compose.ui.graphics.Color(0xFFFFFFFF).copy(alpha = 0.78f),
                                                modifier = Modifier.size(20.dp)
                                            )
                                            if (selected) {
                                                Text(
                                                    text = stringResource(tab.labelRes),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = androidx.compose.ui.graphics.Color(0xFF1A152E),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (showFab) {
                            Surface(
                                onClick = { navController.navigate("quick_capture") },
                                modifier = Modifier.size(56.dp),
                                shape = CircleShape,
                                color = colors.primaryEmerald,
                                shadowElevation = 8.dp
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = stringResource(R.string.quick_capture),
                                        tint = colors.onPrimaryEmerald,
                                        modifier = Modifier.size(28.dp)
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
