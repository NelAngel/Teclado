package com.smarttouch.app.ui.keyboard

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smarttouch.app.connection.ConnectionState
import com.smarttouch.app.connection.InputEvent
import com.smarttouch.app.connection.KeyModifier
import com.smarttouch.app.connection.SpecialKey
import com.smarttouch.app.ui.common.ConnectionNotice
import com.smarttouch.app.ui.common.KeyCap
import com.smarttouch.app.ui.common.SectionLabel
import com.smarttouch.app.ui.common.SegmentedControl
import com.smarttouch.core.theme.StrokeColor
import com.smarttouch.core.theme.Surface
import com.smarttouch.core.theme.SurfaceElevated
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class Layer(val label: String) {
    LETTERS("ABC"),
    SYMBOLS("123"),
    NAV("NAV"),
}

/**
 * Teclado en pantalla con disposición QWERTY y capas ABC / 123 / NAV.
 * Cada tecla se envía al equipo por la conexión activa (Wi-Fi o Bluetooth).
 */
@Composable
fun KeyboardPanel(
    connection: ConnectionState,
    onConnect: () -> Unit,
    onSend: (InputEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var layer by remember { mutableStateOf(Layer.LETTERS) }
    var mods by remember { mutableStateOf(emptySet<KeyModifier>()) }
    val shift = KeyModifier.SHIFT in mods

    fun toggle(mod: KeyModifier) {
        mods = if (mod in mods) mods - mod else mods + mod
    }

    fun press(key: SpecialKey) {
        onSend(InputEvent.Key(key, mods))
        mods = emptySet()
    }

    fun shortcut(char: Char, extra: Set<KeyModifier> = emptySet()) {
        onSend(InputEvent.Shortcut(char, mods + extra))
        mods = emptySet()
    }

    fun type(char: Char) {
        val nonShift = mods - KeyModifier.SHIFT
        if (nonShift.isNotEmpty()) {
            onSend(InputEvent.Shortcut(char, mods))
            mods = emptySet()
        } else {
            val text = if (shift && char.isLetter()) char.uppercaseChar() else char
            onSend(InputEvent.Text(text.toString()))
            if (shift) mods = mods - KeyModifier.SHIFT
        }
    }

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 12.dp).padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ConnectionNotice(connection, onConnect)

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SectionLabel("TECLADO")
                Text(
                    when (layer) {
                        Layer.LETTERS -> "Letras"
                        Layer.SYMBOLS -> "Números y símbolos"
                        Layer.NAV -> "Navegación y función"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            SegmentedControl(
                options = Layer.entries.map { it to it.label },
                selected = layer,
                onSelect = {
                    layer = it
                    mods = emptySet()
                },
                modifier = Modifier.width(196.dp),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            QuickKey("Copiar") { shortcut('c', setOf(KeyModifier.CTRL)) }
            QuickKey("Pegar") { shortcut('v', setOf(KeyModifier.CTRL)) }
            QuickKey("Cortar") { shortcut('x', setOf(KeyModifier.CTRL)) }
            QuickKey("Todo") { shortcut('a', setOf(KeyModifier.CTRL)) }
            QuickKey("Deshacer") { shortcut('z', setOf(KeyModifier.CTRL)) }
            QuickKey("Guardar") { shortcut('s', setOf(KeyModifier.CTRL)) }
            QuickKey("á") { onSend(InputEvent.Text("á")) }
            QuickKey("é") { onSend(InputEvent.Text("é")) }
            QuickKey("í") { onSend(InputEvent.Text("í")) }
            QuickKey("ó") { onSend(InputEvent.Text("ó")) }
            QuickKey("ú") { onSend(InputEvent.Text("ú")) }
            QuickKey("ñ") { onSend(InputEvent.Text("ñ")) }
        }

        if (mods.isNotEmpty()) {
            Text(
                "Activo: " + mods.sortedBy { it.ordinal }.joinToString(" + ") { modifierLabel(it) },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(22.dp))
                .background(Surface)
                .border(1.dp, StrokeColor, RoundedCornerShape(22.dp))
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            when (layer) {
                Layer.LETTERS -> LetterRows(
                    shift = shift,
                    onToggle = { toggle(it) },
                    onChar = { type(it) },
                    onKey = { press(it) },
                )
                Layer.SYMBOLS -> SymbolRows(
                    shift = shift,
                    onToggle = { toggle(it) },
                    onChar = { type(it) },
                    onKey = { press(it) },
                )
                Layer.NAV -> NavRows(onKey = { press(it) })
            }
            BottomRow(
                mods = mods,
                onToggle = { toggle(it) },
                onChar = { type(it) },
                onKey = { press(it) },
            )
        }
    }
}

@Composable
private fun ColumnScope.LetterRows(
    shift: Boolean,
    onToggle: (KeyModifier) -> Unit,
    onChar: (Char) -> Unit,
    onKey: (SpecialKey) -> Unit,
) {
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        "qwertyuiop".forEach { c ->
            KbKey(c.uppercaseChar().toString(), fontSize = 15.sp) { onChar(c) }
        }
    }
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        "asdfghjkl".forEach { c ->
            KbKey(c.uppercaseChar().toString(), fontSize = 15.sp) { onChar(c) }
        }
    }
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        KbKey(
            "⇧",
            flex = 1.4f,
            active = shift,
            accent = shift,
            fontSize = 14.sp,
        ) { onToggle(KeyModifier.SHIFT) }
        "zxcvbnm".forEach { c ->
            KbKey(c.uppercaseChar().toString(), fontSize = 15.sp) { onChar(c) }
        }
        KbKey("⌫", flex = 1.4f, repeat = true, fontSize = 16.sp) { onKey(SpecialKey.BACKSPACE) }
    }
}

