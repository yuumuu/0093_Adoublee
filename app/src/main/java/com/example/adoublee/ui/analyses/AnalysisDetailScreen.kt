package com.example.adoublee.ui.analyses

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.adoublee.R
import com.example.adoublee.data.dto.AnalysisDto
import com.example.adoublee.data.dto.ConfigDto
import com.example.adoublee.ui.components.AdoubleeCard
import com.example.adoublee.ui.components.ConfirmDialog
import com.example.adoublee.ui.components.ErrorView
import com.example.adoublee.ui.components.LoadingView
import com.example.adoublee.ui.components.PrimaryButton
import com.example.adoublee.ui.components.StatusBadge
import com.example.adoublee.ui.components.StatusTone
import com.example.adoublee.ui.theme.AdoubleeTheme
import com.example.adoublee.util.DateFormatter
import com.example.adoublee.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalysisDetailScreen(
    analysisId: Long,
    uiState: UiState<AnalysisDto>,
    availableConfigs: List<ConfigDto>,
    isPolling: Boolean,
    isActionLoading: Boolean,
    feedbackMessage: String?,
    onFeedbackShown: () -> Unit,
    onStartPolling: () -> Unit,
    onStopPolling: () -> Unit,
    onRetryClick: () -> Unit,
    onUpdateSubmit: (label: String?, configId: Long?) -> Unit,
    onDeleteConfirm: () -> Unit,
    onOpenReportClick: (Long) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    // Polling otomatis berhenti saat layar di-pause / ditutup.
    DisposableEffect(lifecycleOwner, analysisId) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> onStartPolling()
                Lifecycle.Event.ON_STOP -> onStopPolling()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            onStopPolling()
        }
    }

    LaunchedEffect(feedbackMessage) {
        if (!feedbackMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(feedbackMessage)
            onFeedbackShown()
        }
    }

    val current = (uiState as? UiState.Success)?.data
    val canModify = current != null && current.status != "processing"

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.analysis_detail_title)) },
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
                    if (canModify) {
                        IconButton(onClick = { showEditDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = stringResource(R.string.analysis_edit_title)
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
                onRetry = onStartPolling,
                modifier = Modifier.padding(innerPadding)
            )
            UiState.Empty -> ErrorView(
                message = stringResource(R.string.empty_default),
                onRetry = onStartPolling,
                modifier = Modifier.padding(innerPadding)
            )
            is UiState.Success -> {
                val analysis = uiState.data
                val (statusLabelRes, statusTone) = analysisStatusBadge(analysis.status)
                val aiLabelRes = aiStatusLabelRes(analysis.aiStatus)
                val aiTone = when (analysis.aiStatus) {
                    "ok" -> StatusTone.SUCCESS
                    "failed", "quota_exceeded" -> StatusTone.WARNING
                    else -> StatusTone.NEUTRAL
                }
                val displayLabel = analysis.label
                    ?: stringResource(R.string.analysis_default_label, analysis.id)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(dimensionResource(R.dimen.padding_medium)),
                    verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_medium))
                ) {
                    AdoubleeCard {
                        Text(
                            text = displayLabel,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.analysis_status_label),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            StatusBadge(
                                label = stringResource(statusLabelRes),
                                tone = statusTone
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.analysis_ai_status_label),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            StatusBadge(
                                label = stringResource(aiLabelRes),
                                tone = aiTone
                            )
                        }

                        if (isPolling && analysis.shouldKeepPolling) {
                            Spacer(modifier = Modifier.height(12.dp))
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.analysis_polling_active),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        MetaRow(
                            label = stringResource(R.string.analysis_created_label),
                            value = DateFormatter.formatIsoToWib(analysis.createdAt)
                        )
                        if (!analysis.context.isNullOrBlank()) {
                            MetaRow(
                                label = stringResource(R.string.analysis_context_label),
                                value = analysis.context
                            )
                        }
                        if (!analysis.finishedAt.isNullOrBlank()) {
                            MetaRow(
                                label = stringResource(R.string.analysis_finished_label),
                                value = DateFormatter.formatIsoToWib(analysis.finishedAt)
                            )
                        }
                    }

                    if (analysis.status == "failed") {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(dimensionResource(R.dimen.radius_medium)),
                            border = BorderStroke(
                                width = dimensionResource(R.dimen.border_width),
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(dimensionResource(R.dimen.padding_medium))) {
                                Text(
                                    text = stringResource(R.string.analysis_error_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = analysis.errorMessage
                                        ?: stringResource(R.string.error_generic),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                PrimaryButton(
                                    text = stringResource(R.string.analysis_retry_btn),
                                    isLoading = isActionLoading,
                                    onClick = onRetryClick
                                )
                            }
                        }
                    }

                    if (analysis.canRetrySummary) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(dimensionResource(R.dimen.radius_medium)),
                            border = BorderStroke(
                                width = dimensionResource(R.dimen.border_width),
                                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(dimensionResource(R.dimen.padding_medium))) {
                                Text(
                                    text = stringResource(R.string.analysis_ai_notice_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = analysis.aiError
                                        ?: analysis.errorMessage
                                        ?: stringResource(R.string.analysis_ai_notice_fallback),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                if (!analysis.aiRetryAfterAt.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = stringResource(
                                            R.string.analysis_ai_retry_after,
                                            DateFormatter.formatIsoToWib(analysis.aiRetryAfterAt)
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedButton(
                                    onClick = onRetryClick,
                                    enabled = !isActionLoading,
                                    shape = RoundedCornerShape(dimensionResource(R.dimen.radius_medium)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(text = stringResource(R.string.analysis_ai_retry_btn))
                                }
                            }
                        }
                    }

                    if (analysis.status == "done") {
                        PrimaryButton(
                            text = stringResource(R.string.analysis_open_report_btn),
                            onClick = { onOpenReportClick(analysis.id) }
                        )
                    }
                }
            }
        }
    }

    if (showEditDialog && current != null) {
        EditAnalysisDialog(
            initialLabel = current.label.orEmpty(),
            initialConfigId = current.configId,
            availableConfigs = availableConfigs,
            onConfirm = { newLabel, newConfigId ->
                showEditDialog = false
                onUpdateSubmit(newLabel, newConfigId)
            },
            onDismiss = { showEditDialog = false }
        )
    }

    if (showDeleteDialog && current != null) {
        val displayLabel = current.label
            ?: stringResource(R.string.analysis_default_label, current.id)
        ConfirmDialog(
            title = stringResource(R.string.analysis_delete_title),
            message = stringResource(R.string.analysis_delete_message, displayLabel),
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
private fun MetaRow(
    label: String,
    value: String
) {
    Column(modifier = Modifier.padding(vertical = 2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditAnalysisDialog(
    initialLabel: String,
    initialConfigId: Long?,
    availableConfigs: List<ConfigDto>,
    onConfirm: (label: String?, configId: Long?) -> Unit,
    onDismiss: () -> Unit
) {
    var label by remember { mutableStateOf(initialLabel) }
    var selectedConfigId by remember { mutableStateOf(initialConfigId) }
    var expanded by remember { mutableStateOf(false) }

    val selectedConfig = availableConfigs.firstOrNull { it.id == selectedConfigId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.analysis_edit_title)) },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    singleLine = true,
                    label = { Text(text = stringResource(R.string.analysis_label_field)) },
                    modifier = Modifier.fillMaxWidth()
                )

                if (availableConfigs.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = !expanded }
                    ) {
                        OutlinedTextField(
                            value = selectedConfig?.name.orEmpty(),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(text = stringResource(R.string.new_analysis_config_label)) },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                            },
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            availableConfigs.forEach { config ->
                                DropdownMenuItem(
                                    text = { Text(text = config.name) },
                                    onClick = {
                                        selectedConfigId = config.id
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.analysis_config_requeue_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val changedConfigId = selectedConfigId?.takeIf { it != initialConfigId }
                    onConfirm(label.trim().takeIf { it.isNotEmpty() }, changedConfigId)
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
private fun AnalysisDetailScreenPreview() {
    AdoubleeTheme {
        AnalysisDetailScreen(
            analysisId = 1L,
            uiState = UiState.Success(
                AnalysisDto(
                    id = 1L,
                    label = "Cek Email Duplikat",
                    status = "processing",
                    aiStatus = "pending",
                    createdAt = "2026-12-12T08:00:00Z"
                )
            ),
            availableConfigs = emptyList(),
            isPolling = true,
            isActionLoading = false,
            feedbackMessage = null,
            onFeedbackShown = {},
            onStartPolling = {},
            onStopPolling = {},
            onRetryClick = {},
            onUpdateSubmit = { _, _ -> },
            onDeleteConfirm = {},
            onOpenReportClick = {},
            onBackClick = {}
        )
    }
}
