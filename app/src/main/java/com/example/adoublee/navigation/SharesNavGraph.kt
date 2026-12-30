package com.example.adoublee.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.adoublee.R
import com.example.adoublee.ui.shares.SharesListScreen
import com.example.adoublee.util.ShareHelper
import com.example.adoublee.viewmodel.SharesViewModel

fun NavGraphBuilder.sharesNavGraph(
    navController: NavHostController,
    sharesViewModel: SharesViewModel
) {
    composable(
        route = AdoubleeRoutes.SHARES,
        arguments = listOf(
            navArgument(AdoubleeRoutes.SHARE_ARG_REPORT_ID) {
                type = NavType.LongType
                defaultValue = -1L
            }
        )
    ) { backStackEntry ->
        val argReportId = backStackEntry.arguments
            ?.getLong(AdoubleeRoutes.SHARE_ARG_REPORT_ID) ?: -1L
        var pendingPreselectId by remember(argReportId) {
            mutableStateOf(argReportId.takeIf { it > 0L })
        }

        val context = LocalContext.current
        val chooserTitle = stringResource(R.string.share_chooser_title)

        val listState by sharesViewModel.listState.collectAsStateWithLifecycle()
        val searchQuery by sharesViewModel.searchQuery.collectAsStateWithLifecycle()
        val selectedStatus by sharesViewModel.selectedStatus.collectAsStateWithLifecycle()
        val availableReports by sharesViewModel.availableReports.collectAsStateWithLifecycle()
        val createdShare by sharesViewModel.createdShare.collectAsStateWithLifecycle()
        val isSubmitting by sharesViewModel.isSubmitting.collectAsStateWithLifecycle()
        val actionMessage by sharesViewModel.actionMessage.collectAsStateWithLifecycle()
        val successEvent by sharesViewModel.successEvent.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) {
            sharesViewModel.ensureLoaded()
        }

        SharesListScreen(
            uiState = listState,
            searchQuery = searchQuery,
            selectedStatus = selectedStatus,
            availableReports = availableReports,
            createdShare = createdShare,
            isSubmitting = isSubmitting,
            actionMessage = actionMessage,
            successEvent = successEvent,
            preselectedReportId = pendingPreselectId,
            onPreselectedReportConsumed = { pendingPreselectId = null },
            onSearchQueryChange = sharesViewModel::onSearchQueryChange,
            onStatusFilterChange = sharesViewModel::onStatusFilterChange,
            onRefresh = { sharesViewModel.loadShares() },
            onLoadMore = { sharesViewModel.loadMoreShares() },
            onCreateShare = { reportId, days -> sharesViewModel.createShare(reportId, days) },
            onUpdateShareExpiry = { shareId, days -> sharesViewModel.updateShareExpiry(shareId, days) },
            onRevokeShare = { shareId -> sharesViewModel.revokeShare(shareId) },
            onDismissCreatedShare = { sharesViewModel.dismissCreatedShare() },
            onActionMessageShown = { sharesViewModel.clearActionMessage() },
            onSuccessEventShown = { sharesViewModel.clearSuccessEvent() },
            onShareExternal = { deepLink, token ->
                val message = context.getString(R.string.share_message_template, deepLink, token)
                ShareHelper.sharePlainText(context, message, chooserTitle)
            },
            onBackClick = { navController.popBackStack() }
        )
    }
}
