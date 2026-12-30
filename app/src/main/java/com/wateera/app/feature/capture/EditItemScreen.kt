package com.wateera.app.feature.capture

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wateera.app.R
import com.wateera.app.core.database.TaskEntity
import com.wateera.app.core.designsystem.*

@Composable
fun EditItemScreen(
    task: TaskEntity?,
    onBack: () -> Unit,
    onSave: (TaskEntity, String, String, String, String, String) -> Unit
) {
    val colors = WateeraTheme.colors
    if (task == null) return

    var title by remember(task.id) { mutableStateOf(task.title) }
    var priority by remember(task.id) { mutableStateOf(task.priority) }
    var recurrence by remember(task.id) { mutableStateOf(task.recurrenceRule) }
    var location by remember(task.id) { mutableStateOf(task.locationLabel) }
    var notes by remember(task.id) { mutableStateOf(task.notes) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        WateeraDetailTopBar(stringResource(R.string.edit_item), onBack, {}, {})
        Text(stringResource(R.string.edit_item), style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)

        CaptureFieldBlock(stringResource(R.string.field_item_title), stringResource(R.string.field_title_helper), title) { title = it }
        CaptureChipSelector(stringResource(R.string.field_priority), stringResource(R.string.field_priority_helper), listOf("URGENT", "HIGH", "MEDIUM", "LOW"), priority) { priority = it }
        CaptureChipSelector(stringResource(R.string.field_recurrence), stringResource(R.string.field_recurrence_helper), listOf("NONE", "DAILY", "WEEKDAYS", "WEEKLY", "MONTHLY"), recurrence) { recurrence = it }
        CaptureFieldBlock(stringResource(R.string.field_location), stringResource(R.string.field_location_helper), location) { location = it }
        CaptureFieldBlock(stringResource(R.string.field_notes), stringResource(R.string.field_notes_helper), notes, minLines = 4) { notes = it }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            WateeraPillButton(stringResource(R.string.action_cancel), onBack, filled = false, modifier = Modifier.weight(1f))
            WateeraPillButton(
                text = stringResource(R.string.action_save_changes),
                onClick = { onSave(task, title, priority, recurrence, location, notes); onBack() },
                filled = true,
                modifier = Modifier.weight(1.4f)
            )
        }
    }
}
