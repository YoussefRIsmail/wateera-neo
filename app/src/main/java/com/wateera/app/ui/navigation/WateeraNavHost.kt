package com.wateera.app.ui.navigation

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.wateera.app.core.designsystem.WateeraMotionSpecs
import com.wateera.app.core.designsystem.WateeraTheme
import com.wateera.app.core.designsystem.WateeraTransitions
import com.wateera.app.core.designsystem.WateeraDotGridBackground
import com.wateera.app.core.designsystem.wateeraPressBounce
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.RoundedCornerShape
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
    val lastDeleted by shellViewModel.lastDeletedItem.collectAsStateWithLifecycle()
    val pendingTodayCount by shellViewModel.pendingTodayCount.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route?.substringBefore("?") ?: "today"
    val snackbarHostState = remember { SnackbarHostState() }
    val activity = LocalContext.current as? Activity
    var showSmartExitDialog by remember { mutableStateOf(false) }
    var showMorePopover by remember { mutableStateOf(false) }
    var showCustomizeBarDialog by remember { mutableStateOf(false) }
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

    BackHandler(enabled = showMorePopover) {
        showMorePopover = false
    }

    // Smart Exit Question when pressing Back on the root Home screen
    BackHandler(enabled = currentRoute == "today" && !showMorePopover) {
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

    LaunchedEffect(sharedIncomingText) { if (sharedIncomingText.isNotBlank()) navController.navigate("quick_capture") { launchSingleTop = true } }
    LaunchedEffect(lastDeleted) {
        if (lastDeleted != null) {
            val res = snackbarHostState.showSnackbar(trashMsg, actionLabel = undoLabel, duration = SnackbarDuration.Short)
            if (res == SnackbarResult.ActionPerformed) shellViewModel.undoLastDelete() else shellViewModel.clearDeleteBanner()
        }
    }

    val allNavItems = remember {
        listOf(
            PrimaryTab("today", R.string.nav_today, Icons.Rounded.CheckCircleOutline),
            PrimaryTab("calendar", R.string.nav_calendar, Icons.Rounded.CalendarMonth),
            PrimaryTab("notebook", R.string.notebook_title, Icons.Rounded.MenuBook),
            PrimaryTab("insights", R.string.nav_insights, Icons.Rounded.BarChart),
            PrimaryTab("life_hub", R.string.life_hub, Icons.Rounded.Flag),
            PrimaryTab("focus", R.string.focus_title, Icons.Rounded.Timer),
            PrimaryTab("prayer", R.string.prayer_screen_title, Icons.Rounded.NightsStay),
            PrimaryTab("settings", R.string.nav_settings, Icons.Rounded.Settings)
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
    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(colors.canvasBg).statusBarsPadding().imePadding()) {
        WateeraDotGridBackground(modifier = Modifier.fillMaxSize())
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
                        allNavItems.forEach { tab ->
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

            Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                NavHost(
                    navController = navController,
                    startDestination = "today?manageHabits={manageHabits}",
                    modifier = Modifier.fillMaxHeight().widthIn(max = WateeraTheme.metrics.maxContentWidth).fillMaxWidth(),
                    enterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(240)) { rtlSign * (it / 10) } },
                    exitTransition = { fadeOut(tween(180)) },
                    popEnterTransition = { fadeIn(tween(200)) + slideInHorizontally(tween(220)) { -rtlSign * (it / 10) } },
                    popExitTransition = { fadeOut(tween(180)) + slideOutHorizontally(tween(200)) { rtlSign * (it / 10) } }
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
                            onOpenLifeHub = { tab -> navController.navigate("life_hub?tab=$tab") },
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
                            onOpenLifeHub = { navController.navigate("life_hub?tab=0") },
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
                            onOpenLifeHub = { tab -> navController.navigate("life_hub?tab=$tab") },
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
                        route = "life_hub?tab={tab}",
                        arguments = listOf(navArgument("tab") { type = NavType.IntType; defaultValue = 0 })
                    ) { entry ->
                        LifeHubScreen(
                            financeEnabled = prefs.financeModuleEnabled,
                            isArabic = prefs.languageCode == "ar",
                            initialTab = entry.arguments?.getInt("tab") ?: 0,
                            onEnableFinance = { shellViewModel.setFinanceEnabled(true) },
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
                    ) { TrashArchiveScreen(isArabic = prefs.languageCode == "ar", onBack = { navController.popBackStack() }) }
                    composable(
                        route = "admin_broadcast",
                        enterTransition = { WateeraTransitions.modalEnter() },
                        exitTransition = { WateeraTransitions.modalExit() },
                        popEnterTransition = { WateeraTransitions.tabPopEnter(rtlSign) },
                        popExitTransition = { WateeraTransitions.modalExit() }
                    ) { AdminBroadcastScreen(onBack = { navController.popBackStack() }) }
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
                            onOpenLifeHub = { tab -> navController.navigate("life_hub?tab=$tab") },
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
                            onOpenLifeHub = { tab -> navController.navigate("life_hub?tab=$tab") },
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

                SnackbarHost(snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 88.dp))

                if (!useRail) {
                    val pinnedRoutes = remember(prefs.navBarOrderCsv) {
                        val parsed = prefs.navBarOrderCsv.split(",").map { it.trim() }.filter { r -> allNavItems.any { it.route == r } }.distinct()
                        if (parsed.size >= 3) parsed.take(4) else listOf("today", "calendar", "notebook", "insights")
                    }
                    val barTabs = remember(pinnedRoutes) {
                        pinnedRoutes.mapNotNull { r -> allNavItems.firstOrNull { it.route == r } }
                    }
                    val moreTabs = remember(pinnedRoutes) {
                        allNavItems.filter { it.route !in pinnedRoutes }
                    }
                    val showFab = !showMorePopover &&
                        currentRoute !in listOf("quick_capture", "search", "trash", "admin_broadcast", "settings") &&
                        !currentRoute.startsWith("detail/") &&
                        !currentRoute.startsWith("edit/")

                    androidx.compose.animation.AnimatedVisibility(
                        visible = showFab,
                        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.72f, animationSpec = WateeraMotionSpecs.PlayfulSpring),
                        exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.75f, animationSpec = tween(140)),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .navigationBarsPadding()
                            .padding(end = 18.dp, bottom = 78.dp)
                    ) {
                        Surface(
                            onClick = { navController.navigate("quick_capture") },
                            modifier = Modifier
                                .wateeraPressBounce(0.90f)
                                .size(54.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = colors.primaryEmerald,
                            shadowElevation = 8.dp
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

                    // Floating "More" Popover Scrim & Animated Card
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showMorePopover,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(140))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(colors.canvasBg.copy(alpha = 0.28f))
                                .clickable(
                                    indication = null,
                                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                                ) { showMorePopover = false }
                        )
                    }
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showMorePopover,
                        enter = fadeIn(tween(200)) +
                            scaleIn(
                                initialScale = 0.84f,
                                transformOrigin = TransformOrigin(if (rtlSign < 0) 0.1f else 0.9f, 1f),
                                animationSpec = WateeraMotionSpecs.PlayfulSpring
                            ) +
                            slideInVertically(tween(260, easing = WateeraMotionSpecs.SilkEasing)) { it / 4 },
                        exit = fadeOut(tween(140)) +
                            scaleOut(
                                targetScale = 0.88f,
                                transformOrigin = TransformOrigin(if (rtlSign < 0) 0.1f else 0.9f, 1f),
                                animationSpec = tween(140)
                            ) +
                            slideOutVertically(tween(160)) { it / 5 },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .navigationBarsPadding()
                            .padding(end = 14.dp, bottom = 74.dp)
                    ) {
                        Surface(
                            modifier = Modifier.widthIn(min = 196.dp, max = 230.dp),
                            shape = RoundedCornerShape(22.dp),
                            color = colors.surfaceCard,
                            border = BorderStroke(1.dp, colors.dividerSubtle),
                            shadowElevation = 12.dp
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stringResource(R.string.nav_more_menu),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Surface(
                                        onClick = { showMorePopover = false; showCustomizeBarDialog = true },
                                        shape = CircleShape,
                                        color = colors.surfaceMintTint,
                                        modifier = Modifier.wateeraPressBounce(0.92f).size(30.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.nav_customize_bar), tint = colors.primaryEmerald, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                HorizontalDivider(color = colors.dividerSubtle)
                                moreTabs.forEach { tab ->
                                    val isCurrent = currentRoute == tab.route
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .wateeraPressBounce(0.96f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isCurrent) colors.surfaceMintTint else androidx.compose.ui.graphics.Color.Transparent)
                                            .clickable {
                                                showMorePopover = false
                                                navigateTab(tab.route)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(tab.icon, contentDescription = null, tint = if (isCurrent) colors.primaryEmerald else colors.textPrimary, modifier = Modifier.size(20.dp))
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isCurrent) colors.primaryEmerald else colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Clean Docked Calm Editorial Bottom Bar with Spring Active Pill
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
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            barTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                val pillColor by animateColorAsState(
                                    targetValue = if (selected) colors.surfaceMintTint else androidx.compose.ui.graphics.Color.Transparent,
                                    animationSpec = tween(220, easing = WateeraMotionSpecs.CalmEasing),
                                    label = "tabPill_${tab.route}"
                                )
                                val contentColor by animateColorAsState(
                                    targetValue = if (selected) colors.primaryEmerald else colors.textSecondary,
                                    animationSpec = tween(200),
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
                                        .wateeraPressBounce(0.92f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            showMorePopover = false
                                            navigateTab(tab.route)
                                        }
                                        .padding(vertical = 5.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(pillColor)
                                            .padding(horizontal = 12.dp, vertical = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            tab.icon,
                                            contentDescription = stringResource(tab.labelRes),
                                            tint = contentColor,
                                            modifier = Modifier
                                                .size(21.dp)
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
                            // "More" Button
                            val moreActive = showMorePopover || moreTabs.any { it.route == currentRoute }
                            val morePillColor by animateColorAsState(
                                targetValue = if (moreActive) colors.surfaceMintTint else androidx.compose.ui.graphics.Color.Transparent,
                                animationSpec = tween(220, easing = WateeraMotionSpecs.CalmEasing),
                                label = "morePill"
                            )
                            val moreTint by animateColorAsState(
                                targetValue = if (moreActive) colors.primaryEmerald else colors.textSecondary,
                                animationSpec = tween(200),
                                label = "moreTint"
                            )
                            val moreRotation by animateFloatAsState(
                                targetValue = if (showMorePopover) 90f else 0f,
                                animationSpec = WateeraMotionSpecs.PlayfulSpring,
                                label = "moreRot"
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .wateeraPressBounce(0.92f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { showMorePopover = !showMorePopover }
                                    .padding(vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(morePillColor)
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.MoreHoriz,
                                        contentDescription = stringResource(R.string.nav_more_menu),
                                        tint = moreTint,
                                        modifier = Modifier
                                            .size(21.dp)
                                            .graphicsLayer { rotationZ = moreRotation }
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.nav_more_menu),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (moreActive) FontWeight.Bold else FontWeight.Medium,
                                    color = moreTint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Bottom Bar Order Customizer Dialog ("ترتيب الشريط")
                    if (showCustomizeBarDialog) {
                        var draftOrder by remember(prefs.navBarOrderCsv) {
                            mutableStateOf(
                                (pinnedRoutes + allNavItems.map { it.route }.filter { it !in pinnedRoutes }).distinct()
                            )
                        }
                        AlertDialog(
                            onDismissRequest = { showCustomizeBarDialog = false },
                            title = { Text(stringResource(R.string.nav_customize_bar), fontWeight = FontWeight.Bold) },
                            text = {
                                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(stringResource(R.string.nav_customize_bar_desc), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                    Text(stringResource(R.string.nav_in_bar_label), style = MaterialTheme.typography.labelMedium, color = colors.primaryEmerald, fontWeight = FontWeight.Bold)
                                    draftOrder.forEachIndexed { idx, route ->
                                        if (idx == 4) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(stringResource(R.string.nav_in_more_label), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary, fontWeight = FontWeight.Bold)
                                        }
                                        val item = allNavItems.first { it.route == route }
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (idx < 4) colors.surfaceMintTint else colors.surfaceCard,
                                            border = BorderStroke(1.dp, colors.dividerSubtle)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Icon(item.icon, null, tint = if (idx < 4) colors.primaryEmerald else colors.textSecondary, modifier = Modifier.size(18.dp))
                                                    Text(stringResource(item.labelRes), style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                                }
                                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    IconButton(
                                                        onClick = {
                                                            if (idx > 0) {
                                                                val mutable = draftOrder.toMutableList()
                                                                val tmp = mutable[idx - 1]
                                                                mutable[idx - 1] = mutable[idx]
                                                                mutable[idx] = tmp
                                                                draftOrder = mutable
                                                            }
                                                        },
                                                        enabled = idx > 0,
                                                        modifier = Modifier.size(30.dp)
                                                    ) { Icon(Icons.Rounded.KeyboardArrowUp, null, modifier = Modifier.size(18.dp)) }
                                                    IconButton(
                                                        onClick = {
                                                            if (idx < draftOrder.lastIndex) {
                                                                val mutable = draftOrder.toMutableList()
                                                                val tmp = mutable[idx + 1]
                                                                mutable[idx + 1] = mutable[idx]
                                                                mutable[idx] = tmp
                                                                draftOrder = mutable
                                                            }
                                                        },
                                                        enabled = idx < draftOrder.lastIndex,
                                                        modifier = Modifier.size(30.dp)
                                                    ) { Icon(Icons.Rounded.KeyboardArrowDown, null, modifier = Modifier.size(18.dp)) }
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                Button(onClick = {
                                    shellViewModel.setNavBarOrderCsv(draftOrder.take(4).joinToString(","))
                                    showCustomizeBarDialog = false
                                }) { Text(stringResource(R.string.action_save)) }
                            },
                            dismissButton = {
                                TextButton(onClick = {
                                    shellViewModel.setNavBarOrderCsv("today,calendar,notebook,insights")
                                    showCustomizeBarDialog = false
                                }) { Text(stringResource(R.string.nav_reset_order)) }
                            }
                        )
                    }
                }
            }
        }
    }
}
