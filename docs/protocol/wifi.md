# Protocolo Wi-Fi (v1)

Transporte: WebSocket (`ws://IP:8765`), mensajes JSON de texto.
Descubrimiento: mDNS/DNS-SD, servicio `_smarttouch._tcp.local.` (el teléfono también acepta IP manual).

## Handshake
| Dir | Mensaje |
|---|---|
| móvil → PC | `{"type":"hello","name":"Pixel 7","v":1}` |
| PC → móvil | `{"type":"challenge","nonce":"<32 hex>"}` |
| móvil → PC | `{"type":"auth","mac":"<hex>"}` con `mac = HMAC-SHA256(clave=PIN, mensaje=nonce)` en hex minúsculas |
| PC → móvil | `{"type":"ready","host":"NOMBRE-PC"}` o `{"type":"error","message":"..."}` |

El PIN (6 dígitos) lo muestra el receptor al iniciar. Tras 5 fallos desde una IP, esa IP se bloquea 60 s.

## Eventos (móvil → PC)
```json
{"type":"move","dx":10,"dy":-5}
{"type":"button","button":"left|right|middle","pressed":true}
{"type":"scroll","dx":0,"dy":3}                  // dy>0 = arriba
{"type":"text","text":"Hola"}
{"type":"key","key":"enter","mods":["ctrl","shift","alt","meta"]}
{"type":"shortcut","char":"c","mods":["ctrl"]}   // Ctrl+C
{"type":"media","key":"play_pause|next|previous|stop|mute|volume_up|volume_down"}
```
Teclas (`key`): `enter esc backspace tab space insert delete win home end page_up page_down up down left right f1..f12`.

Multimedia (`key`): `play_pause stop next previous volume_up volume_down mute`. El receptor usa backend nativo en Windows/Linux (con `pynput` como respaldo) para que las teclas multimedia lleguen al reproductor activo.

## Seguridad: limitaciones conocidas
- El tráfico **no va cifrado**. El PIN no se envía, pero alguien que capture el handshake en tu red podría
  recuperarlo por fuerza bruta (solo hay 10^6 PIN posibles) y luego enviar eventos. Úsalo en redes de confianza.
- Mejora prevista: `wss://` con certificado autofirmado y huella fijada por QR (como indica `overview.md`).

# Bluetooth HID
No usa este protocolo: el teléfono se registra como teclado+mouse (`BluetoothHidDevice`) con un descriptor
compuesto (ID 1 teclado, ID 2 mouse, ID 3 multimedia). Ver `HidDescriptor.kt`.
- El texto usa distribución **US**: si el PC tiene teclado en español/latino, símbolos como `@ " ñ` saldrán distintos.
  Por Wi-Fi no ocurre (se envía el carácter, no la tecla).
- No hay scroll horizontal por Bluetooth.
