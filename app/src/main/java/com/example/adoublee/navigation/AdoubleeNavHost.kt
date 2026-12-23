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
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.adoublee.AdoubleeApplication
import com.example.adoublee.R
import com.example.adoublee.data.storage.SessionState
import com.example.adoublee.ui.components.LoadingView
import com.example.adoublee.ui.home.HomeScreen
import com.example.adoublee.viewmodel.AnalysesViewModel
import com.example.adoublee.viewmodel.AuthViewModel
import com.example.adoublee.viewmodel.ConfigsViewModel
import com.example.adoublee.viewmodel.HomeViewModel
import com.example.adoublee.viewmodel.ReportsViewModel
import com.example.adoublee.viewmodel.SharesViewModel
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
    val analysesViewModel: AnalysesViewModel =
        viewModel(factory = AnalysesViewModel.factory(appContainer, autoLoad = false))
    val reportsViewModel: ReportsViewModel =
        viewModel(factory = ReportsViewModel.factory(appContainer, autoLoad = false))
    val sharesViewModel: SharesViewModel =
        viewModel(factory = SharesViewModel.factory(appContainer, autoLoad = false))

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
                analysesViewModel.resetState()
                reportsViewModel.resetState()
                sharesViewModel.resetState()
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

    val startDestination = if (sessionState is SessionState.Authenticated) {
        AdoubleeRoutes.HOME
    } else {
        AdoubleeRoutes.WELCOME
    }

    LaunchedEffect(initialGuestToken) {
        if (!initialGuestToken.isNullOrBlank()) {
            navController.navigate(AdoubleeRoutes.guestShare(initialGuestToken)) {
                launchSingleTop = true
            }
            onGuestTokenConsumed()
        }
    }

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
            authNavGraph(
                navController = navController,
                authViewModel = authViewModel,
                isAuthLoading = authActionState is UiState.Loading,
                actionError = (authActionState as? UiState.Error)?.message,
                sessionError = (sessionState as? SessionState.Unauthenticated)?.message
            )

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
                    onNewAnalysisClick = {
                        analysesViewModel.clearActionState()
                        navController.navigate(AdoubleeRoutes.analysisCreate())
                    },
                    onAddSourceClick = {
                        sourcesViewModel.clearActionState()
                        navController.navigate(AdoubleeRoutes.ADD_SOURCE)
                    },
                    onSourceClick = { id -> navController.navigate(AdoubleeRoutes.sourceDetail(id)) },
                    onReportClick = { reportId ->
                        navController.navigate(AdoubleeRoutes.reportDetail(reportId))
                    },
                    onSeeAllSourcesClick = { navigateToTopLevelTab(AdoubleeRoutes.SOURCES) },
                    onSeeAllReportsClick = { navigateToTopLevelTab(AdoubleeRoutes.REPORTS) },
                    onConfigsClick = { navController.navigate(AdoubleeRoutes.CONFIGS) },
                    onSharesClick = { navController.navigate(AdoubleeRoutes.shares()) },
                    onHistoryClick = { navController.navigate(AdoubleeRoutes.HISTORY) }
                )
            }

            sourcesNavGraph(
                navController = navController,
                sourcesViewModel = sourcesViewModel,
                configsViewModel = configsViewModel,
                onNavigateToNewAnalysis = { sourceId ->
                    analysesViewModel.clearActionState()
                    navController.navigate(AdoubleeRoutes.analysisCreate(sourceId))
                }
            )

            configsNavGraph(
                navController = navController,
                configsViewModel = configsViewModel
            )

            analysesNavGraph(
                navController = navController,
                analysesViewModel = analysesViewModel,
                onAddSourceClick = {
                    sourcesViewModel.clearActionState()
                    navController.navigate(AdoubleeRoutes.ADD_SOURCE)
                },
                onAddConfigClick = {
                    configsViewModel.prepareCreate()
                    navController.navigate(AdoubleeRoutes.configCreate())
                },
                onOpenReportsTab = { navigateToTopLevelTab(AdoubleeRoutes.REPORTS) }
            )

            reportsNavGraph(
                navController = navController,
                reportsViewModel = reportsViewModel,
                onShareReportLink = { reportId ->
                    navController.navigate(AdoubleeRoutes.shares(reportId))
                }
            )

            sharesNavGraph(
                navController = navController,
                sharesViewModel = sharesViewModel
            )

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
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlaceholderScreen(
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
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
