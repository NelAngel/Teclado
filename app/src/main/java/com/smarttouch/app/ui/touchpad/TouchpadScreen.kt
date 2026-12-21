package com.smarttouch.app.ui.touchpad

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smarttouch.app.connection.ConnectionState
import com.smarttouch.app.connection.InputEvent
import com.smarttouch.app.connection.MouseButton
import com.smarttouch.app.ui.common.ConnectionNotice
import com.smarttouch.app.ui.common.HoldKey
import com.smarttouch.app.ui.common.KeyCap
import com.smarttouch.app.ui.common.SectionLabel
import com.smarttouch.app.ui.common.SegmentedControl
import com.smarttouch.core.theme.Orange
import com.smarttouch.core.theme.StrokeColor
import kotlin.math.hypot
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private const val DOUBLE_TAP_MS = 300L
private const val TAP_MS = 250L
private const val SCROLL_STEP_PX = 18f
private const val DEAD_ZONE = 0.16f
private const val MAX_SPEED_PX_PER_SEC = 1100f
private const val JOYSTICK_FRAME_MS = 16L

enum class MouseMode(val label: String) {
    TOUCHPAD("Touchpad"),
    JOYSTICK("Joystick"),
}

@Composable
fun MousePanel(
    connection: ConnectionState,
    onConnect: () -> Unit,
    onSend: (InputEvent) -> Unit,
    onClick: (MouseButton) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("smarttouch_settings", Context.MODE_PRIVATE) }
    var modeName by rememberSaveable { mutableStateOf(MouseMode.TOUCHPAD.name) }
    var sensitivity by rememberSaveable { mutableStateOf(prefs.getFloat("mouse_speed", 1.5f)) }
    val mode = MouseMode.valueOf(modeName)

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ConnectionNotice(connection, onConnect)

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SectionLabel("CONTROL DEL CURSOR")
                Text(
                    if (mode == MouseMode.JOYSTICK) "Joystick continuo" else "Touchpad por gestos",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            SegmentedControl(
                options = MouseMode.entries.map { it to it.label },
                selected = mode,
                onSelect = { modeName = it.name },
                modifier = Modifier.width(196.dp),
            )
        }

        Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.weight(1f).fillMaxHeight()) {
                when (mode) {
                    MouseMode.JOYSTICK -> JoystickPad(
                        modifier = Modifier.fillMaxSize(),
                        sensitivity = sensitivity,
                        onSend = onSend,
                    )
                    MouseMode.TOUCHPAD -> TouchSurface(
                        modifier = Modifier.fillMaxSize(),
                        sensitivity = sensitivity,
                        onEvent = onSend,
                    )
                }
            }
            ScrollRock(
                modifier = Modifier.width(64.dp).fillMaxHeight(),
                onSend = onSend,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Velocidad", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Slider(
                value = sensitivity,
                onValueChange = { sensitivity = it },
                onValueChangeFinished = {
                    prefs.edit().putFloat("mouse_speed", sensitivity).apply()
                },
                valueRange = 0.5f..4f,
                modifier = Modifier.weight(1f),
            )
            Text(
                "x%.1f".format(sensitivity),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            KeyCap("IZQ.", Modifier.weight(1.5f).height(58.dp)) { onClick(MouseButton.LEFT) }
            KeyCap("MEDIO", Modifier.weight(1f).height(58.dp)) { onClick(MouseButton.MIDDLE) }
            KeyCap("DER.", Modifier.weight(1.5f).height(58.dp)) { onClick(MouseButton.RIGHT) }
        }
    }
}

@Composable
private fun ScrollRock(modifier: Modifier, onSend: (InputEvent) -> Unit) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "RUEDA",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            textAlign = TextAlign.Center,
        )
        HoldKey(
            label = "▲",
            modifier = Modifier.weight(1f).fillMaxWidth(),
            onTrigger = { onSend(InputEvent.Scroll(dy = 2)) },
        )
        HoldKey(
            label = "▼",
            modifier = Modifier.weight(1f).fillMaxWidth(),
            onTrigger = { onSend(InputEvent.Scroll(dy = -2)) },
        )
    }
}

