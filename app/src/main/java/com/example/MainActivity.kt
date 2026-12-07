package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.StudioType
import com.example.security.configureAppCheck
import com.example.ui.CreativeStudioViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AiCreativeStudioScreen
import com.example.ui.screens.AiProviderSettingsScreen
import com.example.ui.screens.AudioStudioScreen
import com.example.ui.screens.ContentStudioScreen
import com.example.ui.screens.CreateHubScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DigitalArtStudioScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.FashionStudioScreen
import com.example.ui.screens.FreelancingStudioScreen
import com.example.ui.screens.GraphicStudioScreen
import com.example.ui.screens.LearningAcademyScreen
import com.example.ui.screens.MyProjectsScreen
import com.example.ui.screens.PhotoStudioScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.PromptStudioScreen
import com.example.ui.screens.ThreeDStudioScreen
import com.example.ui.screens.VideoStudioScreen
import com.example.ui.screens.WebDesignStudioScreen
import com.example.ui.screens.studioAccent
import com.example.ui.screens.studioIcon
import com.example.ui.theme.CreativeXAiTheme
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextSecondary
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private object AppRoutes {
    const val TAB_HOME = "tab_home"
    const val TAB_EXPLORE = "tab_explore"
    const val TAB_CREATE = "tab_create"
    const val TAB_PROJECTS = "tab_projects"
    const val TAB_PROFILE = "tab_profile"
    const val ACADEMY = "academy"
    const val PROVIDER_SETTINGS = "provider_settings"
    const val ADMIN_DASHBOARD = "admin_dashboard"
}

