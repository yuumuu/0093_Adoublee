package com.example.adoublee.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.adoublee.ui.configs.ConfigFormScreen
import com.example.adoublee.ui.configs.ConfigsListScreen
import com.example.adoublee.viewmodel.ConfigsViewModel
import com.example.adoublee.viewmodel.UiState

fun NavGraphBuilder.configsNavGraph(
    navController: NavHostController,
    configsViewModel: ConfigsViewModel
) {
    composable(route = AdoubleeRoutes.CONFIGS) {
        LaunchedEffect(Unit) {
            configsViewModel.ensureLoaded()
        }
        val listState by configsViewModel.listState.collectAsStateWithLifecycle()
        val searchQuery by configsViewModel.searchQuery.collectAsStateWithLifecycle()
        val deleteState by configsViewModel.deleteState.collectAsStateWithLifecycle()

        LaunchedEffect(deleteState) {
            if (deleteState is UiState.Success) {
                configsViewModel.clearDeleteState()
                configsViewModel.loadConfigs()
            }
        }

        ConfigsListScreen(
            uiState = listState,
            searchQuery = searchQuery,
            feedbackMessage = (deleteState as? UiState.Error)?.message,
            onFeedbackShown = { configsViewModel.clearDeleteState() },
            onSearchQueryChange = configsViewModel::onSearchQueryChange,
            onRefresh = { configsViewModel.loadConfigs() },
            onLoadMore = { configsViewModel.loadMoreConfigs() },
            onAddConfigClick = {
                configsViewModel.prepareCreate()
                navController.navigate(AdoubleeRoutes.configCreate())
            },
            onEditConfigClick = { configId ->
                configsViewModel.prepareEdit(configId)
                navController.navigate(AdoubleeRoutes.configEdit(configId))
            },
            onDeleteConfigConfirm = { configId ->
                configsViewModel.deleteConfig(configId)
            },
            onBackClick = { navController.popBackStack() }
        )
    }

    composable(
        route = AdoubleeRoutes.CONFIG_CREATE,
        arguments = listOf(
            navArgument(AdoubleeRoutes.CONFIG_ARG_SOURCE_ID) {
                type = NavType.LongType
                defaultValue = -1L
            }
        )
    ) { backStackEntry ->
        val rawSourceId = backStackEntry.arguments
            ?.getLong(AdoubleeRoutes.CONFIG_ARG_SOURCE_ID) ?: -1L
        val availableSources by configsViewModel.availableSources.collectAsStateWithLifecycle()
        val saveState by configsViewModel.saveState.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) {
            configsViewModel.prepareCreate()
        }

        LaunchedEffect(saveState) {
            if (saveState is UiState.Success) {
                configsViewModel.clearSaveState()
                configsViewModel.loadConfigs()
                navController.popBackStack()
            }
        }

        ConfigFormScreen(
            editingConfig = null,
            availableSources = availableSources,
            preselectedSourceId = rawSourceId.takeIf { it > 0L },
            isLoading = saveState is UiState.Loading,
            errorMessage = (saveState as? UiState.Error)?.message,
            onSaveSubmit = { name, columns, normalizeCase, normalizeTrim ->
                configsViewModel.saveConfig(
                    id = null,
                    name = name,
                    keyColumns = columns,
                    normalizeCase = normalizeCase,
                    normalizeTrim = normalizeTrim
                )
            },
            onBackClick = {
                configsViewModel.clearSaveState()
                navController.popBackStack()
            }
        )
    }

    composable(
        route = AdoubleeRoutes.CONFIG_EDIT,
        arguments = listOf(
            navArgument(AdoubleeRoutes.CONFIG_ARG_ID) {
                type = NavType.LongType
            }
        )
    ) { backStackEntry ->
        val configId = backStackEntry.arguments
            ?.getLong(AdoubleeRoutes.CONFIG_ARG_ID) ?: return@composable
        val editingConfig by configsViewModel.editingConfig.collectAsStateWithLifecycle()
        val availableSources by configsViewModel.availableSources.collectAsStateWithLifecycle()
        val saveState by configsViewModel.saveState.collectAsStateWithLifecycle()

        LaunchedEffect(configId) {
            configsViewModel.prepareEdit(configId)
        }

        LaunchedEffect(saveState) {
            if (saveState is UiState.Success) {
                configsViewModel.clearSaveState()
                configsViewModel.loadConfigs()
                navController.popBackStack()
            }
        }

        ConfigFormScreen(
            editingConfig = editingConfig,
            availableSources = availableSources,
            preselectedSourceId = null,
            isLoading = saveState is UiState.Loading,
            errorMessage = (saveState as? UiState.Error)?.message,
            onSaveSubmit = { name, columns, normalizeCase, normalizeTrim ->
                configsViewModel.saveConfig(
                    id = configId,
                    name = name,
                    keyColumns = columns,
                    normalizeCase = normalizeCase,
                    normalizeTrim = normalizeTrim
                )
            },
            onBackClick = {
                configsViewModel.clearSaveState()
                navController.popBackStack()
            }
        )
    }
}
