package com.xateenergia.vendedoresminum.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.xateenergia.vendedoresminum.presentation.screens.customer.CustomerDetailScreen
import com.xateenergia.vendedoresminum.presentation.screens.customer.CustomerListScreen
import com.xateenergia.vendedoresminum.presentation.screens.history.HistoryScreen
import com.xateenergia.vendedoresminum.presentation.screens.home.HomeScreen
import com.xateenergia.vendedoresminum.presentation.screens.myday.MyDayScreen
import com.xateenergia.vendedoresminum.presentation.screens.settings.SettingsScreen
import com.xateenergia.vendedoresminum.presentation.screens.visit.VisitMapScreen

/**
 * Navegacao do app. Nao ha login nesta etapa: o app abre direto no Inicio e
 * nunca bloqueia o vendedor por falta de rede ou de sessao.
 */
@Composable
fun SalesNavHost() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Destinations.Home
    ) {
        composable(Destinations.Home) {
            HomeScreen(
                onMyDayClick = { navController.navigate(Destinations.MyDay) },
                onNewVisitClick = { navController.navigate(Destinations.Visit) },
                onCustomersClick = { navController.navigate(Destinations.Customers) },
                onSettingsClick = { navController.navigate(Destinations.Settings) },
                onHistoryClick = { navController.navigate(Destinations.History) }
            )
        }
        composable(Destinations.MyDay) {
            MyDayScreen(
                onBack = navController::popBackStack,
                onOpenSharedRoute = { routeId ->
                    navController.navigate(Destinations.sharedRouteVisit(routeId)) {
                        launchSingleTop = true
                    }
                },
                onOpenCustomer = { customerId ->
                    navController.navigate(Destinations.customerDetail(customerId))
                },
                onOpenCustomers = { navController.navigate(Destinations.Customers) },
                onOpenHistory = { navController.navigate(Destinations.History) }
            )
        }
        composable(Destinations.Visit) {
            VisitMapScreen(
                onBack = navController::popBackStack,
                onCustomerClick = { customerId -> navController.navigate(Destinations.customerDetail(customerId)) },
                onNavigateToHistory = {
                    navController.navigate(Destinations.History) {
                        popUpTo(Destinations.Home) { inclusive = false }
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(
            route = Destinations.SharedRouteVisit,
            arguments = listOf(navArgument("routeId") { type = NavType.StringType })
        ) { entry ->
            VisitMapScreen(
                onBack = navController::popBackStack,
                onCustomerClick = { customerId -> navController.navigate(Destinations.customerDetail(customerId)) },
                onNavigateToHistory = {
                    navController.navigate(Destinations.History) {
                        popUpTo(Destinations.Home) { inclusive = false }
                        launchSingleTop = true
                    }
                },
                sharedRouteId = entry.arguments?.getString("routeId")
            )
        }
        composable(Destinations.Customers) {
            CustomerListScreen(
                onBack = navController::popBackStack,
                onCustomerClick = { customerId -> navController.navigate(Destinations.customerDetail(customerId)) }
            )
        }
        composable(Destinations.Settings) {
            SettingsScreen(onBack = navController::popBackStack)
        }
        composable(Destinations.History) {
            HistoryScreen(onBack = navController::popBackStack)
        }
        composable(
            route = Destinations.CustomerDetail,
            arguments = listOf(navArgument("customerId") { type = NavType.LongType })
        ) { entry ->
            CustomerDetailScreen(
                customerId = entry.arguments?.getLong("customerId") ?: 0L,
                onBack = navController::popBackStack
            )
        }
    }
}
