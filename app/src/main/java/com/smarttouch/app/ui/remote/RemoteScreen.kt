package com.smarttouch.app.ui.remote

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smarttouch.app.ui.common.RemoteHeader
import com.smarttouch.app.ui.keyboard.KeyboardPanel
import com.smarttouch.app.ui.movement.MovementPanel
import com.smarttouch.app.ui.multimedia.MultimediaPanel
import com.smarttouch.app.ui.touchpad.MousePanel

enum class RemoteTab(val label: String, val icon: ImageVector) {
    MOUSE("Mouse", Icons.Filled.Mouse),
    KEYBOARD("Teclado", Icons.Filled.Keyboard),
    MULTIMEDIA("Media", Icons.Filled.MusicNote),
    MOVEMENT("Movimiento", Icons.Filled.SettingsRemote),
}

/** Control remoto unificado: mouse, teclado, multimedia y movimiento (mando tipo TV). */
@Composable
fun RemoteScreen(
    initialTab: RemoteTab = RemoteTab.MOUSE,
    onOpenConnections: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: RemoteViewModel = hiltViewModel(),
) {
    val connection by viewModel.connection.collectAsStateWithLifecycle()
    var tabName by rememberSaveable { mutableStateOf(initialTab.name) }
    val tab = RemoteTab.entries.firstOrNull { it.name == tabName } ?: RemoteTab.MOUSE

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            RemoteHeader(
                connection = connection,
                onConnect = onOpenConnections,
                onSettings = onOpenSettings,
            )
        },
        bottomBar = {
            RemoteTabBar(selected = tab, onSelect = { tabName = it.name })
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).padding(top = 4.dp)) {
            when (tab) {
                RemoteTab.MOUSE -> MousePanel(
                    connection = connection,
                    onConnect = onOpenConnections,
                    onSend = viewModel::send,
                    onClick = viewModel::click,
                )
                RemoteTab.KEYBOARD -> KeyboardPanel(
                    connection = connection,
                    onConnect = onOpenConnections,
                    onSend = viewModel::send,
                )
                RemoteTab.MULTIMEDIA -> MultimediaPanel(
                    connection = connection,
                    onConnect = onOpenConnections,
                    onSend = viewModel::send,
                )
                RemoteTab.MOVEMENT -> MovementPanel(
                    connection = connection,
                    onConnect = onOpenConnections,
                    onSend = viewModel::send,
                )
            }
        }
    }
}

@Composable
private fun RemoteTabBar(selected: RemoteTab, onSelect: (RemoteTab) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RemoteTab.entries.forEach { tab ->
            val active = tab == selected
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (active) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant,
                    )
                    .clickable { onSelect(tab) }
                    .padding(vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(
                    tab.icon,
                    contentDescription = tab.label,
                    tint = if (active) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    tab.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    color = if (active) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}
