package com.example.adoublee.ui.sources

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.UploadFile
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
import com.example.adoublee.data.dto.SourceDto
import com.example.adoublee.ui.components.AdoubleeCard
import com.example.adoublee.ui.components.EmptyView
import com.example.adoublee.ui.components.ErrorView
import com.example.adoublee.ui.components.LoadMoreFooter
import com.example.adoublee.ui.components.LoadingView
import com.example.adoublee.ui.components.SearchBarField
import com.example.adoublee.ui.components.StatusBadge
import com.example.adoublee.ui.components.StatusTone
import com.example.adoublee.ui.theme.AdoubleeTheme
import com.example.adoublee.ui.theme.HoneyAmber
import com.example.adoublee.ui.theme.NeutralTextPrimaryLight
import com.example.adoublee.ui.theme.TabularNumberStyle
import com.example.adoublee.util.DateFormatter
import com.example.adoublee.viewmodel.SourcesListData
import com.example.adoublee.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourcesListScreen(
    uiState: UiState<SourcesListData>,
    searchQuery: String,
    selectedType: String?,
    onSearchQueryChange: (String) -> Unit,
    onTypeFilterChange: (String?) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onAddSourceClick: () -> Unit,
    onSourceClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.sources_title)) },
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
                onClick = onAddSourceClick,
                containerColor = HoneyAmber,
                contentColor = NeutralTextPrimaryLight
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.sources_add_btn)
                )
            }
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
                placeholder = stringResource(R.string.sources_search_hint)
            )

            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))

            Row(
                horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_small))
            ) {
                FilterChip(
                    selected = selectedType == null,
                    onClick = { onTypeFilterChange(null) },
                    label = { Text(text = stringResource(R.string.filter_all)) }
                )
                FilterChip(
                    selected = selectedType == "file",
                    onClick = { onTypeFilterChange("file") },
                    label = { Text(text = stringResource(R.string.filter_file)) }
                )
                FilterChip(
                    selected = selectedType == "link",
                    onClick = { onTypeFilterChange("link") },
                    label = { Text(text = stringResource(R.string.filter_link)) }
                )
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
                    title = stringResource(R.string.sources_empty_title),
                    description = stringResource(R.string.sources_empty_desc),
                    actionLabel = stringResource(R.string.sources_add_btn),
                    onActionClick = onAddSourceClick,
                    modifier = Modifier.weight(1f)
                )
                is UiState.Success -> {
                    val data = uiState.data
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_small))
                    ) {
                        items(data.items, key = { it.id }) { source ->
                            SourceListCard(
                                source = source,
                                onClick = { onSourceClick(source.id) }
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
private fun SourceListCard(
    source: SourceDto,
    onClick: () -> Unit
) {
    val isFile = source.type == "file"
    val (statusLabelRes, statusTone) = when (source.status) {
        "ready" -> R.string.source_status_ready to StatusTone.SUCCESS
        "failed" -> R.string.source_status_failed to StatusTone.ERROR
        else -> R.string.source_status_new to StatusTone.NEUTRAL
    }

    AdoubleeCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (isFile) Icons.Outlined.UploadFile else Icons.Outlined.Link,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = source.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        R.string.source_rows_cols,
                        source.rowCount,
                        source.columns.size
                    ),
                    style = MaterialTheme.typography.bodyMedium.merge(TabularNumberStyle),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = DateFormatter.formatShortDate(source.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StatusBadge(
                    label = stringResource(statusLabelRes),
                    tone = statusTone
                )
                Text(
                    text = stringResource(
                        if (isFile) R.string.source_type_file else R.string.source_type_link
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SourcesListScreenPreview() {
    AdoubleeTheme {
        SourcesListScreen(
            uiState = UiState.Success(
                SourcesListData(
                    items = listOf(
                        SourceDto(
                            id = 1,
                            type = "file",
                            name = "Data Mahasiswa",
                            columns = listOf("nim", "nama", "email"),
                            rowCount = 320,
                            status = "ready",
                            createdAt = "2026-12-01T08:00:00Z"
                        ),
                        SourceDto(
                            id = 2,
                            type = "link",
                            name = "Sheet Presensi",
                            columns = listOf("tanggal", "nama"),
                            rowCount = 120,
                            status = "ready",
                            createdAt = "2026-12-02T09:00:00Z"
                        )
                    )
                )
            ),
            searchQuery = "",
            selectedType = null,
            onSearchQueryChange = {},
            onTypeFilterChange = {},
            onRefresh = {},
            onLoadMore = {},
            onAddSourceClick = {},
            onSourceClick = {}
        )
    }
}
