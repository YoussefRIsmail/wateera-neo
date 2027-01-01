package com.wateera.app.feature.search

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.wateera.app.R
import com.wateera.app.core.designsystem.*
import com.wateera.app.core.notifications.AdminBroadcastManager
import com.wateera.app.data.local.*
import com.wateera.app.domain.repository.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@Immutable
data class SearchHit(val id: String, val type: String, val title: String, val subtitle: String, val taskId: String? = null)

@HiltViewModel
class GlobalSearchViewModel @Inject constructor(
    private val taskRepo: TaskRepository,
    private val habitRepo: HabitRepository,
    private val calendarRepo: CalendarRepository,
    private val planningRepo: PlanningRepository,
    private val knowledgeRepo: KnowledgeRepository,
    private val financeRepo: FinanceRepository
) : ViewModel() {
    private val _query = MutableStateFlow("")
    private val _typeFilter = MutableStateFlow("ALL")
    val query: StateFlow<String> = _query.asStateFlow()
    val typeFilter: StateFlow<String> = _typeFilter.asStateFlow()

    private val coreA = combine(taskRepo.observeActive(), habitRepo.observeHabits(), calendarRepo.observeEvents()) { t, h, e -> Triple(t, h, e) }
    private val coreB = combine(planningRepo.observeProjects(), planningRepo.observeGoals(), planningRepo.observeRoutines(), knowledgeRepo.observeNotes(), knowledgeRepo.observeResources()) { p, g, rt, n, r ->
        Quint(p, g, rt, n, r)
    }

    val results: StateFlow<List<SearchHit>> = combine(coreA, coreB, financeRepo.observeTransactions(), _query, _typeFilter) { a, b, fin, q, type ->
        val needle = q.trim().lowercase()
        val all = buildList {
            a.first.forEach { add(SearchHit(it.id, "TASK", it.title, "${it.lifeArea} · ${it.priority}", taskId = it.id)) }
            a.second.forEach { add(SearchHit(it.id, "HABIT", it.title, it.category)) }
            a.third.forEach { add(SearchHit(it.id, "EVENT", it.title, "${it.timeDisplay} · ${it.location}")) }
            b.p.forEach { add(SearchHit(it.id, "PROJECT", it.name, "${it.lifeArea} · ${it.manualProgressPercent}%")) }
            b.g.forEach { add(SearchHit(it.id, "GOAL", it.title, "${it.currentValue}/${it.targetValue} ${it.unitLabel}")) }
            b.rt.forEach { add(SearchHit(it.id, "ROUTINE", it.title, it.scheduleHint)) }
            b.n.forEach { add(SearchHit(it.id, "NOTE", it.title, it.lifeArea)) }
            b.r.forEach { add(SearchHit(it.id, "RESOURCE", it.title, "${it.type} · ${it.status}")) }
            fin.forEach { add(SearchHit(it.id, "FINANCE", it.title, it.category)) }
        }
        all.filter { hit ->
            val typeOk = type == "ALL" || hit.type == type
            val qOk = needle.isBlank() || hit.title.lowercase().contains(needle) || hit.subtitle.lowercase().contains(needle)
            typeOk && qOk
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val alerts: StateFlow<List<TaskEntity>> = taskRepo.observeActive().map { list ->
        val today = LocalDate.now().toEpochDay()
        list.filter { !it.isCompleted && (it.dueEpochDay == null || it.dueEpochDay <= today) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun updateQuery(q: String) { _query.value = q }
    fun selectType(t: String) { _typeFilter.value = t }
    fun completeTask(task: TaskEntity) = viewModelScope.launch { taskRepo.toggleCompleteWithRecurrence(task) }
    fun snoozeToTomorrow(taskId: String) = viewModelScope.launch { taskRepo.rescheduleToTomorrow(taskId) }

    private data class Quint(
        val p: List<ProjectEntity>,
        val g: List<GoalEntity>,
        val rt: List<RoutineEntity>,
        val n: List<NoteEntity>,
        val r: List<ResourceEntity>
    )
}

@Composable
fun GlobalSearchScreen(
    isArabic: Boolean = false,
    onBack: () -> Unit,
    onTaskClick: (String) -> Unit,
    onOpenFocus: (Int) -> Unit,
    onOpenPlan: () -> Unit,
    onOpenNotebook: (Int, String) -> Unit,
    onOpenPrayer: () -> Unit = {},
    onOpenLifeHub: (Int) -> Unit = {},
    onOpenHabits: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    viewModel: GlobalSearchViewModel = hiltViewModel()
) {
    val q by viewModel.query.collectAsStateWithLifecycle()
    val type by viewModel.typeFilter.collectAsStateWithLifecycle()
    val hits by viewModel.results.collectAsStateWithLifecycle()
    val colors = WateeraTheme.colors
    val types = listOf("ALL", "TASK", "EVENT", "HABIT", "PROJECT", "GOAL", "ROUTINE", "NOTE", "RESOURCE", "FINANCE")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { WateeraDetailTopBar(stringResource(R.string.search_title), onBack, showActions = false) }
        item {
            OutlinedTextField(
                value = q,
                onValueChange = viewModel::updateQuery,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = CircleShape,
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = colors.primaryEmerald) },
                placeholder = { Text(stringResource(R.string.search_placeholder)) },
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = colors.surfaceCard, unfocusedContainerColor = colors.surfaceCard)
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = false,
                        onClick = onOpenPrayer,
                        label = { Text(stringResource(R.string.set_sub_prayer)) }
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = { onOpenLifeHub(0) },
                        label = { Text(stringResource(R.string.life_hub)) }
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = onOpenSettings,
                        label = { Text(stringResource(R.string.nav_settings)) }
                    )
                }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(types) { t ->
                    FilterChip(
                        selected = type == t,
                        onClick = { viewModel.selectType(t) },
                        label = { Text(WateeraLabelFormatter.formatSearchType(t, isArabic)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.primaryEmerald, selectedLabelColor = colors.onPrimaryEmerald)
                    )
                }
            }
        }
        items(hits, key = { "${it.type}_${it.id}" }) { hit ->
            WateeraOutlinedCard(cornerRadius = 16.dp, shadowOffset = 2.dp, onClick = {
                when (hit.type) {
                    "TASK" -> onTaskClick(hit.taskId ?: hit.id)
                    "EVENT" -> onOpenPlan()
                    "HABIT" -> onOpenHabits()
                    "PROJECT" -> onOpenLifeHub(0)
                    "GOAL" -> onOpenLifeHub(1)
                    "FINANCE" -> onOpenLifeHub(2)
                    "ROUTINE" -> onOpenFocus(1)
                    "NOTE" -> onOpenNotebook(0, hit.id)
                    "RESOURCE" -> onOpenNotebook(1, "")
                    else -> onOpenFocus(0)
                }
            }) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(hit.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text(hit.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    WateeraPillBadge(WateeraLabelFormatter.formatSearchType(hit.type, isArabic), colors.secondaryLilac, colors.onSecondaryLilac)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    onBack: () -> Unit,
    onTaskClick: (String) -> Unit,
    viewModel: GlobalSearchViewModel = hiltViewModel()
) {
    val alerts by viewModel.alerts.collectAsStateWithLifecycle()
    val colors = WateeraTheme.colors
    val context = LocalContext.current
    val today = rememberCurrentLocalDate().toEpochDay()
    val adminMessages = remember { AdminBroadcastManager.getInboxMessages(context) }
    val histPrefs = remember { context.getSharedPreferences("wateera_alert_history", android.content.Context.MODE_PRIVATE) }
    var dismissedIds by remember {
        mutableStateOf(histPrefs.getStringSet("dismissed_ids", emptySet())?.toSet() ?: emptySet())
    }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Active, 1 = History

    fun updateDismissed(next: Set<String>) {
        dismissedIds = next
        histPrefs.edit().putStringSet("dismissed_ids", next).apply()
    }

    val activeAlerts = remember(alerts, dismissedIds) { alerts.filter { it.id !in dismissedIds } }
    val historyAlerts = remember(alerts, dismissedIds) { alerts.filter { it.id in dismissedIds } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { WateeraDetailTopBar(stringResource(R.string.notifications_title), onBack, showActions = false) }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = { Text("${stringResource(R.string.alerts_tab_active)} (${activeAlerts.size})") }
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = { Text("${stringResource(R.string.alerts_tab_history)} (${historyAlerts.size})") }
                    )
                }
                if (selectedTab == 1 && historyAlerts.isNotEmpty()) {
                    TextButton(onClick = { updateDismissed(emptySet()) }) {
                        Text(stringResource(R.string.alerts_clear_history), color = colors.dangerMuted, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        if (selectedTab == 0) {
            if (adminMessages.isNotEmpty()) {
                item { WateeraSectionHeader(stringResource(R.string.official_admin_messages), adminMessages.size) }
                items(adminMessages, key = { "msg_${it.id}" }) { msg ->
                    val hasUrl = msg.actionUrl.startsWith("https://")
                    WateeraOutlinedCard(
                        containerColor = colors.surfaceMintTint,
                        cornerRadius = 16.dp,
                        shadowOffset = 2.dp,
                        onClick = if (hasUrl) ({ runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(msg.actionUrl))) } }) else null
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(msg.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                WateeraPillBadge(stringResource(R.string.admin_sender_badge), colors.primaryEmerald, colors.onPrimaryEmerald)
                            }
                            Text(msg.body, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            if (hasUrl) {
                                Text(msg.actionUrl, style = MaterialTheme.typography.labelSmall, color = colors.primaryEmerald)
                            }
                        }
                    }
                }
            }
            if (activeAlerts.isEmpty() && adminMessages.isEmpty()) {
                item {
                    WateeraOutlinedCard(cornerRadius = 18.dp) {
                        Text(stringResource(R.string.notifications_empty), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary, modifier = Modifier.padding(16.dp))
                    }
                }
            } else {
                items(activeAlerts, key = { it.id }) { task ->
                    val isOverdue = task.dueEpochDay != null && task.dueEpochDay < today
                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = { value ->
                            if (value == SwipeToDismissBoxValue.StartToEnd || value == SwipeToDismissBoxValue.EndToStart) {
                                updateDismissed(dismissedIds + task.id)
                                true
                            } else false
                        }
                    )
                    SwipeToDismissBox(
                        state = dismissState,
                        backgroundContent = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(colors.secondaryLilac.copy(alpha = 0.35f), androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                                    .padding(horizontal = 18.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Icon(Icons.Rounded.DoneAll, contentDescription = null, tint = colors.primaryEmerald)
                            }
                        }
                    ) {
                        WateeraOutlinedCard(cornerRadius = 16.dp, shadowOffset = 2.dp, onClick = { onTaskClick(task.id) }) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(task.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                    WateeraPillBadge(
                                        text = if (isOverdue) stringResource(R.string.task_view_overdue) else stringResource(R.string.task_view_today),
                                        containerColor = if (isOverdue) colors.dangerMuted else colors.surfaceMintTint,
                                        contentColor = if (isOverdue) colors.onPrimaryEmerald else colors.primaryEmerald
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    WateeraPillButton(stringResource(R.string.action_mark_done), { viewModel.completeTask(task) }, filled = true)
                                    WateeraPillButton(stringResource(R.string.action_snooze_tomorrow), { viewModel.snoozeToTomorrow(task.id) }, filled = false)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (historyAlerts.isEmpty()) {
                item {
                    WateeraOutlinedCard(cornerRadius = 18.dp) {
                        Text(stringResource(R.string.alerts_dismissed_empty), style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary, modifier = Modifier.padding(16.dp))
                    }
                }
            } else {
                items(historyAlerts, key = { "hist_${it.id}" }) { task ->
                    WateeraOutlinedCard(cornerRadius = 16.dp, containerColor = colors.surfaceCard, onClick = { onTaskClick(task.id) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(task.title, style = MaterialTheme.typography.titleSmall, color = colors.textSecondary, modifier = Modifier.weight(1f))
                            TextButton(onClick = { updateDismissed(dismissedIds - task.id) }) {
                                Text(stringResource(R.string.alerts_restore), color = colors.primaryEmerald, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}
