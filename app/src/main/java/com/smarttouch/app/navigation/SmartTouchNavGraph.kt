package com.smarttouch.app.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.smarttouch.app.ui.connections.ConnectionsScreen
import com.smarttouch.app.ui.home.HomeScreen
import com.smarttouch.app.ui.keyboard.KeyboardScreen
import com.smarttouch.app.ui.multimedia.MultimediaScreen
import com.smarttouch.app.ui.screens.PlaceholderScreen
import com.smarttouch.app.ui.touchpad.TouchpadScreen

@Composable
fun SmartTouchNavGraph() {
    val navController = rememberNavController()
    val back = { navController.popBackStack(); Unit }
    val toConnections = { navController.navigate(Destination.Connections.route) }

    NavHost(navController = navController, startDestination = Destination.Home.route) {
        composable(Destination.Home.route) {
            HomeScreen(onNavigate = { navController.navigate(it.route) })
        }
        composable(Destination.Connections.route) {
            ConnectionsScreen(onBack = back)
        }
        composable(Destination.Touchpad.route) {
            TouchpadScreen(
                onBack = back,
                onConnect = toConnections,
                onOpenKeyboard = { navController.navigate(Destination.Keyboard.route) },
            )
        }
        composable(Destination.Keyboard.route) {
            KeyboardScreen(onBack = back, onConnect = toConnections)
        }
        composable(Destination.Multimedia.route) {
            MultimediaScreen(onBack = back, onConnect = toConnections)
        }
        composable(Destination.Settings.route) {
            PlaceholderScreen(title = Destination.Settings.title, onBack = back)
        }
    }
}
