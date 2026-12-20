package com.smarttouch.app.connection

enum class MouseButton(val wire: String, val mask: Int) {
    LEFT("left", 1), RIGHT("right", 2), MIDDLE("middle", 4)
}

enum class KeyModifier(val wire: String, val hidBit: Int) {
    CTRL("ctrl", 0x01), SHIFT("shift", 0x02), ALT("alt", 0x04), META("meta", 0x08)
}

/** Teclas no imprimibles. [hid] es el "usage" HID de teclado (página 0x07). */
enum class SpecialKey(val wire: String, val hid: Int) {
    ENTER("enter", 0x28), ESC("esc", 0x29), BACKSPACE("backspace", 0x2A), TAB("tab", 0x2B),
    SPACE("space", 0x2C), INSERT("insert", 0x49), DELETE("delete", 0x4C),
    /** Tecla Windows/Cmd/Super sola (solo modificador, sin usage). */
    WIN("win", 0),
    HOME("home", 0x4A), END("end", 0x4D), PAGE_UP("page_up", 0x4B), PAGE_DOWN("page_down", 0x4E),
    RIGHT("right", 0x4F), LEFT("left", 0x50), DOWN("down", 0x51), UP("up", 0x52),
    F1("f1", 0x3A), F2("f2", 0x3B), F3("f3", 0x3C), F4("f4", 0x3D), F5("f5", 0x3E), F6("f6", 0x3F),
    F7("f7", 0x40), F8("f8", 0x41), F9("f9", 0x42), F10("f10", 0x43), F11("f11", 0x44), F12("f12", 0x45),
}

/** Teclas multimedia. [usage] es el "usage" HID de Consumer Control (página 0x0C). */
enum class MediaKey(val wire: String, val usage: Int) {
    PLAY_PAUSE("play_pause", 0xCD), NEXT("next", 0xB5), PREVIOUS("previous", 0xB6), STOP("stop", 0xB7),
    MUTE("mute", 0xE2), VOLUME_UP("volume_up", 0xE9), VOLUME_DOWN("volume_down", 0xEA),
}

/**
 * Eventos de entrada independientes del medio (Wi-Fi o Bluetooth).
 * Las pantallas Touchpad/Teclado/Multimedia solo deben llamar a ConnectionManager.send(...).
 */
sealed interface InputEvent {
    /** Movimiento relativo del cursor en píxeles. */
    data class MouseMove(val dx: Int, val dy: Int) : InputEvent

    data class MouseButtonEvent(val button: MouseButton, val pressed: Boolean) : InputEvent

    /** dy > 0 = hacia arriba (como la rueda de un mouse). */
    data class Scroll(val dx: Int = 0, val dy: Int) : InputEvent

    /** Texto a escribir. Por Bluetooth solo se soporta distribución US (ver docs). */
    data class Text(val text: String) : InputEvent

    /** Pulsación (down+up) de una tecla especial, con modificadores opcionales. */
    data class Key(val key: SpecialKey, val modifiers: Set<KeyModifier> = emptySet()) : InputEvent

    /** Combinación con un carácter, p. ej. Ctrl+C. */
    data class Shortcut(val char: Char, val modifiers: Set<KeyModifier>) : InputEvent

    data class Media(val key: MediaKey) : InputEvent
}
