package com.market.univpe.feature.chatbot.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.composable
import com.market.univpe.feature.chatbot.ui.chatbot.ChatbotRoute
import com.market.univpe.feature.main.navigation.BottomNavItem

object ChatbotRoutes {
    const val CHATBOT = "chatbot"
}

fun NavGraphBuilder.chatbotGraph(
    bottomNavController: NavController,
    rootNavController: NavController
) {
    composable(route = ChatbotRoutes.CHATBOT) {
        ChatbotRoute(
            onNavigateBack = {
                val popped = bottomNavController.popBackStack(
                    route = ChatbotRoutes.CHATBOT,
                    inclusive = true,
                    saveState = false
                )
                if (!popped) {
                    bottomNavController.navigateUp()
                }
            },
            onNavigateToProduct = { productId ->
                rootNavController.navigate("product_detail/$productId")
            },
            onNavigateToOrderChat = { orderId ->
                rootNavController.navigate("chat/$orderId")
            },
            onNavigateToFeed = {
                navigateFromChatbotToTab(bottomNavController, BottomNavItem.Home.route)
            },
            onNavigateToOrdersTab = {
                navigateFromChatbotToTab(bottomNavController, BottomNavItem.Orders.route)
            },
            onNavigateToBusinessTab = {
                navigateFromChatbotToTab(bottomNavController, BottomNavItem.Business.route)
            },
            onNavigateToEditItem = { itemType, draftId ->
                val route = if (draftId.isNullOrBlank()) {
                    "edit_item/${itemType.name}"
                } else {
                    "edit_item/${itemType.name}?draftId=$draftId"
                }
                rootNavController.navigate(route)
            }
        )
    }
}

private fun navigateFromChatbotToTab(navController: NavController, targetRoute: String) {
    navController.popBackStack(
        route = ChatbotRoutes.CHATBOT,
        inclusive = true,
        saveState = false
    )
    if (targetRoute == BottomNavItem.Home.route) {
        navController.navigate(BottomNavItem.Home.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                inclusive = false
                saveState = false
            }
            launchSingleTop = true
            restoreState = false
        }
    } else {
        navController.navigate(targetRoute) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }
}
