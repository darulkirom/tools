package com.tools.app

import android.net.Uri
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.tools.app.updater.UpdateScreen
import com.tools.core.navigation.ToolsRoutes
import com.tools.core.navigation.TopLevelDestination
import com.tools.domain.model.AccessMethod
import com.tools.domain.model.FileRef
import com.tools.features.explore.ExploreRoute
import com.tools.features.explore.ToolDetailRoute
import com.tools.features.filetools.BackupsRoute
import com.tools.features.filetools.FileToolsRoute
import com.tools.features.filetools.SaveEditorRoute
import com.tools.features.history.HistoryRoute
import com.tools.features.home.HomeRoute
import com.tools.features.settings.SettingsRoute

private const val RAIL_MIN_WIDTH_DP = 600

@Composable
fun ToolsApp(
    startOnUpdates: Boolean = false,
    installDownloadedUpdate: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    // Navigasi utama hanya tampil di empat halaman utama, bukan di halaman detail.
    val showNavigation = currentDestination?.route?.let { route ->
        TopLevelDestination.entries.any { it.route == route }
    } ?: true

    val widthDp = LocalConfiguration.current.screenWidthDp
    val layoutType = when {
        !showNavigation -> NavigationSuiteType.None
        widthDp >= RAIL_MIN_WIDTH_DP -> NavigationSuiteType.NavigationRail
        else -> NavigationSuiteType.NavigationBar
    }

    NavigationSuiteScaffold(
        modifier = modifier,
        layoutType = layoutType,
        navigationSuiteItems = {
            TopLevelDestination.entries.forEach { destination ->
                val selected = currentDestination.isOn(destination)
                item(
                    selected = selected,
                    onClick = { navController.navigateTopLevel(destination) },
                    icon = {
                        Icon(
                            imageVector = if (selected) destination.selectedIcon else destination.icon,
                            contentDescription = null,
                        )
                    },
                    label = { Text(stringResource(destination.labelRes)) },
                )
            }
        },
    ) {
        ToolsNavHost(
            navController = navController,
            startOnUpdates = startOnUpdates,
            installDownloadedUpdate = installDownloadedUpdate,
        )
    }
}

@Composable
private fun ToolsNavHost(
    navController: NavHostController,
    startOnUpdates: Boolean,
    installDownloadedUpdate: Boolean,
) {
    val openToolDetail: (String) -> Unit = { toolId ->
        navController.navigate(ToolsRoutes.toolDetail(toolId))
    }
    val openTool: (String) -> Unit = { toolId ->
        ToolsRoutes.routeForTool(toolId)?.let { route -> navController.navigate(route) }
    }

    NavHost(
        navController = navController,
        startDestination = if (startOnUpdates) "updates" else ToolsRoutes.HOME,
    ) {
        composable(ToolsRoutes.HOME) {
            HomeRoute(
                onToolClick = openToolDetail,
                onExploreClick = { navController.navigateTopLevel(TopLevelDestination.EXPLORE) },
            )
        }
        composable(ToolsRoutes.EXPLORE) {
            ExploreRoute(onToolClick = openToolDetail)
        }
        composable(ToolsRoutes.HISTORY) {
            HistoryRoute()
        }
        composable(ToolsRoutes.SETTINGS) {
            SettingsRoute(
                appVersion = BuildConfig.VERSION_NAME,
                applicationId = BuildConfig.APPLICATION_ID,
                onOpenUpdates = { navController.navigate("updates") },
            )
        }
        composable(
            route = ToolsRoutes.TOOL_DETAIL,
            arguments = listOf(navArgument(ToolsRoutes.TOOL_ID_ARG) { type = NavType.StringType }),
        ) {
            ToolDetailRoute(
                onBack = { navController.popBackStack() },
                onOpenTool = openTool,
            )
        }
        composable("updates") {
            UpdateScreen(
                onBack = { navController.popBackStack() },
                installDownloadedOnOpen = installDownloadedUpdate,
            )
        }
        composable(
            route = "save_editor?method={method}&location={location}",
            arguments = listOf(
                navArgument("method") { type = NavType.StringType },
                navArgument("location") { type = NavType.StringType },
            ),
        ) {
            SaveEditorRoute(onBack = { navController.popBackStack() })
        }
        composable(ToolsRoutes.FILE_TOOLS) {
            FileToolsRoute(
                onBack = { navController.popBackStack() },
                onOpenBackups = { navController.navigate(ToolsRoutes.FILE_BACKUPS) },
                onOpenSaveEditor = { ref ->
                    navController.navigate("save_editor?method=${ref.method.name}&location=${Uri.encode(ref.location)}")
                },
            )
        }
        composable(ToolsRoutes.FILE_BACKUPS) {
            BackupsRoute(onBack = { navController.popBackStack() })
        }
    }
}

private fun NavDestination?.isOn(destination: TopLevelDestination): Boolean =
    this?.hierarchy?.any { it.route == destination.route } == true

/** Pindah antar halaman utama dengan menyimpan dan memulihkan state tiap halaman. */
private fun NavController.navigateTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
