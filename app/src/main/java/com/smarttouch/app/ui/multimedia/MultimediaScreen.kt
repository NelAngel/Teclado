package com.smarttouch.app.ui.multimedia

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.smarttouch.app.connection.ConnectionState
import com.smarttouch.app.connection.InputEvent
import com.smarttouch.app.connection.MediaKey
import com.smarttouch.app.ui.common.ConnectionNotice
import com.smarttouch.app.ui.common.HoldKey
import com.smarttouch.app.ui.common.KeyCap
import com.smarttouch.app.ui.common.RemoteCard
import com.smarttouch.app.ui.common.SectionLabel
import com.smarttouch.core.theme.Black
import com.smarttouch.core.theme.StrokeColor
import com.smarttouch.core.theme.SurfaceElevated
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MultimediaPanel(
    connection: ConnectionState,
    onConnect: () -> Unit,
    onSend: (InputEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    fun media(key: MediaKey) = onSend(InputEvent.Media(key))

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp).padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ConnectionNotice(connection, onConnect)
        SectionLabel("MULTIMEDIA")

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, StrokeColor, RoundedCornerShape(28.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            Box(
                modifier = Modifier
                    .size(124.dp)
                    .clip(CircleShape)
                    .background(Black)
                    .border(1.dp, StrokeColor, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(52.dp),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                RoundMediaKey(Icons.Filled.SkipPrevious, "Anterior", 62.dp) { media(MediaKey.PREVIOUS) }
                RoundMediaKey(Icons.Filled.PlayArrow, "Play / Pausa", 92.dp, accent = true) { media(MediaKey.PLAY_PAUSE) }
                RoundMediaKey(Icons.Filled.SkipNext, "Siguiente", 62.dp) { media(MediaKey.NEXT) }
            }

            RoundMediaKey(Icons.Filled.Stop, "Detener", 54.dp) { media(MediaKey.STOP) }
        }

        RemoteCard {
            SectionLabel("VOLUMEN")
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HoldKey(
                    label = "−",
                    modifier = Modifier.weight(1f).height(52.dp),
                    onTrigger = { media(MediaKey.VOLUME_DOWN) },
                )
                KeyCap(
                    label = "SILENCIO",
                    modifier = Modifier.weight(1.4f).height(52.dp),
                ) { media(MediaKey.MUTE) }
                HoldKey(
                    label = "+",
                    modifier = Modifier.weight(1f).height(52.dp),
                    onTrigger = { media(MediaKey.VOLUME_UP) },
                )
            }
        }
    }
}

/** Botón circular multimedia; con [repeat] = true repite mientras se mantiene pulsado. */
@Composable
private fun RoundMediaKey(
    icon: ImageVector,
    label: String,
    size: Dp,
    accent: Boolean = false,
    repeat: Boolean = false,
    onTrigger: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val trigger by rememberUpdatedState(onTrigger)
    val bg = if (accent) MaterialTheme.colorScheme.primary else SurfaceElevated
    val fg = if (accent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val border = if (accent) MaterialTheme.colorScheme.primary else StrokeColor

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape)
            .pointerInput(repeat) {
                detectTapGestures(
                    onPress = {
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
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = fg,
            modifier = Modifier.size(size * 0.42f),
        )
    }
}
