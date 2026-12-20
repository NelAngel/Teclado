"""Cliente de prueba que imita al teléfono (mismo handshake que WifiTransport.kt)."""
import asyncio, hashlib, hmac, json, sys
from websockets.asyncio.client import connect

async def run(pin: str, port: int = 8765) -> None:
    async with connect(f"ws://127.0.0.1:{port}") as ws:
        await ws.send(json.dumps({"type": "hello", "name": "test", "v": 1}))
        ch = json.loads(await ws.recv())
        mac = hmac.new(pin.encode(), ch["nonce"].encode(), hashlib.sha256).hexdigest()
        await ws.send(json.dumps({"type": "auth", "mac": mac}))
        reply = json.loads(await ws.recv())
        print("reply:", reply)
        if reply["type"] != "ready":
            return
        for ev in [{"type": "move", "dx": 10, "dy": -5},
                   {"type": "button", "button": "left", "pressed": True},
                   {"type": "scroll", "dx": 0, "dy": 3},
                   {"type": "text", "text": "Hola ñandú"},
                   {"type": "key", "key": "enter", "mods": ["ctrl"]},
                   {"type": "media", "key": "volume_up"},
                   {"type": "shortcut", "char": "c", "mods": ["ctrl"]},
                   {"type": "key", "key": "win", "mods": []},
                   {"type": "basura"}, "no es json"]:
            await ws.send(ev if isinstance(ev, str) else json.dumps(ev))
        await asyncio.sleep(0.3)

asyncio.run(run(sys.argv[1], int(sys.argv[2]) if len(sys.argv) > 2 else 8765))
