package com.example.adoublee.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.adoublee.R
import com.example.adoublee.ui.auth.LoginScreen
import com.example.adoublee.ui.auth.RegisterScreen
import com.example.adoublee.ui.auth.WelcomeScreen

@Composable
fun AdoubleeNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    initialGuestToken: String? = null
) {
    LaunchedEffect(initialGuestToken) {
        if (!initialGuestToken.isNullOrBlank()) {
            navController.navigate(AdoubleeRoutes.guestShare(initialGuestToken)) {
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = AdoubleeRoutes.WELCOME,
        modifier = modifier
    ) {
        composable(route = AdoubleeRoutes.WELCOME) {
            WelcomeScreen(
                onLoginClick = { navController.navigate(AdoubleeRoutes.LOGIN) },
                onRegisterClick = { navController.navigate(AdoubleeRoutes.REGISTER) },
                onGuestLinkClick = { token ->
                    navController.navigate(AdoubleeRoutes.guestShare(token))
                }
            )
        }

        composable(route = AdoubleeRoutes.LOGIN) {
            LoginScreen(
                onLoginSubmit = { _, _ ->
                    // Dihubungkan ke AuthViewModel pada Fase 2
                },
                onNavigateToRegister = {
                    navController.navigate(AdoubleeRoutes.REGISTER) {
                        popUpTo(AdoubleeRoutes.LOGIN) { inclusive = true }
                    }
                },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(route = AdoubleeRoutes.REGISTER) {
            RegisterScreen(
                onRegisterSubmit = { _, _, _, _ ->
                    // Dihubungkan ke AuthViewModel pada Fase 2
                },
                onNavigateToLogin = {
                    navController.navigate(AdoubleeRoutes.LOGIN) {
                        popUpTo(AdoubleeRoutes.REGISTER) { inclusive = true }
                    }
                },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(route = AdoubleeRoutes.HOME) {
            PlaceholderScreen(
                title = stringResource(R.string.placeholder_home_title),
                description = stringResource(R.string.placeholder_home_desc),
                onBackClick = { navController.popBackStack() }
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
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaceholderScreen(
    title: String,
    description: String,
    onBackClick: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = title) },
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
                .padding(dimensionResource(R.dimen.padding_large)),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
