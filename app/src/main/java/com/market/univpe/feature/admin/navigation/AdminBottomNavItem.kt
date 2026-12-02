package com.market.univpe.feature.admin.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material.icons.outlined.Category
import androidx.compose.ui.graphics.vector.ImageVector

sealed class AdminBottomNavItem(
    val route: String,
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    object Dashboard : AdminBottomNavItem(
        route = "admin_dashboard_tab",
        title = "Dashboard",
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard
    )

    object Catalogs : AdminBottomNavItem(
        route = "admin_catalogs_tab",
        title = "Catálogos",
        selectedIcon = Icons.Filled.Category,
        unselectedIcon = Icons.Outlined.Category
    )

    object Reports : AdminBottomNavItem(
        route = "admin_reports_tab",
        title = "Incidencias",
        selectedIcon = Icons.Filled.Report,
        unselectedIcon = Icons.Outlined.Report
    )

    object Moderation : AdminBottomNavItem(
        route = "admin_moderation_tab",
        title = "Moderación",
        selectedIcon = Icons.Filled.AdminPanelSettings,
        unselectedIcon = Icons.Outlined.AdminPanelSettings
    )
}
