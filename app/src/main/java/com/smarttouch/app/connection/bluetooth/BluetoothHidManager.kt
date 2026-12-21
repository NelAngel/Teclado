package com.smarttouch.app.connection.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.smarttouch.app.connection.ConnectionType
import com.smarttouch.app.connection.InputEvent
import com.smarttouch.app.connection.InputTransport
import com.smarttouch.app.connection.KeyModifier
import com.smarttouch.app.connection.SpecialKey
import dagger.hilt.android.qualifiers.ApplicationContext
import java.text.Normalizer
import java.util.ArrayDeque
import java.util.concurrent.Executors
import java.util.concurrent.locks.ReentrantLock
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.concurrent.withLock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface BtStatus {
    data object Idle : BtStatus
    data object Starting : BtStatus
    data object Ready : BtStatus
    data class Unavailable(val reason: String) : BtStatus
}

sealed interface BtLink {
    data object Disconnected : BtLink
    data class Connecting(val name: String) : BtLink
    data class Connected(val name: String) : BtLink
}

data class BtDevice(val name: String, val address: String)

/**
 * El teléfono se hace pasar por un teclado+mouse Bluetooth (perfil HID Device, Android 9+).
 * Flujo: start() registra el perfil -> el usuario empareja el teléfono desde el equipo
 * -> connect(address) inicia la conexión HID con ese equipo.
 */
