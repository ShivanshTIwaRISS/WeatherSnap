package com.shivansh.weathersnap.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.shivansh.weathersnap.ui.camera.CameraScreen
import com.shivansh.weathersnap.ui.report.CreateReportScreen
import com.shivansh.weathersnap.ui.savedreports.SavedReportsScreen
import com.shivansh.weathersnap.ui.weather.WeatherScreen
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

@Composable
fun WeatherSnapNavGraph(
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = "weather",
        enterTransition = {
            slideInHorizontally(
                initialOffsetX = { it },
                animationSpec = tween(350)
            ) + fadeIn(animationSpec = tween(350))
        },
        exitTransition = {
            slideOutHorizontally(
                targetOffsetX = { -it / 3 },
                animationSpec = tween(350)
            ) + fadeOut(animationSpec = tween(200))
        },
        popEnterTransition = {
            slideInHorizontally(
                initialOffsetX = { -it / 3 },
                animationSpec = tween(350)
            ) + fadeIn(animationSpec = tween(350))
        },
        popExitTransition = {
            slideOutHorizontally(
                targetOffsetX = { it },
                animationSpec = tween(350)
            ) + fadeOut(animationSpec = tween(200))
        }
    ) {
        composable("weather") {
            WeatherScreen(
                onCreateReport = { weatherJson ->
                    val encoded = URLEncoder.encode(weatherJson, StandardCharsets.UTF_8.toString())
                    navController.navigate("create_report/$encoded")
                },
                onViewReports = {
                    navController.navigate("saved_reports")
                }
            )
        }

        composable(
            route = "create_report/{weatherJson}",
            arguments = listOf(
                navArgument("weatherJson") { type = NavType.StringType }
            )
        ) {
            val capturedImagePath = navController.currentBackStackEntry
                ?.savedStateHandle
                ?.get<String>("capturedImagePath")

            CreateReportScreen(
                onNavigateToCamera = {
                    navController.navigate("camera")
                },
                onReportSaved = {
                    navController.navigate("saved_reports") {
                        popUpTo("weather") { inclusive = false }
                    }
                },
                onBack = {
                    navController.popBackStack()
                },
                capturedImagePath = capturedImagePath
            )
        }

        composable("camera") {
            CameraScreen(
                onImageCaptured = { imagePath ->
                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set("capturedImagePath", imagePath)
                    navController.popBackStack()
                },
                onClose = {
                    navController.popBackStack()
                }
            )
        }

        composable("saved_reports") {
            SavedReportsScreen(
                onBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
