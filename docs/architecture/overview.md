# Arquitectura

- Android: Kotlin, Compose, Material 3, MVVM, Hilt, Coroutines/Flow. minSdk 28 (Bluetooth HID Device), target/compile 35.
- Módulos: `:app`, `:core`. Los módulos `bluetooth`, `network`, `keyboard`, `touchpad`, `multimedia`, `data`, `domain` y `settings` se crearán en su fase.
- Receptor: Python (`pynput` en Windows, `uinput` en Linux).
- Protocolo Wi-Fi: WebSocket sobre TLS, emparejamiento por PIN/QR con huella de certificado, mensajes JSON validados.

## Limitaciones
- Bluetooth HID depende del fabricante.
- Wayland restringe la inyección de entrada.
- Windows ignora entrada simulada en ventanas elevadas salvo que el receptor sea administrador.
- Android TV: soporte según fabricante.
