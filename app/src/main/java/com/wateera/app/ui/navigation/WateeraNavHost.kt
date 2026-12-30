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
import com.wateera.app.feature.WateeraViewModel
import com.wateera.app.feature.calendar.CalendarScreen
import com.wateera.app.feature.capture.EditItemScreen
import com.wateera.app.feature.capture.QuickCaptureScreen
import com.wateera.app.feature.detail.ItemDetailScreen
import com.wateera.app.feature.hub.LifeHubScreen
import com.wateera.app.feature.insights.InsightsScreen
import com.wateera.app.feature.settings.SettingsScreen
import com.wateera.app.feature.today.TodayScreen
import com.wateera.app.feature.trash.TrashScreen

private data class BottomTab(val route: String, val labelRes: Int, val icon: ImageVector)

@Composable
fun WateeraRootScaffold(viewModel: WateeraViewModel, sharedIncomingText: String = "", onSharedConsumed: () -> Unit = {}) {
    val navController = rememberNavController()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "today"
    val snackbarHostState = remember { SnackbarHostState() }
    val trashMsg = stringResource(R.string.item_moved_to_trash)
    val undoLabel = stringResource(R.string.action_undo)

    LaunchedEffect(sharedIncomingText) {
        if (sharedIncomingText.isNotBlank()) {
            navController.navigate("quick_capture")
        }
    }

    LaunchedEffect(state.lastDeletedTaskId) {
        if (state.lastDeletedTaskId != null) {
            val res = snackbarHostState.showSnackbar(trashMsg, actionLabel = undoLabel, duration = SnackbarDuration.Short)
            if (res == SnackbarResult.ActionPerformed) viewModel.undoLastDelete() else viewModel.clearLastDeleteBanner()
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
                    state = state,
                    onSearchChange = viewModel::updateSearch,
                    onToggleTask = viewModel::toggleTask,
                    onTaskClick = { navController.navigate("detail/$it") },
                    onToggleHabit = viewModel::toggleHabitToday,
                    onOpenQuickCapture = { navController.navigate("quick_capture") },
                    onOpenInsights = { navController.navigate("insights") },
                    onOpenLifeHub = { navController.navigate("life_hub") }
                )
            }
            composable("calendar") {
                CalendarScreen(state, viewModel::selectCalendarDayOffset) { navController.navigate("quick_capture") }
            }
            composable("insights") {
                InsightsScreen(state, viewModel::selectTimeRange)
            }
            composable("settings") {
                val updateState by viewModel.updateState.collectAsStateWithLifecycle()
                SettingsScreen(
                    state = state,
                    updateState = updateState,
                    onUpdateUserName = viewModel::setUserName,
                    onToggleLanguage = viewModel::toggleLanguage,
                    onCycleTheme = viewModel::cycleTheme,
                    onCycleAccent = viewModel::cycleAccent,
                    onToggleHijri = viewModel::setDualHijri,
                    onToggleBiometric = viewModel::setBiometricLock,
                    onToggleFinance = viewModel::setFinanceEnabled,
                    onToggleAutoUpdate = viewModel::setAutoCheckUpdates,
                    onCheckForUpdates = { viewModel.checkForUpdates(manual = true) },
                    onOpenTrash = { navController.navigate("trash") },
                    onExportJsonBackup = viewModel::exportBackupJson
                )
            }
            composable("life_hub") {
                LifeHubScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onOpenQuickCapture = { navController.navigate("quick_capture") },
                    onAdvanceProject = viewModel::advanceProject,
                    onIncrementGoal = viewModel::incrementGoal,
                    onToggleRoutineStep = viewModel::toggleRoutineStep,
                    onResetRoutine = viewModel::resetRoutine,
                    onCycleResourceStatus = viewModel::cycleResourceStatus,
                    onUpdateNote = viewModel::updateNote,
                    onExportFinanceCsv = viewModel::exportFinanceCsv,
                    onAddFinanceEntry = viewModel::addFinanceEntry
                )
            }
            composable("trash") {
                TrashScreen(state.deletedTasks, { navController.popBackStack() }, viewModel::restoreTask, viewModel::purgeTask)
            }
            composable("quick_capture") {
                QuickCaptureScreen(
                    prefillText = sharedIncomingText,
                    onBack = { onSharedConsumed(); navController.popBackStack() },
                    onSave = { t, m, p, r, n ->
                        onSharedConsumed()
                        viewModel.saveQuickCapture(t, m, p, r, n)
                    }
                )
            }
            composable("detail/{taskId}", arguments = listOf(navArgument("taskId") { type = NavType.StringType })) { entry ->
                val taskId = entry.arguments?.getString("taskId").orEmpty()
                val task by viewModel.observeTask(taskId).collectAsStateWithLifecycle(null)
                val subtasks by viewModel.observeSubtasks(taskId).collectAsStateWithLifecycle(emptyList())
                ItemDetailScreen(
                    task = task,
                    subtasks = subtasks,
                    isArabic = state.prefs.languageCode == "ar",
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate("edit/$it") },
                    onToggleFavorite = viewModel::toggleTaskFavorite,
                    onToggleSubtask = viewModel::toggleSubtask,
                    onAddSubtask = { t, s -> viewModel.addSubtask(taskId, t, s, subtasks.size % 3) },
                    onDeleteTask = viewModel::softDeleteTask
                )
            }
            composable("edit/{taskId}", arguments = listOf(navArgument("taskId") { type = NavType.StringType })) { entry ->
                val taskId = entry.arguments?.getString("taskId").orEmpty()
                val task by viewModel.observeTask(taskId).collectAsStateWithLifecycle(null)
                EditItemScreen(task, { navController.popBackStack() }, viewModel::updateExistingTask)
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 86.dp)
        )

        val colors = WateeraTheme.colors
        Box(modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Box(modifier = Modifier.matchParentSize().offset(y = 3.dp).clip(CircleShape).background(colors.inkOutline))
            Surface(shape = CircleShape, color = colors.surfaceCard, border = BorderStroke(1.5.dp, colors.inkOutline)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    if (!selected) {
                                        navController.navigate(tab.route) {
                                            popUpTo("today") { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (selected) colors.primaryEmerald else colors.surfaceCard)
                                    .padding(horizontal = 14.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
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
