# Changelog

## [Sin versión] - Conexión
- `ConnectionManager` + `InputEvent`: API única para enviar teclado/mouse/multimedia, independiente del medio.
- Wi-Fi: WebSocket (OkHttp), autenticación por PIN (HMAC), descubrimiento mDNS.
- Bluetooth: perfil HID Device (teclado + mouse + multimedia).
- Pantalla Conexiones y estado en Home.
- Receptor Python (`receiver/`) con `pynput` y `zeroconf`.

## [0.1.0] - Fase 1: Fundación
- Estructura del repositorio.
- Proyecto Android multi-módulo (`:app`, `:core`) con Kotlin, Compose y Material 3.
- Tema oscuro (negro, gris, naranja).
- Navegación con pantallas placeholder.
- MVVM + Hilt base.
- CI con GitHub Actions (APK debug).
