package com.shivansh.weathersnap.navigation

sealed class Screen(val route: String) {
    data object Weather : Screen("weather")
    data object CreateReport : Screen("create_report/{weatherJson}") {
        fun createRoute(weatherJson: String): String = "create_report/$weatherJson"
    }
    data object Camera : Screen("camera")
    data object SavedReports : Screen("saved_reports")
}
