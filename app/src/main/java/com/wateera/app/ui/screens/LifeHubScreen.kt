package com.wateera.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wateera.app.R
import com.wateera.app.core.database.ProjectEntity
import com.wateera.app.core.designsystem.*
import com.wateera.app.core.util.DomainCalculators
import com.wateera.app.ui.viewmodel.WateeraUiState

@Composable
fun LifeHubScreen(
    state: WateeraUiState,
    onBack: () -> Unit,
    onOpenQuickCapture: () -> Unit,
    onAdvanceProject: (ProjectEntity) -> Unit,
    onAddFinanceEntry: (title: String, minorUnits: Long, isIncome: Boolean, category: String) -> Unit
) {
    val colors = WateeraTheme.colors
    var selectedTab by remember { mutableIntStateOf(0) }
    var showFinanceDialog by remember { mutableStateOf(false) }
    var txTitle by remember { mutableStateOf("") }
    var txMajor by remember { mutableStateOf("") }
    var txIncome by remember { mutableStateOf(false) }

    val tabs = listOf(
        stringResource(R.string.hub_notebook),
        stringResource(R.string.hub_projects),
        stringResource(R.string.hub_finance)
    )

    if (showFinanceDialog) {
        AlertDialog(
            onDismissRequest = { showFinanceDialog = false },
            title = { Text(stringResource(R.string.finance_add_expense)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = txTitle,
                        onValueChange = { txTitle = it },
                        label = { Text(stringResource(R.string.field_item_title)) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = txMajor,
                        onValueChange = { txMajor = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Amount (EGP)") },
                        singleLine = true
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = txIncome, onCheckedChange = { txIncome = it })
                        Text("Income (+)")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val minor = ((txMajor.toDoubleOrNull() ?: 0.0) * 100.0).toLong()
                    if (txTitle.isNotBlank() && minor > 0L) {
                        onAddFinanceEntry(txTitle, minor, txIncome, "Personal")
                        txTitle = ""
                        txMajor = ""
                        showFinanceDialog = false
                    }
                }) { Text(stringResource(R.string.action_save_capture)) }
            },
            dismissButton = {
                TextButton(onClick = { showFinanceDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            WateeraDetailTopBar(
                title = stringResource(R.string.life_hub),
                onBack = onBack,
                onSearchClick = onOpenQuickCapture,
                onNotificationClick = onOpenQuickCapture
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tabs.forEachIndexed { idx, label ->
                    val active = selectedTab == idx
                    Surface(
                        onClick = { selectedTab = idx },
                        shape = CircleShape,
                        color = if (active) colors.primaryEmerald else colors.surfaceCard,
                        border = BorderStroke(1.3.dp, colors.inkOutline)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) colors.onPrimaryEmerald else colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> {
                if (state.notes.isEmpty()) {
                    item {
                        WateeraOutlinedCard {
                            Text(
                                text = stringResource(R.string.empty_notes_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(state.notes, key = { it.id }) { note ->
                        WateeraOutlinedCard(cornerRadius = 18.dp) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(note.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text(note.content, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                                val links = note.backlinksCsv.split(",").filter { it.isNotBlank() }
                                if (links.isNotEmpty()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        links.take(3).forEach { link ->
                                            WateeraPillBadge(
                                                text = "[[$link]]",
                                                containerColor = colors.secondaryLilac,
                                                contentColor = colors.onSecondaryLilac
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                if (state.projects.isEmpty()) {
                    item {
                        WateeraOutlinedCard {
                            Text(
                                text = stringResource(R.string.empty_projects_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(state.projects, key = { it.id }) { project ->
                        WateeraOutlinedCard(
                            cornerRadius = 18.dp,
                            onClick = { onAdvanceProject(project) }
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(project.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    WateeraPillBadge(
                                        text = "${project.progressPercent}%",
                                        containerColor = colors.tertiaryLime,
                                        contentColor = colors.onTertiaryLime
                                    )
                                }
                                if (project.description.isNotBlank()) {
                                    Text(project.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                                LinearProgressIndicator(
                                    progress = { project.progressPercent / 100f },
                                    modifier = Modifier.fillMaxWidth().height(8.dp),
                                    color = colors.primaryEmerald,
                                    trackColor = colors.surfaceMintTint
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                if (!state.prefs.financeModuleEnabled) {
                    item {
                        WateeraOutlinedCard(containerColor = colors.surfaceMintTint) {
                            Text(
                                text = stringResource(R.string.finance_disabled_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    item {
                        WateeraOutlinedCard(containerColor = colors.primaryEmerald, cornerRadius = 20.dp) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.finance_balance),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onPrimaryEmerald.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = DomainCalculators.formatMinorUnits(state.netFinanceMinorUnits, "EGP"),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colors.onPrimaryEmerald
                                )
                                WateeraPillButton(
                                    text = stringResource(R.string.finance_add_expense),
                                    onClick = { showFinanceDialog = true },
                                    filled = false
                                )
                            }
                        }
                    }
                    items(state.transactions, key = { it.id }) { tx ->
                        WateeraOutlinedCard(cornerRadius = 14.dp, shadowOffset = 2.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(tx.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                    Text(tx.category, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                }
                                val signed = if (tx.isIncome) tx.amountMinorUnits else -tx.amountMinorUnits
                                Text(
                                    text = DomainCalculators.formatMinorUnits(signed, tx.currencyCode),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (tx.isIncome) colors.primaryEmerald else colors.dangerMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
