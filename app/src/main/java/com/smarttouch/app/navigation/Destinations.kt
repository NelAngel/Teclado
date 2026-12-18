package com.smarttouch.app.navigation

enum class Destination(val route: String, val title: String) {
    Home("home", "Smart Touch"),
    Touchpad("touchpad", "Touchpad"),
    Keyboard("keyboard", "Teclado"),
    Multimedia("multimedia", "Multimedia"),
    Connections("connections", "Conexiones"),
    Settings("settings", "Ajustes"),
}
