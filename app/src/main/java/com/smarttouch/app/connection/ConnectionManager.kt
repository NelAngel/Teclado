package com.smarttouch.app.connection

import android.os.Build
import com.smarttouch.app.connection.bluetooth.BluetoothHidManager
import com.smarttouch.app.connection.bluetooth.BtLink
import com.smarttouch.app.connection.wifi.WifiTransport
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Punto único de conexión. Mantiene una sola conexión activa (Wi-Fi o Bluetooth)
 * y expone el estado a la UI. Las pantallas de entrada solo usan [send].
 */
@Singleton
class ConnectionManager @Inject constructor(
    private val wifiFactory: WifiTransport.Factory,
    val bluetooth: BluetoothHidManager,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val state: StateFlow<ConnectionState> = _state.asStateFlow()

    @Volatile private var active: InputTransport? = null
    private var wifiJob: Job? = null

    init {
        scope.launch { bluetooth.link.collect(::onBluetoothLink) }
    }

    fun send(event: InputEvent) {
        active?.send(event)
    }

    fun connectWifi(host: String, port: Int, pin: String) {
        disconnect()
        _state.value = ConnectionState.Connecting("$host:$port", ConnectionType.WIFI)
        wifiJob = scope.launch {
            val transport = wifiFactory.create(host.trim(), port, pin.trim(), Build.MODEL ?: "Android")
            transport.onClosed = { reason ->
                if (active === transport) {
                    active = null
                    _state.value = if (reason == null) ConnectionState.Disconnected
                    else ConnectionState.Failed(reason)
                }
            }
            try {
                val hostName = transport.open()
                active = transport
                _state.value = ConnectionState.Connected(hostName, ConnectionType.WIFI)
            } catch (e: CancellationException) {
                transport.close()
                throw e
            } catch (e: Exception) {
                transport.close()
                _state.value = ConnectionState.Failed(e.message ?: "No se pudo conectar")
            }
        }
    }

    fun connectBluetooth(address: String) {
        disconnect()
        val name = bluetooth.nameOf(address) ?: address
        _state.value = ConnectionState.Connecting(name, ConnectionType.BLUETOOTH)
        if (!bluetooth.connect(address)) {
            _state.value = ConnectionState.Failed("Bluetooth HID no está listo. Revisa permisos y que Bluetooth esté activo.")
        }
    }

    fun disconnect() {
        wifiJob?.cancel()
        wifiJob = null
        active?.close()
        active = null
        bluetooth.disconnect()
        _state.value = ConnectionState.Disconnected
    }

    private fun onBluetoothLink(link: BtLink) {
        when (link) {
            is BtLink.Connecting -> Unit // el estado Connecting ya lo puso connectBluetooth
            is BtLink.Connected -> {
                if (active !== bluetooth) active?.close()
                active = bluetooth
                _state.value = ConnectionState.Connected(link.name, ConnectionType.BLUETOOTH)
            }
            BtLink.Disconnected -> {
                val current = _state.value
                if (active === bluetooth) {
                    active = null
                    _state.value = ConnectionState.Disconnected
                } else if (current is ConnectionState.Connecting && current.type == ConnectionType.BLUETOOTH) {
                    _state.value = ConnectionState.Failed(
                        "No se pudo conectar. Empareja primero el teléfono desde el Bluetooth del equipo."
                    )
                }
            }
        }
    }
}
