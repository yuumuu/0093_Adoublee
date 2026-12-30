package com.example.adoublee.ui.shares

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.adoublee.R
import com.example.adoublee.data.dto.CreatedShareResponseDto
import com.example.adoublee.data.dto.ReportDto
import com.example.adoublee.data.dto.ShareDto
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
import com.example.adoublee.util.DateFormatter
import com.example.adoublee.viewmodel.ShareSuccessType
import com.example.adoublee.viewmodel.SharesListData
import com.example.adoublee.viewmodel.UiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharesListScreen(
    uiState: UiState<SharesListData>,
    searchQuery: String,
    selectedStatus: String?,
    availableReports: List<ReportDto>,
    createdShare: CreatedShareResponseDto?,
    isSubmitting: Boolean,
    actionMessage: String?,
    successEvent: ShareSuccessType?,
    preselectedReportId: Long?,
    onPreselectedReportConsumed: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onStatusFilterChange: (String?) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onCreateShare: (reportId: Long, expiresInDays: Int) -> Unit,
    onUpdateShareExpiry: (shareId: Long, expiresInDays: Int) -> Unit,
    onRevokeShare: (shareId: Long) -> Unit,
    onDismissCreatedShare: () -> Unit,
    onActionMessageShown: () -> Unit,
    onSuccessEventShown: () -> Unit,
    onShareExternal: (deepLink: String, token: String) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showCreateDialog by remember { mutableStateOf(false) }
    var dialogInitialReportId by remember { mutableStateOf<Long?>(null) }
    var shareToUpdate by remember { mutableStateOf<ShareDto?>(null) }
    var shareToRevoke by remember { mutableStateOf<ShareDto?>(null) }

    val reportTitles = remember(availableReports) {
        availableReports.associate { it.id to it.title }
    }

    val copiedLinkMsg = stringResource(R.string.share_copied_link)
    val copiedTokenMsg = stringResource(R.string.share_copied_token)
    val updatedMsg = stringResource(R.string.share_updated_feedback)
    val revokedMsg = stringResource(R.string.share_revoked_feedback)

    LaunchedEffect(successEvent) {
        when (successEvent) {
            ShareSuccessType.EXPIRY_UPDATED -> {
                snackbarHostState.showSnackbar(updatedMsg)
                onSuccessEventShown()
            }
            ShareSuccessType.REVOKED -> {
                snackbarHostState.showSnackbar(revokedMsg)
                onSuccessEventShown()
            }
            null -> Unit
        }
    }

    LaunchedEffect(preselectedReportId) {
        if (preselectedReportId != null && preselectedReportId > 0L) {
            dialogInitialReportId = preselectedReportId
            showCreateDialog = true
            onPreselectedReportConsumed()
        }
    }

    LaunchedEffect(createdShare) {
        if (createdShare != null) {
            showCreateDialog = false
            dialogInitialReportId = null
        }
    }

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
                title = { Text(text = stringResource(R.string.shares_title)) },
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
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    dialogInitialReportId = null
                    showCreateDialog = true
                },
                containerColor = HoneyAmber,
                contentColor = NeutralTextPrimaryLight
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.shares_create_btn)
                )
            }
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
                placeholder = stringResource(R.string.shares_search_hint),
                modifier = Modifier.padding(
                    horizontal = dimensionResource(R.dimen.padding_medium),
                    vertical = dimensionResource(R.dimen.padding_xs)
                )
            )

            StatusFilterRow(
                selectedStatus = selectedStatus,
                onStatusFilterChange = onStatusFilterChange
            )

            when (uiState) {
                UiState.Loading -> LoadingView()
                is UiState.Error -> ErrorView(
                    message = uiState.message,
                    onRetry = onRefresh
                )
                UiState.Empty -> EmptyView(
                    title = stringResource(R.string.shares_empty_title),
                    description = stringResource(R.string.shares_empty_desc),
                    actionLabel = stringResource(R.string.shares_create_btn),
                    onActionClick = {
                        dialogInitialReportId = null
                        showCreateDialog = true
                    }
                )
                is UiState.Success -> {
                    val listData = uiState.data
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = dimensionResource(R.dimen.padding_medium),
                            end = dimensionResource(R.dimen.padding_medium),
                            top = dimensionResource(R.dimen.padding_xs),
                            bottom = 88.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_small))
                    ) {
                        items(
                            items = listData.items,
                            key = { it.id }
                        ) { share ->
                            val reportTitle = reportTitles[share.reportId]
                                ?: stringResource(R.string.share_report_fallback, share.reportId)
                            ShareItemCard(
                                share = share,
                                reportTitle = reportTitle,
                                onUpdateExpiryClick = { shareToUpdate = share },
                                onRevokeClick = { shareToRevoke = share }
                            )
                        }
                        item {
                            LoadMoreFooter(
                                hasMore = listData.nextCursor != null,
                                isLoadingMore = listData.isLoadingMore,
                                onLoadMore = onLoadMore
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateShareDialog(
            availableReports = availableReports,
            initialReportId = dialogInitialReportId,
            isSubmitting = isSubmitting,
            onConfirm = { reportId, days -> onCreateShare(reportId, days) },
            onDismiss = {
                showCreateDialog = false
                dialogInitialReportId = null
            }
        )
    }

    if (createdShare != null) {
        OneTimeTokenDialog(
            createdShare = createdShare,
            onCopyLink = { link ->
                copyToClipboard(context, "adoublee_share_link", link)
                scope.launch { snackbarHostState.showSnackbar(copiedLinkMsg) }
            },
            onCopyToken = { token ->
                copyToClipboard(context, "adoublee_share_token", token)
                scope.launch { snackbarHostState.showSnackbar(copiedTokenMsg) }
            },
            onShareExternal = onShareExternal,
            onDismiss = onDismissCreatedShare
        )
    }

    shareToUpdate?.let { target ->
        UpdateShareExpiryDialog(
            isSubmitting = isSubmitting,
            onConfirm = { days ->
                onUpdateShareExpiry(target.id, days)
                shareToUpdate = null
            },
            onDismiss = { shareToUpdate = null }
        )
    }

    shareToRevoke?.let { target ->
        val reportTitle = reportTitles[target.reportId]
            ?: stringResource(R.string.share_report_fallback, target.reportId)
        ConfirmDialog(
            title = stringResource(R.string.share_revoke_title),
            message = stringResource(R.string.share_revoke_message, reportTitle),
            confirmLabel = stringResource(R.string.share_revoke_btn),
            onConfirm = {
                onRevokeShare(target.id)
                shareToRevoke = null
            },
            onDismiss = { shareToRevoke = null }
        )
    }
}

@Composable
private fun StatusFilterRow(
    selectedStatus: String?,
    onStatusFilterChange: (String?) -> Unit
) {
    val filters = listOf(
        null to stringResource(R.string.filter_all),
        ShareDto.STATUS_ACTIVE to stringResource(R.string.shares_filter_active),
        ShareDto.STATUS_EXPIRED to stringResource(R.string.shares_filter_expired),
        ShareDto.STATUS_REVOKED to stringResource(R.string.shares_filter_revoked)
    )
    LazyRow(
        contentPadding = PaddingValues(
            horizontal = dimensionResource(R.dimen.padding_medium),
            vertical = dimensionResource(R.dimen.padding_xs)
        ),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(filters, key = { it.first ?: "all" }) { (statusKey, label) ->
            FilterChip(
                selected = selectedStatus == statusKey,
                onClick = { onStatusFilterChange(statusKey) },
                label = { Text(text = label, maxLines = 1) }
            )
        }
    }
}

@Composable
private fun ShareItemCard(
    share: ShareDto,
    reportTitle: String,
    onUpdateExpiryClick: () -> Unit,
    onRevokeClick: () -> Unit
) {
    val (statusLabel, statusTone) = when (share.statusKey) {
        ShareDto.STATUS_ACTIVE -> stringResource(R.string.share_status_active) to StatusTone.SUCCESS
        ShareDto.STATUS_REVOKED -> stringResource(R.string.share_status_revoked) to StatusTone.ERROR
        else -> stringResource(R.string.share_status_expired) to StatusTone.NEUTRAL
    }

    AdoubleeCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = reportTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )
            StatusBadge(label = statusLabel, tone = statusTone)
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = stringResource(
                R.string.share_expires_label,
                DateFormatter.formatIsoToWib(share.expiresAt)
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (!share.revokedAt.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(
                    R.string.share_revoked_label,
                    DateFormatter.formatIsoToWib(share.revokedAt)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        } else {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(
                    R.string.share_created_label,
                    DateFormatter.formatIsoToWib(share.createdAt)
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onUpdateExpiryClick,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.share_update_expiry_btn),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }
                TextButton(
                    onClick = onRevokeClick,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(
                        text = stringResource(R.string.share_revoke_btn),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
}

@Preview(showBackground = true)
@Composable
private fun SharesListScreenPreview() {
    AdoubleeTheme {
        SharesListScreen(
            uiState = UiState.Success(
                SharesListData(
                    items = listOf(
                        ShareDto(
                            id = 1,
                            reportId = 10,
                            expiresAt = "2026-12-28T10:00:00Z",
                            isActive = true,
                            createdAt = "2026-12-21T10:00:00Z"
                        ),
                        ShareDto(
                            id = 2,
                            reportId = 11,
                            expiresAt = "2026-12-10T10:00:00Z",
                            isActive = false,
                            createdAt = "2026-12-03T10:00:00Z"
                        ),
                        ShareDto(
                            id = 3,
                            reportId = 12,
                            expiresAt = "2026-12-30T10:00:00Z",
                            revokedAt = "2026-12-19T12:00:00Z",
                            isActive = false,
                            createdAt = "2026-12-15T10:00:00Z"
                        )
                    )
                )
            ),
            searchQuery = "",
            selectedStatus = null,
            availableReports = listOf(
                ReportDto(id = 10, analysisId = 1, title = "Laporan Duplikat Email Pelanggan"),
                ReportDto(id = 11, analysisId = 2, title = "Audit Kontak Supplier Q4")
            ),
            createdShare = null,
            isSubmitting = false,
            actionMessage = null,
            successEvent = null,
            preselectedReportId = null,
            onPreselectedReportConsumed = {},
            onSearchQueryChange = {},
            onStatusFilterChange = {},
            onRefresh = {},
            onLoadMore = {},
            onCreateShare = { _, _ -> },
            onUpdateShareExpiry = { _, _ -> },
            onRevokeShare = {},
            onDismissCreatedShare = {},
            onActionMessageShown = {},
            onSuccessEventShown = {},
            onShareExternal = { _, _ -> },
            onBackClick = {}
        )
    }
}
