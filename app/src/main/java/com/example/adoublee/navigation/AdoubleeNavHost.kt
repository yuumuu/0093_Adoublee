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
import com.example.adoublee.ui.configs.ConfigFormScreen
import com.example.adoublee.ui.configs.ConfigsListScreen
import com.example.adoublee.ui.home.HomeScreen
import com.example.adoublee.ui.sources.AddSourceScreen
import com.example.adoublee.ui.sources.SourceDetailScreen
import com.example.adoublee.ui.sources.SourcesListScreen
import com.example.adoublee.viewmodel.AuthViewModel
import com.example.adoublee.viewmodel.ConfigsViewModel
import com.example.adoublee.viewmodel.HomeViewModel
import com.example.adoublee.viewmodel.SourcesViewModel
import com.example.adoublee.viewmodel.UiState

@Composable
fun AdoubleeNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    initialGuestToken: String? = null,
    onGuestTokenConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val appContainer = (context.applicationContext as AdoubleeApplication).container
    val authViewModel: AuthViewModel = viewModel(factory = AuthViewModel.factory(appContainer))
    val sourcesViewModel: SourcesViewModel =
        viewModel(factory = SourcesViewModel.factory(appContainer, autoLoad = false))
    val configsViewModel: ConfigsViewModel =
        viewModel(factory = ConfigsViewModel.factory(appContainer, autoLoad = false))

    val sessionState by authViewModel.sessionState.collectAsStateWithLifecycle()
    val authActionState by authViewModel.authActionState.collectAsStateWithLifecycle()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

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
                sourcesViewModel.resetState()
                configsViewModel.resetState()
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

    // Jangan pernah pakai route literal "guest_share/{token}" sebagai startDestination
    val startDestination = if (sessionState is SessionState.Authenticated) {
        AdoubleeRoutes.HOME
    } else {
        AdoubleeRoutes.WELCOME
    }

    // Deep link tamu langsung dibuka setelah NavHost terpasang lalu token dikonsumsi.
    LaunchedEffect(initialGuestToken) {
        if (!initialGuestToken.isNullOrBlank()) {
            navController.navigate(AdoubleeRoutes.guestShare(initialGuestToken)) {
                launchSingleTop = true
            }
            onGuestTokenConsumed()
        }
    }

    val actionError = (authActionState as? UiState.Error)?.message
    val sessionError = (sessionState as? SessionState.Unauthenticated)?.message
    val isAuthLoading = authActionState is UiState.Loading
    val showBottomBar = shouldShowBottomBar(currentRoute) && sessionState is SessionState.Authenticated

    val navigateToTopLevelTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(AdoubleeRoutes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            if (showBottomBar) {
                MainBottomBar(
                    currentRoute = currentRoute,
                    onNavigate = navigateToTopLevelTab
                )
            }
        }
    ) { rootPadding ->
        val navModifier = if (showBottomBar) {
            Modifier.padding(bottom = rootPadding.calculateBottomPadding())
        } else {
            Modifier
        }

        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = navModifier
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
                val homeViewModel: HomeViewModel = viewModel(factory = HomeViewModel.factory(appContainer))
                val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
                val isRefreshing by homeViewModel.isRefreshing.collectAsStateWithLifecycle()
                val userName = (sessionState as? SessionState.Authenticated)?.user?.name.orEmpty()

                HomeScreen(
                    userName = userName,
                    uiState = homeState,
                    isRefreshing = isRefreshing,
                    onRefresh = { homeViewModel.loadHome(isRefresh = true) },
                    onNewAnalysisClick = { navigateToTopLevelTab(AdoubleeRoutes.ANALYSES) },
                    onAddSourceClick = {
                        sourcesViewModel.clearActionState()
                        navController.navigate(AdoubleeRoutes.ADD_SOURCE)
                    },
                    onSourceClick = { id -> navController.navigate(AdoubleeRoutes.sourceDetail(id)) },
                    onReportClick = { navigateToTopLevelTab(AdoubleeRoutes.REPORTS) },
                    onSeeAllSourcesClick = { navigateToTopLevelTab(AdoubleeRoutes.SOURCES) },
                    onSeeAllReportsClick = { navigateToTopLevelTab(AdoubleeRoutes.REPORTS) },
                    onConfigsClick = { navController.navigate(AdoubleeRoutes.CONFIGS) },
                    onSharesClick = { navController.navigate(AdoubleeRoutes.SHARES) },
                    onHistoryClick = { navController.navigate(AdoubleeRoutes.HISTORY) }
                )
            }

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
                    onStartAnalysisClick = { navigateToTopLevelTab(AdoubleeRoutes.ANALYSES) },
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

            composable(route = AdoubleeRoutes.ANALYSES) {
                PlaceholderScreen(
                    title = stringResource(R.string.placeholder_analyses_title),
                    description = stringResource(R.string.placeholder_analyses_desc)
                )
            }

            composable(route = AdoubleeRoutes.REPORTS) {
                PlaceholderScreen(
                    title = stringResource(R.string.placeholder_reports_title),
                    description = stringResource(R.string.placeholder_reports_desc)
                )
            }

            composable(route = AdoubleeRoutes.SHARES) {
                PlaceholderScreen(
                    title = stringResource(R.string.placeholder_shares_title),
                    description = stringResource(R.string.placeholder_shares_desc),
                    onBackClick = { navController.popBackStack() }
                )
            }

            composable(route = AdoubleeRoutes.HISTORY) {
                PlaceholderScreen(
                    title = stringResource(R.string.placeholder_history_title),
                    description = stringResource(R.string.placeholder_history_desc),
                    onBackClick = { navController.popBackStack() }
                )
            }

            composable(route = AdoubleeRoutes.PROFILE) {
                PlaceholderScreen(
                    title = stringResource(R.string.placeholder_profile_title),
                    description = stringResource(R.string.placeholder_profile_desc),
                    actionLabel = stringResource(R.string.btn_logout),
                    onActionClick = { authViewModel.logout() }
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaceholderScreen(
    title: String,
    description: String,
    onBackClick: (() -> Unit)? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = title) },
                navigationIcon = {
                    if (onBackClick != null) {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.btn_back)
                            )
                        }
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
            if (actionLabel != null && onActionClick != null) {
                Spacer(modifier = Modifier.height(dimensionResource(R.dimen.padding_large)))
                OutlinedButton(onClick = onActionClick) {
                    Text(text = actionLabel)
                }
            }
        }
    }
}
