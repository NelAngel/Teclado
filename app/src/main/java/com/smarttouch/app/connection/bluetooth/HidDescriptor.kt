package com.smarttouch.app.connection.bluetooth

/**
 * Descriptor HID compuesto: teclado (ID 1), mouse (ID 2) y control multimedia (ID 3).
 * Los reportes que se envían con sendReport(id, data) NO incluyen el byte de ID.
 */
internal object HidDescriptor {
    const val ID_KEYBOARD = 1
    const val ID_MOUSE = 2
    const val ID_CONSUMER = 3

    private val KEYBOARD = intArrayOf(
        0x05, 0x01, 0x09, 0x06, 0xA1, 0x01, 0x85, ID_KEYBOARD,
        0x05, 0x07, 0x19, 0xE0, 0x29, 0xE7, 0x15, 0x00, 0x25, 0x01, 0x75, 0x01, 0x95, 0x08, 0x81, 0x02, // modificadores
        0x95, 0x01, 0x75, 0x08, 0x81, 0x01,                                                             // reservado
        0x95, 0x06, 0x75, 0x08, 0x15, 0x00, 0x25, 0x65, 0x05, 0x07, 0x19, 0x00, 0x29, 0x65, 0x81, 0x00, // 6 teclas
        0xC0,
    )

    private val MOUSE = intArrayOf(
        0x05, 0x01, 0x09, 0x02, 0xA1, 0x01, 0x85, ID_MOUSE, 0x09, 0x01, 0xA1, 0x00,
        0x05, 0x09, 0x19, 0x01, 0x29, 0x03, 0x15, 0x00, 0x25, 0x01, 0x95, 0x03, 0x75, 0x01, 0x81, 0x02, // 3 botones
        0x95, 0x01, 0x75, 0x05, 0x81, 0x03,                                                             // relleno
        0x05, 0x01, 0x09, 0x30, 0x09, 0x31, 0x09, 0x38, 0x15, 0x81, 0x25, 0x7F, 0x75, 0x08, 0x95, 0x03, 0x81, 0x06, // X, Y, rueda
        0xC0, 0xC0,
    )

    private val CONSUMER = intArrayOf(
        0x05, 0x0C, 0x09, 0x01, 0xA1, 0x01, 0x85, ID_CONSUMER,
        0x15, 0x00, 0x26, 0xFF, 0x03, 0x19, 0x00, 0x2A, 0xFF, 0x03, 0x75, 0x10, 0x95, 0x01, 0x81, 0x00,
        0xC0,
    )

    val REPORT_MAP: ByteArray =
        (KEYBOARD + MOUSE + CONSUMER).map { it.toByte() }.toByteArray()

    fun keyboardReport(modifiers: Int, usage: Int): ByteArray =
        byteArrayOf(modifiers.toByte(), 0, usage.toByte(), 0, 0, 0, 0, 0)

    val KEYBOARD_RELEASE = ByteArray(8)

    fun mouseReport(buttons: Int, dx: Int, dy: Int, wheel: Int): ByteArray =
        byteArrayOf(buttons.toByte(), dx.toByte(), dy.toByte(), wheel.toByte())

    fun consumerReport(usage: Int): ByteArray =
        byteArrayOf((usage and 0xFF).toByte(), ((usage shr 8) and 0xFF).toByte())
}

/** Conversión de caracteres a teclas HID. Distribución US: otras distribuciones del equipo darán otros símbolos. */
internal object HidKeyMap {
    data class Stroke(val usage: Int, val shift: Boolean)

    fun forChar(c: Char): Stroke? = when (c) {
        in 'a'..'z' -> Stroke(0x04 + (c - 'a'), false)
        in 'A'..'Z' -> Stroke(0x04 + (c - 'A'), true)
        in '1'..'9' -> Stroke(0x1E + (c - '1'), false)
        '0' -> Stroke(0x27, false)
        '\n' -> Stroke(0x28, false)
        '\t' -> Stroke(0x2B, false)
        ' ' -> Stroke(0x2C, false)
        else -> SYMBOLS[c]
    }

    private val SYMBOLS = mapOf(
        '!' to Stroke(0x1E, true), '@' to Stroke(0x1F, true), '#' to Stroke(0x20, true),
        '$' to Stroke(0x21, true), '%' to Stroke(0x22, true), '^' to Stroke(0x23, true),
        '&' to Stroke(0x24, true), '*' to Stroke(0x25, true), '(' to Stroke(0x26, true),
        ')' to Stroke(0x27, true),
        '-' to Stroke(0x2D, false), '_' to Stroke(0x2D, true),
        '=' to Stroke(0x2E, false), '+' to Stroke(0x2E, true),
        '[' to Stroke(0x2F, false), '{' to Stroke(0x2F, true),
        ']' to Stroke(0x30, false), '}' to Stroke(0x30, true),
        '\\' to Stroke(0x31, false), '|' to Stroke(0x31, true),
        ';' to Stroke(0x33, false), ':' to Stroke(0x33, true),
        '\'' to Stroke(0x34, false), '"' to Stroke(0x34, true),
        '`' to Stroke(0x35, false), '~' to Stroke(0x35, true),
        ',' to Stroke(0x36, false), '<' to Stroke(0x36, true),
        '.' to Stroke(0x37, false), '>' to Stroke(0x37, true),
        '/' to Stroke(0x38, false), '?' to Stroke(0x38, true),
    )
}
