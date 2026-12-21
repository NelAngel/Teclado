package com.smarttouch.app.ui.movement

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.smarttouch.app.connection.ConnectionState
import com.smarttouch.app.connection.InputEvent
import com.smarttouch.app.connection.SpecialKey
import com.smarttouch.app.ui.common.ConnectionNotice
import com.smarttouch.app.ui.common.SectionLabel
import com.smarttouch.core.theme.Orange
import com.smarttouch.core.theme.OrangeDark
import com.smarttouch.core.theme.StrokeColor
import com.smarttouch.core.theme.Success
import com.smarttouch.core.theme.Surface
import com.smarttouch.core.theme.SurfaceElevated
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val RemoteBodyTop = Color(0xFF2B2B2E)
private val RemoteBodyMid = Color(0xFF171719)
private val RemoteBodyBottom = Color(0xFF09090B)
private val KeyFace = Color(0xFF2A2A2E)
private val KeyFacePressed = Color(0xFF3C3C42)
private val KeyContent = Color(0xFFE8E8EA)
private val HomeGreen = Color(0xFF57D98A)
private val GeminiBlue = Color(0xFF7CB2FF)
private val PowerRed = Color(0xFFFF5A5A)
private val MicAccent = Color(0xFF9FB4FF)

/**
 * Mando tipo control de TV: cruceta de movimiento con OK/Enter, teclas
 * RePág (Home/Apps) y AvPág (Gemini) y botón F10 para apagar/bloquear.
 * Todo se envía al equipo conectado como eventos de teclado.
 */
@Composable
fun MovementPanel(
    connection: ConnectionState,
    onConnect: () -> Unit,
    onSend: (InputEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ConnectionNotice(connection, onConnect)

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SectionLabel("MOVIMIENTO")
                Text(
                    "Control tipo TV",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                "MANDO · TV",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
            )
        }

        RemoteBody(connection = connection, onSend = onSend)
    }
}

@Composable
private fun RemoteBody(
    connection: ConnectionState,
    onSend: (InputEvent) -> Unit,
) {
    val connected = connection is ConnectionState.Connected

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(38.dp))
            .background(
                Brush.verticalGradient(
                    listOf(RemoteBodyTop, RemoteBodyMid, RemoteBodyBottom),
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.18f),
                        StrokeColor,
                        Color.Black,
                    ),
                ),
                shape = RoundedCornerShape(38.dp),
            )
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Cabecera del mando: marca, LED de estado y botón de encendido F10.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (connected) Success else Color(0xFF555555)),
                        )
                        Text(
                            "SDLYGANE",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        if (connected) "Equipo conectado" else "Sin conexión",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    RoundKey(
                        icon = Icons.Filled.PowerSettingsNew,
                        contentDescription = "F10: apagar o bloquear el teclado",
                        size = 50.dp,
                        iconSize = 24.dp,
                        containerColor = Color(0xFF3A1D1F),
                        pressedContainerColor = Color(0xFF5A2A2D),
                        contentColor = PowerRed,
                        pressedContentColor = Color.White,
                        borderColor = PowerRed.copy(alpha = 0.45f),
                        onClick = { onSend(InputEvent.Key(SpecialKey.F10)) },
                    )
                    Text(
                        "F10",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = PowerRed,
                        letterSpacing = 1.sp,
                    )
                }
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.07f)),
            )

            // Cruceta de movimiento con OK/Enter en el centro.
            DPad(onSend = onSend)

            // Atrás (Esc) y dictado por voz: mantén el micrófono para hablar
            // y al soltar se escribe el texto reconocido en el equipo.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TvSmartKey(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    title = "ATRÁS",
                    subtitle = "Esc",
                    accent = Orange,
                    modifier = Modifier.weight(1f),
                    onClick = { onSend(InputEvent.Key(SpecialKey.ESC)) },
                )
                PushToTalkKey(
                    modifier = Modifier.weight(1f),
                    onText = { text -> onSend(InputEvent.Text(text)) },
                )
            }

            // Teclas de acceso rápido: RePág (Home/Apps) y AvPág (Gemini).
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TvSmartKey(
                    icon = Icons.Filled.GridView,
                    title = "HOME",
                    subtitle = "Apps · RePág",
                    accent = HomeGreen,
                    modifier = Modifier.weight(1f),
                    onClick = { onSend(InputEvent.Key(SpecialKey.PAGE_UP)) },
                )
                TvSmartKey(
                    icon = Icons.Filled.AutoAwesome,
                    title = "GEMINI",
                    subtitle = "AvPág",
                    accent = GeminiBlue,
                    modifier = Modifier.weight(1f),
                    onClick = { onSend(InputEvent.Key(SpecialKey.PAGE_DOWN)) },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Filled.PowerSettingsNew,
                    contentDescription = null,
                    tint = PowerRed.copy(alpha = 0.85f),
                    modifier = Modifier.size(13.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    "F10 · Apagar / bloquear teclado",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun DPad(onSend: (InputEvent) -> Unit) {
    Box(
        modifier = Modifier.size(232.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Base circular del mando.
        Box(
            modifier = Modifier
                .size(232.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFF303034), Color(0xFF1A1A1D), Color(0xFF0C0C0E)),
                    ),
                )
                .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape),
        )
        // Aro interior decorativo.
        Box(
            modifier = Modifier
                .size(178.dp)
                .clip(CircleShape)
                .border(1.dp, Color.White.copy(alpha = 0.06f), CircleShape),
        )

        RoundKey(
            icon = Icons.Filled.KeyboardArrowUp,
            contentDescription = "Arriba",
            size = 58.dp,
            iconSize = 34.dp,
            containerColor = KeyFace,
            pressedContainerColor = KeyFacePressed,
            contentColor = KeyContent,
            pressedContentColor = Orange,
            borderColor = Color.White.copy(alpha = 0.10f),
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp),
            repeat = true,
        ) { onSend(InputEvent.Key(SpecialKey.UP)) }

        RoundKey(
            icon = Icons.Filled.KeyboardArrowDown,
            contentDescription = "Abajo",
            size = 58.dp,
            iconSize = 34.dp,
            containerColor = KeyFace,
            pressedContainerColor = KeyFacePressed,
            contentColor = KeyContent,
            pressedContentColor = Orange,
            borderColor = Color.White.copy(alpha = 0.10f),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp),
            repeat = true,
        ) { onSend(InputEvent.Key(SpecialKey.DOWN)) }

        RoundKey(
            icon = Icons.Filled.KeyboardArrowLeft,
            contentDescription = "Izquierda",
            size = 58.dp,
            iconSize = 34.dp,
            containerColor = KeyFace,
            pressedContainerColor = KeyFacePressed,
            contentColor = KeyContent,
            pressedContentColor = Orange,
            borderColor = Color.White.copy(alpha = 0.10f),
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 10.dp),
            repeat = true,
        ) { onSend(InputEvent.Key(SpecialKey.LEFT)) }

        RoundKey(
            icon = Icons.Filled.KeyboardArrowRight,
            contentDescription = "Derecha",
            size = 58.dp,
            iconSize = 34.dp,
            containerColor = KeyFace,
            pressedContainerColor = KeyFacePressed,
            contentColor = KeyContent,
            pressedContentColor = Orange,
            borderColor = Color.White.copy(alpha = 0.10f),
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 10.dp),
            repeat = true,
        ) { onSend(InputEvent.Key(SpecialKey.RIGHT)) }

        OkKey { onSend(InputEvent.Key(SpecialKey.ENTER)) }
    }
}

