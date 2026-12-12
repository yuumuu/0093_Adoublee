package com.example.adoublee.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.adoublee.R
import com.example.adoublee.data.dto.ReportDto
import com.example.adoublee.data.dto.SourceDto
import com.example.adoublee.ui.components.AdoubleeCard
import com.example.adoublee.ui.components.EmptyView
import com.example.adoublee.ui.components.ErrorView
import com.example.adoublee.ui.components.LoadingView
import com.example.adoublee.ui.components.PrimaryButton
import com.example.adoublee.ui.components.StatusBadge
import com.example.adoublee.ui.components.StatusTone
import com.example.adoublee.ui.theme.AdoubleeTheme
import com.example.adoublee.ui.theme.TabularNumberStyle
import com.example.adoublee.util.DateFormatter
import com.example.adoublee.viewmodel.HomeData
import com.example.adoublee.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    userName: String,
    uiState: UiState<HomeData>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onNewAnalysisClick: () -> Unit,
    onAddSourceClick: () -> Unit,
    onSourceClick: (Long) -> Unit,
    onReportClick: (Long) -> Unit,
    onSeeAllSourcesClick: () -> Unit,
    onSeeAllReportsClick: () -> Unit,
    onConfigsClick: () -> Unit,
    onSharesClick: () -> Unit,
    onHistoryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.adoublee_logo),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Text(
                            text = stringResource(R.string.home_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                actions = {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(end = 16.dp)
                                .size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        IconButton(onClick = onRefresh) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = stringResource(R.string.label_refresh)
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
                onRetry = onRefresh,
                modifier = Modifier.padding(innerPadding)
            )
            UiState.Empty -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(dimensionResource(R.dimen.padding_medium))
                ) {
                    HomeGreetingCard(
                        userName = userName,
                        onNewAnalysisClick = onNewAnalysisClick,
                        onAddSourceClick = onAddSourceClick
                    )
                    Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_medium)))
                    QuickMenuRow(
                        onConfigsClick = onConfigsClick,
                        onSharesClick = onSharesClick,
                        onHistoryClick = onHistoryClick
                    )
                    EmptyView(
                        title = stringResource(R.string.home_empty_title),
                        description = stringResource(R.string.home_empty_desc),
                        actionLabel = stringResource(R.string.home_btn_add_source),
                        onActionClick = onAddSourceClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            is UiState.Success -> {
                val data = uiState.data
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(dimensionResource(R.dimen.padding_medium)),
                    verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_small))
                ) {
                    item {
                        HomeGreetingCard(
                            userName = userName,
                            onNewAnalysisClick = onNewAnalysisClick,
                            onAddSourceClick = onAddSourceClick
                        )
                    }

                    item {
                        Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_xs)))
                        QuickMenuRow(
                            onConfigsClick = onConfigsClick,
                            onSharesClick = onSharesClick,
                            onHistoryClick = onHistoryClick
                        )
                    }

                    item {
                        SectionHeader(
                            title = stringResource(R.string.home_recent_sources),
                            onSeeAllClick = onSeeAllSourcesClick
                        )
                    }

                    if (data.recentSources.isEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.home_empty_sources),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    } else {
                        items(data.recentSources, key = { "src_${it.id}" }) { source ->
                            RecentSourceCard(
                                source = source,
                                onClick = { onSourceClick(source.id) }
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_xs)))
                        SectionHeader(
                            title = stringResource(R.string.home_recent_reports),
                            onSeeAllClick = onSeeAllReportsClick
                        )
                    }

                    if (data.recentReports.isEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.home_empty_reports),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    } else {
                        items(data.recentReports, key = { "rep_${it.id}" }) { report ->
                            RecentReportCard(
                                report = report,
                                onClick = { onReportClick(report.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeGreetingCard(
    userName: String,
    onNewAnalysisClick: () -> Unit,
    onAddSourceClick: () -> Unit
) {
    AdoubleeCard {
        Text(
            text = if (userName.isNotBlank()) {
                stringResource(R.string.home_greeting, userName)
            } else {
                stringResource(R.string.home_greeting_default)
            },
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_xs)))
        Text(
            text = stringResource(R.string.home_greeting_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_medium)))
        PrimaryButton(
            text = stringResource(R.string.home_btn_new_analysis),
            onClick = onNewAnalysisClick
        )
        Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))
        OutlinedButton(
            onClick = onAddSourceClick,
            shape = RoundedCornerShape(dimensionResource(R.dimen.radius_medium)),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(dimensionResource(R.dimen.button_height))
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(text = stringResource(R.string.home_btn_add_source))
        }
    }
}

