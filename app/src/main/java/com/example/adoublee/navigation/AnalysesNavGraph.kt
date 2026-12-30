package com.example.adoublee.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.adoublee.ui.analyses.AnalysesListScreen
import com.example.adoublee.ui.analyses.AnalysisDetailScreen
import com.example.adoublee.ui.analyses.NewAnalysisScreen
import com.example.adoublee.viewmodel.AnalysesViewModel
import com.example.adoublee.viewmodel.UiState

fun NavGraphBuilder.analysesNavGraph(
    navController: NavHostController,
    analysesViewModel: AnalysesViewModel,
    onAddSourceClick: () -> Unit,
    onAddConfigClick: () -> Unit,
    onOpenReportForAnalysis: (Long) -> Unit
) {
    composable(route = AdoubleeRoutes.ANALYSES) {
        LaunchedEffect(Unit) {
            analysesViewModel.ensureLoaded()
        }
        val listState by analysesViewModel.listState.collectAsStateWithLifecycle()
        val selectedStatus by analysesViewModel.selectedStatus.collectAsStateWithLifecycle()

        AnalysesListScreen(
            uiState = listState,
            selectedStatus = selectedStatus,
            onStatusFilterChange = analysesViewModel::onStatusFilterChange,
            onRefresh = { analysesViewModel.loadAnalyses() },
            onLoadMore = { analysesViewModel.loadMoreAnalyses() },
            onNewAnalysisClick = {
                analysesViewModel.clearActionState()
                navController.navigate(AdoubleeRoutes.analysisCreate())
            },
            onAnalysisClick = { id ->
                navController.navigate(AdoubleeRoutes.analysisDetail(id))
            }
        )
    }

    composable(
        route = AdoubleeRoutes.ANALYSIS_CREATE,
        arguments = listOf(
            navArgument(AdoubleeRoutes.ANALYSIS_ARG_SOURCE_ID) {
                type = NavType.LongType
                defaultValue = -1L
            }
        )
    ) { backStackEntry ->
        val rawSourceId = backStackEntry.arguments
            ?.getLong(AdoubleeRoutes.ANALYSIS_ARG_SOURCE_ID) ?: -1L
        val availableSources by analysesViewModel.availableSources.collectAsStateWithLifecycle()
        val availableConfigs by analysesViewModel.availableConfigs.collectAsStateWithLifecycle()
        val actionState by analysesViewModel.actionState.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) {
            analysesViewModel.clearActionState()
            analysesViewModel.loadFormOptions()
        }

        LaunchedEffect(actionState) {
            if (actionState is UiState.Success) {
                val created = (actionState as UiState.Success).data
                analysesViewModel.clearActionState()
                analysesViewModel.loadAnalyses()
                navController.navigate(AdoubleeRoutes.analysisDetail(created.id)) {
                    popUpTo(AdoubleeRoutes.ANALYSIS_CREATE) { inclusive = true }
                }
            }
        }

        NewAnalysisScreen(
            availableSources = availableSources,
            availableConfigs = availableConfigs,
            preselectedSourceId = rawSourceId.takeIf { it > 0L },
            isLoading = actionState is UiState.Loading,
            errorMessage = (actionState as? UiState.Error)?.message,
            onStartAnalysis = { sourceId, configId, context ->
                analysesViewModel.createAnalysis(
                    sourceId = sourceId,
                    configId = configId,
                    context = context
                )
            },
            onAddSourceClick = onAddSourceClick,
            onAddConfigClick = onAddConfigClick,
            onBackClick = {
                analysesViewModel.clearActionState()
                navController.popBackStack()
            }
        )
    }

    composable(
        route = AdoubleeRoutes.ANALYSIS_DETAIL,
        arguments = listOf(
            navArgument(AdoubleeRoutes.ANALYSIS_ARG_ID) {
                type = NavType.LongType
            }
        )
    ) { backStackEntry ->
        val analysisId = backStackEntry.arguments
            ?.getLong(AdoubleeRoutes.ANALYSIS_ARG_ID) ?: return@composable
        val detailState by analysesViewModel.detailState.collectAsStateWithLifecycle()
        val availableConfigs by analysesViewModel.availableConfigs.collectAsStateWithLifecycle()
        val isPolling by analysesViewModel.isPolling.collectAsStateWithLifecycle()
        val actionState by analysesViewModel.actionState.collectAsStateWithLifecycle()
        val deleteState by analysesViewModel.deleteState.collectAsStateWithLifecycle()

        LaunchedEffect(analysisId) {
            analysesViewModel.clearActionState()
            analysesViewModel.clearDeleteState()
            analysesViewModel.loadFormOptions()
        }

        LaunchedEffect(deleteState) {
            if (deleteState is UiState.Success) {
                analysesViewModel.clearDeleteState()
                analysesViewModel.loadAnalyses()
                navController.popBackStack()
            }
        }

        val feedbackMessage = (actionState as? UiState.Error)?.message
            ?: (deleteState as? UiState.Error)?.message

        AnalysisDetailScreen(
            analysisId = analysisId,
            uiState = detailState,
            availableConfigs = availableConfigs,
            isPolling = isPolling,
            isActionLoading = actionState is UiState.Loading,
            feedbackMessage = feedbackMessage,
            onFeedbackShown = {
                analysesViewModel.clearActionState()
                analysesViewModel.clearDeleteState()
            },
            onStartPolling = { analysesViewModel.startPolling(analysisId) },
            onStopPolling = { analysesViewModel.stopPolling() },
            onRetryClick = { analysesViewModel.retryAnalysis(analysisId) },
            onUpdateSubmit = { label, configId ->
                analysesViewModel.updateAnalysis(analysisId, label, configId)
            },
            onDeleteConfirm = { analysesViewModel.deleteAnalysis(analysisId) },
            onOpenReportClick = { id -> onOpenReportForAnalysis(id) },
            onBackClick = {
                analysesViewModel.stopPolling()
                analysesViewModel.loadAnalyses()
                navController.popBackStack()
            }
        )
    }
}