@Composable
private fun OkKey(onClick: () -> Unit) {
    val currentOnClick by rememberUpdatedState(onClick)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.90f else 1f, label = "okKeyScale")

    Box(
        modifier = Modifier
            .size(80.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    if (pressed) listOf(OrangeDark, OrangeDark) else listOf(Orange, OrangeDark),
                ),
            )
            .border(
                2.dp,
                Color(0xFFFFB04D).copy(alpha = if (pressed) 0.55f else 1f),
                CircleShape,
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = currentOnClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "OK",
                color = Color.Black,
                fontWeight = FontWeight.Black,
                fontSize = 20.sp,
                letterSpacing = 1.sp,
            )
            Text(
                "ENTER",
                color = Color.Black.copy(alpha = 0.65f),
                fontWeight = FontWeight.Bold,
                fontSize = 8.sp,
                letterSpacing = 1.sp,
            )
        }
    }
}

/** Tecla circular con respuesta visual; si [repeat] es true repite al mantener pulsada. */
@Composable
private fun RoundKey(
    icon: ImageVector,
    contentDescription: String,
    size: Dp,
    iconSize: Dp,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    pressedContainerColor: Color = containerColor,
    pressedContentColor: Color = contentColor,
    repeat: Boolean = false,
    onClick: () -> Unit,
) {
    val currentOnClick by rememberUpdatedState(onClick)
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) 0.90f else 1f, label = "roundKeyScale")

    Box(
        modifier = modifier
            .size(size)
            .scale(scale)
            .clip(CircleShape)
            .background(if (pressed) pressedContainerColor else containerColor)
            .border(1.dp, if (pressed) Orange else borderColor, CircleShape)
            .pointerInput(repeat) {
                // Dispara en el instante en que se toca (no espera a que haya
                // recomposición ni a soltar), y repite solo si se mantiene pulsada.
                detectTapGestures(
                    onPress = {
                        pressed = true
                        currentOnClick()
                        try {
                            if (repeat) {
                                coroutineScope {
                                    val repeatJob = launch {
                                        delay(350)
                                        while (true) {
                                            currentOnClick()
                                            delay(75)
                                        }
                                    }
                                    try {
                                        tryAwaitRelease()
                                    } finally {
                                        repeatJob.cancel()
                                    }
                                }
                            } else {
                                tryAwaitRelease()
                            }
                        } finally {
                            pressed = false
                        }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = if (pressed) pressedContentColor else contentColor,
            modifier = Modifier.size(iconSize),
        )
    }
}

/** Tecla rectangular de acceso rápido con icono y etiqueta (estilo mando de TV). */
@Composable
private fun TvSmartKey(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val currentOnClick by rememberUpdatedState(onClick)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, label = "smartKeyScale")

    Column(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        if (pressed) accent.copy(alpha = 0.22f) else SurfaceElevated,
                        Surface,
                    ),
                ),
            )
            .border(
                1.dp,
                if (pressed) accent else accent.copy(alpha = 0.35f),
                RoundedCornerShape(20.dp),
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = currentOnClick,
            )
            .padding(horizontal = 10.dp, vertical = 11.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f))
                .border(1.dp, accent.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(19.dp),
            )
        }
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Text(
            subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

/**
 * Botón de dictado "mantener para hablar": mientras se mantiene pulsado se
 * escucha por el micrófono y, al soltar, el texto reconocido se envía al
 * equipo como [InputEvent.Text] (se escribe en el campo activo).
 */
@Composable
private fun PushToTalkKey(
    onText: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val currentOnText by rememberUpdatedState(onText)
    var pressed by remember { mutableStateOf(false) }
    var listening by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }

    val recognizer = remember {
        runCatching {
            if (SpeechRecognizer.isRecognitionAvailable(context)) {
                SpeechRecognizer.createSpeechRecognizer(context)
            } else {
                null
            }
        }.getOrNull()
    }

    val listener = remember {
        object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                listening = true
                status = "Escuchando…"
            }

            override fun onBeginningOfSpeech() {
                status = "Escuchando…"
            }

            override fun onRmsChanged(rmsdB: Float) = Unit

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                status = "Procesando…"
            }

            override fun onError(error: Int) {
                listening = false
                status = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No se entendió · intenta de nuevo"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Falta permiso de micrófono"
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Sin conexión para reconocer voz"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Micrófono ocupado"
                    SpeechRecognizer.ERROR_CLIENT -> null
                    else -> "No se pudo reconocer la voz"
                }
            }

            override fun onResults(results: Bundle?) {
                listening = false
                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (text.isNotEmpty()) {
                    currentOnText(text)
                    status = "Enviado: $text"
                } else {
                    status = "No se entendió · intenta de nuevo"
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val text = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (text.isNotEmpty()) status = "“$text”"
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        }
    }

    DisposableEffect(recognizer) {
        recognizer?.setRecognitionListener(listener)
        onDispose {
            recognizer?.cancel()
            recognizer?.destroy()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        status = if (granted) {
            "Permiso concedido · mantén para hablar"
        } else {
            "Permiso de micrófono denegado"
        }
    }

    fun startListening() {
        val engine = recognizer
        if (engine == null) {
            status = "Reconocimiento de voz no disponible"
            return
        }
        if (listening) return
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
            )
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        }
        listening = true
        status = "Escuchando…"
        try {
            engine.startListening(intent)
        } catch (_: Exception) {
            listening = false
            status = "No se pudo iniciar el micrófono"
        }
    }

    fun stopListening() {
        if (!listening) return
        status = "Procesando…"
        runCatching { recognizer?.stopListening() }
    }

    val currentStart by rememberUpdatedState<() -> Unit> { startListening() }
    val currentStop by rememberUpdatedState<() -> Unit> { stopListening() }
    val accent = if (listening || pressed) Orange else MicAccent

    Column(
        modifier = modifier
            .scale(if (pressed) 0.96f else 1f)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        if (listening || pressed) accent.copy(alpha = 0.22f) else SurfaceElevated,
                        Surface,
                    ),
                ),
            )
            .border(
                1.dp,
                if (listening || pressed) accent else accent.copy(alpha = 0.35f),
                RoundedCornerShape(20.dp),
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        currentStart()
                        try {
                            tryAwaitRelease()
                        } finally {
                            pressed = false
                            currentStop()
                        }
                    },
                )
            }
            .padding(horizontal = 10.dp, vertical = 11.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f))
                .border(1.dp, accent.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.Mic,
                contentDescription = "Micrófono: mantén pulsado para dictar",
                tint = accent,
                modifier = Modifier.size(19.dp),
            )
        }
        Text(
            "HABLAR",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Text(
            status ?: if (listening) "Suelta para enviar" else "Mantén y habla",
            style = MaterialTheme.typography.labelSmall,
            color = if (listening) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