@Composable
private fun QuickMenuRow(
    onConfigsClick: () -> Unit,
    onSharesClick: () -> Unit,
    onHistoryClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_small))
    ) {
        QuickMenuTile(
            label = stringResource(R.string.home_menu_configs),
            icon = Icons.Outlined.Tune,
            useAmberAccent = false,
            onClick = onConfigsClick,
            modifier = Modifier.weight(1f)
        )
        QuickMenuTile(
            label = stringResource(R.string.home_menu_shares),
            icon = Icons.Outlined.Share,
            useAmberAccent = true,
            onClick = onSharesClick,
            modifier = Modifier.weight(1f)
        )
        QuickMenuTile(
            label = stringResource(R.string.home_menu_history),
            icon = Icons.Outlined.History,
            useAmberAccent = false,
            onClick = onHistoryClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickMenuTile(
    label: String,
    icon: ImageVector,
    useAmberAccent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (useAmberAccent) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val fgColor = if (useAmberAccent) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    AdoubleeCard(
        onClick = onClick,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(bgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    onSeeAllClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        TextButton(
            onClick = onSeeAllClick,
            colors = ButtonDefaults.textButtonColors(
                contentColor = MaterialTheme.colorScheme.tertiary
            )
        ) {
            Text(text = stringResource(R.string.home_see_all))
        }
    }
}

@Composable
private fun RecentSourceCard(
    source: SourceDto,
    onClick: () -> Unit
) {
    val isFile = source.type == "file"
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
                Text(
                    text = stringResource(
                        R.string.source_rows_cols,
                        source.rowCount,
                        source.columns.size
                    ),
                    style = MaterialTheme.typography.bodyMedium.merge(TabularNumberStyle),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusBadge(
                label = stringResource(if (isFile) R.string.source_type_file else R.string.source_type_link),
                tone = StatusTone.NEUTRAL
            )
        }
    }
}

@Composable
private fun RecentReportCard(
    report: ReportDto,
    onClick: () -> Unit
) {
    AdoubleeCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = report.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(
                        R.string.home_report_summary_counts,
                        report.duplicateGroupCount,
                        report.affectedRowCount
                    ),
                    style = MaterialTheme.typography.bodyMedium.merge(TabularNumberStyle),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = DateFormatter.formatShortDate(report.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    AdoubleeTheme {
        HomeScreen(
            userName = "Rina",
            uiState = UiState.Success(
                HomeData(
                    recentSources = listOf(
                        SourceDto(
                            id = 1,
                            type = "file",
                            name = "Data Pelanggan November",
                            columns = listOf("id", "nama", "email"),
                            rowCount = 450,
                            status = "ready"
                        )
                    ),
                    recentReports = listOf(
                        ReportDto(
                            id = 1,
                            analysisId = 1,
                            title = "Cek Email Duplikat",
                            duplicateGroupCount = 4,
                            affectedRowCount = 9,
                            createdAt = "2026-12-01T10:00:00Z"
                        )
                    )
                )
            ),
            isRefreshing = false,
            onRefresh = {},
            onNewAnalysisClick = {},
            onAddSourceClick = {},
            onSourceClick = {},
            onReportClick = {},
            onSeeAllSourcesClick = {},
            onSeeAllReportsClick = {},
            onConfigsClick = {},
            onSharesClick = {},
            onHistoryClick = {}
        )
    }
}
