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
import com.wateera.app.ui.screens.*
import com.wateera.app.ui.viewmodel.WateeraViewModel

private data class BottomTab(val route: String, val labelRes: Int, val icon: ImageVector)

@Composable
fun WateeraRootScaffold(viewModel: WateeraViewModel) {
    val navController = rememberNavController()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "today"
    val snackbarHostState = remember { SnackbarHostState() }
    val trashMsg = stringResource(R.string.item_moved_to_trash)
    val undoLabel = stringResource(R.string.action_undo)

    LaunchedEffect(state.lastDeletedTaskId) {
        if (state.lastDeletedTaskId != null) {
            val res = snackbarHostState.showSnackbar(
                message = trashMsg,
                actionLabel = undoLabel,
                duration = SnackbarDuration.Short
            )
            if (res == SnackbarResult.ActionPerformed) {
                viewModel.undoLastDelete()
            } else {
                viewModel.clearLastDeleteBanner()
            }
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WateeraTheme.colors.canvasBg)
            .statusBarsPadding()
    ) {
        NavHost(
            navController = navController,
            startDestination = "today",
            modifier = Modifier.fillMaxSize()
        ) {
            composable("today") {
                TodayScreen(
                    state = state,
                    onSearchChange = viewModel::updateSearch,
                    onToggleTask = viewModel::toggleTask,
                    onTaskClick = { id -> navController.navigate("detail/$id") },
                    onToggleHabit = viewModel::toggleHabit,
                    onOpenQuickCapture = { navController.navigate("quick_capture") },
                    onOpenInsights = { navController.navigate("insights") },
                    onOpenLifeHub = { navController.navigate("life_hub") }
                )
            }
            composable("calendar") {
                CalendarScreen(
                    state = state,
                    onSelectDayOffset = viewModel::selectCalendarDayOffset,
                    onOpenQuickCapture = { navController.navigate("quick_capture") }
                )
            }
            composable("insights") {
                InsightsScreen(
                    state = state,
                    onSelectTimeRange = viewModel::selectTimeRange
                )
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
                    onExportJsonBackup = viewModel::exportBackupJson
                )
            }
            composable("life_hub") {
                LifeHubScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onOpenQuickCapture = { navController.navigate("quick_capture") },
                    onAdvanceProject = viewModel::advanceProject,
                    onAddFinanceEntry = viewModel::addFinanceEntry
                )
            }
            composable("quick_capture") {
                QuickCaptureScreen(
                    onBack = { navController.popBackStack() },
                    onSave = { title, module, priority, notes ->
                        viewModel.saveQuickCapture(title, module, priority, notes)
                    }
                )
            }
            composable(
                route = "detail/{taskId}",
                arguments = listOf(navArgument("taskId") { type = NavType.StringType })
            ) { entry ->
                val taskId = entry.arguments?.getString("taskId").orEmpty()
                val task by viewModel.observeTask(taskId).collectAsStateWithLifecycle(initialValue = null)
                val subtasks by viewModel.observeSubtasks(taskId).collectAsStateWithLifecycle(initialValue = emptyList())
                ItemDetailScreen(
                    task = task,
                    subtasks = subtasks,
                    isArabic = state.prefs.languageCode == "ar",
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> navController.navigate("edit/$id") },
                    onToggleFavorite = viewModel::toggleTaskFavorite,
                    onToggleSubtask = viewModel::toggleSubtask,
                    onAddSubtask = { t, s -> viewModel.addSubtask(taskId, t, s, subtasks.size % 3) },
                    onDeleteTask = viewModel::softDeleteTask
                )
            }
            composable(
                route = "edit/{taskId}",
                arguments = listOf(navArgument("taskId") { type = NavType.StringType })
            ) { entry ->
                val taskId = entry.arguments?.getString("taskId").orEmpty()
                val task by viewModel.observeTask(taskId).collectAsStateWithLifecycle(initialValue = null)
                EditItemScreen(
                    task = task,
                    onBack = { navController.popBackStack() },
                    onSave = viewModel::updateExistingTask
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 86.dp)
        )

        // Floating Outlined Pill Bottom Navigation Bar
        val colors = WateeraTheme.colors
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(y = 3.dp)
                    .clip(CircleShape)
                    .background(colors.inkOutline)
            )
            Surface(
                shape = CircleShape,
                color = colors.surfaceCard,
                border = BorderStroke(1.5.dp, colors.inkOutline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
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
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = stringResource(tab.labelRes),
                                    tint = if (selected) colors.onPrimaryEmerald else colors.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = stringResource(tab.labelRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selected) colors.primaryEmerald else colors.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
