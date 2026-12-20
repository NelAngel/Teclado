package com.smarttouch.app.connection

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.ContextCompat
import com.smarttouch.app.connection.bluetooth.BluetoothHidManager
import com.smarttouch.app.connection.bluetooth.BtLink
import com.smarttouch.app.connection.bluetooth.BtStatus
import com.smarttouch.app.connection.wifi.WifiTransport
import com.smarttouch.app.service.ConnectionService
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.ThreadFactory
import java.util.concurrent.TimeUnit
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Frecuencia máxima de reportes de movimiento (~60 Hz); el primer movimiento se envía al instante. */
private const val MOVE_INTERVAL_NS = 16_000_000L

/**
 * Punto único de conexión. Mantiene una sola conexión activa (Wi-Fi o Bluetooth)
 * y expone el estado a la UI. Las pantallas de entrada solo usan [send].
 *
 * Los movimientos del touchpad se agrupan en un hilo dedicado para evitar saturar
 * la cola de Bluetooth/WebSocket cuando la pantalla táctil muestrea a 120-240 Hz.
 */
@Singleton
class ConnectionManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val wifiFactory: WifiTransport.Factory,
    private val store: ConnectionStore,
    val bluetooth: BluetoothHidManager,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val state: StateFlow<ConnectionState> = _state.asStateFlow()

    @Volatile private var active: InputTransport? = null
    private var wifiJob: Job? = null

    // Un solo hilo conserva el orden entre movimientos, clics y teclas.
    private val sender = ScheduledThreadPoolExecutor(
        1,
        ThreadFactory { r -> Thread(r, "smarttouch-input").apply { isDaemon = true } },
    ).apply { setRemoveOnCancelPolicy(true) }

    private val moveLock = Any()
    private var pendingDx = 0
    private var pendingDy = 0
    private var pendingTransport: InputTransport? = null
    private var moveFlushScheduled = false
    private var lastMoveFlushNs = System.nanoTime() - MOVE_INTERVAL_NS

    init {
        scope.launch { bluetooth.link.collect(::onBluetoothLink) }
        scope.launch {
            _state.collect { state ->
                // Solo se arranca al conectar; las paradas son explícitas para no
                // cancelar el reinicio automático del servicio tras matar el proceso.
                if (state is ConnectionState.Connected) startConnectionService()
            }
        }
    }

    /** Reconecta la última conexión guardada (por ejemplo, tras reiniciar el proceso). */
    fun restoreLastConnection() {
        if (_state.value !is ConnectionState.Disconnected) return
        when (val saved = store.load()) {
            is SavedConnection.Wifi -> connectWifi(saved.host, saved.port, saved.pin)
            is SavedConnection.Bluetooth -> {
                bluetooth.start()
                scope.launch {
                    val status = withTimeoutOrNull(5_000) {
                        bluetooth.status.first {
                            it is BtStatus.Ready || it is BtStatus.Unavailable
                        }
                    }
                    if (status is BtStatus.Ready) {
                        connectBluetooth(saved.address)
                    } else {
                        _state.value = ConnectionState.Failed(
                            (status as? BtStatus.Unavailable)?.reason
                                ?: "Bluetooth no disponible para reconectar",
                        )
                        stopConnectionService()
                    }
                }
            }
            null -> stopConnectionService()
        }
    }

    private fun startConnectionService() {
        val intent = Intent(context, ConnectionService::class.java)
        try {
            ContextCompat.startForegroundService(context, intent)
        } catch (_: Exception) {
            // Android 12+ puede bloquear el arranque si la app está en segundo plano.
        }
    }

    private fun stopConnectionService() {
        context.stopService(Intent(context, ConnectionService::class.java))
    }

    fun send(event: InputEvent) {
        if (event is InputEvent.MouseMove) {
            if (event.dx == 0 && event.dy == 0) return
            val transport = active ?: return
            var immediate = false
            var delayNs = 0L
            synchronized(moveLock) {
                if (pendingTransport !== transport) {
                    pendingDx = 0
                    pendingDy = 0
                    pendingTransport = transport
                }
                pendingDx += event.dx
                pendingDy += event.dy
                if (moveFlushScheduled) return
                moveFlushScheduled = true
                val elapsed = System.nanoTime() - lastMoveFlushNs
                if (elapsed >= MOVE_INTERVAL_NS) {
                    immediate = true
                } else {
                    delayNs = MOVE_INTERVAL_NS - elapsed
                }
            }
            if (immediate) sender.execute { flushMove() }
            else sender.schedule({ flushMove() }, delayNs, TimeUnit.NANOSECONDS)
            return
        }

        val transport = active ?: return
        var dx = 0
        var dy = 0
        synchronized(moveLock) {
            if (pendingTransport === transport) {
                dx = pendingDx
                dy = pendingDy
                pendingDx = 0
                pendingDy = 0
                pendingTransport = null
            }
        }
        // El movimiento pendiente va antes que el clic/tecla para no romper arrastres.
        sender.execute {
            if (dx != 0 || dy != 0) transport.send(InputEvent.MouseMove(dx, dy))
            transport.send(event)
        }
    }

    private fun flushMove() {
        val transport: InputTransport?
        val dx: Int
        val dy: Int
        synchronized(moveLock) {
            transport = pendingTransport
            dx = pendingDx
            dy = pendingDy
            pendingDx = 0
            pendingDy = 0
            pendingTransport = null
            moveFlushScheduled = false
            if (dx != 0 || dy != 0) lastMoveFlushNs = System.nanoTime()
        }
        if (transport != null && transport === active && (dx != 0 || dy != 0)) {
            transport.send(InputEvent.MouseMove(dx, dy))
        }
    }

    private fun clearPendingMoves() {
        synchronized(moveLock) {
            pendingDx = 0
            pendingDy = 0
            pendingTransport = null
        }
    }

    fun connectWifi(host: String, port: Int, pin: String) {
        disconnect(clearSaved = false)
        store.saveWifi(host.trim(), port, pin.trim())
        _state.value = ConnectionState.Connecting("$host:$port", ConnectionType.WIFI)
        wifiJob = scope.launch {
            val transport = wifiFactory.create(host.trim(), port, pin.trim(), Build.MODEL ?: "Android")
            transport.onClosed = { reason ->
                if (active === transport) {
                    active = null
                    clearPendingMoves()
                    _state.value = if (reason == null) ConnectionState.Disconnected
                    else ConnectionState.Failed(reason)
                    stopConnectionService()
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
                stopConnectionService()
            }
        }
    }

    fun connectBluetooth(address: String) {
        disconnect(clearSaved = false)
        store.saveBluetooth(address)
        val name = bluetooth.nameOf(address) ?: address
        _state.value = ConnectionState.Connecting(name, ConnectionType.BLUETOOTH)
        if (!bluetooth.connect(address)) {
            _state.value = ConnectionState.Failed("Bluetooth HID no está listo. Revisa permisos y que Bluetooth esté activo.")
            stopConnectionService()
        }
    }

    fun disconnect() = disconnect(clearSaved = true)

    private fun disconnect(clearSaved: Boolean) {
        wifiJob?.cancel()
        wifiJob = null
        active?.close()
        active = null
        clearPendingMoves()
        bluetooth.disconnect()
        _state.value = ConnectionState.Disconnected
        if (clearSaved) {
            store.clear()
            stopConnectionService()
        }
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
                    clearPendingMoves()
                    _state.value = ConnectionState.Disconnected
                    stopConnectionService()
                } else if (current is ConnectionState.Connecting && current.type == ConnectionType.BLUETOOTH) {
                    _state.value = ConnectionState.Failed(
                        "No se pudo conectar. Empareja primero el teléfono desde el Bluetooth del equipo."
                    )
                    stopConnectionService()
                }
            }
        }
    }
}
