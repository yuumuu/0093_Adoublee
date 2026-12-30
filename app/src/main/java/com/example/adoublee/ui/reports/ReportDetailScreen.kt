package com.example.adoublee.ui.reports

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.adoublee.R
import com.example.adoublee.data.dto.ReportDto
import com.example.adoublee.data.dto.ReportGroupDto
import com.example.adoublee.ui.components.AdoubleeCard
import com.example.adoublee.ui.components.ConfirmDialog
import com.example.adoublee.ui.components.ErrorView
import com.example.adoublee.ui.components.LoadMoreFooter
import com.example.adoublee.ui.components.LoadingView
import com.example.adoublee.ui.components.PrimaryButton
import com.example.adoublee.ui.components.StatusBadge
import com.example.adoublee.ui.components.StatusTone
import com.example.adoublee.ui.theme.AdoubleeTheme
import com.example.adoublee.ui.theme.TabularNumberStyle
import com.example.adoublee.util.DateFormatter
import com.example.adoublee.viewmodel.ReportDetailData
import com.example.adoublee.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportDetailScreen(
    uiState: UiState<ReportDetailData>,
    isExporting: Boolean,
    feedbackMessage: String?,
    onFeedbackShown: () -> Unit,
    onRetry: () -> Unit,
    onLoadMoreGroups: () -> Unit,
    onEditSubmit: (title: String, notes: String?) -> Unit,
    onDeleteConfirm: () -> Unit,
    onExportCsvClick: (reportId: Long, title: String) -> Unit,
    onShareLinkClick: (reportId: Long) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(feedbackMessage) {
        if (!feedbackMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(feedbackMessage)
            onFeedbackShown()
        }
    }

    val currentReport = (uiState as? UiState.Success)?.data?.report

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.report_detail_title)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.btn_back)
                        )
                    }
                },
                actions = {
                    if (currentReport != null) {
                        IconButton(onClick = { showEditDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = stringResource(R.string.report_edit_action)
                            )
                        }
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = stringResource(R.string.btn_delete)
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        when (uiState) {
            UiState.Loading -> LoadingView(modifier = Modifier.padding(innerPadding))
            is UiState.Error -> ErrorView(
                message = uiState.message,
                onRetry = onRetry,
                modifier = Modifier.padding(innerPadding)
            )
            UiState.Empty -> ErrorView(
                message = stringResource(R.string.empty_default),
                onRetry = onRetry,
                modifier = Modifier.padding(innerPadding)
            )
            is UiState.Success -> {
                val data = uiState.data
                val report = data.report

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(dimensionResource(R.dimen.padding_medium)),
                    verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_small))
                ) {
                    item {
                        Text(
                            text = report.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = DateFormatter.formatIsoToWib(report.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_small))
                        ) {
                            MetricTile(
                                label = stringResource(R.string.report_metric_groups),
                                value = report.duplicateGroupCount.toString(),
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                label = stringResource(R.string.report_metric_rows),
                                value = report.affectedRowCount.toString(),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        AdoubleeCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.report_summary_title),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                if (!report.aiModel.isNullOrBlank()) {
                                    Text(
                                        text = stringResource(R.string.report_ai_model_label, report.aiModel),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            if (!report.summary.isNullOrBlank()) {
                                Text(
                                    text = report.summary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(
                                        width = dimensionResource(R.dimen.border_width),
                                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = stringResource(R.string.report_ai_disclaimer),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            } else {
                                Text(
                                    text = stringResource(R.string.report_summary_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    item {
                        AdoubleeCard {
                            Text(
                                text = stringResource(R.string.report_notes_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = report.notes?.takeIf { it.isNotBlank() }
                                    ?: stringResource(R.string.report_notes_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (report.notes.isNullOrBlank()) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(onClick = { showEditDialog = true }) {
                                Text(text = stringResource(R.string.report_edit_action))
                            }
                        }
                    }

                    item {
                        PrimaryButton(
                            text = stringResource(R.string.report_export_csv_btn),
                            isLoading = isExporting,
                            onClick = { onExportCsvClick(report.id, report.title) }
                        )
                        Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))
                        OutlinedButton(
                            onClick = { onShareLinkClick(report.id) },
                            shape = RoundedCornerShape(dimensionResource(R.dimen.radius_medium)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(dimensionResource(R.dimen.button_height))
                        ) {
                            Text(text = stringResource(R.string.report_share_link_btn))
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_xs)))
                        Text(
                            text = stringResource(R.string.report_groups_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    if (data.groups.isEmpty()) {
                        item {
                            AdoubleeCard {
                                Text(
                                    text = stringResource(R.string.report_groups_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(
                            items = data.groups,
                            key = { if (it.id != 0L) "grp_${it.id}" else "key_${it.keyValue}_${it.rowCount}" }
                        ) { group ->
                            DuplicateGroupCard(group = group)
                        }
                        item {
                            LoadMoreFooter(
                                hasMore = data.nextGroupCursor != null,
                                isLoadingMore = data.isLoadingMoreGroups,
                                onLoadMore = onLoadMoreGroups
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog && currentReport != null) {
        EditReportDialog(
            initialTitle = currentReport.title,
            initialNotes = currentReport.notes.orEmpty(),
            onConfirm = { newTitle, newNotes ->
                showEditDialog = false
                onEditSubmit(newTitle, newNotes)
            },
            onDismiss = { showEditDialog = false }
        )
    }

    if (showDeleteDialog && currentReport != null) {
        ConfirmDialog(
            title = stringResource(R.string.report_delete_title),
            message = stringResource(R.string.report_delete_message, currentReport.title),
            confirmLabel = stringResource(R.string.btn_delete),
            onConfirm = {
                showDeleteDialog = false
                onDeleteConfirm()
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    AdoubleeCard(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.merge(TabularNumberStyle),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DuplicateGroupCard(group: ReportGroupDto) {
    AdoubleeCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = group.keyValue,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            StatusBadge(
                label = stringResource(R.string.report_group_count_badge, group.rowCount),
                tone = StatusTone.WARNING
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(
                R.string.report_group_rows_label,
                group.rowNumbers.joinToString(", ")
            ),
            style = MaterialTheme.typography.bodyMedium.merge(TabularNumberStyle),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EditReportDialog(
    initialTitle: String,
    initialNotes: String,
    onConfirm: (title: String, notes: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    var notes by remember { mutableStateOf(initialNotes) }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.report_edit_dialog_title)) },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        showError = false
                    },
                    singleLine = true,
                    isError = showError,
                    supportingText = if (showError) {
                        { Text(text = stringResource(R.string.error_report_title_empty)) }
                    } else {
                        null
                    },
                    label = { Text(text = stringResource(R.string.report_title_label)) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    minLines = 3,
                    maxLines = 5,
                    label = { Text(text = stringResource(R.string.report_notes_label)) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmedTitle = title.trim()
                    if (trimmedTitle.isEmpty()) {
                        showError = true
                    } else {
                        onConfirm(trimmedTitle, notes.trim())
                    }
                }
            ) {
                Text(text = stringResource(R.string.btn_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.btn_cancel))
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
private fun ReportDetailScreenPreview() {
    AdoubleeTheme {
        ReportDetailScreen(
            uiState = UiState.Success(
                ReportDetailData(
                    report = ReportDto(
                        id = 1,
                        analysisId = 1,
                        title = "Cek Email Pelanggan",
                        notes = "Perlu dibersihkan tim CS.",
                        summary = "Ditemukan 2 kelompok duplikasi dengan 5 baris terdampak.",
                        duplicateGroupCount = 2,
                        affectedRowCount = 5,
                        aiModel = "gemini-2.5-flash",
                        createdAt = "2026-12-10T08:00:00Z"
                    ),
                    groups = listOf(
                        ReportGroupDto(id = 1, keyValue = "budi@example.com", rowNumbers = listOf(2, 14, 29), rowCount = 3)
                    )
                )
            ),
            isExporting = false,
            feedbackMessage = null,
            onFeedbackShown = {},
            onRetry = {},
            onLoadMoreGroups = {},
            onEditSubmit = { _, _ -> },
            onDeleteConfirm = {},
            onExportCsvClick = { _, _ -> },
            onShareLinkClick = {},
            onBackClick = {}
        )
    }
}
