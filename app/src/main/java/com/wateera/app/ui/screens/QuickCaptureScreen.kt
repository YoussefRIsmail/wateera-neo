package com.wateera.app.ui.screens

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
import com.wateera.app.R
import com.wateera.app.core.database.ItemModuleType
import com.wateera.app.core.database.PriorityLevel
import com.wateera.app.core.designsystem.*

@Composable
fun QuickCaptureScreen(
    onBack: () -> Unit,
    onSave: (title: String, moduleType: String, priority: String, notes: String) -> Unit
) {
    val colors = WateeraTheme.colors
    var title by remember { mutableStateOf("") }
    var moduleType by remember { mutableStateOf(ItemModuleType.TASK.name) }
    var priority by remember { mutableStateOf(PriorityLevel.HIGH.name) }
    var notes by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        WateeraDetailTopBar(
            title = stringResource(R.string.quick_capture),
            onBack = onBack,
            onSearchClick = {},
            onNotificationClick = {}
        )

        Text(
            text = stringResource(R.string.new_quick_capture_item),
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
            label = stringResource(R.string.field_module_type),
            helper = stringResource(R.string.field_module_helper),
            options = listOf("TASK", "HABIT", "EVENT", "NOTE", "PROJECT"),
            selected = moduleType,
            onSelect = { moduleType = it }
        )

        CaptureChipSelector(
            label = stringResource(R.string.field_priority),
            helper = stringResource(R.string.field_priority_helper),
            options = listOf("URGENT", "HIGH", "MEDIUM", "LOW"),
            selected = priority,
            onSelect = { priority = it }
        )

        CaptureFieldBlock(
            label = stringResource(R.string.field_notes),
            helper = stringResource(R.string.field_notes_helper),
            value = notes,
            onValueChange = { notes = it },
            minLines = 4
        )

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WateeraPillButton(
                text = stringResource(R.string.action_discard),
                onClick = onBack,
                filled = false,
                modifier = Modifier.weight(1f)
            )
            WateeraPillButton(
                text = stringResource(R.string.action_save_capture),
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(title, moduleType, priority, notes)
                        onBack()
                    }
                },
                filled = true,
                modifier = Modifier.weight(1.4f)
            )
        }
    }
}

@Composable
internal fun CaptureFieldBlock(
    label: String,
    helper: String,
    value: String,
    onValueChange: (String) -> Unit,
    minLines: Int = 1
) {
    val colors = WateeraTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = label, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            minLines = minLines,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surfaceCard,
                unfocusedContainerColor = colors.surfaceCard,
                focusedBorderColor = colors.inkOutline,
                unfocusedBorderColor = colors.inkOutline
            )
        )
        Text(text = helper, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
    }
}

@Composable
internal fun CaptureChipSelector(
    label: String,
    helper: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    val colors = WateeraTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = label, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(options) { opt ->
                val active = opt == selected
                FilterChip(
                    selected = active,
                    onClick = { onSelect(opt) },
                    label = { Text(opt, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.primaryEmerald,
                        selectedLabelColor = colors.onPrimaryEmerald
                    )
                )
            }
        }
        Text(text = helper, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
    }
}
