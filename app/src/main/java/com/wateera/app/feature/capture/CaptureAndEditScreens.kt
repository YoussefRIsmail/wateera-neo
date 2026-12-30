package com.wateera.app.feature.capture

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wateera.app.R
import com.wateera.app.core.designsystem.*
import com.wateera.app.data.local.ItemModuleType
import com.wateera.app.data.local.PriorityLevel
import com.wateera.app.feature.detail.ItemDetailViewModel

@Composable
fun QuickCaptureScreen(
    prefillText: String = "",
    onBack: () -> Unit,
    viewModel: ItemDetailViewModel = hiltViewModel()
) {
    val colors = WateeraTheme.colors
    val isUrl = prefillText.startsWith("http://") || prefillText.startsWith("https://")
    var title by remember(prefillText) { mutableStateOf(if (isUrl) "Saved Link" else prefillText.take(60)) }
    var moduleType by remember(prefillText) { mutableStateOf(if (isUrl) ItemModuleType.RESOURCE.name else ItemModuleType.TASK.name) }
    var lifeArea by remember { mutableStateOf("Work") }
    var priority by remember { mutableStateOf(PriorityLevel.HIGH.name) }
    var recurrence by remember { mutableStateOf("NONE") }
    var notes by remember(prefillText) { mutableStateOf(prefillText) }

    Column(
        modifier = Modifier.fillMaxSize().background(colors.canvasBg).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        WateeraDetailTopBar(stringResource(R.string.quick_capture), onBack, {}, {})
        Text(stringResource(R.string.new_quick_capture_item), style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)

        FieldBlock(stringResource(R.string.field_item_title), stringResource(R.string.field_title_helper), title) { title = it }
        ChipRow(stringResource(R.string.field_module_type), stringResource(R.string.field_module_helper), ItemModuleType.entries.map { it.name }, moduleType) { moduleType = it }
        ChipRow(stringResource(R.string.field_life_area), stringResource(R.string.field_life_area_helper), listOf("Work", "Personal", "Health", "Learning", "Finance"), lifeArea) { lifeArea = it }
        ChipRow(stringResource(R.string.field_priority), stringResource(R.string.field_priority_helper), listOf("URGENT", "HIGH", "MEDIUM", "LOW"), priority) { priority = it }
        if (moduleType == ItemModuleType.TASK.name) {
            ChipRow(stringResource(R.string.field_recurrence), stringResource(R.string.field_recurrence_helper), listOf("NONE", "DAILY", "WEEKDAYS", "WEEKLY", "MONTHLY"), recurrence) { recurrence = it }
        }
        FieldBlock(stringResource(R.string.field_notes), stringResource(R.string.field_notes_helper), notes, minLines = 4) { notes = it }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            WateeraPillButton(stringResource(R.string.action_discard), onBack, filled = false, modifier = Modifier.weight(1f))
            WateeraPillButton(stringResource(R.string.action_save_capture), {
                if (title.isNotBlank()) { viewModel.saveCapture(title, moduleType, lifeArea, priority, recurrence, notes); onBack() }
            }, filled = true, modifier = Modifier.weight(1.4f))
        }
    }
}

@Composable
fun EditItemScreen(taskId: String, onBack: () -> Unit, viewModel: ItemDetailViewModel = hiltViewModel()) {
    val task by viewModel.observeTask(taskId).collectAsStateWithLifecycle(null)
    val current = task ?: return
    val colors = WateeraTheme.colors
    var title by remember(current.id) { mutableStateOf(current.title) }
    var lifeArea by remember(current.id) { mutableStateOf(current.lifeArea) }
    var priority by remember(current.id) { mutableStateOf(current.priority) }
    var recurrence by remember(current.id) { mutableStateOf(current.recurrenceRule) }
    var location by remember(current.id) { mutableStateOf(current.locationLabel) }
    var notes by remember(current.id) { mutableStateOf(current.notes) }

    Column(
        modifier = Modifier.fillMaxSize().background(colors.canvasBg).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        WateeraDetailTopBar(stringResource(R.string.edit_item), onBack, {}, {})
        Text(stringResource(R.string.edit_item), style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
        FieldBlock(stringResource(R.string.field_item_title), stringResource(R.string.field_title_helper), title) { title = it }
        ChipRow(stringResource(R.string.field_life_area), stringResource(R.string.field_life_area_helper), listOf("Work", "Personal", "Health", "Learning", "Finance"), lifeArea) { lifeArea = it }
        ChipRow(stringResource(R.string.field_priority), stringResource(R.string.field_priority_helper), listOf("URGENT", "HIGH", "MEDIUM", "LOW"), priority) { priority = it }
        ChipRow(stringResource(R.string.field_recurrence), stringResource(R.string.field_recurrence_helper), listOf("NONE", "DAILY", "WEEKDAYS", "WEEKLY", "MONTHLY"), recurrence) { recurrence = it }
        FieldBlock(stringResource(R.string.field_location), stringResource(R.string.field_location_helper), location) { location = it }
        FieldBlock(stringResource(R.string.field_notes), stringResource(R.string.field_notes_helper), notes, minLines = 4) { notes = it }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            WateeraPillButton(stringResource(R.string.action_cancel), onBack, filled = false, modifier = Modifier.weight(1f))
            WateeraPillButton(stringResource(R.string.action_save_changes), {
                viewModel.updateTask(current, title, priority, recurrence, lifeArea, location, notes); onBack()
            }, filled = true, modifier = Modifier.weight(1.4f))
        }
    }
}

@Composable
private fun FieldBlock(label: String, helper: String, value: String, minLines: Int = 1, onChange: (String) -> Unit) {
    val colors = WateeraTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
        OutlinedTextField(
            value = value, onValueChange = onChange, modifier = Modifier.fillMaxWidth(), minLines = minLines, shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = colors.surfaceCard, unfocusedContainerColor = colors.surfaceCard, focusedBorderColor = colors.inkOutline, unfocusedBorderColor = colors.inkOutline)
        )
        Text(helper, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
    }
}

@Composable
private fun ChipRow(label: String, helper: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    val colors = WateeraTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(options) { opt ->
                FilterChip(
                    selected = opt == selected,
                    onClick = { onSelect(opt) },
                    label = { Text(opt, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = colors.primaryEmerald, selectedLabelColor = colors.onPrimaryEmerald)
                )
            }
        }
        Text(helper, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
    }
}
