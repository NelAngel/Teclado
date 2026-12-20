package com.smarttouch.app.ui.multimedia

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smarttouch.app.connection.InputEvent
import com.smarttouch.app.connection.MediaKey
import com.smarttouch.app.ui.common.ConnectionBanner
import com.smarttouch.app.ui.remote.RemoteViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultimediaScreen(
    onBack: () -> Unit,
    onConnect: () -> Unit,
    viewModel: RemoteViewModel = hiltViewModel(),
) {
    val connection by viewModel.connection.collectAsStateWithLifecycle()
    fun media(key: MediaKey) = viewModel.send(InputEvent.Media(key))

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Multimedia") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            ConnectionBanner(connection, onConnect)

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                MediaButton(Icons.Filled.SkipPrevious, "Anterior") { media(MediaKey.PREVIOUS) }
                MediaButton(Icons.Filled.PlayArrow, "Play / Pausa") { media(MediaKey.PLAY_PAUSE) }
                MediaButton(Icons.Filled.SkipNext, "Siguiente") { media(MediaKey.NEXT) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                MediaButton(Icons.Filled.VolumeDown, "Vol −", repeat = true) { media(MediaKey.VOLUME_DOWN) }
                MediaButton(Icons.Filled.VolumeOff, "Silencio") { media(MediaKey.MUTE) }
                MediaButton(Icons.Filled.VolumeUp, "Vol +", repeat = true) { media(MediaKey.VOLUME_UP) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                MediaButton(Icons.Filled.Stop, "Detener") { media(MediaKey.STOP) }
            }
        }
    }
}

/** Botón redondo. Con [repeat] = true repite mientras se mantiene pulsado (volumen). */
@Composable
private fun MediaButton(
    icon: ImageVector,
    label: String,
    repeat: Boolean = false,
    onTrigger: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val trigger by rememberUpdatedState(onTrigger)

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            modifier = Modifier.size(76.dp).pointerInput(repeat) {
                detectTapGestures(onPress = {
                    val job = scope.launch {
                        trigger()
                        if (repeat) {
                            delay(400)
                            while (true) {
                                trigger()
                                delay(90)
                            }
                        }
                    }
                    tryAwaitRelease()
                    job.cancel()
                })
            },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
            }
        }
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
