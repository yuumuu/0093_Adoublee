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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.adoublee.AdoubleeApplication
import com.example.adoublee.R
import com.example.adoublee.data.storage.SessionState
import com.example.adoublee.ui.auth.LoginScreen
import com.example.adoublee.ui.auth.RegisterScreen
import com.example.adoublee.ui.auth.WelcomeScreen
import com.example.adoublee.ui.components.LoadingView
import com.example.adoublee.viewmodel.AuthViewModel
import com.example.adoublee.viewmodel.UiState

@Composable
fun AdoubleeNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    initialGuestToken: String? = null
) {
    val context = LocalContext.current
    val appContainer = (context.applicationContext as AdoubleeApplication).container
    val authViewModel: AuthViewModel = viewModel(factory = AuthViewModel.factory(appContainer))

    val sessionState by authViewModel.sessionState.collectAsStateWithLifecycle()
    val authActionState by authViewModel.authActionState.collectAsStateWithLifecycle()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Deep link tamu selalu dapat dibuka tanpa memerlukan login.
    LaunchedEffect(initialGuestToken) {
        if (!initialGuestToken.isNullOrBlank()) {
            navController.navigate(AdoubleeRoutes.guestShare(initialGuestToken)) {
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(sessionState) {
        when (val state = sessionState) {
            is SessionState.Authenticated -> {
                val isAuthRoute = currentRoute == null ||
                    currentRoute == AdoubleeRoutes.WELCOME ||
                    currentRoute == AdoubleeRoutes.LOGIN ||
                    currentRoute == AdoubleeRoutes.REGISTER
                if (isAuthRoute && initialGuestToken.isNullOrBlank()) {
                    navController.navigate(AdoubleeRoutes.HOME) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
            is SessionState.Unauthenticated -> {
                val isPublicRoute = currentRoute == AdoubleeRoutes.WELCOME ||
                    currentRoute == AdoubleeRoutes.LOGIN ||
                    currentRoute == AdoubleeRoutes.REGISTER ||
                    currentRoute == AdoubleeRoutes.GUEST_SHARE
                if (currentRoute != null && !isPublicRoute) {
                    val target = if (state.message != null) {
                        AdoubleeRoutes.LOGIN
                    } else {
                        AdoubleeRoutes.WELCOME
                    }
                    navController.navigate(target) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
            SessionState.Checking -> Unit
        }
    }

    if (sessionState is SessionState.Checking && initialGuestToken.isNullOrBlank()) {
        LoadingView(
            message = stringResource(R.string.label_checking_session),
            modifier = modifier
        )
        return
    }

    val startDestination = when {
        !initialGuestToken.isNullOrBlank() -> AdoubleeRoutes.GUEST_SHARE
        sessionState is SessionState.Authenticated -> AdoubleeRoutes.HOME
        else -> AdoubleeRoutes.WELCOME
    }

    val actionError = (authActionState as? UiState.Error)?.message
    val sessionError = (sessionState as? SessionState.Unauthenticated)?.message
    val isAuthLoading = authActionState is UiState.Loading

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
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

        composable(route = AdoubleeRoutes.HOME) {
            val userName = (sessionState as? SessionState.Authenticated)?.user?.name.orEmpty()
            HomePlaceholderScreen(
                userName = userName,
                onLogoutClick = { authViewModel.logout() }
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
                ?: initialGuestToken.orEmpty()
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomePlaceholderScreen(
    userName: String,
    onLogoutClick: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.placeholder_home_title)) }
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
                text = if (userName.isNotBlank()) {
                    stringResource(R.string.placeholder_home_greeting, userName)
                } else {
                    stringResource(R.string.placeholder_home_title)
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_small)))
            Text(
                text = stringResource(R.string.placeholder_home_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_large)))
            OutlinedButton(onClick = onLogoutClick) {
                Text(text = stringResource(R.string.btn_logout))
            }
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
