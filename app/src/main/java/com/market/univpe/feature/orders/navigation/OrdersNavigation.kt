package com.market.univpe.feature.orders.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.market.univpe.feature.orders.ui.detail.OrderDetailScreen

const val ORDER_DETAIL_ROUTE = "order_detail/{orderId}"

fun createOrderDetailRoute(orderId: String): String = "order_detail/$orderId"

fun NavController.navigateToOrderDetail(orderId: String) {
    navigate(createOrderDetailRoute(orderId))
}

fun NavGraphBuilder.ordersGraph(navController: NavController) {
    composable(
        route = ORDER_DETAIL_ROUTE,
        arguments = listOf(
            navArgument("orderId") { type = NavType.StringType }
        )
    ) { backStackEntry ->
        val orderId = backStackEntry.arguments?.getString("orderId").orEmpty()
        OrderDetailScreen(
            orderId = orderId,
            onNavigateBack = { navController.popBackStack() }
        )
    }
}