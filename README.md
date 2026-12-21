# SDLYGANE TECLADO

App Android que convierte el teléfono en un teclado y mouse inalámbrico (Bluetooth HID y Wi-Fi), con receptor para Windows y Linux.

**Estado:** Control remoto unificado con Mouse (Joystick/Touchpad), Teclado QWERTY en pantalla, Multimedia y Movimiento (mando tipo TV). La conexión se mantiene en segundo plano mediante un servicio en primer plano y se restaura al reabrir la app.

## Novedades
- **Identidad propia:** nombre visible `SDLYGANE TECLADO`, icono de lanzador adaptativo e imagen de marca en la cabecera.
- **Teclado rediseñado:** disposición QWERTY con capas `ABC`, `123` y `NAV`, teclas Shift/Ctrl/Alt/Win, espacio, Enter, retroceso repetible, flechas, Inicio/Fin/RePág/AvPág, Ins/Supr, F1–F12, atajos rápidos y acentos (`á é í ó ú ñ`).
- **Movimiento (mando tipo TV):** nueva pestaña a la derecha con cruceta direccional + OK/Enter, botones RePág (Home/Apps) y AvPág (Gemini), y botón F10 para apagar/bloquear el teclado, con diseño de mando físico.
- **Velocidad estable:** el touchpad ya no acelera según la velocidad del dedo; la sensibilidad solo cambia con el deslizador y se guarda entre sesiones.
- **Multimedia corregida:** play/pausa, anterior, siguiente, detener, silencio y volumen. El receptor usa backend nativo en Windows/Linux (con `pynput` como respaldo) y Bluetooth envía los reportes HID con una pulsación más fiable.
- **Conexión persistente:** servicio en primer plano (`ConnectionService`) que evita que el sistema cierre la conexión al salir de la app; se guarda la última conexión (Wi-Fi o Bluetooth) para reconectar al reabrirla.

## Requisitos
- Android Studio Koala (2024.1) o superior, JDK 17.
- Android 9 (API 28) o superior en el dispositivo.

## Compilación
1. Abre la carpeta en Android Studio y espera la sincronización de Gradle.
2. Ejecuta la configuración `app` en un dispositivo o emulador.
3. Por consola (con Gradle 8.9 instalado): `gradle assembleDebug`. Para generar el wrapper: `gradle wrapper --gradle-version 8.9`.

## Cómo conectar
- **Wi-Fi:** inicia el receptor en el PC, abre *Conectar* en la app, toca el equipo encontrado (o escribe la IP), introduce el PIN.
- **Bluetooth:** *Conectar → Bluetooth → Hacer visible*, empareja el teléfono desde el PC y toca el PC en la lista. No necesita receptor. Algunos fabricantes bloquean el perfil HID Device.
- Al conceder el permiso de notificaciones (Android 13+), la app muestra una notificación persistente mientras la conexión está activa. Si se deniega, la conexión en segundo plano sigue funcionando.

## Estructura
- `app/`: aplicación (UI, navegación, DI, servicio de conexión).
- `core/`: tema y componentes compartidos.
- `app/.../connection/`: `ConnectionManager`, transporte Wi-Fi (WebSocket + mDNS), almacén de la última conexión y Bluetooth HID.
- `receiver/`: receptor Python para Windows/Linux (ver `receiver/README.md`).
- `docs/`: arquitectura, instalación y protocolos.

## Decisiones técnicas
Ver `docs/architecture/overview.md`.

## Seguridad y notas
- El PIN de Wi-Fi se guarda localmente en las preferencias de la app para poder reconectar automáticamente. Si no quieres guardarlo, usa «Desconectar», que borra la última conexión guardada.
- El tráfico Wi-Fi no va cifrado (ver `docs/protocol/wifi.md`); úsalo en redes de confianza.

## Problemas conocidos
- El APK no se ha podido compilar en el entorno de edición (sin JDK ni Android SDK); comprueba el primer build en Android Studio.
- Por Bluetooth el texto usa distribución US y no se envían acentos; por Wi-Fi sí.

## Licencia
MIT.
