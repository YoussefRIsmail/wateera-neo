package com.wateera.app.ui.screens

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
import com.wateera.app.core.designsystem.WateeraDetailTopBar
import com.wateera.app.core.designsystem.WateeraPillButton
import com.wateera.app.core.designsystem.WateeraTheme

@Composable
fun EditItemScreen(
    task: TaskEntity?,
    onBack: () -> Unit,
    onSave: (TaskEntity, String, String, String, String) -> Unit
) {
    val colors = WateeraTheme.colors
    if (task == null) return

    var title by remember(task.id) { mutableStateOf(task.title) }
    var priority by remember(task.id) { mutableStateOf(task.priority) }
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
        WateeraDetailTopBar(
            title = stringResource(R.string.edit_item),
            onBack = onBack,
            onSearchClick = {},
            onNotificationClick = {}
        )

        Text(
            text = stringResource(R.string.edit_item),
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary
        )

        CaptureFieldBlock(
            label = stringResource(R.string.field_item_title),
            helper = stringResource(R.string.field_title_helper),
            value = title,
            onValueChange = { title = it }
        )

        CaptureChipSelector(
            label = stringResource(R.string.field_priority),
            helper = stringResource(R.string.field_priority_helper),
            options = listOf("URGENT", "HIGH", "MEDIUM", "LOW"),
            selected = priority,
            onSelect = { priority = it }
        )

        CaptureFieldBlock(
            label = stringResource(R.string.field_location),
            helper = stringResource(R.string.field_location_helper),
            value = location,
            onValueChange = { location = it }
        )

        CaptureFieldBlock(
            label = stringResource(R.string.field_notes),
            helper = stringResource(R.string.field_notes_helper),
            value = notes,
            onValueChange = { notes = it },
            minLines = 4
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WateeraPillButton(
                text = stringResource(R.string.action_cancel),
                onClick = onBack,
                filled = false,
                modifier = Modifier.weight(1f)
            )
            WateeraPillButton(
                text = stringResource(R.string.action_save_changes),
                onClick = {
                    onSave(task, title, priority, location, notes)
                    onBack()
                },
                filled = true,
                modifier = Modifier.weight(1.4f)
            )
        }
    }
}
