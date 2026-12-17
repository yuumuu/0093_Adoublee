package com.example.adoublee.ui.reports

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DownloadDone
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.adoublee.R
import com.example.adoublee.data.dto.ReportDto
import com.example.adoublee.ui.components.AdoubleeCard
import com.example.adoublee.ui.components.EmptyView
import com.example.adoublee.ui.components.ErrorView
import com.example.adoublee.ui.components.LoadMoreFooter
import com.example.adoublee.ui.components.LoadingView
import com.example.adoublee.ui.components.SearchBarField
import com.example.adoublee.ui.components.StatusBadge
import com.example.adoublee.ui.components.StatusTone
import com.example.adoublee.ui.theme.AdoubleeTheme
import com.example.adoublee.ui.theme.TabularNumberStyle
import com.example.adoublee.util.DateFormatter
import com.example.adoublee.viewmodel.ReportsListData
import com.example.adoublee.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsListScreen(
    uiState: UiState<ReportsListData>,
    searchQuery: String,
    offlineExportCount: Int,
    onSearchQueryChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onReportClick: (Long) -> Unit,
    onOfflineExportsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.reports_title)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                actions = {
                    IconButton(onClick = onOfflineExportsClick) {
                        Icon(
                            imageVector = Icons.Outlined.DownloadDone,
                            contentDescription = stringResource(R.string.reports_offline_btn)
                        )
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = stringResource(R.string.label_refresh)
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
                .padding(horizontal = dimensionResource(R.dimen.padding_medium))
        ) {
            SearchBarField(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = stringResource(R.string.reports_search_hint)
            )

            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))

            when (uiState) {
                UiState.Loading -> LoadingView(modifier = Modifier.weight(1f))
                is UiState.Error -> {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ErrorView(
                            message = uiState.message,
                            onRetry = onRefresh,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = onOfflineExportsClick,
                            shape = RoundedCornerShape(dimensionResource(R.dimen.radius_medium)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = dimensionResource(R.dimen.padding_medium))
                        ) {
                            Text(text = stringResource(R.string.reports_open_offline_action))
                        }
                    }
                }
                UiState.Empty -> EmptyView(
                    title = stringResource(R.string.reports_empty_title),
                    description = stringResource(R.string.reports_empty_desc),
                    actionLabel = if (offlineExportCount > 0) {
                        stringResource(R.string.reports_open_offline_action)
                    } else {
                        null
                    },
                    onActionClick = if (offlineExportCount > 0) onOfflineExportsClick else null,
                    modifier = Modifier.weight(1f)
                )
                is UiState.Success -> {
                    val data = uiState.data
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_small))
                    ) {
                        items(data.items, key = { it.id }) { report ->
                            ReportListCard(
                                report = report,
                                onClick = { onReportClick(report.id) }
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

@Composable
private fun ReportListCard(
    report: ReportDto,
    onClick: () -> Unit
) {
    val hasAiSummary = !report.summary.isNullOrBlank()
    AdoubleeCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = report.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        R.string.home_report_summary_counts,
                        report.duplicateGroupCount,
                        report.affectedRowCount
                    ),
                    style = MaterialTheme.typography.bodyMedium.merge(TabularNumberStyle),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = DateFormatter.formatShortDate(report.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (hasAiSummary) {
                StatusBadge(
                    label = stringResource(R.string.report_ai_badge),
                    tone = StatusTone.WARNING
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ReportsListScreenPreview() {
    AdoubleeTheme {
        ReportsListScreen(
            uiState = UiState.Success(
                ReportsListData(
                    items = listOf(
                        ReportDto(
                            id = 1,
                            analysisId = 1,
                            title = "Cek Email Pelanggan",
                            summary = "Ditemukan 4 kelompok duplikasi.",
                            duplicateGroupCount = 4,
                            affectedRowCount = 11,
                            createdAt = "2026-12-10T08:00:00Z"
                        )
                    )
                )
            ),
            searchQuery = "",
            offlineExportCount = 1,
            onSearchQueryChange = {},
            onRefresh = {},
            onLoadMore = {},
            onReportClick = {},
            onOfflineExportsClick = {}
        )
    }
}
