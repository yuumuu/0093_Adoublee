package com.example.adoublee.ui.sources

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.SuggestionChip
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
import com.example.adoublee.data.dto.SourceDto
import com.example.adoublee.ui.components.AdoubleeCard
import com.example.adoublee.ui.components.ConfirmDialog
import com.example.adoublee.ui.components.ErrorView
import com.example.adoublee.ui.components.LoadingView
import com.example.adoublee.ui.components.PrimaryButton
import com.example.adoublee.ui.components.StatusBadge
import com.example.adoublee.ui.components.StatusTone
import com.example.adoublee.ui.theme.AdoubleeTheme
import com.example.adoublee.ui.theme.TabularNumberStyle
import com.example.adoublee.util.DateFormatter
import com.example.adoublee.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SourceDetailScreen(
    uiState: UiState<SourceDto>,
    feedbackMessage: String?,
    onFeedbackShown: () -> Unit,
    onRetry: () -> Unit,
    onRenameSubmit: (String) -> Unit,
    onDeleteConfirm: () -> Unit,
    onStartAnalysisClick: (Long) -> Unit,
    onCreateConfigClick: (Long) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(feedbackMessage) {
        if (!feedbackMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(feedbackMessage)
            onFeedbackShown()
        }
    }

    val currentSource = (uiState as? UiState.Success)?.data

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.source_detail_title)) },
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
                    if (currentSource != null) {
                        IconButton(onClick = { showRenameDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = stringResource(R.string.source_detail_rename)
                            )
                        }
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = stringResource(R.string.source_detail_delete)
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
                val source = uiState.data
                val (statusLabelRes, statusTone) = when (source.status) {
                    "ready" -> R.string.source_status_ready to StatusTone.SUCCESS
                    "failed" -> R.string.source_status_failed to StatusTone.ERROR
                    else -> R.string.source_status_new to StatusTone.NEUTRAL
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(dimensionResource(R.dimen.padding_medium)),
                    verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_medium))
                ) {
                    AdoubleeCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = source.name,
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.weight(1f)
                            )
                            StatusBadge(
                                label = stringResource(statusLabelRes),
                                tone = statusTone
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        DetailInfoRow(
                            label = stringResource(R.string.source_detail_rows),
                            value = source.rowCount.toString(),
                            tabular = true
                        )
                        DetailInfoRow(
                            label = stringResource(R.string.source_detail_origin),
                            value = source.originalName
                                ?: source.sourceUrl
                                ?: stringResource(
                                    if (source.type == "file") {
                                        R.string.source_type_file
                                    } else {
                                        R.string.source_type_link
                                    }
                                )
                        )
                        DetailInfoRow(
                            label = stringResource(R.string.source_detail_created),
                            value = DateFormatter.formatIsoToWib(source.createdAt)
                        )
                    }

                    AdoubleeCard {
                        Text(
                            text = stringResource(
                                R.string.source_detail_columns,
                                source.columns.size
                            ),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))
                        if (source.columns.isEmpty()) {
                            Text(
                                text = stringResource(R.string.source_detail_no_columns),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                source.columns.forEach { columnName ->
                                    SuggestionChip(
                                        onClick = {},
                                        label = { Text(text = columnName) }
                                    )
                                }
                            }
                        }
                    }

                    PrimaryButton(
                        text = stringResource(R.string.source_detail_start_analysis),
                        onClick = { onStartAnalysisClick(source.id) }
                    )

                    OutlinedButton(
                        onClick = { onCreateConfigClick(source.id) },
                        shape = RoundedCornerShape(dimensionResource(R.dimen.radius_medium)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(dimensionResource(R.dimen.button_height))
                    ) {
                        Text(text = stringResource(R.string.source_detail_create_config))
                    }
                }
            }
        }
    }

    if (showRenameDialog && currentSource != null) {
        RenameSourceDialog(
            initialName = currentSource.name,
            onConfirm = { newName ->
                showRenameDialog = false
                onRenameSubmit(newName)
            },
            onDismiss = { showRenameDialog = false }
        )
    }

    if (showDeleteDialog && currentSource != null) {
        ConfirmDialog(
            title = stringResource(R.string.source_detail_delete_title),
            message = stringResource(R.string.source_detail_delete_message, currentSource.name),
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
private fun DetailInfoRow(
    label: String,
    value: String,
    tabular: Boolean = false
) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (tabular) {
                MaterialTheme.typography.bodyLarge.merge(TabularNumberStyle)
            } else {
                MaterialTheme.typography.bodyMedium
            },
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun RenameSourceDialog(
    initialName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.source_detail_rename)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    showError = false
                },
                singleLine = true,
                label = { Text(text = stringResource(R.string.source_detail_rename_label)) },
                isError = showError,
                supportingText = if (showError) {
                    { Text(text = stringResource(R.string.error_source_name_empty)) }
                } else {
                    null
                },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        showError = true
                    } else {
                        onConfirm(trimmed)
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
private fun SourceDetailScreenPreview() {
    AdoubleeTheme {
        SourceDetailScreen(
            uiState = UiState.Success(
                SourceDto(
                    id = 1,
                    type = "file",
                    name = "Data Pelanggan",
                    originalName = "pelanggan.csv",
                    columns = listOf("id", "nama", "email", "no_hp", "kota"),
                    rowCount = 1240,
                    status = "ready",
                    createdAt = "2026-12-01T10:15:00Z"
                )
            ),
            feedbackMessage = null,
            onFeedbackShown = {},
            onRetry = {},
            onRenameSubmit = {},
            onDeleteConfirm = {},
            onStartAnalysisClick = {},
            onCreateConfigClick = {},
            onBackClick = {}
        )
    }
}
