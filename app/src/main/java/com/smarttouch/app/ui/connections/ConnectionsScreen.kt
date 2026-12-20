package com.smarttouch.app.ui.connections

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smarttouch.app.connection.ConnectionState
import com.smarttouch.app.connection.bluetooth.BtDevice
import com.smarttouch.app.connection.bluetooth.BtStatus
import com.smarttouch.app.connection.wifi.DiscoveredHost
import com.smarttouch.app.connection.wifi.WifiProtocol

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectionsScreen(
    onBack: () -> Unit,
    viewModel: ConnectionsViewModel = hiltViewModel(),
) {
    val connection by viewModel.connection.collectAsStateWithLifecycle()
    val hosts by viewModel.hosts.collectAsStateWithLifecycle()
    val btStatus by viewModel.btStatus.collectAsStateWithLifecycle()
    val bonded by viewModel.bonded.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }

    DisposableEffect(Unit) {
        viewModel.startScan()
        onDispose { viewModel.stopScan() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Conexiones") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            StatusCard(
                state = connection,
                onDisconnect = viewModel::disconnect,
                onTestMouse = viewModel::testMouse,
                onTestText = viewModel::testText,
            )
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Wi-Fi") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Bluetooth") })
            }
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

@Composable
private fun StatusCard(
    state: ConnectionState,
    onDisconnect: () -> Unit,
    onTestMouse: () -> Unit,
    onTestText: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (state) {
                ConnectionState.Disconnected ->
                    Text("Sin conexión", style = MaterialTheme.typography.titleMedium)
                is ConnectionState.Connecting ->
                    Text("Conectando a ${state.target}…", style = MaterialTheme.typography.titleMedium)
                is ConnectionState.Failed -> {
                    Text("No se pudo conectar", style = MaterialTheme.typography.titleMedium)
                    Text(state.message, color = MaterialTheme.colorScheme.error)
                }
                is ConnectionState.Connected -> {
                    Text("Conectado: ${state.deviceName}", style = MaterialTheme.typography.titleMedium)
                    Text(state.type.label, color = MaterialTheme.colorScheme.primary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onTestMouse) { Text("Probar mouse") }
                        OutlinedButton(onClick = onTestText) { Text("Probar texto") }
                    }
                    Button(onClick = onDisconnect, modifier = Modifier.fillMaxWidth()) { Text("Desconectar") }
                }
            }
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
        Text("Equipos encontrados", style = MaterialTheme.typography.titleSmall)
        if (hosts.isEmpty()) {
            Text(
                "Buscando receptores en tu red… Ejecuta el receptor en el PC (mismo Wi-Fi) o escribe la IP abajo.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        hosts.forEach { found ->
            OutlinedButton(
                onClick = { host = found.host; port = found.port.toString() },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("${found.name}  (${found.host})") }
        }

        OutlinedTextField(
            value = host, onValueChange = { host = it },
            label = { Text("IP del equipo") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = port, onValueChange = { port = it.filter(Char::isDigit) },
                label = { Text("Puerto") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = pin, onValueChange = { pin = it.filter(Char::isDigit) },
                label = { Text("PIN") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.weight(1f),
            )
        }
        val portNumber = port.toIntOrNull()
        Button(
            onClick = { onConnect(host, portNumber ?: WifiProtocol.DEFAULT_PORT, pin) },
            enabled = !busy && host.isNotBlank() && pin.isNotBlank() && portNumber != null,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Conectar por Wi-Fi") }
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
        when (status) {
            BtStatus.Idle, BtStatus.Starting ->
                Text("Preparando Bluetooth…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            BtStatus.Ready ->
                Text("Listo. El teléfono ya puede actuar como teclado y mouse.", color = MaterialTheme.colorScheme.primary)
            is BtStatus.Unavailable -> {
                Text(status.reason, color = MaterialTheme.colorScheme.error)
                OutlinedButton(onClick = onStart, modifier = Modifier.fillMaxWidth()) { Text("Reintentar") }
            }
        }

        Text(
            "1. Pulsa «Hacer visible» y, en el PC, busca este teléfono y empareja.\n" +
                "2. Vuelve aquí, actualiza la lista y toca el equipo para conectar.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    context.startActivity(
                        Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE)
                            .putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 120)
                    )
                },
                modifier = Modifier.weight(1f),
            ) { Text("Hacer visible") }
            OutlinedButton(
                onClick = { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) },
                modifier = Modifier.weight(1f),
            ) { Text("Ajustes BT") }
        }

        Text("Equipos emparejados", style = MaterialTheme.typography.titleSmall)
        if (bonded.isEmpty()) {
            Text("Ninguno todavía.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        bonded.forEach { device ->
            OutlinedButton(
                onClick = { onConnect(device.address) },
                enabled = status == BtStatus.Ready && !busy,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(device.name) }
        }
        OutlinedButton(onClick = onRefresh, modifier = Modifier.fillMaxWidth()) { Text("Actualizar lista") }
    }
}
