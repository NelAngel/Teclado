package com.smarttouch.app.ui.touchpad

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smarttouch.app.connection.InputEvent
import com.smarttouch.app.connection.MouseButton
import com.smarttouch.app.ui.common.ConnectionBanner
import com.smarttouch.app.ui.remote.RemoteViewModel
import kotlin.math.hypot

private const val DOUBLE_TAP_MS = 300L
private const val TAP_MS = 250L
private const val SCROLL_STEP_PX = 18f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TouchpadScreen(
    onBack: () -> Unit,
    onConnect: () -> Unit,
    onOpenKeyboard: () -> Unit,
    viewModel: RemoteViewModel = hiltViewModel(),
) {
    val connection by viewModel.connection.collectAsStateWithLifecycle()
    var sensitivity by rememberSaveable { mutableStateOf(1.5f) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Touchpad") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Atrás")
                    }
                },
                actions = { TextButton(onClick = onOpenKeyboard) { Text("Teclado") } },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ConnectionBanner(connection, onConnect)

            TouchSurface(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                sensitivity = sensitivity,
                onEvent = viewModel::send,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ClickButton("Clic izq.", Modifier.weight(2f)) { viewModel.click(MouseButton.LEFT) }
                ClickButton("Medio", Modifier.weight(1f)) { viewModel.click(MouseButton.MIDDLE) }
                ClickButton("Clic der.", Modifier.weight(2f)) { viewModel.click(MouseButton.RIGHT) }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Velocidad", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(
                    value = sensitivity,
                    onValueChange = { sensitivity = it },
                    valueRange = 0.5f..4f,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private fun RemoteViewModel.click(button: MouseButton) {
    send(InputEvent.MouseButtonEvent(button, true))
    send(InputEvent.MouseButtonEvent(button, false))
}

@Composable
private fun ClickButton(label: String, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = modifier.height(56.dp)) { Text(label) }
}

@Composable
private fun TouchSurface(modifier: Modifier, sensitivity: Float, onEvent: (InputEvent) -> Unit) {
    val sens by rememberUpdatedState(sensitivity)
    val send by rememberUpdatedState(onEvent)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .pointerInput(Unit) { touchpadGestures({ sens }, { send(it) }) },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "Desliza para mover el cursor\n" +
                "Toca: clic · Dos dedos: scroll\n" +
                "Toca con dos dedos: clic derecho\n" +
                "Toca y, enseguida, arrastra: arrastrar",
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(24.dp),
        )
    }
}

/**
 * Gestos del touchpad:
 *  - 1 dedo: mover (con aceleración suave)
 *  - toque corto: clic izquierdo; 2 dedos: clic derecho; 3 dedos: clic medio
 *  - 2 dedos moviéndose: scroll
 *  - toque corto y, de inmediato, otro toque que se arrastra: arrastrar con el botón izquierdo pulsado
 */
private suspend fun PointerInputScope.touchpadGestures(
    sensitivity: () -> Float,
    send: (InputEvent) -> Unit,
) {
    var lastTapUp = 0L

    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val slop = viewConfiguration.touchSlop
        val dragMode = down.uptimeMillis - lastTapUp < DOUBLE_TAP_MS

        var lastTime = down.uptimeMillis
        var maxPointers = 1
        var moved = 0f
        var held = false
        var accX = 0f
        var accY = 0f
        var scrollX = 0f
        var scrollY = 0f

        do {
            val event = awaitPointerEvent()
            val pressed = event.changes.filter { it.pressed }
            lastTime = event.changes.maxOf { it.uptimeMillis }
            maxPointers = maxOf(maxPointers, pressed.size)

            if (pressed.size == 1 && maxPointers == 1) {
                val d = pressed[0].positionChange()
                val speed = hypot(d.x, d.y)
                moved += speed
                val gain = sensitivity() * (1f + minOf(speed / 25f, 1.5f))
                accX += d.x * gain
                accY += d.y * gain
                if (moved > slop) { // evita mover el cursor en un simple toque
                    if (dragMode && !held) {
                        held = true
                        send(InputEvent.MouseButtonEvent(MouseButton.LEFT, true))
                    }
                    val ix = accX.toInt()
                    val iy = accY.toInt()
                    if (ix != 0 || iy != 0) {
                        send(InputEvent.MouseMove(ix, iy))
                        accX -= ix
                        accY -= iy
                    }
                }
            } else if (pressed.size >= 2) {
                val avgX = pressed.map { it.positionChange().x }.average().toFloat()
                val avgY = pressed.map { it.positionChange().y }.average().toFloat()
                moved += hypot(avgX, avgY)
                if (moved > slop) {
                    scrollX += avgX
                    scrollY += avgY
                    val nx = (scrollX / SCROLL_STEP_PX).toInt()
                    val ny = (scrollY / SCROLL_STEP_PX).toInt()
                    if (nx != 0 || ny != 0) {
                        send(InputEvent.Scroll(dx = -nx, dy = ny))
                        scrollX -= nx * SCROLL_STEP_PX
                        scrollY -= ny * SCROLL_STEP_PX
                    }
                }
            }
            event.changes.forEach { if (it.positionChanged()) it.consume() }
        } while (event.changes.any { it.pressed })

        val duration = lastTime - down.uptimeMillis
        when {
            held -> send(InputEvent.MouseButtonEvent(MouseButton.LEFT, false))
            moved <= slop && duration < TAP_MS -> {
                val button = when (maxPointers) {
                    1 -> MouseButton.LEFT
                    2 -> MouseButton.RIGHT
                    else -> MouseButton.MIDDLE
                }
                send(InputEvent.MouseButtonEvent(button, true))
                send(InputEvent.MouseButtonEvent(button, false))
                lastTapUp = if (maxPointers == 1) lastTime else 0L
            }
            else -> lastTapUp = 0L
        }
    }
}
