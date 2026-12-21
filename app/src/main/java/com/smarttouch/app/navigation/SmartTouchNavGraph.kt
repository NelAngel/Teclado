package com.smarttouch.app.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.smarttouch.app.ui.connections.ConnectionsScreen
import com.smarttouch.app.ui.remote.RemoteScreen
import com.smarttouch.app.ui.remote.RemoteTab
import com.smarttouch.app.ui.screens.PlaceholderScreen

@Composable
fun SmartTouchNavGraph() {
    val navController = rememberNavController()
    val back = { navController.popBackStack(); Unit }
    val toConnections = { navController.navigate(Destination.Connections.route) }
    val toSettings = { navController.navigate(Destination.Settings.route) }

    NavHost(navController = navController, startDestination = Destination.Home.route) {
        composable(Destination.Home.route) {
            RemoteScreen(
                initialTab = RemoteTab.MOUSE,
                onOpenConnections = toConnections,
                onOpenSettings = toSettings,
            )
        }
        composable(Destination.Touchpad.route) {
            RemoteScreen(
                initialTab = RemoteTab.MOUSE,
                onOpenConnections = toConnections,
                onOpenSettings = toSettings,
            )
        }
        composable(Destination.Keyboard.route) {
            RemoteScreen(
                initialTab = RemoteTab.KEYBOARD,
                onOpenConnections = toConnections,
                onOpenSettings = toSettings,
            )
        }
        composable(Destination.Multimedia.route) {
            RemoteScreen(
                initialTab = RemoteTab.MULTIMEDIA,
                onOpenConnections = toConnections,
                onOpenSettings = toSettings,
            )
        }
        composable(Destination.Movement.route) {
            RemoteScreen(
                initialTab = RemoteTab.MOVEMENT,
                onOpenConnections = toConnections,
                onOpenSettings = toSettings,
            )
        }
        composable(Destination.Connections.route) {
            ConnectionsScreen(onBack = back)
        }
        composable(Destination.Settings.route) {
            PlaceholderScreen(title = Destination.Settings.title, onBack = back)
        }
    }
}
