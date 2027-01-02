package com.wateera.app.ui.navigation

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.wateera.app.R
import com.wateera.app.core.designsystem.WateeraMotionSpecs
import com.wateera.app.core.designsystem.WateeraTheme
import com.wateera.app.core.designsystem.WateeraTransitions
import com.wateera.app.core.designsystem.wateeraPressBounce
import com.wateera.app.feature.AppShellViewModel
import com.wateera.app.feature.calendar.CalendarScreen
import com.wateera.app.feature.capture.EditItemScreen
import com.wateera.app.feature.capture.QuickCaptureScreen
import com.wateera.app.feature.detail.ItemDetailScreen
import com.wateera.app.feature.focus.FocusScreen
import com.wateera.app.feature.insights.InsightsScreen
import com.wateera.app.feature.notebook.NotebookScreen
import com.wateera.app.feature.prayer.PrayerScreen
import com.wateera.app.feature.search.GlobalSearchScreen
import com.wateera.app.feature.search.NotificationsScreen
import com.wateera.app.feature.settings.SettingsScreen
import com.wateera.app.feature.today.TodayScreen
import com.wateera.app.feature.trash.TrashArchiveScreen

private data class PrimaryTab(val route: String, val labelRes: Int, val icon: ImageVector)

@Composable
fun WateeraRootScaffold(
    shellViewModel: AppShellViewModel,
    sharedIncomingText: String = "",
    onSharedConsumed: () -> Unit = {},
    openQuickCapture: Boolean = false,
    onQuickCaptureConsumed: () -> Unit = {}
) {
    val navController = rememberNavController()
    val prefs by shellViewModel.prefs.collectAsStateWithLifecycle()
    val lastDeleted by shellViewModel.lastDeletedItem.collectAsStateWithLifecycle()
    val pendingTodayCount by shellViewModel.pendingTodayCount.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route?.substringBefore("?") ?: "today"
    val snackbarHostState = remember { SnackbarHostState() }
    val activity = LocalContext.current as? Activity
    var showSmartExitDialog by remember { mutableStateOf(false) }

    LaunchedEffect(openQuickCapture) {
        if (openQuickCapture) {
            navController.navigate("quick_capture") { launchSingleTop = true }
            onQuickCaptureConsumed()
        }
    }

    // Smart Exit confirmation on the root Home tab only
    BackHandler(enabled = currentRoute == "today") {
        showSmartExitDialog = true
    }

    if (showSmartExitDialog) {
        AlertDialog(
            onDismissRequest = { showSmartExitDialog = false },
            title = { Text(stringResource(R.string.smart_exit_title)) },
            text = {
                Text(
                    if (pendingTodayCount > 0) stringResource(R.string.smart_exit_message_count, pendingTodayCount)
                    else stringResource(R.string.smart_exit_message_done)
                )
            },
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

    LaunchedEffect(sharedIncomingText) {
        if (sharedIncomingText.isNotBlank()) {
            navController.navigate("quick_capture") { launchSingleTop = true }
        }
    }
    LaunchedEffect(lastDeleted) {
        if (lastDeleted != null) {
            val res = snackbarHostState.showSnackbar(trashMsg, actionLabel = undoLabel, duration = SnackbarDuration.Short)
            if (res == SnackbarResult.ActionPerformed) shellViewModel.undoLastDelete() else shellViewModel.clearDeleteBanner()
        }
    }

    // V8.0: 4 Fixed Thumb-Zone Tabs (MIRAS-inspired calm simplicity)
    val primaryTabs = remember {
        listOf(
            PrimaryTab("today", R.string.nav_today, Icons.Rounded.Today),
            PrimaryTab("calendar", R.string.nav_plan_tab, Icons.Rounded.CalendarMonth),
            PrimaryTab("insights", R.string.nav_progress_tab, Icons.Rounded.BarChart),
            PrimaryTab("settings", R.string.nav_account_tab, Icons.Rounded.Person)
        )
    }

    fun navigateTab(route: String) {
        val target = if (route == "today") "today?manageHabits=false" else route
        if (currentRoute != route) {
            navController.navigate(target) {
                popUpTo(navController.graph.startDestinationId) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val colors = WateeraTheme.colors
    val rtlSign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
            .statusBarsPadding()
            .imePadding()
    ) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    containerColor = colors.surfaceCard,
                    header = {
                        FloatingActionButton(
                            onClick = { navController.navigate("quick_capture") { launchSingleTop = true } },
                            containerColor = colors.primaryEmerald,
                            contentColor = colors.onPrimaryEmerald
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.quick_capture))
                        }
                    }
                ) {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        primaryTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(tab.route) },
                                icon = { Icon(tab.icon, stringResource(tab.labelRes)) },
                                label = { Text(stringResource(tab.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.TopCenter
            ) {
                NavHost(
                    navController = navController,
                    startDestination = "today?manageHabits={manageHabits}",
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = WateeraTheme.metrics.maxContentWidth)
                        .fillMaxWidth(),
                    enterTransition = { WateeraTransitions.tabEnter(rtlSign) },
                    exitTransition = { WateeraTransitions.tabExit(rtlSign) },
                    popEnterTransition = { WateeraTransitions.tabPopEnter(rtlSign) },
                    popExitTransition = { WateeraTransitions.tabPopExit(rtlSign) }
                ) {
                    composable(
                        route = "today?manageHabits={manageHabits}",
                        arguments = listOf(navArgument("manageHabits") { type = NavType.BoolType; defaultValue = false })
                    ) { entry ->
                        TodayScreen(
                            prefs = prefs,
                            initialManageHabits = entry.arguments?.getBoolean("manageHabits") ?: false,
                            onTaskClick = { navController.navigate("detail/$it") },
                            onOpenQuickCapture = { navController.navigate("quick_capture") },
                            onOpenInsights = { navigateTab("insights") },
                            onOpenFocus = { tab -> navController.navigate("focus?tab=$tab") },
                            onOpenPlan = { navigateTab("calendar") },
                            onOpenNotebook = { tab, noteId -> navController.navigate("notebook?tab=$tab&noteId=$noteId") },
                            onOpenLifeHub = { navigateTab("calendar") },
                            onOpenSearch = { navController.navigate("search") },
                            onOpenNotifications = { navController.navigate("notifications") },
                            onOpenPrayer = { navController.navigate("prayer") },
                            onOpenProfileSettings = { navigateTab("settings") }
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
                            onOpenLifeHub = { navigateTab("calendar") },
                            onOpenPrayer = { navController.navigate("prayer") },
                            onOpenAdminBroadcast = {},
                            onOpenSearch = { navController.navigate("search") },
                            onOpenNotifications = { navController.navigate("notifications") }
                        )
                    }
                    composable("prayer") {
                        PrayerScreen(
                            prefs = prefs,
                            onBack = { navController.popBackStack() },
                            onTogglePrayer = shellViewModel::togglePrayerDone,
                            onSelectCity = shellViewModel::setPrayerCity,
                            onSelectAuthority = shellViewModel::setPrayerAuthority,
                            onToggleHanafiAsr = shellViewModel::setHanafiAsr,
                            onToggleExcuseMode = shellViewModel::setExcuseMode,
                            onToggleStreakFreeze = shellViewModel::setStreakFreeze,
                            onTogglePrayerNotify = { key, cb -> shellViewModel.togglePrayerNotification(key, cb) },
                            onUpdateAdhkarCount = shellViewModel::setAdhkarCount,
                            onResetAdhkarCount = shellViewModel::resetAdhkarCount,
                            onOpenSearch = { navController.navigate("search") },
                            onOpenNotifications = { navController.navigate("notifications") }
                        )
                    }
                    composable(
                        route = "focus?tab={tab}",
                        arguments = listOf(navArgument("tab") { type = NavType.IntType; defaultValue = 0 })
                    ) { entry ->
                        FocusScreen(
                            isArabic = prefs.languageCode == "ar",
                            initialTab = entry.arguments?.getInt("tab") ?: 0,
                            onBack = { navController.popBackStack() },
                            onTaskClick = { navController.navigate("detail/$it") },
                            onOpenQuickCapture = { navController.navigate("quick_capture") },
                            onOpenLifeHub = { navigateTab("calendar") },
                            onOpenSearch = { navController.navigate("search") },
                            onOpenNotifications = { navController.navigate("notifications") }
                        )
                    }
                    composable(
                        route = "notebook?tab={tab}&noteId={noteId}",
                        arguments = listOf(
                            navArgument("tab") { type = NavType.IntType; defaultValue = 0 },
                            navArgument("noteId") { type = NavType.StringType; defaultValue = "" }
                        )
                    ) { entry ->
                        NotebookScreen(
                            isArabic = prefs.languageCode == "ar",
                            initialTab = entry.arguments?.getInt("tab") ?: 0,
                            initialNoteId = entry.arguments?.getString("noteId").orEmpty(),
                            onBack = { navController.popBackStack() },
                            onOpenSearch = { navController.navigate("search") },
                            onOpenNotifications = { navController.navigate("notifications") }
                        )
                    }
                    composable(
                        route = "trash",
                        enterTransition = { WateeraTransitions.modalEnter() },
                        exitTransition = { WateeraTransitions.modalExit() },
                        popEnterTransition = { WateeraTransitions.tabPopEnter(rtlSign) },
                        popExitTransition = { WateeraTransitions.modalExit() }
                    ) {
                        TrashArchiveScreen(
                            isArabic = prefs.languageCode == "ar",
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(
                        route = "search",
                        enterTransition = { WateeraTransitions.modalEnter() },
                        exitTransition = { WateeraTransitions.modalExit() },
                        popEnterTransition = { WateeraTransitions.tabPopEnter(rtlSign) },
                        popExitTransition = { WateeraTransitions.modalExit() }
                    ) {
                        GlobalSearchScreen(
                            isArabic = prefs.languageCode == "ar",
                            onBack = { navController.popBackStack() },
                            onTaskClick = { navController.navigate("detail/$it") },
                            onOpenFocus = { tab -> navController.navigate("focus?tab=$tab") },
                            onOpenPlan = { navigateTab("calendar") },
                            onOpenNotebook = { tab, noteId -> navController.navigate("notebook?tab=$tab&noteId=$noteId") },
                            onOpenPrayer = { navController.navigate("prayer") },
                            onOpenLifeHub = { navigateTab("calendar") },
                            onOpenHabits = { navController.navigate("today?manageHabits=true") },
                            onOpenSettings = { navigateTab("settings") }
                        )
                    }
                    composable(
                        route = "notifications",
                        enterTransition = { WateeraTransitions.modalEnter() },
                        exitTransition = { WateeraTransitions.modalExit() },
                        popEnterTransition = { WateeraTransitions.tabPopEnter(rtlSign) },
                        popExitTransition = { WateeraTransitions.modalExit() }
                    ) {
                        NotificationsScreen(
                            onBack = { navController.popBackStack() },
                            onTaskClick = { navController.navigate("detail/$it") }
                        )
                    }
                    composable(
                        route = "quick_capture",
                        enterTransition = { WateeraTransitions.modalEnter() },
                        exitTransition = { WateeraTransitions.modalExit() },
                        popEnterTransition = { WateeraTransitions.tabPopEnter(rtlSign) },
                        popExitTransition = { WateeraTransitions.modalExit() }
                    ) {
                        QuickCaptureScreen(
                            prefillText = sharedIncomingText,
                            isArabic = prefs.languageCode == "ar",
                            onBack = { onSharedConsumed(); navController.popBackStack() },
                            onOpenSearch = { navController.navigate("search") },
                            onOpenNotifications = { navController.navigate("notifications") }
                        )
                    }
                    composable(
                        route = "detail/{taskId}",
                        arguments = listOf(navArgument("taskId") { type = NavType.StringType }),
                        enterTransition = { WateeraTransitions.detailEnter(rtlSign) },
                        exitTransition = { WateeraTransitions.detailExit(rtlSign) },
                        popEnterTransition = { WateeraTransitions.detailPopEnter(rtlSign) },
                        popExitTransition = { WateeraTransitions.detailPopExit(rtlSign) }
                    ) { entry ->
                        ItemDetailScreen(
                            taskId = entry.arguments?.getString("taskId").orEmpty(),
                            isArabic = prefs.languageCode == "ar",
                            onBack = { navController.popBackStack() },
                            onEdit = { navController.navigate("edit/$it") },
                            onDeleted = shellViewModel::notifyTaskDeleted,
                            onStartFocus = { navController.navigate("focus?tab=0") },
                            onOpenLifeHub = { navigateTab("calendar") },
                            onOpenSearch = { navController.navigate("search") },
                            onOpenNotifications = { navController.navigate("notifications") }
                        )
                    }
                    composable(
                        route = "edit/{taskId}",
                        arguments = listOf(navArgument("taskId") { type = NavType.StringType }),
                        enterTransition = { WateeraTransitions.detailEnter(rtlSign) },
                        exitTransition = { WateeraTransitions.detailExit(rtlSign) },
                        popEnterTransition = { WateeraTransitions.detailPopEnter(rtlSign) },
                        popExitTransition = { WateeraTransitions.detailPopExit(rtlSign) }
                    ) { entry ->
                        EditItemScreen(
                            taskId = entry.arguments?.getString("taskId").orEmpty(),
                            isArabic = prefs.languageCode == "ar",
                            onBack = { navController.popBackStack() },
                            onOpenSearch = { navController.navigate("search") },
                            onOpenNotifications = { navController.navigate("notifications") }
                        )
                    }
                }

                SnackbarHost(
                    snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 86.dp)
                )

                if (!useRail) {
                    val showFab = currentRoute == "today" || currentRoute == "calendar"

                    androidx.compose.animation.AnimatedVisibility(
                        visible = showFab,
                        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.74f, animationSpec = WateeraMotionSpecs.PlayfulSpring),
                        exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.75f, animationSpec = tween(140)),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .navigationBarsPadding()
                            .padding(end = 18.dp, bottom = 78.dp)
                    ) {
                        Surface(
                            onClick = { navController.navigate("quick_capture") { launchSingleTop = true } },
                            modifier = Modifier
                                .wateeraPressBounce(0.90f)
                                .size(54.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = colors.primaryEmerald,
                            shadowElevation = 6.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.quick_capture),
                                    tint = colors.onPrimaryEmerald,
                                    modifier = Modifier.size(27.dp)
                                )
                            }
                        }
                    }

                    // V8.0 Clean 4-Tab Fixed Bottom Bar (Thumb Zone)
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(),
                        color = colors.surfaceCard,
                        border = BorderStroke(1.dp, colors.dividerSubtle),
                        shadowElevation = 6.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            primaryTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                val pillColor by animateColorAsState(
                                    targetValue = if (selected) colors.surfaceMintTint else Color.Transparent,
                                    animationSpec = tween(200, easing = WateeraMotionSpecs.CalmEasing),
                                    label = "tabPill_${tab.route}"
                                )
                                val contentColor by animateColorAsState(
                                    targetValue = if (selected) colors.primaryEmerald else colors.textSecondary,
                                    animationSpec = tween(180),
                                    label = "tabTint_${tab.route}"
                                )
                                val iconScale by animateFloatAsState(
                                    targetValue = if (selected) 1.12f else 1.0f,
                                    animationSpec = WateeraMotionSpecs.PlayfulSpring,
                                    label = "tabScale_${tab.route}"
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .wateeraPressBounce(0.93f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { navigateTab(tab.route) }
                                        .padding(vertical = 5.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(pillColor)
                                            .padding(horizontal = 16.dp, vertical = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            tab.icon,
                                            contentDescription = stringResource(tab.labelRes),
                                            tint = contentColor,
                                            modifier = Modifier
                                                .size(22.dp)
                                                .graphicsLayer {
                                                    scaleX = iconScale
                                                    scaleY = iconScale
                                                }
                                        )
                                    }
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = contentColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
