package com.example.adoublee.ui.guest

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.adoublee.R
import com.example.adoublee.data.dto.PublicShareDto
import com.example.adoublee.data.dto.ReportGroupDto
import com.example.adoublee.ui.components.AdoubleeCard
import com.example.adoublee.ui.components.ErrorView
import com.example.adoublee.ui.components.LoadMoreFooter
import com.example.adoublee.ui.components.LoadingView
import com.example.adoublee.ui.components.StatusBadge
import com.example.adoublee.ui.components.StatusTone
import com.example.adoublee.ui.theme.AdoubleeTheme
import com.example.adoublee.ui.theme.TabularNumberStyle
import com.example.adoublee.viewmodel.PublicShareData
import com.example.adoublee.viewmodel.PublicShareUiState

/**
 * Penampil laporan hanya-baca untuk Tamu (tanpa login).
 * Sengaja TIDAK menyediakan tombol ubah, hapus, ekspor CSV, atau buat tautan bagikan.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuestReportScreen(
    uiState: PublicShareUiState,
    onRetry: () -> Unit,
    onLoadMoreGroups: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.guest_report_title)) },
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
        when (uiState) {
            PublicShareUiState.Loading -> LoadingView(modifier = Modifier.padding(innerPadding))

            PublicShareUiState.NotAvailable -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(dimensionResource(R.dimen.padding_large)),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.guest_not_available_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_medium)))
                    OutlinedButton(
                        onClick = onBackClick,
                        shape = RoundedCornerShape(dimensionResource(R.dimen.radius_medium))
                    ) {
                        Text(text = stringResource(R.string.guest_not_available_btn))
                    }
                }
            }

            is PublicShareUiState.Error -> ErrorView(
                message = uiState.message,
                onRetry = onRetry,
                modifier = Modifier.padding(innerPadding)
            )

            is PublicShareUiState.Success -> {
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
                        StatusBadge(
                            label = stringResource(R.string.guest_readonly_badge),
                            tone = StatusTone.NEUTRAL
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = report.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_small))
                        ) {
                            GuestMetricTile(
                                label = stringResource(R.string.report_metric_groups),
                                value = report.duplicateGroupCount.toString(),
                                modifier = Modifier.weight(1f)
                            )
                            GuestMetricTile(
                                label = stringResource(R.string.report_metric_rows),
                                value = report.affectedRowCount.toString(),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        AdoubleeCard {
                            Text(
                                text = stringResource(R.string.guest_summary_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            if (!report.summary.isNullOrBlank()) {
                                Text(
                                    text = report.summary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (report.aiGenerated != false) {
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
                                }
                            } else {
                                Text(
                                    text = stringResource(R.string.guest_summary_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (!report.notes.isNullOrBlank()) {
                        item {
                            AdoubleeCard {
                                Text(
                                    text = stringResource(R.string.guest_notes_title),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = report.notes,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_xs)))
                        Text(
                            text = stringResource(R.string.guest_groups_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    if (data.groups.isEmpty()) {
                        item {
                            AdoubleeCard {
                                Text(
                                    text = stringResource(R.string.guest_groups_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(
                            items = data.groups,
                            key = { if (it.id != 0L) "g_${it.id}" else "gk_${it.keyValue}_${it.rowCount}" }
                        ) { group ->
                            GuestDuplicateGroupCard(group = group)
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
}

@Composable
private fun GuestMetricTile(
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
private fun GuestDuplicateGroupCard(group: ReportGroupDto) {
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

@Preview(showBackground = true)
@Composable
private fun GuestReportScreenSuccessPreview() {
    AdoubleeTheme {
        GuestReportScreen(
            uiState = PublicShareUiState.Success(
                PublicShareData(
                    report = PublicShareDto(
                        title = "Laporan Email Pelanggan",
                        summary = "Ditemukan 1 kelompok duplikat pada kolom email.",
                        aiGenerated = true,
                        duplicateGroupCount = 1,
                        affectedRowCount = 3,
                        notes = "Mohon diperiksa oleh tim data."
                    ),
                    groups = listOf(
                        ReportGroupDto(id = 1L, keyValue = "budi@example.com", rowNumbers = listOf(2, 5, 9), rowCount = 3)
                    )
                )
            ),
            onRetry = {},
            onLoadMoreGroups = {},
            onBackClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun GuestReportScreenNotAvailablePreview() {
    AdoubleeTheme {
        GuestReportScreen(
            uiState = PublicShareUiState.NotAvailable,
            onRetry = {},
            onLoadMoreGroups = {},
            onBackClick = {}
        )
    }
}
