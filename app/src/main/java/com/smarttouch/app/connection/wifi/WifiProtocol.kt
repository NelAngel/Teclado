package com.smarttouch.app.connection.wifi

import com.smarttouch.app.connection.InputEvent
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import org.json.JSONArray
import org.json.JSONObject

/** Mensajes JSON del protocolo Wi-Fi. Especificación en docs/protocol/wifi.md. */
internal object WifiProtocol {
    const val DEFAULT_PORT = 8765
    const val SERVICE_TYPE = "_smarttouch._tcp."
    const val VERSION = 1

    /** HMAC-SHA256(pin, nonce) en hexadecimal minúsculas. El PIN nunca viaja por la red. */
    fun hmacHex(pin: String, nonce: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(pin.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        return mac.doFinal(nonce.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }

    fun encode(event: InputEvent): String {
        val o = JSONObject()
        when (event) {
            is InputEvent.MouseMove -> o.put("type", "move").put("dx", event.dx).put("dy", event.dy)
            is InputEvent.MouseButtonEvent -> o.put("type", "button")
                .put("button", event.button.wire).put("pressed", event.pressed)
            is InputEvent.Scroll -> o.put("type", "scroll").put("dx", event.dx).put("dy", event.dy)
            is InputEvent.Text -> o.put("type", "text").put("text", event.text)
            is InputEvent.Key -> o.put("type", "key").put("key", event.key.wire)
                .put("mods", JSONArray(event.modifiers.map { it.wire }))
            is InputEvent.Shortcut -> o.put("type", "shortcut").put("char", event.char.toString())
                .put("mods", JSONArray(event.modifiers.map { it.wire }))
            is InputEvent.Media -> o.put("type", "media").put("key", event.key.wire)
        }
        return o.toString()
    }
}
