# SMART TOUCH KEYBOARD & MOUSE

App Android que convierte el teléfono en teclado y mouse inalámbrico (Bluetooth HID y Wi-Fi), con receptor para Windows y Linux.

**Estado:** Fundación + capa de conexión (Wi-Fi y Bluetooth HID). Touchpad, Teclado y Multimedia siguen como pantallas vacías; usa «Probar mouse / Probar texto» en Conexiones para verificar el enlace.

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

## Estructura
- `app/`: aplicación (UI, navegación, DI).
- `core/`: tema y componentes compartidos.
- `app/.../connection/`: `ConnectionManager`, transporte Wi-Fi (WebSocket + mDNS) y Bluetooth HID.
- `receiver/`: receptor Python para Windows/Linux (ver `receiver/README.md`).
- `docs/`: arquitectura, instalación y protocolos.

## Decisiones técnicas
Ver `docs/architecture/overview.md`.

## Problemas conocidos
- El proyecto aún no ha sido compilado por el autor del scaffolding; reporta errores de Gradle.
- Sin icono de lanzador (Fase 2).

## Licencia
MIT.
