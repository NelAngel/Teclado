# Changelog

## [Sin versión] - Conexión
- `ConnectionManager` + `InputEvent`: API única para enviar teclado/mouse/multimedia, independiente del medio.
- Wi-Fi: WebSocket (OkHttp), autenticación por PIN (HMAC), descubrimiento mDNS.
- Bluetooth: perfil HID Device (teclado + mouse + multimedia).
- Pantalla Conexiones y estado en Home.
- Touchpad (mover, clic, clic derecho, scroll, arrastrar), Teclado (texto en vivo, modificadores, atajos, teclas) y Multimedia (con repetición de volumen).
- Movimientos del touchpad agrupados (~60 Hz) en un hilo de envío; Bluetooth y el receptor fusionan movimientos consecutivos para evitar retraso acumulado.
- Modo **Joystick** en el panel de mouse: movimiento continuo a 60 Hz con zona muerta, curva de precisión y velocidad ajustable; se conserva el modo Touchpad.
- Interfaz rediseñada como control remoto físico unificado: cabecera con estado de conexión, pestañas Mouse / Teclado / Media y teclas estilo teclado físico; pantallas de Conexiones y Ajustes con el mismo estilo.
- Receptor Python (`receiver/`) con `pynput` y `zeroconf`; la inyección corre en un hilo aparte para no bloquear la recepción.

## [0.1.0] - Fase 1: Fundación
- Estructura del repositorio.
- Proyecto Android multi-módulo (`:app`, `:core`) con Kotlin, Compose y Material 3.
- Tema oscuro (negro, gris, naranja).
- Navegación con pantallas placeholder.
- MVVM + Hilt base.
- CI con GitHub Actions (APK debug).
