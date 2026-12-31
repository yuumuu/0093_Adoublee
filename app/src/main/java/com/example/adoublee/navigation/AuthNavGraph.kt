package com.example.adoublee.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.adoublee.di.AppContainer
import com.example.adoublee.ui.auth.LoginScreen
import com.example.adoublee.ui.auth.RegisterScreen
import com.example.adoublee.ui.auth.WelcomeScreen
import com.example.adoublee.ui.guest.GuestReportScreen
import com.example.adoublee.viewmodel.AuthViewModel
import com.example.adoublee.viewmodel.PublicShareViewModel

fun NavGraphBuilder.authNavGraph(
    navController: NavHostController,
    appContainer: AppContainer,
    authViewModel: AuthViewModel,
    isAuthLoading: Boolean,
    actionError: String?,
    sessionError: String?
) {
    composable(route = AdoubleeRoutes.WELCOME) {
        val serverMode by authViewModel.serverMode.collectAsStateWithLifecycle()
        val activeBaseUrl by authViewModel.activeBaseUrl.collectAsStateWithLifecycle()
        val isLocalServer by authViewModel.isLocalServer.collectAsStateWithLifecycle()

        WelcomeScreen(
            onLoginClick = {
                authViewModel.clearError()
                navController.navigate(AdoubleeRoutes.LOGIN)
            },
            onRegisterClick = {
                authViewModel.clearError()
                navController.navigate(AdoubleeRoutes.REGISTER)
            },
            onGuestLinkClick = { token ->
                navController.navigate(AdoubleeRoutes.guestShare(token))
            },
            serverMode = serverMode,
            activeBaseUrl = activeBaseUrl,
            isLocalServer = isLocalServer,
            onServerModeChange = authViewModel::setServerMode
        )
    }

    composable(route = AdoubleeRoutes.LOGIN) {
        LoginScreen(
            isLoading = isAuthLoading,
            errorMessage = actionError ?: sessionError,
            onLoginSubmit = { email, password ->
                authViewModel.login(email = email, password = password)
            },
            onNavigateToRegister = {
                authViewModel.clearError()
                navController.navigate(AdoubleeRoutes.REGISTER) {
                    popUpTo(AdoubleeRoutes.LOGIN) { inclusive = true }
                }
            },
            onBackClick = {
                authViewModel.clearError()
                if (!navController.popBackStack()) {
                    navController.navigate(AdoubleeRoutes.WELCOME) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
        )
    }

    composable(route = AdoubleeRoutes.REGISTER) {
        RegisterScreen(
            isLoading = isAuthLoading,
            errorMessage = actionError,
            onRegisterSubmit = { name, email, password, confirmPassword ->
                authViewModel.register(
                    name = name,
                    email = email,
                    password = password,
                    passwordConfirmation = confirmPassword
                )
            },
            onNavigateToLogin = {
                authViewModel.clearError()
                navController.navigate(AdoubleeRoutes.LOGIN) {
                    popUpTo(AdoubleeRoutes.REGISTER) { inclusive = true }
                }
            },
            onBackClick = {
                authViewModel.clearError()
                if (!navController.popBackStack()) {
                    navController.navigate(AdoubleeRoutes.WELCOME) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
        )
    }

    composable(
        route = AdoubleeRoutes.GUEST_SHARE,
        arguments = listOf(
            navArgument(AdoubleeRoutes.GUEST_SHARE_ARG_TOKEN) {
                type = NavType.StringType
            }
        )
    ) { backStackEntry ->
        val token = backStackEntry.arguments
            ?.getString(AdoubleeRoutes.GUEST_SHARE_ARG_TOKEN)
            .orEmpty()
        val publicShareViewModel: PublicShareViewModel =
            viewModel(factory = PublicShareViewModel.factory(appContainer))
        val uiState by publicShareViewModel.uiState.collectAsStateWithLifecycle()

        LaunchedEffect(token) {
            publicShareViewModel.loadPublicShare(token)
        }

        GuestReportScreen(
            uiState = uiState,
            onRetry = { publicShareViewModel.loadPublicShare(token) },
            onLoadMoreGroups = { publicShareViewModel.loadMoreGroups(token) },
            onBackClick = {
                if (!navController.popBackStack()) {
                    navController.navigate(AdoubleeRoutes.WELCOME) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
        )
    }
}
