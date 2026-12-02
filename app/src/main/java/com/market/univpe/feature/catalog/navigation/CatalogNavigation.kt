package com.market.univpe.feature.catalog.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.market.univpe.feature.catalog.ui.catalog_hub.CatalogKey
import com.market.univpe.feature.catalog.ui.faculties.FacultiesRoute

object CatalogRoutes {
    const val FACULTIES = "admin_catalog_faculties"

    fun routeFor(key: CatalogKey): String? = when (key) {
        CatalogKey.FACULTIES -> FACULTIES
        CatalogKey.REPORT_REASONS -> null
        CatalogKey.FAQS -> null
    }
}

fun NavGraphBuilder.catalogGraph(navController: NavController) {
    composable(CatalogRoutes.FACULTIES) {
        FacultiesRoute(onNavigateBack = { navController.navigateUp() })
    }
}
