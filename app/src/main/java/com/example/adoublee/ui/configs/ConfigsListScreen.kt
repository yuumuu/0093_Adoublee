package com.example.adoublee.ui.configs

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import com.example.adoublee.data.dto.ConfigDto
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
import com.example.adoublee.ui.theme.HoneyAmber
import com.example.adoublee.ui.theme.NeutralTextPrimaryLight
import com.example.adoublee.viewmodel.ConfigsListData
import com.example.adoublee.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigsListScreen(
    uiState: UiState<ConfigsListData>,
    searchQuery: String,
    feedbackMessage: String?,
    onFeedbackShown: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onAddConfigClick: () -> Unit,
    onEditConfigClick: (Long) -> Unit,
    onDeleteConfigConfirm: (Long) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var configToDelete by remember { mutableStateOf<ConfigDto?>(null) }

    LaunchedEffect(feedbackMessage) {
        if (!feedbackMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(feedbackMessage)
            onFeedbackShown()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.configs_title)) },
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
                onClick = onAddConfigClick,
                containerColor = HoneyAmber,
                contentColor = NeutralTextPrimaryLight
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.configs_add_btn)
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
                placeholder = stringResource(R.string.configs_search_hint)
            )

            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))

            when (uiState) {
                UiState.Loading -> LoadingView(modifier = Modifier.weight(1f))
                is UiState.Error -> ErrorView(
                    message = uiState.message,
                    onRetry = onRefresh,
                    modifier = Modifier.weight(1f)
                )
                UiState.Empty -> EmptyView(
                    title = stringResource(R.string.configs_empty_title),
                    description = stringResource(R.string.configs_empty_desc),
                    actionLabel = stringResource(R.string.configs_add_btn),
                    onActionClick = onAddConfigClick,
                    modifier = Modifier.weight(1f)
                )
                is UiState.Success -> {
                    val data = uiState.data
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_small))
                    ) {
                        items(data.items, key = { it.id }) { config ->
                            ConfigItemCard(
                                config = config,
                                onEditClick = { onEditConfigClick(config.id) },
                                onDeleteClick = { configToDelete = config }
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

    configToDelete?.let { target ->
        ConfirmDialog(
            title = stringResource(R.string.config_delete_title),
            message = stringResource(R.string.config_delete_message, target.name),
            confirmLabel = stringResource(R.string.btn_delete),
            onConfirm = {
                configToDelete = null
                onDeleteConfigConfirm(target.id)
            },
            onDismiss = { configToDelete = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConfigItemCard(
    config: ConfigDto,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    AdoubleeCard(onClick = onEditClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = config.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        R.string.config_columns_label,
                        config.keyColumns.joinToString(", ")
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onEditClick) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = stringResource(R.string.config_edit)
                )
            }
            IconButton(onClick = onDeleteClick) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = stringResource(R.string.config_delete)
                )
            }
        }

        if (config.normalizeCase || config.normalizeTrim) {
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (config.normalizeCase) {
                    StatusBadge(
                        label = stringResource(R.string.config_badge_case),
                        tone = StatusTone.NEUTRAL
                    )
                }
                if (config.normalizeTrim) {
                    StatusBadge(
                        label = stringResource(R.string.config_badge_trim),
                        tone = StatusTone.NEUTRAL
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ConfigsListScreenPreview() {
    AdoubleeTheme {
        ConfigsListScreen(
            uiState = UiState.Success(
                ConfigsListData(
                    items = listOf(
                        ConfigDto(
                            id = 1,
                            name = "Cek Email Duplikat",
                            keyColumns = listOf("email", "nama"),
                            normalizeCase = true,
                            normalizeTrim = true
                        )
                    )
                )
            ),
            searchQuery = "",
            feedbackMessage = null,
            onFeedbackShown = {},
            onSearchQueryChange = {},
            onRefresh = {},
            onLoadMore = {},
            onAddConfigClick = {},
            onEditConfigClick = {},
            onDeleteConfigConfirm = {},
            onBackClick = {}
        )
    }
}
