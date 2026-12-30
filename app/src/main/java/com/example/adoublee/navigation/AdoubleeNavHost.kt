package com.example.adoublee.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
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
import com.example.adoublee.viewmodel.HistoryViewModel
import com.example.adoublee.viewmodel.HomeViewModel
import com.example.adoublee.viewmodel.ProfileViewModel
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
    val historyViewModel: HistoryViewModel =
        viewModel(factory = HistoryViewModel.factory(appContainer, autoLoad = false))
    val profileViewModel: ProfileViewModel =
        viewModel(factory = ProfileViewModel.factory(appContainer))

    val sessionState by authViewModel.sessionState.collectAsStateWithLifecycle()
    val authActionState by authViewModel.authActionState.collectAsStateWithLifecycle()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val scope = rememberCoroutineScope()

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
                historyViewModel.resetState()
                profileViewModel.clearFeedback()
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
                appContainer = appContainer,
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
                onOpenReportForAnalysis = { analysisId ->
                    scope.launch {
                        val reportId = reportsViewModel.findReportIdByAnalysisId(analysisId)
                        if (reportId != null) {
                            navController.navigate(AdoubleeRoutes.reportDetail(reportId))
                        } else {
                            navigateToTopLevelTab(AdoubleeRoutes.REPORTS)
                        }
                    }
                }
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

            historyProfileNavGraph(
                navController = navController,
                historyViewModel = historyViewModel,
                profileViewModel = profileViewModel
            )
        }
    }
}
