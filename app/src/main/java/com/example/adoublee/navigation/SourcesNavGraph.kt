package com.example.adoublee.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.adoublee.ui.sources.AddSourceScreen
import com.example.adoublee.ui.sources.SourceDetailScreen
import com.example.adoublee.ui.sources.SourcesListScreen
import com.example.adoublee.viewmodel.ConfigsViewModel
import com.example.adoublee.viewmodel.SourcesViewModel
import com.example.adoublee.viewmodel.UiState

fun NavGraphBuilder.sourcesNavGraph(
    navController: NavHostController,
    sourcesViewModel: SourcesViewModel,
    configsViewModel: ConfigsViewModel,
    onNavigateToNewAnalysis: (Long) -> Unit
) {
    composable(route = AdoubleeRoutes.SOURCES) {
        LaunchedEffect(Unit) {
            sourcesViewModel.ensureLoaded()
        }
        val listState by sourcesViewModel.listState.collectAsStateWithLifecycle()
        val searchQuery by sourcesViewModel.searchQuery.collectAsStateWithLifecycle()
        val selectedType by sourcesViewModel.selectedType.collectAsStateWithLifecycle()

        SourcesListScreen(
            uiState = listState,
            searchQuery = searchQuery,
            selectedType = selectedType,
            onSearchQueryChange = sourcesViewModel::onSearchQueryChange,
            onTypeFilterChange = sourcesViewModel::onTypeFilterChange,
            onRefresh = { sourcesViewModel.loadSources() },
            onLoadMore = { sourcesViewModel.loadMoreSources() },
            onAddSourceClick = {
                sourcesViewModel.clearActionState()
                navController.navigate(AdoubleeRoutes.ADD_SOURCE)
            },
            onSourceClick = { id -> navController.navigate(AdoubleeRoutes.sourceDetail(id)) }
        )
    }

    composable(route = AdoubleeRoutes.ADD_SOURCE) {
        val actionState by sourcesViewModel.actionState.collectAsStateWithLifecycle()

        LaunchedEffect(actionState) {
            if (actionState is UiState.Success) {
                val created = (actionState as UiState.Success).data
                sourcesViewModel.clearActionState()
                sourcesViewModel.loadSources()
                navController.navigate(AdoubleeRoutes.sourceDetail(created.id)) {
                    popUpTo(AdoubleeRoutes.ADD_SOURCE) { inclusive = true }
                }
            }
        }

        AddSourceScreen(
            isLoading = actionState is UiState.Loading,
            errorMessage = (actionState as? UiState.Error)?.message,
            onUploadFile = sourcesViewModel::uploadFile,
            onCreateLink = sourcesViewModel::createLink,
            onBackClick = {
                sourcesViewModel.clearActionState()
                navController.popBackStack()
            }
        )
    }

    composable(
        route = AdoubleeRoutes.SOURCE_DETAIL,
        arguments = listOf(
            navArgument(AdoubleeRoutes.SOURCE_DETAIL_ARG_ID) {
                type = NavType.LongType
            }
        )
    ) { backStackEntry ->
        val sourceId = backStackEntry.arguments
            ?.getLong(AdoubleeRoutes.SOURCE_DETAIL_ARG_ID) ?: return@composable
        val detailState by sourcesViewModel.detailState.collectAsStateWithLifecycle()
        val actionState by sourcesViewModel.actionState.collectAsStateWithLifecycle()
        val deleteState by sourcesViewModel.deleteState.collectAsStateWithLifecycle()

        LaunchedEffect(sourceId) {
            sourcesViewModel.clearActionState()
            sourcesViewModel.clearDeleteState()
            sourcesViewModel.loadSourceDetail(sourceId)
        }

        LaunchedEffect(deleteState) {
            if (deleteState is UiState.Success) {
                sourcesViewModel.clearDeleteState()
                sourcesViewModel.loadSources()
                navController.popBackStack()
            }
        }

        val feedbackMessage = (actionState as? UiState.Error)?.message
            ?: (deleteState as? UiState.Error)?.message

        SourceDetailScreen(
            uiState = detailState,
            feedbackMessage = feedbackMessage,
            onFeedbackShown = {
                sourcesViewModel.clearActionState()
                sourcesViewModel.clearDeleteState()
            },
            onRetry = { sourcesViewModel.loadSourceDetail(sourceId) },
            onRenameSubmit = { newName ->
                sourcesViewModel.renameSource(sourceId, newName)
            },
            onDeleteConfirm = { sourcesViewModel.deleteSource(sourceId) },
            onStartAnalysisClick = { id -> onNavigateToNewAnalysis(id) },
            onCreateConfigClick = { id ->
                configsViewModel.prepareCreate()
                navController.navigate(AdoubleeRoutes.configCreate(id))
            },
            onBackClick = {
                sourcesViewModel.loadSources()
                navController.popBackStack()
            }
        )
    }
}