@SuppressLint("MissingPermission")
@Singleton
class BluetoothHidManager @Inject constructor(
    @ApplicationContext private val context: Context,
) : InputTransport {

    override val type = ConnectionType.BLUETOOTH

    private val adapter: BluetoothAdapter? =
        context.getSystemService(BluetoothManager::class.java)?.adapter

    // Callbacks de registro HID del sistema.
    private val executor = Executors.newSingleThreadExecutor()

    @Volatile private var hid: BluetoothHidDevice? = null
    @Volatile private var host: BluetoothDevice? = null
    @Volatile private var target: BluetoothDevice? = null
    @Volatile private var buttons = 0

    // Cola de reportes con un hilo propio: fusiona movimientos consecutivos para que
    // una conexión Bluetooth lenta no acumule retraso (el cursor no se queda atrás).
    private val queueLock = ReentrantLock()
    private val queueNotEmpty = queueLock.newCondition()
    private val reportQueue = ArrayDeque<InputEvent>()
    private val worker = Thread({ dispatchLoop() }, "smarttouch-hid").apply {
        isDaemon = true
        start()
    }

    private val _status = MutableStateFlow<BtStatus>(BtStatus.Idle)
    val status: StateFlow<BtStatus> = _status.asStateFlow()

    private val _link = MutableStateFlow<BtLink>(BtLink.Disconnected)
    val link: StateFlow<BtLink> = _link.asStateFlow()

    fun hasPermission(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

    /** Registra el teléfono como dispositivo HID. Idempotente. */
    fun start() {
        val bt = adapter
        when {
            bt == null -> _status.value = BtStatus.Unavailable("Este dispositivo no tiene Bluetooth")
            !hasPermission() -> _status.value = BtStatus.Unavailable("Falta el permiso de Bluetooth")
            !bt.isEnabled -> _status.value = BtStatus.Unavailable("Activa Bluetooth y vuelve a intentar")
            hid != null -> _status.value = BtStatus.Ready
            _status.value == BtStatus.Starting -> Unit
            else -> {
                _status.value = BtStatus.Starting
                val ok = bt.getProfileProxy(context, serviceListener, BluetoothProfile.HID_DEVICE)
                if (!ok) _status.value = BtStatus.Unavailable("Este teléfono no soporta Bluetooth HID")
            }
        }
    }

    fun bondedDevices(): List<BtDevice> {
        if (!hasPermission()) return emptyList()
        return adapter?.bondedDevices.orEmpty()
            .map { BtDevice(it.name ?: it.address, it.address) }
            .sortedBy { it.name.lowercase() }
    }

    fun nameOf(address: String): String? =
        if (hasPermission()) runCatching { adapter?.getRemoteDevice(address)?.name }.getOrNull() else null

    fun connect(address: String): Boolean {
        val proxy = hid ?: return false
        val device = runCatching { adapter?.getRemoteDevice(address) }.getOrNull() ?: return false
        target = device
        _link.value = BtLink.Connecting(device.name ?: address)
        return proxy.connect(device)
    }

    fun disconnect() {
        clearQueue()
        val device = host ?: target ?: return
        hid?.disconnect(device)
        target = null
    }

    override fun close() = disconnect()

    override fun send(event: InputEvent) {
        if (hid == null || host == null) return
        if (event is InputEvent.MouseMove && event.dx == 0 && event.dy == 0) return
        queueLock.withLock {
            if (event is InputEvent.MouseMove) {
                val last = reportQueue.peekLast()
                if (last is InputEvent.MouseMove) {
                    reportQueue.removeLast()
                    val dx = last.dx + event.dx
                    val dy = last.dy + event.dy
                    if (dx != 0 || dy != 0) reportQueue.addLast(InputEvent.MouseMove(dx, dy))
                } else {
                    reportQueue.addLast(event)
                }
            } else {
                reportQueue.addLast(event)
            }
            queueNotEmpty.signalAll()
        }
    }

    private fun clearQueue() {
        queueLock.withLock { reportQueue.clear() }
    }

    private fun dispatchLoop() {
        while (!Thread.currentThread().isInterrupted) {
            val event = queueLock.withLock {
                while (reportQueue.isEmpty()) {
                    try {
                        queueNotEmpty.await()
                    } catch (_: InterruptedException) {
                        return
                    }
                }
                reportQueue.removeFirst()
            }
            val proxy = hid ?: continue
            val device = host ?: continue
            try {
                dispatch(proxy, device, event)
            } catch (_: SecurityException) {
                // permiso revocado en caliente
            }
        }
    }

    // ---- reportes -------------------------------------------------------------------------

    private fun dispatch(proxy: BluetoothHidDevice, device: BluetoothDevice, event: InputEvent) {
        when (event) {
            is InputEvent.MouseMove -> {
                var dx = event.dx
                var dy = event.dy
                while (dx != 0 || dy != 0) { // un reporte HID solo admite -127..127
                    val sx = dx.coerceIn(-127, 127)
                    val sy = dy.coerceIn(-127, 127)
                    mouse(proxy, device, sx, sy, 0)
                    dx -= sx
                    dy -= sy
                }
            }
            is InputEvent.MouseButtonEvent -> {
                buttons = if (event.pressed) buttons or event.button.mask else buttons and event.button.mask.inv()
                mouse(proxy, device, 0, 0, 0)
            }
            is InputEvent.Scroll -> mouse(proxy, device, 0, 0, event.dy.coerceIn(-127, 127))
            is InputEvent.Text -> event.text.forEach { c ->
                val mapped = HidKeyMap.forChar(c) ?: HidKeyMap.forChar(c.withoutDiacritics())
                mapped?.let { tap(proxy, device, it.usage, if (it.shift) KeyModifier.SHIFT.hidBit else 0) }
            }
            is InputEvent.Key -> {
                var mods = event.modifiers.fold(0) { acc, m -> acc or m.hidBit }
                if (event.key == SpecialKey.WIN) mods = mods or KeyModifier.META.hidBit
                tap(proxy, device, event.key.hid, mods)
            }
            is InputEvent.Shortcut -> HidKeyMap.forChar(event.char.lowercaseChar())?.let {
                tap(proxy, device, it.usage, event.modifiers.fold(0) { acc, m -> acc or m.hidBit })
            }
            is InputEvent.Media -> {
                // Windows y algunos hosts pierden la pulsación si los reportes van
                // pegados. Se envía un release previo, se mantiene la tecla 12 ms
                // y se suelta: así play/pausa, siguiente y anterior son fiables.
                proxy.sendReport(device, HidDescriptor.ID_CONSUMER, HidDescriptor.consumerReport(0))
                Thread.sleep(4)
                proxy.sendReport(device, HidDescriptor.ID_CONSUMER, HidDescriptor.consumerReport(event.key.usage))
                Thread.sleep(12)
                proxy.sendReport(device, HidDescriptor.ID_CONSUMER, HidDescriptor.consumerReport(0))
            }
        }
    }

    private fun mouse(proxy: BluetoothHidDevice, device: BluetoothDevice, dx: Int, dy: Int, wheel: Int) {
        proxy.sendReport(device, HidDescriptor.ID_MOUSE, HidDescriptor.mouseReport(buttons, dx, dy, wheel))
    }

    private fun tap(proxy: BluetoothHidDevice, device: BluetoothDevice, usage: Int, modifiers: Int) {
        proxy.sendReport(device, HidDescriptor.ID_KEYBOARD, HidDescriptor.keyboardReport(modifiers, usage))
        Thread.sleep(4)
        proxy.sendReport(device, HidDescriptor.ID_KEYBOARD, HidDescriptor.KEYBOARD_RELEASE)
        Thread.sleep(4)
    }

    // ---- callbacks del sistema ------------------------------------------------------------

    private val serviceListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
            if (profile != BluetoothProfile.HID_DEVICE) return
            val device = proxy as BluetoothHidDevice
            hid = device
            val sdp = BluetoothHidDeviceAppSdpSettings(
                "SDLYGANE TECLADO", "Teclado y mouse", "SDLYGANE TECLADO",
                BluetoothHidDevice.SUBCLASS1_COMBO, HidDescriptor.REPORT_MAP,
            )
            val registering = device.registerApp(sdp, null, null, executor, hidCallback)
            if (!registering) _status.value = BtStatus.Unavailable("El sistema no permitió registrar el teclado Bluetooth")
        }

        override fun onServiceDisconnected(profile: Int) {
            hid = null
            host = null
            target = null
            clearQueue()
            _status.value = BtStatus.Idle
            _link.value = BtLink.Disconnected
        }
    }

    private val hidCallback = object : BluetoothHidDevice.Callback() {
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
            _status.value = if (registered) BtStatus.Ready
            else BtStatus.Unavailable("Registro Bluetooth HID cancelado por el sistema")
        }

        override fun onConnectionStateChanged(device: BluetoothDevice, state: Int) {
            val name = device.name ?: device.address
            when (state) {
                BluetoothProfile.STATE_CONNECTING -> _link.value = BtLink.Connecting(name)
                BluetoothProfile.STATE_CONNECTED -> {
                    host = device
                    _link.value = BtLink.Connected(name)
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    if (host == null || host == device) {
                        host = null
                        buttons = 0
                        clearQueue()
                    }
                    _link.value = BtLink.Disconnected
                }
            }
        }
    }
}

/** Quita tildes y diéresis (á → a, ñ → n) para el mapa HID con distribución US. */
private fun Char.withoutDiacritics(): Char {
    val decomposed = Normalizer.normalize(toString(), Normalizer.Form.NFD)
    return decomposed.firstOrNull { it.code in 0x20..0x7E } ?: this
}