private data class PrimaryNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val PRIMARY_TABS = listOf(
    PrimaryNavTab(AppRoutes.TAB_HOME, "Home", Icons.Rounded.Home),
    PrimaryNavTab(AppRoutes.TAB_EXPLORE, "Explore", Icons.Rounded.Explore),
    PrimaryNavTab(AppRoutes.TAB_CREATE, "Create", Icons.Rounded.AddCircle),
    PrimaryNavTab(AppRoutes.TAB_PROJECTS, "Workspace", Icons.Rounded.FolderSpecial),
    PrimaryNavTab(AppRoutes.TAB_PROFILE, "Profile", Icons.Rounded.Person)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureAppCheck(this, intent)

        setContent {
            CreativeXAiTheme {
                var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

                DisposableEffect(Unit) {
                    val auth = Firebase.auth
                    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                        currentUser = firebaseAuth.currentUser
                    }
                    auth.addAuthStateListener(listener)
                    onDispose { auth.removeAuthStateListener(listener) }
                }

                val activeUser = currentUser
                if (activeUser == null) {
                    AuthScreen(
                        onAuthSuccess = {
                            currentUser = Firebase.auth.currentUser
                        }
                    )
                } else {
                    key(activeUser.uid) {
                        CreativeXAppShell(
                            userId = activeUser.uid,
                            onSignedOut = {
                                currentUser = Firebase.auth.currentUser
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CreativeXAppShell(
    userId: String,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: CreativeStudioViewModel = viewModel(
        key = userId,
        factory = CreativeStudioViewModel.provideFactory(context, userId)
    )

    val userProfileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val projectsState by viewModel.projects.collectAsStateWithLifecycle()
    val promptsState by viewModel.prompts.collectAsStateWithLifecycle()
    val gigsState by viewModel.freelanceGigs.collectAsStateWithLifecycle()
    val learningProgressState by viewModel.learningProgress.collectAsStateWithLifecycle()
    val announcementsState by viewModel.announcements.collectAsStateWithLifecycle()
    val templatesState by viewModel.featuredTemplates.collectAsStateWithLifecycle()
    val platformConfigState by viewModel.platformConfig.collectAsStateWithLifecycle()
    val localDrafts by viewModel.localDrafts.collectAsStateWithLifecycle()
    val providerSlots by viewModel.providerSlots.collectAsStateWithLifecycle()
    val providerTestResults by viewModel.providerTestResults.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
    val aiTextState by viewModel.aiTextState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: AppRoutes.TAB_HOME

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    val navigateToRoute: (String) -> Unit = { route ->
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    val navigatePrimaryTab: (String) -> Unit = { tabRoute ->
        navController.navigate(tabRoute) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val isPrimaryTabRoute = PRIMARY_TABS.any { it.route == currentRoute }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = isPrimaryTabRoute,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = ObsidianCard,
                drawerContentColor = Color.White,
                modifier = Modifier.width(300.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.app_icon_foreground),
                            contentDescription = "Creative X AI",
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("CREATIVE X AI", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text("12 Studios + Workspace", style = MaterialTheme.typography.bodySmall, color = EmberOrange)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = ObsidianBorder)
                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "ALL STUDIOS",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )

                    StudioType.entries.forEach { studio ->
                        NavigationDrawerItem(
                            label = { Text(studio.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            selected = currentRoute == studio.route,
                            onClick = {
                                scope.launch { drawerState.close() }
                                navigateToRoute(studio.route)
                            },
                            icon = {
                                Icon(
                                    imageVector = studioIcon(studio),
                                    contentDescription = null,
                                    tint = studioAccent(studio)
                                )
                            },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = NeonCrimson.copy(alpha = 0.2f),
                                selectedTextColor = Color.White,
                                unselectedTextColor = TextSecondary,
                                unselectedContainerColor = Color.Transparent
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = ObsidianBorder)
                    Spacer(modifier = Modifier.height(8.dp))

                    NavigationDrawerItem(
                        label = { Text("Learning Academy") },
                        selected = currentRoute == AppRoutes.ACADEMY,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navigateToRoute(AppRoutes.ACADEMY)
                        },
                        icon = { Icon(Icons.Rounded.School, contentDescription = null, tint = EmberOrange) },
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = NeonCrimson.copy(alpha = 0.2f),
                            selectedTextColor = Color.White,
                            unselectedTextColor = TextSecondary
                        )
                    )
                    NavigationDrawerItem(
                        label = { Text("AI Provider Settings") },
                        selected = currentRoute == AppRoutes.PROVIDER_SETTINGS,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navigateToRoute(AppRoutes.PROVIDER_SETTINGS)
                        },
                        icon = { Icon(Icons.Rounded.Tune, contentDescription = null, tint = CyanAccent) },
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = NeonCrimson.copy(alpha = 0.2f),
                            selectedTextColor = Color.White,
                            unselectedTextColor = TextSecondary
                        )
                    )
                    if (isAdmin) {
                        NavigationDrawerItem(
                            label = { Text("Admin Dashboard") },
                            selected = currentRoute == AppRoutes.ADMIN_DASHBOARD,
                            onClick = {
                                scope.launch { drawerState.close() }
                                navigateToRoute(AppRoutes.ADMIN_DASHBOARD)
                            },
                            icon = { Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = EmeraldAccent) },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = EmeraldAccent.copy(alpha = 0.18f),
                                selectedTextColor = Color.White,
                                unselectedTextColor = EmeraldAccent
                            )
                        )
                    }
                }
            }
        }
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianVoid)
        ) {
            val useRail = maxWidth >= 840.dp && isPrimaryTabRoute

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = ObsidianCard,
                        modifier = Modifier.statusBarsPadding().navigationBarsPadding()
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        PRIMARY_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigatePrimaryTab(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = NeonCrimson,
                                    selectedTextColor = Color.White,
                                    indicatorColor = NeonCrimson.copy(alpha = 0.18f),
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    containerColor = ObsidianVoid,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState) { data ->
                            Snackbar(
                                containerColor = ObsidianElevated,
                                contentColor = Color.White,
                                actionColor = EmberOrange,
                                snackbarData = data
                            )
                        }
                    },
                    bottomBar = {
                        if (isPrimaryTabRoute && !useRail) {
                            Surface(
                                color = ObsidianCard.copy(alpha = 0.98f),
                                border = BorderStroke(0.5.dp, ObsidianBorder)
                            ) {
                                NavigationBar(
                                    containerColor = Color.Transparent,
                                    tonalElevation = 0.dp
                                ) {
                                    PRIMARY_TABS.forEach { tab ->
                                        val selected = currentRoute == tab.route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigatePrimaryTab(tab.route) },
                                            modifier = Modifier.testTag("nav_${tab.route}"),
                                            icon = {
                                                Icon(
                                                    imageVector = tab.icon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = tab.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = NeonCrimson,
                                                selectedTextColor = Color.White,
                                                indicatorColor = NeonCrimson.copy(alpha = 0.18f),
                                                unselectedIconColor = TextSecondary,
                                                unselectedTextColor = TextSecondary
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .then(if (isPrimaryTabRoute) Modifier.statusBarsPadding() else Modifier)
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = AppRoutes.TAB_HOME
                        ) {
                            composable(AppRoutes.TAB_HOME) {
                                DashboardScreen(
                                    userProfileState = userProfileState,
                                    projectsState = projectsState,
                                    announcementsState = announcementsState,
                                    templatesState = templatesState,
                                    platformConfigState = platformConfigState,
                                    onOpenDrawer = { scope.launch { drawerState.open() } },
                                    onOpenStudio = { studio -> navigateToRoute(studio.route) },
                                    onOpenAcademy = { navigateToRoute(AppRoutes.ACADEMY) },
                                    onOpenMyProjects = { navigatePrimaryTab(AppRoutes.TAB_PROJECTS) },
                                    onOpenProfile = { navigatePrimaryTab(AppRoutes.TAB_PROFILE) },
                                    onOpenProviderSettings = { navigateToRoute(AppRoutes.PROVIDER_SETTINGS) }
                                )
                            }

                            composable(AppRoutes.TAB_EXPLORE) {
                                ExploreScreen(
                                    templatesState = templatesState,
                                    announcementsState = announcementsState,
                                    onOpenStudio = { studio -> navigateToRoute(studio.route) },
                                    onOpenAcademy = { navigateToRoute(AppRoutes.ACADEMY) }
                                )
                            }

                            composable(AppRoutes.TAB_CREATE) {
                                CreateHubScreen(
                                    viewModel = viewModel,
                                    onOpenStudio = { studio -> navigateToRoute(studio.route) }
                                )
                            }

                            composable(AppRoutes.TAB_PROJECTS) {
                                MyProjectsScreen(
                                    viewModel = viewModel,
                                    projectsState = projectsState,
                                    promptsState = promptsState,
                                    localDrafts = localDrafts,
                                    onOpenStudio = { studio -> navigateToRoute(studio.route) }
                                )
                            }

                            composable(AppRoutes.TAB_PROFILE) {
                                ProfileScreen(
                                    viewModel = viewModel,
                                    userProfileState = userProfileState,
                                    isAdmin = isAdmin,
                                    onOpenProviderSettings = { navigateToRoute(AppRoutes.PROVIDER_SETTINGS) },
                                    onOpenAdminDashboard = { navigateToRoute(AppRoutes.ADMIN_DASHBOARD) },
                                    onOpenAcademy = { navigateToRoute(AppRoutes.ACADEMY) },
                                    onSignedOut = onSignedOut
                                )
                            }

                            composable(StudioType.AI_CREATIVE.route) {
                                AiCreativeStudioScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                            }
                            composable(StudioType.FASHION.route) {
                                FashionStudioScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                            }
                            composable(StudioType.GRAPHIC.route) {
                                GraphicStudioScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                            }
                            composable(StudioType.PHOTO.route) {
                                PhotoStudioScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                            }
                            composable(StudioType.VIDEO.route) {
                                VideoStudioScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenProviderSettings = { navigateToRoute(AppRoutes.PROVIDER_SETTINGS) }
                                )
                            }
                            composable(StudioType.THREE_D.route) {
                                ThreeDStudioScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                            }
                            composable(StudioType.DIGITAL_ART.route) {
                                DigitalArtStudioScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                            }
                            composable(StudioType.WEB_DESIGN.route) {
                                WebDesignStudioScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                            }
                            composable(StudioType.CONTENT.route) {
                                ContentStudioScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                            }
                            composable(StudioType.AUDIO.route) {
                                AudioStudioScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                            }
                            composable(StudioType.FREELANCING.route) {
                                FreelancingStudioScreen(
                                    viewModel = viewModel,
                                    userProfileState = userProfileState,
                                    gigsState = gigsState,
                                    aiTextState = aiTextState,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable(StudioType.AI_PROMPT.route) {
                                PromptStudioScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                            }

                            composable(AppRoutes.ACADEMY) {
                                LearningAcademyScreen(
                                    viewModel = viewModel,
                                    learningProgressState = learningProgressState,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(AppRoutes.PROVIDER_SETTINGS) {
                                AiProviderSettingsScreen(
                                    viewModel = viewModel,
                                    providerSlots = providerSlots,
                                    testResults = providerTestResults,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(AppRoutes.ADMIN_DASHBOARD) {
                                AdminDashboardScreen(
                                    viewModel = viewModel,
                                    isAdmin = isAdmin,
                                    adminUsers = adminUsers,
                                    announcementsState = announcementsState,
                                    templatesState = templatesState,
                                    platformConfigState = platformConfigState,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
