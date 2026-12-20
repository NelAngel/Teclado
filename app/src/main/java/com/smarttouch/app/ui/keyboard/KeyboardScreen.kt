
package com.smarttouch.app.ui.keyboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smarttouch.app.connection.InputEvent
import com.smarttouch.app.connection.KeyModifier
import com.smarttouch.app.connection.SpecialKey
import com.smarttouch.app.ui.common.ConnectionBanner
import com.smarttouch.app.ui.remote.RemoteViewModel

private const val SENTINEL = "\u200B"
private const val MAX_BODY = 60

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun KeyboardScreen(
    onBack: () -> Unit,
    onConnect: () -> Unit,
    viewModel: RemoteViewModel = hiltViewModel(),
) {
    val connection by viewModel.connection.collectAsStateWithLifecycle()

    var text by remember { mutableStateOf(SENTINEL) }
    var mods by remember { mutableStateOf(emptySet<KeyModifier>()) }

    val focus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focus.requestFocus()
    }

    fun pressKey(
        key: SpecialKey,
        extra: Set<KeyModifier> = emptySet()
    ) {
        viewModel.send(InputEvent.Key(key, mods + extra))
        mods = emptySet()
    }

    fun shortcut(
        char: Char,
        modifiers: Set<KeyModifier>
    ) {
        viewModel.send(InputEvent.Shortcut(char, modifiers))
    }

    fun onTyped(new: String) {
        if (new.isEmpty()) {
            viewModel.send(InputEvent.Key(SpecialKey.BACKSPACE))
            text = SENTINEL
            return
        }

        val prev = text.removePrefix(SENTINEL)
        val cur = new.removePrefix(SENTINEL)

        // Evita procesar textos que superen el límite.
        if (cur.length > MAX_BODY) {
            return
        }

        var common = 0
        val limit = minOf(prev.length, cur.length)

        while (common < limit && prev[common] == cur[common]) {
            common++
        }

        // Caracteres eliminados.
        repeat(prev.length - common) {
            viewModel.send(InputEvent.Key(SpecialKey.BACKSPACE))
        }

        // Caracteres agregados.
        val added = cur.substring(common)

        if (added.isNotEmpty()) {
            if (mods.isNotEmpty() && added.length == 1) {
                shortcut(added[0], mods)
                mods = emptySet()
            } else {
                viewModel.send(InputEvent.Text(added))
            }
        }

        text = SENTINEL + cur
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Teclado") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Atrás"
                        )
                    }
                }
            )
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            ConnectionBanner(connection, onConnect)

            OutlinedTextField(
                value = text,
                onValueChange = { onTyped(it) },
                label = {
                    Text("Escribe aquí: se envía al equipo")
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focus),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    autoCorrect = false,
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(
                    onSend = {
                        pressKey(SpecialKey.ENTER)
                    }
                )
            )

            Section("Modificadores (se aplican a la siguiente tecla)") {
                KeyModifier.entries.forEach { modifier ->
                    FilterChip(
                        selected = modifier in mods,
                        onClick = {
                            mods = if (modifier in mods) {
                                mods - modifier
                            } else {
                                mods + modifier
                            }
                        },
                        label = {
                            Text(modifierLabel(modifier))
                        }
                    )
                }
            }

            Section("Atajos") {
                Shortcut("Copiar") {
                    shortcut('c', setOf(KeyModifier.CTRL))
                }

                Shortcut("Pegar") {
                    shortcut('v', setOf(KeyModifier.CTRL))
                }

                Shortcut("Cortar") {
                    shortcut('x', setOf(KeyModifier.CTRL))
                }

                Shortcut("Todo") {
                    shortcut('a', setOf(KeyModifier.CTRL))
                }

                Shortcut("Deshacer") {
                    shortcut('z', setOf(KeyModifier.CTRL))
                }

                Shortcut("Guardar") {
                    shortcut('s', setOf(KeyModifier.CTRL))
                }

                Shortcut("Alt+Tab") {
                    viewModel.send(
                        InputEvent.Key(
                            SpecialKey.TAB,
                            setOf(KeyModifier.ALT)
                        )
                    )
                }

                Shortcut("Win") {
                    pressKey(SpecialKey.WIN)
                }
            }

            Section("Teclas") {
                KeyButton("Esc") { pressKey(SpecialKey.ESC) }
                KeyButton("Tab") { pressKey(SpecialKey.TAB) }
                KeyButton("Enter") { pressKey(SpecialKey.ENTER) }
                KeyButton("⌫") { pressKey(SpecialKey.BACKSPACE) }
                KeyButton("Supr") { pressKey(SpecialKey.DELETE) }
                KeyButton("Espacio") { pressKey(SpecialKey.SPACE) }
                KeyButton("←") { pressKey(SpecialKey.LEFT) }
                KeyButton("↑") { pressKey(SpecialKey.UP) }
                KeyButton("↓") { pressKey(SpecialKey.DOWN) }
                KeyButton("→") { pressKey(SpecialKey.RIGHT) }
                KeyButton("Inicio") { pressKey(SpecialKey.HOME) }
                KeyButton("Fin") { pressKey(SpecialKey.END) }
                KeyButton("RePág") { pressKey(SpecialKey.PAGE_UP) }
                KeyButton("AvPág") { pressKey(SpecialKey.PAGE_DOWN) }
            }

            Section("Función") {
                SpecialKey.entries
                    .filter { it.wire.matches(Regex("f\\d+")) }
                    .forEach { key ->
                        KeyButton(key.wire.uppercase()) {
                            pressKey(key)
                        }
                    }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Section(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun KeyButton(
    label: String,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 14.dp)
    ) {
        Text(label)
    }
}

@Composable
private fun Shortcut(
    label: String,
    onClick: () -> Unit
) {
    FilledTonalButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 14.dp)
    ) {
        Text(label)
    }
}
