
package com.smarttouch.app.connection.wifi

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

data class DiscoveredHost(
    val name: String,
    val host: String,
    val port: Int
) {
    val address: String
        get() = "$host:$port"
}

/**
 * Descubre receptores SmartTouch mediante mDNS.
 *
 * Busca servicios publicados con el tipo definido en WifiProtocol.
 * Mantiene una lista actualizada de los dispositivos encontrados.
 */
@Singleton
class WifiDiscovery @Inject constructor(
    @ApplicationContext private val context: Context
) {

    companion object {
        private const val TAG = "WifiDiscovery"
    }

    fun scan(): Flow<List<DiscoveredHost>> = callbackFlow {

        val nsd = context.getSystemService(Context.NSD_SERVICE) as? NsdManager

        if (nsd == null) {
            close(IOException("El servicio de descubrimiento NSD no está disponible"))
            return@callbackFlow
        }

        val found = LinkedHashMap<String, DiscoveredHost>()
        val pending = Channel<NsdServiceInfo>(Channel.UNLIMITED)

        var discoveryStarted = false

        fun publish() {
            val snapshot = synchronized(found) {
                found.values.toList()
            }

            trySend(snapshot)
        }

        fun serviceKey(info: NsdServiceInfo): String {
            return info.serviceName
        }

        val discoveryListener = object : NsdManager.DiscoveryListener {

            override fun onDiscoveryStarted(serviceType: String) {
                discoveryStarted = true
                Log.d(TAG, "Búsqueda iniciada: $serviceType")
            }

            override fun onServiceFound(info: NsdServiceInfo) {
                Log.d(TAG, "Servicio encontrado: ${info.serviceName}")

                if (info.serviceName.isNotBlank()) {
                    pending.trySend(info)
                }
            }

            override fun onServiceLost(info: NsdServiceInfo) {
                Log.d(TAG, "Servicio perdido: ${info.serviceName}")

                synchronized(found) {
                    found.remove(serviceKey(info))
                }

                publish()
            }

            override fun onDiscoveryStopped(serviceType: String) {
                discoveryStarted = false
                Log.d(TAG, "Búsqueda detenida")
            }

            override fun onStartDiscoveryFailed(
                serviceType: String,
                errorCode: Int
            ) {
                discoveryStarted = false

                Log.e(
                    TAG,
                    "Error al iniciar descubrimiento: $errorCode"
                )

                close(
                    IOException(
                        "No se pudo iniciar la búsqueda mDNS. Código: $errorCode"
                    )
                )
            }

            override fun onStopDiscoveryFailed(
                serviceType: String,
                errorCode: Int
            ) {
                Log.e(
                    TAG,
                    "Error al detener descubrimiento: $errorCode"
                )
            }
        }

        try {
            nsd.discoverServices(
                WifiProtocol.SERVICE_TYPE,
                NsdManager.PROTOCOL_DNS_SD,
                discoveryListener
            )
        } catch (e: Exception) {
            Log.e(TAG, "No se pudo iniciar NSD", e)
            close(IOException("Error iniciando descubrimiento: ${e.message}", e))
            return@callbackFlow
        }

        // NsdManager resuelve un servicio a la vez.
        val resolver = launch {
            for (info in pending) {

                try {
                    val host = resolve(nsd, info) ?: continue

                    synchronized(found) {
                        found[serviceKey(info)] = host
                    }

                    Log.d(
                        TAG,
                        "Receptor disponible: ${host.name} (${host.address})"
                    )

                    publish()

                } catch (e: Exception) {
                    Log.w(
                        TAG,
                        "No se pudo resolver ${info.serviceName}",
                        e
                    )
                }
            }
        }

        awaitClose {
            Log.d(TAG, "Cerrando descubrimiento")

            resolver.cancel()
            pending.close()

            if (discoveryStarted) {
                runCatching {
                    nsd.stopServiceDiscovery(discoveryListener)
                }.onFailure {
                    Log.w(TAG, "Error deteniendo NSD", it)
                }
            }

            synchronized(found) {
                found.clear()
            }
        }
    }

    /**
     * Resuelve el nombre del servicio a una dirección IP y puerto.
     */
    @Suppress("DEPRECATION")
    private suspend fun resolve(
        nsd: NsdManager,
        info: NsdServiceInfo
    ): DiscoveredHost? = suspendCancellableCoroutine { continuation ->

        try {
            nsd.resolveService(
                info,
                object : NsdManager.ResolveListener {

                    override fun onResolveFailed(
                        serviceInfo: NsdServiceInfo,
                        errorCode: Int
                    ) {
                        Log.w(
                            TAG,
                            "Error resolviendo ${serviceInfo.serviceName}: $errorCode"
                        )

                        if (continuation.isActive) {
                            continuation.resume(null)
                        }
                    }

                    override fun onServiceResolved(
                        serviceInfo: NsdServiceInfo
                    ) {
                        val address = serviceInfo.host?.hostAddress
                        val port = serviceInfo.port

                        val result = if (
                            !address.isNullOrBlank() &&
                            port in 1..65535
                        ) {
                            DiscoveredHost(
                                name = serviceInfo.serviceName,
                                host = address,
                                port = port
                            )
                        } else {
                            null
                        }

                        if (continuation.isActive) {
                            continuation.resume(result)
                        }
                    }
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Excepción resolviendo servicio", e)

            if (continuation.isActive) {
                continuation.resume(null)
            }
        }
    }
}
