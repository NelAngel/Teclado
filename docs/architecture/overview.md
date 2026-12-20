# Arquitectura

- Android: Kotlin, Compose, Material 3, MVVM, Hilt, Coroutines/Flow. minSdk 28 (Bluetooth HID Device), target/compile 35.
- Módulos: `:app`, `:core`. Los módulos `bluetooth`, `network`, `keyboard`, `touchpad`, `multimedia`, `data`, `domain` y `settings` se crearán en su fase.
- Receptor: Python (`pynput` en Windows, `uinput` en Linux).
- Protocolo Wi-Fi: ver `docs/protocol/wifi.md` (hoy WebSocket sin TLS + PIN por HMAC; TLS con huella por QR está pendiente).
- Conexión: por ahora vive en `:app` (`com.smarttouch.app.connection`); se puede extraer a módulos `network`/`bluetooth` sin cambiar la API.

## Limitaciones
- Bluetooth HID depende del fabricante.
- Wayland restringe la inyección de entrada.
- Windows ignora entrada simulada en ventanas elevadas salvo que el receptor sea administrador.
- Android TV: soporte según fabricante.
