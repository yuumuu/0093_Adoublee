package com.example.adoublee.navigation

import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.adoublee.R
import com.example.adoublee.ui.auth.LoginScreen
import com.example.adoublee.ui.auth.RegisterScreen
import com.example.adoublee.ui.auth.WelcomeScreen
import com.example.adoublee.viewmodel.AuthViewModel

fun NavGraphBuilder.authNavGraph(
    navController: NavHostController,
    authViewModel: AuthViewModel,
    isAuthLoading: Boolean,
    actionError: String?,
    sessionError: String?
) {
    composable(route = AdoubleeRoutes.WELCOME) {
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
            }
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
        val description = if (token.isNotBlank()) {
            stringResource(R.string.placeholder_guest_desc, token)
        } else {
            stringResource(R.string.placeholder_guest_empty)
        }

        PlaceholderScreen(
            title = stringResource(R.string.placeholder_guest_title),
            description = description,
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