@Composable
private fun ColumnScope.SymbolRows(
    shift: Boolean,
    onToggle: (KeyModifier) -> Unit,
    onChar: (Char) -> Unit,
    onKey: (SpecialKey) -> Unit,
) {
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        "1234567890".forEach { c ->
            KbKey(c.toString(), fontSize = 15.sp) { onChar(c) }
        }
    }
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        listOf("@", "#", "$", "%", "&", "*", "-", "+", "=", "/").forEach { s ->
            KbKey(s, fontSize = 15.sp) { onChar(s[0]) }
        }
    }
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        KbKey(
            "⇧",
            flex = 1.2f,
            active = shift,
            accent = shift,
            fontSize = 14.sp,
        ) { onToggle(KeyModifier.SHIFT) }
        listOf("!", "?", ":", ";", ",", ".", "'", "\"").forEach { s ->
            KbKey(s, fontSize = 15.sp) { onChar(s[0]) }
        }
        KbKey("⌫", flex = 1.4f, repeat = true, fontSize = 16.sp) { onKey(SpecialKey.BACKSPACE) }
    }
}

@Composable
private fun ColumnScope.NavRows(onKey: (SpecialKey) -> Unit) {
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        KbKey("Esc", fontSize = 12.sp) { onKey(SpecialKey.ESC) }
        KbKey("Tab", fontSize = 12.sp) { onKey(SpecialKey.TAB) }
        KbKey("Inicio", fontSize = 11.sp) { onKey(SpecialKey.HOME) }
        KbKey("Fin", fontSize = 12.sp) { onKey(SpecialKey.END) }
        KbKey("RePág", fontSize = 11.sp) { onKey(SpecialKey.PAGE_UP) }
        KbKey("AvPág", fontSize = 11.sp) { onKey(SpecialKey.PAGE_DOWN) }
    }
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        KbKey("←", fontSize = 18.sp) { onKey(SpecialKey.LEFT) }
        KbKey("↑", fontSize = 18.sp) { onKey(SpecialKey.UP) }
        KbKey("↓", fontSize = 18.sp) { onKey(SpecialKey.DOWN) }
        KbKey("→", fontSize = 18.sp) { onKey(SpecialKey.RIGHT) }
        KbKey("Ins", fontSize = 11.sp) { onKey(SpecialKey.INSERT) }
        KbKey("Supr", fontSize = 11.sp) { onKey(SpecialKey.DELETE) }
    }
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        (1..6).forEach { number ->
            KbKey("F$number", fontSize = 12.sp) { onKey(fKey(number)) }
        }
    }
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        (7..12).forEach { number ->
            KbKey("F$number", fontSize = 12.sp) { onKey(fKey(number)) }
        }
    }
}

@Composable
private fun ColumnScope.BottomRow(
    mods: Set<KeyModifier>,
    onToggle: (KeyModifier) -> Unit,
    onChar: (Char) -> Unit,
    onKey: (SpecialKey) -> Unit,
) {
    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        KbKey(
            "Ctrl",
            flex = 1.1f,
            active = KeyModifier.CTRL in mods,
            fontSize = 11.sp,
        ) { onToggle(KeyModifier.CTRL) }
        KbKey(
            "Alt",
            flex = 1.1f,
            active = KeyModifier.ALT in mods,
            fontSize = 11.sp,
        ) { onToggle(KeyModifier.ALT) }
        KbKey(
            "Win",
            flex = 1.1f,
            active = KeyModifier.META in mods,
            fontSize = 11.sp,
        ) { onToggle(KeyModifier.META) }
        KbKey("espacio", flex = 4.5f, fontSize = 12.sp) { onChar(' ') }
        KbKey("↵", flex = 1.5f, accent = true, fontSize = 18.sp) { onKey(SpecialKey.ENTER) }
    }
}

@Composable
private fun RowScope.KbKey(
    label: String,
    flex: Float = 1f,
    accent: Boolean = false,
    active: Boolean = false,
    repeat: Boolean = false,
    fontSize: TextUnit = 15.sp,
    onClick: () -> Unit,
) {
    val currentOnClick by rememberUpdatedState(onClick)
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, label = "keyScale")

    val bg = when {
        accent -> MaterialTheme.colorScheme.primary
        active -> MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
        else -> SurfaceElevated
    }
    val fg = when {
        accent -> MaterialTheme.colorScheme.onPrimary
        active -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val border = when {
        accent || active -> MaterialTheme.colorScheme.primary
        else -> StrokeColor
    }

    Box(
        modifier = Modifier
            .weight(flex)
            .fillMaxHeight()
            .scale(scale)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(10.dp))
            .pointerInput(repeat) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        currentOnClick()
                        try {
                            if (repeat) {
                                coroutineScope {
                                    val repeatJob = launch {
                                        delay(380)
                                        while (true) {
                                            currentOnClick()
                                            delay(65)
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
            }
            .padding(horizontal = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = fg,
            fontSize = fontSize,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun QuickKey(label: String, onClick: () -> Unit) {
    KeyCap(
        label = label,
        modifier = Modifier.defaultMinSize(minWidth = 52.dp).height(36.dp),
        onClick = onClick,
    )
}

private fun fKey(number: Int): SpecialKey =
    SpecialKey.entries.first { it.wire == "f$number" }

private fun modifierLabel(modifier: KeyModifier): String = when (modifier) {
    KeyModifier.CTRL -> "Ctrl"
    KeyModifier.SHIFT -> "Shift"
    KeyModifier.ALT -> "Alt"
    KeyModifier.META -> "Win"
}
