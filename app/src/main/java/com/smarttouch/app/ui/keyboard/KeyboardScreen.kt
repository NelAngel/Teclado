package com.smarttouch.app.ui.keyboard

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.smarttouch.app.connection.ConnectionState
import com.smarttouch.app.connection.InputEvent
import com.smarttouch.app.connection.KeyModifier
import com.smarttouch.app.connection.SpecialKey
import com.smarttouch.app.ui.common.ConnectionNotice
import com.smarttouch.app.ui.common.KeyCap
import com.smarttouch.app.ui.common.SectionLabel

private const val SENTINEL = "\u200B"
private const val MAX_BODY = 60

@Composable
fun KeyboardPanel(
    connection: ConnectionState,
    onConnect: () -> Unit,
    onSend: (InputEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var text by remember { mutableStateOf(SENTINEL) }
    var mods by remember { mutableStateOf(emptySet<KeyModifier>()) }
    val focus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focus.requestFocus()
    }

    fun pressKey(key: SpecialKey, extra: Set<KeyModifier> = emptySet()) {
        onSend(InputEvent.Key(key, mods + extra))
        mods = emptySet()
    }

    fun shortcut(char: Char, modifiers: Set<KeyModifier>) {
        onSend(InputEvent.Shortcut(char, modifiers))
    }

    fun onTyped(new: String) {
        if (new.isEmpty()) {
            onSend(InputEvent.Key(SpecialKey.BACKSPACE))
            text = SENTINEL
            return
        }

        val prev = text.removePrefix(SENTINEL)
        val cur = new.removePrefix(SENTINEL)
        if (cur.length > MAX_BODY) return

        var common = 0
        val limit = minOf(prev.length, cur.length)
        while (common < limit && prev[common] == cur[common]) common++

        repeat(prev.length - common) {
            onSend(InputEvent.Key(SpecialKey.BACKSPACE))
        }

        val added = cur.substring(common)
        if (added.isNotEmpty()) {
            if (mods.isNotEmpty() && added.length == 1) {
                shortcut(added[0], mods)
                mods = emptySet()
            } else {
                onSend(InputEvent.Text(added))
            }
        }
        text = SENTINEL + cur
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ConnectionNotice(connection, onConnect)

        SectionLabel("TEXTO DIRECTO")
        OutlinedTextField(
            value = text,
            onValueChange = { onTyped(it) },
            label = { Text("Texto para el equipo") },
            placeholder = { Text("Toca aquí y escribe para enviar…") },
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
            shape = RoundedCornerShape(16.dp),
            maxLines = 3,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                autoCorrect = false,
                imeAction = ImeAction.Send,
            ),
            keyboardActions = KeyboardActions(
                onSend = { pressKey(SpecialKey.ENTER) },
            ),
        )

        SectionLabel("MODIFICADORES · SE APLICAN A LA SIGUIENTE TECLA")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            KeyModifier.entries.forEach { modifier ->
                val selected = modifier in mods
                KeyCap(
                    label = modifierLabel(modifier),
                    modifier = Modifier.weight(1f).height(46.dp),
                    accent = selected,
                    onClick = {
                        mods = if (selected) mods - modifier else mods + modifier
                    },
                )
            }
        }

        SectionLabel("ATAJOS RÁPIDOS")
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            KeyCap("Copiar", Modifier.defaultMinSize(minWidth = 44.dp).height(42.dp)) {
                shortcut('c', setOf(KeyModifier.CTRL))
            }
            KeyCap("Pegar", Modifier.defaultMinSize(minWidth = 44.dp).height(42.dp)) {
                shortcut('v', setOf(KeyModifier.CTRL))
            }
            KeyCap("Cortar", Modifier.defaultMinSize(minWidth = 44.dp).height(42.dp)) {
                shortcut('x', setOf(KeyModifier.CTRL))
            }
            KeyCap("Todo", Modifier.defaultMinSize(minWidth = 44.dp).height(42.dp)) {
                shortcut('a', setOf(KeyModifier.CTRL))
            }
            KeyCap("Deshacer", Modifier.defaultMinSize(minWidth = 44.dp).height(42.dp)) {
                shortcut('z', setOf(KeyModifier.CTRL))
            }
            KeyCap("Guardar", Modifier.defaultMinSize(minWidth = 44.dp).height(42.dp)) {
                shortcut('s', setOf(KeyModifier.CTRL))
            }
            KeyCap("Alt+Tab", Modifier.defaultMinSize(minWidth = 44.dp).height(42.dp)) {
                onSend(InputEvent.Key(SpecialKey.TAB, setOf(KeyModifier.ALT)))
            }
            KeyCap("Win", Modifier.defaultMinSize(minWidth = 44.dp).height(42.dp)) {
                pressKey(SpecialKey.WIN)
            }
        }

        SectionLabel("TECLAS")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            KeyCap("Esc", Modifier.weight(1f).height(46.dp)) { pressKey(SpecialKey.ESC) }
            KeyCap("Tab", Modifier.weight(1f).height(46.dp)) { pressKey(SpecialKey.TAB) }
            KeyCap("⌫", Modifier.weight(1f).height(46.dp)) { pressKey(SpecialKey.BACKSPACE) }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            KeyCap("Enter", Modifier.weight(1.3f).height(46.dp), accent = true) { pressKey(SpecialKey.ENTER) }
            KeyCap("Espacio", Modifier.weight(1.7f).height(46.dp)) { pressKey(SpecialKey.SPACE) }
            KeyCap("Supr", Modifier.weight(1f).height(46.dp)) { pressKey(SpecialKey.DELETE) }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            KeyCap("Inicio", Modifier.weight(1f).height(46.dp)) { pressKey(SpecialKey.HOME) }
            KeyCap("↑", Modifier.weight(1f).height(46.dp)) { pressKey(SpecialKey.UP) }
            KeyCap("Fin", Modifier.weight(1f).height(46.dp)) { pressKey(SpecialKey.END) }
            KeyCap("RePág", Modifier.weight(1f).height(46.dp)) { pressKey(SpecialKey.PAGE_UP) }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            KeyCap("←", Modifier.weight(1f).height(46.dp)) { pressKey(SpecialKey.LEFT) }
            KeyCap("↓", Modifier.weight(1f).height(46.dp)) { pressKey(SpecialKey.DOWN) }
            KeyCap("→", Modifier.weight(1f).height(46.dp)) { pressKey(SpecialKey.RIGHT) }
            KeyCap("AvPág", Modifier.weight(1f).height(46.dp)) { pressKey(SpecialKey.PAGE_DOWN) }
        }

        SectionLabel("FUNCIÓN")
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SpecialKey.entries
                .filter { it.wire.matches(Regex("f\\d+")) }
                .forEach { key ->
                    KeyCap(
                        label = key.wire.uppercase(),
                        modifier = Modifier.defaultMinSize(minWidth = 46.dp).height(42.dp),
                    ) { pressKey(key) }
                }
        }
    }
}

private fun modifierLabel(modifier: KeyModifier): String =
    when (modifier) {
        KeyModifier.CTRL -> "Ctrl"
        KeyModifier.SHIFT -> "Shift"
        KeyModifier.ALT -> "Alt"
        KeyModifier.META -> "Win"
    }
