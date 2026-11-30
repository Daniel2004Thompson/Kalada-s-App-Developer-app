package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.UserPlan
import com.example.ui.KaladaViewModel
import com.example.ui.UiEvent
import com.example.ui.navigation.Routes
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreditsScreen
import com.example.ui.screens.GenerationProgressScreen
import com.example.ui.screens.NewProjectScreen
import com.example.ui.screens.ProjectDetailScreen
import com.example.ui.screens.ProjectsListScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.KaladaTheme
import com.example.util.AndroidHelpers

class MainActivity : ComponentActivity() {

    private val viewModel: KaladaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        intent?.data?.let { uri -> viewModel.handleGitHubDeepLink(uri) }

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            KaladaTheme(darkTheme = settings.darkThemeEnabled) {
                KaladaAppRoot(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.data?.let { uri -> viewModel.handleGitHubDeepLink(uri) }
    }
}

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TOP_LEVEL_DESTINATIONS = listOf(
    TopLevelDestination(
        route = Routes.PROJECTS,
        label = "Home",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home
    ),
    TopLevelDestination(
        route = Routes.AUTH,
        label = "Studio",
        selectedIcon = Icons.Filled.GridView,
        unselectedIcon = Icons.Outlined.GridView
    ),
    TopLevelDestination(
        route = Routes.NEW_PROJECT,
        label = "Artifacts",
        selectedIcon = Icons.Filled.Folder,
        unselectedIcon = Icons.Outlined.Folder
    ),
    TopLevelDestination(
        route = Routes.SETTINGS,
        label = "Profile",
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person
    )
)

@Composable
private fun KaladaAppRoot(viewModel: KaladaViewModel) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val textToolbar = LocalTextToolbar.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val dismissTextControls = {
        if (textToolbar.status == TextToolbarStatus.Shown) {
            textToolbar.hide()
        }
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val githubConnection by viewModel.githubConnection.collectAsStateWithLifecycle()
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
    val newProjectState by viewModel.newProjectState.collectAsStateWithLifecycle()
    val projectDetailState by viewModel.projectDetailState.collectAsStateWithLifecycle()
    val creditsState by viewModel.creditsState.collectAsStateWithLifecycle()
    val accountSecurityState by viewModel.accountSecurityState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.text)
                is UiEvent.OpenCustomTab -> {
                    dismissTextControls()
                    AndroidHelpers.openInCustomTab(context, event.url)
                }
                is UiEvent.NavigateToProgress -> {
                    dismissTextControls()
                    navController.navigate(Routes.progress(event.projectId))
                }
                is UiEvent.NavigateToProject -> {
                    dismissTextControls()
                    navController.navigate(Routes.projectDetail(event.projectId))
                }
            }
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    LaunchedEffect(currentDestination?.route) {
        if (textToolbar.status == TextToolbarStatus.Shown) {
            textToolbar.hide()
        }
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }
    val topLevelRoutes = TOP_LEVEL_DESTINATIONS.map { it.route } + Routes.CREDITS
    val showTopLevelNav = currentDestination?.route in topLevelRoutes

    val navigateTopLevel: (String) -> Unit = { route ->
        dismissTextControls()
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 640.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showTopLevelNav && !useNavigationRail) {
                    NavigationBar(
                        containerColor = Color(0xFF0A1222),
                        tonalElevation = 0.dp
                    ) {
                        TOP_LEVEL_DESTINATIONS.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true ||
                                (dest.route == Routes.SETTINGS && currentDestination?.route == Routes.CREDITS)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricBlueBright,
                                    selectedTextColor = ElectricBlueBright,
                                    indicatorColor = Color(0xFF0E2C59),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
            ) {
                if (showTopLevelNav && useNavigationRail) {
                    NavigationRail(containerColor = Color(0xFF0A1222)) {
                        TOP_LEVEL_DESTINATIONS.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true ||
                                (dest.route == Routes.SETTINGS && currentDestination?.route == Routes.CREDITS)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("rail_${dest.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.AUTH
                    ) {
                        composable(Routes.AUTH) {
                            AuthScreen(
                                authState = authState,
                                githubConnection = githubConnection,
                                settings = settings,
                                onUpdateFields = viewModel::updateAuthFields,
                                onToggleOtpLoginMode = viewModel::toggleOtpLoginMode,
                                onStartPasswordReset = viewModel::startPasswordResetFlow,
                                onResendOtp = viewModel::resendActiveOtp,
                                onCancelOtpFlow = viewModel::cancelOtpFlow,
                                onSwitchToEmailOtpSignIn = viewModel::switchSignupToEmailOtpSignIn,
                                onSubmitAuth = {
                                    viewModel.submitAuth {
                                        navigateTopLevel(Routes.PROJECTS)
                                    }
                                },
                                onQuickEnterDestination = { targetRoute ->
                                    if (settings.isLoggedIn || targetRoute == Routes.SETTINGS) {
                                        navController.navigate(targetRoute) {
                                            launchSingleTop = true
                                        }
                                    } else {
                                        viewModel.emitMessage("Please sign in first to continue.")
                                    }
                                },
                                onConnectGitHub = viewModel::launchGitHubConnect,
                                onUpdateBaseUrl = viewModel::updateBaseUrl
                            )
                        }

                        composable(Routes.PROJECTS) {
                            ProjectsListScreen(
                                uiState = projectsState,
                                githubConnection = githubConnection,
                                creditsBalance = creditsState.overview?.balance ?: 0,
                                onRefresh = viewModel::loadProjects,
                                onFilterChange = viewModel::setProjectsFilter,
                                onOpenProject = { projectId ->
                                    navController.navigate(Routes.projectDetail(projectId))
                                },
                                onCreateNewProject = { navigateTopLevel(Routes.NEW_PROJECT) },
                                onConnectGitHub = viewModel::launchGitHubConnect,
                                onOpenCredits = { navController.navigate(Routes.CREDITS) }
                            )
                        }

                        composable(Routes.NEW_PROJECT) {
                            NewProjectScreen(
                                uiState = newProjectState,
                                creditsBalance = creditsState.overview?.balance ?: 0,
                                onUpdate = viewModel::updateNewProject,
                                onGenerateClick = viewModel::generateProject
                            )
                        }

                        composable(
                            route = Routes.PROGRESS,
                            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
                        ) { entry ->
                            val projectId = entry.arguments?.getString("projectId") ?: ""
                            GenerationProgressScreen(
                                projectId = projectId,
                                project = projectDetailState.project,
                                onStartPolling = viewModel::startPollingGeneration,
                                onStopPolling = viewModel::stopPolling,
                                onOpenWorkspace = { id ->
                                    navController.navigate(Routes.projectDetail(id)) {
                                        popUpTo(Routes.PROJECTS)
                                    }
                                },
                                onBackToProjects = {
                                    navController.popBackStack(Routes.PROJECTS, inclusive = false)
                                }
                            )
                        }

                        composable(
                            route = Routes.PROJECT_DETAIL,
                            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
                        ) { entry ->
                            val projectId = entry.arguments?.getString("projectId") ?: ""
                            ProjectDetailScreen(
                                projectId = projectId,
                                uiState = projectDetailState,
                                userPlan = creditsState.overview?.plan ?: UserPlan.FREE,
                                onLoadProject = viewModel::loadProjectDetail,
                                onStopPolling = viewModel::stopPolling,
                                onBack = { navController.popBackStack() },
                                onToggleDeveloperMode = viewModel::toggleDeveloperMode,
                                onSelectFile = viewModel::selectCodeFile,
                                onSendChatEdit = viewModel::sendChatEdit,
                                onTriggerBuild = viewModel::triggerBuild,
                                onExportZip = { id -> viewModel.exportProjectZip(context, id) },
                                onOpenRepo = { url -> AndroidHelpers.openInCustomTab(context, url) },
                                onDownloadApk = { run, name -> viewModel.downloadApk(context, run, name) },
                                onCodeCopied = { viewModel.emitMessage("Code copied to clipboard") },
                                onUnlockProPreview = { viewModel.switchPlan(UserPlan.PRO) }
                            )
                        }

                        composable(Routes.CREDITS) {
                            CreditsScreen(
                                uiState = creditsState,
                                onSwitchPlan = viewModel::switchPlan
                            )
                        }

                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                settings = settings,
                                githubConnection = githubConnection,
                                accountSecurityState = accountSecurityState,
                                onUpdateBaseUrl = viewModel::updateBaseUrl,
                                onSyncSupabaseConfig = { viewModel.fetchSupabaseConfig(showToast = true) },
                                onUpdateAccountSecurityFields = viewModel::updateAccountSecurityFields,
                                onResetEmailChangeDialog = viewModel::resetEmailChangeDialog,
                                onRequestEmailChangeOtp = viewModel::requestEmailChangeOtp,
                                onConfirmEmailChangeOtp = viewModel::confirmEmailChangeOtp,
                                onUpdatePassword = viewModel::updateAccountPassword,
                                onToggleDefaultDeveloperMode = viewModel::updateDefaultDeveloperMode,
                                onToggleDarkTheme = viewModel::updateDarkTheme,
                                onConnectGitHub = viewModel::launchGitHubConnect,
                                onDisconnectGitHub = viewModel::disconnectGitHub,
                                onSignOut = {
                                    viewModel.signOut {
                                        navController.navigate(Routes.AUTH) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
