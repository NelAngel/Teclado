# SMART TOUCH KEYBOARD & MOUSE

App Android que convierte el teléfono en teclado y mouse inalámbrico (Bluetooth HID y Wi-Fi), con receptor para Windows y Linux.

**Estado:** Fase 1 (Fundación). Solo hay pantallas vacías; aún no hay control remoto funcional.

## Requisitos
- Android Studio Koala (2024.1) o superior, JDK 17.
- Android 9 (API 28) o superior en el dispositivo.

## Compilación
1. Abre la carpeta en Android Studio y espera la sincronización de Gradle.
2. Ejecuta la configuración `app` en un dispositivo o emulador.
3. Por consola (con Gradle 8.9 instalado): `gradle assembleDebug`. Para generar el wrapper: `gradle wrapper --gradle-version 8.9`.

## Estructura
- `app/`: aplicación (UI, navegación, DI).
- `core/`: tema y componentes compartidos.
- `receiver/`: programa receptor (Fases 6+).
- `docs/`: arquitectura, instalación y protocolos.

## Decisiones técnicas
Ver `docs/architecture/overview.md`.

## Problemas conocidos
- El proyecto aún no ha sido compilado por el autor del scaffolding; reporta errores de Gradle.
- Sin icono de lanzador (Fase 2).

## Licencia
MIT.
