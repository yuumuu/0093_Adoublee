package com.example.adoublee.ui.history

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.adoublee.R
import com.example.adoublee.data.dto.AnalysisDto
import com.example.adoublee.ui.components.AdoubleeCard
import com.example.adoublee.ui.components.ConfirmDialog
import com.example.adoublee.ui.components.EmptyView
import com.example.adoublee.ui.components.ErrorView
import com.example.adoublee.ui.components.LoadMoreFooter
import com.example.adoublee.ui.components.LoadingView
import com.example.adoublee.ui.components.SearchBarField
import com.example.adoublee.ui.components.StatusBadge
import com.example.adoublee.ui.components.StatusTone
import com.example.adoublee.ui.theme.AdoubleeTheme
import com.example.adoublee.util.DateFormatter
import com.example.adoublee.viewmodel.HistoryDatePreset
import com.example.adoublee.viewmodel.HistoryListData
import com.example.adoublee.viewmodel.UiState

private val ISO_DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    uiState: UiState<HistoryListData>,
    searchQuery: String,
    datePreset: HistoryDatePreset,
    fromDate: String?,
    toDate: String?,
    actionMessage: String?,
    onSearchQueryChange: (String) -> Unit,
    onDatePresetChange: (HistoryDatePreset) -> Unit,
    onApplyCustomDateRange: (from: String?, to: String?) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onItemClick: (Long) -> Unit,
    onHideItemConfirm: (Long) -> Unit,
    onActionMessageShown: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var itemToHide by remember { mutableStateOf<AnalysisDto?>(null) }
    var showDateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(actionMessage) {
        if (!actionMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(actionMessage)
            onActionMessageShown()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.history_title)) },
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
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            SearchBarField(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = stringResource(R.string.history_search_hint),
                modifier = Modifier.padding(
                    horizontal = dimensionResource(R.dimen.padding_medium),
                    vertical = dimensionResource(R.dimen.padding_xs)
                )
            )

            DatePresetFilterRow(
                selectedPreset = datePreset,
                onSelectPreset = { preset ->
                    if (preset == HistoryDatePreset.CUSTOM) {
                        showDateDialog = true
                    } else {
                        onDatePresetChange(preset)
                    }
                }
            )

            if (!fromDate.isNullOrBlank() || !toDate.isNullOrBlank()) {
                val anyLabel = stringResource(R.string.history_date_any)
                Text(
                    text = stringResource(
                        R.string.history_active_range,
                        fromDate ?: anyLabel,
                        toDate ?: anyLabel
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(
                        horizontal = dimensionResource(R.dimen.padding_medium),
                        vertical = 2.dp
                    )
                )
            }

            when (uiState) {
                UiState.Loading -> LoadingView()
                is UiState.Error -> ErrorView(
                    message = uiState.message,
                    onRetry = onRefresh
                )
                UiState.Empty -> EmptyView(
                    title = stringResource(R.string.history_empty_title),
                    description = stringResource(R.string.history_empty_desc)
                )
                is UiState.Success -> {
                    val data = uiState.data
                    if (data.visibleItems.isEmpty()) {
                        EmptyView(
                            title = stringResource(R.string.history_search_empty_title),
                            description = stringResource(R.string.history_search_empty_desc)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(dimensionResource(R.dimen.padding_medium)),
                            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_small))
                        ) {
                            items(
                                items = data.visibleItems,
                                key = { it.id }
                            ) { analysis ->
                                HistoryItemCard(
                                    analysis = analysis,
                                    onClick = { onItemClick(analysis.id) },
                                    onHideClick = { itemToHide = analysis }
                                )
                            }
                            item {
                                LoadMoreFooter(
                                    hasMore = data.nextCursor != null,
                                    isLoadingMore = data.isLoadingMore,
                                    onLoadMore = onLoadMore
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    itemToHide?.let { target ->
        val label = target.label?.takeIf { it.isNotBlank() }
            ?: stringResource(R.string.analysis_default_label, target.id)
        ConfirmDialog(
            title = stringResource(R.string.history_delete_title),
            message = stringResource(R.string.history_delete_message, label),
            confirmLabel = stringResource(R.string.btn_delete),
            onConfirm = {
                onHideItemConfirm(target.id)
                itemToHide = null
            },
            onDismiss = { itemToHide = null }
        )
    }

    if (showDateDialog) {
        CustomDateRangeDialog(
            initialFrom = fromDate.orEmpty(),
            initialTo = toDate.orEmpty(),
            onApply = { from, to ->
                showDateDialog = false
                onApplyCustomDateRange(from, to)
            },
            onReset = {
                showDateDialog = false
                onDatePresetChange(HistoryDatePreset.ALL)
            },
            onDismiss = { showDateDialog = false }
        )
    }
}

@Composable
private fun DatePresetFilterRow(
    selectedPreset: HistoryDatePreset,
    onSelectPreset: (HistoryDatePreset) -> Unit
) {
    val presets = listOf(
        HistoryDatePreset.ALL to stringResource(R.string.history_filter_all),
        HistoryDatePreset.LAST_7_DAYS to stringResource(R.string.history_filter_7d),
        HistoryDatePreset.LAST_30_DAYS to stringResource(R.string.history_filter_30d),
        HistoryDatePreset.CUSTOM to stringResource(R.string.history_filter_custom)
    )
    LazyRow(
        contentPadding = PaddingValues(
            horizontal = dimensionResource(R.dimen.padding_medium),
            vertical = dimensionResource(R.dimen.padding_xs)
        ),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(presets, key = { it.first.name }) { (preset, label) ->
            FilterChip(
                selected = selectedPreset == preset,
                onClick = { onSelectPreset(preset) },
                label = { Text(text = label, maxLines = 1) }
            )
        }
    }
}

@Composable
private fun HistoryItemCard(
    analysis: AnalysisDto,
    onClick: () -> Unit,
    onHideClick: () -> Unit
) {
    val title = analysis.label?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.analysis_default_label, analysis.id)

    val (statusLabel, statusTone) = when (analysis.status.lowercase()) {
        "done" -> stringResource(R.string.status_done) to StatusTone.SUCCESS
        "processing" -> stringResource(R.string.status_processing) to StatusTone.WARNING
        "failed" -> stringResource(R.string.status_failed) to StatusTone.ERROR
        else -> stringResource(R.string.status_queued) to StatusTone.NEUTRAL
    }

    AdoubleeCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusBadge(label = statusLabel, tone = statusTone)
                    Text(
                        text = DateFormatter.formatIsoToWib(analysis.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onHideClick) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = stringResource(R.string.history_delete_cd),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CustomDateRangeDialog(
    initialFrom: String,
    initialTo: String,
    onApply: (from: String?, to: String?) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    var fromText by remember { mutableStateOf(initialFrom) }
    var toText by remember { mutableStateOf(initialTo) }
    var hasFormatError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.history_date_dialog_title)) },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = fromText,
                    onValueChange = {
                        fromText = it
                        hasFormatError = false
                    },
                    singleLine = true,
                    label = { Text(text = stringResource(R.string.history_date_from_label)) },
                    isError = hasFormatError,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = toText,
                    onValueChange = {
                        toText = it
                        hasFormatError = false
                    },
                    singleLine = true,
                    label = { Text(text = stringResource(R.string.history_date_to_label)) },
                    isError = hasFormatError,
                    supportingText = if (hasFormatError) {
                        { Text(text = stringResource(R.string.history_date_format_error)) }
                    } else {
                        null
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedFrom = fromText.trim()
                    val trimmedTo = toText.trim()
                    val fromValid = trimmedFrom.isEmpty() || ISO_DATE_REGEX.matches(trimmedFrom)
                    val toValid = trimmedTo.isEmpty() || ISO_DATE_REGEX.matches(trimmedTo)
                    if (!fromValid || !toValid) {
                        hasFormatError = true
                    } else {
                        onApply(trimmedFrom.ifEmpty { null }, trimmedTo.ifEmpty { null })
                    }
                }
            ) {
                Text(text = stringResource(R.string.history_date_apply_btn))
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onReset) {
                    Text(text = stringResource(R.string.history_date_reset_btn))
                }
                TextButton(onClick = onDismiss) {
                    Text(text = stringResource(R.string.btn_cancel))
                }
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
private fun HistoryScreenPreview() {
    val sample = listOf(
        AnalysisDto(
            id = 1L,
            sourceId = 10L,
            configId = 2L,
            label = "Cek Email Pelanggan Desember",
            status = "done",
            createdAt = "2026-12-20T08:00:00Z"
        ),
        AnalysisDto(
            id = 2L,
            sourceId = 11L,
            configId = 3L,
            label = null,
            status = "failed",
            createdAt = "2026-12-18T14:30:00Z"
        )
    )
    AdoubleeTheme {
        HistoryScreen(
            uiState = UiState.Success(HistoryListData(allItems = sample, visibleItems = sample)),
            searchQuery = "",
            datePreset = HistoryDatePreset.ALL,
            fromDate = null,
            toDate = null,
            actionMessage = null,
            onSearchQueryChange = {},
            onDatePresetChange = {},
            onApplyCustomDateRange = { _, _ -> },
            onRefresh = {},
            onLoadMore = {},
            onItemClick = {},
            onHideItemConfirm = {},
            onActionMessageShown = {},
            onBackClick = {}
        )
    }
}
