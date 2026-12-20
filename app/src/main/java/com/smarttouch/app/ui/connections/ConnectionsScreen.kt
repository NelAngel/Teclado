package com.smarttouch.app.ui.connections

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smarttouch.app.connection.ConnectionState
import com.smarttouch.app.connection.bluetooth.BtDevice
import com.smarttouch.app.connection.bluetooth.BtStatus
import com.smarttouch.app.connection.wifi.DiscoveredHost
import com.smarttouch.app.connection.wifi.WifiProtocol
import com.smarttouch.app.ui.common.RemoteButton
import com.smarttouch.app.ui.common.RemoteCard
import com.smarttouch.app.ui.common.ScreenHeader
import com.smarttouch.app.ui.common.SectionLabel
import com.smarttouch.app.ui.common.SegmentedControl
import com.smarttouch.core.theme.Gray
import com.smarttouch.core.theme.Success

@Composable
fun ConnectionsScreen(
    onBack: () -> Unit,
    viewModel: ConnectionsViewModel = hiltViewModel(),
) {
    val connection by viewModel.connection.collectAsStateWithLifecycle()
    val hosts by viewModel.hosts.collectAsStateWithLifecycle()
    val btStatus by viewModel.btStatus.collectAsStateWithLifecycle()
    val bonded by viewModel.bonded.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(0) }

    DisposableEffect(Unit) {
        viewModel.startScan()
        onDispose { viewModel.stopScan() }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { ScreenHeader(title = "Conexiones", onBack = onBack) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            StatusCard(
                state = connection,
                onDisconnect = viewModel::disconnect,
                onTestMouse = viewModel::testMouse,
                onTestText = viewModel::testText,
            )
            SegmentedControl(
                options = listOf(0 to "Wi-Fi", 1 to "Bluetooth"),
                selected = tab,
                onSelect = { tab = it },
                modifier = Modifier.fillMaxWidth(),
            )
            RemoteCard {
                if (tab == 0) {
                    WifiSection(
                        hosts = hosts,
                        busy = connection is ConnectionState.Connecting,
                        onConnect = viewModel::connectWifi,
                    )
                } else {
                    BluetoothSection(
                        status = btStatus,
                        bonded = bonded,
                        busy = connection is ConnectionState.Connecting,
                        onStart = viewModel::startBluetooth,
                        onRefresh = viewModel::refreshBonded,
                        onConnect = viewModel::connectBluetooth,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusCard(
    state: ConnectionState,
    onDisconnect: () -> Unit,
    onTestMouse: () -> Unit,
    onTestText: () -> Unit,
) {
    val dotColor = when (state) {
        is ConnectionState.Connected -> Success
        is ConnectionState.Connecting -> MaterialTheme.colorScheme.primary
        is ConnectionState.Failed -> MaterialTheme.colorScheme.error
        else -> Gray
    }
    RemoteCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(dotColor))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                when (state) {
                    ConnectionState.Disconnected -> {
                        Text("Sin conexión", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Elige Wi-Fi o Bluetooth abajo para conectar el equipo",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    is ConnectionState.Connecting -> {
                        Text("Conectando…", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(state.target, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    is ConnectionState.Failed -> {
                        Text("No se pudo conectar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(state.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    is ConnectionState.Connected -> {
                        Text(state.deviceName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Conectado por ${state.type.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
        if (state is ConnectionState.Connected) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                RemoteButton("Probar mouse", Modifier.weight(1f), onClick = onTestMouse)
                RemoteButton("Probar texto", Modifier.weight(1f), onClick = onTestText)
            }
            RemoteButton(
                text = "Desconectar",
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                onClick = onDisconnect,
            )
        }
    }
}

@Composable
private fun WifiSection(
    hosts: List<DiscoveredHost>,
    busy: Boolean,
    onConnect: (String, Int, String) -> Unit,
) {
    var host by rememberSaveable { mutableStateOf("") }
    var port by rememberSaveable { mutableStateOf(WifiProtocol.DEFAULT_PORT.toString()) }
    var pin by rememberSaveable { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionLabel("EQUIPOS ENCONTRADOS")
        if (hosts.isEmpty()) {
            Text(
                "Buscando receptores en tu red… Ejecuta el receptor en el PC (mismo Wi-Fi) o escribe la IP abajo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        hosts.forEach { found ->
            RemoteButton(
                text = "${found.name}  ·  ${found.host}",
                modifier = Modifier.fillMaxWidth(),
                onClick = { host = found.host; port = found.port.toString() },
            )
        }

        OutlinedTextField(
            value = host,
            onValueChange = { host = it },
            label = { Text("IP del equipo") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = port,
                onValueChange = { port = it.filter(Char::isDigit) },
                label = { Text("Puerto") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = pin,
                onValueChange = { pin = it.filter(Char::isDigit) },
                label = { Text("PIN") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.weight(1f),
            )
        }
        val portNumber = port.toIntOrNull()
        RemoteButton(
            text = "Conectar por Wi-Fi",
            modifier = Modifier.fillMaxWidth(),
            primary = true,
            enabled = !busy && host.isNotBlank() && pin.isNotBlank() && portNumber != null,
            onClick = { onConnect(host, portNumber ?: WifiProtocol.DEFAULT_PORT, pin) },
        )
    }
}

@Composable
private fun BluetoothSection(
    status: BtStatus,
    bonded: List<BtDevice>,
    busy: Boolean,
    onStart: () -> Unit,
    onRefresh: () -> Unit,
    onConnect: (String) -> Unit,
) {
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { onStart() }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_ADVERTISE)
            )
        } else {
            onStart()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionLabel("ESTADO")
        when (status) {
            BtStatus.Idle, BtStatus.Starting ->
                Text("Preparando Bluetooth…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            BtStatus.Ready ->
                Text(
                    "Listo. El teléfono ya puede actuar como teclado y mouse.",
                    color = MaterialTheme.colorScheme.primary,
                )
            is BtStatus.Unavailable -> {
                Text(status.reason, color = MaterialTheme.colorScheme.error)
                RemoteButton("Reintentar", modifier = Modifier.fillMaxWidth(), onClick = onStart)
            }
        }

        Text(
            "1. Pulsa «Hacer visible» y, en el PC, busca este teléfono y empareja.\n" +
                "2. Vuelve aquí, actualiza la lista y toca el equipo para conectar.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RemoteButton(
                text = "Hacer visible",
                modifier = Modifier.weight(1f),
                onClick = {
                    context.startActivity(
                        Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE)
                            .putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 120)
                    )
                },
            )
            RemoteButton(
                text = "Ajustes BT",
                modifier = Modifier.weight(1f),
                onClick = { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) },
            )
        }

        SectionLabel("EQUIPOS EMPAREJADOS")
        if (bonded.isEmpty()) {
            Text("Ninguno todavía.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        bonded.forEach { device ->
            RemoteButton(
                text = device.name,
                modifier = Modifier.fillMaxWidth(),
                enabled = status == BtStatus.Ready && !busy,
                onClick = { onConnect(device.address) },
            )
        }
        RemoteButton(
            text = "Actualizar lista",
            modifier = Modifier.fillMaxWidth(),
            onClick = onRefresh,
        )
    }
}
