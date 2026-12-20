# Receptor SDLYGANE TECLADO (PC)

```bash
cd receiver
pip install -r requirements.txt
python smarttouch_receiver.py          # muestra IP, puerto y PIN
```
Opciones: `--port 8765`, `--pin 123456`, `--dry-run` (solo imprime eventos), `--no-mdns`, `-v`.

- Teléfono y PC deben estar en la **misma red Wi-Fi**. Si no conecta, permite Python en el firewall (puerto 8765 TCP; mDNS usa UDP 5353).
- **Windows:** la entrada simulada se ignora en ventanas de administrador salvo que ejecutes el receptor como administrador.
- **Linux:** `pynput` funciona en X11. En Wayland la inyección está restringida (usa una sesión X11).
- **Multimedia:** en Windows se envían las teclas con `keybd_event` y el flag de tecla extendida; en Linux se intenta `playerctl`/`pactl` (MPRIS) y `xdotool`, con `pynput` como último recurso. Si el reproductor no responde a teclas multimedia globales, instala `playerctl` (`sudo apt install playerctl`).
- `test_client.py <PIN> [puerto]` imita al teléfono para probar el receptor sin la app.
