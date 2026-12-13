package com.tools.core.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector

/** Empat bagian utama aplikasi. */
enum class TopLevelDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
) {
    HOME(
        route = ToolsRoutes.HOME,
        labelRes = R.string.nav_home,
        icon = Icons.Outlined.Home,
        selectedIcon = Icons.Filled.Home,
    ),
    EXPLORE(
        route = ToolsRoutes.EXPLORE,
        labelRes = R.string.nav_explore,
        icon = Icons.Outlined.Search,
        selectedIcon = Icons.Filled.Search,
    ),
    HISTORY(
        route = ToolsRoutes.HISTORY,
        labelRes = R.string.nav_history,
        icon = HistoryIcon,
        selectedIcon = HistoryIcon,
    ),
    SETTINGS(
        route = ToolsRoutes.SETTINGS,
        labelRes = R.string.nav_settings,
        icon = Icons.Outlined.Settings,
        selectedIcon = Icons.Filled.Settings,
    ),
}
