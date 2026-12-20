package com.smarttouch.app.connection

enum class ConnectionType(val label: String) { WIFI("Wi-Fi"), BLUETOOTH("Bluetooth") }

/** Un medio de transporte capaz de enviar eventos al equipo. */
interface InputTransport {
    val type: ConnectionType

    /** No bloquea: se puede llamar desde el hilo de UI a alta frecuencia. */
    fun send(event: InputEvent)

    fun close()
}

sealed interface ConnectionState {
    data object Disconnected : ConnectionState
    data class Connecting(val target: String, val type: ConnectionType) : ConnectionState
    data class Connected(val deviceName: String, val type: ConnectionType) : ConnectionState
    data class Failed(val message: String) : ConnectionState
}
