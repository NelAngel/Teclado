package com.smarttouch.app.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.smarttouch.app.connection.ConnectionState

@Composable
fun ConnectionBanner(state: ConnectionState, onConnect: () -> Unit, modifier: Modifier = Modifier) {
    val connected = state is ConnectionState.Connected
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val text = when (state) {
                is ConnectionState.Connected -> "Conectado: ${state.deviceName} (${state.type.label})"
                is ConnectionState.Connecting -> "Conectando…"
                else -> "Sin conexión: nada se enviará"
            }
            Text(
                text,
                modifier = Modifier.weight(1f),
                color = if (connected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!connected) TextButton(onClick = onConnect) { Text("Conectar") }
        }
    }
}
