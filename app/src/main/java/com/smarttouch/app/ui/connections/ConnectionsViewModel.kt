package com.smarttouch.app.ui.connections

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smarttouch.app.connection.ConnectionManager
import com.smarttouch.app.connection.InputEvent
import com.smarttouch.app.connection.bluetooth.BtDevice
import com.smarttouch.app.connection.wifi.DiscoveredHost
import com.smarttouch.app.connection.wifi.WifiDiscovery
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

@HiltViewModel
class ConnectionsViewModel @Inject constructor(
    private val manager: ConnectionManager,
    private val discovery: WifiDiscovery,
) : ViewModel() {

    val connection = manager.state
    val btStatus = manager.bluetooth.status

    private val _hosts = MutableStateFlow<List<DiscoveredHost>>(emptyList())
    val hosts: StateFlow<List<DiscoveredHost>> = _hosts.asStateFlow()

    private val _bonded = MutableStateFlow<List<BtDevice>>(emptyList())
    val bonded: StateFlow<List<BtDevice>> = _bonded.asStateFlow()

    private var scanJob: Job? = null

    fun startScan() {
        if (scanJob?.isActive == true) return
        scanJob = viewModelScope.launch {
            discovery.scan().catch { _hosts.value = emptyList() }.collect { _hosts.value = it }
        }
    }

    fun stopScan() {
        scanJob?.cancel()
        scanJob = null
    }

    fun connectWifi(host: String, port: Int, pin: String) = manager.connectWifi(host, port, pin)

    fun startBluetooth() {
        manager.bluetooth.start()
        refreshBonded()
    }

    fun refreshBonded() {
        _bonded.value = manager.bluetooth.bondedDevices()
    }

    fun connectBluetooth(address: String) = manager.connectBluetooth(address)

    fun disconnect() = manager.disconnect()

    // Pruebas rápidas para verificar la conexión antes de tener Touchpad/Teclado.
    fun testMouse() {
        viewModelScope.launch {
            val path = listOf(60 to 0, 0 to 60, -60 to 0, 0 to -60)
            path.forEach { (dx, dy) ->
                repeat(6) {
                    manager.send(InputEvent.MouseMove(dx / 6, dy / 6))
                    delay(15)
                }
            }
        }
    }

    fun testText() = manager.send(InputEvent.Text("Hola desde SDLYGANE TECLADO"))

    override fun onCleared() {
        stopScan()
    }
}
