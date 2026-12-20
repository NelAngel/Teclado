package com.smarttouch.app.ui.multimedia

import android.os.SystemClock
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

@Composable
fun MultimediaPanel(
    connection: ConnectionState,
    onConnect: () -> Unit,
    onSend: (InputEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var playing by remember { mutableStateOf(false) }
    var lastActionAt by remember { mutableStateOf(0L) }

    // Un solo evento por toque: evita que play/pausa se envíe dos veces y se anule.
    fun once(key: MediaKey) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastActionAt < 180L) return
        lastActionAt = now
        if (key == MediaKey.PLAY_PAUSE) playing = !playing
        if (key == MediaKey.STOP) playing = false
        onSend(InputEvent.Media(key))
    }

    fun hold(key: MediaKey) = onSend(InputEvent.Media(key))

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp).padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            Box(
                modifier = Modifier
                    .size(128.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.32f),
                                Black,
                            ),
                        ),
                    )
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(54.dp),
                )
            }

            Text(
                if (playing) "REPRODUCIENDO" else "EN PAUSA",
                style = MaterialTheme.typography.labelMedium,
                color = if (playing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                MediaButton(Icons.Filled.SkipPrevious, "Anterior", 64.dp) { once(MediaKey.PREVIOUS) }
                MediaButton(
                    if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    if (playing) "Pausa" else "Reproducir",
                    94.dp,
                    accent = true,
                ) { once(MediaKey.PLAY_PAUSE) }
                MediaButton(Icons.Filled.SkipNext, "Siguiente", 64.dp) { once(MediaKey.NEXT) }
            }

            MediaButton(Icons.Filled.Stop, "Detener", 54.dp) { once(MediaKey.STOP) }

            Text(
                "ANTERIOR  ·  PLAY / PAUSA  ·  SIGUIENTE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 1.sp,
            )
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
                    onTrigger = { hold(MediaKey.VOLUME_DOWN) },
                )
                KeyCap(
                    label = "SILENCIO",
                    modifier = Modifier.weight(1.4f).height(52.dp),
                ) { hold(MediaKey.MUTE) }
                HoldKey(
                    label = "+",
                    modifier = Modifier.weight(1f).height(52.dp),
                    onTrigger = { hold(MediaKey.VOLUME_UP) },
                )
            }
        }
    }
}

/** Botón circular multimedia con respuesta visual al pulsar. */
@Composable
private fun MediaButton(
    icon: ImageVector,
    label: String,
    size: Dp,
    accent: Boolean = false,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, label = "mediaButtonScale")

    val bg = if (accent) MaterialTheme.colorScheme.primary else SurfaceElevated
    val fg = if (accent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val border = if (accent) MaterialTheme.colorScheme.primary else StrokeColor

    Box(
        modifier = Modifier
            .size(size)
            .scale(scale)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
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
