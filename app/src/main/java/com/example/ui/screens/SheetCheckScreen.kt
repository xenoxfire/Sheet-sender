package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import com.example.ui.components.AppIcons
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.SheetRow
import com.example.ui.components.MetricTile
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalStatusColors
import com.example.ui.viewmodel.SheetCheckViewModel
import com.example.ui.viewmodel.SheetFilterMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SheetCheckScreen(
    viewModel: SheetCheckViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val statusColors = LocalStatusColors.current

    val filteredRows = remember(state.checkResult, state.filterMode) {
        val checkResult = state.checkResult
        if (checkResult == null) {
            emptyList()
        } else {
            when (state.filterMode) {
                SheetFilterMode.ALL -> checkResult.rows
                SheetFilterMode.PENDING -> checkResult.rows.filter { !it.isDone }
                SheetFilterMode.DONE -> checkResult.rows.filter { it.isDone }
                SheetFilterMode.EMPTY_CELLS -> checkResult.rowsWithEmptyCells
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ElevatedCard(
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Google Sheet Inspector",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = state.checkResult?.summaryHeaderText
                                        ?: "Fetch live rows from your Apps Script Web App",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = { viewModel.checkSheet() },
                                enabled = !state.isLoading,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("check_sheet_button")
                            ) {
                                if (state.isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Check")
                            }
                        }

                        if (state.errorMessage != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = state.errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        val check = state.checkResult
                        if (check != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = AppIcons.FactCheck,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = check.summaryHeaderText,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricTile(
                                    title = "Pending",
                                    value = check.pendingCount.toString(),
                                    icon = AppIcons.Schedule,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricTile(
                                    title = "Done",
                                    value = check.doneCount.toString(),
                                    icon = Icons.Default.CheckCircle,
                                    containerColor = statusColors.successContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricTile(
                                    title = "Empty Cells",
                                    value = check.rowsWithEmptyCells.size.toString(),
                                    icon = AppIcons.WarningAmber,
                                    containerColor = if (check.rowsWithEmptyCells.isEmpty()) {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    } else {
                                        statusColors.warningContainer
                                    },
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            val check = state.checkResult
            if (check == null) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.TableChartFilled,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "No Sheet Data Loaded",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (state.isSheetConfigured) {
                                    "Tap Check above to inspect columns, pending rows, done rows, and empty cells."
                                } else {
                                    "Add your Google Apps Script Web App URL & Secret Key in Settings first."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                // Warning card for rows with empty cells
                if (check.rowsWithEmptyCells.isNotEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = statusColors.warningContainer.copy(alpha = 0.6f)
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = AppIcons.WarningAmber,
                                        contentDescription = null,
                                        tint = statusColors.warning,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Rows with Empty Cells (${check.rowsWithEmptyCells.size})",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }
                                check.rowsWithEmptyCells.take(10).forEach { row ->
                                    Text(
                                        text = "• Row ${row.sheetRowNumber}: empty column(s) ${row.emptyDataColumns.joinToString(", ")}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily)
                                    )
                                }
                                if (check.rowsWithEmptyCells.size > 10) {
                                    Text(
                                        text = "+ ${check.rowsWithEmptyCells.size - 10} more row(s) — filter by Empty Cells below",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Header preview if enabled
                val header = check.headerRow
                if (header != null) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Header Row (#1)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "A: ${header.colA}  |  B: ${header.colB}  |  C: ${header.colC}  |  D: ${header.colD}  |  E: ${header.colE}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily)
                                )
                            }
                        }
                    }
                }

                // Filter chips
                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = state.filterMode == SheetFilterMode.ALL,
                            onClick = { viewModel.setFilter(SheetFilterMode.ALL) },
                            label = { Text("All (${check.totalDataRows})") }
                        )
                        FilterChip(
                            selected = state.filterMode == SheetFilterMode.PENDING,
                            onClick = { viewModel.setFilter(SheetFilterMode.PENDING) },
                            label = { Text("Pending (${check.pendingCount})") }
                        )
                        FilterChip(
                            selected = state.filterMode == SheetFilterMode.DONE,
                            onClick = { viewModel.setFilter(SheetFilterMode.DONE) },
                            label = { Text("Done (${check.doneCount})") }
                        )
                        FilterChip(
                            selected = state.filterMode == SheetFilterMode.EMPTY_CELLS,
                            onClick = { viewModel.setFilter(SheetFilterMode.EMPTY_CELLS) },
                            label = { Text("Empty Cells (${check.rowsWithEmptyCells.size})") }
                        )
                    }
                }

                items(filteredRows, key = { it.sheetRowNumber }, contentType = { "sheet_row" }) { row ->
                    SheetRowPreviewCard(row = row)
                }
            }
        }
    }
}

@Composable
private fun SheetRowPreviewCard(row: SheetRow) {
    val statusColors = LocalStatusColors.current
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "Row #${row.sheetRowNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (row.hasEmptyCells) {
                        Surface(
                            color = statusColors.warningContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "Missing ${row.emptyDataColumns.joinToString(",")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Surface(
                    color = if (row.isDone) statusColors.successContainer else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = if (row.isDone) row.colE else "Pending",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (row.isDone) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                CellLine(label = "A", value = row.colA)
                CellLine(label = "B", value = row.colB)
                CellLine(label = "C", value = row.colC)
                CellLine(label = "D", value = row.colD)
            }
        }
    }
}

@Composable
private fun CellLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = value.ifBlank { "(empty)" },
            style = MaterialTheme.typography.bodySmall,
            color = if (value.isBlank()) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.weight(1f)
        )
    }
}
