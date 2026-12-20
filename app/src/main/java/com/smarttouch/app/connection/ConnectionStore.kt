package com.smarttouch.app.connection

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Última conexión usada, para reconectar al volver a abrir la app. */
sealed interface SavedConnection {
    data class Wifi(val host: String, val port: Int, val pin: String) : SavedConnection
    data class Bluetooth(val address: String) : SavedConnection
}

@Singleton
class ConnectionStore @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("smarttouch_connection", Context.MODE_PRIVATE)

    fun saveWifi(host: String, port: Int, pin: String) {
        prefs.edit()
            .putString(KEY_TYPE, TYPE_WIFI)
            .putString(KEY_HOST, host)
            .putInt(KEY_PORT, port)
            .putString(KEY_PIN, pin)
            .remove(KEY_ADDRESS)
            .apply()
    }

    fun saveBluetooth(address: String) {
        prefs.edit()
            .putString(KEY_TYPE, TYPE_BLUETOOTH)
            .putString(KEY_ADDRESS, address)
            .remove(KEY_HOST)
            .remove(KEY_PIN)
            .apply()
    }

    fun load(): SavedConnection? = when (prefs.getString(KEY_TYPE, null)) {
        TYPE_WIFI -> {
            val host = prefs.getString(KEY_HOST, null)
            val pin = prefs.getString(KEY_PIN, null)
            if (host.isNullOrBlank() || pin.isNullOrBlank()) {
                null
            } else {
                SavedConnection.Wifi(host, prefs.getInt(KEY_PORT, 8765), pin)
            }
        }
        TYPE_BLUETOOTH -> prefs.getString(KEY_ADDRESS, null)?.let { SavedConnection.Bluetooth(it) }
        else -> null
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val KEY_TYPE = "type"
        const val KEY_HOST = "host"
        const val KEY_PORT = "port"
        const val KEY_PIN = "pin"
        const val KEY_ADDRESS = "address"
        const val TYPE_WIFI = "wifi"
        const val TYPE_BLUETOOTH = "bluetooth"
    }
}
