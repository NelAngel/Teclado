#!/usr/bin/env python3
"""Receptor de Smart Touch: recibe eventos del teléfono por Wi-Fi e inyecta teclado/mouse.

Uso:  python smarttouch_receiver.py [--port 8765] [--pin 123456] [--dry-run] [--no-mdns]
Protocolo: docs/protocol/wifi.md
"""
import argparse
import asyncio
import hashlib
import hmac
import json
import logging
import secrets
import socket
import time

from websockets.asyncio.server import serve
from websockets.exceptions import ConnectionClosed

log = logging.getLogger("smarttouch")

SERVICE_TYPE = "_smarttouch._tcp.local."
MAX_DELTA = 2000
MAX_TEXT = 2000
MAX_FAILS = 5
LOCK_SECONDS = 60


# ---------------------------------------------------------------- inyección de entrada
class LogInjector:
    """Modo --dry-run: solo imprime los eventos (útil para probar sin tocar el PC)."""

    def handle(self, ev: dict) -> None:
        print("EVENT", json.dumps(ev, ensure_ascii=False))


class PynputInjector:
    def __init__(self) -> None:
        from pynput.keyboard import Controller as Keyboard, Key
        from pynput.mouse import Button, Controller as Mouse

        self.kb, self.mouse = Keyboard(), Mouse()
        self.buttons = {"left": Button.left, "right": Button.right, "middle": Button.middle}
        names = ["enter", "esc", "backspace", "tab", "space", "delete", "home", "end",
                 "page_up", "page_down", "up", "down", "left", "right"] + [f"f{i}" for i in range(1, 13)]
        self.keys = {n: getattr(Key, n) for n in names}
        self.keys["win"] = Key.cmd
        self.mods = {"ctrl": Key.ctrl, "shift": Key.shift, "alt": Key.alt, "meta": Key.cmd}
        media = {"play_pause": "media_play_pause", "next": "media_next", "previous": "media_previous",
                 "volume_up": "media_volume_up", "volume_down": "media_volume_down",
                 "mute": "media_volume_mute"}
        self.media = {k: getattr(Key, v) for k, v in media.items() if hasattr(Key, v)}

    def handle(self, ev: dict) -> None:
        t = ev.get("type")
        if t == "move":
            self.mouse.move(_clamp(ev["dx"]), _clamp(ev["dy"]))
        elif t == "button":
            btn = self.buttons[ev["button"]]
            (self.mouse.press if ev["pressed"] else self.mouse.release)(btn)
        elif t == "scroll":
            self.mouse.scroll(_clamp(ev.get("dx", 0)), _clamp(ev["dy"]))
        elif t == "text":
            self.kb.type(str(ev["text"])[:MAX_TEXT])
        elif t == "key":
            key = self.keys[ev["key"]]
            mods = [self.mods[m] for m in ev.get("mods", [])]
            with self.kb.pressed(*mods):
                self.kb.press(key)
                self.kb.release(key)
        elif t == "shortcut":
            ch = str(ev["char"])[:1]
            mods = [self.mods[m] for m in ev.get("mods", [])]
            with self.kb.pressed(*mods):
                self.kb.press(ch)
                self.kb.release(ch)
        elif t == "media":
            key = self.media.get(ev["key"])
            if key is not None:
                self.kb.press(key)
                self.kb.release(key)


def _clamp(v) -> int:
    return max(-MAX_DELTA, min(MAX_DELTA, int(v)))


# ---------------------------------------------------------------- servidor
def hmac_hex(pin: str, nonce: str) -> str:
    return hmac.new(pin.encode(), nonce.encode(), hashlib.sha256).hexdigest()


