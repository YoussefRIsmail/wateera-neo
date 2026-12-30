package com.wateera.app.feature.trash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wateera.app.R
import com.wateera.app.core.database.TaskEntity
import com.wateera.app.core.designsystem.*

@Composable
fun TrashScreen(
    deletedTasks: List<TaskEntity>,
    onBack: () -> Unit,
    onRestore: (String) -> Unit,
    onPurge: (String) -> Unit
) {
    val colors = WateeraTheme.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.canvasBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { WateeraDetailTopBar(stringResource(R.string.trash_title), onBack, {}, {}) }
        if (deletedTasks.isEmpty()) {
            item {
                WateeraOutlinedCard {
                    Text(stringResource(R.string.trash_empty), modifier = Modifier.padding(16.dp), color = colors.textSecondary)
                }
            }
        } else {
            items(deletedTasks, key = { it.id }) { task ->
                WateeraOutlinedCard(cornerRadius = 16.dp) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(task.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WateeraPillButton(stringResource(R.string.action_restore), { onRestore(task.id) }, filled = true, modifier = Modifier.weight(1f))
                            WateeraPillButton(stringResource(R.string.action_purge), { onPurge(task.id) }, filled = false, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