@Composable
private fun JoystickPad(
    modifier: Modifier,
    sensitivity: Float,
    onSend: (InputEvent) -> Unit,
) {
    var vector by remember { mutableStateOf(Offset.Zero) }
    var active by remember { mutableStateOf(false) }
    val currentVector by rememberUpdatedState(vector)
    val currentSensitivity by rememberUpdatedState(sensitivity)
    val currentSend by rememberUpdatedState(onSend)

    // Envía movimiento mientras el stick esté inclinado, aunque el dedo no se mueva.
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        var lastNs = System.nanoTime()
        var accX = 0f
        var accY = 0f
        while (isActive) {
            delay(JOYSTICK_FRAME_MS)
            val now = System.nanoTime()
            val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNs = now
            val v = currentVector
            val mag = hypot(v.x.toDouble(), v.y.toDouble()).toFloat()
            if (mag > DEAD_ZONE) {
                val norm = ((mag - DEAD_ZONE) / (1f - DEAD_ZONE)).coerceIn(0f, 1f)
                // Curva cuadrática: precisión cerca del centro, rápido en el borde.
                val speed = MAX_SPEED_PX_PER_SEC * norm * norm * currentSensitivity
                accX += (v.x / mag) * speed * dt
                accY += (v.y / mag) * speed * dt
                val ix = accX.toInt()
                val iy = accY.toInt()
                if (ix != 0 || iy != 0) {
                    currentSend(InputEvent.MouseMove(ix, iy))
                    accX -= ix
                    accY -= iy
                }
            }
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF0E0E0E))
            .border(1.dp, StrokeColor, RoundedCornerShape(24.dp))
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = minOf(size.width, size.height) * 0.30f
                    active = true
                    vector = stickVector(down.position, center, radius)
                    down.consume()
                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                        if (change != null && change.pressed) {
                            vector = stickVector(change.position, center, radius)
                            change.consume()
                        }
                    } while (event.changes.any { it.pressed })
                    active = false
                    vector = Offset.Zero
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseR = minOf(size.width, size.height) * 0.30f
            val knobR = baseR * 0.46f

            drawCircle(Color(0xFF161616), radius = baseR * 1.32f, center = center)
            drawCircle(Color(0xFF2E2E2E), radius = baseR, center = center, style = Stroke(width = 2.dp.toPx()))
            drawCircle(Color(0xFF242424), radius = baseR * 0.78f, center = center, style = Stroke(width = 1.dp.toPx()))

            val crossColor = Color(0xFF2B2B2B)
            drawLine(
                crossColor,
                Offset(center.x - baseR, center.y),
                Offset(center.x + baseR, center.y),
                strokeWidth = 1.dp.toPx(),
            )
            drawLine(
                crossColor,
                Offset(center.x, center.y - baseR),
                Offset(center.x, center.y + baseR),
                strokeWidth = 1.dp.toPx(),
            )

            if (active) {
                drawCircle(Orange.copy(alpha = 0.10f), radius = baseR * 1.08f, center = center)
            }

            val knobCenter = center + vector * (baseR * 0.54f)
            drawCircle(
                Color(0xFF050505),
                radius = knobR * 1.08f,
                center = knobCenter + Offset(0f, 3.dp.toPx()),
            )
            drawCircle(if (active) Orange else Color(0xFF3C3C3C), radius = knobR, center = knobCenter)
            drawCircle(Color(0xFF1A1A1A), radius = knobR * 0.82f, center = knobCenter)
            drawCircle(
                if (active) Orange else Color(0xFF8A8A8A),
                radius = knobR * 0.16f,
                center = knobCenter,
            )
        }

        Text(
            "JOYSTICK",
            style = MaterialTheme.typography.labelSmall,
            color = if (active) Orange else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp),
        )
        Text(
            "Arrastra el stick",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 14.dp),
        )
    }
}

private fun stickVector(position: Offset, center: Offset, radius: Float): Offset {
    val raw = position - center
    val distance = raw.getDistance()
    if (distance <= 0f || radius <= 0f) return Offset.Zero
    val factor = minOf(distance, radius) / (distance * radius)
    return Offset(raw.x * factor, raw.y * factor)
}

@Composable
private fun TouchSurface(
    modifier: Modifier,
    sensitivity: Float,
    onEvent: (InputEvent) -> Unit,
) {
    val sens by rememberUpdatedState(sensitivity)
    val send by rememberUpdatedState(onEvent)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF0E0E0E))
            .border(1.dp, StrokeColor, RoundedCornerShape(24.dp))
            .pointerInput(Unit) { touchpadGestures({ sens }, { send(it) }) },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(24.dp),
        ) {
            Text(
                "TOUCHPAD",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
            )
            Text(
                "Desliza para mover el cursor\n" +
                    "Toca: clic · Dos dedos: scroll\n" +
                    "Dos dedos: clic derecho\n" +
                    "Toque y arrastra: arrastrar",
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
            )
        }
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
                moved += hypot(d.x, d.y)
                // Velocidad fija: la sensibilidad solo cambia con el deslizador.
                val gain = sensitivity()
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