class Receiver:
    def __init__(self, pin: str, injector) -> None:
        self.pin = pin
        self.injector = injector
        self.fails: dict[str, list[float]] = {}  # ip -> [contador, bloqueado_hasta]

    def locked(self, ip: str) -> bool:
        return time.time() < self.fails.get(ip, [0, 0])[1]

    def register_fail(self, ip: str) -> None:
        count, _ = self.fails.get(ip, [0, 0])
        count += 1
        until = time.time() + LOCK_SECONDS if count >= MAX_FAILS else 0
        self.fails[ip] = [0 if until else count, until]

    async def handler(self, ws) -> None:
        ip = ws.remote_address[0]
        if self.locked(ip):
            await ws.send(json.dumps({"type": "error", "message": "Demasiados intentos. Espera un minuto."}))
            await ws.close()
            return
        try:
            hello = json.loads(await asyncio.wait_for(ws.recv(), 5))
            if hello.get("type") != "hello":
                return
            name = str(hello.get("name", "teléfono"))[:60]
            nonce = secrets.token_hex(16)
            await ws.send(json.dumps({"type": "challenge", "nonce": nonce}))
            auth = json.loads(await asyncio.wait_for(ws.recv(), 10))
            ok = auth.get("type") == "auth" and hmac.compare_digest(
                hmac_hex(self.pin, nonce), str(auth.get("mac", "")))
            if not ok:
                self.register_fail(ip)
                log.warning("PIN incorrecto desde %s", ip)
                await ws.send(json.dumps({"type": "error", "message": "PIN incorrecto"}))
                await ws.close()
                return
            self.fails.pop(ip, None)
            await ws.send(json.dumps({"type": "ready", "host": socket.gethostname()}))
            log.info("Conectado: %s (%s)", name, ip)
        except (asyncio.TimeoutError, ValueError, ConnectionClosed):
            return

        try:
            async for message in ws:
                try:
                    self.injector.handle(json.loads(message))
                except (ValueError, KeyError, TypeError):
                    log.debug("Mensaje inválido ignorado: %r", message)
                except Exception:  # error del sistema al inyectar: no cortar la sesión
                    log.exception("Error inyectando evento")
        except ConnectionClosed:
            pass
        finally:
            log.info("Desconectado: %s", name)


def local_ip() -> str:
    s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        s.connect(("10.255.255.255", 1))  # no envía nada; solo elige la interfaz
        return s.getsockname()[0]
    except OSError:
        return "127.0.0.1"
    finally:
        s.close()


async def main() -> None:
    ap = argparse.ArgumentParser(description="Receptor Smart Touch")
    ap.add_argument("--port", type=int, default=8765)
    ap.add_argument("--pin", default=None, help="PIN de 6 dígitos (por defecto se genera uno)")
    ap.add_argument("--dry-run", action="store_true", help="no inyectar, solo imprimir eventos")
    ap.add_argument("--no-mdns", action="store_true", help="no anunciar el servicio en la red")
    ap.add_argument("-v", "--verbose", action="store_true")
    args = ap.parse_args()
    logging.basicConfig(level=logging.DEBUG if args.verbose else logging.INFO,
                        format="%(asctime)s %(levelname)s %(message)s")

    pin = args.pin or f"{secrets.randbelow(1_000_000):06d}"
    injector = LogInjector() if args.dry_run else PynputInjector()
    receiver = Receiver(pin, injector)
    ip = local_ip()

    zc = info = None
    if not args.no_mdns:
        try:
            from zeroconf import ServiceInfo
            from zeroconf.asyncio import AsyncZeroconf

            host = socket.gethostname()
            info = ServiceInfo(SERVICE_TYPE, f"{host}.{SERVICE_TYPE}",
                               addresses=[socket.inet_aton(ip)], port=args.port, properties={"v": "1"})
            zc = AsyncZeroconf()
            await zc.async_register_service(info)
        except Exception as e:  # sin mDNS aún se puede conectar escribiendo la IP
            log.warning("No se pudo anunciar por mDNS (%s). Usa la IP manualmente.", e)

    async with serve(receiver.handler, "0.0.0.0", args.port, max_size=64 * 1024):
        print(f"\n  Smart Touch Receiver\n  IP: {ip}   Puerto: {args.port}\n  PIN: {pin}\n")
        try:
            await asyncio.Future()
        finally:
            if zc:
                await zc.async_unregister_service(info)
                await zc.async_close()


if __name__ == "__main__":
    try:
        asyncio.run(main())
    except KeyboardInterrupt:
        pass
