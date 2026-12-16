package com.example.adoublee.ui.analyses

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.adoublee.data.dto.AnalysisDto
import com.example.adoublee.ui.components.AdoubleeCard
import com.example.adoublee.ui.components.EmptyView
import com.example.adoublee.ui.components.ErrorView
import com.example.adoublee.ui.components.LoadMoreFooter
import com.example.adoublee.ui.components.LoadingView
import com.example.adoublee.ui.components.StatusBadge
import com.example.adoublee.ui.components.StatusTone
import com.example.adoublee.ui.theme.AdoubleeTheme
import com.example.adoublee.ui.theme.HoneyAmber
import com.example.adoublee.ui.theme.NeutralTextPrimaryLight
import com.example.adoublee.util.DateFormatter
import com.example.adoublee.viewmodel.AnalysesListData
import com.example.adoublee.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalysesListScreen(
    uiState: UiState<AnalysesListData>,
    selectedStatus: String?,
    onStatusFilterChange: (String?) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onNewAnalysisClick: () -> Unit,
    onAnalysisClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val statusFilters = listOf(
        null to R.string.filter_all,
        "queued" to R.string.status_queued,
        "processing" to R.string.status_processing,
        "done" to R.string.status_done,
        "failed" to R.string.status_failed
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.analyses_title)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = stringResource(R.string.label_refresh)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNewAnalysisClick,
                containerColor = HoneyAmber,
                contentColor = NeutralTextPrimaryLight
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.analyses_add_btn)
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = dimensionResource(R.dimen.padding_medium)),
                horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_small))
            ) {
                items(statusFilters) { (value, labelRes) ->
                    FilterChip(
                        selected = selectedStatus == value,
                        onClick = { onStatusFilterChange(value) },
                        label = { Text(text = stringResource(labelRes)) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))

            when (uiState) {
                UiState.Loading -> LoadingView(modifier = Modifier.weight(1f))
                is UiState.Error -> ErrorView(
                    message = uiState.message,
                    onRetry = onRefresh,
                    modifier = Modifier.weight(1f)
                )
                UiState.Empty -> EmptyView(
                    title = stringResource(R.string.analyses_empty_title),
                    description = stringResource(R.string.analyses_empty_desc),
                    actionLabel = stringResource(R.string.analyses_add_btn),
                    onActionClick = onNewAnalysisClick,
                    modifier = Modifier.weight(1f)
                )
                is UiState.Success -> {
                    val data = uiState.data
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = dimensionResource(R.dimen.padding_medium)),
                        contentPadding = PaddingValues(bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_small))
                    ) {
                        items(data.items, key = { it.id }) { analysis ->
                            AnalysisListCard(
                                analysis = analysis,
                                onClick = { onAnalysisClick(analysis.id) }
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
private fun AnalysisListCard(
    analysis: AnalysisDto,
    onClick: () -> Unit
) {
    val (labelRes, tone) = analysisStatusBadge(analysis.status)
    val aiLabelRes = aiStatusLabelRes(analysis.aiStatus)

    AdoubleeCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = analysis.label ?: stringResource(R.string.analysis_default_label, analysis.id),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = DateFormatter.formatIsoToWib(analysis.createdAt),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (analysis.status == "done" && analysis.aiStatus != "ok") {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(aiLabelRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
            StatusBadge(
                label = stringResource(labelRes),
                tone = tone
            )
        }
    }
}

internal fun analysisStatusBadge(status: String): Pair<Int, StatusTone> {
    return when (status) {
        "done" -> R.string.status_done to StatusTone.SUCCESS
        "processing" -> R.string.status_processing to StatusTone.WARNING
        "failed" -> R.string.status_failed to StatusTone.ERROR
        else -> R.string.status_queued to StatusTone.NEUTRAL
    }
}

internal fun aiStatusLabelRes(aiStatus: String): Int {
    return when (aiStatus) {
        "ok" -> R.string.ai_status_ok
        "failed" -> R.string.ai_status_failed
        "quota_exceeded" -> R.string.ai_status_quota
        else -> R.string.ai_status_pending
    }
}

@Preview(showBackground = true)
@Composable
private fun AnalysesListScreenPreview() {
    AdoubleeTheme {
        AnalysesListScreen(
            uiState = UiState.Success(
                AnalysesListData(
                    items = listOf(
                        AnalysisDto(
                            id = 1,
                            label = "Cek Email Duplikat",
                            status = "done",
                            aiStatus = "ok",
                            createdAt = "2026-12-10T08:00:00Z"
                        ),
                        AnalysisDto(
                            id = 2,
                            label = "Cek NIM Mahasiswa",
                            status = "processing",
                            aiStatus = "pending",
                            createdAt = "2026-12-11T09:15:00Z"
                        )
                    )
                )
            ),
            selectedStatus = null,
            onStatusFilterChange = {},
            onRefresh = {},
            onLoadMore = {},
            onNewAnalysisClick = {},
            onAnalysisClick = {}
        )
    }
}
