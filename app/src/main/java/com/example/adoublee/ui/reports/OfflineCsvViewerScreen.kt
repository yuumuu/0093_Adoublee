package com.example.adoublee.ui.reports

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.adoublee.R
import com.example.adoublee.data.storage.ExportedCsvFile
import com.example.adoublee.ui.components.AdoubleeCard
import com.example.adoublee.ui.components.ConfirmDialog
import com.example.adoublee.ui.components.EmptyView
import com.example.adoublee.ui.theme.AdoubleeTheme
import com.example.adoublee.ui.theme.TabularNumberStyle
import com.example.adoublee.util.DateFormatter
import com.example.adoublee.util.FileHelper
import com.example.adoublee.viewmodel.OfflineCsvPreviewState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineCsvViewerScreen(
    exportedFiles: List<ExportedCsvFile>,
    previewState: OfflineCsvPreviewState?,
    onOpenPreview: (String) -> Unit,
    onDismissPreview: () -> Unit,
    onShareFile: (String) -> Unit,
    onDeleteFile: (String) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var fileToDelete by remember { mutableStateOf<ExportedCsvFile?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.offline_exports_title)) },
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
                .padding(horizontal = dimensionResource(R.dimen.padding_medium))
        ) {
            Text(
                text = stringResource(R.string.offline_exports_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_medium)))

            if (exportedFiles.isEmpty()) {
                EmptyView(
                    title = stringResource(R.string.offline_exports_empty_title),
                    description = stringResource(R.string.offline_exports_empty_desc),
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_small))
                ) {
                    items(exportedFiles, key = { it.fileName }) { file ->
                        ExportedCsvCard(
                            file = file,
                            onReadClick = { onOpenPreview(file.fileName) },
                            onShareClick = { onShareFile(file.fileName) },
                            onDeleteClick = { fileToDelete = file }
                        )
                    }
                }
            }
        }
    }

    previewState?.let { state ->
        CsvPreviewDialog(
            previewState = state,
            onDismiss = onDismissPreview
        )
    }

    fileToDelete?.let { target ->
        ConfirmDialog(
            title = stringResource(R.string.offline_exports_delete_title),
            message = stringResource(R.string.offline_exports_delete_message, target.fileName),
            confirmLabel = stringResource(R.string.btn_delete),
            onConfirm = {
                fileToDelete = null
                onDeleteFile(target.fileName)
            },
            onDismiss = { fileToDelete = null }
        )
    }
}

@Composable
private fun ExportedCsvCard(
    file: ExportedCsvFile,
    onReadClick: () -> Unit,
    onShareClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val dateText = remember(file.lastModifiedMillis) {
        DateFormatter.formatEpochMillisToWib(file.lastModifiedMillis)
    }

    AdoubleeCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Description,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.fileName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${FileHelper.formatFileSize(file.sizeBytes)} · $dateText",
                    style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onReadClick,
                modifier = Modifier.weight(1f)
            ) {
                Text(text = stringResource(R.string.offline_exports_read_btn))
            }
            IconButton(onClick = onShareClick) {
                Icon(
                    imageVector = Icons.Outlined.Share,
                    contentDescription = stringResource(R.string.offline_exports_share_btn)
                )
            }
            IconButton(onClick = onDeleteClick) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = stringResource(R.string.btn_delete)
                )
            }
        }
    }
}

@Composable
private fun CsvPreviewDialog(
    previewState: OfflineCsvPreviewState,
    onDismiss: () -> Unit
) {
    val horizontalScrollState = rememberScrollState()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = previewState.fileName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            when {
                previewState.isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                previewState.rows.isEmpty() -> {
                    Text(
                        text = stringResource(R.string.offline_exports_preview_empty),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .horizontalScroll(horizontalScrollState),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(previewState.rows) { index, cols ->
                            Column {
                                Text(
                                    text = cols.joinToString(" | "),
                                    style = MaterialTheme.typography.bodyMedium.merge(TabularNumberStyle),
                                    softWrap = false,
                                    fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Normal,
                                    color = if (index == 0) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(top = 6.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.offline_exports_close_btn))
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
private fun OfflineCsvViewerScreenPreview() {
    AdoubleeTheme {
        OfflineCsvViewerScreen(
            exportedFiles = listOf(
                ExportedCsvFile(
                    fileName = "laporan_1_cek_email.csv",
                    sizeBytes = 4096L,
                    lastModifiedMillis = 1765500000000L
                )
            ),
            previewState = null,
            onOpenPreview = {},
            onDismissPreview = {},
            onShareFile = {},
            onDeleteFile = {},
            onBackClick = {}
        )
    }
}
