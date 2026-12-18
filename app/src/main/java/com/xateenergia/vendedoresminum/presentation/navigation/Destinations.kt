package com.xateenergia.vendedoresminum.presentation.navigation

object Destinations {
    const val AuthGate = "auth_gate"
    const val Login = "login"
    const val AccessDenied = "access_denied"
    const val Splash = "splash"
    const val Home = "home"
    const val MyDay = "my_day"
    const val Visit = "visit"
    const val Customers = "customers"
    const val Settings = "settings"
    const val History = "history"
    const val SharedRoutes = "shared_routes"
    const val SharedRouteVisit = "shared_route_visit/{routeId}"
    const val CustomerDetail = "customer/{customerId}"
    const val DevTools = "dev_tools"

    fun customerDetail(customerId: Long): String = "customer/$customerId"
    fun sharedRouteVisit(routeId: String): String = "shared_route_visit/$routeId"
}
