package com.example.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.WorldLensViewModel
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.CameraDetailScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WorldMapScreen

object WorldLensRoutes {
    const val ROUTE_EXPLORE = "explore"
    const val ROUTE_MAP = "map"
    const val ROUTE_ALERTS = "alerts"
    const val ROUTE_SETTINGS = "settings"
    const val ROUTE_CAMERA_DETAIL = "camera_detail/{cameraId}"

    fun detailRoute(cameraId: String): String = "camera_detail/${Uri.encode(cameraId)}"
}

private data class TopDestination(
    val route: String,
    val labelAr: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topDestinations = listOf(
    TopDestination(
        route = WorldLensRoutes.ROUTE_EXPLORE,
        labelAr = "الكاميرات",
        selectedIcon = Icons.Filled.Videocam,
        unselectedIcon = Icons.Outlined.Videocam,
        testTag = "nav_explore"
    ),
    TopDestination(
        route = WorldLensRoutes.ROUTE_MAP,
        labelAr = "الخريطة",
        selectedIcon = Icons.Filled.Public,
        unselectedIcon = Icons.Outlined.Public,
        testTag = "nav_map"
    ),
    TopDestination(
        route = WorldLensRoutes.ROUTE_ALERTS,
        labelAr = "التنبيهات",
        selectedIcon = Icons.Filled.Notifications,
        unselectedIcon = Icons.Outlined.Notifications,
        testTag = "nav_alerts"
    ),
    TopDestination(
        route = WorldLensRoutes.ROUTE_SETTINGS,
        labelAr = "الإعدادات",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings"
    )
)

@Composable
fun WorldLensApp(
    deepLinkCameraId: String?,
    onDeepLinkConsumed: () -> Unit,
    viewModel: WorldLensViewModel = viewModel()
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val exploreState by viewModel.exploreState.collectAsStateWithLifecycle()
    val allCameras by viewModel.allCamerasWithWeather.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedRegion by viewModel.selectedRegion.collectAsStateWithLifecycle()
    val selectedWeather by viewModel.selectedWeatherFilter.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val alerts by viewModel.alerts.collectAsStateWithLifecycle()
    val unreadAlertsCount by viewModel.unreadAlertCount.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val isScanningAlerts by viewModel.isScanningAlerts.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val liveTick by viewModel.liveTick.collectAsStateWithLifecycle()
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()

    LaunchedEffect(deepLinkCameraId) {
        if (!deepLinkCameraId.isNullOrBlank() && deepLinkCameraId != "test_camera") {
            viewModel.loadCameraDetail(deepLinkCameraId)
            navController.navigate(WorldLensRoutes.detailRoute(deepLinkCameraId))
            onDeepLinkConsumed()
        } else if (deepLinkCameraId == "test_camera") {
            navController.navigate(WorldLensRoutes.ROUTE_ALERTS)
            onDeepLinkConsumed()
        }
    }

    val isTopLevel = topDestinations.any { it.route == currentRoute }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openCameraDetail(cameraId: String) {
        viewModel.loadCameraDetail(cameraId)
        navController.navigate(WorldLensRoutes.detailRoute(cameraId))
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (isTopLevel && !useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        topDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    NavTabIcon(
                                        dest = dest,
                                        selected = selected,
                                        unreadCount = if (dest.route == WorldLensRoutes.ROUTE_ALERTS) unreadAlertsCount else 0
                                    )
                                },
                                label = { Text(dest.labelAr) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTopLevel && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        Spacer(Modifier.weight(1f))
                        topDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    NavTabIcon(
                                        dest = dest,
                                        selected = selected,
                                        unreadCount = if (dest.route == WorldLensRoutes.ROUTE_ALERTS) unreadAlertsCount else 0
                                    )
                                },
                                label = { Text(dest.labelAr) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = WorldLensRoutes.ROUTE_EXPLORE,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(WorldLensRoutes.ROUTE_EXPLORE) {
                        ExploreScreen(
                            state = exploreState,
                            searchQuery = searchQuery,
                            selectedRegion = selectedRegion,
                            selectedWeather = selectedWeather,
                            unreadAlertsCount = unreadAlertsCount,
                            useFahrenheit = preferences.useFahrenheit,
                            isRefreshing = isRefreshing,
                            liveTick = liveTick,
                            imageLoader = viewModel.imageLoader,
                            onSearchChange = viewModel::onSearchQueryChange,
                            onRegionSelect = viewModel::selectRegion,
                            onWeatherSelect = viewModel::selectWeatherFilter,
                            onRefreshClick = { viewModel.refreshAll(forceCameras = true) },
                            onAlertsBannerClick = { navigateTopLevel(WorldLensRoutes.ROUTE_ALERTS) },
                            onCameraClick = ::openCameraDetail,
                            onToggleFavorite = viewModel::toggleFavorite
                        )
                    }

                    composable(WorldLensRoutes.ROUTE_MAP) {
                        WorldMapScreen(
                            cameras = allCameras,
                            useFahrenheit = preferences.useFahrenheit,
                            liveTick = liveTick,
                            imageLoader = viewModel.imageLoader,
                            onOpenCameraDetail = ::openCameraDetail
                        )
                    }

                    composable(WorldLensRoutes.ROUTE_ALERTS) {
                        AlertsScreen(
                            alerts = alerts,
                            isScanning = isScanningAlerts,
                            statusBanner = statusBanner,
                            onScanNow = viewModel::scanAlertsNow,
                            onDismissStatusBanner = viewModel::clearStatusBanner,
                            onOpenSettings = { navigateTopLevel(WorldLensRoutes.ROUTE_SETTINGS) },
                            onOpenCamera = ::openCameraDetail,
                            onMarkRead = viewModel::markAlertRead,
                            onMarkAllRead = viewModel::markAllAlertsRead,
                            onClearAll = viewModel::clearAlerts
                        )
                    }

                    composable(WorldLensRoutes.ROUTE_SETTINGS) {
                        SettingsScreen(
                            preferences = preferences,
                            statusBanner = statusBanner,
                            onUpdatePreferences = viewModel::updateAlertPreferences,
                            onSendTestNotification = viewModel::sendTestNotification,
                            onDismissStatusBanner = viewModel::clearStatusBanner
                        )
                    }

                    composable(
                        route = WorldLensRoutes.ROUTE_CAMERA_DETAIL,
                        arguments = listOf(
                            navArgument("cameraId") { type = NavType.StringType }
                        )
                    ) { backStack ->
                        val camId = Uri.decode(backStack.arguments?.getString("cameraId").orEmpty())
                        LaunchedEffect(camId) {
                            if (detailState.cameraWithWeather?.camera?.id != camId) {
                                viewModel.loadCameraDetail(camId)
                            }
                        }
                        CameraDetailScreen(
                            state = detailState,
                            useFahrenheit = preferences.useFahrenheit,
                            refreshSeconds = preferences.cameraRefreshSeconds,
                            liveTick = liveTick,
                            imageLoader = viewModel.imageLoader,
                            onBack = { navController.popBackStack() },
                            onRefreshFrame = viewModel::refreshCameraFrameNow,
                            onToggleFavorite = viewModel::toggleFavorite
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NavTabIcon(
    dest: TopDestination,
    selected: Boolean,
    unreadCount: Int
) {
    val icon = if (selected) dest.selectedIcon else dest.unselectedIcon
    if (unreadCount > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(if (unreadCount > 99) "99+" else unreadCount.toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = dest.labelAr)
        }
    } else {
        Icon(imageVector = icon, contentDescription = dest.labelAr)
    }
}
