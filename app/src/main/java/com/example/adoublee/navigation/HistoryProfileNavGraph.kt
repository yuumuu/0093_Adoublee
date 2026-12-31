package com.example.adoublee.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.example.adoublee.data.storage.SessionState
import com.example.adoublee.ui.history.HistoryScreen
import com.example.adoublee.ui.profile.ProfileScreen
import com.example.adoublee.viewmodel.HistoryViewModel
import com.example.adoublee.viewmodel.ProfileViewModel

fun NavGraphBuilder.historyProfileNavGraph(
    navController: NavHostController,
    historyViewModel: HistoryViewModel,
    profileViewModel: ProfileViewModel
) {
    composable(route = AdoubleeRoutes.HISTORY) {
        val listState by historyViewModel.listState.collectAsStateWithLifecycle()
        val searchQuery by historyViewModel.searchQuery.collectAsStateWithLifecycle()
        val datePreset by historyViewModel.datePreset.collectAsStateWithLifecycle()
        val fromDate by historyViewModel.fromDate.collectAsStateWithLifecycle()
        val toDate by historyViewModel.toDate.collectAsStateWithLifecycle()
        val actionMessage by historyViewModel.actionMessage.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) {
            historyViewModel.ensureLoaded()
        }

        HistoryScreen(
            uiState = listState,
            searchQuery = searchQuery,
            datePreset = datePreset,
            fromDate = fromDate,
            toDate = toDate,
            actionMessage = actionMessage,
            onSearchQueryChange = historyViewModel::onSearchQueryChange,
            onDatePresetChange = historyViewModel::onDatePresetChange,
            onApplyCustomDateRange = { from, to -> historyViewModel.applyCustomDateRange(from, to) },
            onRefresh = { historyViewModel.loadHistory() },
            onLoadMore = { historyViewModel.loadMoreHistory() },
            onItemClick = { analysisId ->
                navController.navigate(AdoubleeRoutes.analysisDetail(analysisId))
            },
            onHideItemConfirm = { analysisId -> historyViewModel.hideHistoryItem(analysisId) },
            onActionMessageShown = { historyViewModel.clearActionMessage() },
            onBackClick = { navController.popBackStack() }
        )
    }

    composable(route = AdoubleeRoutes.PROFILE) {
        val sessionState by profileViewModel.sessionState.collectAsStateWithLifecycle()
        val themeMode by profileViewModel.themeMode.collectAsStateWithLifecycle()
        val serverMode by profileViewModel.serverMode.collectAsStateWithLifecycle()
        val activeBaseUrl by profileViewModel.activeBaseUrl.collectAsStateWithLifecycle()
        val isLocalServer by profileViewModel.isLocalServer.collectAsStateWithLifecycle()
        val isLoading by profileViewModel.isLoading.collectAsStateWithLifecycle()
        val errorMessage by profileViewModel.errorMessage.collectAsStateWithLifecycle()
        val successEvent by profileViewModel.successEvent.collectAsStateWithLifecycle()

        val user = (sessionState as? SessionState.Authenticated)?.user

        ProfileScreen(
            user = user,
            themeMode = themeMode,
            isLoading = isLoading,
            errorMessage = errorMessage,
            successEvent = successEvent,
            onUpdateName = { name -> profileViewModel.updateName(name) },
            onChangePassword = { current, newPassword, confirm ->
                profileViewModel.changePassword(current, newPassword, confirm)
            },
            onDeleteAccount = { password -> profileViewModel.deleteAccount(password) },
            onThemeModeChange = { mode -> profileViewModel.setThemeMode(mode) },
            onLogoutClick = { profileViewModel.logout() },
            onFeedbackShown = { profileViewModel.clearFeedback() },
            serverMode = serverMode,
            activeBaseUrl = activeBaseUrl,
            isLocalServer = isLocalServer,
            onServerModeChange = { mode -> profileViewModel.setServerMode(mode) }
        )
    }
}
