package com.smarttouch.app.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.smarttouch.app.ui.connections.ConnectionsScreen
import com.smarttouch.app.ui.home.HomeScreen
import com.smarttouch.app.ui.screens.PlaceholderScreen

@Composable
fun SmartTouchNavGraph() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Destination.Home.route) {
        composable(Destination.Home.route) {
            HomeScreen(onNavigate = { navController.navigate(it.route) })
        }
        composable(Destination.Connections.route) {
            ConnectionsScreen(onBack = { navController.popBackStack() })
        }
        listOf(
            Destination.Touchpad,
            Destination.Keyboard,
            Destination.Multimedia,
            Destination.Settings,
        ).forEach { dest ->
            composable(dest.route) {
                PlaceholderScreen(title = dest.title, onBack = { navController.popBackStack() })
            }
        }
    }
}
