package com.smarttouch.app.connection.wifi

import com.smarttouch.app.connection.ConnectionType
import com.smarttouch.app.connection.InputEvent
import com.smarttouch.app.connection.InputTransport
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONException
import org.json.JSONObject

class WifiTransport(
    private val client: OkHttpClient,
    private val host: String,
    private val port: Int,
    private val pin: String,
    private val deviceName: String,
) : InputTransport {

    class Factory @Inject constructor(private val client: OkHttpClient) {
        fun create(host: String, port: Int, pin: String, deviceName: String) =
            WifiTransport(client, host, port, pin, deviceName)
    }

    override val type = ConnectionType.WIFI

    /** Se llama una sola vez si una conexión ya establecida se cae. null = cierre normal. */
    @Volatile var onClosed: ((String?) -> Unit)? = null

    @Volatile private var socket: WebSocket? = null
    @Volatile private var ready = false
    private val handshake = CompletableDeferred<String>()

    /** Conecta y autentica. Devuelve el nombre del equipo receptor. */
    suspend fun open(): String {
        val url = HttpUrl.Builder().scheme("http").host(host).port(port).build()
        socket = client.newWebSocket(Request.Builder().url(url).build(), listener)
        return try {
            withTimeout(8_000) { handshake.await() }
        } catch (e: TimeoutCancellationException) {
            throw IOException("Tiempo agotado. ¿El receptor está activo y en la misma red Wi-Fi?")
        }
    }

    override fun send(event: InputEvent) {
        if (ready) socket?.send(WifiProtocol.encode(event))
    }

    override fun close() {
        ready = false
        socket?.close(1000, "bye")
        socket = null
    }

    private fun finish(reason: String?) {
        if (!handshake.isCompleted) {
            handshake.completeExceptionally(IOException(reason ?: "Conexión cerrada"))
        } else if (ready) {
            ready = false
            onClosed?.invoke(reason)
        }
    }

    private val listener = object : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
            webSocket.send(
                JSONObject().put("type", "hello").put("name", deviceName)
                    .put("v", WifiProtocol.VERSION).toString()
            )
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            val msg = try { JSONObject(text) } catch (e: JSONException) { return }
            when (msg.optString("type")) {
                "challenge" -> webSocket.send(
                    JSONObject().put("type", "auth")
                        .put("mac", WifiProtocol.hmacHex(pin, msg.optString("nonce"))).toString()
                )
                "ready" -> {
                    ready = true
                    handshake.complete(msg.optString("host", host))
                }
                "error" -> handshake.completeExceptionally(
                    IOException(msg.optString("message", "El receptor rechazó la conexión"))
                )
            }
        }

        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
            webSocket.close(1000, null)
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) = finish(null)

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) =
            finish(t.message ?: "Conexión perdida")
    }
}
