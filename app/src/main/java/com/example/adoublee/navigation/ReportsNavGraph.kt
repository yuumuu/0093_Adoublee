package com.example.adoublee.navigation

import android.widget.Toast
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.adoublee.R
import com.example.adoublee.ui.reports.OfflineCsvViewerScreen
import com.example.adoublee.ui.reports.ReportDetailScreen
import com.example.adoublee.ui.reports.ReportsListScreen
import com.example.adoublee.util.ShareHelper
import com.example.adoublee.viewmodel.ReportsViewModel
import com.example.adoublee.viewmodel.UiState

fun NavGraphBuilder.reportsNavGraph(
    navController: NavHostController,
    reportsViewModel: ReportsViewModel,
    onShareReportLink: (Long) -> Unit
) {
    composable(route = AdoubleeRoutes.REPORTS) {
        LaunchedEffect(Unit) {
            reportsViewModel.ensureLoaded()
        }
        val listState by reportsViewModel.listState.collectAsStateWithLifecycle()
        val searchQuery by reportsViewModel.searchQuery.collectAsStateWithLifecycle()
        val exportedFiles by reportsViewModel.exportedFiles.collectAsStateWithLifecycle()

        ReportsListScreen(
            uiState = listState,
            searchQuery = searchQuery,
            offlineExportCount = exportedFiles.size,
            onSearchQueryChange = reportsViewModel::onSearchQueryChange,
            onRefresh = { reportsViewModel.loadReports() },
            onLoadMore = { reportsViewModel.loadMoreReports() },
            onReportClick = { reportId ->
                navController.navigate(AdoubleeRoutes.reportDetail(reportId))
            },
            onOfflineExportsClick = {
                reportsViewModel.loadLocalExports()
                navController.navigate(AdoubleeRoutes.OFFLINE_EXPORTS)
            }
        )
    }

    composable(route = AdoubleeRoutes.OFFLINE_EXPORTS) {
        val context = LocalContext.current
        val chooserTitle = stringResource(R.string.report_share_csv_chooser)
        val exportedFiles by reportsViewModel.exportedFiles.collectAsStateWithLifecycle()
        val offlinePreviewState by reportsViewModel.offlinePreviewState.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) {
            reportsViewModel.loadLocalExports()
        }

        OfflineCsvViewerScreen(
            exportedFiles = exportedFiles,
            previewState = offlinePreviewState,
            onOpenPreview = { fileName -> reportsViewModel.openLocalCsvPreview(fileName) },
            onDismissPreview = { reportsViewModel.closeLocalCsvPreview() },
            onShareFile = { fileName ->
                reportsViewModel.getLocalExportFile(fileName)?.let { file ->
                    ShareHelper.shareCsvFile(context, file, chooserTitle)
                }
            },
            onDeleteFile = { fileName -> reportsViewModel.deleteLocalExport(fileName) },
            onBackClick = {
                reportsViewModel.closeLocalCsvPreview()
                navController.popBackStack()
            }
        )
    }

    composable(
        route = AdoubleeRoutes.REPORT_DETAIL,
        arguments = listOf(
            navArgument(AdoubleeRoutes.REPORT_ARG_ID) {
                type = NavType.LongType
            }
        )
    ) { backStackEntry ->
        val reportId = backStackEntry.arguments
            ?.getLong(AdoubleeRoutes.REPORT_ARG_ID) ?: return@composable
        val context = LocalContext.current
        val chooserTitle = stringResource(R.string.report_share_csv_chooser)

        val detailState by reportsViewModel.detailState.collectAsStateWithLifecycle()
        val isExporting by reportsViewModel.isExporting.collectAsStateWithLifecycle()
        val lastExportedFile by reportsViewModel.lastExportedFile.collectAsStateWithLifecycle()
        val exportError by reportsViewModel.exportError.collectAsStateWithLifecycle()
        val actionState by reportsViewModel.actionState.collectAsStateWithLifecycle()
        val deleteState by reportsViewModel.deleteState.collectAsStateWithLifecycle()

        LaunchedEffect(reportId) {
            reportsViewModel.clearActionState()
            reportsViewModel.clearDeleteState()
            reportsViewModel.clearExportEvent()
            reportsViewModel.loadReportDetail(reportId)
        }

        LaunchedEffect(lastExportedFile) {
            val exported = lastExportedFile ?: return@LaunchedEffect
            Toast.makeText(
                context,
                context.getString(R.string.report_export_success, exported.fileName),
                Toast.LENGTH_SHORT
            ).show()
            reportsViewModel.getLocalExportFile(exported.fileName)?.let { file ->
                ShareHelper.shareCsvFile(context, file, chooserTitle)
            }
            reportsViewModel.clearExportEvent()
        }

        LaunchedEffect(deleteState) {
            if (deleteState is UiState.Success) {
                reportsViewModel.clearDeleteState()
                reportsViewModel.loadReports()
                navController.popBackStack()
            }
        }

        val feedbackMessage = exportError
            ?: (actionState as? UiState.Error)?.message
            ?: (deleteState as? UiState.Error)?.message

        ReportDetailScreen(
            uiState = detailState,
            isExporting = isExporting,
            feedbackMessage = feedbackMessage,
            onFeedbackShown = {
                reportsViewModel.clearExportEvent()
                reportsViewModel.clearActionState()
                reportsViewModel.clearDeleteState()
            },
            onRetry = { reportsViewModel.loadReportDetail(reportId) },
            onLoadMoreGroups = { reportsViewModel.loadMoreGroups(reportId) },
            onEditSubmit = { title, notes ->
                reportsViewModel.updateReport(reportId, title, notes)
            },
            onDeleteConfirm = { reportsViewModel.deleteReport(reportId) },
            onExportCsvClick = { id, title ->
                reportsViewModel.exportReportCsv(id, title)
            },
            onShareLinkClick = { id -> onShareReportLink(id) },
            onBackClick = {
                reportsViewModel.loadReports()
                navController.popBackStack()
            }
        )
    }
}
